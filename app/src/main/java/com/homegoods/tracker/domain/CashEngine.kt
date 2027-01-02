package com.homegoods.tracker.domain

import com.homegoods.tracker.data.local.entity.*
import java.time.LocalDate
import java.time.ZoneId

/**
 * Pure Kotlin cash drawer engine (kept strictly separate from profit).
 *
 * Expected cash formula per shop and business date:
 *   expected = opening cash
 *            + cash sales
 *            + cash customer debt collected
 *            - cash expenses
 *            - cash material & product purchases
 *            - cash supplier payments
 *            - cash worker pay
 *            - cash handed to owner / withdrawals
 *            + cash deposits
 */
object CashEngine {
    const val EVENT_OPENING_CASH = "OPENING_CASH"
    const val EVENT_HANDED_TO_OWNER = "HANDED_TO_OWNER"
    const val EVENT_DEPOSIT = "DEPOSIT"
    const val EVENT_WITHDRAWAL = "WITHDRAWAL"

    private fun matchesDate(businessDate: String, fallbackMillis: Long, target: LocalDate, zone: ZoneId): Boolean {
        return if (businessDate.isNotBlank()) {
            runCatching { LocalDate.parse(businessDate) == target }
                .getOrElse { BusinessEngine.epochToLocalDate(fallbackMillis, zone) == target }
        } else {
            BusinessEngine.epochToLocalDate(fallbackMillis, zone) == target
        }
    }

    fun computeDrawerBreakdown(
        locationCode: String,
        date: LocalDate,
        sales: List<SaleEntity>,
        debtPayments: List<DebtPaymentEntity>,
        partiesById: Map<Long, PartyEntity>,
        expenses: List<ExpenseEntity> = emptyList(),
        materials: List<MaterialPurchaseEntity> = emptyList(),
        purchases: List<ProductPurchaseEntity> = emptyList(),
        workerPays: List<WorkerPayEntity> = emptyList(),
        drawerEvents: List<DrawerEventEntity> = emptyList(),
        zone: ZoneId = ZoneId.systemDefault()
    ): ShopDrawerBreakdown {
        var drawerCashSantim = 0L
        var digitalSantim = 0L
        val byMethodSantim = PaymentMethod.entries.associateWith { 0L }.toMutableMap()

        // Drawer events (opening cash, deposits, handovers to owner, withdrawals)
        drawerEvents
            .filter { !it.isDeleted && it.locationCode == locationCode && it.businessDate == date.toString() }
            .forEach { ev ->
                when (ev.eventType) {
                    EVENT_OPENING_CASH, EVENT_DEPOSIT -> drawerCashSantim += ev.amountSantim
                    EVENT_HANDED_TO_OWNER, EVENT_WITHDRAWAL -> drawerCashSantim -= ev.amountSantim
                }
            }

        // Cash & digital sales
        sales
            .filter { (it.drawerLocationCode ?: it.locationCode) == locationCode && matchesDate(it.businessDate, it.dateEpochMillis, date, zone) }
            .forEach { sale ->
                val netSantim = (Units.roundHalfAwayFromZero(sale.qty * sale.priceUsedSantim) - sale.discountAmountSantim).coerceAtLeast(0L)
                val paidSantim = if (sale.customerId == null) netSantim else sale.paidAmountSantim.coerceIn(0L, netSantim)
                byMethodSantim[sale.paymentMethod] = (byMethodSantim[sale.paymentMethod] ?: 0L) + paidSantim
                if (sale.paymentMethod.countsAsDrawerCash) drawerCashSantim += paidSantim else digitalSantim += paidSantim
            }

        // Debt payments: customer payments add, supplier payments subtract from the chosen drawer
        debtPayments
            .filter { !it.isWriteOff && matchesDate(it.businessDate, it.dateEpochMillis, date, zone) }
            .forEach { dp ->
                val party = partiesById[dp.partyId]
                when (party?.type) {
                    PartyType.CUSTOMER -> {
                        val loc = dp.drawerOrLocationCode()
                        if (loc == locationCode) {
                            byMethodSantim[dp.paymentMethod] = (byMethodSantim[dp.paymentMethod] ?: 0L) + dp.amountSantim
                            if (dp.paymentMethod.countsAsDrawerCash) drawerCashSantim += dp.amountSantim else digitalSantim += dp.amountSantim
                        }
                    }
                    PartyType.SUPPLIER -> {
                        if (dp.paidFromDrawer == locationCode && dp.paymentMethod.countsAsDrawerCash) {
                            drawerCashSantim -= dp.amountSantim
                        }
                    }
                    null -> Unit
                }
            }

        // Cash expenses paid from this drawer
        expenses
            .filter { (it.paidFromDrawer ?: it.locationCode) == locationCode && it.paymentMethod.countsAsDrawerCash && matchesDate(it.businessDate, it.dateEpochMillis, date, zone) }
            .forEach { drawerCashSantim -= it.amountSantim }

        // Cash material purchases paid from this drawer
        materials
            .filter { it.paidFromDrawer == locationCode && it.paymentMethod.countsAsDrawerCash && matchesDate(it.businessDate, it.dateEpochMillis, date, zone) }
            .forEach { drawerCashSantim -= it.paidNowSantim }

        // Cash resale product purchases paid from this drawer
        purchases
            .filter { it.paidFromDrawer == locationCode && it.paymentMethod.countsAsDrawerCash && matchesDate(it.businessDate, it.dateEpochMillis, date, zone) }
            .forEach { drawerCashSantim -= it.paidNowSantim }

        // Cash worker pay paid from this drawer
        workerPays
            .filter { it.paidFromDrawer == locationCode && it.paymentMethod.countsAsDrawerCash && matchesDate(it.businessDate, it.dateEpochMillis, date, zone) }
            .forEach { drawerCashSantim -= it.amountPaidSantim }

        return ShopDrawerBreakdown(
            physicalCashExpected = Units.santimToBirr(drawerCashSantim),
            digitalReceived = Units.santimToBirr(digitalSantim),
            totalCollected = Units.santimToBirr(drawerCashSantim + digitalSantim),
            byMethod = byMethodSantim.mapValues { (_, v) -> Units.santimToBirr(v) }
        )
    }

    private fun DebtPaymentEntity.drawerOrLocationCode(): String? = locationCode ?: paidFromDrawer
}

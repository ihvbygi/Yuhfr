package com.homegoods.tracker.domain

import com.homegoods.tracker.data.local.entity.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.max

object LocationCodes {
    const val STORAGE = "STORAGE"
    const val SHOP_1 = "SHOP_1"
    const val SHOP_2 = "SHOP_2"
    const val GENERAL = "GENERAL"

    val STOCK_LOCATIONS = listOf(STORAGE, SHOP_1, SHOP_2)
    val EXPENSE_LOCATIONS = listOf(STORAGE, SHOP_1, SHOP_2, GENERAL)
}

object Categories {
    val PRODUCT_CATEGORIES = listOf(
        "Pillow", "Mattress", "Floor cover", "Bed cover", "Blanket", "Curtain", "Towel", "Other"
    )
    val EXPENSE_CATEGORIES = listOf(
        "Rent", "Transport", "Electricity", "Water", "Phone / Internet",
        "Repairs", "Packaging", "Other wages", "Tax / License", "Food / Tea", "Other"
    )
}

enum class DashboardPeriod(val label: String) {
    TODAY("Today"),
    WEEK("7D"),
    MONTH("30D"),
    ALL("All")
}

data class DailyMetricPoint(
    val date: LocalDate,
    val label: String,
    val sales: Double,
    val profit: Double
)

data class TopProductStat(
    val name: String,
    val qtySold: Double,
    val revenue: Double,
    val profit: Double
)

data class CostingSummary(
    val clothBoughtM: Double,
    val clothCostTotal: Double,
    val avgClothPerM: Double,
    val cottonBoughtKg: Double,
    val cottonCostTotal: Double,
    val avgCottonPerKg: Double,
    val clothGivenToSewingM: Double,
    val coversReturned: Double,
    val sewingFeesTotal: Double,
    val clothCostPerCover: Double,
    val sewingFeePerCover: Double,
    val costPerCover: Double,
    val cottonGivenToWorkersKg: Double,
    val pillowsMade: Double,
    val makingFeesTotal: Double,
    val cottonCostPerPillow: Double,
    val makingFeePerPillow: Double,
    val costPerFinishedPillow: Double,
    val clothInHandM: Double,
    val cottonInHandKg: Double,
    val coversInHand: Double
)

data class ProductStockRow(
    val product: ProductEntity,
    val costUsed: Double,
    val storageBought: Double,
    val storageMade: Double,
    val storageTransferIn: Double,
    val storageTransferOut: Double,
    val storageSold: Double,
    val storageAdjust: Double,
    val storageNow: Double,
    val shop1Bought: Double,
    val shop1TransferIn: Double,
    val shop1TransferOut: Double,
    val shop1Sold: Double,
    val shop1Adjust: Double,
    val shop1Now: Double,
    val shop2Bought: Double,
    val shop2TransferIn: Double,
    val shop2TransferOut: Double,
    val shop2Sold: Double,
    val shop2Adjust: Double,
    val shop2Now: Double,
    val totalNow: Double,
    val isLow: Boolean,
    val stockValueAtCost: Double,
    val storageValue: Double,
    val shop1Value: Double,
    val shop2Value: Double,
    val sendToShop1: Double,
    val sendToShop2: Double,
    val storageCanCoverRefill: String,
    val qtySoldInPeriod: Double,
    val salesInPeriod: Double,
    val profitInPeriod: Double
) {
    fun stockAt(locationCode: String): Double = when (locationCode) {
        LocationCodes.STORAGE -> storageNow
        LocationCodes.SHOP_1 -> shop1Now
        LocationCodes.SHOP_2 -> shop2Now
        else -> 0.0
    }
}

data class DebtPartyRow(
    val party: PartyEntity,
    val creditAdded: Double,
    val payments: Double,
    val remaining: Double,
    val theyOweMe: Double,
    val iOweThem: Double
)

data class WorkerSummaryRow(
    val worker: WorkerEntity,
    val earned: Double,
    val paidSoFar: Double,
    val stillOwed: Double,
    val coversGiven: Double,
    val pillowsMade: Double,
    val coversStillWithWorker: Double,
    val clothGivenM: Double,
    val coversSewn: Double
)

data class LocationPeriodStats(
    val locationCode: String,
    val displayName: String,
    val sales: Double,
    val profitOnSales: Double,
    val expenses: Double,
    val net: Double,
    val itemsInStock: Double,
    val stockValueAtCost: Double,
    val movedInPeriod: Double,
    val movedOutPeriod: Double
)

data class TransferCheck(
    val transfer: TransferEntity,
    val displayItemName: String,
    val status: String,
    val isOk: Boolean,
    val leftAtFrom: Double
)

data class SaleCheck(
    val sale: SaleEntity,
    val displayItemName: String,
    val subtotal: Double,
    val discount: Double,
    val total: Double,
    val unitCost: Double,
    val cost: Double,
    val profit: Double,
    val paid: Double,
    val stillOwed: Double,
    val status: String,
    val isOk: Boolean
)

data class ShopDrawerBreakdown(
    val physicalCashExpected: Double,
    val digitalReceived: Double,
    val totalCollected: Double
)

data class DashboardSummary(
    val salesTotal: Double,
    val discountsTotal: Double,
    val cashReceivedFromSales: Double,
    val digitalReceivedFromSales: Double,
    val soldOnCreditUnpaid: Double,
    val costOfGoodsSold: Double,
    val grossProfit: Double,
    val expensesTotal: Double,
    val shopWorkerPayTotal: Double,
    val netProfit: Double,
    val customersOweYou: Double,
    val youOweSuppliers: Double,
    val stillOwedToWorkers: Double,
    val cashPaidToWorkersAll: Double,
    val piecePayAndAdvancesPaid: Double,
    val stockValueAtCost: Double,
    val lowProductCount: Int,
    val transfersWithProblems: Int,
    val salesWithStockProblems: Int,
    val negativeStockCount: Int,
    val refillNeededCount: Int,
    val damagedOrLostQty: Double,
    val locationStats: List<LocationPeriodStats>,
    val topProducts: List<TopProductStat>
)

data class BusinessSnapshot(
    val settings: AppSettingsEntity,
    val workers: List<WorkerEntity>,
    val products: List<ProductEntity>,
    val parties: List<PartyEntity>,
    val sales: List<SaleEntity>,
    val materials: List<MaterialPurchaseEntity>,
    val purchases: List<ProductPurchaseEntity>,
    val sewingLogs: List<SewingEntity>,
    val productionLogs: List<ProductionEntity>,
    val transfers: List<TransferEntity>,
    val adjustments: List<AdjustmentEntity>,
    val debtPayments: List<DebtPaymentEntity>,
    val expenses: List<ExpenseEntity>,
    val workerPays: List<WorkerPayEntity>,
    val dailyClosings: List<DailyCashClosingEntity>,
    val costing: CostingSummary,
    val stockRows: List<ProductStockRow>,
    val debtRows: List<DebtPartyRow>,
    val workerRows: List<WorkerSummaryRow>,
    val transferChecks: List<TransferCheck>,
    val saleChecks: List<SaleCheck>,
    val last7DaysChart: List<DailyMetricPoint>,
    val dashboardToday: DashboardSummary,
    val dashboard7Days: DashboardSummary,
    val dashboard30Days: DashboardSummary,
    val dashboardAllTime: DashboardSummary
) {
    fun dashboardFor(period: DashboardPeriod): DashboardSummary = when (period) {
        DashboardPeriod.TODAY -> dashboardToday
        DashboardPeriod.WEEK -> dashboard7Days
        DashboardPeriod.MONTH -> dashboard30Days
        DashboardPeriod.ALL -> dashboardAllTime
    }

    fun locationName(code: String): String = when (code) {
        LocationCodes.STORAGE -> settings.storageName
        LocationCodes.SHOP_1 -> settings.shop1Name
        LocationCodes.SHOP_2 -> settings.shop2Name
        LocationCodes.GENERAL -> settings.generalExpenseName
        else -> code
    }

    fun productById(id: Long?): ProductEntity? = if (id == null) null else products.firstOrNull { it.id == id }
    fun partyById(id: Long?): PartyEntity? = if (id == null) null else parties.firstOrNull { it.id == id }
    fun workerById(id: Long?): WorkerEntity? = if (id == null) null else workers.firstOrNull { it.id == id }

    fun displayItemName(productId: Long?, itemDescription: String): String {
        val catName = productById(productId)?.name
        return when {
            !catName.isNullOrBlank() && itemDescription.isNotBlank() && !itemDescription.equals(catName, ignoreCase = true) ->
                "$catName ($itemDescription)"
            itemDescription.isNotBlank() -> itemDescription
            !catName.isNullOrBlank() -> catName
            else -> "Custom item"
        }
    }

    fun drawerBreakdownForShopOnDate(locationCode: String, date: LocalDate): ShopDrawerBreakdown {
        val zone = ZoneId.systemDefault()
        var drawerCash = 0.0
        var digital = 0.0

        sales
            .filter { it.locationCode == locationCode && BusinessEngine.epochToLocalDate(it.dateEpochMillis, zone) == date }
            .forEach {
                val netTotal = (it.qty * it.priceUsed - it.discountAmount).coerceAtLeast(0.0)
                val paid = if (it.customerId == null) netTotal else it.paidAmount.coerceIn(0.0, netTotal)
                if (it.paymentMethod.countsAsDrawerCash) drawerCash += paid else digital += paid
            }

        debtPayments
            .filter { it.locationCode == locationCode && BusinessEngine.epochToLocalDate(it.dateEpochMillis, zone) == date }
            .forEach {
                val party = partyById(it.partyId)
                if (party?.type == PartyType.CUSTOMER) {
                    if (it.paymentMethod.countsAsDrawerCash) drawerCash += it.amount else digital += it.amount
                }
            }

        return ShopDrawerBreakdown(
            physicalCashExpected = drawerCash,
            digitalReceived = digital,
            totalCollected = drawerCash + digital
        )
    }

    fun expectedCashForShopOnDate(locationCode: String, date: LocalDate): Double =
        drawerBreakdownForShopOnDate(locationCode, date).physicalCashExpected
}

/**
 * Pure business-rule calculator implementing every formula from Home_Goods_Tracker.xlsx
 * plus custom goods, discounts, payment channels, and chart analytics.
 */
object BusinessEngine {
    private val shortDayFmt = DateTimeFormatter.ofPattern("EEE")

    fun epochToLocalDate(millis: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

    fun computeCosting(
        materials: List<MaterialPurchaseEntity>,
        sewingLogs: List<SewingEntity>,
        productionLogs: List<ProductionEntity>
    ): CostingSummary {
        val clothRows = materials.filter { it.materialKind == MaterialKind.CLOTH }
        val cottonRows = materials.filter { it.materialKind == MaterialKind.COTTON }

        val clothBoughtM = clothRows.sumOf { it.qty }
        val clothCostTotal = clothRows.sumOf { it.totalCost }
        val avgClothPerM = if (clothBoughtM > 0.0) clothCostTotal / clothBoughtM else 0.0

        val cottonBoughtKg = cottonRows.sumOf { it.qty }
        val cottonCostTotal = cottonRows.sumOf { it.totalCost }
        val avgCottonPerKg = if (cottonBoughtKg > 0.0) cottonCostTotal / cottonBoughtKg else 0.0

        val clothGivenM = sewingLogs.sumOf { it.clothGivenMeters }
        val coversReturned = sewingLogs.sumOf { it.coversReturned }
        val sewingFeesTotal = sewingLogs.sumOf { it.coversReturned * it.ratePerPieceUsed }
        val clothCostPerCover = if (coversReturned > 0.0) clothGivenM * avgClothPerM / coversReturned else 0.0
        val sewingFeePerCover = if (coversReturned > 0.0) sewingFeesTotal / coversReturned else 0.0
        val costPerCover = clothCostPerCover + sewingFeePerCover

        val cottonGivenKg = productionLogs.sumOf { it.cottonGivenKg }
        val coversGivenToWorkers = productionLogs.sumOf { it.coversGiven }
        val pillowsMade = productionLogs.sumOf { it.pillowsMade }
        val makingFeesTotal = productionLogs.sumOf { it.pillowsMade * it.ratePerPieceUsed }
        val cottonCostPerPillow = if (pillowsMade > 0.0) (cottonGivenKg / pillowsMade) * avgCottonPerKg else 0.0
        val makingFeePerPillow = if (pillowsMade > 0.0) makingFeesTotal / pillowsMade else 0.0
        val costPerFinishedPillow = costPerCover + cottonCostPerPillow + makingFeePerPillow

        return CostingSummary(
            clothBoughtM = clothBoughtM,
            clothCostTotal = clothCostTotal,
            avgClothPerM = avgClothPerM,
            cottonBoughtKg = cottonBoughtKg,
            cottonCostTotal = cottonCostTotal,
            avgCottonPerKg = avgCottonPerKg,
            clothGivenToSewingM = clothGivenM,
            coversReturned = coversReturned,
            sewingFeesTotal = sewingFeesTotal,
            clothCostPerCover = clothCostPerCover,
            sewingFeePerCover = sewingFeePerCover,
            costPerCover = costPerCover,
            cottonGivenToWorkersKg = cottonGivenKg,
            pillowsMade = pillowsMade,
            makingFeesTotal = makingFeesTotal,
            cottonCostPerPillow = cottonCostPerPillow,
            makingFeePerPillow = makingFeePerPillow,
            costPerFinishedPillow = costPerFinishedPillow,
            clothInHandM = clothBoughtM - clothGivenM,
            cottonInHandKg = cottonBoughtKg - cottonGivenKg,
            coversInHand = coversReturned - coversGivenToWorkers
        )
    }

    fun computeProductUnitCost(
        product: ProductEntity,
        costing: CostingSummary,
        purchases: List<ProductPurchaseEntity>
    ): Double {
        if (product.manualCost != null && product.manualCost > 0.0) return product.manualCost
        if (product.type == ProductType.MADE) return costing.costPerFinishedPillow
        val prodPurchases = purchases.filter { it.productId == product.id }
        val qty = prodPurchases.sumOf { it.qty }
        val cost = prodPurchases.sumOf { it.totalCost }
        return if (qty > 0.0) cost / qty else 0.0
    }

    fun computeSnapshot(
        settings: AppSettingsEntity,
        workers: List<WorkerEntity>,
        products: List<ProductEntity>,
        parties: List<PartyEntity>,
        sales: List<SaleEntity>,
        materials: List<MaterialPurchaseEntity>,
        purchases: List<ProductPurchaseEntity>,
        sewingLogs: List<SewingEntity>,
        productionLogs: List<ProductionEntity>,
        transfers: List<TransferEntity>,
        adjustments: List<AdjustmentEntity>,
        debtPayments: List<DebtPaymentEntity>,
        expenses: List<ExpenseEntity>,
        workerPays: List<WorkerPayEntity>,
        dailyClosings: List<DailyCashClosingEntity>,
        today: LocalDate = LocalDate.now(),
        zone: ZoneId = ZoneId.systemDefault()
    ): BusinessSnapshot {
        val costing = computeCosting(materials, sewingLogs, productionLogs)
        val unitCostMap = products.associate { it.id to computeProductUnitCost(it, costing, purchases) }
        val productMap = products.associateBy { it.id }

        fun itemLabel(productId: Long?, desc: String): String {
            val cat = productId?.let { productMap[it]?.name }
            return when {
                !cat.isNullOrBlank() && desc.isNotBlank() && !desc.equals(cat, ignoreCase = true) -> "$cat ($desc)"
                desc.isNotBlank() -> desc
                !cat.isNullOrBlank() -> cat
                else -> "Custom item"
            }
        }

        // Per-product stock matrix matching workbook Stock sheet
        val stockRows = products.map { product ->
            val pPurchases = purchases.filter { it.productId == product.id }
            val pProduction = productionLogs.filter { it.productId == product.id }
            val pTransfers = transfers.filter { it.productId == product.id }
            val pSales = sales.filter { it.productId == product.id }
            val pAdjust = adjustments.filter { it.productId == product.id }

            val shop1Bought = pPurchases.filter { it.receivedAtLocationCode == LocationCodes.SHOP_1 }.sumOf { it.qty }
            val shop2Bought = pPurchases.filter { it.receivedAtLocationCode == LocationCodes.SHOP_2 }.sumOf { it.qty }
            val storageBought = pPurchases.sumOf { it.qty } - shop1Bought - shop2Bought

            val storageMade = pProduction.sumOf { it.pillowsMade }

            val storageIn = pTransfers.filter { it.toLocationCode == LocationCodes.STORAGE }.sumOf { it.qty }
            val storageOut = pTransfers.filter { it.fromLocationCode == LocationCodes.STORAGE }.sumOf { it.qty }
            val storageSold = pSales.filter { it.locationCode == LocationCodes.STORAGE }.sumOf { it.qty }
            val storageAdj = pAdjust.filter { it.locationCode == LocationCodes.STORAGE }.sumOf { it.qtyChange }
            val storageNow = storageBought + storageMade + storageIn - storageOut - storageSold + storageAdj

            val shop1In = pTransfers.filter { it.toLocationCode == LocationCodes.SHOP_1 }.sumOf { it.qty }
            val shop1Out = pTransfers.filter { it.fromLocationCode == LocationCodes.SHOP_1 }.sumOf { it.qty }
            val shop1Sold = pSales.filter { it.locationCode == LocationCodes.SHOP_1 }.sumOf { it.qty }
            val shop1Adj = pAdjust.filter { it.locationCode == LocationCodes.SHOP_1 }.sumOf { it.qtyChange }
            val shop1Now = shop1Bought + shop1In - shop1Out - shop1Sold + shop1Adj

            val shop2In = pTransfers.filter { it.toLocationCode == LocationCodes.SHOP_2 }.sumOf { it.qty }
            val shop2Out = pTransfers.filter { it.fromLocationCode == LocationCodes.SHOP_2 }.sumOf { it.qty }
            val shop2Sold = pSales.filter { it.locationCode == LocationCodes.SHOP_2 }.sumOf { it.qty }
            val shop2Adj = pAdjust.filter { it.locationCode == LocationCodes.SHOP_2 }.sumOf { it.qtyChange }
            val shop2Now = shop2Bought + shop2In - shop2Out - shop2Sold + shop2Adj

            val totalNow = storageNow + shop1Now + shop2Now
            val costUsed = unitCostMap[product.id] ?: 0.0
            val isLow = product.lowStockLevel != null && totalNow <= product.lowStockLevel

            val send1 = product.shop1TargetQty?.let { max(0.0, it - shop1Now) } ?: 0.0
            val send2 = product.shop2TargetQty?.let { max(0.0, it - shop2Now) } ?: 0.0
            val canCover = when {
                send1 + send2 <= 0.0 -> ""
                storageNow >= send1 + send2 -> "YES"
                else -> "SHORT by ${((send1 + send2) - storageNow).toInt()}"
            }

            val qtySoldAll = pSales.sumOf { it.qty }
            val salesAll = pSales.sumOf { (it.qty * it.priceUsed - it.discountAmount).coerceAtLeast(0.0) }
            val profitAll = pSales.sumOf { (it.qty * it.priceUsed - it.discountAmount).coerceAtLeast(0.0) - (it.qty * costUsed) }

            ProductStockRow(
                product = product,
                costUsed = costUsed,
                storageBought = storageBought,
                storageMade = storageMade,
                storageTransferIn = storageIn,
                storageTransferOut = storageOut,
                storageSold = storageSold,
                storageAdjust = storageAdj,
                storageNow = storageNow,
                shop1Bought = shop1Bought,
                shop1TransferIn = shop1In,
                shop1TransferOut = shop1Out,
                shop1Sold = shop1Sold,
                shop1Adjust = shop1Adj,
                shop1Now = shop1Now,
                shop2Bought = shop2Bought,
                shop2TransferIn = shop2In,
                shop2TransferOut = shop2Out,
                shop2Sold = shop2Sold,
                shop2Adjust = shop2Adj,
                shop2Now = shop2Now,
                totalNow = totalNow,
                isLow = isLow,
                stockValueAtCost = totalNow * costUsed,
                storageValue = storageNow * costUsed,
                shop1Value = shop1Now * costUsed,
                shop2Value = shop2Now * costUsed,
                sendToShop1 = send1,
                sendToShop2 = send2,
                storageCanCoverRefill = canCover,
                qtySoldInPeriod = qtySoldAll,
                salesInPeriod = salesAll,
                profitInPeriod = profitAll
            )
        }

        val stockRowMap = stockRows.associateBy { it.product.id }

        // Sale checks matching workbook Sales sheet + discount + custom items
        val saleChecks = sales.map { sale ->
            val subtotal = sale.qty * sale.priceUsed
            val discount = sale.discountAmount.coerceIn(0.0, subtotal)
            val total = (subtotal - discount).coerceAtLeast(0.0)
            val unitCost = sale.productId?.let { unitCostMap[it] } ?: sale.unitCostSnapshot
            val cost = sale.qty * unitCost
            val profit = total - cost
            val paid = if (sale.customerId == null) total else sale.paidAmount.coerceIn(0.0, total)
            val stillOwed = (total - paid).coerceAtLeast(0.0)
            val status = when {
                sale.locationCode.isBlank() -> "PICK WHERE SOLD"
                sale.productId != null && (stockRowMap[sale.productId]?.stockAt(sale.locationCode) ?: 0.0) < 0.0 -> "NOT ENOUGH stock"
                else -> "OK"
            }
            SaleCheck(
                sale = sale,
                displayItemName = itemLabel(sale.productId, sale.itemDescription),
                subtotal = subtotal,
                discount = discount,
                total = total,
                unitCost = unitCost,
                cost = cost,
                profit = profit,
                paid = paid,
                stillOwed = stillOwed,
                status = status,
                isOk = status == "OK"
            )
        }

        // Transfer checks matching workbook Transfers sheet + custom items
        val transferChecks = transfers.map { tr ->
            val currentAtFrom = tr.productId?.let { stockRowMap[it]?.stockAt(tr.fromLocationCode) } ?: 0.0
            val status = when {
                tr.fromLocationCode.isBlank() || tr.toLocationCode.isBlank() || tr.qty <= 0.0 -> "FILL FROM / TO / QTY"
                tr.fromLocationCode == tr.toLocationCode -> "FROM and TO are same"
                tr.productId != null && currentAtFrom < 0.0 -> "NOT ENOUGH stock"
                else -> "OK"
            }
            TransferCheck(
                transfer = tr,
                displayItemName = itemLabel(tr.productId, tr.itemDescription),
                status = status,
                isOk = status == "OK",
                leftAtFrom = currentAtFrom
            )
        }

        // Debts ledger matching workbook Debts sheet
        val debtRows = parties.map { party ->
            val creditAdded = when (party.type) {
                PartyType.CUSTOMER -> saleChecks.filter { it.sale.customerId == party.id }.sumOf { it.stillOwed }
                PartyType.SUPPLIER -> {
                    val prodOwed = purchases.filter { it.supplierId == party.id }.sumOf { it.totalCost - it.paidNow }
                    val matOwed = materials.filter { it.supplierId == party.id }.sumOf { it.totalCost - it.paidNow }
                    prodOwed + matOwed
                }
            }
            val payments = debtPayments.filter { it.partyId == party.id }.sumOf { it.amount }
            val remaining = party.openingBalance + creditAdded - payments
            DebtPartyRow(
                party = party,
                creditAdded = creditAdded,
                payments = payments,
                remaining = remaining,
                theyOweMe = if (party.type == PartyType.CUSTOMER) remaining else 0.0,
                iOweThem = if (party.type == PartyType.SUPPLIER) remaining else 0.0
            )
        }

        // Worker summary matching workbook Workers sheet
        val workerRows = workers.filter { it.role != UserRole.OWNER }.map { worker ->
            val wPays = workerPays.filter { it.workerId == worker.id }
            val wSewing = sewingLogs.filter { it.workerId == worker.id }
            val wProd = productionLogs.filter { it.workerId == worker.id }

            val earned = when (worker.role) {
                UserRole.SHOP -> {
                    val extras = wPays
                        .filter { it.payType == WorkerPayType.DAILY_EXTRA || it.payType == WorkerPayType.MONTHLY_EXTRA }
                        .sumOf { it.amountPaid }
                    (worker.baseMonthlySalary * worker.monthsWorked) + extras
                }
                else -> {
                    wSewing.sumOf { it.coversReturned * it.ratePerPieceUsed } +
                        wProd.sumOf { it.pillowsMade * it.ratePerPieceUsed }
                }
            }
            val paidSoFar = wPays.sumOf { it.amountPaid }
            val coversGiven = wProd.sumOf { it.coversGiven }
            val pillowsMade = wProd.sumOf { it.pillowsMade }

            WorkerSummaryRow(
                worker = worker,
                earned = earned,
                paidSoFar = paidSoFar,
                stillOwed = earned - paidSoFar,
                coversGiven = coversGiven,
                pillowsMade = pillowsMade,
                coversStillWithWorker = coversGiven - pillowsMade,
                clothGivenM = wSewing.sumOf { it.clothGivenMeters },
                coversSewn = wSewing.sumOf { it.coversReturned }
            )
        }

        val last7DaysChart = (6 downTo 0).map { daysAgo ->
            val d = today.minusDays(daysAgo.toLong())
            val daySales = saleChecks.filter { epochToLocalDate(it.sale.dateEpochMillis, zone) == d }
            DailyMetricPoint(
                date = d,
                label = d.format(shortDayFmt),
                sales = daySales.sumOf { it.total },
                profit = daySales.sumOf { it.profit }
            )
        }

        fun buildDashboard(period: DashboardPeriod): DashboardSummary {
            val fromDate: LocalDate? = when (period) {
                DashboardPeriod.TODAY -> today
                DashboardPeriod.WEEK -> today.minusDays(6)
                DashboardPeriod.MONTH -> today.minusDays(29)
                DashboardPeriod.ALL -> null
            }
            fun inRange(millis: Long): Boolean {
                if (fromDate == null) return true
                val d = epochToLocalDate(millis, zone)
                return !d.isBefore(fromDate) && !d.isAfter(today)
            }

            val fSales = saleChecks.filter { inRange(it.sale.dateEpochMillis) }
            val fExpenses = expenses.filter { inRange(it.dateEpochMillis) }
            val fWorkerPays = workerPays.filter { inRange(it.dateEpochMillis) }
            val fTransfers = transfers.filter { inRange(it.dateEpochMillis) }
            val fAdjust = adjustments.filter { inRange(it.dateEpochMillis) }

            val salesTotal = fSales.sumOf { it.total }
            val discountsTotal = fSales.sumOf { it.discount }
            val cashReceived = fSales.filter { it.sale.paymentMethod.countsAsDrawerCash }.sumOf { it.paid }
            val digitalReceived = fSales.filter { !it.sale.paymentMethod.countsAsDrawerCash }.sumOf { it.paid }
            val creditUnpaid = fSales.sumOf { it.stillOwed }
            val cogs = fSales.sumOf { it.cost }
            val grossProfit = fSales.sumOf { it.profit }
            val expensesTotal = fExpenses.sumOf { it.amount }

            val shopWorkerPay = fWorkerPays.filter {
                it.payType == WorkerPayType.SALARY ||
                    it.payType == WorkerPayType.DAILY_EXTRA ||
                    it.payType == WorkerPayType.MONTHLY_EXTRA
            }.sumOf { it.amountPaid }

            val netProfit = grossProfit - expensesTotal - shopWorkerPay

            val negativeCount = stockRows.sumOf { row ->
                listOf(row.storageNow, row.shop1Now, row.shop2Now, row.totalNow).count { it < 0.0 }
            }

            val locList = listOf(
                LocationCodes.STORAGE to settings.storageName,
                LocationCodes.SHOP_1 to settings.shop1Name,
                LocationCodes.SHOP_2 to settings.shop2Name,
                LocationCodes.GENERAL to settings.generalExpenseName
            ).map { (code, name) ->
                val lSales = fSales.filter { it.sale.locationCode == code }.sumOf { it.total }
                val lProfit = fSales.filter { it.sale.locationCode == code }.sumOf { it.profit }
                val lExp = fExpenses.filter { it.locationCode == code }.sumOf { it.amount }
                val items = when (code) {
                    LocationCodes.STORAGE -> stockRows.sumOf { it.storageNow }
                    LocationCodes.SHOP_1 -> stockRows.sumOf { it.shop1Now }
                    LocationCodes.SHOP_2 -> stockRows.sumOf { it.shop2Now }
                    else -> 0.0
                }
                val sVal = when (code) {
                    LocationCodes.STORAGE -> stockRows.sumOf { it.storageValue }
                    LocationCodes.SHOP_1 -> stockRows.sumOf { it.shop1Value }
                    LocationCodes.SHOP_2 -> stockRows.sumOf { it.shop2Value }
                    else -> 0.0
                }
                LocationPeriodStats(
                    locationCode = code,
                    displayName = name,
                    sales = lSales,
                    profitOnSales = lProfit,
                    expenses = lExp,
                    net = lProfit - lExp,
                    itemsInStock = items,
                    stockValueAtCost = sVal,
                    movedInPeriod = fTransfers.filter { it.toLocationCode == code }.sumOf { it.qty },
                    movedOutPeriod = fTransfers.filter { it.fromLocationCode == code }.sumOf { it.qty }
                )
            }

            val topProducts = fSales
                .groupBy { it.displayItemName }
                .map { (name, items) ->
                    TopProductStat(
                        name = name,
                        qtySold = items.sumOf { it.sale.qty },
                        revenue = items.sumOf { it.total },
                        profit = items.sumOf { it.profit }
                    )
                }
                .sortedByDescending { it.revenue }
                .take(5)

            return DashboardSummary(
                salesTotal = salesTotal,
                discountsTotal = discountsTotal,
                cashReceivedFromSales = cashReceived,
                digitalReceivedFromSales = digitalReceived,
                soldOnCreditUnpaid = creditUnpaid,
                costOfGoodsSold = cogs,
                grossProfit = grossProfit,
                expensesTotal = expensesTotal,
                shopWorkerPayTotal = shopWorkerPay,
                netProfit = netProfit,
                customersOweYou = debtRows.sumOf { it.theyOweMe },
                youOweSuppliers = debtRows.sumOf { it.iOweThem },
                stillOwedToWorkers = workerRows.filter { it.stillOwed > 0.0 }.sumOf { it.stillOwed },
                cashPaidToWorkersAll = fWorkerPays.sumOf { it.amountPaid },
                piecePayAndAdvancesPaid = fWorkerPays.filter {
                    it.payType == WorkerPayType.PIECE_PAY || it.payType == WorkerPayType.ADVANCE
                }.sumOf { it.amountPaid },
                stockValueAtCost = stockRows.sumOf { it.stockValueAtCost },
                lowProductCount = stockRows.count { it.isLow },
                transfersWithProblems = transferChecks.count { !it.isOk },
                salesWithStockProblems = saleChecks.count { !it.isOk },
                negativeStockCount = negativeCount,
                refillNeededCount = stockRows.count { it.sendToShop1 > 0.0 || it.sendToShop2 > 0.0 },
                damagedOrLostQty = -fAdjust.filter { it.qtyChange < 0.0 }.sumOf { it.qtyChange },
                locationStats = locList,
                topProducts = topProducts
            )
        }

        return BusinessSnapshot(
            settings = settings,
            workers = workers,
            products = products,
            parties = parties,
            sales = sales,
            materials = materials,
            purchases = purchases,
            sewingLogs = sewingLogs,
            productionLogs = productionLogs,
            transfers = transfers,
            adjustments = adjustments,
            debtPayments = debtPayments,
            expenses = expenses,
            workerPays = workerPays,
            dailyClosings = dailyClosings,
            costing = costing,
            stockRows = stockRows,
            debtRows = debtRows,
            workerRows = workerRows,
            transferChecks = transferChecks,
            saleChecks = saleChecks,
            last7DaysChart = last7DaysChart,
            dashboardToday = buildDashboard(DashboardPeriod.TODAY),
            dashboard7Days = buildDashboard(DashboardPeriod.WEEK),
            dashboard30Days = buildDashboard(DashboardPeriod.MONTH),
            dashboardAllTime = buildDashboard(DashboardPeriod.ALL)
        )
    }
}

package com.homegoods.tracker.domain

import com.homegoods.tracker.data.local.entity.*
import com.homegoods.tracker.data.local.migration.V3Conversion
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Pure Kotlin profit & salary calculation module.
 *
 * Exact formulas:
 *   netSales = qty * price - discount
 *   grossProfit = netSales - costOfUnitsSold  (excludes UNKNOWN-cost sales)
 *   netProfit = grossProfit - expenses - salaries - damagedOrLostStock - cashShortages - writtenOffDebts
 *
 * Piece pay is already inside pillow cost and is NEVER subtracted twice.
 */
object ProfitEngine {

    /**
     * Spreads monthly salary by day from [WorkerEntity.startDate] through [asOfDate] inclusive
     * (using a 30-day month basis). Falls back to [WorkerEntity.legacyMonthsWorked] only for
     * migrated v3 workers without a `startDate`.
     */
    fun workerEarnedSalarySantim(worker: WorkerEntity, asOfDate: LocalDate = LocalDate.now()): Long {
        if (worker.baseMonthlySalarySantim <= 0L) return 0L
        val startIso = worker.startDate
        if (!startIso.isNullOrBlank()) {
            val start = runCatching { LocalDate.parse(startIso) }.getOrNull() ?: return 0L
            if (start.isAfter(asOfDate)) return 0L
            val daysInclusive = ChronoUnit.DAYS.between(start, asOfDate) + 1L
            return Units.roundHalfAwayFromZero(
                (worker.baseMonthlySalarySantim.toDouble() * daysInclusive.toDouble()) / 30.0
            )
        }
        return Units.roundHalfAwayFromZero(worker.baseMonthlySalarySantim.toDouble() * worker.legacyMonthsWorked)
    }

    /** Value of damaged/lost stock adjustments in santim (positive number = loss). */
    fun damagedOrLostValueSantim(
        adjustments: List<AdjustmentEntity>,
        unitCostMap: Map<Long, Double>
    ): Long = adjustments
        .filter {
            it.qtyChange < 0.0 && (it.kind == V3Conversion.ADJ_KIND_DAMAGED || it.kind == V3Conversion.ADJ_KIND_LOST)
        }
        .sumOf { adj ->
            val unitCostSantim = adj.unitCostSnapshotSantim?.takeIf { it > 0L }
                ?: adj.productId?.let { id -> unitCostMap[id]?.let { Units.birrToSantim(it) } }
                ?: 0L
            Units.roundHalfAwayFromZero((-adj.qtyChange) * unitCostSantim.toDouble())
        }

    /** Sum of negative cash drawer variances (shortages) in santim (positive number = loss). */
    fun cashShortagesSantim(closings: List<DailyCashClosingEntity>): Long =
        closings.filter { it.varianceSantim < 0L }.sumOf { -it.varianceSantim }

    /** Sum of written-off debts in santim (positive number = loss). */
    fun writtenOffDebtsSantim(debtPayments: List<DebtPaymentEntity>): Long =
        debtPayments.filter { it.isWriteOff }.sumOf { it.amountSantim }
}

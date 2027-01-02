package com.homegoods.tracker.domain

import kotlin.math.ceil
import kotlin.math.floor

/**
 * Pure Kotlin planning & decision helpers:
 * - Break-even / money-back pillow count
 * - Optimal 2-pillow production split under shared cotton and per-kind cloth/covers
 * - Target-margin price helper
 * - Replacement-cost warning check
 * - Run-out forecast (requires >= 14 days of data)
 */
object PlanningEngine {

    data class PillowPlanInput(
        val name: String,
        val cottonKg: Double,
        val profitPerUnit: Double,
        val maxFromClothAndCovers: Int
    )

    data class TwoTypeSplitResult(
        val qtyA: Int,
        val qtyB: Int,
        val cottonUsedKg: Double,
        val expectedProfit: Double,
        val limitingFactor: String
    )

    /** Selling price minus cover cost minus filling pay = contribution toward cotton per pillow. */
    fun contributionTowardCottonSantim(
        sellingPriceSantim: Long,
        coverCostSantim: Long,
        fillingPaySantim: Long
    ): Long = sellingPriceSantim - coverCostSantim - fillingPaySantim

    /** Whole pillows needed to recover [investedSantim] at [contributionPerPillowSantim] each. */
    fun pillowsToBreakEven(investedSantim: Long, contributionPerPillowSantim: Long): Int {
        if (investedSantim <= 0L || contributionPerPillowSantim <= 0L) return 0
        return ceil(investedSantim.toDouble() / contributionPerPillowSantim.toDouble()).toInt()
    }

    /** Recommended selling price for a given [targetMarginPercent] (0..95). */
    fun priceForTargetMarginSantim(unitCostSantim: Long, targetMarginPercent: Double): Long {
        if (unitCostSantim <= 0L) return 0L
        val m = (targetMarginPercent / 100.0).coerceIn(0.0, 0.95)
        return Units.roundHalfAwayFromZero(unitCostSantim.toDouble() / (1.0 - m))
    }

    /** True when the current selling price is below the replacement cost at newest batch prices. */
    fun isBelowReplacementCost(sellingPriceSantim: Long, replacementUnitCostSantim: Long): Boolean =
        replacementUnitCostSantim > 0L && sellingPriceSantim < replacementUnitCostSantim

    /**
     * Tries every whole-number split `(a, b)` of two pillow types within shared cotton
     * and each type's cloth + cover limit. Picks the highest expected profit.
     */
    fun bestTwoTypeSplit(
        cottonKgAvailable: Double,
        typeA: PillowPlanInput,
        typeB: PillowPlanInput
    ): TwoTypeSplitResult {
        val safeCotton = cottonKgAvailable.coerceAtLeast(0.0)
        val maxA = if (typeA.cottonKg > 0.0) {
            minOf(typeA.maxFromClothAndCovers.coerceAtLeast(0), floor(safeCotton / typeA.cottonKg).toInt())
        } else 0

        var bestA = 0
        var bestB = 0
        var bestProfit = Double.NEGATIVE_INFINITY
        var bestCottonUsed = 0.0

        for (a in 0..maxA) {
            val cottonLeft = (safeCotton - a * typeA.cottonKg).coerceAtLeast(0.0)
            val maxB = if (typeB.cottonKg > 0.0) {
                minOf(typeB.maxFromClothAndCovers.coerceAtLeast(0), floor(cottonLeft / typeB.cottonKg).toInt())
            } else 0
            // Try max B for this A (assuming non-negative profit; also check 0 if profit negative)
            val candidateBs = if (typeB.profitPerUnit >= 0.0) listOf(maxB) else listOf(0)
            for (b in candidateBs) {
                val profit = a * typeA.profitPerUnit + b * typeB.profitPerUnit
                if (profit > bestProfit) {
                    bestProfit = profit
                    bestA = a
                    bestB = b
                    bestCottonUsed = a * typeA.cottonKg + b * typeB.cottonKg
                }
            }
        }

        val hitCottonLimit = typeA.cottonKg > 0.0 && (safeCotton - bestCottonUsed) < minOf(typeA.cottonKg, typeB.cottonKg.takeIf { it > 0 } ?: typeA.cottonKg)
        val limiting = when {
            safeCotton <= 0.0 -> "Cotton"
            bestA == typeA.maxFromClothAndCovers && bestB == typeB.maxFromClothAndCovers -> "Cloth & covers for both types"
            hitCottonLimit -> "Cotton"
            bestA == typeA.maxFromClothAndCovers -> "${typeA.name} cloth & covers"
            bestB == typeB.maxFromClothAndCovers -> "${typeB.name} cloth & covers"
            else -> "Cotton"
        }

        return TwoTypeSplitResult(
            qtyA = bestA,
            qtyB = bestB,
            cottonUsedKg = bestCottonUsed,
            expectedProfit = if (bestProfit.isFinite()) bestProfit else 0.0,
            limitingFactor = limiting
        )
    }

    /**
     * Forecast days until stock runs out based on usage over [daysOfData].
     * With under 14 days of data, returns `"Not enough data yet"`.
     */
    fun forecastRunOutDays(remainingQty: Double, usedOverPeriod: Double, daysOfData: Int): String {
        if (daysOfData < 14) return "Not enough data yet"
        if (remainingQty <= 0.0) return "0 days left"
        if (usedOverPeriod <= 0.0) return "No recent usage"
        val perDay = usedOverPeriod / daysOfData.toDouble()
        val daysLeft = floor(remainingQty / perDay).toInt()
        return "$daysLeft days left"
    }
}

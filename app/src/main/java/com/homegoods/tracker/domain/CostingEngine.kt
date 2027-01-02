package com.homegoods.tracker.domain

import com.homegoods.tracker.data.local.entity.BatchAllocationEntity
import com.homegoods.tracker.data.local.entity.MaterialKind
import com.homegoods.tracker.data.local.entity.MaterialPurchaseEntity
import com.homegoods.tracker.data.local.entity.RecipeVersionEntity
import kotlin.math.abs

data class FifoAllocationResult(
    val allocations: List<BatchAllocationEntity>,
    val totalCostSantim: Long,
    val allocatedGrams: Long,
    val unallocatedGrams: Long
)

data class CottonVarianceResult(
    val expectedGrams: Long,
    val actualGrams: Long,
    val varianceGrams: Long,
    val varianceKg: Double,
    val varianceCostSantim: Long
)

/**
 * Pure Kotlin FIFO costing & variance calculator.
 * All money is integer santim (Long), weight is integer grams (Long), length is integer mm (Long).
 */
object CostingEngine {

    /**
     * Landed cost per kg in santim: (purchase price + transport + loading + other fees) / kg.
     * Returns 0 if weight is non-positive.
     */
    fun landedCostPerKgSantim(batch: MaterialPurchaseEntity): Long {
        if (batch.qtyGrams <= 0L) return 0L
        return Units.roundHalfAwayFromZero(
            (batch.landedCostSantim.toDouble() * Units.GRAMS_PER_KG) / batch.qtyGrams.toDouble()
        )
    }

    /** Exact cotton cost in santim for [grams] at [costPerKgSantim]. */
    fun cottonCostForGramsSantim(costPerKgSantim: Long, grams: Long): Long {
        if (costPerKgSantim <= 0L || grams <= 0L) return 0L
        return Units.roundHalfAwayFromZero(
            (costPerKgSantim.toDouble() * grams.toDouble()) / Units.GRAMS_PER_KG.toDouble()
        )
    }

    /** Exact cost in santim for [takeGrams] pulled from a [batch]. */
    fun costForGramsFromBatchSantim(batch: MaterialPurchaseEntity, takeGrams: Long): Long {
        if (batch.qtyGrams <= 0L || takeGrams <= 0L) return 0L
        return Units.roundHalfAwayFromZero(
            (batch.landedCostSantim.toDouble() * takeGrams.toDouble()) / batch.qtyGrams.toDouble()
        )
    }

    /**
     * Allocates [neededGrams] of cotton across [batches] oldest-first (FIFO),
     * or from [explicitBatchId] when specified. Never silently invents a price.
     */
    fun allocateCottonFifo(
        batches: List<MaterialPurchaseEntity>,
        neededGrams: Long,
        explicitBatchId: Long?,
        targetType: String,
        targetId: Long,
        businessDate: String,
        alreadyUsedByBatchId: Map<Long, Long> = emptyMap()
    ): FifoAllocationResult {
        if (neededGrams <= 0L) {
            return FifoAllocationResult(emptyList(), 0L, 0L, 0L)
        }
        val sorted = batches
            .filter { it.materialKind.normalized == MaterialKind.COTTON }
            .sortedWith(compareBy({ it.businessDate }, { it.dateEpochMillis }, { it.id }))

        val allocations = mutableListOf<BatchAllocationEntity>()
        var remaining = neededGrams
        var totalCost = 0L

        val explicit = explicitBatchId?.let { id -> sorted.firstOrNull { it.id == id } }
        if (explicit != null) {
            val cost = costForGramsFromBatchSantim(explicit, neededGrams)
            allocations += BatchAllocationEntity(
                sourceType = "MATERIAL",
                sourceBatchId = explicit.id,
                targetType = targetType,
                targetId = targetId,
                qtyGrams = neededGrams,
                costSantim = cost,
                businessDate = businessDate
            )
            return FifoAllocationResult(allocations, cost, neededGrams, 0L)
        }

        for (b in sorted) {
            if (remaining <= 0L) break
            val used = alreadyUsedByBatchId[b.id] ?: 0L
            val available = (b.qtyGrams - used).coerceAtLeast(0L)
            if (available <= 0L) continue
            val take = minOf(remaining, available)
            val cost = costForGramsFromBatchSantim(b, take)
            allocations += BatchAllocationEntity(
                sourceType = "MATERIAL",
                sourceBatchId = b.id,
                targetType = targetType,
                targetId = targetId,
                qtyGrams = take,
                costSantim = cost,
                businessDate = businessDate
            )
            totalCost += cost
            remaining -= take
        }

        return FifoAllocationResult(
            allocations = allocations,
            totalCostSantim = totalCost,
            allocatedGrams = neededGrams - remaining,
            unallocatedGrams = remaining
        )
    }

    /**
     * Cover cost per good cover = (cloth cost used + sewing pay) / good covers.
     */
    fun coverCostPerGoodUnitSantim(
        clothCostUsedSantim: Long,
        sewingPaySantim: Long,
        goodCovers: Double
    ): Long {
        if (goodCovers <= 0.0) return 0L
        return Units.roundHalfAwayFromZero((clothCostUsedSantim + sewingPaySantim).toDouble() / goodCovers)
    }

    /**
     * Pillow cost per good pillow = (cost of covers used + cotton used at FIFO cost + filling pay) / good pillows.
     */
    fun pillowCostPerGoodUnitSantim(
        coversCostSantim: Long,
        cottonFifoCostSantim: Long,
        fillingPaySantim: Long,
        goodPillows: Double
    ): Long {
        if (goodPillows <= 0.0) return 0L
        return Units.roundHalfAwayFromZero(
            (coversCostSantim + cottonFifoCostSantim + fillingPaySantim).toDouble() / goodPillows
        )
    }

    /**
     * Cotton variance = actual - (goodPillows * recipeGramsPerUnit).
     * Positive variance means cotton over-use (loss).
     */
    fun computeCottonVariance(
        goodPillows: Double,
        recipeGramsPerUnit: Long,
        actualCottonGrams: Long,
        costPerKgSantim: Long
    ): CottonVarianceResult {
        val expected = if (goodPillows > 0.0 && recipeGramsPerUnit > 0L) {
            Units.roundHalfAwayFromZero(goodPillows * recipeGramsPerUnit.toDouble())
        } else 0L
        val variance = actualCottonGrams - expected
        val cost = Units.roundHalfAwayFromZero(
            (variance.toDouble() * costPerKgSantim.toDouble()) / Units.GRAMS_PER_KG.toDouble()
        )
        return CottonVarianceResult(
            expectedGrams = expected,
            actualGrams = actualCottonGrams,
            varianceGrams = variance,
            varianceKg = Units.gramsToKg(variance),
            varianceCostSantim = cost
        )
    }

    /**
     * Returns the recipe version active on [businessDate] (latest with effectiveFromDate <= businessDate).
     */
    fun resolveRecipeForDate(
        versions: List<RecipeVersionEntity>,
        productId: Long,
        businessDate: String
    ): RecipeVersionEntity? = versions
        .filter { it.productId == productId && it.effectiveFromDate <= businessDate }
        .maxByOrNull { it.effectiveFromDate }

    /** Helper to check whether a floating-point difference is effectively zero. */
    fun isZero(value: Double): Boolean = abs(value) < 0.0001
}

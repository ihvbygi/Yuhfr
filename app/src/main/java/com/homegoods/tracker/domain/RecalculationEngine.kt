package com.homegoods.tracker.domain

import com.homegoods.tracker.data.local.entity.*
import com.homegoods.tracker.data.local.migration.V3Conversion

data class SaleCostChange(
    val saleId: Long,
    val receiptNumber: String,
    val oldUnitCostSantim: Long?,
    val newUnitCostSantim: Long?,
    val oldCostStatus: String,
    val newCostStatus: String,
    val profitDeltaSantim: Long
)

data class RecalculationImpact(
    val affectedSalesCount: Int,
    val profitChangeSantim: Long,
    val saleChanges: List<SaleCostChange>,
    val allocations: List<BatchAllocationEntity>
) {
    val profitChangeBirr: Double get() = Units.santimToBirr(profitChangeSantim)

    /** Plain-language message suitable for the owner confirmation dialog. */
    fun summaryMessage(currencySymbol: String = "Br"): String {
        val sign = if (profitChangeSantim >= 0L) "+" else ""
        val delta = String.format("%.2f", profitChangeBirr)
        return "This changes $affectedSalesCount sale${if (affectedSalesCount == 1) "" else "s"}, profit $sign$delta $currencySymbol"
    }
}

/**
 * Pure Kotlin chronological FIFO allocation & recalculation engine.
 *
 * Responsibilities:
 * - Builds exact `BatchAllocationEntity` rows for sewing -> cloth, filling -> cotton, and sales -> resale lots.
 * - Resolves pillow recipe weights by `businessDate` from `recipe_versions`.
 * - Marks sales recorded before sufficient stock exists as `ESTIMATED`.
 * - Keeps migrated `SAVED` sale costs unchanged unless explicitly included in `recalculateSavedSaleIds`
 *   or linked to an explicitly corrected `correctedPurchaseBatchIds` / `correctedMaterialBatchIds`.
 * - Produces a `RecalculationImpact` containing affected sale count and exact santim profit delta.
 */
object RecalculationEngine {

    /**
     * Checks whether at least [qtyNeeded] units of [productId] exist on or before [businessDate].
     * Two-step WIP (`status == "GIVEN"`) does NOT count as available finished stock.
     */
    fun hasStockOnDate(
        productId: Long,
        businessDate: String,
        qtyNeeded: Double,
        purchases: List<ProductPurchaseEntity>,
        productionLogs: List<ProductionEntity>,
        sales: List<SaleEntity>,
        adjustments: List<AdjustmentEntity> = emptyList(),
        excludeSaleId: Long? = null
    ): Boolean {
        val bought = purchases
            .filter { it.productId == productId && it.businessDate <= businessDate }
            .sumOf { it.qty }
        val made = productionLogs
            .filter {
                it.productId == productId &&
                    it.businessDate <= businessDate &&
                    it.status != V3Conversion.WORK_STATUS_GIVEN
            }
            .sumOf { it.pillowsMade }
        val sold = sales
            .filter {
                it.productId == productId &&
                    it.businessDate <= businessDate &&
                    (excludeSaleId == null || it.id != excludeSaleId)
            }
            .sumOf { it.qty }
        val adj = adjustments
            .filter { it.productId == productId && it.businessDate <= businessDate }
            .sumOf { it.qtyChange }
        return (bought + made - sold + adj) + 0.0001 >= qtyNeeded
    }

    /**
     * Runs a full chronological FIFO pass and returns both the generated `batch_allocations`
     * and the exact impact on sales/profit for confirmation dialogs.
     */
    fun recompute(
        materials: List<MaterialPurchaseEntity>,
        purchases: List<ProductPurchaseEntity>,
        sewingLogs: List<SewingEntity>,
        productionLogs: List<ProductionEntity>,
        sales: List<SaleEntity>,
        products: List<ProductEntity>,
        recipeVersions: List<RecipeVersionEntity> = emptyList(),
        adjustments: List<AdjustmentEntity> = emptyList(),
        preserveSavedCosts: Boolean = true,
        correctedPurchaseBatchIds: Set<Long> = emptySet(),
        recalculateSavedSaleIds: Set<Long> = emptySet()
    ): RecalculationImpact {
        val productMap = products.associateBy { it.id }
        val allocations = mutableListOf<BatchAllocationEntity>()

        // Track remaining quantities per material batch (grams for kg batches, mm for legacy meter batches)
        val sortedMaterials = materials.sortedWith(compareBy({ it.businessDate }, { it.dateEpochMillis }, { it.id }))
        val usedCottonGramsByBatch = mutableMapOf<Long, Long>()
        val usedClothGramsByBatch = mutableMapOf<Long, Long>()
        val usedClothMmByBatch = mutableMapOf<Long, Long>()

        // 1. Allocate Sewing logs -> Cloth batches (FIFO or explicit)
        val sortedSewing = sewingLogs.sortedWith(compareBy({ it.businessDate }, { it.dateEpochMillis }, { it.id }))
        for (sew in sortedSewing) {
            val normKind = sew.clothKind.normalized
            val candidates = sortedMaterials.filter { it.materialKind.normalized == normKind }
            val explicit = sew.clothBatchId?.let { id -> candidates.firstOrNull { it.id == id } }
            val targets = if (explicit != null) listOf(explicit) else candidates
            val neededGrams = sew.clothKgUsedGrams?.takeIf { it > 0L } ?: 0L
            val neededMm = sew.clothGivenMm.coerceAtLeast(0L)

            if (neededGrams > 0L) {
                var rem = neededGrams
                for (b in targets) {
                    if (rem <= 0L) break
                    val avail = if (explicit != null) rem else (b.qtyGrams - (usedClothGramsByBatch[b.id] ?: 0L)).coerceAtLeast(0L)
                    if (avail <= 0L) continue
                    val take = minOf(rem, avail)
                    val cost = CostingEngine.costForGramsFromBatchSantim(b, take)
                    allocations += BatchAllocationEntity(
                        sourceType = "MATERIAL",
                        sourceBatchId = b.id,
                        targetType = "SEWING",
                        targetId = sew.id,
                        qtyGrams = take,
                        costSantim = cost,
                        businessDate = sew.businessDate
                    )
                    usedClothGramsByBatch[b.id] = (usedClothGramsByBatch[b.id] ?: 0L) + take
                    rem -= take
                }
            } else if (neededMm > 0L) {
                var remMm = neededMm
                for (b in targets) {
                    if (remMm <= 0L) break
                    val batchMmTotal = b.qtyMm ?: b.totalMmEstimate ?: 0L
                    val availMm = if (explicit != null) remMm else (batchMmTotal - (usedClothMmByBatch[b.id] ?: 0L)).coerceAtLeast(0L)
                    if (availMm <= 0L) continue
                    val takeMm = minOf(remMm, availMm)
                    val cost = if (batchMmTotal > 0L) {
                        Units.roundHalfAwayFromZero((b.landedCostSantim.toDouble() * takeMm.toDouble()) / batchMmTotal.toDouble())
                    } else 0L
                    allocations += BatchAllocationEntity(
                        sourceType = "MATERIAL",
                        sourceBatchId = b.id,
                        targetType = "SEWING",
                        targetId = sew.id,
                        qtyMm = takeMm,
                        costSantim = cost,
                        businessDate = sew.businessDate
                    )
                    usedClothMmByBatch[b.id] = (usedClothMmByBatch[b.id] ?: 0L) + takeMm
                    remMm -= takeMm
                }
            }
        }

        // 2. Allocate Production logs -> Cotton batches (FIFO or explicit), honoring recipe versions by date
        val sortedProd = productionLogs.sortedWith(compareBy({ it.businessDate }, { it.dateEpochMillis }, { it.id }))
        val pillowCostById = mutableMapOf<Long, Long>()
        for (prod in sortedProd) {
            val recipe = CostingEngine.resolveRecipeForDate(recipeVersions, prod.productId, prod.businessDate)
            val fallbackRecipeGrams = recipe?.cottonGramsPerUnit
                ?: productMap[prod.productId]?.cottonGramsPerUnit
                ?: 0L
            val actualGrams = if (prod.cottonGivenGrams > 0L) {
                prod.cottonGivenGrams
            } else if (prod.pillowsMade > 0.0 && fallbackRecipeGrams > 0L) {
                Units.roundHalfAwayFromZero(prod.pillowsMade * fallbackRecipeGrams.toDouble())
            } else 0L

            val fifo = CostingEngine.allocateCottonFifo(
                batches = sortedMaterials,
                neededGrams = actualGrams,
                explicitBatchId = prod.cottonBatchId,
                targetType = "PRODUCTION",
                targetId = prod.id,
                businessDate = prod.businessDate,
                alreadyUsedByBatchId = usedCottonGramsByBatch
            )
            allocations += fifo.allocations
            fifo.allocations.forEach { alloc ->
                usedCottonGramsByBatch[alloc.sourceBatchId] =
                    (usedCottonGramsByBatch[alloc.sourceBatchId] ?: 0L) + alloc.qtyGrams
            }

            if (prod.pillowsMade > 0.0 && prod.status != V3Conversion.WORK_STATUS_GIVEN) {
                val fillingPay = Units.roundHalfAwayFromZero(prod.pillowsMade * prod.ratePerPieceUsedSantim.toDouble())
                val coverCost = (prod.coverCostSnapshotSantim ?: 0L) * prod.pillowsMade
                val unitCost = CostingEngine.pillowCostPerGoodUnitSantim(
                    coversCostSantim = Units.roundHalfAwayFromZero(coverCost),
                    cottonFifoCostSantim = fifo.totalCostSantim,
                    fillingPaySantim = fillingPay,
                    goodPillows = prod.pillowsMade
                )
                if (unitCost > 0L) {
                    pillowCostById[prod.productId] = unitCost
                }
            }
        }

        // 3. Allocate Sales -> Product purchase lots (FIFO or explicit) & compute impact on sales
        val sortedPurchases = purchases.sortedWith(compareBy({ it.businessDate }, { it.dateEpochMillis }, { it.id }))
        val usedUnitsByPurchase = mutableMapOf<Long, Double>()
        val saleChanges = mutableListOf<SaleCostChange>()
        var totalProfitDeltaSantim = 0L

        val sortedSales = sales.sortedWith(compareBy({ it.businessDate }, { it.dateEpochMillis }, { it.id }))
        for (sale in sortedSales) {
            val product = sale.productId?.let { productMap[it] }
            val isResale = product != null && product.type == ProductType.BOUGHT
            val allocatedPurchaseIds = mutableSetOf<Long>()
            var fifoCostSantim = 0L
            var fifoAllocatedQty = 0.0

            if (isResale && sale.qty > 0.0) {
                val candidates = sortedPurchases.filter {
                    it.productId == sale.productId && it.businessDate <= sale.businessDate
                }
                val explicit = sale.purchaseBatchId?.let { id -> candidates.firstOrNull { it.id == id } }
                val targets = if (explicit != null) listOf(explicit) else candidates
                var rem = sale.qty

                for (pur in targets) {
                    if (rem <= 0.0001) break
                    val avail = (pur.qty - (usedUnitsByPurchase[pur.id] ?: 0.0)).coerceAtLeast(0.0)
                    if (avail <= 0.0001) continue
                    val take = minOf(rem, avail)
                    val cost = if (pur.qty > 0.0) {
                        Units.roundHalfAwayFromZero((pur.landedCostSantim.toDouble() * take) / pur.qty)
                    } else 0L
                    allocations += BatchAllocationEntity(
                        sourceType = "PRODUCT_PURCHASE",
                        sourceBatchId = pur.id,
                        targetType = "SALE",
                        targetId = sale.id,
                        qtyUnits = take,
                        costSantim = cost,
                        businessDate = sale.businessDate
                    )
                    usedUnitsByPurchase[pur.id] = (usedUnitsByPurchase[pur.id] ?: 0.0) + take
                    allocatedPurchaseIds += pur.id
                    fifoCostSantim += cost
                    fifoAllocatedQty += take
                    rem -= take
                }
            }

            // Decide whether this sale's saved cost should stay protected (migration preservation)
            val explicitlyAffected =
                sale.id in recalculateSavedSaleIds ||
                    (sale.purchaseBatchId != null && sale.purchaseBatchId in correctedPurchaseBatchIds) ||
                    allocatedPurchaseIds.any { it in correctedPurchaseBatchIds }

            val keepExistingSavedCost =
                preserveSavedCosts &&
                    sale.costStatus == V3Conversion.COST_STATUS_SAVED &&
                    sale.unitCostSnapshotSantim != null &&
                    !explicitlyAffected

            if (keepExistingSavedCost) continue

            val newUnitCostSantim: Long?
            val newStatus: String
            when {
                isResale && fifoAllocatedQty + 0.0001 >= sale.qty && sale.qty > 0.0 -> {
                    newUnitCostSantim = Units.roundHalfAwayFromZero(fifoCostSantim.toDouble() / sale.qty)
                    newStatus = V3Conversion.COST_STATUS_SAVED
                }
                isResale && sale.qty > 0.0 -> {
                    // Sale recorded before enough stock existed -> mark ESTIMATED
                    newUnitCostSantim = sale.unitCostSnapshotSantim
                        ?: product?.manualCostSantim?.takeIf { it > 0L }
                    newStatus = V3Conversion.COST_STATUS_ESTIMATED
                }
                product != null && product.type == ProductType.MADE -> {
                    val hasStock = hasStockOnDate(
                        productId = product.id,
                        businessDate = sale.businessDate,
                        qtyNeeded = sale.qty,
                        purchases = sortedPurchases,
                        productionLogs = sortedProd,
                        sales = sortedSales,
                        adjustments = adjustments
                    )
                    newUnitCostSantim = pillowCostById[product.id]
                        ?: sale.unitCostSnapshotSantim
                        ?: product.manualCostSantim?.takeIf { it > 0L }
                    newStatus = if (hasStock && newUnitCostSantim != null) {
                        V3Conversion.COST_STATUS_SAVED
                    } else if (newUnitCostSantim != null) {
                        V3Conversion.COST_STATUS_ESTIMATED
                    } else {
                        V3Conversion.COST_STATUS_UNKNOWN
                    }
                }
                else -> {
                    newUnitCostSantim = sale.unitCostSnapshotSantim
                    newStatus = if (newUnitCostSantim != null) V3Conversion.COST_STATUS_SAVED else V3Conversion.COST_STATUS_UNKNOWN
                }
            }

            if (newUnitCostSantim != sale.unitCostSnapshotSantim || newStatus != sale.costStatus) {
                val oldTotalCost = sale.unitCostSnapshotSantim?.let { Units.roundHalfAwayFromZero(it.toDouble() * sale.qty) } ?: 0L
                val newTotalCost = newUnitCostSantim?.let { Units.roundHalfAwayFromZero(it.toDouble() * sale.qty) } ?: 0L
                val profitDelta = oldTotalCost - newTotalCost // lower cost -> higher profit
                totalProfitDeltaSantim += profitDelta
                saleChanges += SaleCostChange(
                    saleId = sale.id,
                    receiptNumber = sale.receiptNumber,
                    oldUnitCostSantim = sale.unitCostSnapshotSantim,
                    newUnitCostSantim = newUnitCostSantim,
                    oldCostStatus = sale.costStatus,
                    newCostStatus = newStatus,
                    profitDeltaSantim = profitDelta
                )
            }
        }

        return RecalculationImpact(
            affectedSalesCount = saleChanges.size,
            profitChangeSantim = totalProfitDeltaSantim,
            saleChanges = saleChanges,
            allocations = allocations
        )
    }
}

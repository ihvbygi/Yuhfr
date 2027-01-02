package com.homegoods.tracker.domain

import com.homegoods.tracker.data.local.entity.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.floor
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

data class ClothTypeSummary(
    val kind: MaterialKind,
    val boughtKg: Double,
    val boughtMetersEst: Double,
    val totalCost: Double,
    val avgCostPerKg: Double,
    val avgCostPerMeter: Double,
    val latestCostPerKg: Double,
    val priceChangePercent: Double?,
    val usedKg: Double,
    val usedMeters: Double,
    val coversReturned: Double,
    val sewingFeesTotal: Double,
    val remainingKg: Double,
    val remainingMetersEst: Double,
    val actualMetersPerCover: Double,
    val actualCoversPerKg: Double,
    val clothCostPerCover: Double,
    val sewingFeePerCover: Double,
    val costPerCover: Double,
    val estimatedMoreCovers: Double,
    val effectiveMetersPerKg: Double
)

data class MaterialBatchStat(
    val purchase: MaterialPurchaseEntity,
    val displayBatchCode: String,
    val kind: MaterialKind,
    val qtyBought: Double,
    val purchaseUnit: String,
    val unitCost: Double,
    val previousUnitCost: Double?,
    val priceChangePercent: Double?,
    val effectiveMetersPerKg: Double,
    val totalMetersEst: Double,
    val usedQty: Double,
    val remainingQty: Double,
    val usedMeters: Double,
    val remainingMetersEst: Double,
    val usedFraction: Double,
    val coversProduced: Double,
    val pillowsProduced: Double,
    val expectedCottonKg: Double,
    val cottonVarianceKg: Double,
    val laborFeesAttributed: Double,
    val revenueAttributed: Double,
    val profitAfterWorkers: Double,
    val roiPercent: Double,
    val isExhausted: Boolean,
    val isOverdrawn: Boolean
)

data class ProductPurchaseBatchStat(
    val purchase: ProductPurchaseEntity,
    val displayBatchCode: String,
    val displayItemName: String,
    val categoryLabel: String,
    val qtyBought: Double,
    val unitCost: Double,
    val previousUnitCost: Double?,
    val priceChangePercent: Double?,
    val remainingQty: Double,
    val soldQtyAttributed: Double,
    val revenueAttributed: Double,
    val profitAttributed: Double,
    val avgSellPrice: Double,
    val marginPercent: Double
)

data class PillowTypeEconomics(
    val product: ProductEntity,
    val clothKind: MaterialKind,
    val configuredCottonKgPerUnit: Double,
    val actualCottonKgPerUnit: Double,
    val configuredMetersPerCover: Double,
    val actualMetersPerCover: Double,
    val clothCostPerCover: Double,
    val sewingFeePerCover: Double,
    val costPerCover: Double,
    val cottonCostPerKgUsed: Double,
    val cottonCostPerPillow: Double,
    val makingFeePerPillow: Double,
    val totalUnitCost: Double,
    val sellingPrice: Double,
    val grossProfitPerUnit: Double,
    val grossMarginPercent: Double,
    val breakEvenPrice: Double,
    val recommendedPrice35Pct: Double,
    val totalCoversGiven: Double,
    val totalPillowsMade: Double,
    val totalCottonExpectedKg: Double,
    val totalCottonUsedKg: Double,
    val totalCottonVarianceKg: Double,
    val totalCottonVarianceCost: Double,
    val totalMakingFees: Double,
    val totalSoldQty: Double,
    val totalRevenue: Double,
    val totalProfitAfterWorkers: Double,
    val maxMoreFromClothKg: Int,
    val maxMoreFromCovers: Int,
    val maxMoreFromCotton: Int,
    val maxCanProduceNow: Int,
    val limitingFactor: String
)

data class CostingSummary(
    val clothBoughtKg: Double,
    val clothBoughtM: Double,
    val clothCostTotal: Double,
    val avgClothPerKg: Double,
    val avgClothPerM: Double,
    val cottonBoughtKg: Double,
    val cottonCostTotal: Double,
    val avgCottonPerKg: Double,
    val latestCottonCostPerKg: Double,
    val cottonPriceChangePercent: Double?,
    val clothGivenToSewingM: Double,
    val clothUsedKgEst: Double,
    val coversReturned: Double,
    val coversGivenToProduction: Double,
    val sewingFeesTotal: Double,
    val clothCostPerCover: Double,
    val sewingFeePerCover: Double,
    val costPerCover: Double,
    val cottonGivenToWorkersKg: Double,
    val cottonExpectedTotalKg: Double,
    val cottonVarianceTotalKg: Double,
    val cottonVarianceCostTotal: Double,
    val pillowsMade: Double,
    val makingFeesTotal: Double,
    val totalPieceWorkerFees: Double,
    val cottonCostPerPillow: Double,
    val makingFeePerPillow: Double,
    val costPerFinishedPillow: Double,
    val clothInHandKg: Double,
    val clothInHandM: Double,
    val cottonInHandKg: Double,
    val coversInHand: Double,
    val whiteCloth: ClothTypeSummary,
    val colorCloth: ClothTypeSummary,
    val materialBatches: List<MaterialBatchStat>,
    val productPurchaseBatches: List<ProductPurchaseBatchStat>,
    val pillowEconomics: List<PillowTypeEconomics>
) {
    fun materialBatchesFor(kind: MaterialKind): List<MaterialBatchStat> =
        materialBatches.filter { it.kind == kind.normalized }

    fun activeClothSummary(kind: MaterialKind): ClothTypeSummary =
        if (kind.normalized == MaterialKind.CLOTH_COLOR) colorCloth else whiteCloth
}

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
    val coversSewn: Double,
    val cottonVarianceKg: Double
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
    val movedOutPeriod: Double,
    val cashCollected: Double,
    val digitalCollected: Double,
    val creditUnpaid: Double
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
    val marginPercent: Double,
    val paid: Double,
    val stillOwed: Double,
    val status: String,
    val isOk: Boolean
)

data class ShopDrawerBreakdown(
    val physicalCashExpected: Double,
    val digitalReceived: Double,
    val totalCollected: Double,
    val byMethod: Map<PaymentMethod, Double> = emptyMap()
)

data class DashboardSummary(
    val salesTotal: Double,
    val discountsTotal: Double,
    val cashReceivedFromSales: Double,
    val digitalReceivedFromSales: Double,
    val soldOnCreditUnpaid: Double,
    val costOfGoodsSold: Double,
    val grossProfit: Double,
    val profitMarginPercent: Double,
    val expensesTotal: Double,
    val shopWorkerPayTotal: Double,
    val netProfit: Double,
    val avgSaleValue: Double,
    val saleCount: Int,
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
    val pendingHandoverCount: Int,
    val pendingHandoverCash: Double,
    val paymentBreakdown: Map<PaymentMethod, Double>,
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
    fun materialById(id: Long?): MaterialPurchaseEntity? = if (id == null) null else materials.firstOrNull { it.id == id }
    fun purchaseById(id: Long?): ProductPurchaseEntity? = if (id == null) null else purchases.firstOrNull { it.id == id }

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

    fun pillowEconomicsFor(productId: Long?): PillowTypeEconomics? =
        if (productId == null) null else costing.pillowEconomics.firstOrNull { it.product.id == productId }

    fun drawerBreakdownForShopOnDate(locationCode: String, date: LocalDate): ShopDrawerBreakdown {
        val zone = ZoneId.systemDefault()
        var drawerCash = 0.0
        var digital = 0.0
        val byMethod = PaymentMethod.entries.associateWith { 0.0 }.toMutableMap()

        sales
            .filter { it.locationCode == locationCode && BusinessEngine.epochToLocalDate(it.dateEpochMillis, zone) == date }
            .forEach {
                val netTotal = (it.qty * it.priceUsed - it.discountAmount).coerceAtLeast(0.0)
                val paid = if (it.customerId == null) netTotal else it.paidAmount.coerceIn(0.0, netTotal)
                byMethod[it.paymentMethod] = (byMethod[it.paymentMethod] ?: 0.0) + paid
                if (it.paymentMethod.countsAsDrawerCash) drawerCash += paid else digital += paid
            }

        debtPayments
            .filter { it.locationCode == locationCode && BusinessEngine.epochToLocalDate(it.dateEpochMillis, zone) == date }
            .forEach {
                val party = partyById(it.partyId)
                if (party?.type == PartyType.CUSTOMER) {
                    byMethod[it.paymentMethod] = (byMethod[it.paymentMethod] ?: 0.0) + it.amount
                    if (it.paymentMethod.countsAsDrawerCash) drawerCash += it.amount else digital += it.amount
                }
            }

        return ShopDrawerBreakdown(
            physicalCashExpected = drawerCash,
            digitalReceived = digital,
            totalCollected = drawerCash + digital,
            byMethod = byMethod
        )
    }

    fun expectedCashForShopOnDate(locationCode: String, date: LocalDate): Double =
        drawerBreakdownForShopOnDate(locationCode, date).physicalCashExpected
}

/**
 * Pure business-rule calculator implementing:
 * - FIFO & weighted-average batch costing for White Cherk (Abujedi), Color Cherke, and Cotton
 * - Kg-to-meter conversion tracking for cloth (bought in kg, sewn in meters)
 * - Fixed editable cotton kg per pillow type with automatic waste/variance analytics
 * - Batch-level profit after ALL related worker piece pay (never double-subtracted!)
 * - Product purchase batch price trends & margin tracking
 * - Shop 1 (son & worker) vs Shop 2 (owner) cash handover & channel breakdown
 */
object BusinessEngine {
    private val shortDayFmt = DateTimeFormatter.ofPattern("EEE")
    private val batchDateFmt = DateTimeFormatter.ofPattern("yyMM")

    fun epochToLocalDate(millis: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

    fun generateBatchCode(prefix: String, existingCount: Int, millis: Long = System.currentTimeMillis()): String {
        val monthPart = epochToLocalDate(millis).format(batchDateFmt)
        return "$prefix-$monthPart-${(existingCount + 1).toString().padStart(2, '0')}"
    }

    private fun pctDelta(current: Double, previous: Double?): Double? {
        if (previous == null || previous <= 0.0001) return null
        return ((current - previous) / previous) * 100.0
    }

    private class MutableMaterialBatch(
        val purchase: MaterialPurchaseEntity,
        val displayCode: String,
        val kind: MaterialKind,
        val unitCost: Double,
        val previousUnitCost: Double?,
        val effectiveMetersPerKg: Double,
        val totalMetersEst: Double
    ) {
        var usedQty: Double = 0.0
        var usedMeters: Double = 0.0
        var coversProduced: Double = 0.0
        var pillowsProduced: Double = 0.0
        var expectedCottonKg: Double = 0.0
        var laborFees: Double = 0.0
        var revenue: Double = 0.0

        val remainingQty: Double get() = purchase.qty - usedQty
        val remainingMetersEst: Double get() = totalMetersEst - usedMeters
    }

    fun computeCosting(
        materials: List<MaterialPurchaseEntity>,
        sewingLogs: List<SewingEntity>,
        productionLogs: List<ProductionEntity>,
        products: List<ProductEntity> = emptyList(),
        purchases: List<ProductPurchaseEntity> = emptyList(),
        sales: List<SaleEntity> = emptyList(),
        workers: List<WorkerEntity> = emptyList(),
        settings: AppSettingsEntity = AppSettingsEntity()
    ): CostingSummary {
        val productMap = products.associateBy { it.id }
        val sortedMaterials = materials.sortedWith(compareBy({ it.dateEpochMillis }, { it.id }))
        val sortedSewing = sewingLogs.sortedWith(compareBy({ it.dateEpochMillis }, { it.id }))
        val sortedProd = productionLogs.sortedWith(compareBy({ it.dateEpochMillis }, { it.id }))

        // Build chronological batch trackers with price-change comparison vs previous batch of same kind
        val lastCostByKind = mutableMapOf<MaterialKind, Double>()
        val countByKind = mutableMapOf<MaterialKind, Int>()
        val batchTrackers = mutableListOf<MutableMaterialBatch>()

        for (m in sortedMaterials) {
            val normKind = m.materialKind.normalized
            val idx = countByKind[normKind] ?: 0
            countByKind[normKind] = idx + 1
            val code = m.batchNumber.ifBlank { generateBatchCode(normKind.batchPrefix, idx, m.dateEpochMillis) }
            val unitCost = if (m.qty > 0.0) m.totalCost / m.qty else 0.0
            val prevCost = lastCostByKind[normKind]
            lastCostByKind[normKind] = unitCost

            val isLegacyMeters = normKind.isCloth && m.purchaseUnit.equals("m", ignoreCase = true)
            val mMetersPerKg = m.metersPerKg
            val mTotalMetersEst = m.totalMetersEstimate
            val metersPerKg = when {
                !normKind.isCloth -> 0.0
                isLegacyMeters -> 1.0
                mMetersPerKg != null && mMetersPerKg > 0.0 -> mMetersPerKg
                mTotalMetersEst != null && mTotalMetersEst > 0.0 && m.qty > 0.0 -> mTotalMetersEst / m.qty
                else -> settings.metersPerKgFor(normKind)
            }
            val totalMetersEst = when {
                !normKind.isCloth -> 0.0
                isLegacyMeters -> m.qty
                mTotalMetersEst != null && mTotalMetersEst > 0.0 -> mTotalMetersEst
                else -> m.qty * metersPerKg
            }
            batchTrackers += MutableMaterialBatch(
                purchase = m,
                displayCode = code,
                kind = normKind,
                unitCost = unitCost,
                previousUnitCost = prevCost,
                effectiveMetersPerKg = metersPerKg,
                totalMetersEst = totalMetersEst
            )
        }
        val batchById = batchTrackers.associateBy { it.purchase.id }

        // Allocate Sewing Logs to Cloth Batches (explicit batch first, otherwise FIFO by cloth kind)
        var totalClothUsedKg = 0.0
        var totalClothGivenM = 0.0
        var totalCoversReturned = 0.0
        var totalSewingFees = 0.0

        val sewingCostByKind = mutableMapOf<MaterialKind, Double>()
        val sewingMetersByKind = mutableMapOf<MaterialKind, Double>()
        val sewingKgByKind = mutableMapOf<MaterialKind, Double>()
        val sewingCoversByKind = mutableMapOf<MaterialKind, Double>()
        val sewingFeesByKind = mutableMapOf<MaterialKind, Double>()

        for (s in sortedSewing) {
            val normKind = s.clothKind.normalized
            val defaultMPerKg = settings.metersPerKgFor(normKind)
            val isLegacyMeterBatches = batchTrackers.any {
                it.kind == normKind && it.purchase.purchaseUnit.equals("m", ignoreCase = true)
            }
            val explicit = s.clothBatchId?.let { batchById[it] }
            val metersPerKg = explicit?.effectiveMetersPerKg?.takeIf { it > 0.0 }
                ?: if (isLegacyMeterBatches) 1.0 else defaultMPerKg

            val sClothKgUsed = s.clothKgUsed
            val kgEquivalent = when {
                sClothKgUsed != null && sClothKgUsed > 0.0 -> sClothKgUsed
                isLegacyMeterBatches -> s.clothGivenMeters
                else -> s.clothGivenMeters / metersPerKg
            }
            val fee = s.coversReturned * s.ratePerPieceUsed
            totalClothUsedKg += kgEquivalent
            totalClothGivenM += s.clothGivenMeters
            totalCoversReturned += s.coversReturned
            totalSewingFees += fee

            var batchCostForLog = 0.0
            if (explicit != null) {
                explicit.usedQty += kgEquivalent
                explicit.usedMeters += s.clothGivenMeters
                explicit.coversProduced += s.coversReturned
                explicit.laborFees += fee
                batchCostForLog = kgEquivalent * explicit.unitCost
            } else {
                val candidates = batchTrackers.filter { it.kind == normKind }
                var remQty = kgEquivalent
                var remMeters = s.clothGivenMeters
                val totalToMove = kgEquivalent.coerceAtLeast(0.0001)

                for (b in candidates) {
                    if (remQty <= 0.0001) break
                    val avail = b.remainingQty
                    if (avail <= 0.0001) continue
                    val take = remQty.coerceAtMost(avail)
                    val ratio = take / totalToMove
                    val takeMeters = if (kgEquivalent > 0) s.clothGivenMeters * ratio else 0.0
                    b.usedQty += take
                    b.usedMeters += takeMeters
                    b.coversProduced += s.coversReturned * ratio
                    b.laborFees += fee * ratio
                    batchCostForLog += take * b.unitCost
                    remQty -= take
                    remMeters -= takeMeters
                }
                // If sewing consumed more than all recorded purchases, attribute overflow to latest batch
                if (remQty > 0.0001 && candidates.isNotEmpty()) {
                    val last = candidates.last()
                    val ratio = remQty / totalToMove
                    last.usedQty += remQty
                    last.usedMeters += remMeters.coerceAtLeast(0.0)
                    last.coversProduced += s.coversReturned * ratio
                    last.laborFees += fee * ratio
                    batchCostForLog += remQty * last.unitCost
                }
            }

            sewingCostByKind[normKind] = (sewingCostByKind[normKind] ?: 0.0) + batchCostForLog
            sewingMetersByKind[normKind] = (sewingMetersByKind[normKind] ?: 0.0) + s.clothGivenMeters
            sewingKgByKind[normKind] = (sewingKgByKind[normKind] ?: 0.0) + kgEquivalent
            sewingCoversByKind[normKind] = (sewingCoversByKind[normKind] ?: 0.0) + s.coversReturned
            sewingFeesByKind[normKind] = (sewingFeesByKind[normKind] ?: 0.0) + fee
        }

        // Avg selling price per product for accurate batch revenue attribution
        val avgSellPriceByProduct: Map<Long, Double> = products.associate { p ->
            val pSales = sales.filter { it.productId == p.id && it.qty > 0.0 }
            val qtySold = pSales.sumOf { it.qty }
            val netRev = pSales.sumOf { (it.qty * it.priceUsed - it.discountAmount).coerceAtLeast(0.0) }
            p.id to if (qtySold > 0.0) netRev / qtySold else p.sellingPrice
        }

        // Helper for cloth summary per kind
        fun buildClothSummary(kind: MaterialKind): ClothTypeSummary {
            val batches = batchTrackers.filter { it.kind == kind }
            val boughtKg = batches.sumOf { it.purchase.qty }
            val boughtMetersEst = batches.sumOf { it.totalMetersEst }
            val totalCost = batches.sumOf { it.purchase.totalCost }
            val avgCostPerKg = if (boughtKg > 0.0) totalCost / boughtKg else 0.0
            val avgCostPerM = if (boughtMetersEst > 0.0) totalCost / boughtMetersEst else 0.0
            val latestBatch = batches.lastOrNull()
            val prevBatch = if (batches.size >= 2) batches[batches.size - 2] else null
            val latestCost = latestBatch?.unitCost ?: 0.0
            val usedKg = sewingKgByKind[kind] ?: 0.0
            val usedM = sewingMetersByKind[kind] ?: 0.0
            val covers = sewingCoversByKind[kind] ?: 0.0
            val sewFees = sewingFeesByKind[kind] ?: 0.0
            val remainingKg = boughtKg - usedKg
            val remainingM = boughtMetersEst - usedM
            val effMetersPerKg = if (boughtKg > 0.0 && boughtMetersEst > 0.0) boughtMetersEst / boughtKg else settings.metersPerKgFor(kind)
            val actualMetersPerCover = if (covers > 0.0) usedM / covers else settings.defaultMetersPerCover
            val actualCoversPerKg = if (usedKg > 0.0 && covers > 0.0) covers / usedKg else if (actualMetersPerCover > 0) effMetersPerKg / actualMetersPerCover else 0.0
            val allocatedClothCost = sewingCostByKind[kind] ?: 0.0
            val clothCostPerCover = when {
                covers > 0.0 && allocatedClothCost > 0.0 -> allocatedClothCost / covers
                covers > 0.0 -> (usedM * avgCostPerM) / covers
                avgCostPerM > 0.0 -> actualMetersPerCover * avgCostPerM
                else -> 0.0
            }
            val defaultSewRate = workers.firstOrNull { it.role == UserRole.SEWING }?.ratePerPiece ?: 0.0
            val sewFeePerCover = if (covers > 0.0) sewFees / covers else defaultSewRate
            val estMoreCovers = if (remainingM > 0.0 && actualMetersPerCover > 0.0) remainingM / actualMetersPerCover else 0.0

            return ClothTypeSummary(
                kind = kind,
                boughtKg = boughtKg,
                boughtMetersEst = boughtMetersEst,
                totalCost = totalCost,
                avgCostPerKg = avgCostPerKg,
                avgCostPerMeter = avgCostPerM,
                latestCostPerKg = latestCost,
                priceChangePercent = if (latestBatch != null) pctDelta(latestCost, prevBatch?.unitCost) else null,
                usedKg = usedKg,
                usedMeters = usedM,
                coversReturned = covers,
                sewingFeesTotal = sewFees,
                remainingKg = remainingKg,
                remainingMetersEst = remainingM,
                actualMetersPerCover = actualMetersPerCover,
                actualCoversPerKg = actualCoversPerKg,
                clothCostPerCover = clothCostPerCover,
                sewingFeePerCover = sewFeePerCover,
                costPerCover = clothCostPerCover + sewFeePerCover,
                estimatedMoreCovers = estMoreCovers,
                effectiveMetersPerKg = effMetersPerKg
            )
        }

        val whiteCloth = buildClothSummary(MaterialKind.CLOTH_WHITE)
        val colorCloth = buildClothSummary(MaterialKind.CLOTH_COLOR)

        // Aggregate cloth totals (handles legacy meter-unit batches cleanly too)
        val allClothBatches = batchTrackers.filter { it.kind.isCloth }
        val clothBoughtKg = allClothBatches.sumOf { it.purchase.qty }
        val clothBoughtM = allClothBatches.sumOf { it.totalMetersEst }
        val clothCostTotal = allClothBatches.sumOf { it.purchase.totalCost }
        val avgClothPerKg = if (clothBoughtKg > 0.0) clothCostTotal / clothBoughtKg else 0.0
        val avgClothPerM = if (clothBoughtM > 0.0) clothCostTotal / clothBoughtM else 0.0

        val overallClothCostPerCover = if (totalCoversReturned > 0.0) {
            val allocated = allClothBatches.sumOf { it.usedQty * it.unitCost }
            if (allocated > 0.0) allocated / totalCoversReturned else (totalClothGivenM * avgClothPerM / totalCoversReturned)
        } else 0.0
        val overallSewFeePerCover = if (totalCoversReturned > 0.0) totalSewingFees / totalCoversReturned else 0.0
        val overallCostPerCover = overallClothCostPerCover + overallSewFeePerCover

        // Allocate Production Logs to Cotton Batches (explicit batch first, otherwise FIFO)
        val cottonBatches = batchTrackers.filter { it.kind == MaterialKind.COTTON }
        val cottonBoughtKg = cottonBatches.sumOf { it.purchase.qty }
        val cottonCostTotal = cottonBatches.sumOf { it.purchase.totalCost }
        val avgCottonPerKg = if (cottonBoughtKg > 0.0) cottonCostTotal / cottonBoughtKg else 0.0
        val latestCottonBatch = cottonBatches.lastOrNull()
        val prevCottonBatch = if (cottonBatches.size >= 2) cottonBatches[cottonBatches.size - 2] else null
        val latestCottonCostPerKg = latestCottonBatch?.unitCost ?: avgCottonPerKg

        var totalCoversGiven = 0.0
        var totalCottonGivenKg = 0.0
        var totalExpectedCottonKg = 0.0
        var totalPillowsMade = 0.0
        var totalMakingFees = 0.0

        for (p in sortedProd) {
            val prod = productMap[p.productId]
            val pCottonKgPerUnit = prod?.cottonKgPerUnit
            val stdPerUnit = when {
                p.standardCottonKgPerUnit > 0.0 -> p.standardCottonKgPerUnit
                pCottonKgPerUnit != null && pCottonKgPerUnit > 0.0 -> pCottonKgPerUnit
                p.pillowsMade > 0.0 -> p.cottonGivenKg / p.pillowsMade
                else -> 0.0
            }
            val expectedKg = if (p.expectedCottonKg > 0.0) p.expectedCottonKg else p.pillowsMade * stdPerUnit
            val fee = p.pillowsMade * p.ratePerPieceUsed
            val estRev = p.pillowsMade * (avgSellPriceByProduct[p.productId] ?: 0.0)

            totalCoversGiven += p.coversGiven
            totalCottonGivenKg += p.cottonGivenKg
            totalExpectedCottonKg += expectedKg
            totalPillowsMade += p.pillowsMade
            totalMakingFees += fee

            val explicitCotton = p.cottonBatchId?.let { batchById[it] }
            if (explicitCotton != null) {
                explicitCotton.usedQty += p.cottonGivenKg
                explicitCotton.pillowsProduced += p.pillowsMade
                explicitCotton.expectedCottonKg += expectedKg
                explicitCotton.laborFees += fee
                explicitCotton.revenue += estRev
            } else {
                var remKg = p.cottonGivenKg
                val totalKg = p.cottonGivenKg.coerceAtLeast(0.0001)
                for (b in cottonBatches) {
                    if (remKg <= 0.0001) break
                    val avail = b.remainingQty
                    if (avail <= 0.0001) continue
                    val take = remKg.coerceAtMost(avail)
                    val ratio = take / totalKg
                    b.usedQty += take
                    b.pillowsProduced += p.pillowsMade * ratio
                    b.expectedCottonKg += expectedKg * ratio
                    b.laborFees += fee * ratio
                    b.revenue += estRev * ratio
                    remKg -= take
                }
                if (remKg > 0.0001 && cottonBatches.isNotEmpty()) {
                    val last = cottonBatches.last()
                    val ratio = remKg / totalKg
                    last.usedQty += remKg
                    last.pillowsProduced += p.pillowsMade * ratio
                    last.expectedCottonKg += expectedKg * ratio
                    last.laborFees += fee * ratio
                    last.revenue += estRev * ratio
                }
            }

            // Optionally link revenue/pillows back to the cloth batch too!
            val explicitCloth = p.clothBatchId?.let { batchById[it] }
            if (explicitCloth != null) {
                explicitCloth.pillowsProduced += p.pillowsMade
                explicitCloth.revenue += estRev
            } else if (prod != null) {
                val targetKind = (prod.clothKind ?: MaterialKind.CLOTH_WHITE).normalized
                val clothCandidates = allClothBatches.filter { it.kind == targetKind && it.coversProduced > 0.0 }
                val totalCov = clothCandidates.sumOf { it.coversProduced }
                if (totalCov > 0.0) {
                    clothCandidates.forEach { cb ->
                        val share = cb.coversProduced / totalCov
                        cb.pillowsProduced += p.pillowsMade * share
                        cb.revenue += estRev * share
                    }
                }
            }
        }

        val cottonVarianceTotalKg = totalCottonGivenKg - totalExpectedCottonKg
        val cottonVarianceCostTotal = cottonVarianceTotalKg * avgCottonPerKg
        val cottonInHandKg = cottonBoughtKg - totalCottonGivenKg
        val cottonCostPerPillow = if (totalPillowsMade > 0.0) (totalCottonGivenKg / totalPillowsMade) * avgCottonPerKg else 0.0
        val makingFeePerPillow = if (totalPillowsMade > 0.0) totalMakingFees / totalPillowsMade else 0.0
        val costPerFinishedPillow = overallCostPerCover + cottonCostPerPillow + makingFeePerPillow

        // Determine active FIFO cotton cost per kg (oldest batch with stock remaining, else latest)
        val activeCottonCostPerKg = cottonBatches.firstOrNull { it.remainingQty > 0.001 }?.unitCost
            ?: latestCottonBatch?.unitCost
            ?: avgCottonPerKg

        // Build per-pillow-type economics!
        val defaultFillerRate = workers.firstOrNull { it.role == UserRole.STORAGE }?.ratePerPiece ?: 0.0
        val pillowProducts = products.filter { it.type == ProductType.MADE }
        val pillowEconomics = pillowProducts.map { prod ->
            val clothKind = (prod.clothKind ?: MaterialKind.CLOTH_WHITE).normalized
            val clothSum = if (clothKind == MaterialKind.CLOTH_COLOR) colorCloth else whiteCloth
            val pLogs = sortedProd.filter { it.productId == prod.id }
            val pMade = pLogs.sumOf { it.pillowsMade }
            val pCovers = pLogs.sumOf { it.coversGiven }
            val pCottonUsed = pLogs.sumOf { it.cottonGivenKg }
            val pExpected = pLogs.sumOf {
                if (it.expectedCottonKg > 0.0) it.expectedCottonKg
                else it.pillowsMade * (it.standardCottonKgPerUnit.takeIf { s -> s > 0.0 } ?: prod.cottonKgPerUnit ?: 0.0)
            }
            val pFees = pLogs.sumOf { it.pillowsMade * it.ratePerPieceUsed }

            val configuredCottonKg = prod.cottonKgPerUnit?.takeIf { it > 0.0 }
                ?: if (pMade > 0.0) pCottonUsed / pMade else 0.5
            val actualCottonKgPerUnit = if (pMade > 0.0) pCottonUsed / pMade else configuredCottonKg

            val cfgMetersPerCover = prod.metersPerCover?.takeIf { it > 0.0 } ?: settings.defaultMetersPerCover
            val actualMetersPerCover = if (clothSum.coversReturned > 0.0) clothSum.actualMetersPerCover else cfgMetersPerCover

            // If this pillow's cloth type hasn't had sewing logs yet, fall back to overall cloth summary
            val effectiveClothCostPerCover = when {
                clothSum.costPerCover > 0.0 -> clothSum.clothCostPerCover
                overallClothCostPerCover > 0.0 -> overallClothCostPerCover
                clothSum.avgCostPerMeter > 0.0 -> cfgMetersPerCover * clothSum.avgCostPerMeter
                avgClothPerM > 0.0 -> cfgMetersPerCover * avgClothPerM
                else -> 0.0
            }
            val effectiveSewFeePerCover = when {
                clothSum.sewingFeePerCover > 0.0 -> clothSum.sewingFeePerCover
                overallSewFeePerCover > 0.0 -> overallSewFeePerCover
                else -> workers.firstOrNull { it.role == UserRole.SEWING }?.ratePerPiece ?: 0.0
            }
            val coverCost = effectiveClothCostPerCover + effectiveSewFeePerCover

            val cottonRateToUse = if (pMade > 0.0 && avgCottonPerKg > 0.0) avgCottonPerKg else activeCottonCostPerKg
            val cottonCostUnit = (if (pMade > 0.0) actualCottonKgPerUnit else configuredCottonKg) * cottonRateToUse
            val makingFeeUnit = if (pMade > 0.0) pFees / pMade else defaultFillerRate
            val totalUnitCost = prod.manualCost?.takeIf { it > 0.0 } ?: (coverCost + cottonCostUnit + makingFeeUnit)

            val pSales = sales.filter { it.productId == prod.id }
            val soldQty = pSales.sumOf { it.qty }
            val revenue = pSales.sumOf { (it.qty * it.priceUsed - it.discountAmount).coerceAtLeast(0.0) }
            val effectiveSellPrice = if (soldQty > 0.0) revenue / soldQty else prod.sellingPrice
            val grossProfitPerUnit = effectiveSellPrice - totalUnitCost
            val marginPct = if (effectiveSellPrice > 0.0) (grossProfitPerUnit / effectiveSellPrice) * 100.0 else 0.0

            val remClothM = clothSum.remainingMetersEst.coerceAtLeast(0.0)
            val maxFromCloth = if (actualMetersPerCover > 0.0) floor(remClothM / actualMetersPerCover).toInt() else 0
            val maxFromCovers = floor((totalCoversReturned - totalCoversGiven).coerceAtLeast(0.0)).toInt()
            val maxFromCotton = if (configuredCottonKg > 0.0) floor(cottonInHandKg.coerceAtLeast(0.0) / configuredCottonKg).toInt() else 0
            // Total pillows possible right now = covers ready + covers we can still sew, capped by cotton
            val coverPool = maxFromCovers + maxFromCloth
            val maxCanMake = minOf(coverPool, maxFromCotton)
            val limiting = when {
                cottonInHandKg <= 0.0 || maxFromCotton < coverPool -> "Cotton (${formatSimple(cottonInHandKg)} kg left)"
                maxFromCovers <= 0 && maxFromCloth <= 0 -> "${clothKind.shortName} cloth & covers"
                else -> "${clothKind.shortName} cloth + covers"
            }

            PillowTypeEconomics(
                product = prod,
                clothKind = clothKind,
                configuredCottonKgPerUnit = configuredCottonKg,
                actualCottonKgPerUnit = actualCottonKgPerUnit,
                configuredMetersPerCover = cfgMetersPerCover,
                actualMetersPerCover = actualMetersPerCover,
                clothCostPerCover = effectiveClothCostPerCover,
                sewingFeePerCover = effectiveSewFeePerCover,
                costPerCover = coverCost,
                cottonCostPerKgUsed = cottonRateToUse,
                cottonCostPerPillow = cottonCostUnit,
                makingFeePerPillow = makingFeeUnit,
                totalUnitCost = totalUnitCost,
                sellingPrice = effectiveSellPrice,
                grossProfitPerUnit = grossProfitPerUnit,
                grossMarginPercent = marginPct,
                breakEvenPrice = totalUnitCost,
                recommendedPrice35Pct = if (totalUnitCost > 0.0) totalUnitCost / 0.65 else 0.0,
                totalCoversGiven = pCovers,
                totalPillowsMade = pMade,
                totalCottonExpectedKg = pExpected,
                totalCottonUsedKg = pCottonUsed,
                totalCottonVarianceKg = pCottonUsed - pExpected,
                totalCottonVarianceCost = (pCottonUsed - pExpected) * cottonRateToUse,
                totalMakingFees = pFees,
                totalSoldQty = soldQty,
                totalRevenue = revenue,
                totalProfitAfterWorkers = revenue - (soldQty * totalUnitCost),
                maxMoreFromClothKg = maxFromCloth,
                maxMoreFromCovers = maxFromCovers,
                maxMoreFromCotton = maxFromCotton,
                maxCanProduceNow = maxCanMake,
                limitingFactor = limiting
            )
        }

        // Convert MutableMaterialBatch -> immutable MaterialBatchStat (newest first for display)
        val materialBatchStats = batchTrackers.map { b ->
            val usedFrac = if (b.purchase.qty > 0.0) (b.usedQty / b.purchase.qty).coerceIn(0.0, 1.0) else 0.0
            val investedForUsed = (b.usedQty * b.unitCost) + b.laborFees
            val coverCostIfCotton = if (b.kind == MaterialKind.COTTON) b.pillowsProduced * overallCostPerCover else 0.0
            val totalCostForBatchOutput = investedForUsed + coverCostIfCotton
            val profit = b.revenue - totalCostForBatchOutput
            val roi = if (totalCostForBatchOutput > 0.0) (profit / totalCostForBatchOutput) * 100.0 else 0.0
            MaterialBatchStat(
                purchase = b.purchase,
                displayBatchCode = b.displayCode,
                kind = b.kind,
                qtyBought = b.purchase.qty,
                purchaseUnit = if (b.kind.isCloth && b.purchase.purchaseUnit.equals("m", ignoreCase = true)) "m" else "kg",
                unitCost = b.unitCost,
                previousUnitCost = b.previousUnitCost,
                priceChangePercent = pctDelta(b.unitCost, b.previousUnitCost),
                effectiveMetersPerKg = b.effectiveMetersPerKg,
                totalMetersEst = b.totalMetersEst,
                usedQty = b.usedQty,
                remainingQty = b.remainingQty,
                usedMeters = b.usedMeters,
                remainingMetersEst = b.remainingMetersEst,
                usedFraction = usedFrac,
                coversProduced = b.coversProduced,
                pillowsProduced = b.pillowsProduced,
                expectedCottonKg = b.expectedCottonKg,
                cottonVarianceKg = if (b.kind == MaterialKind.COTTON) b.usedQty - b.expectedCottonKg else 0.0,
                laborFeesAttributed = b.laborFees,
                revenueAttributed = b.revenue,
                profitAfterWorkers = profit,
                roiPercent = roi,
                isExhausted = b.purchase.qty > 0.0 && b.remainingQty <= 0.001,
                isOverdrawn = b.remainingQty < -0.001
            )
        }.reversed()

        // Product purchase batches (time-varying cost & margin per batch!)
        val sortedPurchases = purchases.sortedWith(compareBy({ it.dateEpochMillis }, { it.id }))
        val lastProdUnitCost = mutableMapOf<String, Double>()
        val prodBatchCount = mutableMapOf<String, Int>()
        val remainingSalesByProduct = sales.groupBy { it.productId }
            .mapValues { (_, list) -> list.sumOf { it.qty } }
            .toMutableMap()
        val avgSalePriceByProd = products.associate { p ->
            val ps = sales.filter { it.productId == p.id && it.qty > 0.0 }
            val q = ps.sumOf { it.qty }
            p.id to if (q > 0) ps.sumOf { (it.qty * it.priceUsed - it.discountAmount).coerceAtLeast(0.0) } / q else p.sellingPrice
        }

        val productBatchStats = sortedPurchases.map { pur ->
            val prod = pur.productId?.let { productMap[it] }
            val itemName = when {
                prod != null && pur.itemDescription.isNotBlank() && !pur.itemDescription.equals(prod.name, ignoreCase = true) ->
                    "${prod.name} (${pur.itemDescription})"
                pur.itemDescription.isNotBlank() -> pur.itemDescription
                prod != null -> prod.name
                else -> "Custom purchase"
            }
            val groupKey = pur.productId?.let { "id:$it" } ?: "desc:${pur.itemDescription.trim().lowercase()}"
            val idx = prodBatchCount[groupKey] ?: 0
            prodBatchCount[groupKey] = idx + 1
            val code = pur.batchNumber.ifBlank { generateBatchCode("PRD", idx, pur.dateEpochMillis) }
            val unitCost = if (pur.qty > 0.0) pur.totalCost / pur.qty else 0.0
            val prevCost = lastProdUnitCost[groupKey]
            lastProdUnitCost[groupKey] = unitCost

            val explicitSales = sales.filter { it.purchaseBatchId == pur.id }
            val soldQty: Double
            val rev: Double
            if (explicitSales.isNotEmpty()) {
                soldQty = explicitSales.sumOf { it.qty }.coerceAtMost(pur.qty)
                rev = explicitSales.sumOf { (it.qty * it.priceUsed - it.discountAmount).coerceAtLeast(0.0) }
            } else if (pur.productId != null) {
                val pool = remainingSalesByProduct[pur.productId] ?: 0.0
                soldQty = pool.coerceAtMost(pur.qty)
                remainingSalesByProduct[pur.productId] = (pool - soldQty).coerceAtLeast(0.0)
                rev = soldQty * (avgSalePriceByProd[pur.productId] ?: 0.0)
            } else {
                soldQty = 0.0
                rev = 0.0
            }
            val sellPrice = if (soldQty > 0.0) rev / soldQty else (prod?.sellingPrice ?: 0.0)
            val profit = rev - (soldQty * unitCost)
            val margin = if (sellPrice > 0.0) ((sellPrice - unitCost) / sellPrice) * 100.0 else 0.0

            ProductPurchaseBatchStat(
                purchase = pur,
                displayBatchCode = code,
                displayItemName = itemName,
                categoryLabel = pur.category.ifBlank { prod?.category ?: "Other" },
                qtyBought = pur.qty,
                unitCost = unitCost,
                previousUnitCost = prevCost,
                priceChangePercent = pctDelta(unitCost, prevCost),
                remainingQty = (pur.qty - soldQty).coerceAtLeast(0.0),
                soldQtyAttributed = soldQty,
                revenueAttributed = rev,
                profitAttributed = profit,
                avgSellPrice = sellPrice,
                marginPercent = margin
            )
        }.reversed()

        return CostingSummary(
            clothBoughtKg = clothBoughtKg,
            clothBoughtM = clothBoughtM,
            clothCostTotal = clothCostTotal,
            avgClothPerKg = avgClothPerKg,
            avgClothPerM = avgClothPerM,
            cottonBoughtKg = cottonBoughtKg,
            cottonCostTotal = cottonCostTotal,
            avgCottonPerKg = avgCottonPerKg,
            latestCottonCostPerKg = latestCottonCostPerKg,
            cottonPriceChangePercent = pctDelta(latestCottonCostPerKg, prevCottonBatch?.unitCost),
            clothGivenToSewingM = totalClothGivenM,
            clothUsedKgEst = totalClothUsedKg,
            coversReturned = totalCoversReturned,
            coversGivenToProduction = totalCoversGiven,
            sewingFeesTotal = totalSewingFees,
            clothCostPerCover = overallClothCostPerCover,
            sewingFeePerCover = overallSewFeePerCover,
            costPerCover = overallCostPerCover,
            cottonGivenToWorkersKg = totalCottonGivenKg,
            cottonExpectedTotalKg = totalExpectedCottonKg,
            cottonVarianceTotalKg = cottonVarianceTotalKg,
            cottonVarianceCostTotal = cottonVarianceCostTotal,
            pillowsMade = totalPillowsMade,
            makingFeesTotal = totalMakingFees,
            totalPieceWorkerFees = totalSewingFees + totalMakingFees,
            cottonCostPerPillow = cottonCostPerPillow,
            makingFeePerPillow = makingFeePerPillow,
            costPerFinishedPillow = costPerFinishedPillow,
            clothInHandKg = clothBoughtKg - totalClothUsedKg,
            clothInHandM = clothBoughtM - totalClothGivenM,
            cottonInHandKg = cottonInHandKg,
            coversInHand = totalCoversReturned - totalCoversGiven,
            whiteCloth = whiteCloth,
            colorCloth = colorCloth,
            materialBatches = materialBatchStats,
            productPurchaseBatches = productBatchStats,
            pillowEconomics = pillowEconomics
        )
    }

    private fun formatSimple(v: Double): String = if (abs(v % 1.0) < 0.01) v.toInt().toString() else String.format("%.1f", v)

    fun computeProductUnitCost(
        product: ProductEntity,
        costing: CostingSummary,
        purchases: List<ProductPurchaseEntity>
    ): Double {
        val manualCost = product.manualCost
        if (manualCost != null && manualCost > 0.0) return manualCost
        if (product.type == ProductType.MADE) {
            val econ = costing.pillowEconomics.firstOrNull { it.product.id == product.id }
            return econ?.totalUnitCost?.takeIf { it > 0.0 } ?: costing.costPerFinishedPillow
        }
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
        val costing = computeCosting(
            materials = materials,
            sewingLogs = sewingLogs,
            productionLogs = productionLogs,
            products = products,
            purchases = purchases,
            sales = sales,
            workers = workers,
            settings = settings
        )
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
            val profitAll = pSales.sumOf { (it.qty * it.priceUsed - it.discountAmount).coerceAtLeast(0.0) - (it.qty * (it.unitCostSnapshot.takeIf { c -> c > 0.0 } ?: costUsed)) }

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

        val saleChecks = sales.map { sale ->
            val subtotal = sale.qty * sale.priceUsed
            val discount = sale.discountAmount.coerceIn(0.0, subtotal)
            val total = (subtotal - discount).coerceAtLeast(0.0)
            val unitCost = sale.unitCostSnapshot.takeIf { it > 0.0 } ?: sale.productId?.let { unitCostMap[it] } ?: 0.0
            val cost = sale.qty * unitCost
            val profit = total - cost
            val marginPct = if (total > 0.0) (profit / total) * 100.0 else 0.0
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
                marginPercent = marginPct,
                paid = paid,
                stillOwed = stillOwed,
                status = status,
                isOk = status == "OK"
            )
        }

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
            val cottonVar = wProd.sumOf { log ->
                val exp = if (log.expectedCottonKg > 0.0) log.expectedCottonKg else log.pillowsMade * log.standardCottonKgPerUnit
                if (exp > 0.0) log.cottonGivenKg - exp else 0.0
            }

            WorkerSummaryRow(
                worker = worker,
                earned = earned,
                paidSoFar = paidSoFar,
                stillOwed = earned - paidSoFar,
                coversGiven = coversGiven,
                pillowsMade = pillowsMade,
                coversStillWithWorker = coversGiven - pillowsMade,
                clothGivenM = wSewing.sumOf { it.clothGivenMeters },
                coversSewn = wSewing.sumOf { it.coversReturned },
                cottonVarianceKg = cottonVar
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

        val pendingShop1Closings = dailyClosings.filter {
            it.locationCode == LocationCodes.SHOP_1 && !it.handedOverToOwner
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
            val marginPct = if (salesTotal > 0.0) (grossProfit / salesTotal) * 100.0 else 0.0
            val expensesTotal = fExpenses.sumOf { it.amount }

            val shopWorkerPay = fWorkerPays.filter {
                it.payType == WorkerPayType.SALARY ||
                    it.payType == WorkerPayType.DAILY_EXTRA ||
                    it.payType == WorkerPayType.MONTHLY_EXTRA
            }.sumOf { it.amountPaid }

            val netProfit = grossProfit - expensesTotal - shopWorkerPay
            val receiptCount = fSales.map { it.sale.receiptNumber }.distinct().size
            val avgSale = if (receiptCount > 0) salesTotal / receiptCount else 0.0

            val paymentMap = PaymentMethod.entries.associateWith { method ->
                fSales.filter { it.sale.paymentMethod == method }.sumOf { it.paid }
            }

            val negativeCount = stockRows.sumOf { row ->
                listOf(row.storageNow, row.shop1Now, row.shop2Now, row.totalNow).count { it < 0.0 }
            }

            val locList = listOf(
                LocationCodes.STORAGE to settings.storageName,
                LocationCodes.SHOP_1 to settings.shop1Name,
                LocationCodes.SHOP_2 to settings.shop2Name,
                LocationCodes.GENERAL to settings.generalExpenseName
            ).map { (code, name) ->
                val locSales = fSales.filter { it.sale.locationCode == code }
                val lSales = locSales.sumOf { it.total }
                val lProfit = locSales.sumOf { it.profit }
                val lExp = fExpenses.filter { it.locationCode == code }.sumOf { it.amount }
                val lCash = locSales.filter { it.sale.paymentMethod.countsAsDrawerCash }.sumOf { it.paid }
                val lDigital = locSales.filter { !it.sale.paymentMethod.countsAsDrawerCash }.sumOf { it.paid }
                val lCredit = locSales.sumOf { it.stillOwed }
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
                    movedOutPeriod = fTransfers.filter { it.fromLocationCode == code }.sumOf { it.qty },
                    cashCollected = lCash,
                    digitalCollected = lDigital,
                    creditUnpaid = lCredit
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
                profitMarginPercent = marginPct,
                expensesTotal = expensesTotal,
                shopWorkerPayTotal = shopWorkerPay,
                netProfit = netProfit,
                avgSaleValue = avgSale,
                saleCount = receiptCount,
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
                pendingHandoverCount = pendingShop1Closings.size,
                pendingHandoverCash = pendingShop1Closings.sumOf { it.countedCash },
                paymentBreakdown = paymentMap,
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

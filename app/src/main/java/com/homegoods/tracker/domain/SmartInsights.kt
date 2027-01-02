package com.homegoods.tracker.domain

import com.homegoods.tracker.data.local.entity.MaterialKind
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs

enum class AttentionTarget {
    HOME, SELL, BUY, MAKE, STOCK, DEBTS, CLOSINGS, BACKUP
}

data class NeedsAttentionItem(
    val id: String,
    val title: String,
    val detail: String,
    val severity: Int, // higher = more urgent
    val isError: Boolean,
    val target: AttentionTarget
)

data class WhereIsMyMoneySummary(
    val cottonValue: Double,
    val clothValue: Double,
    val finishedStockValue: Double,
    val customerDebts: Double,
    val supplierDebts: Double,
    val cashCollectedAllTime: Double
) {
    val totalAssets: Double
        get() = cottonValue + clothValue + finishedStockValue + customerDebts + cashCollectedAllTime

    val netWorth: Double
        get() = totalAssets - supplierDebts
}

data class MathExplanation(
    val title: String,
    val formula: String,
    val valuesUsed: String,
    val result: String,
    val sourceNote: String = ""
)

/**
 * Pure Kotlin Phase 6 smart features:
 * - Needs attention (capped at max 3 items on Home)
 * - Where is my money? snapshot
 * - Cotton run-out forecast (uses PlanningEngine; >= 14 days rule)
 * - Replacement cost warnings
 */
object SmartInsights {

    fun buildNeedsAttention(
        snapshot: BusinessSnapshot,
        nowMillis: Long = System.currentTimeMillis()
    ): List<NeedsAttentionItem> {
        val cur = snapshot.settings.currencySymbol
        val items = mutableListOf<NeedsAttentionItem>()

        // 1. Pending Shop 1 cash handover / cash gap
        val pendingShop1 = snapshot.dailyClosings.filter {
            it.locationCode == LocationCodes.SHOP_1 && !it.handedOverToOwner
        }
        if (pendingShop1.isNotEmpty()) {
            val pendingSum = pendingShop1.sumOf { it.countedCash }
            items += NeedsAttentionItem(
                id = "pending_handover",
                title = "Shop 1 cash pending (${pendingShop1.size})",
                detail = "${MoneyFormatter.birr(pendingSum, cur)} waiting to be handed over",
                severity = 95,
                isError = true,
                target = AttentionTarget.CLOSINGS
            )
        }

        // 2. Selling below replacement cost
        val belowCost = snapshot.costing.pillowEconomics.filter { econ ->
            val replacementCost = econ.totalUnitCost
            econ.sellingPrice > 0.0 && replacementCost > 0.0 &&
                PlanningEngine.isBelowReplacementCost(
                    Units.birrToSantim(econ.sellingPrice),
                    Units.birrToSantim(replacementCost)
                )
        }
        if (belowCost.isNotEmpty()) {
            val first = belowCost.first()
            items += NeedsAttentionItem(
                id = "below_cost",
                title = "Selling below cost: ${first.product.name}",
                detail = "Price ${MoneyFormatter.birr(first.sellingPrice, cur)} < cost ${MoneyFormatter.birr(first.totalUnitCost, cur)}",
                severity = 90,
                isError = true,
                target = AttentionTarget.MAKE
            )
        }

        // 3. Cotton over-use (variance)
        if (snapshot.costing.cottonVarianceTotalKg > 0.2) {
            items += NeedsAttentionItem(
                id = "cotton_overuse",
                title = "Cotton over-use",
                detail = "+${MoneyFormatter.qty(snapshot.costing.cottonVarianceTotalKg)} kg over recipe (~${MoneyFormatter.birr(snapshot.costing.cottonVarianceCostTotal, cur)})",
                severity = 80,
                isError = true,
                target = AttentionTarget.MAKE
            )
        }

        // 4. Material price jump (> 10%)
        val cottonJump = snapshot.costing.cottonPriceChangePercent
        if (cottonJump != null && cottonJump > 10.0) {
            items += NeedsAttentionItem(
                id = "cotton_price_jump",
                title = "Cotton price jumped ${MoneyFormatter.pct(cottonJump)}",
                detail = "Latest: ${MoneyFormatter.birr(snapshot.costing.latestCottonCostPerKg, cur)}/kg",
                severity = 70,
                isError = false,
                target = AttentionTarget.BUY
            )
        }

        // 5. Low stock
        val lowItems = snapshot.stockRows.filter { it.isLow }
        if (lowItems.isNotEmpty()) {
            items += NeedsAttentionItem(
                id = "low_stock",
                title = "Low stock (${lowItems.size} item${if (lowItems.size > 1) "s" else ""})",
                detail = lowItems.take(2).joinToString(", ") { it.product.name },
                severity = 60,
                isError = false,
                target = AttentionTarget.STOCK
            )
        }

        // 6. Backup overdue (> 7 days or never)
        val lastBackup = snapshot.settings.lastBackupAt
        val backupOverdue = lastBackup == null || (nowMillis - lastBackup) > 7L * 24L * 60L * 60L * 1000L
        if (backupOverdue) {
            items += NeedsAttentionItem(
                id = "backup_overdue",
                title = "Backup overdue",
                detail = if (lastBackup == null) "No backup saved yet — export a backup" else "Last backup is more than 7 days old",
                severity = 50,
                isError = false,
                target = AttentionTarget.BACKUP
            )
        }

        return items.sortedByDescending { it.severity }.take(3)
    }

    fun computeWhereIsMyMoney(snapshot: BusinessSnapshot): WhereIsMyMoneySummary {
        val cottonVal = (snapshot.costing.cottonInHandKg * snapshot.costing.avgCottonPerKg).coerceAtLeast(0.0)
        val whiteVal = (snapshot.costing.whiteCloth.remainingKg * snapshot.costing.whiteCloth.avgCostPerKg).coerceAtLeast(0.0)
        val colorVal = (snapshot.costing.colorCloth.remainingKg * snapshot.costing.colorCloth.avgCostPerKg).coerceAtLeast(0.0)
        val finishedVal = snapshot.stockRows.sumOf { it.stockValueAtCost.coerceAtLeast(0.0) }
        val custDebts = snapshot.dashboardAllTime.customersOweYou.coerceAtLeast(0.0)
        val suppDebts = snapshot.dashboardAllTime.youOweSuppliers.coerceAtLeast(0.0)
        val cashCollected = snapshot.dashboardAllTime.cashReceivedFromSales.coerceAtLeast(0.0)
        return WhereIsMyMoneySummary(
            cottonValue = cottonVal,
            clothValue = whiteVal + colorVal,
            finishedStockValue = finishedVal,
            customerDebts = custDebts,
            supplierDebts = suppDebts,
            cashCollectedAllTime = cashCollected
        )
    }

    /**
     * Forecast cotton run-out using the last 28 days of production usage.
     * Returns "Not enough data yet" when fewer than 14 days of history exist.
     */
    fun cottonRunOutForecast(snapshot: BusinessSnapshot, today: LocalDate = LocalDate.now()): String {
        val prodLogs = snapshot.productionLogs
        if (prodLogs.isEmpty()) return "Not enough data yet"
        val earliestDate = prodLogs.mapNotNull {
            runCatching { LocalDate.parse(it.businessDate) }.getOrNull()
        }.minOrNull() ?: return "Not enough data yet"
        val daysSpan = (ChronoUnit.DAYS.between(earliestDate, today) + 1).toInt().coerceAtLeast(0)
        val periodDays = minOf(daysSpan, 28)
        val cutoff = today.minusDays(27)
        val usedLast28 = prodLogs.filter {
            val d = runCatching { LocalDate.parse(it.businessDate) }.getOrNull()
            d != null && !d.isBefore(cutoff)
        }.sumOf { it.cottonGivenKg }
        return PlanningEngine.forecastRunOutDays(
            remainingQty = snapshot.costing.cottonInHandKg,
            usedOverPeriod = usedLast28,
            daysOfData = periodDays
        )
    }

    /**
     * Suggests the best whole-number split for the first 2 made pillow types
     * using shared cotton and per-kind cloth/covers limits.
     */
    fun recommendedPillowMix(snapshot: BusinessSnapshot): PlanningEngine.TwoTypeSplitResult? {
        val econs = snapshot.costing.pillowEconomics
        if (econs.size < 2) return null
        val a = econs[0]
        val b = econs[1]
        val clothA = snapshot.costing.activeClothSummary(a.clothKind)
        val clothB = snapshot.costing.activeClothSummary(b.clothKind)
        val mPerCoverA = a.product.metersPerCover?.takeIf { it > 0 } ?: snapshot.settings.defaultMetersPerCover
        val mPerCoverB = b.product.metersPerCover?.takeIf { it > 0 } ?: snapshot.settings.defaultMetersPerCover
        val maxFromClothA = if (mPerCoverA > 0) (clothA.remainingMetersEst / mPerCoverA).toInt() else 0
        val maxFromClothB = if (mPerCoverB > 0) (clothB.remainingMetersEst / mPerCoverB).toInt() else 0
        val inputA = PlanningEngine.PillowPlanInput(
            name = a.product.name,
            cottonKg = a.configuredCottonKgPerUnit,
            profitPerUnit = a.grossProfitPerUnit,
            maxFromClothAndCovers = maxFromClothA.coerceAtLeast(0)
        )
        val inputB = PlanningEngine.PillowPlanInput(
            name = b.product.name,
            cottonKg = b.configuredCottonKgPerUnit,
            profitPerUnit = b.grossProfitPerUnit,
            maxFromClothAndCovers = maxFromClothB.coerceAtLeast(0)
        )
        return PlanningEngine.bestTwoTypeSplit(
            cottonKgAvailable = snapshot.costing.cottonInHandKg,
            typeA = inputA,
            typeB = inputB
        )
    }
}

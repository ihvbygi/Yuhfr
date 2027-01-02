package com.homegoods.tracker

import com.homegoods.tracker.data.local.entity.*
import com.homegoods.tracker.data.local.migration.V3Conversion
import com.homegoods.tracker.domain.CostingEngine
import com.homegoods.tracker.domain.LocationCodes
import com.homegoods.tracker.domain.RecalculationEngine
import com.homegoods.tracker.domain.Units
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

/**
 * Pure JVM tests for RecalculationEngine:
 * - FIFO batch_allocations generation (sewing, production, resale sales)
 * - Recipe version selection by businessDate
 * - Recalculation impact (affected sales count + profit delta) on correction/backdate
 * - Sales recorded before stock exists marked ESTIMATED
 * - Migrated SAVED costs preserved unchanged unless explicitly recalculated
 */
class RecalculationEngineTest {

    private val zone: ZoneId = ZoneId.of("UTC")
    private fun millis(iso: String): Long =
        LocalDate.parse(iso).atStartOfDay(zone).toInstant().toEpochMilli() + 43_200_000L

    @Test
    fun buildsFifoAllocationsForCottonAcrossTwoBatches() {
        val b1 = MaterialPurchaseEntity(
            id = 1, dateEpochMillis = millis("2027-01-01"), businessDate = "2027-01-01",
            materialKind = MaterialKind.COTTON, qtyGrams = 100_000L, totalCostSantim = 18_500_00L // 185 Br/kg
        )
        val b2 = MaterialPurchaseEntity(
            id = 2, dateEpochMillis = millis("2027-01-03"), businessDate = "2027-01-03",
            materialKind = MaterialKind.COTTON, qtyGrams = 200_000L, totalCostSantim = 40_000_00L // 200 Br/kg
        )
        val prod = ProductionEntity(
            id = 10, dateEpochMillis = millis("2027-01-04"), businessDate = "2027-01-04",
            workerId = 1, productId = 1, cottonGivenGrams = 160_000L, pillowsMade = 320.0
        )
        val pillow = ProductEntity(
            id = 1, name = "White Pillow", category = "Pillow", type = ProductType.MADE,
            cottonGramsPerUnit = 500L, clothKind = MaterialKind.CLOTH_WHITE
        )

        val impact = RecalculationEngine.recompute(
            materials = listOf(b1, b2),
            purchases = emptyList(),
            sewingLogs = emptyList(),
            productionLogs = listOf(prod),
            sales = emptyList(),
            products = listOf(pillow)
        )

        val prodAllocs = impact.allocations.filter { it.targetType == "PRODUCTION" && it.targetId == 10L }
        assertEquals(2, prodAllocs.size)
        assertEquals(1L, prodAllocs[0].sourceBatchId)
        assertEquals(100_000L, prodAllocs[0].qtyGrams)
        assertEquals(18_500_00L, prodAllocs[0].costSantim)
        assertEquals(2L, prodAllocs[1].sourceBatchId)
        assertEquals(60_000L, prodAllocs[1].qtyGrams)
        assertEquals(12_000_00L, prodAllocs[1].costSantim)
        assertEquals(30_500_00L, prodAllocs.sumOf { it.costSantim })
    }

    @Test
    fun resolvesRecipeVersionByBusinessDate() {
        val v1 = RecipeVersionEntity(
            id = 1, productId = 1, effectiveFromDate = "2026-12-01",
            cottonGramsPerUnit = 500L, clothKind = MaterialKind.CLOTH_WHITE, mmPerCover = 500L
        )
        val v2 = RecipeVersionEntity(
            id = 2, productId = 1, effectiveFromDate = "2027-01-01",
            cottonGramsPerUnit = 600L, clothKind = MaterialKind.CLOTH_WHITE, mmPerCover = 520L
        )

        val oldRecipe = CostingEngine.resolveRecipeForDate(listOf(v1, v2), 1L, "2026-12-20")
        val newRecipe = CostingEngine.resolveRecipeForDate(listOf(v1, v2), 1L, "2027-01-02")
        assertEquals(500L, oldRecipe?.cottonGramsPerUnit)
        assertEquals(600L, newRecipe?.cottonGramsPerUnit)
    }

    @Test
    fun marksSaleBeforeStockExistsAsEstimatedThenUpdatesWhenStockArrives() {
        val mattress = ProductEntity(
            id = 1, name = "Mattress", category = "Mattress", type = ProductType.BOUGHT,
            sellingPriceSantim = 450_000L
        )
        val sale = SaleEntity(
            id = 5, receiptNumber = "HG-1", dateEpochMillis = millis("2027-01-02"),
            businessDate = "2027-01-02", locationCode = LocationCodes.SHOP_1,
            productId = 1, qty = 2.0, priceUsedSantim = 450_000L,
            unitCostSnapshotSantim = null, costStatus = V3Conversion.COST_STATUS_UNKNOWN
        )

        // Before any purchase exists:
        assertFalse(
            RecalculationEngine.hasStockOnDate(
                productId = 1L, businessDate = "2027-01-02", qtyNeeded = 2.0,
                purchases = emptyList(), productionLogs = emptyList(), sales = emptyList()
            )
        )
        val beforeImpact = RecalculationEngine.recompute(
            materials = emptyList(), purchases = emptyList(), sewingLogs = emptyList(),
            productionLogs = emptyList(), sales = listOf(sale), products = listOf(mattress)
        )
        assertEquals(1, beforeImpact.affectedSalesCount)
        assertEquals(V3Conversion.COST_STATUS_ESTIMATED, beforeImpact.saleChanges.single().newCostStatus)

        // Now a backdated purchase arrives on 2027-01-01 (3,000 Br each):
        val purchase = ProductPurchaseEntity(
            id = 9, dateEpochMillis = millis("2027-01-01"), businessDate = "2027-01-01",
            productId = 1, qty = 5.0, totalCostSantim = 1_500_000L // 3,000 Br/unit
        )
        assertTrue(
            RecalculationEngine.hasStockOnDate(
                productId = 1L, businessDate = "2027-01-02", qtyNeeded = 2.0,
                purchases = listOf(purchase), productionLogs = emptyList(), sales = emptyList()
            )
        )
        val estimatedSale = sale.copy(
            unitCostSnapshotSantim = 320_000L, // 3,200 Br estimated
            costStatus = V3Conversion.COST_STATUS_ESTIMATED
        )
        val afterImpact = RecalculationEngine.recompute(
            materials = emptyList(), purchases = listOf(purchase), sewingLogs = emptyList(),
            productionLogs = emptyList(), sales = listOf(estimatedSale), products = listOf(mattress)
        )
        assertEquals(1, afterImpact.affectedSalesCount)
        val ch = afterImpact.saleChanges.single()
        assertEquals(V3Conversion.COST_STATUS_SAVED, ch.newCostStatus)
        assertEquals(300_000L, ch.newUnitCostSantim) // 3,000 Br actual FIFO
        // Cost dropped from 3200 to 3000 on 2 units -> profit +400.00 Br
        assertEquals(40_000L, afterImpact.profitChangeSantim)
        assertEquals("This changes 1 sale, profit +400.00 Br", afterImpact.summaryMessage("Br"))
    }

    @Test
    fun keepsMigratedSavedCostsUnchangedUnlessBatchExplicitlyCorrected() {
        val mattress = ProductEntity(
            id = 1, name = "Mattress", category = "Mattress", type = ProductType.BOUGHT,
            sellingPriceSantim = 450_000L
        )
        val purchase = ProductPurchaseEntity(
            id = 1, dateEpochMillis = millis("2027-01-01"), businessDate = "2027-01-01",
            productId = 1, qty = 5.0, totalCostSantim = 1_600_000L // 3,200 Br/unit (changed!)
        )
        val migratedSale = SaleEntity(
            id = 1, receiptNumber = "HG-OLD", dateEpochMillis = millis("2027-01-02"),
            businessDate = "2027-01-02", locationCode = LocationCodes.SHOP_1,
            productId = 1, qty = 2.0, priceUsedSantim = 450_000L,
            unitCostSnapshotSantim = 300_000L, // saved at migration (3,000 Br)
            costStatus = V3Conversion.COST_STATUS_SAVED
        )

        // Default pass preserves migrated SAVED cost unchanged
        val preserved = RecalculationEngine.recompute(
            materials = emptyList(), purchases = listOf(purchase), sewingLogs = emptyList(),
            productionLogs = emptyList(), sales = listOf(migratedSale), products = listOf(mattress),
            preserveSavedCosts = true
        )
        assertEquals(0, preserved.affectedSalesCount)

        // Explicit batch correction recalculates and reports profit impact (-400.00 Br)
        val corrected = RecalculationEngine.recompute(
            materials = emptyList(), purchases = listOf(purchase), sewingLogs = emptyList(),
            productionLogs = emptyList(), sales = listOf(migratedSale), products = listOf(mattress),
            preserveSavedCosts = true,
            correctedPurchaseBatchIds = setOf(1L)
        )
        assertEquals(1, corrected.affectedSalesCount)
        assertEquals(320_000L, corrected.saleChanges.single().newUnitCostSantim)
        assertEquals(-40_000L, corrected.profitChangeSantim)
        assertEquals("This changes 1 sale, profit -400.00 Br", corrected.summaryMessage("Br"))
    }
}

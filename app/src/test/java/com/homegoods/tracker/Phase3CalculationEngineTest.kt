package com.homegoods.tracker

import com.homegoods.tracker.data.local.entity.*
import com.homegoods.tracker.data.local.migration.V3Conversion
import com.homegoods.tracker.domain.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

/**
 * Tests for Phase 3 calculation engine split and Section 4/5 fixes.
 * Uses test values only (not real business prices).
 */
class Phase3CalculationEngineTest {

    private val today: LocalDate = LocalDate.of(2027, 1, 2)
    private val zone: ZoneId = ZoneId.of("UTC")
    private fun millisOn(date: LocalDate): Long =
        date.atStartOfDay(zone).toInstant().toEpochMilli() + 43_200_000L

    // =========================================================================
    // Section 5 Required Tests (exact spec numbers)
    // =========================================================================

    @Test
    fun required_landedCostAndCottonPerPillow() {
        // 3,000 kg for 540,000 Br plus 15,000 Br fees = 185 Br/kg.
        // Cotton cost: 92.50 Br at 0.5 kg, 148 Br at 0.8 kg.
        val batch = MaterialPurchaseEntity(
            id = 1,
            batchNumber = "COT-REQ-1",
            dateEpochMillis = millisOn(today),
            businessDate = today.toString(),
            materialKind = MaterialKind.COTTON,
            qtyGrams = Units.kgToGrams(3_000.0),
            totalCostSantim = Units.birrToSantim(540_000.0),
            transportFeeSantim = Units.birrToSantim(15_000.0)
        )
        assertEquals(555_000_00L, batch.landedCostSantim)
        val perKgSantim = CostingEngine.landedCostPerKgSantim(batch)
        assertEquals(18_500L, perKgSantim) // 185.00 Br/kg

        assertEquals(9_250L, CostingEngine.cottonCostForGramsSantim(perKgSantim, 500L))   // 92.50 Br
        assertEquals(14_800L, CostingEngine.cottonCostForGramsSantim(perKgSantim, 800L))  // 148.00 Br
    }

    @Test
    fun required_fifoAllocationAcrossTwoCottonBatches() {
        // 100 kg left at 185 plus a new batch at 200. Using 160 kg costs 30,500 Br.
        val batch1 = MaterialPurchaseEntity(
            id = 1,
            batchNumber = "COT-1",
            dateEpochMillis = millisOn(today.minusDays(5)),
            businessDate = today.minusDays(5).toString(),
            materialKind = MaterialKind.COTTON,
            qtyGrams = Units.kgToGrams(100.0),
            totalCostSantim = Units.birrToSantim(18_500.0) // 185 Br/kg
        )
        val batch2 = MaterialPurchaseEntity(
            id = 2,
            batchNumber = "COT-2",
            dateEpochMillis = millisOn(today.minusDays(1)),
            businessDate = today.minusDays(1).toString(),
            materialKind = MaterialKind.COTTON,
            qtyGrams = Units.kgToGrams(500.0),
            totalCostSantim = Units.birrToSantim(100_000.0) // 200 Br/kg
        )
        val result = CostingEngine.allocateCottonFifo(
            batches = listOf(batch1, batch2),
            neededGrams = Units.kgToGrams(160.0),
            explicitBatchId = null,
            targetType = "PRODUCTION",
            targetId = 10L,
            businessDate = today.toString()
        )
        assertEquals(30_500_00L, result.totalCostSantim) // 100*185 + 60*200 = 18500 + 12000 = 30500
        assertEquals(2, result.allocations.size)
        assertEquals(100_000L, result.allocations[0].qtyGrams)
        assertEquals(18_500_00L, result.allocations[0].costSantim)
        assertEquals(60_000L, result.allocations[1].qtyGrams)
        assertEquals(12_000_00L, result.allocations[1].costSantim)
        // Exact sum invariant
        assertEquals(result.totalCostSantim, result.allocations.sumOf { it.costSantim })
    }

    @Test
    fun required_cottonVarianceCalculation() {
        // 200 pillows at 0.5 kg using 104 kg = 4 kg over, 740 Br at 185.
        val v = CostingEngine.computeCottonVariance(
            goodPillows = 200.0,
            recipeGramsPerUnit = 500L,
            actualCottonGrams = 104_000L,
            costPerKgSantim = 18_500L // 185 Br/kg
        )
        assertEquals(100_000L, v.expectedGrams)
        assertEquals(4_000L, v.varianceGrams)
        assertEquals(4.0, v.varianceKg, 0.0001)
        assertEquals(74_000L, v.varianceCostSantim) // 740.00 Br
    }

    @Test
    fun required_moneyBackPillowCount() {
        // Selling at 350, with cover 50 and filling 3, leaves 297 per pillow toward cotton.
        // Money back on 555,000 Br needs 1,869 pillows.
        val contribution = PlanningEngine.contributionTowardCottonSantim(
            sellingPriceSantim = 35_000L,
            coverCostSantim = 5_000L,
            fillingPaySantim = 300L
        )
        assertEquals(29_700L, contribution) // 297.00 Br
        val needed = PlanningEngine.pillowsToBreakEven(
            investedSantim = 555_000_00L,
            contributionPerPillowSantim = contribution
        )
        assertEquals(1_869, needed)
    }

    // =========================================================================
    // Section 4 Bug Fixes
    // =========================================================================

    @Test
    fun fix2_expectedDrawerCashSubtractsAllCashOutAndHandlesDrawerEvents() {
        val snap = BusinessEngine.computeSnapshot(
            settings = AppSettingsEntity(shop1Name = "Shop 1", shop2Name = "Shop 2"),
            workers = listOf(WorkerEntity(id = 1, name = "Owner", role = UserRole.OWNER), WorkerEntity(id = 2, name = "Worker", role = UserRole.STORAGE)),
            products = listOf(ProductEntity(id = 1, name = "Pillow", category = "Pillow", type = ProductType.MADE, sellingPriceSantim = 35_000L)),
            parties = listOf(
                PartyEntity(id = 1, name = "Customer A", type = PartyType.CUSTOMER),
                PartyEntity(id = 2, name = "Supplier B", type = PartyType.SUPPLIER)
            ),
            sales = listOf(
                SaleEntity(id = 1, receiptNumber = "R1", dateEpochMillis = millisOn(today), businessDate = today.toString(), locationCode = LocationCodes.SHOP_1, productId = 1, qty = 10.0, priceUsedSantim = 35_000L, unitCostSnapshotSantim = 10_000L, paymentMethod = PaymentMethod.CASH, paidAmountSantim = 350_000L) // +3500
            ),
            materials = listOf(
                MaterialPurchaseEntity(id = 1, dateEpochMillis = millisOn(today), businessDate = today.toString(), materialKind = MaterialKind.COTTON, qtyGrams = 10_000L, totalCostSantim = 40_000L, paymentMethod = PaymentMethod.CASH, paidNowSantim = 40_000L, paidFromDrawer = LocationCodes.SHOP_1) // -400
            ),
            purchases = listOf(
                ProductPurchaseEntity(id = 1, dateEpochMillis = millisOn(today), businessDate = today.toString(), productId = 1, qty = 2.0, totalCostSantim = 30_000L, paymentMethod = PaymentMethod.CASH, paidNowSantim = 30_000L, paidFromDrawer = LocationCodes.SHOP_1) // -300
            ),
            sewingLogs = emptyList(),
            productionLogs = emptyList(),
            transfers = emptyList(),
            adjustments = emptyList(),
            debtPayments = listOf(
                DebtPaymentEntity(id = 1, dateEpochMillis = millisOn(today), businessDate = today.toString(), partyId = 1, amountSantim = 50_000L, paymentMethod = PaymentMethod.CASH, locationCode = LocationCodes.SHOP_1, paidFromDrawer = LocationCodes.SHOP_1), // +500 collected
                DebtPaymentEntity(id = 2, dateEpochMillis = millisOn(today), businessDate = today.toString(), partyId = 2, amountSantim = 20_000L, paymentMethod = PaymentMethod.CASH, locationCode = LocationCodes.SHOP_1, paidFromDrawer = LocationCodes.SHOP_1)  // -200 supplier paid
            ),
            expenses = listOf(
                ExpenseEntity(id = 1, dateEpochMillis = millisOn(today), businessDate = today.toString(), category = "Rent", locationCode = LocationCodes.SHOP_1, paidFromDrawer = LocationCodes.SHOP_1, description = "Tea", amountSantim = 10_000L, paymentMethod = PaymentMethod.CASH) // -100
            ),
            workerPays = listOf(
                WorkerPayEntity(id = 1, dateEpochMillis = millisOn(today), businessDate = today.toString(), workerId = 2, payType = WorkerPayType.PIECE_PAY, amountPaidSantim = 25_000L, paymentMethod = PaymentMethod.CASH, paidFromDrawer = LocationCodes.SHOP_1) // -250
            ),
            dailyClosings = emptyList(),
            drawerEvents = listOf(
                DrawerEventEntity(id = 1, businessDate = today.toString(), locationCode = LocationCodes.SHOP_1, eventType = CashEngine.EVENT_OPENING_CASH, amountSantim = 100_000L), // +1000
                DrawerEventEntity(id = 2, businessDate = today.toString(), locationCode = LocationCodes.SHOP_1, eventType = CashEngine.EVENT_HANDED_TO_OWNER, amountSantim = 150_000L) // -1500
            ),
            today = today,
            zone = zone
        )
        // Expected: (1000 + 3500 + 500) - (100 + 400 + 300 + 200 + 250 + 1500) = 5000 - 2750 = 2250.00 Br
        assertEquals(2250.0, snap.expectedCashForShopOnDate(LocationCodes.SHOP_1, today), 0.001)
    }

    @Test
    fun fix3_netProfitSubtractsDamagedLostShortagesAndWriteOffs() {
        val snap = BusinessEngine.computeSnapshot(
            settings = AppSettingsEntity(),
            workers = listOf(WorkerEntity(id = 1, name = "Owner", role = UserRole.OWNER)),
            products = listOf(ProductEntity(id = 1, name = "Pillow", category = "Pillow", type = ProductType.MADE, sellingPriceSantim = 35_000L, manualCostSantim = 10_000L)),
            parties = listOf(PartyEntity(id = 1, name = "Cust", type = PartyType.CUSTOMER)),
            sales = listOf(
                SaleEntity(id = 1, receiptNumber = "S1", dateEpochMillis = millisOn(today), businessDate = today.toString(), locationCode = LocationCodes.SHOP_1, productId = 1, qty = 10.0, priceUsedSantim = 35_000L, unitCostSnapshotSantim = 10_000L, paymentMethod = PaymentMethod.CASH, paidAmountSantim = 350_000L)
                // Sales 3500, COGS 1000, Gross 2500
            ),
            materials = emptyList(),
            purchases = emptyList(),
            sewingLogs = emptyList(),
            productionLogs = emptyList(),
            transfers = emptyList(),
            adjustments = listOf(
                AdjustmentEntity(id = 1, dateEpochMillis = millisOn(today), businessDate = today.toString(), locationCode = LocationCodes.SHOP_1, productId = 1, qtyChange = -2.0, reason = "Damaged rain", kind = V3Conversion.ADJ_KIND_DAMAGED, unitCostSnapshotSantim = 10_000L) // -200
            ),
            debtPayments = listOf(
                DebtPaymentEntity(id = 1, dateEpochMillis = millisOn(today), businessDate = today.toString(), partyId = 1, amountSantim = 5_000L, isWriteOff = true) // -50 written off
            ),
            expenses = listOf(
                ExpenseEntity(id = 1, dateEpochMillis = millisOn(today), businessDate = today.toString(), category = "Rent", locationCode = LocationCodes.SHOP_1, description = "Rent", amountSantim = 30_000L) // -300
            ),
            workerPays = emptyList(),
            dailyClosings = listOf(
                DailyCashClosingEntity(id = 1, dateEpochMillis = millisOn(today), businessDate = today.toString(), locationCode = LocationCodes.SHOP_1, closedByWorkerId = 1, expectedCashSantim = 100_000L, countedCashSantim = 92_000L, varianceSantim = -8_000L) // -80 shortage
            ),
            today = today,
            zone = zone
        )
        val dash = snap.dashboardToday
        assertEquals(2500.0, dash.grossProfit, 0.001)
        assertEquals(200.0, dash.damagedOrLostValue, 0.001)
        assertEquals(80.0, dash.cashShortagesTotal, 0.001)
        assertEquals(50.0, dash.writtenOffDebtsTotal, 0.001)
        // Net = 2500 - 300 - 200 - 80 - 50 = 1870.00 Br
        assertEquals(1870.0, dash.netProfit, 0.001)
    }

    @Test
    fun fix4_unknownCostCustomSaleIsExcludedFromProfit() {
        val snap = BusinessEngine.computeSnapshot(
            settings = AppSettingsEntity(),
            workers = listOf(WorkerEntity(id = 1, name = "Owner", role = UserRole.OWNER)),
            products = emptyList(),
            parties = emptyList(),
            sales = listOf(
                SaleEntity(id = 1, receiptNumber = "C1", dateEpochMillis = millisOn(today), businessDate = today.toString(), locationCode = LocationCodes.SHOP_2, productId = null, itemDescription = "Custom cushion", qty = 1.0, priceUsedSantim = 90_000L, unitCostSnapshotSantim = null, costStatus = V3Conversion.COST_STATUS_UNKNOWN, paidAmountSantim = 90_000L),
                SaleEntity(id = 2, receiptNumber = "C2", dateEpochMillis = millisOn(today), businessDate = today.toString(), locationCode = LocationCodes.SHOP_2, productId = null, itemDescription = "Custom blanket", qty = 1.0, priceUsedSantim = 50_000L, unitCostSnapshotSantim = 30_000L, costStatus = V3Conversion.COST_STATUS_SAVED, paidAmountSantim = 50_000L)
            ),
            materials = emptyList(),
            purchases = emptyList(),
            sewingLogs = emptyList(),
            productionLogs = emptyList(),
            transfers = emptyList(),
            adjustments = emptyList(),
            debtPayments = emptyList(),
            expenses = emptyList(),
            workerPays = emptyList(),
            dailyClosings = emptyList(),
            today = today,
            zone = zone
        )
        val dash = snap.dashboardToday
        assertEquals(1400.0, dash.salesTotal, 0.001)
        assertEquals(300.0, dash.costOfGoodsSold, 0.001)
        assertEquals(200.0, dash.grossProfit, 0.001) // NOT 1100!
        assertEquals(200.0, dash.netProfit, 0.001)
        assertEquals(1, dash.unknownCostSalesCount)
        assertEquals(900.0, dash.unknownCostSalesTotal, 0.001)
        assertTrue(snap.saleChecks.first { it.sale.id == 1L }.isCostUnknown)
        assertFalse(snap.saleChecks.first { it.sale.id == 2L }.isCostUnknown)
    }

    @Test
    fun fix5_pillowCostUsesFifoNotAllTimeAverageCotton() {
        val cotton1 = MaterialPurchaseEntity(id = 1, dateEpochMillis = millisOn(today.minusDays(5)), businessDate = today.minusDays(5).toString(), materialKind = MaterialKind.COTTON, qtyGrams = 100_000L, totalCostSantim = 18_500_00L) // 185 Br/kg
        val cotton2 = MaterialPurchaseEntity(id = 2, dateEpochMillis = millisOn(today.minusDays(1)), businessDate = today.minusDays(1).toString(), materialKind = MaterialKind.COTTON, qtyGrams = 1_000_000L, totalCostSantim = 200_000_00L) // 200 Br/kg
        val pillow = ProductEntity(id = 1, name = "White Pillow", category = "Pillow", type = ProductType.MADE, sellingPriceSantim = 35_000L, cottonGramsPerUnit = 500L, clothKind = MaterialKind.CLOTH_WHITE, mmPerCover = 500L)
        val prodLog = ProductionEntity(id = 1, dateEpochMillis = millisOn(today), businessDate = today.toString(), workerId = 2, productId = 1, coversGiven = 10.0, cottonGivenGrams = 5_000L, standardCottonGramsPerUnit = 500L, expectedCottonGrams = 5_000L, pillowsMade = 10.0, ratePerPieceUsedSantim = 300L)

        val costing = BusinessEngine.computeCosting(
            materials = listOf(cotton1, cotton2),
            sewingLogs = emptyList(),
            productionLogs = listOf(prodLog),
            products = listOf(pillow)
        )
        val econ = costing.pillowEconomics.single()
        // FIFO cotton cost is 185 Br/kg (oldest batch), NOT the all-time average ~198.64 Br/kg!
        assertEquals(185.0, econ.cottonCostPerKgUsed, 0.01)
        assertEquals(92.50, econ.cottonCostPerPillow, 0.01)
    }

    @Test
    fun fix6_batchProfitDoesNotCountUnsoldPillowsAsRevenue() {
        val cotton = MaterialPurchaseEntity(id = 1, dateEpochMillis = millisOn(today.minusDays(3)), businessDate = today.minusDays(3).toString(), materialKind = MaterialKind.COTTON, qtyGrams = 100_000L, totalCostSantim = 10_000_00L) // 100 Br/kg
        val cloth = MaterialPurchaseEntity(id = 2, dateEpochMillis = millisOn(today.minusDays(3)), businessDate = today.minusDays(3).toString(), materialKind = MaterialKind.CLOTH_WHITE, qtyGrams = 10_000L, mmPerKg = 4_000L, totalCostSantim = 2_000_00L) // 50 Br/m
        val pillow = ProductEntity(id = 1, name = "White Pillow", category = "Pillow", type = ProductType.MADE, sellingPriceSantim = 35_000L, cottonGramsPerUnit = 500L, clothKind = MaterialKind.CLOTH_WHITE, mmPerCover = 500L)
        val sew = SewingEntity(id = 1, dateEpochMillis = millisOn(today.minusDays(2)), businessDate = today.minusDays(2).toString(), workerId = 2, clothKind = MaterialKind.CLOTH_WHITE, clothBatchId = 2, productId = 1, clothGivenMm = 5_000L, coversReturned = 10.0, ratePerPieceUsedSantim = 1_000L)
        val prod = ProductionEntity(id = 1, dateEpochMillis = millisOn(today.minusDays(1)), businessDate = today.minusDays(1).toString(), workerId = 3, productId = 1, cottonBatchId = 1, clothBatchId = 2, coversGiven = 10.0, cottonGivenGrams = 5_000L, standardCottonGramsPerUnit = 500L, expectedCottonGrams = 5_000L, pillowsMade = 10.0, ratePerPieceUsedSantim = 500L)

        // ZERO sales! Unsold pillows must NOT count as realized revenue.
        val costingNoSales = BusinessEngine.computeCosting(
            materials = listOf(cotton, cloth),
            sewingLogs = listOf(sew),
            productionLogs = listOf(prod),
            products = listOf(pillow),
            sales = emptyList()
        )
        val cotBatch = costingNoSales.materialBatches.first { it.purchase.id == 1L }
        assertEquals(0.0, cotBatch.revenueAttributed, 0.001)
    }

    @Test
    fun fix7_coversPoolIsSeparatedByClothKind() {
        val whitePillow = ProductEntity(id = 1, name = "White Pillow", category = "Pillow", type = ProductType.MADE, sellingPriceSantim = 35_000L, cottonGramsPerUnit = 500L, clothKind = MaterialKind.CLOTH_WHITE, mmPerCover = 500L)
        val colorPillow = ProductEntity(id = 2, name = "Color Pillow", category = "Pillow", type = ProductType.MADE, sellingPriceSantim = 48_000L, cottonGramsPerUnit = 800L, clothKind = MaterialKind.CLOTH_COLOR, mmPerCover = 550L)
        val cotton = MaterialPurchaseEntity(id = 1, dateEpochMillis = millisOn(today), businessDate = today.toString(), materialKind = MaterialKind.COTTON, qtyGrams = 100_000L, totalCostSantim = 10_000_00L)
        val sewWhiteOnly = SewingEntity(id = 1, dateEpochMillis = millisOn(today), businessDate = today.toString(), workerId = 2, clothKind = MaterialKind.CLOTH_WHITE, productId = 1, clothGivenMm = 20_000L, coversReturned = 40.0, ratePerPieceUsedSantim = 1_000L)

        val costing = BusinessEngine.computeCosting(
            materials = listOf(cotton),
            sewingLogs = listOf(sewWhiteOnly),
            productionLogs = emptyList(),
            products = listOf(whitePillow, colorPillow)
        )
        val whiteEcon = costing.pillowEconomics.first { it.product.id == 1L }
        val colorEcon = costing.pillowEconomics.first { it.product.id == 2L }
        assertEquals(40, whiteEcon.maxMoreFromCovers)
        assertEquals(0, colorEcon.maxMoreFromCovers) // Must NOT steal white covers!
    }

    @Test
    fun planningEngine_optimizesTwoPillowSplitAndForecastsRunOut() {
        val split = PlanningEngine.bestTwoTypeSplit(
            cottonKgAvailable = 10.0,
            typeA = PlanningEngine.PillowPlanInput("White", cottonKg = 0.5, profitPerUnit = 200.0, maxFromClothAndCovers = 10),
            typeB = PlanningEngine.PillowPlanInput("Color", cottonKg = 0.8, profitPerUnit = 250.0, maxFromClothAndCovers = 10)
        )
        // Best: make all 10 White (5 kg cotton, profit 2000) + 6 Color (4.8 kg cotton, profit 1500) = 3500
        assertEquals(10, split.qtyA)
        assertEquals(6, split.qtyB)
        assertEquals(3500.0, split.expectedProfit, 0.001)

        assertEquals("Not enough data yet", PlanningEngine.forecastRunOutDays(100.0, 50.0, daysOfData = 10))
        assertEquals("20 days left", PlanningEngine.forecastRunOutDays(100.0, 140.0, daysOfData = 28))
    }

    @Test
    fun stockEngine_shop1UnrecordedSalesFormula() {
        val unrecorded = StockEngine.unrecordedSalesQty(
            lastCount = 10.0,
            received = 25.0,
            sentBack = 2.0,
            damaged = 1.0,
            recordedSales = 18.0,
            thisCount = 11.0
        )
        // 10 + 25 - 2 - 1 - 18 - 11 = 3
        assertEquals(3.0, unrecorded, 0.001)
    }

    @Test
    fun salarySpreadByDayAndTwoStepWipExcludedFromFinishedStock() {
        val worker = WorkerEntity(
            id = 1,
            name = "Shop 1 worker",
            role = UserRole.SHOP,
            assignedLocation = LocationCodes.SHOP_1,
            baseMonthlySalarySantim = 300_000L, // 3000 Br/month = 100 Br/day (on 30-day month basis)
            startDate = today.minusDays(9).toString() // 10 days inclusive
        )
        val earnedSantim = ProfitEngine.workerEarnedSalarySantim(worker, today)
        assertEquals(100_000L, earnedSantim) // 10 days * 100 Br/day = 1000 Br

        val wipProd = ProductionEntity(
            id = 1,
            dateEpochMillis = millisOn(today),
            businessDate = today.toString(),
            workerId = 2,
            productId = 1,
            coversGiven = 20.0,
            cottonGivenGrams = 10_000L,
            pillowsMade = 0.0,
            status = V3Conversion.WORK_STATUS_GIVEN
        )
        val stock = StockEngine.computeStockRows(
            products = listOf(ProductEntity(id = 1, name = "Pillow", category = "Pillow", type = ProductType.MADE)),
            purchases = emptyList(),
            productionLogs = listOf(wipProd),
            transfers = emptyList(),
            sales = emptyList(),
            adjustments = emptyList(),
            unitCostMap = mapOf(1L to 100.0)
        )
        assertEquals(0.0, stock.single().storageNow, 0.001)
    }
}

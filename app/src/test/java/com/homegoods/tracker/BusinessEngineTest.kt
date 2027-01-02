package com.homegoods.tracker

import com.homegoods.tracker.data.local.entity.*
import com.homegoods.tracker.domain.BusinessEngine
import com.homegoods.tracker.domain.LocationCodes
import com.homegoods.tracker.domain.ReceiptFormatter
import com.homegoods.tracker.domain.Units
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class BusinessEngineTest {

    private val today: LocalDate = LocalDate.of(2026, 12, 26)
    private val zone: ZoneId = ZoneId.of("UTC")
    private val todayMillis: Long = today.atStartOfDay(zone).toInstant().toEpochMilli() + 3_600_000L

    private fun sampleSnapshot(
        includeExtraTransferProblem: Boolean = false
    ) = BusinessEngine.computeSnapshot(
        settings = AppSettingsEntity(
            businessName = "Test Home Goods",
            storageName = "Storage",
            shop1Name = "Shop 1",
            shop2Name = "Shop 2",
            dailyExtraSantim = Units.birrToSantim(50.0),
            monthlyExtraSantim = Units.birrToSantim(500.0)
        ),
        workers = listOf(
            WorkerEntity(id = 1, name = "Owner", role = UserRole.OWNER),
            WorkerEntity(id = 2, name = "Sewing worker", role = UserRole.SEWING, ratePerPieceSantim = Units.birrToSantim(5.0)),
            WorkerEntity(id = 3, name = "Storage worker 1", role = UserRole.STORAGE, ratePerPieceSantim = Units.birrToSantim(3.0)),
            WorkerEntity(id = 4, name = "Shop worker", role = UserRole.SHOP, assignedLocation = LocationCodes.SHOP_1, baseMonthlySalarySantim = Units.birrToSantim(4000.0), legacyMonthsWorked = 1.0)
        ),
        products = listOf(
            ProductEntity(id = 1, name = "Cotton Pillow", category = "Pillow", type = ProductType.MADE, sellingPriceSantim = Units.birrToSantim(350.0), lowStockLevel = 15.0, shop1TargetQty = 20.0, shop2TargetQty = 15.0),
            ProductEntity(id = 2, name = "Mattress", category = "Mattress", type = ProductType.BOUGHT, sellingPriceSantim = Units.birrToSantim(4500.0), lowStockLevel = 3.0, shop1TargetQty = 3.0, shop2TargetQty = 2.0)
        ),
        parties = listOf(
            PartyEntity(id = 1, name = "Abebe", type = PartyType.CUSTOMER, openingBalanceSantim = Units.birrToSantim(100.0)),
            PartyEntity(id = 2, name = "Mattress supplier", type = PartyType.SUPPLIER, openingBalanceSantim = 0L)
        ),
        sales = listOf(
            SaleEntity(id = 1, receiptNumber = "HG-1", dateEpochMillis = todayMillis, locationCode = LocationCodes.SHOP_1, productId = 1, qty = 2.0, priceUsedSantim = Units.birrToSantim(350.0), unitCostSnapshotSantim = null, customerId = 1, paidAmountSantim = Units.birrToSantim(300.0)),
            SaleEntity(id = 2, receiptNumber = "HG-2", dateEpochMillis = todayMillis, locationCode = LocationCodes.SHOP_1, productId = 2, qty = 1.0, priceUsedSantim = Units.birrToSantim(4500.0), unitCostSnapshotSantim = null, customerId = null, paidAmountSantim = Units.birrToSantim(4500.0))
        ),
        materials = listOf(
            MaterialPurchaseEntity(id = 1, dateEpochMillis = todayMillis, materialKind = MaterialKind.CLOTH_WHITE, qtyGrams = 0L, qtyMm = Units.metersToMm(100.0), totalMmEstimate = Units.metersToMm(100.0), purchaseUnit = "m", totalCostSantim = Units.birrToSantim(5000.0), supplierId = 2, paidNowSantim = Units.birrToSantim(5000.0)),
            MaterialPurchaseEntity(id = 2, dateEpochMillis = todayMillis, materialKind = MaterialKind.COTTON, qtyGrams = Units.kgToGrams(20.0), purchaseUnit = "kg", totalCostSantim = Units.birrToSantim(2000.0), supplierId = 2, paidNowSantim = Units.birrToSantim(2000.0))
        ),
        purchases = listOf(
            ProductPurchaseEntity(id = 1, dateEpochMillis = todayMillis, productId = 2, qty = 5.0, totalCostSantim = Units.birrToSantim(15000.0), receivedAtLocationCode = "", supplierId = 2, paidNowSantim = Units.birrToSantim(10000.0))
        ),
        sewingLogs = listOf(
            SewingEntity(id = 1, dateEpochMillis = todayMillis, workerId = 2, clothGivenMm = Units.metersToMm(20.0), coversReturned = 40.0, ratePerPieceUsedSantim = Units.birrToSantim(5.0))
        ),
        productionLogs = listOf(
            ProductionEntity(id = 1, dateEpochMillis = todayMillis, workerId = 3, productId = 1, coversGiven = 20.0, cottonGivenGrams = Units.kgToGrams(10.0), pillowsMade = 20.0, ratePerPieceUsedSantim = Units.birrToSantim(3.0))
        ),
        transfers = buildList {
            add(TransferEntity(id = 1, dateEpochMillis = todayMillis, productId = 1, fromLocationCode = LocationCodes.STORAGE, toLocationCode = LocationCodes.SHOP_1, qty = 15.0))
            add(TransferEntity(id = 2, dateEpochMillis = todayMillis, productId = 2, fromLocationCode = LocationCodes.STORAGE, toLocationCode = LocationCodes.SHOP_1, qty = 2.0))
            if (includeExtraTransferProblem) {
                add(TransferEntity(id = 3, dateEpochMillis = todayMillis, productId = 1, fromLocationCode = LocationCodes.SHOP_1, toLocationCode = LocationCodes.SHOP_1, qty = 1.0))
            }
        },
        adjustments = listOf(
            AdjustmentEntity(id = 1, dateEpochMillis = todayMillis, locationCode = LocationCodes.SHOP_1, productId = 1, qtyChange = -1.0, reason = "damaged")
        ),
        debtPayments = listOf(
            DebtPaymentEntity(id = 1, dateEpochMillis = todayMillis, partyId = 1, amountSantim = Units.birrToSantim(200.0), locationCode = LocationCodes.SHOP_1)
        ),
        expenses = listOf(
            ExpenseEntity(id = 1, dateEpochMillis = todayMillis, category = "Rent", locationCode = LocationCodes.SHOP_1, description = "Rent", amountSantim = Units.birrToSantim(1500.0))
        ),
        workerPays = listOf(
            WorkerPayEntity(id = 1, dateEpochMillis = todayMillis, workerId = 2, payType = WorkerPayType.PIECE_PAY, amountPaidSantim = Units.birrToSantim(100.0)),
            WorkerPayEntity(id = 2, dateEpochMillis = todayMillis, workerId = 4, payType = WorkerPayType.DAILY_EXTRA, amountPaidSantim = Units.birrToSantim(50.0))
        ),
        dailyClosings = emptyList(),
        today = today,
        zone = zone
    )

    @Test
    fun pillowCostingMatchesWorkbookFormulas() {
        val c = sampleSnapshot().costing
        assertEquals(50.0, c.avgClothPerM, 0.001)
        assertEquals(100.0, c.avgCottonPerKg, 0.001)
        assertEquals(25.0, c.clothCostPerCover, 0.001)
        assertEquals(5.0, c.sewingFeePerCover, 0.001)
        assertEquals(30.0, c.costPerCover, 0.001)
        assertEquals(50.0, c.cottonCostPerPillow, 0.001)
        assertEquals(3.0, c.makingFeePerPillow, 0.001)
        assertEquals(83.0, c.costPerFinishedPillow, 0.001)

        assertEquals(80.0, c.clothInHandM, 0.001)
        assertEquals(10.0, c.cottonInHandKg, 0.001)
        assertEquals(20.0, c.coversInHand, 0.001)
    }

    @Test
    fun stockAndRefillMatchWorkbookFormulas() {
        val snap = sampleSnapshot()
        val pillow = snap.stockRows.first { it.product.id == 1L }
        assertEquals(5.0, pillow.storageNow, 0.001)
        assertEquals(12.0, pillow.shop1Now, 0.001)
        assertEquals(0.0, pillow.shop2Now, 0.001)
        assertEquals(17.0, pillow.totalNow, 0.001)
        assertFalse(pillow.isLow)
        assertEquals(8.0, pillow.sendToShop1, 0.001)
        assertEquals(15.0, pillow.sendToShop2, 0.001)
        assertEquals("SHORT by 18", pillow.storageCanCoverRefill)

        val mattress = snap.stockRows.first { it.product.id == 2L }
        assertEquals(3.0, mattress.storageNow, 0.001)
        assertEquals(1.0, mattress.shop1Now, 0.001)
        assertEquals(3000.0, mattress.costUsed, 0.001)
    }

    @Test
    fun profitDoesNotDoubleSubtractPiecePay() {
        val dash = sampleSnapshot().dashboardToday
        assertEquals(5200.0, dash.salesTotal, 0.001)
        assertEquals(4800.0, dash.cashReceivedFromSales, 0.001)
        assertEquals(400.0, dash.soldOnCreditUnpaid, 0.001)
        assertEquals(3166.0, dash.costOfGoodsSold, 0.001)
        assertEquals(2034.0, dash.grossProfit, 0.001)
        assertEquals(50.0, dash.shopWorkerPayTotal, 0.001)
        assertEquals(1500.0, dash.expensesTotal, 0.001)
        assertEquals(83.0, dash.damagedOrLostValue, 0.001)
        assertEquals(401.0, dash.netProfit, 0.001) // 2034 - 1500 - 50 - 83 damaged pillow (fix #3)
        assertEquals(1.0, dash.damagedOrLostQty, 0.001)
    }

    @Test
    fun debtsAndWorkersAndDailyCashClosingAreExact() {
        val snap = sampleSnapshot()
        val abebe = snap.debtRows.first { it.party.id == 1L }
        assertEquals(300.0, abebe.theyOweMe, 0.001)
        val sup = snap.debtRows.first { it.party.id == 2L }
        assertEquals(5000.0, sup.iOweThem, 0.001)

        val sewing = snap.workerRows.first { it.worker.id == 2L }
        assertEquals(200.0, sewing.earned, 0.001)
        assertEquals(100.0, sewing.stillOwed, 0.001)

        // 4800 cash sales + 200 debt collected - 1500 cash rent paid from Shop 1 drawer = 3500 (fix #2)
        assertEquals(3500.0, snap.expectedCashForShopOnDate(LocationCodes.SHOP_1, today), 0.001)
    }

    @Test
    fun transferValidationDetectsSameLocation() {
        val snap = sampleSnapshot(includeExtraTransferProblem = true)
        assertEquals(1, snap.dashboardToday.transfersWithProblems)
        assertTrue(snap.transferChecks.any { it.status == "FROM and TO are same" })
    }

    @Test
    fun receiptFormatterIncludesTotalsAndBalance() {
        val sale = SaleEntity(
            receiptNumber = "HG-261226-001",
            dateEpochMillis = todayMillis,
            locationCode = LocationCodes.SHOP_1,
            productId = 1,
            qty = 2.0,
            priceUsedSantim = Units.birrToSantim(350.0),
            unitCostSnapshotSantim = Units.birrToSantim(83.0),
            customerId = 1,
            paidAmountSantim = Units.birrToSantim(300.0)
        )
        val receipt = ReceiptFormatter.formatSaleReceipt(
            businessName = "My Home Goods",
            locationName = "Shop 1",
            productName = "Cotton Pillow",
            sale = sale,
            customerName = "Abebe",
            currencySymbol = "Br"
        )
        assertTrue(receipt.contains("HG-261226-001"))
        assertTrue(receipt.contains("700 Br"))
        assertTrue(receipt.contains("300 Br"))
        assertTrue(receipt.contains("400 Br"))
        assertTrue(receipt.contains("Abebe"))
    }

    @Test
    fun batchClothKgToMetersAndBulkCottonFifoAndVarianceWork() {
        val settings = AppSettingsEntity(
            whiteClothMmPerKg = Units.metersToMm(4.0),
            colorClothMmPerKg = Units.metersToMm(3.5),
            defaultMmPerCover = Units.metersToMm(0.5)
        )
        val workers = listOf(
            WorkerEntity(id = 1, name = "Owner", role = UserRole.OWNER),
            WorkerEntity(id = 2, name = "Sewer", role = UserRole.SEWING, ratePerPieceSantim = Units.birrToSantim(10.0)),
            WorkerEntity(id = 3, name = "Filler", role = UserRole.STORAGE, ratePerPieceSantim = Units.birrToSantim(8.0))
        )
        val whitePillow = ProductEntity(
            id = 1,
            name = "White Abujedi Pillow",
            category = "Pillow",
            type = ProductType.MADE,
            sellingPriceSantim = Units.birrToSantim(350.0),
            cottonGramsPerUnit = Units.kgToGrams(0.5),
            clothKind = MaterialKind.CLOTH_WHITE,
            mmPerCover = Units.metersToMm(0.5)
        )
        val colorPillow = ProductEntity(
            id = 2,
            name = "Color Cherke Pillow",
            category = "Pillow",
            type = ProductType.MADE,
            sellingPriceSantim = Units.birrToSantim(480.0),
            cottonGramsPerUnit = Units.kgToGrams(0.8),
            clothKind = MaterialKind.CLOTH_COLOR,
            mmPerCover = Units.metersToMm(0.55)
        )
        val materials = listOf(
            MaterialPurchaseEntity(
                id = 1, batchNumber = "CLW-01", dateEpochMillis = todayMillis - 86_400_000L * 5,
                materialKind = MaterialKind.CLOTH_WHITE, qtyGrams = Units.kgToGrams(30.0), purchaseUnit = "kg",
                mmPerKg = Units.metersToMm(4.0), totalCostSantim = Units.birrToSantim(6600.0), paidNowSantim = Units.birrToSantim(6600.0)
            ),
            MaterialPurchaseEntity(
                id = 2, batchNumber = "CLW-02", dateEpochMillis = todayMillis - 86_400_000L * 2,
                materialKind = MaterialKind.CLOTH_WHITE, qtyGrams = Units.kgToGrams(20.0), purchaseUnit = "kg",
                mmPerKg = Units.metersToMm(4.0), totalCostSantim = Units.birrToSantim(4840.0), paidNowSantim = Units.birrToSantim(4840.0)
            ),
            MaterialPurchaseEntity(
                id = 3, batchNumber = "COT-01", dateEpochMillis = todayMillis - 86_400_000L * 5,
                materialKind = MaterialKind.COTTON, qtyGrams = Units.kgToGrams(2000.0), purchaseUnit = "kg",
                totalCostSantim = Units.birrToSantim(200000.0), paidNowSantim = Units.birrToSantim(200000.0)
            ),
            MaterialPurchaseEntity(
                id = 4, batchNumber = "COT-02", dateEpochMillis = todayMillis - 86_400_000L * 1,
                materialKind = MaterialKind.COTTON, qtyGrams = Units.kgToGrams(500.0), purchaseUnit = "kg",
                totalCostSantim = Units.birrToSantim(56000.0), paidNowSantim = Units.birrToSantim(56000.0)
            )
        )
        val sewing = listOf(
            SewingEntity(
                id = 1, dateEpochMillis = todayMillis - 86_400_000L * 3,
                workerId = 2, clothKind = MaterialKind.CLOTH_WHITE, clothBatchId = 1,
                productId = 1, clothGivenMm = Units.metersToMm(40.0), coversReturned = 80.0, ratePerPieceUsedSantim = Units.birrToSantim(10.0)
            )
        )
        val production = listOf(
            ProductionEntity(
                id = 1, dateEpochMillis = todayMillis - 86_400_000L * 2,
                workerId = 3, productId = 2, cottonBatchId = 3,
                coversGiven = 60.0, cottonGivenGrams = Units.kgToGrams(50.0),
                standardCottonGramsPerUnit = Units.kgToGrams(0.8), expectedCottonGrams = Units.kgToGrams(48.0),
                pillowsMade = 60.0, ratePerPieceUsedSantim = Units.birrToSantim(8.0)
            )
        )
        val snap = BusinessEngine.computeSnapshot(
            settings = settings,
            workers = workers,
            products = listOf(whitePillow, colorPillow),
            parties = emptyList(),
            sales = listOf(
                SaleEntity(
                    id = 1, receiptNumber = "HG-10", dateEpochMillis = todayMillis,
                    locationCode = LocationCodes.SHOP_1, productId = 2, itemDescription = "Color pillow",
                    qty = 2.0, priceUsedSantim = Units.birrToSantim(480.0), unitCostSnapshotSantim = Units.birrToSantim(150.0),
                    paymentMethod = PaymentMethod.TELEBIRR, paidAmountSantim = Units.birrToSantim(960.0)
                )
            ),
            materials = materials,
            purchases = emptyList(),
            sewingLogs = sewing,
            productionLogs = production,
            transfers = emptyList(),
            adjustments = emptyList(),
            debtPayments = emptyList(),
            expenses = emptyList(),
            workerPays = emptyList(),
            dailyClosings = listOf(
                DailyCashClosingEntity(
                    id = 1, dateEpochMillis = todayMillis, locationCode = LocationCodes.SHOP_1,
                    closedByWorkerId = 1, expectedCashSantim = Units.birrToSantim(500.0), digitalReceivedSantim = Units.birrToSantim(960.0),
                    countedCashSantim = Units.birrToSantim(500.0), varianceSantim = 0L, handedOverToOwner = false
                )
            ),
            today = today,
            zone = zone
        )

        assertEquals(10.0, snap.costing.whiteCloth.priceChangePercent ?: 0.0, 0.1)
        assertEquals(40.0, snap.costing.whiteCloth.remainingKg, 0.01)
        assertEquals(8.0, snap.costing.whiteCloth.actualCoversPerKg, 0.01)
        assertEquals(37.5, snap.costing.whiteCloth.costPerCover, 0.01)

        assertEquals(12.0, snap.costing.cottonPriceChangePercent ?: 0.0, 0.1)
        assertEquals(2.0, snap.costing.cottonVarianceTotalKg, 0.01)
        assertEquals(2450.0, snap.costing.cottonInHandKg, 0.01)

        val cot1 = snap.costing.materialBatches.first { it.displayBatchCode == "COT-01" }
        assertEquals(50.0, cot1.usedQty, 0.01)
        assertEquals(1950.0, cot1.remainingQty, 0.01)

        assertEquals(1, snap.dashboardToday.pendingHandoverCount)
        assertEquals(500.0, snap.dashboardToday.pendingHandoverCash, 0.01)
        val s1Drawer = snap.drawerBreakdownForShopOnDate(LocationCodes.SHOP_1, today)
        assertEquals(0.0, s1Drawer.physicalCashExpected, 0.01)
        assertEquals(960.0, s1Drawer.digitalReceived, 0.01)
    }
}

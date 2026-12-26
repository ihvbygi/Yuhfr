package com.homegoods.tracker

import com.homegoods.tracker.data.local.entity.*
import com.homegoods.tracker.domain.BusinessEngine
import com.homegoods.tracker.domain.LocationCodes
import com.homegoods.tracker.domain.ReceiptFormatter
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
            dailyExtraBirr = 50.0,
            monthlyExtraBirr = 500.0
        ),
        workers = listOf(
            WorkerEntity(id = 1, name = "Owner", role = UserRole.OWNER, pinHash = "h", pinSalt = "s"),
            WorkerEntity(id = 2, name = "Sewing worker", role = UserRole.SEWING, ratePerPiece = 5.0, pinHash = "h", pinSalt = "s"),
            WorkerEntity(id = 3, name = "Storage worker 1", role = UserRole.STORAGE, ratePerPiece = 3.0, pinHash = "h", pinSalt = "s"),
            WorkerEntity(id = 4, name = "Shop worker", role = UserRole.SHOP, assignedLocation = LocationCodes.SHOP_1, baseMonthlySalary = 4000.0, monthsWorked = 1.0, pinHash = "h", pinSalt = "s")
        ),
        products = listOf(
            ProductEntity(id = 1, name = "Cotton Pillow", category = "Pillow", type = ProductType.MADE, sellingPrice = 350.0, lowStockLevel = 15.0, shop1TargetQty = 20.0, shop2TargetQty = 15.0),
            ProductEntity(id = 2, name = "Mattress", category = "Mattress", type = ProductType.BOUGHT, sellingPrice = 4500.0, lowStockLevel = 3.0, shop1TargetQty = 3.0, shop2TargetQty = 2.0)
        ),
        parties = listOf(
            PartyEntity(id = 1, name = "Abebe", type = PartyType.CUSTOMER, openingBalance = 100.0),
            PartyEntity(id = 2, name = "Mattress supplier", type = PartyType.SUPPLIER, openingBalance = 0.0)
        ),
        sales = listOf(
            // Example from workbook: 2 Cotton Pillows @ 350 = 700, Abebe paid 300 -> 400 owed
            SaleEntity(id = 1, receiptNumber = "HG-1", dateEpochMillis = todayMillis, locationCode = LocationCodes.SHOP_1, productId = 1, qty = 2.0, priceUsed = 350.0, unitCostSnapshot = 0.0, customerId = 1, paidAmount = 300.0),
            // Cash sale of 1 Mattress @ 4500
            SaleEntity(id = 2, receiptNumber = "HG-2", dateEpochMillis = todayMillis, locationCode = LocationCodes.SHOP_1, productId = 2, qty = 1.0, priceUsed = 4500.0, unitCostSnapshot = 0.0, customerId = null, paidAmount = 4500.0)
        ),
        materials = listOf(
            // 100m cloth for 5000 Br -> 50 Br/m
            MaterialPurchaseEntity(id = 1, dateEpochMillis = todayMillis, materialKind = MaterialKind.CLOTH_WHITE, qty = 100.0, purchaseUnit = "m", totalCost = 5000.0, supplierId = 2, paidNow = 5000.0),
            // 20kg cotton for 2000 Br -> 100 Br/kg
            MaterialPurchaseEntity(id = 2, dateEpochMillis = todayMillis, materialKind = MaterialKind.COTTON, qty = 20.0, purchaseUnit = "kg", totalCost = 2000.0, supplierId = 2, paidNow = 2000.0)
        ),
        purchases = listOf(
            // 5 mattresses for 15000 Br (3000/ea), 10000 paid -> 5000 supplier debt; blank location defaults to Storage
            ProductPurchaseEntity(id = 1, dateEpochMillis = todayMillis, productId = 2, qty = 5.0, totalCost = 15000.0, receivedAtLocationCode = "", supplierId = 2, paidNow = 10000.0)
        ),
        sewingLogs = listOf(
            // 20m cloth -> 40 covers @ 5 Br/cover (fee 200)
            // cloth/cover = 20*50/40 = 25, fee/cover = 5 -> cost/cover = 30
            SewingEntity(id = 1, dateEpochMillis = todayMillis, workerId = 2, clothGivenMeters = 20.0, coversReturned = 40.0, ratePerPieceUsed = 5.0)
        ),
        productionLogs = listOf(
            // 20 covers + 10kg cotton -> 20 pillows @ 3 Br/pillow (fee 60)
            // cotton/pillow = (10/20)*100 = 50, fee/pillow = 3 -> pillow cost = 30 + 50 + 3 = 83
            ProductionEntity(id = 1, dateEpochMillis = todayMillis, workerId = 3, productId = 1, coversGiven = 20.0, cottonGivenKg = 10.0, pillowsMade = 20.0, ratePerPieceUsed = 3.0)
        ),
        transfers = buildList {
            // Move 15 pillows Storage -> Shop 1 (Storage left: 5, Shop 1: 15-2-1=12)
            add(TransferEntity(id = 1, dateEpochMillis = todayMillis, productId = 1, fromLocationCode = LocationCodes.STORAGE, toLocationCode = LocationCodes.SHOP_1, qty = 15.0))
            // Move 2 mattresses Storage -> Shop 1 (Storage left: 3, Shop 1: 2-1=1)
            add(TransferEntity(id = 2, dateEpochMillis = todayMillis, productId = 2, fromLocationCode = LocationCodes.STORAGE, toLocationCode = LocationCodes.SHOP_1, qty = 2.0))
            if (includeExtraTransferProblem) {
                add(TransferEntity(id = 3, dateEpochMillis = todayMillis, productId = 1, fromLocationCode = LocationCodes.SHOP_1, toLocationCode = LocationCodes.SHOP_1, qty = 1.0))
            }
        },
        adjustments = listOf(
            // -1 damaged pillow at Shop 1
            AdjustmentEntity(id = 1, dateEpochMillis = todayMillis, locationCode = LocationCodes.SHOP_1, productId = 1, qtyChange = -1.0, reason = "damaged")
        ),
        debtPayments = listOf(
            // Abebe paid 200 Br at Shop 1
            DebtPaymentEntity(id = 1, dateEpochMillis = todayMillis, partyId = 1, amount = 200.0, locationCode = LocationCodes.SHOP_1)
        ),
        expenses = listOf(
            ExpenseEntity(id = 1, dateEpochMillis = todayMillis, category = "Rent", locationCode = LocationCodes.SHOP_1, description = "Rent", amount = 1500.0)
        ),
        workerPays = listOf(
            // Piece pay 100 Br (MUST NOT be subtracted from gross profit!)
            WorkerPayEntity(id = 1, dateEpochMillis = todayMillis, workerId = 2, payType = WorkerPayType.PIECE_PAY, amountPaid = 100.0),
            // Daily extra 50 Br (MUST be subtracted from gross profit!)
            WorkerPayEntity(id = 2, dateEpochMillis = todayMillis, workerId = 4, payType = WorkerPayType.DAILY_EXTRA, amountPaid = 50.0)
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

        // Materials on hand
        assertEquals(80.0, c.clothInHandM, 0.001)
        assertEquals(10.0, c.cottonInHandKg, 0.001)
        assertEquals(20.0, c.coversInHand, 0.001)
    }

    @Test
    fun stockAndRefillMatchWorkbookFormulas() {
        val snap = sampleSnapshot()
        val pillow = snap.stockRows.first { it.product.id == 1L }
        assertEquals(5.0, pillow.storageNow, 0.001)
        assertEquals(12.0, pillow.shop1Now, 0.001) // 15 in - 2 sold - 1 damaged
        assertEquals(0.0, pillow.shop2Now, 0.001)
        assertEquals(17.0, pillow.totalNow, 0.001)
        assertFalse(pillow.isLow) // 17 > 15
        assertEquals(8.0, pillow.sendToShop1, 0.001) // 20 - 12
        assertEquals(15.0, pillow.sendToShop2, 0.001) // 15 - 0
        assertEquals("SHORT by 18", pillow.storageCanCoverRefill) // needs 23, storage has 5

        // Mattress blank receivedAt defaulted to Storage
        val mattress = snap.stockRows.first { it.product.id == 2L }
        assertEquals(3.0, mattress.storageNow, 0.001)
        assertEquals(1.0, mattress.shop1Now, 0.001)
        assertEquals(3000.0, mattress.costUsed, 0.001)
    }

    @Test
    fun profitDoesNotDoubleSubtractPiecePay() {
        val dash = sampleSnapshot().dashboardToday
        // Sales = 700 + 4500 = 5200
        assertEquals(5200.0, dash.salesTotal, 0.001)
        // Cash received from sales = 300 + 4500 = 4800
        assertEquals(4800.0, dash.cashReceivedFromSales, 0.001)
        // Credit unpaid = 400
        assertEquals(400.0, dash.soldOnCreditUnpaid, 0.001)
        // COGS = 2*83 + 1*3000 = 3166
        assertEquals(3166.0, dash.costOfGoodsSold, 0.001)
        // Gross profit = 5200 - 3166 = 2034
        assertEquals(2034.0, dash.grossProfit, 0.001)
        // Shop worker pay = 50 (piece pay 100 excluded!)
        assertEquals(50.0, dash.shopWorkerPayTotal, 0.001)
        // Expenses = 1500
        assertEquals(1500.0, dash.expensesTotal, 0.001)
        // Net profit = 2034 - 1500 - 50 = 484
        assertEquals(484.0, dash.netProfit, 0.001)
        // Damaged qty = 1
        assertEquals(1.0, dash.damagedOrLostQty, 0.001)
    }

    @Test
    fun debtsAndWorkersAndDailyCashClosingAreExact() {
        val snap = sampleSnapshot()
        val abebe = snap.debtRows.first { it.party.id == 1L }
        // Opening 100 + credit 400 - payment 200 = 300
        assertEquals(300.0, abebe.theyOweMe, 0.001)
        val sup = snap.debtRows.first { it.party.id == 2L }
        assertEquals(5000.0, sup.iOweThem, 0.001)

        // Sewing worker: earned 40*5 = 200, paid 100 -> owed 100
        val sewing = snap.workerRows.first { it.worker.id == 2L }
        assertEquals(200.0, sewing.earned, 0.001)
        assertEquals(100.0, sewing.stillOwed, 0.001)

        // Expected cash in Shop 1 drawer today = 300 (credit part pay) + 4500 (cash sale) + 200 (Abebe debt pay) = 5000
        assertEquals(5000.0, snap.expectedCashForShopOnDate(LocationCodes.SHOP_1, today), 0.001)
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
            priceUsed = 350.0,
            unitCostSnapshot = 83.0,
            customerId = 1,
            paidAmount = 300.0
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
            whiteClothMetersPerKg = 4.0,
            colorClothMetersPerKg = 3.5,
            defaultMetersPerCover = 0.5
        )
        val workers = listOf(
            WorkerEntity(id = 1, name = "Owner", role = UserRole.OWNER, pinHash = "h", pinSalt = "s"),
            WorkerEntity(id = 2, name = "Sewer", role = UserRole.SEWING, ratePerPiece = 10.0, pinHash = "h", pinSalt = "s"),
            WorkerEntity(id = 3, name = "Filler", role = UserRole.STORAGE, ratePerPiece = 8.0, pinHash = "h", pinSalt = "s")
        )
        val whitePillow = ProductEntity(
            id = 1,
            name = "White Abujedi Pillow",
            category = "Pillow",
            type = ProductType.MADE,
            sellingPrice = 350.0,
            cottonKgPerUnit = 0.5,
            clothKind = MaterialKind.CLOTH_WHITE,
            metersPerCover = 0.5
        )
        val colorPillow = ProductEntity(
            id = 2,
            name = "Color Cherke Pillow",
            category = "Pillow",
            type = ProductType.MADE,
            sellingPrice = 480.0,
            cottonKgPerUnit = 0.8,
            clothKind = MaterialKind.CLOTH_COLOR,
            metersPerCover = 0.55
        )
        val materials = listOf(
            // 30 kg White Abujedi @ 220 Br/kg -> 120 m est (55 Br/m)
            MaterialPurchaseEntity(
                id = 1, batchNumber = "CLW-01", dateEpochMillis = todayMillis - 86_400_000L * 5,
                materialKind = MaterialKind.CLOTH_WHITE, qty = 30.0, purchaseUnit = "kg",
                metersPerKg = 4.0, totalCost = 6600.0, paidNow = 6600.0
            ),
            // 20 kg White Abujedi @ 242 Br/kg (+10%)
            MaterialPurchaseEntity(
                id = 2, batchNumber = "CLW-02", dateEpochMillis = todayMillis - 86_400_000L * 2,
                materialKind = MaterialKind.CLOTH_WHITE, qty = 20.0, purchaseUnit = "kg",
                metersPerKg = 4.0, totalCost = 4840.0, paidNow = 4840.0
            ),
            // 2000 kg bulk cotton @ 100 Br/kg
            MaterialPurchaseEntity(
                id = 3, batchNumber = "COT-01", dateEpochMillis = todayMillis - 86_400_000L * 5,
                materialKind = MaterialKind.COTTON, qty = 2000.0, purchaseUnit = "kg",
                totalCost = 200000.0, paidNow = 200000.0
            ),
            // 500 kg cotton @ 112 Br/kg (+12%)
            MaterialPurchaseEntity(
                id = 4, batchNumber = "COT-02", dateEpochMillis = todayMillis - 86_400_000L * 1,
                materialKind = MaterialKind.COTTON, qty = 500.0, purchaseUnit = "kg",
                totalCost = 56000.0, paidNow = 56000.0
            )
        )
        val sewing = listOf(
            // Issue 40 m of White Abujedi (= 10 kg @ 4 m/kg) -> 80 covers @ 10 Br/cover
            SewingEntity(
                id = 1, dateEpochMillis = todayMillis - 86_400_000L * 3,
                workerId = 2, clothKind = MaterialKind.CLOTH_WHITE, clothBatchId = 1,
                productId = 1, clothGivenMeters = 40.0, coversReturned = 80.0, ratePerPieceUsed = 10.0
            )
        )
        val production = listOf(
            // 60 Color Cherke pillows (expected 60 * 0.8 = 48 kg), worker pulled 50 kg -> +2 kg waste!
            ProductionEntity(
                id = 1, dateEpochMillis = todayMillis - 86_400_000L * 2,
                workerId = 3, productId = 2, cottonBatchId = 3,
                coversGiven = 60.0, cottonGivenKg = 50.0,
                standardCottonKgPerUnit = 0.8, expectedCottonKg = 48.0,
                pillowsMade = 60.0, ratePerPieceUsed = 8.0
            )
        )
        val snap = BusinessEngine.computeSnapshot(
            settings = settings,
            workers = workers,
            products = listOf(whitePillow, colorPillow),
            parties = emptyList(),
            sales = listOf(
                // Digital Telebirr sale at Shop 1
                SaleEntity(
                    id = 1, receiptNumber = "HG-10", dateEpochMillis = todayMillis,
                    locationCode = LocationCodes.SHOP_1, productId = 2, itemDescription = "Color pillow",
                    qty = 2.0, priceUsed = 480.0, unitCostSnapshot = 150.0,
                    paymentMethod = PaymentMethod.TELEBIRR, paidAmount = 960.0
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
                    closedByWorkerId = 1, expectedCash = 500.0, digitalReceived = 960.0,
                    countedCash = 500.0, variance = 0.0, handedOverToOwner = false
                )
            ),
            today = today,
            zone = zone
        )

        // White Abujedi price delta: 242 vs 220 = +10%
        assertEquals(10.0, snap.costing.whiteCloth.priceChangePercent ?: 0.0, 0.1)
        // 50 kg total bought - 10 kg used = 40 kg remaining
        assertEquals(40.0, snap.costing.whiteCloth.remainingKg, 0.01)
        assertEquals(8.0, snap.costing.whiteCloth.actualCoversPerKg, 0.01)
        // Cloth cost/cover = (10 kg * 220) / 80 = 27.5; sewing fee = 10 -> 37.5
        assertEquals(37.5, snap.costing.whiteCloth.costPerCover, 0.01)

        // Cotton price delta: 112 vs 100 = +12%
        assertEquals(12.0, snap.costing.cottonPriceChangePercent ?: 0.0, 0.1)
        // Cotton variance: 50 - 48 = +2 kg
        assertEquals(2.0, snap.costing.cottonVarianceTotalKg, 0.01)
        assertEquals(2450.0, snap.costing.cottonInHandKg, 0.01)

        // Batch COT-01 should show 50 kg used / 1950 kg remaining
        val cot1 = snap.costing.materialBatches.first { it.displayBatchCode == "COT-01" }
        assertEquals(50.0, cot1.usedQty, 0.01)
        assertEquals(1950.0, cot1.remainingQty, 0.01)

        // Shop 1 handover tracking + digital separation
        assertEquals(1, snap.dashboardToday.pendingHandoverCount)
        assertEquals(500.0, snap.dashboardToday.pendingHandoverCash, 0.01)
        val s1Drawer = snap.drawerBreakdownForShopOnDate(LocationCodes.SHOP_1, today)
        assertEquals(0.0, s1Drawer.physicalCashExpected, 0.01)
        assertEquals(960.0, s1Drawer.digitalReceived, 0.01)
    }
}

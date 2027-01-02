package com.homegoods.tracker

import com.homegoods.tracker.data.local.entity.*
import com.homegoods.tracker.domain.BusinessEngine
import com.homegoods.tracker.domain.LocationCodes
import com.homegoods.tracker.domain.ReceiptFormatter
import com.homegoods.tracker.domain.ReceiptLineItem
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
            // Example from workbook: 2 Cotton Pillows @ 350 = 700, Abebe paid 300 cash -> 400 owed
            SaleEntity(
                id = 1, receiptNumber = "HG-1", dateEpochMillis = todayMillis, locationCode = LocationCodes.SHOP_1,
                productId = 1, itemDescription = "White cotton pillow", qty = 2.0, priceUsed = 350.0,
                unitCostSnapshot = 0.0, customerId = 1, paymentMethod = PaymentMethod.CASH, paidAmount = 300.0
            ),
            // Cash sale of 1 Mattress @ 4500
            SaleEntity(
                id = 2, receiptNumber = "HG-2", dateEpochMillis = todayMillis, locationCode = LocationCodes.SHOP_1,
                productId = 2, itemDescription = "Ortho mattress", qty = 1.0, priceUsed = 4500.0,
                unitCostSnapshot = 0.0, customerId = null, paymentMethod = PaymentMethod.CASH, paidAmount = 4500.0
            )
        ),
        materials = listOf(
            MaterialPurchaseEntity(id = 1, dateEpochMillis = todayMillis, materialKind = MaterialKind.CLOTH, qty = 100.0, totalCost = 5000.0, supplierId = 2, paidNow = 5000.0),
            MaterialPurchaseEntity(id = 2, dateEpochMillis = todayMillis, materialKind = MaterialKind.COTTON, qty = 20.0, totalCost = 2000.0, supplierId = 2, paidNow = 2000.0)
        ),
        purchases = listOf(
            ProductPurchaseEntity(id = 1, dateEpochMillis = todayMillis, productId = 2, qty = 5.0, totalCost = 15000.0, receivedAtLocationCode = "", supplierId = 2, paidNow = 10000.0)
        ),
        sewingLogs = listOf(
            SewingEntity(id = 1, dateEpochMillis = todayMillis, workerId = 2, clothGivenMeters = 20.0, coversReturned = 40.0, ratePerPieceUsed = 5.0)
        ),
        productionLogs = listOf(
            ProductionEntity(id = 1, dateEpochMillis = todayMillis, workerId = 3, productId = 1, coversGiven = 20.0, cottonGivenKg = 10.0, pillowsMade = 20.0, ratePerPieceUsed = 3.0)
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
            DebtPaymentEntity(id = 1, dateEpochMillis = todayMillis, partyId = 1, amount = 200.0, paymentMethod = PaymentMethod.CASH, locationCode = LocationCodes.SHOP_1)
        ),
        expenses = listOf(
            ExpenseEntity(id = 1, dateEpochMillis = todayMillis, category = "Rent", locationCode = LocationCodes.SHOP_1, description = "Rent", amount = 1500.0)
        ),
        workerPays = listOf(
            WorkerPayEntity(id = 1, dateEpochMillis = todayMillis, workerId = 2, payType = WorkerPayType.PIECE_PAY, amountPaid = 100.0),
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
        val snap = sampleSnapshot()
        val dash = snap.dashboardToday
        assertEquals(5200.0, dash.salesTotal, 0.001)
        assertEquals(4800.0, dash.cashReceivedFromSales, 0.001)
        assertEquals(400.0, dash.soldOnCreditUnpaid, 0.001)
        assertEquals(3166.0, dash.costOfGoodsSold, 0.001)
        assertEquals(2034.0, dash.grossProfit, 0.001)
        assertEquals(50.0, dash.shopWorkerPayTotal, 0.001)
        assertEquals(1500.0, dash.expensesTotal, 0.001)
        assertEquals(484.0, dash.netProfit, 0.001)
        assertEquals(1.0, dash.damagedOrLostQty, 0.001)
        assertEquals(7, snap.last7DaysChart.size)
        assertEquals(2, dash.topProducts.size)
    }

    @Test
    fun customDescribedSaleWithDiscountAndTelebirrWorksCleanly() {
        val snap = BusinessEngine.computeSnapshot(
            settings = AppSettingsEntity(),
            workers = emptyList(),
            products = emptyList(),
            parties = emptyList(),
            sales = listOf(
                SaleEntity(
                    id = 1,
                    receiptNumber = "HG-99",
                    dateEpochMillis = todayMillis,
                    locationCode = LocationCodes.SHOP_2,
                    productId = null,
                    itemDescription = "Custom velvet curtain pair",
                    qty = 2.0,
                    priceUsed = 1200.0,
                    discountAmount = 150.0,
                    unitCostSnapshot = 750.0,
                    customerId = null,
                    paymentMethod = PaymentMethod.TELEBIRR,
                    paidAmount = 2250.0
                )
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
        val chk = snap.saleChecks.first()
        assertEquals("Custom velvet curtain pair", chk.displayItemName)
        assertEquals(2400.0, chk.subtotal, 0.001)
        assertEquals(2250.0, chk.total, 0.001)
        assertEquals(1500.0, chk.cost, 0.001)
        assertEquals(750.0, chk.profit, 0.001)
        assertTrue(chk.isOk)

        val dash = snap.dashboardToday
        assertEquals(0.0, dash.cashReceivedFromSales, 0.001)
        assertEquals(2250.0, dash.digitalReceivedFromSales, 0.001)
    }

    @Test
    fun transferValidationDetectsSameLocation() {
        val snap = sampleSnapshot(includeExtraTransferProblem = true)
        assertEquals(1, snap.dashboardToday.transfersWithProblems)
        assertTrue(snap.transferChecks.any { it.status == "FROM and TO are same" })
    }

    @Test
    fun multiLineReceiptFormatsDiscountsAndTotals() {
        val receipt = ReceiptFormatter.formatMultiLineReceipt(
            businessName = "My Home Goods",
            businessPhone = "0911223344",
            locationName = "Shop 1",
            receiptNumber = "HG-261226-005",
            dateEpochMillis = todayMillis,
            items = listOf(
                ReceiptLineItem("Cotton Pillow (Medium)", 2.0, 350.0, 0.0),
                ReceiptLineItem("Custom Velvet Bed Cover", 1.0, 1800.0, 100.0)
            ),
            totalPaid = 2000.0,
            paymentMethod = PaymentMethod.TELEBIRR,
            customerName = "Abebe",
            currencySymbol = "Br"
        )
        assertTrue(receipt.contains("HG-261226-005"))
        assertTrue(receipt.contains("Custom Velvet Bed Cover"))
        assertTrue(receipt.contains("2,400 Br"))
        assertTrue(receipt.contains("400 Br"))
        assertTrue(receipt.contains("0911223344"))
    }
}

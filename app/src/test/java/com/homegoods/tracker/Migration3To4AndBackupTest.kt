package com.homegoods.tracker

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.homegoods.tracker.data.local.AppDatabase
import com.homegoods.tracker.data.local.migration.BackupManager
import com.homegoods.tracker.data.local.migration.V3Conversion
import com.homegoods.tracker.data.repository.BusinessRepository
import com.homegoods.tracker.data.repository.OfflineOnlySyncGateway
import com.homegoods.tracker.domain.BusinessEngine
import com.homegoods.tracker.domain.LocationCodes
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Migration3To4AndBackupTest {

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java
    )

    private val ts1: Long = LocalDate.of(2026, 12, 20).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() + 36_000_000L
    private val ts2: Long = LocalDate.of(2026, 12, 25).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() + 36_000_000L

    private fun populateV3Database(db: SupportSQLiteDatabase) {
        db.execSQL("""
            INSERT INTO app_settings VALUES (
                1, 'Test Shop', 'Storage', 'Shop 1', 'Son', 'Shop 2', 'General',
                50.5, 500.25, 'Br', '0911000000', 'Thanks!', 1, 4.0, 3.5, 0.5, 0, NULL, $ts1
            )
        """.trimIndent())

        db.execSQL("""
            INSERT INTO workers VALUES
                (1, 'w-1', 'Owner', 'OWNER', 'SHOP_2', 0.0, 0.0, 0.0, 'ownerHash', 'ownerSalt', 1, $ts1, 0, 0),
                (2, 'w-2', 'Sewing worker', 'SEWING', 'STORAGE', 10.5, 0.0, 0.0, 'h2', 's2', 1, $ts1, 0, 0),
                (3, 'w-3', 'Pillow worker 1', 'STORAGE', 'STORAGE', 8.0, 0.0, 0.0, 'h3', 's3', 1, $ts1, 0, 0),
                (4, 'w-4', 'Shop 1 worker', 'SHOP', 'SHOP_1', 0.0, 4000.0, 1.5, 'h4', 's4', 1, $ts1, 0, 0)
        """.trimIndent())

        db.execSQL("""
            INSERT INTO products VALUES
                (1, 'p-1', 'White Abujedi Pillow', 'Type A', 'Pillow', 'MADE', 350.0, NULL, 15.0, 20.0, 15.0, 0.5, 'CLOTH_WHITE', 0.5, 1, $ts1, 0, 0),
                (2, 'p-2', 'Color Cherke Pillow', 'Type B', 'Pillow', 'MADE', 480.0, NULL, 10.0, 12.0, 10.0, 0.8, 'CLOTH_COLOR', 0.55, 1, $ts1, 0, 0),
                (3, 'p-3', 'Mattress', 'Foam', 'Mattress', 'BOUGHT', 4500.0, NULL, 3.0, 3.0, 2.0, NULL, NULL, NULL, 1, $ts1, 0, 0)
        """.trimIndent())

        db.execSQL("""
            INSERT INTO parties VALUES
                (1, 'pa-1', 'Abebe', 'CUSTOMER', '0911111111', 100.5, 'Regular', $ts1, 0, 0),
                (2, 'pa-2', 'Cotton supplier', 'SUPPLIER', '0922222222', 0.0, '', $ts1, 0, 0)
        """.trimIndent())

        // Legacy CLOTH batch in meters + normal cotton batch in kg
        db.execSQL("""
            INSERT INTO materials VALUES
                (1, 'm-1', 'CLW-01', $ts1, 'CLOTH', 'Legacy white roll', 100.0, 'm', NULL, NULL, 5000.0, 2, 'CASH', 5000.0, 'Old meter batch', $ts1, 0, 0),
                (2, 'm-2', 'COT-01', $ts1, 'COTTON', 'Bulk cotton', 2000.0, 'kg', NULL, NULL, 360000.5, 2, 'BANK', 300000.0, '60000.50 credit', $ts1, 0, 0)
        """.trimIndent())

        db.execSQL("""
            INSERT INTO purchases VALUES
                (1, 'pu-1', 'PRD-01', 'Mattress', $ts1, 3, 'Foam mattress', 5.0, 15000.0, 'STORAGE', 2, 'CASH', 10000.0, '', $ts1, 0, 0)
        """.trimIndent())

        db.execSQL("""
            INSERT INTO sewing VALUES
                (1, 'sw-1', $ts1, 2, 'CLOTH', 1, 1, 'White covers', 20.0, NULL, 40.0, 10.5, '', $ts1, 0, 0)
        """.trimIndent())

        db.execSQL("""
            INSERT INTO production VALUES
                (1, 'pr-1', $ts1, 3, 1, 'Batch 1', 2, 1, 30.0, 15.5, 0.5, 15.0, 30.0, 8.0, '', $ts1, 0, 0)
        """.trimIndent())

        db.execSQL("""
            INSERT INTO transfers VALUES
                (1, 'tr-1', $ts1, 1, '', 'STORAGE', 'SHOP_1', 20.0, 1, 'Move', $ts1, 0, 0),
                (2, 'tr-2', $ts1, 3, '', 'STORAGE', 'SHOP_2', 2.0, 1, 'Move', $ts1, 0, 0)
        """.trimIndent())

        db.execSQL("""
            INSERT INTO adjustments VALUES
                (1, 'ad-1', $ts2, 'SHOP_1', 1, '', -1.0, 'Damaged seam', 1, $ts2, 0, 0)
        """.trimIndent())

        // One sale with saved positive cost (142.75), one custom sale with 0 cost (must become UNKNOWN/NULL)
        db.execSQL("""
            INSERT INTO sales VALUES
                (1, 'sl-1', 'HG-1', $ts2, 'SHOP_1', 1, NULL, 'White pillow', 2.0, 350.0, 350.0, 20.25, 142.75, 1, 'CASH', 300.0, 1, 'Credit part pay', $ts2, 0, 0),
                (2, 'sl-2', 'HG-2', $ts2, 'SHOP_2', NULL, NULL, 'Custom cushion', 1.0, 900.0, 900.0, 0.0, 0.0, NULL, 'TELEBIRR', 900.0, 1, 'No cost entered', $ts2, 0, 0)
        """.trimIndent())

        db.execSQL("""
            INSERT INTO debt_payments VALUES
                (1, 'dp-1', $ts2, 1, 200.25, 'CASH', 'SHOP_1', 'Partial', 1, $ts2, 0, 0)
        """.trimIndent())

        db.execSQL("""
            INSERT INTO expenses VALUES
                (1, 'ex-1', $ts2, 'Rent', 'SHOP_1', 'Shop rent', 1500.5, 'CASH', 'Landlord', $ts2, 0, 0)
        """.trimIndent())

        db.execSQL("""
            INSERT INTO worker_pay VALUES
                (1, 'wp-1', $ts2, 2, 'PIECE_PAY', 200.0, 0, 'CASH', 'Advance', $ts2, 0, 0)
        """.trimIndent())

        db.execSQL("""
            INSERT INTO daily_cash_closings VALUES
                (1, 'dc-1', $ts2, 'SHOP_1', 1, 500.25, 900.0, 490.25, -10.0, 0, 'Short 10', $ts2, 0, 0)
        """.trimIndent())
    }

    private fun buildMatchingV3BackupJson(): String {
        fun row(vararg pairs: Pair<String, Any?>) = JSONObject().apply {
            pairs.forEach { (k, v) -> put(k, v ?: JSONObject.NULL) }
        }
        fun arr(vararg rows: JSONObject) = JSONArray().apply { rows.forEach { put(it) } }

        return JSONObject().apply {
            put("app_settings", arr(row(
                "id" to 1, "businessName" to "Test Shop", "storageName" to "Storage",
                "shop1Name" to "Shop 1", "shop1ManagerName" to "Son", "shop2Name" to "Shop 2",
                "generalExpenseName" to "General", "dailyExtraBirr" to 50.5, "monthlyExtraBirr" to 500.25,
                "currencySymbol" to "Br", "businessPhone" to "0911000000", "receiptFooter" to "Thanks!",
                "requirePinLock" to 1, "whiteClothMetersPerKg" to 4.0, "colorClothMetersPerKg" to 3.5,
                "defaultMetersPerCover" to 0.5, "syncEnabled" to 0, "lastSyncedAt" to null, "updatedAt" to ts1
            )))
            put("workers", arr(
                row("id" to 1, "uuid" to "w-1", "name" to "Owner", "role" to "OWNER", "assignedLocation" to "SHOP_2", "ratePerPiece" to 0.0, "baseMonthlySalary" to 0.0, "monthsWorked" to 0.0, "pinHash" to "ownerHash", "pinSalt" to "ownerSalt", "isActive" to 1, "updatedAt" to ts1, "isSynced" to 0, "isDeleted" to 0),
                row("id" to 2, "uuid" to "w-2", "name" to "Sewing worker", "role" to "SEWING", "assignedLocation" to "STORAGE", "ratePerPiece" to 10.5, "baseMonthlySalary" to 0.0, "monthsWorked" to 0.0, "pinHash" to "h2", "pinSalt" to "s2", "isActive" to 1, "updatedAt" to ts1, "isSynced" to 0, "isDeleted" to 0),
                row("id" to 3, "uuid" to "w-3", "name" to "Pillow worker 1", "role" to "STORAGE", "assignedLocation" to "STORAGE", "ratePerPiece" to 8.0, "baseMonthlySalary" to 0.0, "monthsWorked" to 0.0, "pinHash" to "h3", "pinSalt" to "s3", "isActive" to 1, "updatedAt" to ts1, "isSynced" to 0, "isDeleted" to 0),
                row("id" to 4, "uuid" to "w-4", "name" to "Shop 1 worker", "role" to "SHOP", "assignedLocation" to "SHOP_1", "ratePerPiece" to 0.0, "baseMonthlySalary" to 4000.0, "monthsWorked" to 1.5, "pinHash" to "h4", "pinSalt" to "s4", "isActive" to 1, "updatedAt" to ts1, "isSynced" to 0, "isDeleted" to 0)
            ))
            put("products", arr(
                row("id" to 1, "uuid" to "p-1", "name" to "White Abujedi Pillow", "description" to "Type A", "category" to "Pillow", "type" to "MADE", "sellingPrice" to 350.0, "manualCost" to null, "lowStockLevel" to 15.0, "shop1TargetQty" to 20.0, "shop2TargetQty" to 15.0, "cottonKgPerUnit" to 0.5, "clothKind" to "CLOTH_WHITE", "metersPerCover" to 0.5, "isActive" to 1, "updatedAt" to ts1, "isSynced" to 0, "isDeleted" to 0),
                row("id" to 2, "uuid" to "p-2", "name" to "Color Cherke Pillow", "description" to "Type B", "category" to "Pillow", "type" to "MADE", "sellingPrice" to 480.0, "manualCost" to null, "lowStockLevel" to 10.0, "shop1TargetQty" to 12.0, "shop2TargetQty" to 10.0, "cottonKgPerUnit" to 0.8, "clothKind" to "CLOTH_COLOR", "metersPerCover" to 0.55, "isActive" to 1, "updatedAt" to ts1, "isSynced" to 0, "isDeleted" to 0),
                row("id" to 3, "uuid" to "p-3", "name" to "Mattress", "description" to "Foam", "category" to "Mattress", "type" to "BOUGHT", "sellingPrice" to 4500.0, "manualCost" to null, "lowStockLevel" to 3.0, "shop1TargetQty" to 3.0, "shop2TargetQty" to 2.0, "cottonKgPerUnit" to null, "clothKind" to null, "metersPerCover" to null, "isActive" to 1, "updatedAt" to ts1, "isSynced" to 0, "isDeleted" to 0)
            ))
            put("parties", arr(
                row("id" to 1, "uuid" to "pa-1", "name" to "Abebe", "type" to "CUSTOMER", "phone" to "0911111111", "openingBalance" to 100.5, "note" to "Regular", "updatedAt" to ts1, "isSynced" to 0, "isDeleted" to 0),
                row("id" to 2, "uuid" to "pa-2", "name" to "Cotton supplier", "type" to "SUPPLIER", "phone" to "0922222222", "openingBalance" to 0.0, "note" to "", "updatedAt" to ts1, "isSynced" to 0, "isDeleted" to 0)
            ))
            put("materials", arr(
                row("id" to 1, "uuid" to "m-1", "batchNumber" to "CLW-01", "dateEpochMillis" to ts1, "materialKind" to "CLOTH", "description" to "Legacy white roll", "qty" to 100.0, "purchaseUnit" to "m", "metersPerKg" to null, "totalMetersEstimate" to null, "totalCost" to 5000.0, "supplierId" to 2, "paymentMethod" to "CASH", "paidNow" to 5000.0, "note" to "Old meter batch", "updatedAt" to ts1, "isSynced" to 0, "isDeleted" to 0),
                row("id" to 2, "uuid" to "m-2", "batchNumber" to "COT-01", "dateEpochMillis" to ts1, "materialKind" to "COTTON", "description" to "Bulk cotton", "qty" to 2000.0, "purchaseUnit" to "kg", "metersPerKg" to null, "totalMetersEstimate" to null, "totalCost" to 360000.5, "supplierId" to 2, "paymentMethod" to "BANK", "paidNow" to 300000.0, "note" to "60000.50 credit", "updatedAt" to ts1, "isSynced" to 0, "isDeleted" to 0)
            ))
            put("purchases", arr(
                row("id" to 1, "uuid" to "pu-1", "batchNumber" to "PRD-01", "category" to "Mattress", "dateEpochMillis" to ts1, "productId" to 3, "itemDescription" to "Foam mattress", "qty" to 5.0, "totalCost" to 15000.0, "receivedAtLocationCode" to "STORAGE", "supplierId" to 2, "paymentMethod" to "CASH", "paidNow" to 10000.0, "note" to "", "updatedAt" to ts1, "isSynced" to 0, "isDeleted" to 0)
            ))
            put("sewing", arr(
                row("id" to 1, "uuid" to "sw-1", "dateEpochMillis" to ts1, "workerId" to 2, "clothKind" to "CLOTH", "clothBatchId" to 1, "productId" to 1, "coverDescription" to "White covers", "clothGivenMeters" to 20.0, "clothKgUsed" to null, "coversReturned" to 40.0, "ratePerPieceUsed" to 10.5, "note" to "", "updatedAt" to ts1, "isSynced" to 0, "isDeleted" to 0)
            ))
            put("production", arr(
                row("id" to 1, "uuid" to "pr-1", "dateEpochMillis" to ts1, "workerId" to 3, "productId" to 1, "itemDescription" to "Batch 1", "cottonBatchId" to 2, "clothBatchId" to 1, "coversGiven" to 30.0, "cottonGivenKg" to 15.5, "standardCottonKgPerUnit" to 0.5, "expectedCottonKg" to 15.0, "pillowsMade" to 30.0, "ratePerPieceUsed" to 8.0, "note" to "", "updatedAt" to ts1, "isSynced" to 0, "isDeleted" to 0)
            ))
            put("transfers", arr(
                row("id" to 1, "uuid" to "tr-1", "dateEpochMillis" to ts1, "productId" to 1, "itemDescription" to "", "fromLocationCode" to "STORAGE", "toLocationCode" to "SHOP_1", "qty" to 20.0, "recordedByWorkerId" to 1, "note" to "Move", "updatedAt" to ts1, "isSynced" to 0, "isDeleted" to 0),
                row("id" to 2, "uuid" to "tr-2", "dateEpochMillis" to ts1, "productId" to 3, "itemDescription" to "", "fromLocationCode" to "STORAGE", "toLocationCode" to "SHOP_2", "qty" to 2.0, "recordedByWorkerId" to 1, "note" to "Move", "updatedAt" to ts1, "isSynced" to 0, "isDeleted" to 0)
            ))
            put("adjustments", arr(
                row("id" to 1, "uuid" to "ad-1", "dateEpochMillis" to ts2, "locationCode" to "SHOP_1", "productId" to 1, "itemDescription" to "", "qtyChange" to -1.0, "reason" to "Damaged seam", "recordedByWorkerId" to 1, "updatedAt" to ts2, "isSynced" to 0, "isDeleted" to 0)
            ))
            put("sales", arr(
                row("id" to 1, "uuid" to "sl-1", "receiptNumber" to "HG-1", "dateEpochMillis" to ts2, "locationCode" to "SHOP_1", "productId" to 1, "purchaseBatchId" to null, "itemDescription" to "White pillow", "qty" to 2.0, "customPrice" to 350.0, "priceUsed" to 350.0, "discountAmount" to 20.25, "unitCostSnapshot" to 142.75, "customerId" to 1, "paymentMethod" to "CASH", "paidAmount" to 300.0, "recordedByWorkerId" to 1, "note" to "Credit part pay", "updatedAt" to ts2, "isSynced" to 0, "isDeleted" to 0),
                row("id" to 2, "uuid" to "sl-2", "receiptNumber" to "HG-2", "dateEpochMillis" to ts2, "locationCode" to "SHOP_2", "productId" to null, "purchaseBatchId" to null, "itemDescription" to "Custom cushion", "qty" to 1.0, "customPrice" to 900.0, "priceUsed" to 900.0, "discountAmount" to 0.0, "unitCostSnapshot" to 0.0, "customerId" to null, "paymentMethod" to "TELEBIRR", "paidAmount" to 900.0, "recordedByWorkerId" to 1, "note" to "No cost entered", "updatedAt" to ts2, "isSynced" to 0, "isDeleted" to 0)
            ))
            put("debt_payments", arr(
                row("id" to 1, "uuid" to "dp-1", "dateEpochMillis" to ts2, "partyId" to 1, "amount" to 200.25, "paymentMethod" to "CASH", "locationCode" to "SHOP_1", "note" to "Partial", "recordedByWorkerId" to 1, "updatedAt" to ts2, "isSynced" to 0, "isDeleted" to 0)
            ))
            put("expenses", arr(
                row("id" to 1, "uuid" to "ex-1", "dateEpochMillis" to ts2, "category" to "Rent", "locationCode" to "SHOP_1", "description" to "Shop rent", "amount" to 1500.5, "paymentMethod" to "CASH", "paidTo" to "Landlord", "updatedAt" to ts2, "isSynced" to 0, "isDeleted" to 0)
            ))
            put("worker_pay", arr(
                row("id" to 1, "uuid" to "wp-1", "dateEpochMillis" to ts2, "workerId" to 2, "payType" to "PIECE_PAY", "amountPaid" to 200.0, "usedStandardAmount" to 0, "paymentMethod" to "CASH", "note" to "Advance", "updatedAt" to ts2, "isSynced" to 0, "isDeleted" to 0)
            ))
            put("daily_cash_closings", arr(
                row("id" to 1, "uuid" to "dc-1", "dateEpochMillis" to ts2, "locationCode" to "SHOP_1", "closedByWorkerId" to 1, "expectedCash" to 500.25, "digitalReceived" to 900.0, "countedCash" to 490.25, "variance" to -10.0, "handedOverToOwner" to 0, "note" to "Short 10", "updatedAt" to ts2, "isSynced" to 0, "isDeleted" to 0)
            ))
        }.toString()
    }

    private fun openInMemoryV4(ctx: Context): AppDatabase =
        Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

    @Test
    fun migrate3To4AndRestoreV3BackupProduceIdenticalTotals() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration-test-v3-v4.db"
        ctx.deleteDatabase(dbName)

        // 1. Create real v3 DB from schemas/3.json and populate all 15 tables
        helper.createDatabase(dbName, 3).apply {
            populateV3Database(this)
            close()
        }

        // 2. Run MIGRATION_3_4 and validate schema strictly against generated 4.json
        helper.runMigrationsAndValidate(dbName, 4, true, AppDatabase.MIGRATION_3_4).close()

        val migratedDb = Room.databaseBuilder(ctx, AppDatabase::class.java, dbName)
            .addMigrations(AppDatabase.MIGRATION_3_4)
            .allowMainThreadQueries()
            .build()

        // 3. Restore equivalent v3 JSON backup into a fresh v4 DB
        val v3Json = buildMatchingV3BackupJson()
        val preview = BackupManager.inspectBackup(v3Json)
        assertEquals(3, preview.schemaVersion)
        assertTrue(preview.isLegacyV3)

        val restoredDb = openInMemoryV4(ctx)
        BackupManager.restoreFullBackup(restoredDb, v3Json)

        try {
            // Check exact integer conversions on migrated DB
            val settingsM = migratedDb.settingsDao().getSettings()!!
            val settingsR = restoredDb.settingsDao().getSettings()!!
            assertEquals(5050L, settingsM.dailyExtraSantim)
            assertEquals(50025L, settingsM.monthlyExtraSantim)
            assertEquals(4000L, settingsM.whiteClothMmPerKg)
            assertEquals("ownerHash", settingsM.ownerPinHash)
            assertTrue(settingsM.onboardingCompleted)
            assertEquals(settingsM.copy(updatedAt = 0), settingsR.copy(updatedAt = 0))

            // Saved positive sale cost preserved; zero custom sale cost -> NULL + UNKNOWN
            val mSales = migratedDb.saleDao().getAll()
            val rSales = restoredDb.saleDao().getAll()
            assertEquals(2, mSales.size)
            assertEquals(14275L, mSales.first { it.id == 1L }.unitCostSnapshotSantim)
            assertEquals(V3Conversion.COST_STATUS_SAVED, mSales.first { it.id == 1L }.costStatus)
            assertNull(mSales.first { it.id == 2L }.unitCostSnapshotSantim)
            assertEquals(V3Conversion.COST_STATUS_UNKNOWN, mSales.first { it.id == 2L }.costStatus)
            assertEquals(mSales, rSales)

            // Legacy CLOTH normalized to CLOTH_WHITE; meters preserved in qtyMm; kg in qtyGrams
            val mMats = migratedDb.materialDao().getAll()
            val rMats = restoredDb.materialDao().getAll()
            assertEquals(0L, mMats.first { it.id == 1L }.qtyGrams)
            assertEquals(100_000L, mMats.first { it.id == 1L }.qtyMm)
            assertEquals(2_000_000L, mMats.first { it.id == 2L }.qtyGrams)
            assertEquals(36_000_050L, mMats.first { it.id == 2L }.totalCostSantim)
            assertEquals("CLOTH_WHITE", mMats.first { it.id == 1L }.materialKind.name)
            assertEquals(mMats, rMats)

            // Initial recipe_versions seeded for both MADE products
            assertEquals(2, migratedDb.recipeVersionDao().forProduct(1L).size + migratedDb.recipeVersionDao().forProduct(2L).size)
            assertEquals(2, restoredDb.recipeVersionDao().forProduct(1L).size + restoredDb.recipeVersionDao().forProduct(2L).size)
            assertEquals(500L, migratedDb.recipeVersionDao().forProduct(1L).single().cottonGramsPerUnit)
            assertEquals(800L, restoredDb.recipeVersionDao().forProduct(2L).single().cottonGramsPerUnit)

            // Adjustment kind inferred
            assertEquals(V3Conversion.ADJ_KIND_DAMAGED, migratedDb.adjustmentDao().getAll().single().kind)
            assertEquals(V3Conversion.ADJ_KIND_DAMAGED, restoredDb.adjustmentDao().getAll().single().kind)

            // Compare ALL computed business totals (stock, sales, debts, cash) between migrated and restored
            val repoM = BusinessRepository(migratedDb, OfflineOnlySyncGateway())
            val repoR = BusinessRepository(restoredDb, OfflineOnlySyncGateway())
            val snapM = repoM.snapshot.first()
            val snapR = repoR.snapshot.first()

            assertEquals(snapM.dashboardAllTime.salesTotal, snapR.dashboardAllTime.salesTotal, 0.001)
            assertEquals(snapM.dashboardAllTime.discountsTotal, snapR.dashboardAllTime.discountsTotal, 0.001)
            assertEquals(snapM.dashboardAllTime.cashReceivedFromSales, snapR.dashboardAllTime.cashReceivedFromSales, 0.001)
            assertEquals(snapM.dashboardAllTime.customersOweYou, snapR.dashboardAllTime.customersOweYou, 0.001)
            assertEquals(snapM.dashboardAllTime.youOweSuppliers, snapR.dashboardAllTime.youOweSuppliers, 0.001)
            assertEquals(snapM.dashboardAllTime.expensesTotal, snapR.dashboardAllTime.expensesTotal, 0.001)
            assertEquals(snapM.dashboardAllTime.cashPaidToWorkersAll, snapR.dashboardAllTime.cashPaidToWorkersAll, 0.001)
            assertEquals(snapM.stockRows.map { it.storageNow to it.shop1Now }, snapR.stockRows.map { it.storageNow to it.shop1Now })
            assertEquals(snapM.stockRows.map { it.shop2Now to it.totalNow }, snapR.stockRows.map { it.shop2Now to it.totalNow })
            assertEquals(snapM.debtRows.map { it.remaining }, snapR.debtRows.map { it.remaining })
            assertEquals(
                snapM.expectedCashForShopOnDate(LocationCodes.SHOP_1, LocalDate.of(2026, 12, 25)),
                snapR.expectedCashForShopOnDate(LocationCodes.SHOP_1, LocalDate.of(2026, 12, 25)),
                0.001
            )
            assertEquals(
                snapM.costing.cottonInHandKg,
                snapR.costing.cottonInHandKg,
                0.001
            )
            // Verify actual numeric values match the test data
            assertEquals(1579.75, snapM.dashboardAllTime.salesTotal, 0.001)
            assertEquals(20.25, snapM.dashboardAllTime.discountsTotal, 0.001)
            assertEquals(17.0, snapM.stockRows.first { it.product.id == 1L }.shop1Now, 0.001) // 20 - 2 sold - 1 damaged = 17
        } finally {
            migratedDb.close()
            restoredDb.close()
            ctx.deleteDatabase(dbName)
        }
    }

    @Test
    fun v4BackupRoundTripAndCorruptRollbackWork() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = openInMemoryV4(ctx)
        try {
            val repo = BusinessRepository(db, OfflineOnlySyncGateway())
            repo.ensureSeeded()
            val backupJson = BackupManager.exportFullBackupJson(db, "2.0.0")
            val preview = BackupManager.inspectBackup(backupJson)
            assertEquals(4, preview.schemaVersion)
            assertFalse(preview.isLegacyV3)
            assertNotNull(preview.exportedAt)

            // Corrupt restore must throw and leave Owner + settings intact
            try {
                BackupManager.restoreFullBackup(db, """{"not":"valid"}""")
                fail("Expected restore to reject invalid JSON")
            } catch (_: IllegalArgumentException) {
                // expected
            }
            assertEquals(1, db.workerDao().getActive().size)
            assertNotNull(db.settingsDao().getSettings())

            // Round-trip into a fresh DB preserves everything
            val db2 = openInMemoryV4(ctx)
            try {
                BackupManager.restoreFullBackup(db2, backupJson)
                assertEquals("Owner", db2.workerDao().getActive().single().name)
                assertNotNull(db2.settingsDao().getSettings())
            } finally {
                db2.close()
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun cleanInstallHasNoFakeSeedDataAndFindsUnusedStarters() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = openInMemoryV4(ctx)
        try {
            val repo = BusinessRepository(db, OfflineOnlySyncGateway())
            repo.ensureSeeded()

            // Only settings + Owner exist on fresh install
            assertNotNull(db.settingsDao().getSettings())
            assertEquals(1, db.workerDao().getActive().size)
            assertEquals("Owner", db.workerDao().getActive().single().name)
            assertTrue(db.productDao().getAll().isEmpty())
            assertTrue(db.partyDao().getAll().isEmpty())
            assertTrue(db.saleDao().getAll().isEmpty())

            // Restore a v3 backup containing legacy starters — unused ones are listed, none deleted
            BackupManager.restoreFullBackup(db, buildMatchingV3BackupJson())
            val unused = repo.findUnusedStarterItems()
            // Color Cherke Pillow (id 2) has no transactions; White Abujedi, Mattress, Abebe, Cotton supplier, workers ARE used
            assertTrue(unused.any { it.kind == "PRODUCT" && it.name == "Color Cherke Pillow" })
            assertTrue(unused.none { it.kind == "PRODUCT" && it.name == "White Abujedi Pillow" })
            assertTrue(unused.none { it.kind == "PARTY" && it.name == "Abebe" })
            // Nothing was deleted
            assertEquals(3, db.productDao().getAll().size)
        } finally {
            db.close()
        }
    }
}

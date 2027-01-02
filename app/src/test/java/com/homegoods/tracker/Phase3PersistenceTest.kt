package com.homegoods.tracker

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.homegoods.tracker.data.local.AppDatabase
import com.homegoods.tracker.data.local.entity.*
import com.homegoods.tracker.data.local.migration.V3Conversion
import com.homegoods.tracker.data.repository.BusinessRepository
import com.homegoods.tracker.data.repository.OfflineOnlySyncGateway
import com.homegoods.tracker.data.repository.SaleDraftLine
import com.homegoods.tracker.domain.LocationCodes
import com.homegoods.tracker.domain.Units
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Room + Robolectric integration tests verifying Phase 3 DB persistence:
 * - FIFO allocations saved to `batch_allocations`
 * - `recipe_versions` resolved by `businessDate` when recording production
 * - Sales recorded before stock exists marked `ESTIMATED` and upgraded after backdated purchase
 * - Migrated `SAVED` sale costs preserved unchanged
 * - `RECALC` entry logged in `edit_history`
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Phase3PersistenceTest {

    private fun openInMemory(ctx: Context): AppDatabase =
        Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

    @Test
    fun persistsBatchAllocationsUsesRecipeVersionsAndRecalculatesEstimatedSales() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = openInMemory(ctx)
        try {
            val repo = BusinessRepository(db, OfflineOnlySyncGateway())
            repo.ensureSeeded()

            // Seed worker + pillow + resale mattress
            val fillerId = db.workerDao().insert(
                WorkerEntity(name = "Filler", role = UserRole.STORAGE, ratePerPieceSantim = 300L)
            )
            val pillowId = db.productDao().insert(
                ProductEntity(
                    name = "White Pillow", category = "Pillow", type = ProductType.MADE,
                    sellingPriceSantim = 35_000L, cottonGramsPerUnit = 500L,
                    clothKind = MaterialKind.CLOTH_WHITE, mmPerCover = 500L
                )
            )
            val mattressId = db.productDao().insert(
                ProductEntity(
                    name = "Mattress", category = "Mattress", type = ProductType.BOUGHT,
                    sellingPriceSantim = 450_000L
                )
            )

            // 1. Recipe versions: 500g in Dec 2026, 600g from Jan 1 2027
            repo.saveRecipeVersion(
                RecipeVersionEntity(
                    productId = pillowId, effectiveFromDate = "2026-12-01",
                    cottonGramsPerUnit = 500L, clothKind = MaterialKind.CLOTH_WHITE, mmPerCover = 500L
                )
            )
            repo.saveRecipeVersion(
                RecipeVersionEntity(
                    productId = pillowId, effectiveFromDate = "2027-01-01",
                    cottonGramsPerUnit = 600L, clothKind = MaterialKind.CLOTH_WHITE, mmPerCover = 500L
                )
            )

            // 2. Two cotton batches: 100 kg @ 185, 200 kg @ 200
            repo.recordMaterialPurchase(
                materialKind = MaterialKind.COTTON, batchNumber = "COT-1", description = "Batch 1",
                qty = 100.0, purchaseUnit = "kg", metersPerKg = null, totalMetersEstimate = null,
                totalCost = 18_500.0, supplierId = null, newSupplierName = null,
                paymentMethod = PaymentMethod.CASH, paidNow = 18_500.0, note = "",
                businessDate = "2026-12-15"
            )
            repo.recordMaterialPurchase(
                materialKind = MaterialKind.COTTON, batchNumber = "COT-2", description = "Batch 2",
                qty = 200.0, purchaseUnit = "kg", metersPerKg = null, totalMetersEstimate = null,
                totalCost = 40_000.0, supplierId = null, newSupplierName = null,
                paymentMethod = PaymentMethod.CASH, paidNow = 40_000.0, note = "",
                businessDate = "2026-12-20"
            )

            // 3. Production on Dec 25 uses v1 recipe (500g) & FIFO cotton (160 kg = 30,500 Br)
            repo.recordProduction(
                workerId = fillerId, productId = pillowId, itemDescription = "Run 1",
                cottonBatchId = null, clothBatchId = null, coversGiven = 320.0,
                cottonGivenKg = 160.0, pillowsMade = 320.0, note = "",
                businessDate = "2026-12-25"
            )
            // Production on Jan 2 uses v2 recipe (600g)
            repo.recordProduction(
                workerId = fillerId, productId = pillowId, itemDescription = "Run 2",
                cottonBatchId = null, clothBatchId = null, coversGiven = 10.0,
                cottonGivenKg = 6.0, pillowsMade = 10.0, note = "",
                businessDate = "2027-01-02"
            )

            val prods = db.productionDao().getAll()
            assertEquals(500L, prods.first { it.businessDate == "2026-12-25" }.standardCottonGramsPerUnit)
            assertEquals(600L, prods.first { it.businessDate == "2027-01-02" }.standardCottonGramsPerUnit)

            // Verify FIFO allocations persisted to batch_allocations
            val allocs = db.batchAllocationDao().observeAll().first()
            val run1Allocs = allocs.filter { it.targetType == "PRODUCTION" && it.businessDate == "2026-12-25" }
            assertEquals(2, run1Allocs.size)
            assertEquals(30_500_00L, run1Allocs.sumOf { it.costSantim })

            // 4. Sale recorded before stock exists -> ESTIMATED
            val (_, savedSales) = repo.recordSaleBatch(
                locationCode = LocationCodes.SHOP_1,
                lines = listOf(
                    SaleDraftLine(
                        existingProductId = mattressId, itemDescription = "Mattress",
                        qty = 2.0, unitPrice = 4500.0, unitCostOverride = 3200.0
                    )
                ),
                customerId = null, newCustomerName = null,
                paymentMethod = PaymentMethod.CASH, totalPaidNow = 9000.0,
                recordedByWorkerId = null, note = "", businessDate = "2027-01-02"
            )
            val estSale = savedSales.single()
            assertEquals(V3Conversion.COST_STATUS_ESTIMATED, estSale.costStatus)

            // 5. Migrated SAVED sale must stay unchanged on default recalculation
            val migratedId = db.saleDao().insert(
                SaleEntity(
                    receiptNumber = "MIG-1", dateEpochMillis = Units.isoDateToEpochMillis("2026-12-10"),
                    businessDate = "2026-12-10", locationCode = LocationCodes.SHOP_1,
                    productId = mattressId, qty = 1.0, priceUsedSantim = 450_000L,
                    unitCostSnapshotSantim = 280_000L, costStatus = V3Conversion.COST_STATUS_SAVED
                )
            )

            // 6. Backdated purchase arrives (3,000 Br/unit) -> recalculation upgrades ESTIMATED sale & logs RECALC
            repo.recordPurchase(
                productId = mattressId, itemDescription = "Mattress", batchNumber = "M-1",
                saveToCatalog = false, category = "Mattress", qty = 5.0, totalCost = 15_000.0,
                receivedAtLocationCode = LocationCodes.STORAGE, supplierId = null, newSupplierName = null,
                paymentMethod = PaymentMethod.CASH, paidNow = 15_000.0, note = "",
                businessDate = "2027-01-01"
            )
            val impact = repo.applyRecalculation(preserveSavedCosts = true)
            assertEquals(1, impact.affectedSalesCount)
            assertEquals(40_000L, impact.profitChangeSantim) // (3200 - 3000) * 2 = +400 Br

            val updatedEst = db.saleDao().getAll().first { it.id == estSale.id }
            assertEquals(V3Conversion.COST_STATUS_SAVED, updatedEst.costStatus)
            assertEquals(300_000L, updatedEst.unitCostSnapshotSantim)

            val unchangedMigrated = db.saleDao().getAll().first { it.id == migratedId }
            assertEquals(V3Conversion.COST_STATUS_SAVED, unchangedMigrated.costStatus)
            assertEquals(280_000L, unchangedMigrated.unitCostSnapshotSantim)

            val history = db.editHistoryDao().observeRecent().first()
            assertTrue(history.any { it.action == "RECALC" && it.summary.contains("1 sale") })
        } finally {
            db.close()
        }
    }
}

package com.homegoods.tracker.data.repository

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.homegoods.tracker.data.local.AppDatabase
import com.homegoods.tracker.data.local.PinHasher
import com.homegoods.tracker.data.local.entity.*
import com.homegoods.tracker.domain.BusinessEngine
import com.homegoods.tracker.domain.BusinessSnapshot
import com.homegoods.tracker.domain.LocationCodes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

data class SaleDraftLine(
    val existingProductId: Long?,
    val purchaseBatchId: Long? = null,
    val itemDescription: String,
    val category: String = "Other",
    val saveToCatalog: Boolean = false,
    val qty: Double,
    val unitPrice: Double,
    val unitCostOverride: Double? = null,
    val lineDiscount: Double = 0.0
)

@Singleton
class BusinessRepository @Inject constructor(
    private val db: AppDatabase,
    val syncGateway: SyncGateway
) {
    private val receiptDateFmt = DateTimeFormatter.ofPattern("yyMMdd")

    val snapshot: Flow<BusinessSnapshot> = combine(
        combine(
            db.settingsDao().observeSettings(),
            db.workerDao().observeAll(),
            db.productDao().observeAll(),
            db.partyDao().observeAll(),
            db.saleDao().observeAll()
        ) { settings, workers, products, parties, sales ->
            CoreBundle(settings ?: AppSettingsEntity(), workers, products, parties, sales)
        },
        combine(
            db.materialDao().observeAll(),
            db.purchaseDao().observeAll(),
            db.sewingDao().observeAll(),
            db.productionDao().observeAll(),
            db.transferDao().observeAll()
        ) { materials, purchases, sewing, production, transfers ->
            SupplyBundle(materials, purchases, sewing, production, transfers)
        },
        combine(
            db.adjustmentDao().observeAll(),
            db.debtPaymentDao().observeAll(),
            db.expenseDao().observeAll(),
            db.workerPayDao().observeAll(),
            db.dailyCashClosingDao().observeAll()
        ) { adjustments, debtPayments, expenses, workerPays, closings ->
            LedgerBundle(adjustments, debtPayments, expenses, workerPays, closings)
        }
    ) { core, supply, ledger ->
        BusinessEngine.computeSnapshot(
            settings = core.settings,
            workers = core.workers,
            products = core.products,
            parties = core.parties,
            sales = core.sales,
            materials = supply.materials,
            purchases = supply.purchases,
            sewingLogs = supply.sewing,
            productionLogs = supply.production,
            transfers = supply.transfers,
            adjustments = ledger.adjustments,
            debtPayments = ledger.debtPayments,
            expenses = ledger.expenses,
            workerPays = ledger.workerPays,
            dailyClosings = ledger.closings
        )
    }

    private data class CoreBundle(
        val settings: AppSettingsEntity,
        val workers: List<WorkerEntity>,
        val products: List<ProductEntity>,
        val parties: List<PartyEntity>,
        val sales: List<SaleEntity>
    )

    private data class SupplyBundle(
        val materials: List<MaterialPurchaseEntity>,
        val purchases: List<ProductPurchaseEntity>,
        val sewing: List<SewingEntity>,
        val production: List<ProductionEntity>,
        val transfers: List<TransferEntity>
    )

    private data class LedgerBundle(
        val adjustments: List<AdjustmentEntity>,
        val debtPayments: List<DebtPaymentEntity>,
        val expenses: List<ExpenseEntity>,
        val workerPays: List<WorkerPayEntity>,
        val closings: List<DailyCashClosingEntity>
    )

    suspend fun getOwnerProfile(): WorkerEntity? {
        ensureSeeded()
        val active = db.workerDao().getActive()
        return active.firstOrNull { it.role == UserRole.OWNER } ?: active.firstOrNull()
    }

    suspend fun ensureSeeded() {
        if (db.settingsDao().getSettings() == null) {
            db.settingsDao().upsert(AppSettingsEntity())
        }
        if (db.workerDao().getActive().isEmpty()) {
            fun makeWorker(
                name: String,
                role: UserRole,
                loc: String?,
                rate: Double,
                salary: Double,
                pin: String
            ): WorkerEntity {
                val salt = PinHasher.generateSalt()
                return WorkerEntity(
                    name = name,
                    role = role,
                    assignedLocation = loc,
                    ratePerPiece = rate,
                    baseMonthlySalary = salary,
                    monthsWorked = if (role == UserRole.SHOP) 1.0 else 0.0,
                    pinHash = PinHasher.hash(pin, salt),
                    pinSalt = salt
                )
            }
            db.workerDao().insertAll(
                listOf(
                    makeWorker("Owner", UserRole.OWNER, LocationCodes.SHOP_2, 0.0, 0.0, "1234"),
                    makeWorker("Son (Shop 1)", UserRole.SHOP, LocationCodes.SHOP_1, 0.0, 0.0, "2222"),
                    makeWorker("Shop 1 worker", UserRole.SHOP, LocationCodes.SHOP_1, 0.0, 4000.0, "3333"),
                    makeWorker("Pillow worker 1", UserRole.STORAGE, LocationCodes.STORAGE, 8.0, 0.0, "4444"),
                    makeWorker("Pillow worker 2", UserRole.STORAGE, LocationCodes.STORAGE, 8.0, 0.0, "5555"),
                    makeWorker("Sewing worker", UserRole.SEWING, LocationCodes.STORAGE, 10.0, 0.0, "6666")
                )
            )
        }
        if (db.productDao().getAll().isEmpty()) {
            db.productDao().insertAll(
                listOf(
                    ProductEntity(
                        name = "White Abujedi Pillow",
                        description = "Standard white cherk cotton pillow (Type A)",
                        category = "Pillow",
                        type = ProductType.MADE,
                        sellingPrice = 350.0,
                        lowStockLevel = 15.0,
                        shop1TargetQty = 20.0,
                        shop2TargetQty = 15.0,
                        cottonKgPerUnit = 0.5,
                        clothKind = MaterialKind.CLOTH_WHITE,
                        metersPerCover = 0.5
                    ),
                    ProductEntity(
                        name = "Color Cherke Pillow",
                        description = "Heavy color cherke cotton pillow (Type B)",
                        category = "Pillow",
                        type = ProductType.MADE,
                        sellingPrice = 480.0,
                        lowStockLevel = 12.0,
                        shop1TargetQty = 15.0,
                        shop2TargetQty = 12.0,
                        cottonKgPerUnit = 0.8,
                        clothKind = MaterialKind.CLOTH_COLOR,
                        metersPerCover = 0.55
                    ),
                    ProductEntity(
                        name = "Mattress",
                        description = "Foam mattress (various sizes)",
                        category = "Mattress",
                        type = ProductType.BOUGHT,
                        sellingPrice = 4500.0,
                        lowStockLevel = 3.0,
                        shop1TargetQty = 3.0,
                        shop2TargetQty = 2.0
                    ),
                    ProductEntity(
                        name = "Floor cover (Mushema)",
                        description = "Durable washable floor cover",
                        category = "Floor cover",
                        type = ProductType.BOUGHT,
                        sellingPrice = 1200.0,
                        lowStockLevel = 5.0,
                        shop1TargetQty = 6.0,
                        shop2TargetQty = 6.0
                    ),
                    ProductEntity(
                        name = "Bed cover",
                        description = "Double/king decorative bed cover",
                        category = "Bed cover",
                        type = ProductType.BOUGHT,
                        sellingPrice = 1800.0,
                        lowStockLevel = 5.0,
                        shop1TargetQty = 5.0,
                        shop2TargetQty = 5.0
                    )
                )
            )
        }
        if (db.partyDao().getAll().isEmpty()) {
            db.partyDao().insertAll(
                listOf(
                    PartyEntity(name = "Abebe", type = PartyType.CUSTOMER, phone = "0911000001"),
                    PartyEntity(name = "Mattress supplier", type = PartyType.SUPPLIER),
                    PartyEntity(name = "Cloth supplier", type = PartyType.SUPPLIER),
                    PartyEntity(name = "Cotton supplier", type = PartyType.SUPPLIER)
                )
            )
        }
    }

    suspend fun loadSampleTransactions() {
        ensureSeeded()
        val now = System.currentTimeMillis()
        val today = LocalDate.now()
        val zone = ZoneId.systemDefault()
        fun daysAgo(days: Long): Long =
            today.minusDays(days).atStartOfDay(zone).toInstant().toEpochMilli() + 40_000_000L

        val products = db.productDao().getAll()
        val workers = db.workerDao().getActive()
        val parties = db.partyDao().getAll()

        val whitePillow = products.firstOrNull { it.name.contains("Abujedi", ignoreCase = true) }
            ?: products.firstOrNull { it.type == ProductType.MADE }
            ?: return
        val colorPillow = products.firstOrNull { it.name.contains("Cherke", ignoreCase = true) } ?: whitePillow
        val mattress = products.firstOrNull { it.name == "Mattress" } ?: return
        val floorCover = products.firstOrNull { it.name.contains("Floor cover") }
        val bedCover = products.firstOrNull { it.name == "Bed cover" }

        val sewingWorker = workers.firstOrNull { it.role == UserRole.SEWING } ?: workers.first()
        val storageWorker1 = workers.firstOrNull { it.role == UserRole.STORAGE } ?: workers.first()
        val shopWorker1 = workers.firstOrNull { it.role == UserRole.SHOP && it.assignedLocation == LocationCodes.SHOP_1 } ?: workers.first()
        val owner = workers.firstOrNull { it.role == UserRole.OWNER } ?: workers.first()

        val abebe = parties.firstOrNull { it.name == "Abebe" }
        val matSup = parties.firstOrNull { it.name == "Mattress supplier" }
        val clothSup = parties.firstOrNull { it.name == "Cloth supplier" }
        val cottonSup = parties.firstOrNull { it.name == "Cotton supplier" }

        // Bulk Cloth Batches (bought in kg, sewn in meters!)
        val whiteBatch1 = db.materialDao().insert(
            MaterialPurchaseEntity(
                batchNumber = BusinessEngine.generateBatchCode("CLW", 0, daysAgo(6)),
                dateEpochMillis = daysAgo(6),
                materialKind = MaterialKind.CLOTH_WHITE,
                description = "White Abujedi bale - Grade A",
                qty = 30.0,
                purchaseUnit = "kg",
                metersPerKg = 4.0,
                totalMetersEstimate = 120.0,
                totalCost = 6600.0, // 220 Br/kg
                supplierId = clothSup?.id,
                paidNow = 6600.0,
                note = "30 kg = ~120 m"
            )
        )
        val whiteBatch2 = db.materialDao().insert(
            MaterialPurchaseEntity(
                batchNumber = BusinessEngine.generateBatchCode("CLW", 1, daysAgo(2)),
                dateEpochMillis = daysAgo(2),
                materialKind = MaterialKind.CLOTH_WHITE,
                description = "White Abujedi bale - price up",
                qty = 20.0,
                purchaseUnit = "kg",
                metersPerKg = 4.0,
                totalMetersEstimate = 80.0,
                totalCost = 4900.0, // 245 Br/kg (+11.4%)
                supplierId = clothSup?.id,
                paidNow = 4900.0,
                note = "New batch price"
            )
        )
        val colorBatch1 = db.materialDao().insert(
            MaterialPurchaseEntity(
                batchNumber = BusinessEngine.generateBatchCode("CLC", 0, daysAgo(5)),
                dateEpochMillis = daysAgo(5),
                materialKind = MaterialKind.CLOTH_COLOR,
                description = "Color Cherke striped floral",
                qty = 25.0,
                purchaseUnit = "kg",
                metersPerKg = 3.5,
                totalMetersEstimate = 87.5,
                totalCost = 7000.0, // 280 Br/kg
                supplierId = clothSup?.id,
                paidNow = 5000.0,
                note = "2000 Br credit"
            )
        )
        // High-kilo Cotton Batches (shows time-varying cost & batch profit!)
        val cottonBatch1 = db.materialDao().insert(
            MaterialPurchaseEntity(
                batchNumber = BusinessEngine.generateBatchCode("COT", 0, daysAgo(6)),
                dateEpochMillis = daysAgo(6),
                materialKind = MaterialKind.COTTON,
                description = "Clean bulk cotton bale #1",
                qty = 2000.0,
                purchaseUnit = "kg",
                totalCost = 200000.0, // 100 Br/kg
                supplierId = cottonSup?.id,
                paymentMethod = PaymentMethod.BANK,
                paidNow = 175000.0,
                note = "25,000 Br supplier balance"
            )
        )
        db.materialDao().insert(
            MaterialPurchaseEntity(
                batchNumber = BusinessEngine.generateBatchCode("COT", 1, daysAgo(1)),
                dateEpochMillis = daysAgo(1),
                materialKind = MaterialKind.COTTON,
                description = "Premium white cotton bale #2",
                qty = 500.0,
                purchaseUnit = "kg",
                totalCost = 56000.0, // 112 Br/kg (+12%)
                supplierId = cottonSup?.id,
                paymentMethod = PaymentMethod.TELEBIRR,
                paidNow = 56000.0,
                note = "Second batch at higher price"
            )
        )

        // Sewing logs (meters drawn from kg batches -> pillow covers!)
        db.sewingDao().insert(
            SewingEntity(
                dateEpochMillis = daysAgo(5),
                workerId = sewingWorker.id,
                clothKind = MaterialKind.CLOTH_WHITE,
                clothBatchId = whiteBatch1,
                productId = whitePillow.id,
                coverDescription = "Standard white Abujedi covers",
                clothGivenMeters = 50.0,
                coversReturned = 100.0,
                ratePerPieceUsed = sewingWorker.ratePerPiece.takeIf { it > 0 } ?: 10.0,
                note = "0.5 m per cover"
            )
        )
        db.sewingDao().insert(
            SewingEntity(
                dateEpochMillis = daysAgo(4),
                workerId = sewingWorker.id,
                clothKind = MaterialKind.CLOTH_COLOR,
                clothBatchId = colorBatch1,
                productId = colorPillow.id,
                coverDescription = "Color Cherke thick covers",
                clothGivenMeters = 44.0,
                coversReturned = 80.0,
                ratePerPieceUsed = sewingWorker.ratePerPiece.takeIf { it > 0 } ?: 10.0,
                note = "0.55 m per cover"
            )
        )

        // Pillow filling logs (fixed kg per pillow type + slight variance sample!)
        db.productionDao().insert(
            ProductionEntity(
                dateEpochMillis = daysAgo(4),
                workerId = storageWorker1.id,
                productId = whitePillow.id,
                itemDescription = "Type A White Abujedi",
                cottonBatchId = cottonBatch1,
                clothBatchId = whiteBatch1,
                coversGiven = 80.0,
                cottonGivenKg = 40.0, // Exact: 80 * 0.5
                standardCottonKgPerUnit = 0.5,
                expectedCottonKg = 40.0,
                pillowsMade = 80.0,
                ratePerPieceUsed = storageWorker1.ratePerPiece.takeIf { it > 0 } ?: 8.0,
                note = "Exact 0.5 kg per pillow"
            )
        )
        db.productionDao().insert(
            ProductionEntity(
                dateEpochMillis = daysAgo(3),
                workerId = storageWorker1.id,
                productId = colorPillow.id,
                itemDescription = "Type B Heavy Color Cherke",
                cottonBatchId = cottonBatch1,
                clothBatchId = colorBatch1,
                coversGiven = 60.0,
                cottonGivenKg = 49.5, // Expected: 60 * 0.8 = 48.0 (+1.5 kg variance!)
                standardCottonKgPerUnit = 0.8,
                expectedCottonKg = 48.0,
                pillowsMade = 60.0,
                ratePerPieceUsed = storageWorker1.ratePerPiece.takeIf { it > 0 } ?: 8.0,
                note = "Worker pulled +1.5 kg extra"
            )
        )

        // Finished Product Purchase Batches (time-varying prices!)
        db.purchaseDao().insert(
            ProductPurchaseEntity(
                batchNumber = BusinessEngine.generateBatchCode("PRD", 0, daysAgo(5)),
                category = "Mattress",
                dateEpochMillis = daysAgo(5),
                productId = mattress.id,
                itemDescription = "Foam mattresses 150x200",
                qty = 4.0,
                totalCost = 12000.0, // 3,000 each
                receivedAtLocationCode = LocationCodes.STORAGE,
                supplierId = matSup?.id,
                paymentMethod = PaymentMethod.BANK,
                paidNow = 12000.0
            )
        )
        val mattressBatch2 = db.purchaseDao().insert(
            ProductPurchaseEntity(
                batchNumber = BusinessEngine.generateBatchCode("PRD", 1, daysAgo(2)),
                category = "Mattress",
                dateEpochMillis = daysAgo(2),
                productId = mattress.id,
                itemDescription = "Foam mattresses 150x200 (Batch 2)",
                qty = 4.0,
                totalCost = 13200.0, // 3,300 each (+10%)
                receivedAtLocationCode = LocationCodes.STORAGE,
                supplierId = matSup?.id,
                paymentMethod = PaymentMethod.BANK,
                paidNow = 8200.0,
                note = "5000 Br supplier credit"
            )
        )
        if (floorCover != null) {
            db.purchaseDao().insert(
                ProductPurchaseEntity(
                    batchNumber = BusinessEngine.generateBatchCode("PRD", 2, daysAgo(3)),
                    category = "Floor cover",
                    dateEpochMillis = daysAgo(3),
                    productId = floorCover.id,
                    itemDescription = "Patterned heavy mushema 3m",
                    qty = 10.0,
                    totalCost = 8500.0,
                    receivedAtLocationCode = LocationCodes.STORAGE,
                    supplierId = matSup?.id,
                    paidNow = 8500.0
                )
            )
        }
        if (bedCover != null) {
            db.purchaseDao().insert(
                ProductPurchaseEntity(
                    batchNumber = BusinessEngine.generateBatchCode("PRD", 3, daysAgo(3)),
                    category = "Bed cover",
                    dateEpochMillis = daysAgo(3),
                    productId = bedCover.id,
                    itemDescription = "Quilted floral bed covers",
                    qty = 8.0,
                    totalCost = 10400.0,
                    receivedAtLocationCode = LocationCodes.STORAGE,
                    supplierId = matSup?.id,
                    paidNow = 10400.0
                )
            )
        }

        // Transfers to Shop 1 (Son & Worker) and Shop 2 (Owner)
        db.transferDao().insert(
            TransferEntity(
                dateEpochMillis = daysAgo(3),
                productId = whitePillow.id,
                itemDescription = "Weekly refill",
                fromLocationCode = LocationCodes.STORAGE,
                toLocationCode = LocationCodes.SHOP_1,
                qty = 35.0
            )
        )
        db.transferDao().insert(
            TransferEntity(
                dateEpochMillis = daysAgo(3),
                productId = colorPillow.id,
                itemDescription = "Weekly refill",
                fromLocationCode = LocationCodes.STORAGE,
                toLocationCode = LocationCodes.SHOP_1,
                qty = 25.0
            )
        )
        db.transferDao().insert(
            TransferEntity(
                dateEpochMillis = daysAgo(3),
                productId = mattress.id,
                fromLocationCode = LocationCodes.STORAGE,
                toLocationCode = LocationCodes.SHOP_1,
                qty = 3.0
            )
        )
        db.transferDao().insert(
            TransferEntity(
                dateEpochMillis = daysAgo(2),
                productId = whitePillow.id,
                fromLocationCode = LocationCodes.STORAGE,
                toLocationCode = LocationCodes.SHOP_2,
                qty = 25.0
            )
        )
        db.transferDao().insert(
            TransferEntity(
                dateEpochMillis = daysAgo(2),
                productId = colorPillow.id,
                fromLocationCode = LocationCodes.STORAGE,
                toLocationCode = LocationCodes.SHOP_2,
                qty = 20.0
            )
        )
        db.transferDao().insert(
            TransferEntity(
                dateEpochMillis = daysAgo(2),
                productId = mattress.id,
                fromLocationCode = LocationCodes.STORAGE,
                toLocationCode = LocationCodes.SHOP_2,
                qty = 2.0
            )
        )

        val snap = snapshot.first()
        val whiteCost = snap.pillowEconomicsFor(whitePillow.id)?.totalUnitCost ?: 120.0
        val colorCost = snap.pillowEconomicsFor(colorPillow.id)?.totalUnitCost ?: 160.0

        // Sales spread across last 5 days between Shop 2 (Owner) and Shop 1 (Son)
        db.saleDao().insert(
            SaleEntity(
                receiptNumber = generateReceiptNumber(1),
                dateEpochMillis = daysAgo(3),
                locationCode = LocationCodes.SHOP_2,
                productId = floorCover?.id,
                itemDescription = "Blue patterned mushema 3m x 4m",
                qty = 2.0,
                priceUsed = 1250.0,
                unitCostSnapshot = 850.0,
                paymentMethod = PaymentMethod.TELEBIRR,
                paidAmount = 2500.0,
                recordedByWorkerId = owner.id
            )
        )
        db.saleDao().insert(
            SaleEntity(
                receiptNumber = generateReceiptNumber(2),
                dateEpochMillis = daysAgo(2),
                locationCode = LocationCodes.SHOP_1,
                productId = bedCover?.id,
                itemDescription = "Burgundy king bed cover + 2 shams",
                qty = 1.0,
                priceUsed = 1950.0,
                discountAmount = 50.0,
                unitCostSnapshot = 1300.0,
                paymentMethod = PaymentMethod.CASH,
                paidAmount = 1900.0,
                recordedByWorkerId = shopWorker1.id
            )
        )
        db.saleDao().insert(
            SaleEntity(
                receiptNumber = generateReceiptNumber(3),
                dateEpochMillis = daysAgo(1),
                locationCode = LocationCodes.SHOP_2,
                productId = colorPillow.id,
                itemDescription = "Color Cherke heavy pillow",
                qty = 8.0,
                priceUsed = 480.0,
                unitCostSnapshot = colorCost,
                paymentMethod = PaymentMethod.CBE_BIRR,
                paidAmount = 3840.0,
                recordedByWorkerId = owner.id
            )
        )
        db.saleDao().insert(
            SaleEntity(
                receiptNumber = generateReceiptNumber(4),
                dateEpochMillis = now,
                locationCode = LocationCodes.SHOP_1,
                productId = whitePillow.id,
                itemDescription = "White Abujedi standard",
                qty = 10.0,
                priceUsed = 350.0,
                unitCostSnapshot = whiteCost,
                customerId = abebe?.id,
                paymentMethod = PaymentMethod.CASH,
                paidAmount = 2000.0,
                recordedByWorkerId = shopWorker1.id,
                note = "1500 Br credit"
            )
        )
        db.saleDao().insert(
            SaleEntity(
                receiptNumber = generateReceiptNumber(5),
                dateEpochMillis = now,
                locationCode = LocationCodes.SHOP_2,
                productId = mattress.id,
                purchaseBatchId = mattressBatch2,
                itemDescription = "Foam mattress 150x200 (ortho)",
                qty = 1.0,
                priceUsed = 4700.0,
                discountAmount = 100.0,
                unitCostSnapshot = 3300.0,
                paymentMethod = PaymentMethod.TELEBIRR,
                paidAmount = 4600.0,
                recordedByWorkerId = owner.id
            )
        )
        db.saleDao().insert(
            SaleEntity(
                receiptNumber = generateReceiptNumber(6),
                dateEpochMillis = now,
                locationCode = LocationCodes.SHOP_2,
                productId = null,
                itemDescription = "Custom green sofa cushion cover (set of 4)",
                qty = 1.0,
                priceUsed = 1400.0,
                unitCostSnapshot = 900.0,
                paymentMethod = PaymentMethod.CASH,
                paidAmount = 1400.0,
                recordedByWorkerId = owner.id,
                note = "Custom described item"
            )
        )
        db.saleDao().insert(
            SaleEntity(
                receiptNumber = generateReceiptNumber(7),
                dateEpochMillis = now,
                locationCode = LocationCodes.SHOP_1,
                productId = colorPillow.id,
                itemDescription = "Color Cherke floral",
                qty = 5.0,
                priceUsed = 480.0,
                unitCostSnapshot = colorCost,
                paymentMethod = PaymentMethod.CASH,
                paidAmount = 2400.0,
                recordedByWorkerId = shopWorker1.id
            )
        )

        if (abebe != null) {
            db.debtPaymentDao().insert(
                DebtPaymentEntity(
                    dateEpochMillis = now,
                    partyId = abebe.id,
                    amount = 500.0,
                    paymentMethod = PaymentMethod.CASH,
                    locationCode = LocationCodes.SHOP_1,
                    note = "Abebe paid part of credit"
                )
            )
        }
        db.expenseDao().insert(
            ExpenseEntity(
                dateEpochMillis = now,
                category = "Rent",
                locationCode = LocationCodes.SHOP_1,
                description = "Shop 1 monthly rent share",
                amount = 1500.0,
                paidTo = "Landlord"
            )
        )
        db.workerPayDao().insert(
            WorkerPayEntity(
                dateEpochMillis = now,
                workerId = shopWorker1.id,
                payType = WorkerPayType.DAILY_EXTRA,
                amountPaid = 50.0,
                usedStandardAmount = true,
                note = "Standard daily extra"
            )
        )
        db.workerPayDao().insert(
            WorkerPayEntity(
                dateEpochMillis = daysAgo(2),
                workerId = sewingWorker.id,
                payType = WorkerPayType.PIECE_PAY,
                amountPaid = 1000.0,
                usedStandardAmount = false,
                note = "Partial sewing pay"
            )
        )
        db.dailyCashClosingDao().insert(
            DailyCashClosingEntity(
                dateEpochMillis = daysAgo(1),
                locationCode = LocationCodes.SHOP_1,
                closedByWorkerId = shopWorker1.id,
                expectedCash = 1900.0,
                digitalReceived = 0.0,
                countedCash = 1900.0,
                variance = 0.0,
                handedOverToOwner = false,
                note = "Son has yesterday's Shop 1 cash ready"
            )
        )
    }

    private fun generateReceiptNumber(sequence: Int): String {
        val datePart = LocalDate.now().format(receiptDateFmt)
        return "HG-$datePart-${sequence.toString().padStart(3, '0')}"
    }

    suspend fun resolveOrCreateParty(name: String, type: PartyType, phone: String = ""): Long {
        val trimmed = name.trim()
        val existing = db.partyDao().getAll().firstOrNull { it.name.equals(trimmed, ignoreCase = true) }
        if (existing != null) return existing.id
        return db.partyDao().insert(
            PartyEntity(name = trimmed, type = type, phone = phone.trim())
        )
    }

    private suspend fun resolveOrCreateProduct(
        name: String,
        category: String,
        sellingPrice: Double,
        manualCost: Double? = null
    ): Long {
        val trimmed = name.trim()
        val existing = db.productDao().getAll().firstOrNull { it.name.equals(trimmed, ignoreCase = true) }
        if (existing != null) return existing.id
        return db.productDao().insert(
            ProductEntity(
                name = trimmed,
                category = category.ifBlank { "Other" },
                type = ProductType.BOUGHT,
                sellingPrice = sellingPrice.coerceAtLeast(0.0),
                manualCost = manualCost?.takeIf { it > 0.0 }
            )
        )
    }

    suspend fun recordSaleBatch(
        locationCode: String,
        lines: List<SaleDraftLine>,
        customerId: Long?,
        newCustomerName: String?,
        paymentMethod: PaymentMethod,
        totalPaidNow: Double,
        recordedByWorkerId: Long?,
        note: String
    ): Pair<String, List<SaleEntity>> {
        val snap = snapshot.first()
        val finalCustomerId = when {
            customerId != null -> customerId
            !newCustomerName.isNullOrBlank() -> resolveOrCreateParty(newCustomerName, PartyType.CUSTOMER)
            else -> null
        }

        val receiptNo = generateReceiptNumber(db.saleDao().count() + 1)
        val now = System.currentTimeMillis()
        val grandTotal = lines.sumOf { (it.qty * it.unitPrice - it.lineDiscount).coerceAtLeast(0.0) }
        var remainingToAllocate = if (finalCustomerId == null) grandTotal else totalPaidNow.coerceIn(0.0, grandTotal)

        val saved = lines.map { line ->
            val resolvedProductId = when {
                line.existingProductId != null -> line.existingProductId
                line.saveToCatalog && line.itemDescription.isNotBlank() -> resolveOrCreateProduct(
                    name = line.itemDescription,
                    category = line.category,
                    sellingPrice = line.unitPrice,
                    manualCost = line.unitCostOverride
                )
                else -> null
            }
            val lineNet = (line.qty * line.unitPrice - line.lineDiscount).coerceAtLeast(0.0)
            val allocatedPaid = remainingToAllocate.coerceAtMost(lineNet)
            remainingToAllocate = (remainingToAllocate - allocatedPaid).coerceAtLeast(0.0)

            val batchUnitCost = line.purchaseBatchId?.let { id ->
                snap.costing.productPurchaseBatches.firstOrNull { it.purchase.id == id }?.unitCost
            }
            val unitCost = line.unitCostOverride?.takeIf { it >= 0 }
                ?: batchUnitCost
                ?: resolvedProductId?.let { id -> snap.stockRows.firstOrNull { it.product.id == id }?.costUsed }
                ?: 0.0

            val entity = SaleEntity(
                receiptNumber = receiptNo,
                dateEpochMillis = now,
                locationCode = locationCode,
                productId = resolvedProductId,
                purchaseBatchId = line.purchaseBatchId,
                itemDescription = line.itemDescription.trim(),
                qty = line.qty,
                customPrice = line.unitPrice,
                priceUsed = line.unitPrice,
                discountAmount = line.lineDiscount.coerceIn(0.0, line.qty * line.unitPrice),
                unitCostSnapshot = unitCost,
                customerId = finalCustomerId,
                paymentMethod = paymentMethod,
                paidAmount = allocatedPaid,
                recordedByWorkerId = recordedByWorkerId,
                note = note.trim()
            )
            val id = db.saleDao().insert(entity)
            entity.copy(id = id)
        }
        return receiptNo to saved
    }

    suspend fun recordPurchase(
        productId: Long?,
        itemDescription: String,
        batchNumber: String,
        saveToCatalog: Boolean,
        category: String,
        qty: Double,
        totalCost: Double,
        receivedAtLocationCode: String,
        supplierId: Long?,
        newSupplierName: String?,
        paymentMethod: PaymentMethod,
        paidNow: Double,
        note: String
    ) {
        val finalSupplierId = when {
            supplierId != null -> supplierId
            !newSupplierName.isNullOrBlank() -> resolveOrCreateParty(newSupplierName, PartyType.SUPPLIER)
            else -> null
        }
        val finalProductId = when {
            productId != null -> productId
            saveToCatalog && itemDescription.isNotBlank() -> resolveOrCreateProduct(
                name = itemDescription,
                category = category,
                sellingPrice = if (qty > 0) (totalCost / qty) * 1.25 else 0.0
            )
            else -> null
        }
        val existingCount = db.purchaseDao().getAll().size
        val finalBatch = batchNumber.trim().ifBlank { BusinessEngine.generateBatchCode("PRD", existingCount) }
        db.purchaseDao().insert(
            ProductPurchaseEntity(
                batchNumber = finalBatch,
                category = category.ifBlank { "Other" },
                dateEpochMillis = System.currentTimeMillis(),
                productId = finalProductId,
                itemDescription = itemDescription.trim(),
                qty = qty,
                totalCost = totalCost,
                receivedAtLocationCode = receivedAtLocationCode.ifBlank { LocationCodes.STORAGE },
                supplierId = finalSupplierId,
                paymentMethod = paymentMethod,
                paidNow = paidNow.coerceIn(0.0, totalCost),
                note = note.trim()
            )
        )
    }

    suspend fun recordMaterialPurchase(
        materialKind: MaterialKind,
        batchNumber: String,
        description: String,
        qty: Double,
        purchaseUnit: String,
        metersPerKg: Double?,
        totalMetersEstimate: Double?,
        totalCost: Double,
        supplierId: Long?,
        newSupplierName: String?,
        paymentMethod: PaymentMethod,
        paidNow: Double,
        note: String
    ) {
        val normKind = materialKind.normalized
        val finalSupplierId = when {
            supplierId != null -> supplierId
            !newSupplierName.isNullOrBlank() -> resolveOrCreateParty(newSupplierName, PartyType.SUPPLIER)
            else -> null
        }
        val sameKindCount = db.materialDao().getAll().count { it.materialKind.normalized == normKind }
        val finalBatch = batchNumber.trim().ifBlank {
            BusinessEngine.generateBatchCode(normKind.batchPrefix, sameKindCount)
        }
        db.materialDao().insert(
            MaterialPurchaseEntity(
                batchNumber = finalBatch,
                dateEpochMillis = System.currentTimeMillis(),
                materialKind = normKind,
                description = description.trim(),
                qty = qty,
                purchaseUnit = purchaseUnit.ifBlank { "kg" },
                metersPerKg = metersPerKg?.takeIf { it > 0.0 },
                totalMetersEstimate = totalMetersEstimate?.takeIf { it > 0.0 },
                totalCost = totalCost,
                supplierId = finalSupplierId,
                paymentMethod = paymentMethod,
                paidNow = paidNow.coerceIn(0.0, totalCost),
                note = note.trim()
            )
        )
    }

    suspend fun recordSewing(
        workerId: Long,
        clothKind: MaterialKind,
        clothBatchId: Long?,
        productId: Long?,
        coverDescription: String,
        clothGivenMeters: Double,
        clothKgUsed: Double?,
        coversReturned: Double,
        note: String
    ) {
        val worker = db.workerDao().getById(workerId) ?: error("Worker not found")
        db.sewingDao().insert(
            SewingEntity(
                dateEpochMillis = System.currentTimeMillis(),
                workerId = workerId,
                clothKind = clothKind.normalized,
                clothBatchId = clothBatchId,
                productId = productId,
                coverDescription = coverDescription.trim(),
                clothGivenMeters = clothGivenMeters,
                clothKgUsed = clothKgUsed?.takeIf { it > 0.0 },
                coversReturned = coversReturned,
                ratePerPieceUsed = worker.ratePerPiece,
                note = note.trim()
            )
        )
    }

    suspend fun recordProduction(
        workerId: Long,
        productId: Long,
        itemDescription: String,
        cottonBatchId: Long?,
        clothBatchId: Long?,
        coversGiven: Double,
        cottonGivenKg: Double,
        pillowsMade: Double,
        note: String
    ) {
        val worker = db.workerDao().getById(workerId) ?: error("Worker not found")
        val product = db.productDao().getById(productId)
        val stdKgPerUnit = product?.cottonKgPerUnit?.takeIf { it > 0.0 }
            ?: if (pillowsMade > 0.0) cottonGivenKg / pillowsMade else 0.0
        val expectedKg = pillowsMade * stdKgPerUnit
        db.productionDao().insert(
            ProductionEntity(
                dateEpochMillis = System.currentTimeMillis(),
                workerId = workerId,
                productId = productId,
                itemDescription = itemDescription.trim(),
                cottonBatchId = cottonBatchId,
                clothBatchId = clothBatchId,
                coversGiven = coversGiven,
                cottonGivenKg = cottonGivenKg,
                standardCottonKgPerUnit = stdKgPerUnit,
                expectedCottonKg = expectedKg,
                pillowsMade = pillowsMade,
                ratePerPieceUsed = worker.ratePerPiece,
                note = note.trim()
            )
        )
    }

    suspend fun recordTransfer(
        productId: Long?,
        itemDescription: String,
        fromLocationCode: String,
        toLocationCode: String,
        qty: Double,
        recordedByWorkerId: Long?,
        note: String
    ) {
        db.transferDao().insert(
            TransferEntity(
                dateEpochMillis = System.currentTimeMillis(),
                productId = productId,
                itemDescription = itemDescription.trim(),
                fromLocationCode = fromLocationCode,
                toLocationCode = toLocationCode,
                qty = qty,
                recordedByWorkerId = recordedByWorkerId,
                note = note.trim()
            )
        )
    }

    suspend fun recordAdjustment(
        locationCode: String,
        productId: Long?,
        itemDescription: String,
        qtyChange: Double,
        reason: String,
        recordedByWorkerId: Long?
    ) {
        db.adjustmentDao().insert(
            AdjustmentEntity(
                dateEpochMillis = System.currentTimeMillis(),
                locationCode = locationCode,
                productId = productId,
                itemDescription = itemDescription.trim(),
                qtyChange = qtyChange,
                reason = reason.trim(),
                recordedByWorkerId = recordedByWorkerId
            )
        )
    }

    suspend fun recordDebtPayment(
        partyId: Long,
        amount: Double,
        paymentMethod: PaymentMethod,
        locationCode: String?,
        note: String,
        recordedByWorkerId: Long?
    ) {
        db.debtPaymentDao().insert(
            DebtPaymentEntity(
                dateEpochMillis = System.currentTimeMillis(),
                partyId = partyId,
                amount = amount,
                paymentMethod = paymentMethod,
                locationCode = locationCode,
                note = note.trim(),
                recordedByWorkerId = recordedByWorkerId
            )
        )
    }

    suspend fun recordExpense(
        category: String,
        locationCode: String,
        description: String,
        amount: Double,
        paymentMethod: PaymentMethod,
        paidTo: String
    ) {
        db.expenseDao().insert(
            ExpenseEntity(
                dateEpochMillis = System.currentTimeMillis(),
                category = category,
                locationCode = locationCode,
                description = description.trim(),
                amount = amount,
                paymentMethod = paymentMethod,
                paidTo = paidTo.trim()
            )
        )
    }

    suspend fun recordWorkerPay(
        workerId: Long,
        payType: WorkerPayType,
        customAmount: Double?,
        paymentMethod: PaymentMethod,
        note: String
    ) {
        val settings = db.settingsDao().getSettings() ?: AppSettingsEntity()
        val worker = db.workerDao().getById(workerId) ?: error("Worker not found")
        val usedStandard = customAmount == null
        val amount = customAmount ?: when (payType) {
            WorkerPayType.DAILY_EXTRA -> settings.dailyExtraBirr
            WorkerPayType.MONTHLY_EXTRA -> settings.monthlyExtraBirr
            WorkerPayType.SALARY -> worker.baseMonthlySalary
            else -> 0.0
        }
        db.workerPayDao().insert(
            WorkerPayEntity(
                dateEpochMillis = System.currentTimeMillis(),
                workerId = workerId,
                payType = payType,
                amountPaid = amount,
                usedStandardAmount = usedStandard,
                paymentMethod = paymentMethod,
                note = note.trim().ifBlank { if (usedStandard) "Standard amount used" else "" }
            )
        )
    }

    suspend fun recordDailyClosing(
        locationCode: String,
        closedByWorkerId: Long,
        expectedCash: Double,
        digitalReceived: Double,
        countedCash: Double,
        handedOverToOwner: Boolean = (locationCode == LocationCodes.SHOP_2),
        note: String
    ) {
        db.dailyCashClosingDao().insert(
            DailyCashClosingEntity(
                dateEpochMillis = System.currentTimeMillis(),
                locationCode = locationCode,
                closedByWorkerId = closedByWorkerId,
                expectedCash = expectedCash,
                digitalReceived = digitalReceived,
                countedCash = countedCash,
                variance = countedCash - expectedCash,
                handedOverToOwner = handedOverToOwner,
                note = note.trim()
            )
        )
    }

    suspend fun markClosingHandedOver(closingId: Long, handedOver: Boolean) {
        db.dailyCashClosingDao().setHandedOver(closingId, handedOver)
    }

    suspend fun saveProduct(product: ProductEntity) {
        val updated = product.copy(updatedAt = System.currentTimeMillis(), isSynced = false)
        if (updated.id == 0L) db.productDao().insert(updated) else db.productDao().update(updated)
    }

    suspend fun saveParty(party: PartyEntity) {
        val updated = party.copy(updatedAt = System.currentTimeMillis(), isSynced = false)
        if (updated.id == 0L) db.partyDao().insert(updated) else db.partyDao().update(updated)
    }

    suspend fun saveWorker(worker: WorkerEntity) {
        val updated = worker.copy(updatedAt = System.currentTimeMillis(), isSynced = false)
        if (updated.id == 0L) db.workerDao().insert(updated) else db.workerDao().update(updated)
    }

    suspend fun updateWorkerPin(workerId: Long, newPin: String) {
        val worker = db.workerDao().getById(workerId) ?: return
        val salt = PinHasher.generateSalt()
        db.workerDao().update(
            worker.copy(
                pinHash = PinHasher.hash(newPin, salt),
                pinSalt = salt,
                updatedAt = System.currentTimeMillis(),
                isSynced = false
            )
        )
    }

    suspend fun saveSettings(settings: AppSettingsEntity) {
        db.settingsDao().upsert(settings.copy(id = 1, updatedAt = System.currentTimeMillis()))
    }

    suspend fun exportSalesCsv(): String {
        val snap = snapshot.first()
        fun esc(s: String) = "\"" + s.replace("\"", "\"\"") + "\""
        return buildString {
            appendLine("Receipt,Date,Location,Item,Qty,Price,Discount,Total,UnitCost,Profit,MarginPct,PaymentMethod,Paid,Owed,Customer,Note")
            snap.saleChecks.forEach { chk ->
                val s = chk.sale
                val cust = s.customerId?.let { snap.partyById(it)?.name } ?: "Cash"
                appendLine(
                    listOf(
                        esc(s.receiptNumber),
                        esc(Instant.ofEpochMilli(s.dateEpochMillis).toString()),
                        esc(snap.locationName(s.locationCode)),
                        esc(chk.displayItemName),
                        s.qty,
                        s.priceUsed,
                        chk.discount,
                        chk.total,
                        chk.unitCost,
                        chk.profit,
                        String.format("%.1f", chk.marginPercent),
                        esc(s.paymentMethod.displayName),
                        chk.paid,
                        chk.stillOwed,
                        esc(cust),
                        esc(s.note)
                    ).joinToString(",")
                )
            }
        }
    }

    suspend fun exportBackupJson(): String {
        val snap = snapshot.first()
        val root = JSONObject()
        root.put("exportedAt", Instant.now().toString())
        root.put("businessName", snap.settings.businessName)
        root.put("storageName", snap.settings.storageName)
        root.put("shop1Name", snap.settings.shop1Name)
        root.put("shop2Name", snap.settings.shop2Name)
        root.put("salesCount", snap.sales.size)
        root.put("totalSalesBirr", snap.dashboardAllTime.salesTotal)
        root.put("netProfitBirr", snap.dashboardAllTime.netProfit)
        root.put("customersOweBirr", snap.dashboardAllTime.customersOweYou)
        root.put("youOweSuppliersBirr", snap.dashboardAllTime.youOweSuppliers)

        val productsArr = JSONArray()
        snap.stockRows.forEach { row ->
            productsArr.put(
                JSONObject().apply {
                    put("name", row.product.name)
                    put("description", row.product.description)
                    put("category", row.product.category)
                    put("type", row.product.type.name)
                    put("sellingPrice", row.product.sellingPrice)
                    put("cottonKgPerUnit", row.product.cottonKgPerUnit ?: JSONObject.NULL)
                    put("clothKind", row.product.clothKind?.name ?: JSONObject.NULL)
                    put("costUsed", row.costUsed)
                    put("storageStock", row.storageNow)
                    put("shop1Stock", row.shop1Now)
                    put("shop2Stock", row.shop2Now)
                }
            )
        }
        root.put("products", productsArr)

        val batchesArr = JSONArray()
        snap.costing.materialBatches.forEach { b ->
            batchesArr.put(
                JSONObject().apply {
                    put("batch", b.displayBatchCode)
                    put("kind", b.kind.name)
                    put("qtyBought", b.qtyBought)
                    put("unit", b.purchaseUnit)
                    put("unitCost", b.unitCost)
                    put("usedQty", b.usedQty)
                    put("remainingQty", b.remainingQty)
                    put("coversProduced", b.coversProduced)
                    put("pillowsProduced", b.pillowsProduced)
                    put("profitAfterWorkers", b.profitAfterWorkers)
                }
            )
        }
        root.put("materialBatches", batchesArr)

        val salesArr = JSONArray()
        snap.saleChecks.forEach { chk ->
            val s = chk.sale
            salesArr.put(
                JSONObject().apply {
                    put("receipt", s.receiptNumber)
                    put("date", Instant.ofEpochMilli(s.dateEpochMillis).toString())
                    put("location", s.locationCode)
                    put("item", chk.displayItemName)
                    put("qty", s.qty)
                    put("price", s.priceUsed)
                    put("discount", chk.discount)
                    put("total", chk.total)
                    put("method", s.paymentMethod.name)
                    put("paid", chk.paid)
                    put("customer", s.customerId?.let { snap.partyById(it)?.name } ?: "Cash")
                }
            )
        }
        root.put("sales", salesArr)

        val debtsArr = JSONArray()
        snap.debtRows.forEach { d ->
            debtsArr.put(
                JSONObject().apply {
                    put("name", d.party.name)
                    put("type", d.party.type.name)
                    put("remaining", d.remaining)
                }
            )
        }
        root.put("debts", debtsArr)

        return root.toString(2)
    }

    suspend fun deleteSale(id: Long) = db.saleDao().softDelete(id)
    suspend fun deleteExpense(id: Long) = db.expenseDao().softDelete(id)
    suspend fun deleteTransfer(id: Long) = db.transferDao().softDelete(id)
    suspend fun deletePurchase(id: Long) = db.purchaseDao().softDelete(id)
    suspend fun deleteMaterial(id: Long) = db.materialDao().softDelete(id)
    suspend fun deleteSewing(id: Long) = db.sewingDao().softDelete(id)
    suspend fun deleteProduction(id: Long) = db.productionDao().softDelete(id)
    suspend fun deleteWorkerPay(id: Long) = db.workerPayDao().softDelete(id)
    suspend fun deleteDebtPayment(id: Long) = db.debtPaymentDao().softDelete(id)

    suspend fun updateRecord(r: Any) {
        when (r) {
            is PartyEntity -> saveParty(r)
            is SaleEntity -> db.saleDao().update(r)
            is MaterialPurchaseEntity -> db.materialDao().update(r)
            is ProductPurchaseEntity -> db.purchaseDao().update(r)
            is SewingEntity -> db.sewingDao().update(r)
            is ProductionEntity -> db.productionDao().update(r)
            is TransferEntity -> db.transferDao().update(r)
            is DebtPaymentEntity -> db.debtPaymentDao().update(r)
            is ExpenseEntity -> db.expenseDao().update(r)
            is WorkerPayEntity -> db.workerPayDao().update(r)
        }
    }

    // Full backup: every row of every table, so it can be restored
    private fun tables(): List<String> {
        val c = db.openHelper.writableDatabase.query(
            "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' AND name NOT LIKE 'room_%' AND name != 'android_metadata'"
        )
        return c.use { buildList { while (it.moveToNext()) add(it.getString(0)) } }
    }

    suspend fun fullBackup(): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        db.runInTransaction {
            tables().forEach { t ->
                val rows = JSONArray()
                db.openHelper.writableDatabase.query("SELECT * FROM `$t`").use { c ->
                    while (c.moveToNext()) {
                        val o = JSONObject()
                        for (i in 0 until c.columnCount) {
                            o.put(c.getColumnName(i), when (c.getType(i)) {
                                Cursor.FIELD_TYPE_NULL -> JSONObject.NULL
                                Cursor.FIELD_TYPE_INTEGER -> c.getLong(i)
                                Cursor.FIELD_TYPE_FLOAT -> c.getDouble(i)
                                else -> c.getString(i)
                            })
                        }
                        rows.put(o)
                    }
                }
                root.put(t, rows)
            }
        }
        root.toString()
    }

    // All or nothing: any error rolls back and keeps the current data
    suspend fun restore(json: String) = withContext(Dispatchers.IO) {
        val root = JSONObject(json)
        db.runInTransaction {
            val sql = db.openHelper.writableDatabase
            val names = tables()
            require(names.all { root.has(it) }) { "Not a full backup file" }
            names.forEach { t ->
                sql.execSQL("DELETE FROM `$t`")
                val rows = root.getJSONArray(t)
                for (i in 0 until rows.length()) {
                    val o = rows.getJSONObject(i)
                    val v = ContentValues()
                    o.keys().forEach { k ->
                        when (val x = o.get(k)) {
                            JSONObject.NULL -> v.putNull(k)
                            is Int -> v.put(k, x)
                            is Long -> v.put(k, x)
                            is Number -> v.put(k, x.toDouble())
                            else -> v.put(k, x.toString())
                        }
                    }
                    sql.insert(t, SQLiteDatabase.CONFLICT_REPLACE, v)
                }
            }
        }
    }
}

package com.homegoods.tracker.data.repository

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
                    makeWorker("Owner", UserRole.OWNER, null, 0.0, 0.0, "1234"),
                    makeWorker("Shop 1 worker", UserRole.SHOP, LocationCodes.SHOP_1, 0.0, 4000.0, "2222"),
                    makeWorker("Shop 2 worker", UserRole.SHOP, LocationCodes.SHOP_2, 0.0, 4000.0, "3333"),
                    makeWorker("Storage worker 1", UserRole.STORAGE, LocationCodes.STORAGE, 3.0, 0.0, "4444"),
                    makeWorker("Storage worker 2", UserRole.STORAGE, LocationCodes.STORAGE, 3.0, 0.0, "5555"),
                    makeWorker("Sewing worker", UserRole.SEWING, LocationCodes.STORAGE, 5.0, 0.0, "6666")
                )
            )
        }
        if (db.productDao().getAll().isEmpty()) {
            db.productDao().insertAll(
                listOf(
                    ProductEntity(
                        name = "Cotton Pillow",
                        description = "Standard hand-filled cotton pillow",
                        category = "Pillow",
                        type = ProductType.MADE,
                        sellingPrice = 350.0,
                        lowStockLevel = 15.0,
                        shop1TargetQty = 20.0,
                        shop2TargetQty = 15.0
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
                        name = "Pillow (bought)",
                        description = "Ready-made supplier pillow",
                        category = "Pillow",
                        type = ProductType.BOUGHT,
                        sellingPrice = 250.0,
                        lowStockLevel = 10.0,
                        shop1TargetQty = 10.0,
                        shop2TargetQty = 10.0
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

        val pillow = products.firstOrNull { it.name == "Cotton Pillow" } ?: return
        val mattress = products.firstOrNull { it.name == "Mattress" } ?: return
        val floorCover = products.firstOrNull { it.name.contains("Floor cover") }
        val bedCover = products.firstOrNull { it.name == "Bed cover" }

        val sewingWorker = workers.firstOrNull { it.role == UserRole.SEWING } ?: workers.first()
        val storageWorker1 = workers.firstOrNull { it.role == UserRole.STORAGE } ?: workers.first()
        val shopWorker1 = workers.firstOrNull { it.role == UserRole.SHOP && it.assignedLocation == LocationCodes.SHOP_1 } ?: workers.first()
        val shopWorker2 = workers.firstOrNull { it.role == UserRole.SHOP && it.assignedLocation == LocationCodes.SHOP_2 } ?: shopWorker1

        val abebe = parties.firstOrNull { it.name == "Abebe" }
        val matSup = parties.firstOrNull { it.name == "Mattress supplier" }
        val clothSup = parties.firstOrNull { it.name == "Cloth supplier" }
        val cottonSup = parties.firstOrNull { it.name == "Cotton supplier" }

        db.materialDao().insert(
            MaterialPurchaseEntity(
                dateEpochMillis = daysAgo(5),
                materialKind = MaterialKind.CLOTH,
                description = "White cotton cloth roll 2m wide",
                qty = 100.0,
                totalCost = 5000.0,
                supplierId = clothSup?.id,
                paidNow = 5000.0,
                note = "Initial cloth roll"
            )
        )
        db.materialDao().insert(
            MaterialPurchaseEntity(
                dateEpochMillis = daysAgo(5),
                materialKind = MaterialKind.COTTON,
                description = "Clean grade A cotton",
                qty = 30.0,
                totalCost = 3000.0,
                supplierId = cottonSup?.id,
                paymentMethod = PaymentMethod.TELEBIRR,
                paidNow = 2000.0,
                note = "1000 Br on credit"
            )
        )

        db.sewingDao().insert(
            SewingEntity(
                dateEpochMillis = daysAgo(4),
                workerId = sewingWorker.id,
                clothGivenMeters = 20.0,
                coversReturned = 40.0,
                ratePerPieceUsed = sewingWorker.ratePerPiece.takeIf { it > 0 } ?: 5.0,
                note = "40 covers from 20 m"
            )
        )
        db.productionDao().insert(
            ProductionEntity(
                dateEpochMillis = daysAgo(3),
                workerId = storageWorker1.id,
                productId = pillow.id,
                coversGiven = 20.0,
                cottonGivenKg = 10.0,
                pillowsMade = 19.0,
                ratePerPieceUsed = storageWorker1.ratePerPiece.takeIf { it > 0 } ?: 3.0,
                note = "1 cover still with worker"
            )
        )

        db.purchaseDao().insert(
            ProductPurchaseEntity(
                dateEpochMillis = daysAgo(4),
                productId = mattress.id,
                itemDescription = "Single & double foam mattresses",
                qty = 6.0,
                totalCost = 18000.0,
                receivedAtLocationCode = LocationCodes.STORAGE,
                supplierId = matSup?.id,
                paymentMethod = PaymentMethod.BANK,
                paidNow = 13000.0,
                note = "5000 Br supplier credit"
            )
        )
        if (floorCover != null) {
            db.purchaseDao().insert(
                ProductPurchaseEntity(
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

        db.transferDao().insert(
            TransferEntity(
                dateEpochMillis = daysAgo(3),
                productId = pillow.id,
                itemDescription = "Standard white cotton",
                fromLocationCode = LocationCodes.STORAGE,
                toLocationCode = LocationCodes.SHOP_1,
                qty = 12.0,
                note = "Weekly refill"
            )
        )
        db.transferDao().insert(
            TransferEntity(
                dateEpochMillis = daysAgo(3),
                productId = mattress.id,
                itemDescription = "180cm & 150cm",
                fromLocationCode = LocationCodes.STORAGE,
                toLocationCode = LocationCodes.SHOP_1,
                qty = 2.0
            )
        )
        db.transferDao().insert(
            TransferEntity(
                dateEpochMillis = daysAgo(2),
                productId = pillow.id,
                fromLocationCode = LocationCodes.STORAGE,
                toLocationCode = LocationCodes.SHOP_2,
                qty = 5.0
            )
        )

        val snap = snapshot.first()
        val pillowCost = snap.costing.costPerFinishedPillow

        // Spread sales over recent days so the 7-day analytics chart looks alive immediately!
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
                recordedByWorkerId = shopWorker2.id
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
                productId = pillow.id,
                itemDescription = "Extra-firm cotton pillows",
                qty = 3.0,
                priceUsed = 350.0,
                unitCostSnapshot = pillowCost,
                paymentMethod = PaymentMethod.CBE_BIRR,
                paidAmount = 1050.0,
                recordedByWorkerId = shopWorker2.id
            )
        )
        db.saleDao().insert(
            SaleEntity(
                receiptNumber = generateReceiptNumber(4),
                dateEpochMillis = now,
                locationCode = LocationCodes.SHOP_1,
                productId = pillow.id,
                itemDescription = "White cotton pillow - medium",
                qty = 2.0,
                priceUsed = 350.0,
                unitCostSnapshot = pillowCost,
                customerId = abebe?.id,
                paymentMethod = PaymentMethod.CASH,
                paidAmount = 300.0,
                recordedByWorkerId = shopWorker1.id,
                note = "Credit sale example"
            )
        )
        db.saleDao().insert(
            SaleEntity(
                receiptNumber = generateReceiptNumber(5),
                dateEpochMillis = now,
                locationCode = LocationCodes.SHOP_1,
                productId = mattress.id,
                itemDescription = "Foam mattress 150x200 (ortho)",
                qty = 1.0,
                priceUsed = 4600.0,
                discountAmount = 100.0,
                unitCostSnapshot = 3000.0,
                paymentMethod = PaymentMethod.TELEBIRR,
                paidAmount = 4500.0,
                recordedByWorkerId = shopWorker1.id,
                note = "Telebirr transfer"
            )
        )
        // One-off custom described sale (not in catalog!)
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
                recordedByWorkerId = shopWorker2.id,
                note = "Custom described item"
            )
        )

        if (abebe != null) {
            db.debtPaymentDao().insert(
                DebtPaymentEntity(
                    dateEpochMillis = now,
                    partyId = abebe.id,
                    amount = 200.0,
                    paymentMethod = PaymentMethod.CASH,
                    locationCode = LocationCodes.SHOP_1,
                    note = "Customer paid part of what he owed"
                )
            )
        }
        db.expenseDao().insert(
            ExpenseEntity(
                dateEpochMillis = now,
                category = "Rent",
                locationCode = LocationCodes.SHOP_1,
                description = "Shop rent",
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
        db.adjustmentDao().insert(
            AdjustmentEntity(
                dateEpochMillis = now,
                locationCode = LocationCodes.SHOP_1,
                productId = pillow.id,
                itemDescription = "Torn seam on display",
                qtyChange = -1.0,
                reason = "Damaged cover"
            )
        )
    }

    private fun generateReceiptNumber(sequence: Int): String {
        val datePart = LocalDate.now().format(receiptDateFmt)
        return "HG-$datePart-${sequence.toString().padStart(3, '0')}"
    }

    /**
     * Resolves an existing party by name or creates a new one inline without leaving the form.
     */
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

    /**
     * Saves 1 or more line items under a single shared receipt number.
     * Supports both catalog items and free-text custom goods.
     */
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

            val unitCost = line.unitCostOverride?.takeIf { it >= 0 }
                ?: resolvedProductId?.let { id -> snap.stockRows.firstOrNull { it.product.id == id }?.costUsed }
                ?: 0.0

            val entity = SaleEntity(
                receiptNumber = receiptNo,
                dateEpochMillis = now,
                locationCode = locationCode,
                productId = resolvedProductId,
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
        db.purchaseDao().insert(
            ProductPurchaseEntity(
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
        description: String,
        qty: Double,
        totalCost: Double,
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
        db.materialDao().insert(
            MaterialPurchaseEntity(
                dateEpochMillis = System.currentTimeMillis(),
                materialKind = materialKind,
                description = description.trim(),
                qty = qty,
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
        clothGivenMeters: Double,
        coversReturned: Double,
        note: String
    ) {
        val worker = db.workerDao().getById(workerId) ?: error("Worker not found")
        db.sewingDao().insert(
            SewingEntity(
                dateEpochMillis = System.currentTimeMillis(),
                workerId = workerId,
                clothGivenMeters = clothGivenMeters,
                coversReturned = coversReturned,
                ratePerPieceUsed = worker.ratePerPiece,
                note = note.trim()
            )
        )
    }

    suspend fun recordProduction(
        workerId: Long,
        productId: Long,
        coversGiven: Double,
        cottonGivenKg: Double,
        pillowsMade: Double,
        note: String
    ) {
        val worker = db.workerDao().getById(workerId) ?: error("Worker not found")
        db.productionDao().insert(
            ProductionEntity(
                dateEpochMillis = System.currentTimeMillis(),
                workerId = workerId,
                productId = productId,
                coversGiven = coversGiven,
                cottonGivenKg = cottonGivenKg,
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
                note = note.trim()
            )
        )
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
            appendLine("Receipt,Date,Location,Item,Qty,Price,Discount,Total,UnitCost,Profit,PaymentMethod,Paid,Owed,Customer,Note")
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
                    put("costUsed", row.costUsed)
                    put("storageStock", row.storageNow)
                    put("shop1Stock", row.shop1Now)
                    put("shop2Stock", row.shop2Now)
                }
            )
        }
        root.put("products", productsArr)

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
}

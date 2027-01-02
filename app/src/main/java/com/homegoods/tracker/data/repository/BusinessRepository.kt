package com.homegoods.tracker.data.repository

import com.homegoods.tracker.data.local.AppDatabase
import com.homegoods.tracker.data.local.PinHasher
import com.homegoods.tracker.data.local.entity.*
import com.homegoods.tracker.data.local.migration.BackupManager
import com.homegoods.tracker.data.local.migration.BackupPreview
import com.homegoods.tracker.data.local.migration.V3Conversion
import androidx.room.withTransaction
import com.homegoods.tracker.domain.BusinessEngine
import com.homegoods.tracker.domain.BusinessSnapshot
import com.homegoods.tracker.domain.CostingEngine
import com.homegoods.tracker.domain.LocationCodes
import com.homegoods.tracker.domain.RecalculationEngine
import com.homegoods.tracker.domain.RecalculationImpact
import com.homegoods.tracker.domain.Units
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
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

/**
 * Legacy v3 starter item that has zero referencing transactions.
 * Never deleted automatically — surfaced so the owner can choose what to keep or delete.
 */
data class UnusedStarterItem(
    val kind: String, // "WORKER" | "PRODUCT" | "PARTY"
    val id: Long,
    val name: String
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
            combine(
                db.adjustmentDao().observeAll(),
                db.debtPaymentDao().observeAll(),
                db.expenseDao().observeAll(),
                db.workerPayDao().observeAll(),
                db.dailyCashClosingDao().observeAll()
            ) { adjustments, debtPayments, expenses, workerPays, closings ->
                LedgerBundle(adjustments, debtPayments, expenses, workerPays, closings)
            },
            db.drawerEventDao().observeAll()
        ) { ledger, drawerEvents ->
            ledger.copy(drawerEvents = drawerEvents)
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
            dailyClosings = ledger.closings,
            drawerEvents = ledger.drawerEvents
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
        val closings: List<DailyCashClosingEntity>,
        val drawerEvents: List<DrawerEventEntity> = emptyList()
    )

    suspend fun getOwnerProfile(): WorkerEntity? {
        ensureSeeded()
        val active = db.workerDao().getActive()
        return active.firstOrNull { it.role == UserRole.OWNER } ?: active.firstOrNull()
    }

    /**
     * Clean first-run setup: keeps only the singleton settings row and the Owner record.
     * No fake workers, products, prices, customers, or suppliers are seeded.
     * Existing data from older versions is never deleted.
     */
    suspend fun ensureSeeded() {
        if (db.settingsDao().getSettings() == null) {
            db.settingsDao().upsert(AppSettingsEntity())
        }
        val active = db.workerDao().getActive()
        if (active.none { it.role == UserRole.OWNER }) {
            db.workerDao().insert(
                WorkerEntity(
                    name = "Owner",
                    role = UserRole.OWNER,
                    workerKind = V3Conversion.WORKER_KIND_OWNER,
                    assignedLocation = LocationCodes.SHOP_2,
                    ratePerPieceSantim = 0L,
                    baseMonthlySalarySantim = 0L,
                    pinHash = "",
                    pinSalt = ""
                )
            )
        }
    }

    /**
     * Lists legacy v3 starter rows that are not referenced by any transaction so the owner
     * can review and decide whether to keep or remove them. Deletes nothing.
     */
    suspend fun findUnusedStarterItems(): List<UnusedStarterItem> = withContext(Dispatchers.IO) {
        val workers = db.workerDao().getAll()
        val products = db.productDao().getAll()
        val parties = db.partyDao().getAll()
        val sales = db.saleDao().getAll()
        val materials = db.materialDao().getAll()
        val purchases = db.purchaseDao().getAll()
        val sewing = db.sewingDao().getAll()
        val production = db.productionDao().getAll()
        val transfers = db.transferDao().getAll()
        val adjustments = db.adjustmentDao().getAll()
        val debtPayments = db.debtPaymentDao().getAll()
        val workerPays = db.workerPayDao().getAll()
        val closings = db.dailyCashClosingDao().getAll()

        val usedWorkerIds = buildSet {
            addAll(sewing.map { it.workerId })
            addAll(production.map { it.workerId })
            addAll(workerPays.map { it.workerId })
            addAll(closings.map { it.closedByWorkerId })
            addAll(sales.mapNotNull { it.recordedByWorkerId })
            addAll(transfers.mapNotNull { it.recordedByWorkerId })
            addAll(adjustments.mapNotNull { it.recordedByWorkerId })
            addAll(debtPayments.mapNotNull { it.recordedByWorkerId })
        }
        val usedProductIds = buildSet {
            addAll(sales.mapNotNull { it.productId })
            addAll(purchases.mapNotNull { it.productId })
            addAll(sewing.mapNotNull { it.productId })
            addAll(production.map { it.productId })
            addAll(transfers.mapNotNull { it.productId })
            addAll(adjustments.mapNotNull { it.productId })
        }
        val usedPartyIds = buildSet {
            addAll(sales.mapNotNull { it.customerId })
            addAll(materials.mapNotNull { it.supplierId })
            addAll(purchases.mapNotNull { it.supplierId })
            addAll(debtPayments.map { it.partyId })
        }

        buildList {
            workers.filter { it.name in LEGACY_STARTER_WORKERS && it.id !in usedWorkerIds }
                .forEach { add(UnusedStarterItem("WORKER", it.id, it.name)) }
            products.filter { it.name in LEGACY_STARTER_PRODUCTS && it.id !in usedProductIds }
                .forEach { add(UnusedStarterItem("PRODUCT", it.id, it.name)) }
            parties.filter { it.name in LEGACY_STARTER_PARTIES && it.id !in usedPartyIds }
                .forEach { add(UnusedStarterItem("PARTY", it.id, it.name)) }
        }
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
        sellingPriceSantim: Long,
        manualCostSantim: Long? = null
    ): Long {
        val trimmed = name.trim()
        val existing = db.productDao().getAll().firstOrNull { it.name.equals(trimmed, ignoreCase = true) }
        if (existing != null) return existing.id
        return db.productDao().insert(
            ProductEntity(
                name = trimmed,
                category = category.ifBlank { "Other" },
                type = ProductType.BOUGHT,
                sellingPriceSantim = sellingPriceSantim.coerceAtLeast(0L),
                manualCostSantim = manualCostSantim?.takeIf { it > 0L }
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
        note: String,
        businessDate: String = LocalDate.now().toString()
    ): Pair<String, List<SaleEntity>> {
        val snap = snapshot.first()
        val finalCustomerId = when {
            customerId != null -> customerId
            !newCustomerName.isNullOrBlank() -> resolveOrCreateParty(newCustomerName, PartyType.CUSTOMER)
            else -> null
        }

        val receiptNo = generateReceiptNumber(db.saleDao().count() + 1)
        val now = System.currentTimeMillis()
        val businessMillis = Units.isoDateToEpochMillis(businessDate)
        val grandTotal = lines.sumOf { (it.qty * it.unitPrice - it.lineDiscount).coerceAtLeast(0.0) }
        var remainingToAllocate = if (finalCustomerId == null) grandTotal else totalPaidNow.coerceIn(0.0, grandTotal)

        val saved = lines.map { line ->
            val resolvedProductId = when {
                line.existingProductId != null -> line.existingProductId
                line.saveToCatalog && line.itemDescription.isNotBlank() -> resolveOrCreateProduct(
                    name = line.itemDescription,
                    category = line.category,
                    sellingPriceSantim = Units.birrToSantim(line.unitPrice),
                    manualCostSantim = line.unitCostOverride?.let { Units.birrToSantim(it) }
                )
                else -> null
            }
            val lineNet = (line.qty * line.unitPrice - line.lineDiscount).coerceAtLeast(0.0)
            val allocatedPaid = remainingToAllocate.coerceAtMost(lineNet)
            remainingToAllocate = (remainingToAllocate - allocatedPaid).coerceAtLeast(0.0)

            val batchUnitCost = line.purchaseBatchId?.let { id ->
                snap.costing.productPurchaseBatches.firstOrNull { it.purchase.id == id }?.unitCost
            }
            val resolvedCostBirr: Double? = line.unitCostOverride?.takeIf { it > 0.0 }
                ?: batchUnitCost?.takeIf { it > 0.0 }
                ?: resolvedProductId?.let { id -> snap.stockRows.firstOrNull { it.product.id == id }?.costUsed?.takeIf { it > 0.0 } }

            val hasStock = if (resolvedProductId != null) {
                RecalculationEngine.hasStockOnDate(
                    productId = resolvedProductId,
                    businessDate = businessDate,
                    qtyNeeded = line.qty,
                    purchases = snap.purchases,
                    productionLogs = snap.productionLogs,
                    sales = snap.sales,
                    adjustments = snap.adjustments
                )
            } else true

            val costSantim = resolvedCostBirr?.let { Units.birrToSantim(it) }
            val costStatus = when {
                costSantim == null -> V3Conversion.COST_STATUS_UNKNOWN
                resolvedProductId != null && !hasStock -> V3Conversion.COST_STATUS_ESTIMATED
                else -> V3Conversion.COST_STATUS_SAVED
            }
            val priceSantim = Units.birrToSantim(line.unitPrice)
            val maxDiscount = (line.qty * line.unitPrice).coerceAtLeast(0.0)
            val discountSantim = Units.birrToSantim(line.lineDiscount.coerceIn(0.0, maxDiscount))

            val entity = SaleEntity(
                receiptNumber = receiptNo,
                dateEpochMillis = businessMillis,
                businessDate = businessDate,
                createdAt = now,
                locationCode = locationCode,
                productId = resolvedProductId,
                purchaseBatchId = line.purchaseBatchId,
                itemDescription = line.itemDescription.trim(),
                qty = line.qty,
                customPriceSantim = priceSantim,
                priceUsedSantim = priceSantim,
                discountAmountSantim = discountSantim,
                unitCostSnapshotSantim = costSantim,
                costStatus = costStatus,
                customerId = finalCustomerId,
                paymentMethod = paymentMethod,
                paidAmountSantim = Units.birrToSantim(allocatedPaid),
                drawerLocationCode = locationCode,
                recordedByWorkerId = recordedByWorkerId,
                note = note.trim()
            )
            val id = db.saleDao().insert(entity)
            entity.copy(id = id)
        }
        rebuildBatchAllocations()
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
        note: String,
        businessDate: String = LocalDate.now().toString(),
        transportFee: Double = 0.0,
        loadingFee: Double = 0.0,
        otherFee: Double = 0.0,
        paidFromDrawer: String? = null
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
                sellingPriceSantim = 0L
            )
            else -> null
        }
        val existingCount = db.purchaseDao().getAll().size
        val finalBatch = batchNumber.trim().ifBlank { BusinessEngine.generateBatchCode("PRD", existingCount) }
        val costSantim = Units.birrToSantim(totalCost)
        val landedSantim = costSantim + Units.birrToSantim(transportFee) + Units.birrToSantim(loadingFee) + Units.birrToSantim(otherFee)
        val now = System.currentTimeMillis()
        db.purchaseDao().insert(
            ProductPurchaseEntity(
                batchNumber = finalBatch,
                category = category.ifBlank { "Other" },
                dateEpochMillis = Units.isoDateToEpochMillis(businessDate),
                businessDate = businessDate,
                createdAt = now,
                productId = finalProductId,
                itemDescription = itemDescription.trim(),
                qty = qty,
                totalCostSantim = costSantim,
                transportFeeSantim = Units.birrToSantim(transportFee),
                loadingFeeSantim = Units.birrToSantim(loadingFee),
                otherFeeSantim = Units.birrToSantim(otherFee),
                receivedAtLocationCode = receivedAtLocationCode.ifBlank { LocationCodes.STORAGE },
                supplierId = finalSupplierId,
                paymentMethod = paymentMethod,
                paidNowSantim = Units.birrToSantim(paidNow).coerceIn(0L, landedSantim),
                paidFromDrawer = paidFromDrawer,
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
        note: String,
        businessDate: String = LocalDate.now().toString(),
        transportFee: Double = 0.0,
        loadingFee: Double = 0.0,
        otherFee: Double = 0.0,
        paidFromDrawer: String? = null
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
        val conv = V3Conversion.convertMaterialQty(qty, purchaseUnit, metersPerKg, totalMetersEstimate)
        val costSantim = Units.birrToSantim(totalCost)
        val landedSantim = costSantim + Units.birrToSantim(transportFee) + Units.birrToSantim(loadingFee) + Units.birrToSantim(otherFee)
        val now = System.currentTimeMillis()
        db.materialDao().insert(
            MaterialPurchaseEntity(
                batchNumber = finalBatch,
                dateEpochMillis = Units.isoDateToEpochMillis(businessDate),
                businessDate = businessDate,
                createdAt = now,
                materialKind = normKind,
                description = description.trim(),
                qtyGrams = conv.qtyGrams,
                qtyMm = conv.qtyMm,
                purchaseUnit = purchaseUnit.ifBlank { "kg" },
                mmPerKg = conv.mmPerKg,
                totalMmEstimate = conv.totalMmEstimate,
                totalCostSantim = costSantim,
                transportFeeSantim = Units.birrToSantim(transportFee),
                loadingFeeSantim = Units.birrToSantim(loadingFee),
                otherFeeSantim = Units.birrToSantim(otherFee),
                supplierId = finalSupplierId,
                paymentMethod = paymentMethod,
                paidNowSantim = Units.birrToSantim(paidNow).coerceIn(0L, landedSantim),
                paidFromDrawer = paidFromDrawer,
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
        note: String,
        businessDate: String = LocalDate.now().toString()
    ) {
        val worker = db.workerDao().getById(workerId) ?: error("Worker not found")
        val now = System.currentTimeMillis()
        db.sewingDao().insert(
            SewingEntity(
                dateEpochMillis = Units.isoDateToEpochMillis(businessDate),
                businessDate = businessDate,
                createdAt = now,
                workerId = workerId,
                clothKind = clothKind.normalized,
                clothBatchId = clothBatchId,
                productId = productId,
                coverDescription = coverDescription.trim(),
                clothGivenMm = Units.metersToMm(clothGivenMeters),
                clothKgUsedGrams = clothKgUsed?.takeIf { it > 0.0 }?.let { Units.kgToGrams(it) },
                coversReturned = coversReturned,
                ratePerPieceUsedSantim = worker.ratePerPieceSantim,
                status = if (coversReturned > 0.0) V3Conversion.WORK_STATUS_RECEIVED else V3Conversion.WORK_STATUS_GIVEN,
                receivedDate = if (coversReturned > 0.0) businessDate else null,
                note = note.trim()
            )
        )
        rebuildBatchAllocations()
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
        note: String,
        businessDate: String = LocalDate.now().toString()
    ) {
        val worker = db.workerDao().getById(workerId) ?: error("Worker not found")
        val product = db.productDao().getById(productId)
        val versions = db.recipeVersionDao().forProduct(productId)
        val activeRecipe = CostingEngine.resolveRecipeForDate(versions, productId, businessDate)
        val stdGramsPerUnit = activeRecipe?.cottonGramsPerUnit?.takeIf { it > 0L }
            ?: product?.cottonGramsPerUnit?.takeIf { it > 0L }
            ?: 0L
        val expectedGrams = if (stdGramsPerUnit > 0L) Units.roundHalfAwayFromZero(pillowsMade * stdGramsPerUnit) else 0L
        val now = System.currentTimeMillis()
        db.productionDao().insert(
            ProductionEntity(
                dateEpochMillis = Units.isoDateToEpochMillis(businessDate),
                businessDate = businessDate,
                createdAt = now,
                workerId = workerId,
                productId = productId,
                itemDescription = itemDescription.trim(),
                cottonBatchId = cottonBatchId,
                clothBatchId = clothBatchId,
                coversGiven = coversGiven,
                cottonGivenGrams = Units.kgToGrams(cottonGivenKg),
                standardCottonGramsPerUnit = stdGramsPerUnit,
                expectedCottonGrams = expectedGrams,
                pillowsMade = pillowsMade,
                ratePerPieceUsedSantim = worker.ratePerPieceSantim,
                status = if (pillowsMade > 0.0) V3Conversion.WORK_STATUS_RECEIVED else V3Conversion.WORK_STATUS_GIVEN,
                receivedDate = if (pillowsMade > 0.0) businessDate else null,
                note = note.trim()
            )
        )
        rebuildBatchAllocations()
    }

    suspend fun recordTransfer(
        productId: Long?,
        itemDescription: String,
        fromLocationCode: String,
        toLocationCode: String,
        qty: Double,
        recordedByWorkerId: Long?,
        note: String,
        businessDate: String = LocalDate.now().toString()
    ) {
        val now = System.currentTimeMillis()
        db.transferDao().insert(
            TransferEntity(
                dateEpochMillis = Units.isoDateToEpochMillis(businessDate),
                businessDate = businessDate,
                createdAt = now,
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
        recordedByWorkerId: Long?,
        businessDate: String = LocalDate.now().toString()
    ) {
        val now = System.currentTimeMillis()
        db.adjustmentDao().insert(
            AdjustmentEntity(
                dateEpochMillis = Units.isoDateToEpochMillis(businessDate),
                businessDate = businessDate,
                createdAt = now,
                locationCode = locationCode,
                productId = productId,
                itemDescription = itemDescription.trim(),
                qtyChange = qtyChange,
                kind = V3Conversion.adjustmentKindForReason(reason),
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
        recordedByWorkerId: Long?,
        businessDate: String = LocalDate.now().toString(),
        paidFromDrawer: String? = locationCode
    ) {
        val now = System.currentTimeMillis()
        db.debtPaymentDao().insert(
            DebtPaymentEntity(
                dateEpochMillis = Units.isoDateToEpochMillis(businessDate),
                businessDate = businessDate,
                createdAt = now,
                partyId = partyId,
                amountSantim = Units.birrToSantim(amount),
                paymentMethod = paymentMethod,
                locationCode = locationCode,
                paidFromDrawer = paidFromDrawer,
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
        paidTo: String,
        businessDate: String = LocalDate.now().toString(),
        paidFromDrawer: String? = locationCode
    ) {
        val now = System.currentTimeMillis()
        db.expenseDao().insert(
            ExpenseEntity(
                dateEpochMillis = Units.isoDateToEpochMillis(businessDate),
                businessDate = businessDate,
                createdAt = now,
                category = category,
                locationCode = locationCode,
                paidFromDrawer = paidFromDrawer,
                description = description.trim(),
                amountSantim = Units.birrToSantim(amount),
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
        note: String,
        businessDate: String = LocalDate.now().toString(),
        paidFromDrawer: String? = null
    ) {
        val settings = db.settingsDao().getSettings() ?: AppSettingsEntity()
        val worker = db.workerDao().getById(workerId) ?: error("Worker not found")
        val usedStandard = customAmount == null
        val amountSantim = customAmount?.let { Units.birrToSantim(it) } ?: when (payType) {
            WorkerPayType.DAILY_EXTRA -> settings.dailyExtraSantim
            WorkerPayType.MONTHLY_EXTRA -> settings.monthlyExtraSantim
            WorkerPayType.SALARY -> worker.baseMonthlySalarySantim
            else -> 0L
        }
        val now = System.currentTimeMillis()
        db.workerPayDao().insert(
            WorkerPayEntity(
                dateEpochMillis = Units.isoDateToEpochMillis(businessDate),
                businessDate = businessDate,
                createdAt = now,
                workerId = workerId,
                payType = payType,
                amountPaidSantim = amountSantim,
                usedStandardAmount = usedStandard,
                paymentMethod = paymentMethod,
                paidFromDrawer = paidFromDrawer,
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
        note: String,
        businessDate: String = LocalDate.now().toString()
    ) {
        val expectedSantim = Units.birrToSantim(expectedCash)
        val countedSantim = Units.birrToSantim(countedCash)
        val now = System.currentTimeMillis()
        db.dailyCashClosingDao().insert(
            DailyCashClosingEntity(
                dateEpochMillis = Units.isoDateToEpochMillis(businessDate),
                businessDate = businessDate,
                createdAt = now,
                locationCode = locationCode,
                closedByWorkerId = closedByWorkerId,
                expectedCashSantim = expectedSantim,
                digitalReceivedSantim = Units.birrToSantim(digitalReceived),
                countedCashSantim = countedSantim,
                handedToOwnerSantim = if (handedOverToOwner) countedSantim else 0L,
                varianceSantim = countedSantim - expectedSantim,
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
        val hash = PinHasher.hash(newPin, salt)
        db.workerDao().update(
            worker.copy(
                pinHash = hash,
                pinSalt = salt,
                updatedAt = System.currentTimeMillis(),
                isSynced = false
            )
        )
        if (worker.role == UserRole.OWNER) {
            val s = db.settingsDao().getSettings() ?: AppSettingsEntity()
            db.settingsDao().upsert(s.copy(ownerPinHash = hash, ownerPinSalt = salt, updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun saveSettings(settings: AppSettingsEntity) {
        db.settingsDao().upsert(settings.copy(id = 1, updatedAt = System.currentTimeMillis()))
    }

    suspend fun markBackupCompleted() {
        val s = db.settingsDao().getSettings() ?: AppSettingsEntity()
        db.settingsDao().upsert(s.copy(lastBackupAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis()))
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
                        esc(s.businessDate),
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
        rebuildBatchAllocations()
    }

    suspend fun saveRecipeVersion(version: RecipeVersionEntity): Long = withContext(Dispatchers.IO) {
        if (version.id == 0L) db.recipeVersionDao().insert(version)
        else {
            db.recipeVersionDao().update(version)
            version.id
        }
    }

    /**
     * Computes FIFO `batch_allocations` and the exact impact on sales/profit without writing to DB.
     * Use this to show `"This changes N sales, profit X Br"` before the owner confirms.
     */
    suspend fun previewRecalculation(
        preserveSavedCosts: Boolean = true,
        correctedPurchaseBatchIds: Set<Long> = emptySet(),
        recalculateSavedSaleIds: Set<Long> = emptySet(),
        overrideRecord: Any? = null
    ): RecalculationImpact = withContext(Dispatchers.IO) {
        val products = db.productDao().getAll()
        val recipeVersions = products.flatMap { db.recipeVersionDao().forProduct(it.id) }
        val materials = db.materialDao().getAll().map { if (overrideRecord is MaterialPurchaseEntity && it.id == overrideRecord.id) overrideRecord else it }
        val purchases = db.purchaseDao().getAll().map { if (overrideRecord is ProductPurchaseEntity && it.id == overrideRecord.id) overrideRecord else it }
        val sewingLogs = db.sewingDao().getAll().map { if (overrideRecord is SewingEntity && it.id == overrideRecord.id) overrideRecord else it }
        val productionLogs = db.productionDao().getAll().map { if (overrideRecord is ProductionEntity && it.id == overrideRecord.id) overrideRecord else it }
        val sales = db.saleDao().getAll().map { if (overrideRecord is SaleEntity && it.id == overrideRecord.id) overrideRecord else it }
        val adjustments = db.adjustmentDao().getAll().map { if (overrideRecord is AdjustmentEntity && it.id == overrideRecord.id) overrideRecord else it }
        RecalculationEngine.recompute(
            materials = materials,
            purchases = purchases,
            sewingLogs = sewingLogs,
            productionLogs = productionLogs,
            sales = sales,
            products = products,
            recipeVersions = recipeVersions,
            adjustments = adjustments,
            preserveSavedCosts = preserveSavedCosts,
            correctedPurchaseBatchIds = correctedPurchaseBatchIds,
            recalculateSavedSaleIds = recalculateSavedSaleIds
        )
    }

    /**
     * Atomically replaces `batch_allocations` with the fresh FIFO pass and updates any
     * affected sales, logging a `RECALC` entry in `edit_history`.
     */
    suspend fun applyRecalculation(
        preserveSavedCosts: Boolean = true,
        correctedPurchaseBatchIds: Set<Long> = emptySet(),
        recalculateSavedSaleIds: Set<Long> = emptySet()
    ): RecalculationImpact = withContext(Dispatchers.IO) {
        val impact = previewRecalculation(
            preserveSavedCosts = preserveSavedCosts,
            correctedPurchaseBatchIds = correctedPurchaseBatchIds,
            recalculateSavedSaleIds = recalculateSavedSaleIds
        )
        val salesById = db.saleDao().getAll().associateBy { it.id }
        db.withTransaction {
            db.batchAllocationDao().clearAll()
            if (impact.allocations.isNotEmpty()) {
                db.batchAllocationDao().insertAll(impact.allocations)
            }
            for (change in impact.saleChanges) {
                val existing = salesById[change.saleId] ?: continue
                db.saleDao().update(
                    existing.copy(
                        unitCostSnapshotSantim = change.newUnitCostSantim,
                        costStatus = change.newCostStatus,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
            if (impact.affectedSalesCount > 0) {
                db.editHistoryDao().insert(
                    EditHistoryEntity(
                        tableName = "sales",
                        recordId = impact.saleChanges.first().saleId,
                        action = "RECALC",
                        summary = impact.summaryMessage()
                    )
                )
            }
        }
        impact
    }

    /**
     * Rebuilds the persisted `batch_allocations` table without altering protected migrated `SAVED` sale costs.
     */
    suspend fun rebuildBatchAllocations() = withContext(Dispatchers.IO) {
        val impact = previewRecalculation(preserveSavedCosts = true)
        db.withTransaction {
            db.batchAllocationDao().clearAll()
            if (impact.allocations.isNotEmpty()) {
                db.batchAllocationDao().insertAll(impact.allocations)
            }
        }
    }

    suspend fun fullBackup(): String = withContext(Dispatchers.IO) {
        BackupManager.exportFullBackupJson(db)
    }

    suspend fun inspectBackup(json: String): BackupPreview = withContext(Dispatchers.IO) {
        BackupManager.inspectBackup(json)
    }

    suspend fun restore(json: String): BackupPreview = withContext(Dispatchers.IO) {
        BackupManager.restoreFullBackup(db, json)
    }

    companion object {
        val LEGACY_STARTER_WORKERS = setOf(
            "Son (Shop 1)", "Shop 1 worker", "Pillow worker 1", "Pillow worker 2", "Sewing worker"
        )
        val LEGACY_STARTER_PRODUCTS = setOf(
            "White Abujedi Pillow", "Color Cherke Pillow", "Mattress", "Floor cover (Mushema)", "Bed cover"
        )
        val LEGACY_STARTER_PARTIES = setOf(
            "Abebe", "Mattress supplier", "Cloth supplier", "Cotton supplier"
        )
    }
}

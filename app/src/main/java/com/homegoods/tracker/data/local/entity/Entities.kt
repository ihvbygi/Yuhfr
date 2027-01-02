package com.homegoods.tracker.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.homegoods.tracker.data.local.migration.V3Conversion
import com.homegoods.tracker.domain.Units
import java.util.UUID

/**
 * Legacy role enum kept for reading v3 worker rows and categorizing pay types.
 * Worker logins/accounts are removed from the UI — the owner is the sole user.
 */
enum class UserRole {
    OWNER,
    SHOP,
    STORAGE,
    SEWING
}

enum class ProductType {
    MADE,
    BOUGHT
}

enum class MaterialKind(
    val displayName: String,
    val shortName: String,
    val unit: String,
    val batchPrefix: String
) {
    CLOTH_WHITE("White Cherk (Abujedi)", "White Abujedi", "kg", "CLW"),
    CLOTH_COLOR("Color Cherke", "Color Cherke", "kg", "CLC"),
    COTTON("Cotton", "Cotton", "kg", "COT"),
    // Legacy alias kept only for safe deserialization of v1/v2/v3 data.
    CLOTH("Cloth (Abujedi)", "White Abujedi", "kg", "CLW");

    val isCloth: Boolean
        get() = this == CLOTH_WHITE || this == CLOTH_COLOR || this == CLOTH

    val normalized: MaterialKind
        get() = if (this == CLOTH) CLOTH_WHITE else this

    companion object {
        val activeKinds: List<MaterialKind> = listOf(CLOTH_WHITE, CLOTH_COLOR, COTTON)
        val clothKinds: List<MaterialKind> = listOf(CLOTH_WHITE, CLOTH_COLOR)
    }
}

enum class PartyType {
    CUSTOMER,
    SUPPLIER
}

enum class WorkerPayType(val displayName: String) {
    PIECE_PAY("Piece pay"),
    ADVANCE("Advance"),
    SALARY("Salary"),
    DAILY_EXTRA("Daily extra"),
    MONTHLY_EXTRA("Monthly extra")
}

enum class PaymentMethod(val displayName: String, val countsAsDrawerCash: Boolean) {
    CASH("Cash", true),
    TELEBIRR("Telebirr", false),
    CBE_BIRR("CBE Birr", false),
    BANK("Bank", false)
}

/**
 * Singleton app settings. Money in santim (Long), lengths in mm (Long).
 */
@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val businessName: String = "Home Goods Shop",
    val storageName: String = "Storage",
    val shop1Name: String = "Shop 1",
    val shop1ManagerName: String = "Son & Worker",
    val shop2Name: String = "Shop 2",
    val generalExpenseName: String = "General",
    val dailyExtraSantim: Long = 0L,
    val monthlyExtraSantim: Long = 0L,
    val currencySymbol: String = "Br",
    val businessPhone: String = "",
    val receiptFooter: String = "Thank you for shopping with us!",
    /** Optional owner PIN lock disabled by default. */
    val requirePinLock: Boolean = false,
    val ownerPinHash: String? = null,
    val ownerPinSalt: String? = null,
    /** Cloth conversion defaults (mm per kg; 4000 = 4.0 m/kg). */
    val whiteClothMmPerKg: Long = 4_000L,
    val colorClothMmPerKg: Long = 3_500L,
    val defaultMmPerCover: Long = 500L,
    val themeMode: String = "LIGHT",
    val onboardingCompleted: Boolean = false,
    val lastBackupAt: Long? = null,
    val autoBackupFolderUri: String? = null,
    val syncEnabled: Boolean = false,
    val lastSyncedAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val dailyExtraBirr: Double get() = Units.santimToBirr(dailyExtraSantim)
    val monthlyExtraBirr: Double get() = Units.santimToBirr(monthlyExtraSantim)
    val whiteClothMetersPerKg: Double get() = Units.mmToMeters(whiteClothMmPerKg)
    val colorClothMetersPerKg: Double get() = Units.mmToMeters(colorClothMmPerKg)
    val defaultMetersPerCover: Double get() = Units.mmToMeters(defaultMmPerCover)

    fun metersPerKgFor(kind: MaterialKind): Double = when (kind.normalized) {
        MaterialKind.CLOTH_COLOR -> colorClothMetersPerKg.coerceAtLeast(0.1)
        else -> whiteClothMetersPerKg.coerceAtLeast(0.1)
    }

    fun mmPerKgFor(kind: MaterialKind): Long = when (kind.normalized) {
        MaterialKind.CLOTH_COLOR -> colorClothMmPerKg.coerceAtLeast(100L)
        else -> whiteClothMmPerKg.coerceAtLeast(100L)
    }
}

/**
 * Staff & payroll records (no logins/accounts in UI; owner is the only user).
 * Money in santim (Long). Salary spreads daily from [startDate] when set.
 */
@Entity(tableName = "workers", indices = [Index(value = ["name"], unique = true)])
data class WorkerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val name: String,
    val role: UserRole,
    val workerKind: String = V3Conversion.workerKindForRole(role.name),
    val assignedLocation: String? = null,
    val ratePerPieceSantim: Long = 0L,
    val baseMonthlySalarySantim: Long = 0L,
    /** Gregorian start date (yyyy-MM-dd) used to spread monthly salary by day. */
    val startDate: String? = null,
    /** Preserved from v3 migrations only; new workers do not use manual monthsWorked. */
    val legacyMonthsWorked: Double = 0.0,
    val pinHash: String = "",
    val pinSalt: String = "",
    val isActive: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
) {
    val ratePerPiece: Double get() = Units.santimToBirr(ratePerPieceSantim)
    val baseMonthlySalary: Double get() = Units.santimToBirr(baseMonthlySalarySantim)
    val monthsWorked: Double get() = legacyMonthsWorked
}

/**
 * Product catalog & current pillow recipe defaults.
 * Historical recipe changes are tracked in [RecipeVersionEntity].
 */
@Entity(tableName = "products", indices = [Index(value = ["name"], unique = true)])
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val category: String,
    val type: ProductType,
    val sellingPriceSantim: Long = 0L,
    val manualCostSantim: Long? = null,
    val lowStockLevel: Double? = null,
    val shop1TargetQty: Double? = null,
    val shop2TargetQty: Double? = null,
    /** Fixed cotton weight per finished pillow in grams (e.g. 500 = 0.5 kg). */
    val cottonGramsPerUnit: Long? = null,
    val clothKind: MaterialKind? = null,
    /** Millimeters of cloth needed to sew 1 cover (e.g. 500 = 0.5 m). */
    val mmPerCover: Long? = null,
    val defaultSewingRateSantim: Long? = null,
    val defaultFillingRateSantim: Long? = null,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
) {
    val sellingPrice: Double get() = Units.santimToBirr(sellingPriceSantim)
    val manualCost: Double? get() = manualCostSantim?.let { Units.santimToBirr(it) }
    val cottonKgPerUnit: Double? get() = cottonGramsPerUnit?.let { Units.gramsToKg(it) }
    val metersPerCover: Double? get() = mmPerCover?.let { Units.mmToMeters(it) }
}

/**
 * Credit customers and suppliers.
 */
@Entity(tableName = "parties", indices = [Index(value = ["name"], unique = true)])
data class PartyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val name: String,
    val type: PartyType,
    val phone: String = "",
    val openingBalanceSantim: Long = 0L,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
) {
    val openingBalance: Double get() = Units.santimToBirr(openingBalanceSantim)
}

/**
 * Sales ledger.
 * [unitCostSnapshotSantim] is nullable so custom/missing costs stay UNKNOWN instead of 0.
 * [costStatus] is one of "SAVED", "ESTIMATED", "UNKNOWN".
 */
@Entity(tableName = "sales")
data class SaleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val receiptNumber: String,
    val dateEpochMillis: Long,
    val businessDate: String = Units.epochMillisToIsoDate(dateEpochMillis),
    val createdAt: Long = dateEpochMillis,
    val locationCode: String,
    val productId: Long? = null,
    val purchaseBatchId: Long? = null,
    val itemDescription: String = "",
    val qty: Double,
    val customPriceSantim: Long? = null,
    val priceUsedSantim: Long = 0L,
    val discountAmountSantim: Long = 0L,
    val unitCostSnapshotSantim: Long? = null,
    val costStatus: String = if (unitCostSnapshotSantim != null) V3Conversion.COST_STATUS_SAVED else V3Conversion.COST_STATUS_UNKNOWN,
    val customerId: Long? = null,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val paidAmountSantim: Long = 0L,
    val drawerLocationCode: String? = locationCode,
    val recordedByWorkerId: Long? = null,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
) {
    val customPrice: Double? get() = customPriceSantim?.let { Units.santimToBirr(it) }
    val priceUsed: Double get() = Units.santimToBirr(priceUsedSantim)
    val discountAmount: Double get() = Units.santimToBirr(discountAmountSantim)
    val unitCostSnapshot: Double get() = unitCostSnapshotSantim?.let { Units.santimToBirr(it) } ?: 0.0
    val paidAmount: Double get() = Units.santimToBirr(paidAmountSantim)
}

/**
 * Raw material purchases (cotton, White Abujedi, Color Cherke).
 * Landed cost = totalCostSantim + transportFeeSantim + loadingFeeSantim + otherFeeSantim.
 */
@Entity(tableName = "materials")
data class MaterialPurchaseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val batchNumber: String = "",
    val dateEpochMillis: Long,
    val businessDate: String = Units.epochMillisToIsoDate(dateEpochMillis),
    val createdAt: Long = dateEpochMillis,
    val materialKind: MaterialKind,
    val description: String = "",
    val qtyGrams: Long = 0L,
    /** Set only for legacy v3 cloth batches bought directly in meters. */
    val qtyMm: Long? = null,
    val purchaseUnit: String = "kg",
    val mmPerKg: Long? = null,
    val totalMmEstimate: Long? = null,
    val totalCostSantim: Long = 0L,
    val transportFeeSantim: Long = 0L,
    val loadingFeeSantim: Long = 0L,
    val otherFeeSantim: Long = 0L,
    val supplierId: Long? = null,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val paidNowSantim: Long = 0L,
    val paidFromDrawer: String? = null,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
) {
    val landedCostSantim: Long get() = totalCostSantim + transportFeeSantim + loadingFeeSantim + otherFeeSantim
    val qty: Double get() = V3Conversion.convertMaterialUnitToKg(qtyGrams, purchaseUnit, qtyMm)
    val metersPerKg: Double? get() = mmPerKg?.let { Units.mmToMeters(it) }
    val totalMetersEstimate: Double? get() = totalMmEstimate?.let { Units.mmToMeters(it) }
    val totalCost: Double get() = Units.santimToBirr(landedCostSantim)
    val paidNow: Double get() = Units.santimToBirr(paidNowSantim)
}

/**
 * Finished resale product purchases (lots).
 * Landed cost = totalCostSantim + transportFeeSantim + loadingFeeSantim + otherFeeSantim.
 */
@Entity(tableName = "purchases")
data class ProductPurchaseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val batchNumber: String = "",
    val category: String = "",
    val dateEpochMillis: Long,
    val businessDate: String = Units.epochMillisToIsoDate(dateEpochMillis),
    val createdAt: Long = dateEpochMillis,
    val productId: Long? = null,
    val itemDescription: String = "",
    val qty: Double,
    val totalCostSantim: Long = 0L,
    val transportFeeSantim: Long = 0L,
    val loadingFeeSantim: Long = 0L,
    val otherFeeSantim: Long = 0L,
    val receivedAtLocationCode: String = "STORAGE",
    val supplierId: Long? = null,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val paidNowSantim: Long = 0L,
    val paidFromDrawer: String? = null,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
) {
    val landedCostSantim: Long get() = totalCostSantim + transportFeeSantim + loadingFeeSantim + otherFeeSantim
    val totalCost: Double get() = Units.santimToBirr(landedCostSantim)
    val paidNow: Double get() = Units.santimToBirr(paidNowSantim)
}

/**
 * Sewing job: cloth (mm / grams) -> covers.
 * Supports two-step tracking via [status] ("GIVEN" while WIP, "RECEIVED" when covers return).
 */
@Entity(tableName = "sewing")
data class SewingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val dateEpochMillis: Long,
    val businessDate: String = Units.epochMillisToIsoDate(dateEpochMillis),
    val createdAt: Long = dateEpochMillis,
    val workerId: Long,
    val clothKind: MaterialKind = MaterialKind.CLOTH_WHITE,
    val clothBatchId: Long? = null,
    val productId: Long? = null,
    val coverDescription: String = "",
    val clothGivenMm: Long = 0L,
    val clothKgUsedGrams: Long? = null,
    val coversReturned: Double = 0.0,
    val badCoversQty: Double = 0.0,
    val ratePerPieceUsedSantim: Long = 0L,
    val status: String = V3Conversion.WORK_STATUS_RECEIVED,
    val receivedDate: String? = null,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
) {
    val clothGivenMeters: Double get() = Units.mmToMeters(clothGivenMm)
    val clothKgUsed: Double? get() = clothKgUsedGrams?.let { Units.gramsToKg(it) }
    val ratePerPieceUsed: Double get() = Units.santimToBirr(ratePerPieceUsedSantim)
}

/**
 * Pillow filling job: covers + cotton (grams) -> finished pillows.
 * Supports two-step tracking via [status] ("GIVEN" while WIP, "RECEIVED" when pillows return).
 */
@Entity(tableName = "production")
data class ProductionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val dateEpochMillis: Long,
    val businessDate: String = Units.epochMillisToIsoDate(dateEpochMillis),
    val createdAt: Long = dateEpochMillis,
    val workerId: Long,
    val productId: Long,
    val itemDescription: String = "",
    val cottonBatchId: Long? = null,
    val clothBatchId: Long? = null,
    val coversGiven: Double = 0.0,
    val cottonGivenGrams: Long = 0L,
    val standardCottonGramsPerUnit: Long = 0L,
    val expectedCottonGrams: Long = 0L,
    val pillowsMade: Double = 0.0,
    val badPillowsQty: Double = 0.0,
    val ratePerPieceUsedSantim: Long = 0L,
    val coverCostSnapshotSantim: Long? = null,
    val cottonCostSnapshotSantim: Long? = null,
    val status: String = V3Conversion.WORK_STATUS_RECEIVED,
    val receivedDate: String? = null,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
) {
    val cottonGivenKg: Double get() = Units.gramsToKg(cottonGivenGrams)
    val standardCottonKgPerUnit: Double get() = Units.gramsToKg(standardCottonGramsPerUnit)
    val expectedCottonKg: Double get() = Units.gramsToKg(expectedCottonGrams)
    val ratePerPieceUsed: Double get() = Units.santimToBirr(ratePerPieceUsedSantim)
}

/**
 * Stock moves between locations.
 */
@Entity(tableName = "transfers")
data class TransferEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val dateEpochMillis: Long,
    val businessDate: String = Units.epochMillisToIsoDate(dateEpochMillis),
    val createdAt: Long = dateEpochMillis,
    val productId: Long? = null,
    val itemDescription: String = "",
    val fromLocationCode: String,
    val toLocationCode: String,
    val qty: Double,
    val recordedByWorkerId: Long? = null,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
)

/**
 * Damaged / lost / stock count fixes.
 * [kind] is one of "DAMAGED", "LOST", "COUNT_FIX", "OTHER".
 */
@Entity(tableName = "adjustments")
data class AdjustmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val dateEpochMillis: Long,
    val businessDate: String = Units.epochMillisToIsoDate(dateEpochMillis),
    val createdAt: Long = dateEpochMillis,
    val locationCode: String,
    val productId: Long? = null,
    val itemDescription: String = "",
    val qtyChange: Double,
    val kind: String = V3Conversion.adjustmentKindForReason(reason),
    val unitCostSnapshotSantim: Long? = null,
    val reason: String,
    val recordedByWorkerId: Long? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
)

/**
 * Customer repayments, supplier payments, and written-off debts.
 */
@Entity(tableName = "debt_payments")
data class DebtPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val dateEpochMillis: Long,
    val businessDate: String = Units.epochMillisToIsoDate(dateEpochMillis),
    val createdAt: Long = dateEpochMillis,
    val partyId: Long,
    val amountSantim: Long = 0L,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val locationCode: String? = null,
    val paidFromDrawer: String? = locationCode,
    val isWriteOff: Boolean = false,
    val note: String = "",
    val recordedByWorkerId: Long? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
) {
    val amount: Double get() = Units.santimToBirr(amountSantim)
}

/**
 * Operating expenses.
 */
@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val dateEpochMillis: Long,
    val businessDate: String = Units.epochMillisToIsoDate(dateEpochMillis),
    val createdAt: Long = dateEpochMillis,
    val category: String,
    val locationCode: String,
    val paidFromDrawer: String? = locationCode,
    val description: String,
    val amountSantim: Long = 0L,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val paidTo: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
) {
    val amount: Double get() = Units.santimToBirr(amountSantim)
}

/**
 * Payments to workers.
 */
@Entity(tableName = "worker_pay")
data class WorkerPayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val dateEpochMillis: Long,
    val businessDate: String = Units.epochMillisToIsoDate(dateEpochMillis),
    val createdAt: Long = dateEpochMillis,
    val workerId: Long,
    val payType: WorkerPayType,
    val amountPaidSantim: Long = 0L,
    val usedStandardAmount: Boolean = false,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val paidFromDrawer: String? = null,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
) {
    val amountPaid: Double get() = Units.santimToBirr(amountPaidSantim)
}

/**
 * End-of-day cash drawer closing & Shop 1 handover reconciliation.
 */
@Entity(tableName = "daily_cash_closings")
data class DailyCashClosingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val dateEpochMillis: Long,
    val businessDate: String = Units.epochMillisToIsoDate(dateEpochMillis),
    val createdAt: Long = dateEpochMillis,
    val locationCode: String,
    val closedByWorkerId: Long,
    val openingCashSantim: Long = 0L,
    val expectedCashSantim: Long = 0L,
    val digitalReceivedSantim: Long = 0L,
    val countedCashSantim: Long = 0L,
    val handedToOwnerSantim: Long = 0L,
    val varianceSantim: Long = 0L,
    val gapReason: String = "",
    val handedOverToOwner: Boolean = false,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
) {
    val expectedCash: Double get() = Units.santimToBirr(expectedCashSantim)
    val digitalReceived: Double get() = Units.santimToBirr(digitalReceivedSantim)
    val countedCash: Double get() = Units.santimToBirr(countedCashSantim)
    val variance: Double get() = Units.santimToBirr(varianceSantim)
}

// =============================================================================
// NEW v4 TABLES
// =============================================================================

/**
 * FIFO batch traceability record: links each use (sewing, filling, sale, adjustment)
 * to the exact source purchase batch, quantity, and cost in santim.
 */
@Entity(
    tableName = "batch_allocations",
    indices = [
        Index(value = ["sourceType", "sourceBatchId"]),
        Index(value = ["targetType", "targetId"])
    ]
)
data class BatchAllocationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceType: String, // "MATERIAL" | "PRODUCT_PURCHASE"
    val sourceBatchId: Long,
    val targetType: String, // "SEWING" | "PRODUCTION" | "SALE" | "ADJUSTMENT"
    val targetId: Long,
    val qtyGrams: Long = 0L,
    val qtyMm: Long = 0L,
    val qtyUnits: Double = 0.0,
    val costSantim: Long = 0L,
    val businessDate: String,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Versioned pillow recipe: edits apply from [effectiveFromDate] so historical
 * production records keep their original cotton weight and cloth spec.
 */
@Entity(
    tableName = "recipe_versions",
    indices = [Index(value = ["productId", "effectiveFromDate"])]
)
data class RecipeVersionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: Long,
    val effectiveFromDate: String, // ISO yyyy-MM-dd
    val cottonGramsPerUnit: Long,
    val clothKind: MaterialKind = MaterialKind.CLOTH_WHITE,
    val mmPerCover: Long = 500L,
    val sellingPriceSantim: Long = 0L,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Two-step production event log: "ISSUE" (material given to worker = WIP)
 * and "RECEIVE" (covers or pillows returned).
 */
@Entity(
    tableName = "work_events",
    indices = [Index(value = ["jobType", "jobId"])]
)
data class WorkEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val jobType: String, // "SEWING" | "FILLING"
    val jobId: Long,
    val eventType: String, // "ISSUE" | "RECEIVE"
    val workerId: Long,
    val businessDate: String,
    val materialKind: MaterialKind? = null,
    val clothMm: Long = 0L,
    val clothGrams: Long = 0L,
    val cottonGrams: Long = 0L,
    val coversQty: Double = 0.0,
    val goodQty: Double = 0.0,
    val badQty: Double = 0.0,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

/**
 * Stock count & cash reconciliation session (especially for Shop 1 count & close).
 */
@Entity(tableName = "count_sessions")
data class CountSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessDate: String,
    val locationCode: String,
    val countedByNote: String = "",
    val expectedCashSantim: Long = 0L,
    val actualCashSantim: Long = 0L,
    val digitalReceivedSantim: Long = 0L,
    val gapSantim: Long = 0L,
    val gapReason: String = "", // "DISCOUNT" | "CREDIT" | "SHORTAGE" | "OVERAGE" | ""
    val status: String = "OPEN", // "OPEN" | "CLOSED"
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

/**
 * Line items within a [CountSessionEntity], calculating unrecorded sales from physical counts.
 */
@Entity(
    tableName = "count_session_lines",
    indices = [Index(value = ["sessionId"])]
)
data class CountSessionLineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val productId: Long? = null,
    val itemDescription: String = "",
    val lastCountQty: Double = 0.0,
    val receivedQty: Double = 0.0,
    val sentBackQty: Double = 0.0,
    val damagedQty: Double = 0.0,
    val recordedSalesQty: Double = 0.0,
    val countedQty: Double = 0.0,
    val unrecordedSalesQty: Double = 0.0,
    val unitPriceSantim: Long = 0L,
    val unitCostSantim: Long? = null,
    val note: String = ""
)

/**
 * Audit trail of edits, deletes, restores, and bulk recalculations.
 */
@Entity(
    tableName = "edit_history",
    indices = [Index(value = ["tableName", "recordId"])]
)
data class EditHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tableName: String,
    val recordId: Long,
    val action: String, // "CREATE" | "EDIT" | "DELETE" | "RESTORE" | "RECALC"
    val summary: String,
    val beforeJson: String = "",
    val afterJson: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Explicit cash drawer events (opening cash, cash handed to owner, deposits, withdrawals).
 */
@Entity(
    tableName = "drawer_events",
    indices = [Index(value = ["locationCode", "businessDate"])]
)
data class DrawerEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessDate: String,
    val locationCode: String,
    val eventType: String, // "OPENING_CASH" | "HANDED_TO_OWNER" | "DEPOSIT" | "WITHDRAWAL"
    val amountSantim: Long,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

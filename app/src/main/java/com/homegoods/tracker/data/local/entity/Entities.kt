package com.homegoods.tracker.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Role definitions. The app opens straight into OWNER mode by default (since the owner
 * manages Shop 2 and inputs Shop 1 + manufacturing records), while worker profiles remain
 * for payroll, sewing/filling tracking, and Shop 1 handover tracking.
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
    // Legacy alias kept only for safe deserialization of v1/v2 data.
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
 * Singleton app settings (maps to workbook `Settings` sheet + owner workflow preferences).
 */
@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val businessName: String = "Home Goods Shop",
    val storageName: String = "Storage",
    val shop1Name: String = "Shop 1",
    val shop1ManagerName: String = "Son & Worker",
    val shop2Name: String = "Shop 2 (Owner)",
    val generalExpenseName: String = "General",
    val dailyExtraBirr: Double = 50.0,
    val monthlyExtraBirr: Double = 500.0,
    val currencySymbol: String = "Br",
    val businessPhone: String = "",
    val receiptFooter: String = "Thank you for shopping with us!",
    /** Optional PIN lock disabled by default so the owner opens directly to work. */
    val requirePinLock: Boolean = false,
    /** Default cloth conversion: meters yielded per 1 kg of White Cherk (Abujedi). */
    val whiteClothMetersPerKg: Double = 4.0,
    /** Default cloth conversion: meters yielded per 1 kg of Color Cherke. */
    val colorClothMetersPerKg: Double = 3.5,
    /** Default meters required to sew 1 standard pillow cover. */
    val defaultMetersPerCover: Double = 0.5,
    val syncEnabled: Boolean = false,
    val lastSyncedAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun metersPerKgFor(kind: MaterialKind): Double = when (kind.normalized) {
        MaterialKind.CLOTH_COLOR -> colorClothMetersPerKg.coerceAtLeast(0.1)
        else -> whiteClothMetersPerKg.coerceAtLeast(0.1)
    }
}

/**
 * Staff & payroll profiles. No forced multi-user switching required — owner enters
 * sewing, filling, and Shop 1 records directly, while keeping exact pay balances per person.
 */
@Entity(tableName = "workers", indices = [Index(value = ["name"], unique = true)])
data class WorkerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val name: String,
    val role: UserRole,
    /** Assigned location code: "STORAGE", "SHOP_1", "SHOP_2", or null for Owner/Sewing. */
    val assignedLocation: String? = null,
    val ratePerPiece: Double = 0.0,
    val baseMonthlySalary: Double = 0.0,
    /** Months worked so far (editable for shop workers, matches Workers!D). */
    val monthsWorked: Double = 1.0,
    val pinHash: String,
    val pinSalt: String,
    val isActive: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
)

/**
 * Product catalog & pillow manufacturing recipe profiles.
 * Made pillow types store editable fixed cotton kg per pillow, cloth type, and meters/cover.
 */
@Entity(tableName = "products", indices = [Index(value = ["name"], unique = true)])
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val category: String,
    val type: ProductType,
    val sellingPrice: Double,
    val manualCost: Double? = null,
    val lowStockLevel: Double? = null,
    val shop1TargetQty: Double? = null,
    val shop2TargetQty: Double? = null,
    /** Fixed cotton weight (kg) used per finished pillow of this type (editable anytime!). */
    val cottonKgPerUnit: Double? = null,
    /** Cloth type used for covers of this pillow (CLOTH_WHITE or CLOTH_COLOR). */
    val clothKind: MaterialKind? = null,
    /** Meters of cloth typically needed to sew 1 cover for this pillow type. */
    val metersPerCover: Double? = null,
    val isActive: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
)

/**
 * Credit customers and suppliers (maps to workbook `Debts` sheet).
 */
@Entity(tableName = "parties", indices = [Index(value = ["name"], unique = true)])
data class PartyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val name: String,
    val type: PartyType,
    val phone: String = "",
    val openingBalance: Double = 0.0,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
)

/**
 * Sales ledger (maps to workbook `Sales` sheet).
 * Supports both catalog products (`productId != null`) and free-text custom goods (`productId == null`).
 */
@Entity(tableName = "sales")
data class SaleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val receiptNumber: String,
    val dateEpochMillis: Long,
    val locationCode: String,
    /** Nullable so one-off custom described items do not have to be in the catalog. */
    val productId: Long? = null,
    /** Optional specific purchase batch for exact batch-level profit tracking. */
    val purchaseBatchId: Long? = null,
    /** Free-text item name/description as typed by the owner (e.g. "Floral king bed cover"). */
    val itemDescription: String = "",
    val qty: Double,
    val customPrice: Double? = null,
    val priceUsed: Double,
    val discountAmount: Double = 0.0,
    val unitCostSnapshot: Double,
    val customerId: Long? = null,
    /** Payment channel for drawer vs digital reconciliation. */
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    /** Only used for credit sales; for cash/digital full sales paidAmount == net total. */
    val paidAmount: Double,
    val recordedByWorkerId: Long? = null,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
)

/**
 * Raw material purchases in batches:
 * - White Cherk (Abujedi) bought in kg
 * - Color Cherke bought in kg
 * - Cotton bought in bulk kg (e.g. 2000 kg or 3000 kg per batch)
 *
 * Each purchase gets a batch number so price changes over time are tracked exactly.
 */
@Entity(tableName = "materials")
data class MaterialPurchaseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val batchNumber: String = "",
    val dateEpochMillis: Long,
    val materialKind: MaterialKind,
    val description: String = "",
    /** Quantity bought in `purchaseUnit` (default "kg"). */
    val qty: Double,
    val purchaseUnit: String = "kg",
    /** Optional roll yield in meters per kg for cloth batches. */
    val metersPerKg: Double? = null,
    /** Optional total roll meters if measured directly upon purchase. */
    val totalMetersEstimate: Double? = null,
    val totalCost: Double,
    val supplierId: Long? = null,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val paidNow: Double,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
)

/**
 * Finished product purchases to resell, categorized by product/category and batch number
 * so time-varying purchase prices are tracked accurately.
 */
@Entity(tableName = "purchases")
data class ProductPurchaseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val batchNumber: String = "",
    val category: String = "",
    val dateEpochMillis: Long,
    val productId: Long? = null,
    val itemDescription: String = "",
    val qty: Double,
    val totalCost: Double,
    /** Blank/default resolves to "STORAGE" per workbook rule. */
    val receivedAtLocationCode: String = "STORAGE",
    val supplierId: Long? = null,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val paidNow: Double,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
)

/**
 * Sewing log: cloth (bought in kg, issued in meters to sewer) -> sewn pillow covers.
 * Links to a specific cloth batch or uses Auto-FIFO for accurate per-batch cost & yield tracking.
 */
@Entity(tableName = "sewing")
data class SewingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val dateEpochMillis: Long,
    val workerId: Long,
    val clothKind: MaterialKind = MaterialKind.CLOTH_WHITE,
    /** Optional explicit cloth batch ID; null uses FIFO across batches of `clothKind`. */
    val clothBatchId: Long? = null,
    /** Optional target pillow type this cover is sewn for. */
    val productId: Long? = null,
    val coverDescription: String = "",
    /** Meters issued to the sewer. */
    val clothGivenMeters: Double,
    /** Optional actual kg drawn from the cloth batch (if weighed); otherwise derived from metersPerKg. */
    val clothKgUsed: Double? = null,
    val coversReturned: Double,
    val ratePerPieceUsed: Double,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
)

/**
 * Pillow filling log: covers + cotton (fixed kg per pillow type, overridable) -> finished pillows in Storage.
 * Snapshots standardCottonKgPerUnit so waste/variance analytics stay exact even if recipes change later.
 */
@Entity(tableName = "production")
data class ProductionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val dateEpochMillis: Long,
    val workerId: Long,
    val productId: Long,
    val itemDescription: String = "",
    /** Optional explicit cotton batch ID; null uses FIFO across cotton batches. */
    val cottonBatchId: Long? = null,
    /** Optional explicit cloth batch ID linked to the covers used. */
    val clothBatchId: Long? = null,
    val coversGiven: Double,
    /** Actual cotton pulled by worker (kg). Defaults to pillowsMade * standardCottonKgPerUnit. */
    val cottonGivenKg: Double,
    /** Snapshot of product.cottonKgPerUnit at time of entry for accurate variance math. */
    val standardCottonKgPerUnit: Double = 0.0,
    val expectedCottonKg: Double = 0.0,
    val pillowsMade: Double,
    val ratePerPieceUsed: Double,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
)

/**
 * Stock moves between locations (maps to workbook `Transfers` sheet).
 */
@Entity(tableName = "transfers")
data class TransferEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val dateEpochMillis: Long,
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
 * Damaged / lost / stock count fixes (maps to workbook `Adjustments` sheet).
 */
@Entity(tableName = "adjustments")
data class AdjustmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val dateEpochMillis: Long,
    val locationCode: String,
    val productId: Long? = null,
    val itemDescription: String = "",
    val qtyChange: Double,
    val reason: String,
    val recordedByWorkerId: Long? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
)

/**
 * Customer repayments and supplier payments (maps to workbook `DebtPayments` sheet).
 */
@Entity(tableName = "debt_payments")
data class DebtPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val dateEpochMillis: Long,
    val partyId: Long,
    val amount: Double,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val locationCode: String? = null,
    val note: String = "",
    val recordedByWorkerId: Long? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
)

/**
 * Operating expenses (maps to workbook `Expenses` sheet).
 * Location codes: "STORAGE", "SHOP_1", "SHOP_2", "GENERAL".
 */
@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val dateEpochMillis: Long,
    val category: String,
    val locationCode: String,
    val description: String,
    val amount: Double,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val paidTo: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
)

/**
 * Payments to workers (maps to workbook `WorkerPay` sheet).
 */
@Entity(tableName = "worker_pay")
data class WorkerPayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val dateEpochMillis: Long,
    val workerId: Long,
    val payType: WorkerPayType,
    val amountPaid: Double,
    val usedStandardAmount: Boolean = false,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
)

/**
 * End-of-day cash drawer closing & Shop 1 handover reconciliation.
 */
@Entity(tableName = "daily_cash_closings")
data class DailyCashClosingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val dateEpochMillis: Long,
    val locationCode: String,
    val closedByWorkerId: Long,
    val expectedCash: Double,
    val digitalReceived: Double = 0.0,
    val countedCash: Double,
    val variance: Double,
    val handedOverToOwner: Boolean = false,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
)

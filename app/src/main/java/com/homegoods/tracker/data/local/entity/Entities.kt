package com.homegoods.tracker.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Role definitions matching the business requirements and workbook Settings sheet.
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

enum class MaterialKind(val displayName: String, val unit: String) {
    CLOTH("Cloth", "m"),
    COTTON("Cotton", "kg")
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
 * Singleton app settings (maps to workbook `Settings` sheet).
 */
@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val businessName: String = "Home Goods Shop",
    val storageName: String = "Storage",
    val shop1Name: String = "Shop 1",
    val shop2Name: String = "Shop 2",
    val generalExpenseName: String = "General",
    val dailyExtraBirr: Double = 50.0,
    val monthlyExtraBirr: Double = 500.0,
    val currencySymbol: String = "Br",
    val businessPhone: String = "",
    val receiptFooter: String = "Thank you for shopping with us!",
    val syncEnabled: Boolean = false,
    val lastSyncedAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Workers & login accounts (combines workbook `Settings` worker table + PIN auth).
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
 * Product catalog (maps to workbook `Products` sheet + `Stock` target qty columns).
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
    /** Free-text item name/description as typed by the seller (e.g. "Floral king bed cover"). */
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
 * Raw material purchases: Cloth (meters) & Cotton (kg) (maps to workbook `Materials` sheet).
 */
@Entity(tableName = "materials")
data class MaterialPurchaseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val dateEpochMillis: Long,
    val materialKind: MaterialKind,
    val description: String = "",
    val qty: Double,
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
 * Finished product purchases to resell (maps to workbook `Purchases` sheet).
 */
@Entity(tableName = "purchases")
data class ProductPurchaseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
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
 * Sewing log: cloth -> sewn pillow covers (maps to workbook `Sewing` sheet).
 */
@Entity(tableName = "sewing")
data class SewingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val dateEpochMillis: Long,
    val workerId: Long,
    val clothGivenMeters: Double,
    val coversReturned: Double,
    val ratePerPieceUsed: Double,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
)

/**
 * Pillow filling log: covers + cotton -> finished cotton pillows added to Storage
 * (maps to workbook `Production` sheet).
 */
@Entity(tableName = "production")
data class ProductionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val dateEpochMillis: Long,
    val workerId: Long,
    val productId: Long,
    val coversGiven: Double,
    val cottonGivenKg: Double,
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
 * End-of-day cash drawer closing per shop (requested for Shop Worker role).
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
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val isDeleted: Boolean = false
)

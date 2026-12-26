package com.homegoods.tracker.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.homegoods.tracker.data.local.dao.*
import com.homegoods.tracker.data.local.entity.*

class Converters {
    @TypeConverter fun fromUserRole(v: UserRole): String = v.name
    @TypeConverter fun toUserRole(v: String): UserRole = UserRole.valueOf(v)

    @TypeConverter fun fromProductType(v: ProductType): String = v.name
    @TypeConverter fun toProductType(v: String): ProductType = ProductType.valueOf(v)

    @TypeConverter fun fromMaterialKind(v: MaterialKind): String = v.normalized.name
    @TypeConverter fun toMaterialKind(v: String): MaterialKind =
        runCatching { MaterialKind.valueOf(v).normalized }.getOrDefault(MaterialKind.CLOTH_WHITE)

    @TypeConverter fun fromPartyType(v: PartyType): String = v.name
    @TypeConverter fun toPartyType(v: String): PartyType = PartyType.valueOf(v)

    @TypeConverter fun fromWorkerPayType(v: WorkerPayType): String = v.name
    @TypeConverter fun toWorkerPayType(v: String): WorkerPayType = WorkerPayType.valueOf(v)

    @TypeConverter fun fromPaymentMethod(v: PaymentMethod): String = v.name
    @TypeConverter fun toPaymentMethod(v: String): PaymentMethod = runCatching { PaymentMethod.valueOf(v) }.getOrDefault(PaymentMethod.CASH)
}

@Database(
    entities = [
        AppSettingsEntity::class,
        WorkerEntity::class,
        ProductEntity::class,
        PartyEntity::class,
        SaleEntity::class,
        MaterialPurchaseEntity::class,
        ProductPurchaseEntity::class,
        SewingEntity::class,
        ProductionEntity::class,
        TransferEntity::class,
        AdjustmentEntity::class,
        DebtPaymentEntity::class,
        ExpenseEntity::class,
        WorkerPayEntity::class,
        DailyCashClosingEntity::class
    ],
    version = 3,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun settingsDao(): SettingsDao
    abstract fun workerDao(): WorkerDao
    abstract fun productDao(): ProductDao
    abstract fun partyDao(): PartyDao
    abstract fun saleDao(): SaleDao
    abstract fun materialDao(): MaterialDao
    abstract fun purchaseDao(): PurchaseDao
    abstract fun sewingDao(): SewingDao
    abstract fun productionDao(): ProductionDao
    abstract fun transferDao(): TransferDao
    abstract fun adjustmentDao(): AdjustmentDao
    abstract fun debtPaymentDao(): DebtPaymentDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun workerPayDao(): WorkerPayDao
    abstract fun dailyCashClosingDao(): DailyCashClosingDao

    companion object {
        const val NAME = "home_goods_tracker.db"

        /**
         * Non-destructive migration from v1 to v2 adding custom descriptions, discounts,
         * payment channels (Cash/Telebirr/CBE Birr/Bank), and receipt customization.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE app_settings ADD COLUMN businessPhone TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN receiptFooter TEXT NOT NULL DEFAULT 'Thank you for shopping with us!'")
                db.execSQL("ALTER TABLE products ADD COLUMN description TEXT NOT NULL DEFAULT ''")

                // Sales: productId becomes nullable + add itemDescription, discountAmount, paymentMethod
                db.execSQL("""
                    CREATE TABLE sales_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        uuid TEXT NOT NULL,
                        receiptNumber TEXT NOT NULL,
                        dateEpochMillis INTEGER NOT NULL,
                        locationCode TEXT NOT NULL,
                        productId INTEGER,
                        itemDescription TEXT NOT NULL,
                        qty REAL NOT NULL,
                        customPrice REAL,
                        priceUsed REAL NOT NULL,
                        discountAmount REAL NOT NULL,
                        unitCostSnapshot REAL NOT NULL,
                        customerId INTEGER,
                        paymentMethod TEXT NOT NULL,
                        paidAmount REAL NOT NULL,
                        recordedByWorkerId INTEGER,
                        note TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        isSynced INTEGER NOT NULL,
                        isDeleted INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO sales_new (
                        id, uuid, receiptNumber, dateEpochMillis, locationCode, productId,
                        itemDescription, qty, customPrice, priceUsed, discountAmount,
                        unitCostSnapshot, customerId, paymentMethod, paidAmount,
                        recordedByWorkerId, note, updatedAt, isSynced, isDeleted
                    )
                    SELECT id, uuid, receiptNumber, dateEpochMillis, locationCode, productId,
                        '', qty, customPrice, priceUsed, 0.0,
                        unitCostSnapshot, customerId, 'CASH', paidAmount,
                        recordedByWorkerId, note, updatedAt, isSynced, isDeleted
                    FROM sales
                """.trimIndent())
                db.execSQL("DROP TABLE sales")
                db.execSQL("ALTER TABLE sales_new RENAME TO sales")

                // Purchases: nullable productId + itemDescription + paymentMethod
                db.execSQL("""
                    CREATE TABLE purchases_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        uuid TEXT NOT NULL,
                        dateEpochMillis INTEGER NOT NULL,
                        productId INTEGER,
                        itemDescription TEXT NOT NULL,
                        qty REAL NOT NULL,
                        totalCost REAL NOT NULL,
                        receivedAtLocationCode TEXT NOT NULL,
                        supplierId INTEGER,
                        paymentMethod TEXT NOT NULL,
                        paidNow REAL NOT NULL,
                        note TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        isSynced INTEGER NOT NULL,
                        isDeleted INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO purchases_new (
                        id, uuid, dateEpochMillis, productId, itemDescription, qty, totalCost,
                        receivedAtLocationCode, supplierId, paymentMethod, paidNow, note,
                        updatedAt, isSynced, isDeleted
                    )
                    SELECT id, uuid, dateEpochMillis, productId, '', qty, totalCost,
                        receivedAtLocationCode, supplierId, 'CASH', paidNow, note,
                        updatedAt, isSynced, isDeleted
                    FROM purchases
                """.trimIndent())
                db.execSQL("DROP TABLE purchases")
                db.execSQL("ALTER TABLE purchases_new RENAME TO purchases")

                // Transfers: nullable productId + itemDescription
                db.execSQL("""
                    CREATE TABLE transfers_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        uuid TEXT NOT NULL,
                        dateEpochMillis INTEGER NOT NULL,
                        productId INTEGER,
                        itemDescription TEXT NOT NULL,
                        fromLocationCode TEXT NOT NULL,
                        toLocationCode TEXT NOT NULL,
                        qty REAL NOT NULL,
                        recordedByWorkerId INTEGER,
                        note TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        isSynced INTEGER NOT NULL,
                        isDeleted INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO transfers_new (
                        id, uuid, dateEpochMillis, productId, itemDescription, fromLocationCode,
                        toLocationCode, qty, recordedByWorkerId, note, updatedAt, isSynced, isDeleted
                    )
                    SELECT id, uuid, dateEpochMillis, productId, '', fromLocationCode,
                        toLocationCode, qty, recordedByWorkerId, note, updatedAt, isSynced, isDeleted
                    FROM transfers
                """.trimIndent())
                db.execSQL("DROP TABLE transfers")
                db.execSQL("ALTER TABLE transfers_new RENAME TO transfers")

                // Adjustments: nullable productId + itemDescription
                db.execSQL("""
                    CREATE TABLE adjustments_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        uuid TEXT NOT NULL,
                        dateEpochMillis INTEGER NOT NULL,
                        locationCode TEXT NOT NULL,
                        productId INTEGER,
                        itemDescription TEXT NOT NULL,
                        qtyChange REAL NOT NULL,
                        reason TEXT NOT NULL,
                        recordedByWorkerId INTEGER,
                        updatedAt INTEGER NOT NULL,
                        isSynced INTEGER NOT NULL,
                        isDeleted INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO adjustments_new (
                        id, uuid, dateEpochMillis, locationCode, productId, itemDescription,
                        qtyChange, reason, recordedByWorkerId, updatedAt, isSynced, isDeleted
                    )
                    SELECT id, uuid, dateEpochMillis, locationCode, productId, '',
                        qtyChange, reason, recordedByWorkerId, updatedAt, isSynced, isDeleted
                    FROM adjustments
                """.trimIndent())
                db.execSQL("DROP TABLE adjustments")
                db.execSQL("ALTER TABLE adjustments_new RENAME TO adjustments")

                db.execSQL("ALTER TABLE materials ADD COLUMN description TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE materials ADD COLUMN paymentMethod TEXT NOT NULL DEFAULT 'CASH'")
                db.execSQL("ALTER TABLE debt_payments ADD COLUMN paymentMethod TEXT NOT NULL DEFAULT 'CASH'")
                db.execSQL("ALTER TABLE expenses ADD COLUMN paymentMethod TEXT NOT NULL DEFAULT 'CASH'")
                db.execSQL("ALTER TABLE worker_pay ADD COLUMN paymentMethod TEXT NOT NULL DEFAULT 'CASH'")
                db.execSQL("ALTER TABLE daily_cash_closings ADD COLUMN digitalReceived REAL NOT NULL DEFAULT 0.0")
            }
        }

        /**
         * Non-destructive migration from v2 to v3 adding batch numbers, cloth subtypes
         * (White Abujedi vs Color Cherke), kg-to-meter conversion settings, editable fixed
         * cotton kg per pillow type, and Shop 1 handover tracking.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE app_settings ADD COLUMN shop1ManagerName TEXT NOT NULL DEFAULT 'Son & Worker'")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN requirePinLock INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN whiteClothMetersPerKg REAL NOT NULL DEFAULT 4.0")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN colorClothMetersPerKg REAL NOT NULL DEFAULT 3.5")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN defaultMetersPerCover REAL NOT NULL DEFAULT 0.5")

                db.execSQL("ALTER TABLE products ADD COLUMN cottonKgPerUnit REAL")
                db.execSQL("ALTER TABLE products ADD COLUMN clothKind TEXT")
                db.execSQL("ALTER TABLE products ADD COLUMN metersPerCover REAL")

                db.execSQL("ALTER TABLE sales ADD COLUMN purchaseBatchId INTEGER")

                db.execSQL("ALTER TABLE materials ADD COLUMN batchNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE materials ADD COLUMN purchaseUnit TEXT NOT NULL DEFAULT 'kg'")
                db.execSQL("ALTER TABLE materials ADD COLUMN metersPerKg REAL")
                db.execSQL("ALTER TABLE materials ADD COLUMN totalMetersEstimate REAL")
                db.execSQL("UPDATE materials SET materialKind = 'CLOTH_WHITE' WHERE materialKind = 'CLOTH'")

                db.execSQL("ALTER TABLE purchases ADD COLUMN batchNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE purchases ADD COLUMN category TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE sewing ADD COLUMN clothKind TEXT NOT NULL DEFAULT 'CLOTH_WHITE'")
                db.execSQL("ALTER TABLE sewing ADD COLUMN clothBatchId INTEGER")
                db.execSQL("ALTER TABLE sewing ADD COLUMN productId INTEGER")
                db.execSQL("ALTER TABLE sewing ADD COLUMN coverDescription TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sewing ADD COLUMN clothKgUsed REAL")

                db.execSQL("ALTER TABLE production ADD COLUMN itemDescription TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE production ADD COLUMN cottonBatchId INTEGER")
                db.execSQL("ALTER TABLE production ADD COLUMN clothBatchId INTEGER")
                db.execSQL("ALTER TABLE production ADD COLUMN standardCottonKgPerUnit REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE production ADD COLUMN expectedCottonKg REAL NOT NULL DEFAULT 0.0")

                db.execSQL("ALTER TABLE daily_cash_closings ADD COLUMN handedOverToOwner INTEGER NOT NULL DEFAULT 0")
            }
        }
    }
}

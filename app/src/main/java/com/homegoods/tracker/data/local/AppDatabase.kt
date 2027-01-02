package com.homegoods.tracker.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.homegoods.tracker.data.local.dao.*
import com.homegoods.tracker.data.local.entity.*
import com.homegoods.tracker.data.local.migration.V3Conversion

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
        DailyCashClosingEntity::class,
        BatchAllocationEntity::class,
        RecipeVersionEntity::class,
        WorkEventEntity::class,
        CountSessionEntity::class,
        CountSessionLineEntity::class,
        EditHistoryEntity::class,
        DrawerEventEntity::class
    ],
    version = 4,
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
    abstract fun batchAllocationDao(): BatchAllocationDao
    abstract fun recipeVersionDao(): RecipeVersionDao
    abstract fun workEventDao(): WorkEventDao
    abstract fun countSessionDao(): CountSessionDao
    abstract fun editHistoryDao(): EditHistoryDao
    abstract fun drawerEventDao(): DrawerEventDao

    companion object {
        const val NAME = "home_goods_tracker.db"
        const val CURRENT_VERSION = 4

        /**
         * Non-destructive migration from v1 to v2 adding custom descriptions, discounts,
         * payment channels (Cash/Telebirr/CBE Birr/Bank), and receipt customization.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE app_settings ADD COLUMN businessPhone TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN receiptFooter TEXT NOT NULL DEFAULT 'Thank you for shopping with us!'")
                db.execSQL("ALTER TABLE products ADD COLUMN description TEXT NOT NULL DEFAULT ''")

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
         * Non-destructive migration from v2 to v3.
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

        /**
         * Non-destructive migration from v3 to v4 using exact shared [V3Conversion] rules:
         * - Money -> whole santim (INTEGER / Long)
         * - Weight -> whole grams (INTEGER / Long)
         * - Cloth length -> whole millimeters (INTEGER / Long)
         * - Separate businessDate (Gregorian yyyy-MM-dd) and createdAt timestamp
         * - Preserves positive saved sale costs; missing/zero costs become NULL + 'UNKNOWN'
         * - Adds fee fields, drawer fields, status/WIP fields, and 7 new v4 tables
         * - Never deletes existing rows or user data.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val bDate = V3Conversion.sqlEpochToBusinessDate("dateEpochMillis")

                // 1. app_settings
                db.execSQL("""
                    CREATE TABLE `app_settings_new` (
                        `id` INTEGER NOT NULL,
                        `businessName` TEXT NOT NULL,
                        `storageName` TEXT NOT NULL,
                        `shop1Name` TEXT NOT NULL,
                        `shop1ManagerName` TEXT NOT NULL,
                        `shop2Name` TEXT NOT NULL,
                        `generalExpenseName` TEXT NOT NULL,
                        `dailyExtraSantim` INTEGER NOT NULL,
                        `monthlyExtraSantim` INTEGER NOT NULL,
                        `currencySymbol` TEXT NOT NULL,
                        `businessPhone` TEXT NOT NULL,
                        `receiptFooter` TEXT NOT NULL,
                        `requirePinLock` INTEGER NOT NULL,
                        `ownerPinHash` TEXT,
                        `ownerPinSalt` TEXT,
                        `whiteClothMmPerKg` INTEGER NOT NULL,
                        `colorClothMmPerKg` INTEGER NOT NULL,
                        `defaultMmPerCover` INTEGER NOT NULL,
                        `themeMode` TEXT NOT NULL,
                        `onboardingCompleted` INTEGER NOT NULL,
                        `lastBackupAt` INTEGER,
                        `autoBackupFolderUri` TEXT,
                        `syncEnabled` INTEGER NOT NULL,
                        `lastSyncedAt` INTEGER,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO `app_settings_new` (
                        id, businessName, storageName, shop1Name, shop1ManagerName, shop2Name,
                        generalExpenseName, dailyExtraSantim, monthlyExtraSantim, currencySymbol,
                        businessPhone, receiptFooter, requirePinLock, ownerPinHash, ownerPinSalt,
                        whiteClothMmPerKg, colorClothMmPerKg, defaultMmPerCover, themeMode,
                        onboardingCompleted, lastBackupAt, autoBackupFolderUri,
                        syncEnabled, lastSyncedAt, updatedAt
                    )
                    SELECT
                        s.id, s.businessName, s.storageName, s.shop1Name, s.shop1ManagerName, s.shop2Name,
                        s.generalExpenseName,
                        ${V3Conversion.sqlBirrToSantim("s.dailyExtraBirr")},
                        ${V3Conversion.sqlBirrToSantim("s.monthlyExtraBirr")},
                        s.currencySymbol, s.businessPhone, s.receiptFooter, s.requirePinLock,
                        (SELECT w.pinHash FROM workers w WHERE w.role = 'OWNER' AND w.isDeleted = 0 ORDER BY w.id ASC LIMIT 1),
                        (SELECT w.pinSalt FROM workers w WHERE w.role = 'OWNER' AND w.isDeleted = 0 ORDER BY w.id ASC LIMIT 1),
                        ${V3Conversion.sqlThousandths("s.whiteClothMetersPerKg")},
                        ${V3Conversion.sqlThousandths("s.colorClothMetersPerKg")},
                        ${V3Conversion.sqlThousandths("s.defaultMetersPerCover")},
                        'LIGHT',
                        CASE WHEN (
                            (SELECT COUNT(*) FROM sales) +
                            (SELECT COUNT(*) FROM materials) +
                            (SELECT COUNT(*) FROM purchases) +
                            (SELECT COUNT(*) FROM products)
                        ) > 0 THEN 1 ELSE 0 END,
                        NULL, NULL,
                        s.syncEnabled, s.lastSyncedAt, s.updatedAt
                    FROM app_settings s
                """.trimIndent())
                db.execSQL("DROP TABLE app_settings")
                db.execSQL("ALTER TABLE app_settings_new RENAME TO app_settings")

                // 2. workers
                db.execSQL("""
                    CREATE TABLE `workers_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `uuid` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `role` TEXT NOT NULL,
                        `workerKind` TEXT NOT NULL,
                        `assignedLocation` TEXT,
                        `ratePerPieceSantim` INTEGER NOT NULL,
                        `baseMonthlySalarySantim` INTEGER NOT NULL,
                        `startDate` TEXT,
                        `legacyMonthsWorked` REAL NOT NULL,
                        `pinHash` TEXT NOT NULL,
                        `pinSalt` TEXT NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `isSynced` INTEGER NOT NULL,
                        `isDeleted` INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO `workers_new` (
                        id, uuid, name, role, workerKind, assignedLocation,
                        ratePerPieceSantim, baseMonthlySalarySantim, startDate, legacyMonthsWorked,
                        pinHash, pinSalt, isActive, updatedAt, isSynced, isDeleted
                    )
                    SELECT
                        id, uuid, name, role, ${V3Conversion.sqlWorkerKind("role")}, assignedLocation,
                        ${V3Conversion.sqlBirrToSantim("ratePerPiece")},
                        ${V3Conversion.sqlBirrToSantim("baseMonthlySalary")},
                        NULL, monthsWorked,
                        pinHash, pinSalt, isActive, updatedAt, isSynced, isDeleted
                    FROM workers
                """.trimIndent())
                db.execSQL("DROP TABLE workers")
                db.execSQL("ALTER TABLE workers_new RENAME TO workers")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_workers_name` ON `workers` (`name`)")

                // 3. products
                db.execSQL("""
                    CREATE TABLE `products_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `uuid` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `sellingPriceSantim` INTEGER NOT NULL,
                        `manualCostSantim` INTEGER,
                        `lowStockLevel` REAL,
                        `shop1TargetQty` REAL,
                        `shop2TargetQty` REAL,
                        `cottonGramsPerUnit` INTEGER,
                        `clothKind` TEXT,
                        `mmPerCover` INTEGER,
                        `defaultSewingRateSantim` INTEGER,
                        `defaultFillingRateSantim` INTEGER,
                        `isActive` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `isSynced` INTEGER NOT NULL,
                        `isDeleted` INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO `products_new` (
                        id, uuid, name, description, category, type,
                        sellingPriceSantim, manualCostSantim, lowStockLevel, shop1TargetQty, shop2TargetQty,
                        cottonGramsPerUnit, clothKind, mmPerCover,
                        defaultSewingRateSantim, defaultFillingRateSantim,
                        isActive, createdAt, updatedAt, isSynced, isDeleted
                    )
                    SELECT
                        id, uuid, name, description, category, type,
                        ${V3Conversion.sqlBirrToSantim("sellingPrice")},
                        CASE WHEN manualCost IS NULL THEN NULL ELSE ${V3Conversion.sqlBirrToSantim("manualCost")} END,
                        lowStockLevel, shop1TargetQty, shop2TargetQty,
                        CASE WHEN cottonKgPerUnit IS NULL THEN NULL ELSE ${V3Conversion.sqlThousandths("cottonKgPerUnit")} END,
                        CASE WHEN clothKind IS NULL THEN NULL ELSE ${V3Conversion.sqlNormalizeMaterialKind("clothKind")} END,
                        CASE WHEN metersPerCover IS NULL THEN NULL ELSE ${V3Conversion.sqlThousandths("metersPerCover")} END,
                        NULL, NULL,
                        isActive, updatedAt, updatedAt, isSynced, isDeleted
                    FROM products
                """.trimIndent())
                db.execSQL("DROP TABLE products")
                db.execSQL("ALTER TABLE products_new RENAME TO products")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_products_name` ON `products` (`name`)")

                // 4. parties
                db.execSQL("""
                    CREATE TABLE `parties_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `uuid` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `phone` TEXT NOT NULL,
                        `openingBalanceSantim` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `isSynced` INTEGER NOT NULL,
                        `isDeleted` INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO `parties_new` (
                        id, uuid, name, type, phone, openingBalanceSantim, note,
                        createdAt, updatedAt, isSynced, isDeleted
                    )
                    SELECT
                        id, uuid, name, type, phone,
                        ${V3Conversion.sqlBirrToSantim("openingBalance")},
                        note, updatedAt, updatedAt, isSynced, isDeleted
                    FROM parties
                """.trimIndent())
                db.execSQL("DROP TABLE parties")
                db.execSQL("ALTER TABLE parties_new RENAME TO parties")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_parties_name` ON `parties` (`name`)")

                // 5. sales (preserve saved positive unitCostSnapshot; zero/negative -> NULL + UNKNOWN)
                db.execSQL("""
                    CREATE TABLE `sales_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `uuid` TEXT NOT NULL,
                        `receiptNumber` TEXT NOT NULL,
                        `dateEpochMillis` INTEGER NOT NULL,
                        `businessDate` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `locationCode` TEXT NOT NULL,
                        `productId` INTEGER,
                        `purchaseBatchId` INTEGER,
                        `itemDescription` TEXT NOT NULL,
                        `qty` REAL NOT NULL,
                        `customPriceSantim` INTEGER,
                        `priceUsedSantim` INTEGER NOT NULL,
                        `discountAmountSantim` INTEGER NOT NULL,
                        `unitCostSnapshotSantim` INTEGER,
                        `costStatus` TEXT NOT NULL,
                        `customerId` INTEGER,
                        `paymentMethod` TEXT NOT NULL,
                        `paidAmountSantim` INTEGER NOT NULL,
                        `drawerLocationCode` TEXT,
                        `recordedByWorkerId` INTEGER,
                        `note` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `isSynced` INTEGER NOT NULL,
                        `isDeleted` INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO `sales_new` (
                        id, uuid, receiptNumber, dateEpochMillis, businessDate, createdAt,
                        locationCode, productId, purchaseBatchId, itemDescription, qty,
                        customPriceSantim, priceUsedSantim, discountAmountSantim,
                        unitCostSnapshotSantim, costStatus, customerId, paymentMethod,
                        paidAmountSantim, drawerLocationCode, recordedByWorkerId, note,
                        updatedAt, isSynced, isDeleted
                    )
                    SELECT
                        id, uuid, receiptNumber, dateEpochMillis, $bDate, dateEpochMillis,
                        locationCode, productId, purchaseBatchId, itemDescription, qty,
                        CASE WHEN customPrice IS NULL THEN NULL ELSE ${V3Conversion.sqlBirrToSantim("customPrice")} END,
                        ${V3Conversion.sqlBirrToSantim("priceUsed")},
                        ${V3Conversion.sqlBirrToSantim("discountAmount")},
                        CASE WHEN unitCostSnapshot > 0.0 THEN ${V3Conversion.sqlBirrToSantim("unitCostSnapshot")} ELSE NULL END,
                        CASE WHEN unitCostSnapshot > 0.0 THEN '${V3Conversion.COST_STATUS_SAVED}' ELSE '${V3Conversion.COST_STATUS_UNKNOWN}' END,
                        customerId, paymentMethod,
                        ${V3Conversion.sqlBirrToSantim("paidAmount")},
                        locationCode, recordedByWorkerId, note,
                        updatedAt, isSynced, isDeleted
                    FROM sales
                """.trimIndent())
                db.execSQL("DROP TABLE sales")
                db.execSQL("ALTER TABLE sales_new RENAME TO sales")

                // 6. materials
                db.execSQL("""
                    CREATE TABLE `materials_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `uuid` TEXT NOT NULL,
                        `batchNumber` TEXT NOT NULL,
                        `dateEpochMillis` INTEGER NOT NULL,
                        `businessDate` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `materialKind` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `qtyGrams` INTEGER NOT NULL,
                        `qtyMm` INTEGER,
                        `purchaseUnit` TEXT NOT NULL,
                        `mmPerKg` INTEGER,
                        `totalMmEstimate` INTEGER,
                        `totalCostSantim` INTEGER NOT NULL,
                        `transportFeeSantim` INTEGER NOT NULL,
                        `loadingFeeSantim` INTEGER NOT NULL,
                        `otherFeeSantim` INTEGER NOT NULL,
                        `supplierId` INTEGER,
                        `paymentMethod` TEXT NOT NULL,
                        `paidNowSantim` INTEGER NOT NULL,
                        `paidFromDrawer` TEXT,
                        `note` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `isSynced` INTEGER NOT NULL,
                        `isDeleted` INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO `materials_new` (
                        id, uuid, batchNumber, dateEpochMillis, businessDate, createdAt,
                        materialKind, description, qtyGrams, qtyMm, purchaseUnit,
                        mmPerKg, totalMmEstimate, totalCostSantim,
                        transportFeeSantim, loadingFeeSantim, otherFeeSantim,
                        supplierId, paymentMethod, paidNowSantim, paidFromDrawer,
                        note, updatedAt, isSynced, isDeleted
                    )
                    SELECT
                        id, uuid, batchNumber, dateEpochMillis, $bDate, dateEpochMillis,
                        ${V3Conversion.sqlNormalizeMaterialKind("materialKind")},
                        description,
                        CASE WHEN LOWER(purchaseUnit) = 'm' THEN 0 ELSE ${V3Conversion.sqlThousandths("qty")} END,
                        CASE WHEN LOWER(purchaseUnit) = 'm' THEN ${V3Conversion.sqlThousandths("COALESCE(NULLIF(totalMetersEstimate, 0.0), qty)")} ELSE NULL END,
                        purchaseUnit,
                        CASE WHEN LOWER(purchaseUnit) = 'm' OR metersPerKg IS NULL THEN NULL ELSE ${V3Conversion.sqlThousandths("metersPerKg")} END,
                        CASE WHEN LOWER(purchaseUnit) = 'm' THEN ${V3Conversion.sqlThousandths("COALESCE(NULLIF(totalMetersEstimate, 0.0), qty)")}
                             WHEN totalMetersEstimate IS NULL THEN NULL
                             ELSE ${V3Conversion.sqlThousandths("totalMetersEstimate")} END,
                        ${V3Conversion.sqlBirrToSantim("totalCost")},
                        0, 0, 0,
                        supplierId, paymentMethod,
                        ${V3Conversion.sqlBirrToSantim("paidNow")},
                        NULL,
                        note, updatedAt, isSynced, isDeleted
                    FROM materials
                """.trimIndent())
                db.execSQL("DROP TABLE materials")
                db.execSQL("ALTER TABLE materials_new RENAME TO materials")

                // 7. purchases
                db.execSQL("""
                    CREATE TABLE `purchases_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `uuid` TEXT NOT NULL,
                        `batchNumber` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `dateEpochMillis` INTEGER NOT NULL,
                        `businessDate` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `productId` INTEGER,
                        `itemDescription` TEXT NOT NULL,
                        `qty` REAL NOT NULL,
                        `totalCostSantim` INTEGER NOT NULL,
                        `transportFeeSantim` INTEGER NOT NULL,
                        `loadingFeeSantim` INTEGER NOT NULL,
                        `otherFeeSantim` INTEGER NOT NULL,
                        `receivedAtLocationCode` TEXT NOT NULL,
                        `supplierId` INTEGER,
                        `paymentMethod` TEXT NOT NULL,
                        `paidNowSantim` INTEGER NOT NULL,
                        `paidFromDrawer` TEXT,
                        `note` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `isSynced` INTEGER NOT NULL,
                        `isDeleted` INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO `purchases_new` (
                        id, uuid, batchNumber, category, dateEpochMillis, businessDate, createdAt,
                        productId, itemDescription, qty, totalCostSantim,
                        transportFeeSantim, loadingFeeSantim, otherFeeSantim,
                        receivedAtLocationCode, supplierId, paymentMethod, paidNowSantim,
                        paidFromDrawer, note, updatedAt, isSynced, isDeleted
                    )
                    SELECT
                        id, uuid, batchNumber, category, dateEpochMillis, $bDate, dateEpochMillis,
                        productId, itemDescription, qty,
                        ${V3Conversion.sqlBirrToSantim("totalCost")},
                        0, 0, 0,
                        receivedAtLocationCode, supplierId, paymentMethod,
                        ${V3Conversion.sqlBirrToSantim("paidNow")},
                        NULL, note, updatedAt, isSynced, isDeleted
                    FROM purchases
                """.trimIndent())
                db.execSQL("DROP TABLE purchases")
                db.execSQL("ALTER TABLE purchases_new RENAME TO purchases")

                // 8. sewing
                db.execSQL("""
                    CREATE TABLE `sewing_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `uuid` TEXT NOT NULL,
                        `dateEpochMillis` INTEGER NOT NULL,
                        `businessDate` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `workerId` INTEGER NOT NULL,
                        `clothKind` TEXT NOT NULL,
                        `clothBatchId` INTEGER,
                        `productId` INTEGER,
                        `coverDescription` TEXT NOT NULL,
                        `clothGivenMm` INTEGER NOT NULL,
                        `clothKgUsedGrams` INTEGER,
                        `coversReturned` REAL NOT NULL,
                        `badCoversQty` REAL NOT NULL,
                        `ratePerPieceUsedSantim` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `receivedDate` TEXT,
                        `note` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `isSynced` INTEGER NOT NULL,
                        `isDeleted` INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO `sewing_new` (
                        id, uuid, dateEpochMillis, businessDate, createdAt,
                        workerId, clothKind, clothBatchId, productId, coverDescription,
                        clothGivenMm, clothKgUsedGrams, coversReturned, badCoversQty,
                        ratePerPieceUsedSantim, status, receivedDate, note,
                        updatedAt, isSynced, isDeleted
                    )
                    SELECT
                        id, uuid, dateEpochMillis, $bDate, dateEpochMillis,
                        workerId, ${V3Conversion.sqlNormalizeMaterialKind("clothKind")}, clothBatchId, productId, coverDescription,
                        ${V3Conversion.sqlThousandths("clothGivenMeters")},
                        CASE WHEN clothKgUsed IS NULL THEN NULL ELSE ${V3Conversion.sqlThousandths("clothKgUsed")} END,
                        coversReturned, 0.0,
                        ${V3Conversion.sqlBirrToSantim("ratePerPieceUsed")},
                        '${V3Conversion.WORK_STATUS_RECEIVED}', $bDate, note,
                        updatedAt, isSynced, isDeleted
                    FROM sewing
                """.trimIndent())
                db.execSQL("DROP TABLE sewing")
                db.execSQL("ALTER TABLE sewing_new RENAME TO sewing")

                // 9. production
                db.execSQL("""
                    CREATE TABLE `production_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `uuid` TEXT NOT NULL,
                        `dateEpochMillis` INTEGER NOT NULL,
                        `businessDate` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `workerId` INTEGER NOT NULL,
                        `productId` INTEGER NOT NULL,
                        `itemDescription` TEXT NOT NULL,
                        `cottonBatchId` INTEGER,
                        `clothBatchId` INTEGER,
                        `coversGiven` REAL NOT NULL,
                        `cottonGivenGrams` INTEGER NOT NULL,
                        `standardCottonGramsPerUnit` INTEGER NOT NULL,
                        `expectedCottonGrams` INTEGER NOT NULL,
                        `pillowsMade` REAL NOT NULL,
                        `badPillowsQty` REAL NOT NULL,
                        `ratePerPieceUsedSantim` INTEGER NOT NULL,
                        `coverCostSnapshotSantim` INTEGER,
                        `cottonCostSnapshotSantim` INTEGER,
                        `status` TEXT NOT NULL,
                        `receivedDate` TEXT,
                        `note` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `isSynced` INTEGER NOT NULL,
                        `isDeleted` INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO `production_new` (
                        id, uuid, dateEpochMillis, businessDate, createdAt,
                        workerId, productId, itemDescription, cottonBatchId, clothBatchId,
                        coversGiven, cottonGivenGrams, standardCottonGramsPerUnit, expectedCottonGrams,
                        pillowsMade, badPillowsQty, ratePerPieceUsedSantim,
                        coverCostSnapshotSantim, cottonCostSnapshotSantim,
                        status, receivedDate, note, updatedAt, isSynced, isDeleted
                    )
                    SELECT
                        id, uuid, dateEpochMillis, $bDate, dateEpochMillis,
                        workerId, productId, itemDescription, cottonBatchId, clothBatchId,
                        coversGiven,
                        ${V3Conversion.sqlThousandths("cottonGivenKg")},
                        ${V3Conversion.sqlThousandths("standardCottonKgPerUnit")},
                        ${V3Conversion.sqlThousandths("expectedCottonKg")},
                        pillowsMade, 0.0,
                        ${V3Conversion.sqlBirrToSantim("ratePerPieceUsed")},
                        NULL, NULL,
                        '${V3Conversion.WORK_STATUS_RECEIVED}', $bDate, note,
                        updatedAt, isSynced, isDeleted
                    FROM production
                """.trimIndent())
                db.execSQL("DROP TABLE production")
                db.execSQL("ALTER TABLE production_new RENAME TO production")

                // 10. transfers
                db.execSQL("""
                    CREATE TABLE `transfers_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `uuid` TEXT NOT NULL,
                        `dateEpochMillis` INTEGER NOT NULL,
                        `businessDate` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `productId` INTEGER,
                        `itemDescription` TEXT NOT NULL,
                        `fromLocationCode` TEXT NOT NULL,
                        `toLocationCode` TEXT NOT NULL,
                        `qty` REAL NOT NULL,
                        `recordedByWorkerId` INTEGER,
                        `note` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `isSynced` INTEGER NOT NULL,
                        `isDeleted` INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO `transfers_new` (
                        id, uuid, dateEpochMillis, businessDate, createdAt,
                        productId, itemDescription, fromLocationCode, toLocationCode,
                        qty, recordedByWorkerId, note, updatedAt, isSynced, isDeleted
                    )
                    SELECT
                        id, uuid, dateEpochMillis, $bDate, dateEpochMillis,
                        productId, itemDescription, fromLocationCode, toLocationCode,
                        qty, recordedByWorkerId, note, updatedAt, isSynced, isDeleted
                    FROM transfers
                """.trimIndent())
                db.execSQL("DROP TABLE transfers")
                db.execSQL("ALTER TABLE transfers_new RENAME TO transfers")

                // 11. adjustments
                db.execSQL("""
                    CREATE TABLE `adjustments_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `uuid` TEXT NOT NULL,
                        `dateEpochMillis` INTEGER NOT NULL,
                        `businessDate` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `locationCode` TEXT NOT NULL,
                        `productId` INTEGER,
                        `itemDescription` TEXT NOT NULL,
                        `qtyChange` REAL NOT NULL,
                        `reason` TEXT NOT NULL,
                        `kind` TEXT NOT NULL,
                        `unitCostSnapshotSantim` INTEGER,
                        `recordedByWorkerId` INTEGER,
                        `updatedAt` INTEGER NOT NULL,
                        `isSynced` INTEGER NOT NULL,
                        `isDeleted` INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO `adjustments_new` (
                        id, uuid, dateEpochMillis, businessDate, createdAt,
                        locationCode, productId, itemDescription, qtyChange, reason, kind,
                        unitCostSnapshotSantim, recordedByWorkerId,
                        updatedAt, isSynced, isDeleted
                    )
                    SELECT
                        id, uuid, dateEpochMillis, $bDate, dateEpochMillis,
                        locationCode, productId, itemDescription, qtyChange, reason,
                        ${V3Conversion.sqlAdjustmentKind("reason")},
                        NULL, recordedByWorkerId,
                        updatedAt, isSynced, isDeleted
                    FROM adjustments
                """.trimIndent())
                db.execSQL("DROP TABLE adjustments")
                db.execSQL("ALTER TABLE adjustments_new RENAME TO adjustments")

                // 12. debt_payments
                db.execSQL("""
                    CREATE TABLE `debt_payments_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `uuid` TEXT NOT NULL,
                        `dateEpochMillis` INTEGER NOT NULL,
                        `businessDate` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `partyId` INTEGER NOT NULL,
                        `amountSantim` INTEGER NOT NULL,
                        `paymentMethod` TEXT NOT NULL,
                        `locationCode` TEXT,
                        `paidFromDrawer` TEXT,
                        `isWriteOff` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `recordedByWorkerId` INTEGER,
                        `updatedAt` INTEGER NOT NULL,
                        `isSynced` INTEGER NOT NULL,
                        `isDeleted` INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO `debt_payments_new` (
                        id, uuid, dateEpochMillis, businessDate, createdAt,
                        partyId, amountSantim, paymentMethod, locationCode, paidFromDrawer,
                        isWriteOff, note, recordedByWorkerId, updatedAt, isSynced, isDeleted
                    )
                    SELECT
                        id, uuid, dateEpochMillis, $bDate, dateEpochMillis,
                        partyId, ${V3Conversion.sqlBirrToSantim("amount")},
                        paymentMethod, locationCode, locationCode,
                        0, note, recordedByWorkerId, updatedAt, isSynced, isDeleted
                    FROM debt_payments
                """.trimIndent())
                db.execSQL("DROP TABLE debt_payments")
                db.execSQL("ALTER TABLE debt_payments_new RENAME TO debt_payments")

                // 13. expenses
                db.execSQL("""
                    CREATE TABLE `expenses_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `uuid` TEXT NOT NULL,
                        `dateEpochMillis` INTEGER NOT NULL,
                        `businessDate` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `category` TEXT NOT NULL,
                        `locationCode` TEXT NOT NULL,
                        `paidFromDrawer` TEXT,
                        `description` TEXT NOT NULL,
                        `amountSantim` INTEGER NOT NULL,
                        `paymentMethod` TEXT NOT NULL,
                        `paidTo` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `isSynced` INTEGER NOT NULL,
                        `isDeleted` INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO `expenses_new` (
                        id, uuid, dateEpochMillis, businessDate, createdAt,
                        category, locationCode, paidFromDrawer, description,
                        amountSantim, paymentMethod, paidTo,
                        updatedAt, isSynced, isDeleted
                    )
                    SELECT
                        id, uuid, dateEpochMillis, $bDate, dateEpochMillis,
                        category, locationCode, locationCode, description,
                        ${V3Conversion.sqlBirrToSantim("amount")},
                        paymentMethod, paidTo,
                        updatedAt, isSynced, isDeleted
                    FROM expenses
                """.trimIndent())
                db.execSQL("DROP TABLE expenses")
                db.execSQL("ALTER TABLE expenses_new RENAME TO expenses")

                // 14. worker_pay
                db.execSQL("""
                    CREATE TABLE `worker_pay_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `uuid` TEXT NOT NULL,
                        `dateEpochMillis` INTEGER NOT NULL,
                        `businessDate` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `workerId` INTEGER NOT NULL,
                        `payType` TEXT NOT NULL,
                        `amountPaidSantim` INTEGER NOT NULL,
                        `usedStandardAmount` INTEGER NOT NULL,
                        `paymentMethod` TEXT NOT NULL,
                        `paidFromDrawer` TEXT,
                        `note` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `isSynced` INTEGER NOT NULL,
                        `isDeleted` INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO `worker_pay_new` (
                        id, uuid, dateEpochMillis, businessDate, createdAt,
                        workerId, payType, amountPaidSantim, usedStandardAmount,
                        paymentMethod, paidFromDrawer, note,
                        updatedAt, isSynced, isDeleted
                    )
                    SELECT
                        id, uuid, dateEpochMillis, $bDate, dateEpochMillis,
                        workerId, payType,
                        ${V3Conversion.sqlBirrToSantim("amountPaid")},
                        usedStandardAmount, paymentMethod, NULL, note,
                        updatedAt, isSynced, isDeleted
                    FROM worker_pay
                """.trimIndent())
                db.execSQL("DROP TABLE worker_pay")
                db.execSQL("ALTER TABLE worker_pay_new RENAME TO worker_pay")

                // 15. daily_cash_closings
                db.execSQL("""
                    CREATE TABLE `daily_cash_closings_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `uuid` TEXT NOT NULL,
                        `dateEpochMillis` INTEGER NOT NULL,
                        `businessDate` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `locationCode` TEXT NOT NULL,
                        `closedByWorkerId` INTEGER NOT NULL,
                        `openingCashSantim` INTEGER NOT NULL,
                        `expectedCashSantim` INTEGER NOT NULL,
                        `digitalReceivedSantim` INTEGER NOT NULL,
                        `countedCashSantim` INTEGER NOT NULL,
                        `handedToOwnerSantim` INTEGER NOT NULL,
                        `varianceSantim` INTEGER NOT NULL,
                        `gapReason` TEXT NOT NULL,
                        `handedOverToOwner` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `isSynced` INTEGER NOT NULL,
                        `isDeleted` INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO `daily_cash_closings_new` (
                        id, uuid, dateEpochMillis, businessDate, createdAt,
                        locationCode, closedByWorkerId, openingCashSantim,
                        expectedCashSantim, digitalReceivedSantim, countedCashSantim,
                        handedToOwnerSantim, varianceSantim, gapReason,
                        handedOverToOwner, note, updatedAt, isSynced, isDeleted
                    )
                    SELECT
                        id, uuid, dateEpochMillis, $bDate, dateEpochMillis,
                        locationCode, closedByWorkerId, 0,
                        ${V3Conversion.sqlBirrToSantim("expectedCash")},
                        ${V3Conversion.sqlBirrToSantim("digitalReceived")},
                        ${V3Conversion.sqlBirrToSantim("countedCash")},
                        CASE WHEN handedOverToOwner = 1 THEN ${V3Conversion.sqlBirrToSantim("countedCash")} ELSE 0 END,
                        ${V3Conversion.sqlBirrToSantim("variance")},
                        '',
                        handedOverToOwner, note, updatedAt, isSynced, isDeleted
                    FROM daily_cash_closings
                """.trimIndent())
                db.execSQL("DROP TABLE daily_cash_closings")
                db.execSQL("ALTER TABLE daily_cash_closings_new RENAME TO daily_cash_closings")

                // 16-22. New v4 tables
                createNewV4Tables(db)

                // Seed initial recipe_versions for existing MADE products so historical recipes are preserved
                db.execSQL("""
                    INSERT INTO `recipe_versions` (
                        productId, effectiveFromDate, cottonGramsPerUnit, clothKind,
                        mmPerCover, sellingPriceSantim, note, createdAt
                    )
                    SELECT
                        id,
                        '${V3Conversion.DEFAULT_RECIPE_DATE}',
                        COALESCE(cottonGramsPerUnit, 0),
                        COALESCE(clothKind, 'CLOTH_WHITE'),
                        COALESCE(mmPerCover, 500),
                        sellingPriceSantim,
                        'Migrated from v3 product',
                        updatedAt
                    FROM products
                    WHERE type = 'MADE' AND isDeleted = 0
                """.trimIndent())
            }
        }

        internal fun createNewV4Tables(db: SupportSQLiteDatabase) {
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS `batch_allocations` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `sourceType` TEXT NOT NULL,
                    `sourceBatchId` INTEGER NOT NULL,
                    `targetType` TEXT NOT NULL,
                    `targetId` INTEGER NOT NULL,
                    `qtyGrams` INTEGER NOT NULL,
                    `qtyMm` INTEGER NOT NULL,
                    `qtyUnits` REAL NOT NULL,
                    `costSantim` INTEGER NOT NULL,
                    `businessDate` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL
                )
            """.trimIndent())
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_batch_allocations_sourceType_sourceBatchId` ON `batch_allocations` (`sourceType`, `sourceBatchId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_batch_allocations_targetType_targetId` ON `batch_allocations` (`targetType`, `targetId`)")

            db.execSQL("""
                CREATE TABLE IF NOT EXISTS `recipe_versions` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `productId` INTEGER NOT NULL,
                    `effectiveFromDate` TEXT NOT NULL,
                    `cottonGramsPerUnit` INTEGER NOT NULL,
                    `clothKind` TEXT NOT NULL,
                    `mmPerCover` INTEGER NOT NULL,
                    `sellingPriceSantim` INTEGER NOT NULL,
                    `note` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL
                )
            """.trimIndent())
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_recipe_versions_productId_effectiveFromDate` ON `recipe_versions` (`productId`, `effectiveFromDate`)")

            db.execSQL("""
                CREATE TABLE IF NOT EXISTS `work_events` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `jobType` TEXT NOT NULL,
                    `jobId` INTEGER NOT NULL,
                    `eventType` TEXT NOT NULL,
                    `workerId` INTEGER NOT NULL,
                    `businessDate` TEXT NOT NULL,
                    `materialKind` TEXT,
                    `clothMm` INTEGER NOT NULL,
                    `clothGrams` INTEGER NOT NULL,
                    `cottonGrams` INTEGER NOT NULL,
                    `coversQty` REAL NOT NULL,
                    `goodQty` REAL NOT NULL,
                    `badQty` REAL NOT NULL,
                    `note` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    `isDeleted` INTEGER NOT NULL
                )
            """.trimIndent())
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_events_jobType_jobId` ON `work_events` (`jobType`, `jobId`)")

            db.execSQL("""
                CREATE TABLE IF NOT EXISTS `count_sessions` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `businessDate` TEXT NOT NULL,
                    `locationCode` TEXT NOT NULL,
                    `countedByNote` TEXT NOT NULL,
                    `expectedCashSantim` INTEGER NOT NULL,
                    `actualCashSantim` INTEGER NOT NULL,
                    `digitalReceivedSantim` INTEGER NOT NULL,
                    `gapSantim` INTEGER NOT NULL,
                    `gapReason` TEXT NOT NULL,
                    `status` TEXT NOT NULL,
                    `note` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    `isDeleted` INTEGER NOT NULL
                )
            """.trimIndent())

            db.execSQL("""
                CREATE TABLE IF NOT EXISTS `count_session_lines` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `sessionId` INTEGER NOT NULL,
                    `productId` INTEGER,
                    `itemDescription` TEXT NOT NULL,
                    `lastCountQty` REAL NOT NULL,
                    `receivedQty` REAL NOT NULL,
                    `sentBackQty` REAL NOT NULL,
                    `damagedQty` REAL NOT NULL,
                    `recordedSalesQty` REAL NOT NULL,
                    `countedQty` REAL NOT NULL,
                    `unrecordedSalesQty` REAL NOT NULL,
                    `unitPriceSantim` INTEGER NOT NULL,
                    `unitCostSantim` INTEGER,
                    `note` TEXT NOT NULL
                )
            """.trimIndent())
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_count_session_lines_sessionId` ON `count_session_lines` (`sessionId`)")

            db.execSQL("""
                CREATE TABLE IF NOT EXISTS `edit_history` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `tableName` TEXT NOT NULL,
                    `recordId` INTEGER NOT NULL,
                    `action` TEXT NOT NULL,
                    `summary` TEXT NOT NULL,
                    `beforeJson` TEXT NOT NULL,
                    `afterJson` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL
                )
            """.trimIndent())
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_edit_history_tableName_recordId` ON `edit_history` (`tableName`, `recordId`)")

            db.execSQL("""
                CREATE TABLE IF NOT EXISTS `drawer_events` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `businessDate` TEXT NOT NULL,
                    `locationCode` TEXT NOT NULL,
                    `eventType` TEXT NOT NULL,
                    `amountSantim` INTEGER NOT NULL,
                    `note` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    `isDeleted` INTEGER NOT NULL
                )
            """.trimIndent())
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_drawer_events_locationCode_businessDate` ON `drawer_events` (`locationCode`, `businessDate`)")
        }
    }
}

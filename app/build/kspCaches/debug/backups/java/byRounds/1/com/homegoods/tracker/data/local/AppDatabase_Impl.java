package com.homegoods.tracker.data.local;

import androidx.annotation.NonNull;
import androidx.room.DatabaseConfiguration;
import androidx.room.InvalidationTracker;
import androidx.room.RoomDatabase;
import androidx.room.RoomOpenHelper;
import androidx.room.migration.AutoMigrationSpec;
import androidx.room.migration.Migration;
import androidx.room.util.DBUtil;
import androidx.room.util.TableInfo;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.sqlite.db.SupportSQLiteOpenHelper;
import com.homegoods.tracker.data.local.dao.AdjustmentDao;
import com.homegoods.tracker.data.local.dao.AdjustmentDao_Impl;
import com.homegoods.tracker.data.local.dao.DailyCashClosingDao;
import com.homegoods.tracker.data.local.dao.DailyCashClosingDao_Impl;
import com.homegoods.tracker.data.local.dao.DebtPaymentDao;
import com.homegoods.tracker.data.local.dao.DebtPaymentDao_Impl;
import com.homegoods.tracker.data.local.dao.ExpenseDao;
import com.homegoods.tracker.data.local.dao.ExpenseDao_Impl;
import com.homegoods.tracker.data.local.dao.MaterialDao;
import com.homegoods.tracker.data.local.dao.MaterialDao_Impl;
import com.homegoods.tracker.data.local.dao.PartyDao;
import com.homegoods.tracker.data.local.dao.PartyDao_Impl;
import com.homegoods.tracker.data.local.dao.ProductDao;
import com.homegoods.tracker.data.local.dao.ProductDao_Impl;
import com.homegoods.tracker.data.local.dao.ProductionDao;
import com.homegoods.tracker.data.local.dao.ProductionDao_Impl;
import com.homegoods.tracker.data.local.dao.PurchaseDao;
import com.homegoods.tracker.data.local.dao.PurchaseDao_Impl;
import com.homegoods.tracker.data.local.dao.SaleDao;
import com.homegoods.tracker.data.local.dao.SaleDao_Impl;
import com.homegoods.tracker.data.local.dao.SettingsDao;
import com.homegoods.tracker.data.local.dao.SettingsDao_Impl;
import com.homegoods.tracker.data.local.dao.SewingDao;
import com.homegoods.tracker.data.local.dao.SewingDao_Impl;
import com.homegoods.tracker.data.local.dao.TransferDao;
import com.homegoods.tracker.data.local.dao.TransferDao_Impl;
import com.homegoods.tracker.data.local.dao.WorkerDao;
import com.homegoods.tracker.data.local.dao.WorkerDao_Impl;
import com.homegoods.tracker.data.local.dao.WorkerPayDao;
import com.homegoods.tracker.data.local.dao.WorkerPayDao_Impl;
import java.lang.Class;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.processing.Generated;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class AppDatabase_Impl extends AppDatabase {
  private volatile SettingsDao _settingsDao;

  private volatile WorkerDao _workerDao;

  private volatile ProductDao _productDao;

  private volatile PartyDao _partyDao;

  private volatile SaleDao _saleDao;

  private volatile MaterialDao _materialDao;

  private volatile PurchaseDao _purchaseDao;

  private volatile SewingDao _sewingDao;

  private volatile ProductionDao _productionDao;

  private volatile TransferDao _transferDao;

  private volatile AdjustmentDao _adjustmentDao;

  private volatile DebtPaymentDao _debtPaymentDao;

  private volatile ExpenseDao _expenseDao;

  private volatile WorkerPayDao _workerPayDao;

  private volatile DailyCashClosingDao _dailyCashClosingDao;

  @Override
  @NonNull
  protected SupportSQLiteOpenHelper createOpenHelper(@NonNull final DatabaseConfiguration config) {
    final SupportSQLiteOpenHelper.Callback _openCallback = new RoomOpenHelper(config, new RoomOpenHelper.Delegate(1) {
      @Override
      public void createAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `app_settings` (`id` INTEGER NOT NULL, `businessName` TEXT NOT NULL, `storageName` TEXT NOT NULL, `shop1Name` TEXT NOT NULL, `shop2Name` TEXT NOT NULL, `generalExpenseName` TEXT NOT NULL, `dailyExtraBirr` REAL NOT NULL, `monthlyExtraBirr` REAL NOT NULL, `currencySymbol` TEXT NOT NULL, `syncEnabled` INTEGER NOT NULL, `lastSyncedAt` INTEGER, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))");
        db.execSQL("CREATE TABLE IF NOT EXISTS `workers` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `name` TEXT NOT NULL, `role` TEXT NOT NULL, `assignedLocation` TEXT, `ratePerPiece` REAL NOT NULL, `baseMonthlySalary` REAL NOT NULL, `monthsWorked` REAL NOT NULL, `pinHash` TEXT NOT NULL, `pinSalt` TEXT NOT NULL, `isActive` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `isSynced` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL)");
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_workers_name` ON `workers` (`name`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `products` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `name` TEXT NOT NULL, `category` TEXT NOT NULL, `type` TEXT NOT NULL, `sellingPrice` REAL NOT NULL, `manualCost` REAL, `lowStockLevel` REAL, `shop1TargetQty` REAL, `shop2TargetQty` REAL, `isActive` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `isSynced` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL)");
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_products_name` ON `products` (`name`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `parties` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `name` TEXT NOT NULL, `type` TEXT NOT NULL, `phone` TEXT NOT NULL, `openingBalance` REAL NOT NULL, `note` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `isSynced` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL)");
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_parties_name` ON `parties` (`name`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `sales` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `receiptNumber` TEXT NOT NULL, `dateEpochMillis` INTEGER NOT NULL, `locationCode` TEXT NOT NULL, `productId` INTEGER NOT NULL, `qty` REAL NOT NULL, `customPrice` REAL, `priceUsed` REAL NOT NULL, `unitCostSnapshot` REAL NOT NULL, `customerId` INTEGER, `paidAmount` REAL NOT NULL, `recordedByWorkerId` INTEGER, `note` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `isSynced` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `materials` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `dateEpochMillis` INTEGER NOT NULL, `materialKind` TEXT NOT NULL, `qty` REAL NOT NULL, `totalCost` REAL NOT NULL, `supplierId` INTEGER, `paidNow` REAL NOT NULL, `note` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `isSynced` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `purchases` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `dateEpochMillis` INTEGER NOT NULL, `productId` INTEGER NOT NULL, `qty` REAL NOT NULL, `totalCost` REAL NOT NULL, `receivedAtLocationCode` TEXT NOT NULL, `supplierId` INTEGER, `paidNow` REAL NOT NULL, `note` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `isSynced` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `sewing` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `dateEpochMillis` INTEGER NOT NULL, `workerId` INTEGER NOT NULL, `clothGivenMeters` REAL NOT NULL, `coversReturned` REAL NOT NULL, `ratePerPieceUsed` REAL NOT NULL, `note` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `isSynced` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `production` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `dateEpochMillis` INTEGER NOT NULL, `workerId` INTEGER NOT NULL, `productId` INTEGER NOT NULL, `coversGiven` REAL NOT NULL, `cottonGivenKg` REAL NOT NULL, `pillowsMade` REAL NOT NULL, `ratePerPieceUsed` REAL NOT NULL, `note` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `isSynced` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `transfers` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `dateEpochMillis` INTEGER NOT NULL, `productId` INTEGER NOT NULL, `fromLocationCode` TEXT NOT NULL, `toLocationCode` TEXT NOT NULL, `qty` REAL NOT NULL, `recordedByWorkerId` INTEGER, `note` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `isSynced` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `adjustments` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `dateEpochMillis` INTEGER NOT NULL, `locationCode` TEXT NOT NULL, `productId` INTEGER NOT NULL, `qtyChange` REAL NOT NULL, `reason` TEXT NOT NULL, `recordedByWorkerId` INTEGER, `updatedAt` INTEGER NOT NULL, `isSynced` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `debt_payments` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `dateEpochMillis` INTEGER NOT NULL, `partyId` INTEGER NOT NULL, `amount` REAL NOT NULL, `locationCode` TEXT, `note` TEXT NOT NULL, `recordedByWorkerId` INTEGER, `updatedAt` INTEGER NOT NULL, `isSynced` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `expenses` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `dateEpochMillis` INTEGER NOT NULL, `category` TEXT NOT NULL, `locationCode` TEXT NOT NULL, `description` TEXT NOT NULL, `amount` REAL NOT NULL, `paidTo` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `isSynced` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `worker_pay` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `dateEpochMillis` INTEGER NOT NULL, `workerId` INTEGER NOT NULL, `payType` TEXT NOT NULL, `amountPaid` REAL NOT NULL, `usedStandardAmount` INTEGER NOT NULL, `note` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `isSynced` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `daily_cash_closings` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `dateEpochMillis` INTEGER NOT NULL, `locationCode` TEXT NOT NULL, `closedByWorkerId` INTEGER NOT NULL, `expectedCash` REAL NOT NULL, `countedCash` REAL NOT NULL, `variance` REAL NOT NULL, `note` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `isSynced` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)");
        db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '820a2121129ec2e7919991a421ed769e')");
      }

      @Override
      public void dropAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("DROP TABLE IF EXISTS `app_settings`");
        db.execSQL("DROP TABLE IF EXISTS `workers`");
        db.execSQL("DROP TABLE IF EXISTS `products`");
        db.execSQL("DROP TABLE IF EXISTS `parties`");
        db.execSQL("DROP TABLE IF EXISTS `sales`");
        db.execSQL("DROP TABLE IF EXISTS `materials`");
        db.execSQL("DROP TABLE IF EXISTS `purchases`");
        db.execSQL("DROP TABLE IF EXISTS `sewing`");
        db.execSQL("DROP TABLE IF EXISTS `production`");
        db.execSQL("DROP TABLE IF EXISTS `transfers`");
        db.execSQL("DROP TABLE IF EXISTS `adjustments`");
        db.execSQL("DROP TABLE IF EXISTS `debt_payments`");
        db.execSQL("DROP TABLE IF EXISTS `expenses`");
        db.execSQL("DROP TABLE IF EXISTS `worker_pay`");
        db.execSQL("DROP TABLE IF EXISTS `daily_cash_closings`");
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onDestructiveMigration(db);
          }
        }
      }

      @Override
      public void onCreate(@NonNull final SupportSQLiteDatabase db) {
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onCreate(db);
          }
        }
      }

      @Override
      public void onOpen(@NonNull final SupportSQLiteDatabase db) {
        mDatabase = db;
        internalInitInvalidationTracker(db);
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onOpen(db);
          }
        }
      }

      @Override
      public void onPreMigrate(@NonNull final SupportSQLiteDatabase db) {
        DBUtil.dropFtsSyncTriggers(db);
      }

      @Override
      public void onPostMigrate(@NonNull final SupportSQLiteDatabase db) {
      }

      @Override
      @NonNull
      public RoomOpenHelper.ValidationResult onValidateSchema(
          @NonNull final SupportSQLiteDatabase db) {
        final HashMap<String, TableInfo.Column> _columnsAppSettings = new HashMap<String, TableInfo.Column>(12);
        _columnsAppSettings.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAppSettings.put("businessName", new TableInfo.Column("businessName", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAppSettings.put("storageName", new TableInfo.Column("storageName", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAppSettings.put("shop1Name", new TableInfo.Column("shop1Name", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAppSettings.put("shop2Name", new TableInfo.Column("shop2Name", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAppSettings.put("generalExpenseName", new TableInfo.Column("generalExpenseName", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAppSettings.put("dailyExtraBirr", new TableInfo.Column("dailyExtraBirr", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAppSettings.put("monthlyExtraBirr", new TableInfo.Column("monthlyExtraBirr", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAppSettings.put("currencySymbol", new TableInfo.Column("currencySymbol", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAppSettings.put("syncEnabled", new TableInfo.Column("syncEnabled", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAppSettings.put("lastSyncedAt", new TableInfo.Column("lastSyncedAt", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAppSettings.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysAppSettings = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesAppSettings = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoAppSettings = new TableInfo("app_settings", _columnsAppSettings, _foreignKeysAppSettings, _indicesAppSettings);
        final TableInfo _existingAppSettings = TableInfo.read(db, "app_settings");
        if (!_infoAppSettings.equals(_existingAppSettings)) {
          return new RoomOpenHelper.ValidationResult(false, "app_settings(com.homegoods.tracker.data.local.entity.AppSettingsEntity).\n"
                  + " Expected:\n" + _infoAppSettings + "\n"
                  + " Found:\n" + _existingAppSettings);
        }
        final HashMap<String, TableInfo.Column> _columnsWorkers = new HashMap<String, TableInfo.Column>(14);
        _columnsWorkers.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWorkers.put("uuid", new TableInfo.Column("uuid", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWorkers.put("name", new TableInfo.Column("name", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWorkers.put("role", new TableInfo.Column("role", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWorkers.put("assignedLocation", new TableInfo.Column("assignedLocation", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWorkers.put("ratePerPiece", new TableInfo.Column("ratePerPiece", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWorkers.put("baseMonthlySalary", new TableInfo.Column("baseMonthlySalary", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWorkers.put("monthsWorked", new TableInfo.Column("monthsWorked", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWorkers.put("pinHash", new TableInfo.Column("pinHash", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWorkers.put("pinSalt", new TableInfo.Column("pinSalt", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWorkers.put("isActive", new TableInfo.Column("isActive", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWorkers.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWorkers.put("isSynced", new TableInfo.Column("isSynced", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWorkers.put("isDeleted", new TableInfo.Column("isDeleted", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysWorkers = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesWorkers = new HashSet<TableInfo.Index>(1);
        _indicesWorkers.add(new TableInfo.Index("index_workers_name", true, Arrays.asList("name"), Arrays.asList("ASC")));
        final TableInfo _infoWorkers = new TableInfo("workers", _columnsWorkers, _foreignKeysWorkers, _indicesWorkers);
        final TableInfo _existingWorkers = TableInfo.read(db, "workers");
        if (!_infoWorkers.equals(_existingWorkers)) {
          return new RoomOpenHelper.ValidationResult(false, "workers(com.homegoods.tracker.data.local.entity.WorkerEntity).\n"
                  + " Expected:\n" + _infoWorkers + "\n"
                  + " Found:\n" + _existingWorkers);
        }
        final HashMap<String, TableInfo.Column> _columnsProducts = new HashMap<String, TableInfo.Column>(14);
        _columnsProducts.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsProducts.put("uuid", new TableInfo.Column("uuid", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsProducts.put("name", new TableInfo.Column("name", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsProducts.put("category", new TableInfo.Column("category", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsProducts.put("type", new TableInfo.Column("type", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsProducts.put("sellingPrice", new TableInfo.Column("sellingPrice", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsProducts.put("manualCost", new TableInfo.Column("manualCost", "REAL", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsProducts.put("lowStockLevel", new TableInfo.Column("lowStockLevel", "REAL", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsProducts.put("shop1TargetQty", new TableInfo.Column("shop1TargetQty", "REAL", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsProducts.put("shop2TargetQty", new TableInfo.Column("shop2TargetQty", "REAL", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsProducts.put("isActive", new TableInfo.Column("isActive", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsProducts.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsProducts.put("isSynced", new TableInfo.Column("isSynced", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsProducts.put("isDeleted", new TableInfo.Column("isDeleted", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysProducts = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesProducts = new HashSet<TableInfo.Index>(1);
        _indicesProducts.add(new TableInfo.Index("index_products_name", true, Arrays.asList("name"), Arrays.asList("ASC")));
        final TableInfo _infoProducts = new TableInfo("products", _columnsProducts, _foreignKeysProducts, _indicesProducts);
        final TableInfo _existingProducts = TableInfo.read(db, "products");
        if (!_infoProducts.equals(_existingProducts)) {
          return new RoomOpenHelper.ValidationResult(false, "products(com.homegoods.tracker.data.local.entity.ProductEntity).\n"
                  + " Expected:\n" + _infoProducts + "\n"
                  + " Found:\n" + _existingProducts);
        }
        final HashMap<String, TableInfo.Column> _columnsParties = new HashMap<String, TableInfo.Column>(10);
        _columnsParties.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsParties.put("uuid", new TableInfo.Column("uuid", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsParties.put("name", new TableInfo.Column("name", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsParties.put("type", new TableInfo.Column("type", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsParties.put("phone", new TableInfo.Column("phone", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsParties.put("openingBalance", new TableInfo.Column("openingBalance", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsParties.put("note", new TableInfo.Column("note", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsParties.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsParties.put("isSynced", new TableInfo.Column("isSynced", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsParties.put("isDeleted", new TableInfo.Column("isDeleted", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysParties = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesParties = new HashSet<TableInfo.Index>(1);
        _indicesParties.add(new TableInfo.Index("index_parties_name", true, Arrays.asList("name"), Arrays.asList("ASC")));
        final TableInfo _infoParties = new TableInfo("parties", _columnsParties, _foreignKeysParties, _indicesParties);
        final TableInfo _existingParties = TableInfo.read(db, "parties");
        if (!_infoParties.equals(_existingParties)) {
          return new RoomOpenHelper.ValidationResult(false, "parties(com.homegoods.tracker.data.local.entity.PartyEntity).\n"
                  + " Expected:\n" + _infoParties + "\n"
                  + " Found:\n" + _existingParties);
        }
        final HashMap<String, TableInfo.Column> _columnsSales = new HashMap<String, TableInfo.Column>(17);
        _columnsSales.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSales.put("uuid", new TableInfo.Column("uuid", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSales.put("receiptNumber", new TableInfo.Column("receiptNumber", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSales.put("dateEpochMillis", new TableInfo.Column("dateEpochMillis", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSales.put("locationCode", new TableInfo.Column("locationCode", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSales.put("productId", new TableInfo.Column("productId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSales.put("qty", new TableInfo.Column("qty", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSales.put("customPrice", new TableInfo.Column("customPrice", "REAL", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSales.put("priceUsed", new TableInfo.Column("priceUsed", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSales.put("unitCostSnapshot", new TableInfo.Column("unitCostSnapshot", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSales.put("customerId", new TableInfo.Column("customerId", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSales.put("paidAmount", new TableInfo.Column("paidAmount", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSales.put("recordedByWorkerId", new TableInfo.Column("recordedByWorkerId", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSales.put("note", new TableInfo.Column("note", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSales.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSales.put("isSynced", new TableInfo.Column("isSynced", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSales.put("isDeleted", new TableInfo.Column("isDeleted", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysSales = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesSales = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoSales = new TableInfo("sales", _columnsSales, _foreignKeysSales, _indicesSales);
        final TableInfo _existingSales = TableInfo.read(db, "sales");
        if (!_infoSales.equals(_existingSales)) {
          return new RoomOpenHelper.ValidationResult(false, "sales(com.homegoods.tracker.data.local.entity.SaleEntity).\n"
                  + " Expected:\n" + _infoSales + "\n"
                  + " Found:\n" + _existingSales);
        }
        final HashMap<String, TableInfo.Column> _columnsMaterials = new HashMap<String, TableInfo.Column>(12);
        _columnsMaterials.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMaterials.put("uuid", new TableInfo.Column("uuid", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMaterials.put("dateEpochMillis", new TableInfo.Column("dateEpochMillis", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMaterials.put("materialKind", new TableInfo.Column("materialKind", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMaterials.put("qty", new TableInfo.Column("qty", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMaterials.put("totalCost", new TableInfo.Column("totalCost", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMaterials.put("supplierId", new TableInfo.Column("supplierId", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMaterials.put("paidNow", new TableInfo.Column("paidNow", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMaterials.put("note", new TableInfo.Column("note", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMaterials.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMaterials.put("isSynced", new TableInfo.Column("isSynced", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMaterials.put("isDeleted", new TableInfo.Column("isDeleted", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysMaterials = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesMaterials = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoMaterials = new TableInfo("materials", _columnsMaterials, _foreignKeysMaterials, _indicesMaterials);
        final TableInfo _existingMaterials = TableInfo.read(db, "materials");
        if (!_infoMaterials.equals(_existingMaterials)) {
          return new RoomOpenHelper.ValidationResult(false, "materials(com.homegoods.tracker.data.local.entity.MaterialPurchaseEntity).\n"
                  + " Expected:\n" + _infoMaterials + "\n"
                  + " Found:\n" + _existingMaterials);
        }
        final HashMap<String, TableInfo.Column> _columnsPurchases = new HashMap<String, TableInfo.Column>(13);
        _columnsPurchases.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPurchases.put("uuid", new TableInfo.Column("uuid", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPurchases.put("dateEpochMillis", new TableInfo.Column("dateEpochMillis", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPurchases.put("productId", new TableInfo.Column("productId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPurchases.put("qty", new TableInfo.Column("qty", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPurchases.put("totalCost", new TableInfo.Column("totalCost", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPurchases.put("receivedAtLocationCode", new TableInfo.Column("receivedAtLocationCode", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPurchases.put("supplierId", new TableInfo.Column("supplierId", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPurchases.put("paidNow", new TableInfo.Column("paidNow", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPurchases.put("note", new TableInfo.Column("note", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPurchases.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPurchases.put("isSynced", new TableInfo.Column("isSynced", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPurchases.put("isDeleted", new TableInfo.Column("isDeleted", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysPurchases = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesPurchases = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoPurchases = new TableInfo("purchases", _columnsPurchases, _foreignKeysPurchases, _indicesPurchases);
        final TableInfo _existingPurchases = TableInfo.read(db, "purchases");
        if (!_infoPurchases.equals(_existingPurchases)) {
          return new RoomOpenHelper.ValidationResult(false, "purchases(com.homegoods.tracker.data.local.entity.ProductPurchaseEntity).\n"
                  + " Expected:\n" + _infoPurchases + "\n"
                  + " Found:\n" + _existingPurchases);
        }
        final HashMap<String, TableInfo.Column> _columnsSewing = new HashMap<String, TableInfo.Column>(11);
        _columnsSewing.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSewing.put("uuid", new TableInfo.Column("uuid", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSewing.put("dateEpochMillis", new TableInfo.Column("dateEpochMillis", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSewing.put("workerId", new TableInfo.Column("workerId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSewing.put("clothGivenMeters", new TableInfo.Column("clothGivenMeters", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSewing.put("coversReturned", new TableInfo.Column("coversReturned", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSewing.put("ratePerPieceUsed", new TableInfo.Column("ratePerPieceUsed", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSewing.put("note", new TableInfo.Column("note", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSewing.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSewing.put("isSynced", new TableInfo.Column("isSynced", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSewing.put("isDeleted", new TableInfo.Column("isDeleted", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysSewing = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesSewing = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoSewing = new TableInfo("sewing", _columnsSewing, _foreignKeysSewing, _indicesSewing);
        final TableInfo _existingSewing = TableInfo.read(db, "sewing");
        if (!_infoSewing.equals(_existingSewing)) {
          return new RoomOpenHelper.ValidationResult(false, "sewing(com.homegoods.tracker.data.local.entity.SewingEntity).\n"
                  + " Expected:\n" + _infoSewing + "\n"
                  + " Found:\n" + _existingSewing);
        }
        final HashMap<String, TableInfo.Column> _columnsProduction = new HashMap<String, TableInfo.Column>(13);
        _columnsProduction.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsProduction.put("uuid", new TableInfo.Column("uuid", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsProduction.put("dateEpochMillis", new TableInfo.Column("dateEpochMillis", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsProduction.put("workerId", new TableInfo.Column("workerId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsProduction.put("productId", new TableInfo.Column("productId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsProduction.put("coversGiven", new TableInfo.Column("coversGiven", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsProduction.put("cottonGivenKg", new TableInfo.Column("cottonGivenKg", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsProduction.put("pillowsMade", new TableInfo.Column("pillowsMade", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsProduction.put("ratePerPieceUsed", new TableInfo.Column("ratePerPieceUsed", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsProduction.put("note", new TableInfo.Column("note", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsProduction.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsProduction.put("isSynced", new TableInfo.Column("isSynced", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsProduction.put("isDeleted", new TableInfo.Column("isDeleted", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysProduction = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesProduction = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoProduction = new TableInfo("production", _columnsProduction, _foreignKeysProduction, _indicesProduction);
        final TableInfo _existingProduction = TableInfo.read(db, "production");
        if (!_infoProduction.equals(_existingProduction)) {
          return new RoomOpenHelper.ValidationResult(false, "production(com.homegoods.tracker.data.local.entity.ProductionEntity).\n"
                  + " Expected:\n" + _infoProduction + "\n"
                  + " Found:\n" + _existingProduction);
        }
        final HashMap<String, TableInfo.Column> _columnsTransfers = new HashMap<String, TableInfo.Column>(12);
        _columnsTransfers.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTransfers.put("uuid", new TableInfo.Column("uuid", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTransfers.put("dateEpochMillis", new TableInfo.Column("dateEpochMillis", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTransfers.put("productId", new TableInfo.Column("productId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTransfers.put("fromLocationCode", new TableInfo.Column("fromLocationCode", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTransfers.put("toLocationCode", new TableInfo.Column("toLocationCode", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTransfers.put("qty", new TableInfo.Column("qty", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTransfers.put("recordedByWorkerId", new TableInfo.Column("recordedByWorkerId", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTransfers.put("note", new TableInfo.Column("note", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTransfers.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTransfers.put("isSynced", new TableInfo.Column("isSynced", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTransfers.put("isDeleted", new TableInfo.Column("isDeleted", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysTransfers = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesTransfers = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoTransfers = new TableInfo("transfers", _columnsTransfers, _foreignKeysTransfers, _indicesTransfers);
        final TableInfo _existingTransfers = TableInfo.read(db, "transfers");
        if (!_infoTransfers.equals(_existingTransfers)) {
          return new RoomOpenHelper.ValidationResult(false, "transfers(com.homegoods.tracker.data.local.entity.TransferEntity).\n"
                  + " Expected:\n" + _infoTransfers + "\n"
                  + " Found:\n" + _existingTransfers);
        }
        final HashMap<String, TableInfo.Column> _columnsAdjustments = new HashMap<String, TableInfo.Column>(11);
        _columnsAdjustments.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAdjustments.put("uuid", new TableInfo.Column("uuid", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAdjustments.put("dateEpochMillis", new TableInfo.Column("dateEpochMillis", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAdjustments.put("locationCode", new TableInfo.Column("locationCode", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAdjustments.put("productId", new TableInfo.Column("productId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAdjustments.put("qtyChange", new TableInfo.Column("qtyChange", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAdjustments.put("reason", new TableInfo.Column("reason", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAdjustments.put("recordedByWorkerId", new TableInfo.Column("recordedByWorkerId", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAdjustments.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAdjustments.put("isSynced", new TableInfo.Column("isSynced", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAdjustments.put("isDeleted", new TableInfo.Column("isDeleted", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysAdjustments = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesAdjustments = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoAdjustments = new TableInfo("adjustments", _columnsAdjustments, _foreignKeysAdjustments, _indicesAdjustments);
        final TableInfo _existingAdjustments = TableInfo.read(db, "adjustments");
        if (!_infoAdjustments.equals(_existingAdjustments)) {
          return new RoomOpenHelper.ValidationResult(false, "adjustments(com.homegoods.tracker.data.local.entity.AdjustmentEntity).\n"
                  + " Expected:\n" + _infoAdjustments + "\n"
                  + " Found:\n" + _existingAdjustments);
        }
        final HashMap<String, TableInfo.Column> _columnsDebtPayments = new HashMap<String, TableInfo.Column>(11);
        _columnsDebtPayments.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDebtPayments.put("uuid", new TableInfo.Column("uuid", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDebtPayments.put("dateEpochMillis", new TableInfo.Column("dateEpochMillis", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDebtPayments.put("partyId", new TableInfo.Column("partyId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDebtPayments.put("amount", new TableInfo.Column("amount", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDebtPayments.put("locationCode", new TableInfo.Column("locationCode", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDebtPayments.put("note", new TableInfo.Column("note", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDebtPayments.put("recordedByWorkerId", new TableInfo.Column("recordedByWorkerId", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDebtPayments.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDebtPayments.put("isSynced", new TableInfo.Column("isSynced", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDebtPayments.put("isDeleted", new TableInfo.Column("isDeleted", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysDebtPayments = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesDebtPayments = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoDebtPayments = new TableInfo("debt_payments", _columnsDebtPayments, _foreignKeysDebtPayments, _indicesDebtPayments);
        final TableInfo _existingDebtPayments = TableInfo.read(db, "debt_payments");
        if (!_infoDebtPayments.equals(_existingDebtPayments)) {
          return new RoomOpenHelper.ValidationResult(false, "debt_payments(com.homegoods.tracker.data.local.entity.DebtPaymentEntity).\n"
                  + " Expected:\n" + _infoDebtPayments + "\n"
                  + " Found:\n" + _existingDebtPayments);
        }
        final HashMap<String, TableInfo.Column> _columnsExpenses = new HashMap<String, TableInfo.Column>(11);
        _columnsExpenses.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenses.put("uuid", new TableInfo.Column("uuid", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenses.put("dateEpochMillis", new TableInfo.Column("dateEpochMillis", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenses.put("category", new TableInfo.Column("category", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenses.put("locationCode", new TableInfo.Column("locationCode", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenses.put("description", new TableInfo.Column("description", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenses.put("amount", new TableInfo.Column("amount", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenses.put("paidTo", new TableInfo.Column("paidTo", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenses.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenses.put("isSynced", new TableInfo.Column("isSynced", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenses.put("isDeleted", new TableInfo.Column("isDeleted", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysExpenses = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesExpenses = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoExpenses = new TableInfo("expenses", _columnsExpenses, _foreignKeysExpenses, _indicesExpenses);
        final TableInfo _existingExpenses = TableInfo.read(db, "expenses");
        if (!_infoExpenses.equals(_existingExpenses)) {
          return new RoomOpenHelper.ValidationResult(false, "expenses(com.homegoods.tracker.data.local.entity.ExpenseEntity).\n"
                  + " Expected:\n" + _infoExpenses + "\n"
                  + " Found:\n" + _existingExpenses);
        }
        final HashMap<String, TableInfo.Column> _columnsWorkerPay = new HashMap<String, TableInfo.Column>(11);
        _columnsWorkerPay.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWorkerPay.put("uuid", new TableInfo.Column("uuid", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWorkerPay.put("dateEpochMillis", new TableInfo.Column("dateEpochMillis", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWorkerPay.put("workerId", new TableInfo.Column("workerId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWorkerPay.put("payType", new TableInfo.Column("payType", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWorkerPay.put("amountPaid", new TableInfo.Column("amountPaid", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWorkerPay.put("usedStandardAmount", new TableInfo.Column("usedStandardAmount", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWorkerPay.put("note", new TableInfo.Column("note", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWorkerPay.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWorkerPay.put("isSynced", new TableInfo.Column("isSynced", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWorkerPay.put("isDeleted", new TableInfo.Column("isDeleted", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysWorkerPay = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesWorkerPay = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoWorkerPay = new TableInfo("worker_pay", _columnsWorkerPay, _foreignKeysWorkerPay, _indicesWorkerPay);
        final TableInfo _existingWorkerPay = TableInfo.read(db, "worker_pay");
        if (!_infoWorkerPay.equals(_existingWorkerPay)) {
          return new RoomOpenHelper.ValidationResult(false, "worker_pay(com.homegoods.tracker.data.local.entity.WorkerPayEntity).\n"
                  + " Expected:\n" + _infoWorkerPay + "\n"
                  + " Found:\n" + _existingWorkerPay);
        }
        final HashMap<String, TableInfo.Column> _columnsDailyCashClosings = new HashMap<String, TableInfo.Column>(12);
        _columnsDailyCashClosings.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDailyCashClosings.put("uuid", new TableInfo.Column("uuid", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDailyCashClosings.put("dateEpochMillis", new TableInfo.Column("dateEpochMillis", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDailyCashClosings.put("locationCode", new TableInfo.Column("locationCode", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDailyCashClosings.put("closedByWorkerId", new TableInfo.Column("closedByWorkerId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDailyCashClosings.put("expectedCash", new TableInfo.Column("expectedCash", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDailyCashClosings.put("countedCash", new TableInfo.Column("countedCash", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDailyCashClosings.put("variance", new TableInfo.Column("variance", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDailyCashClosings.put("note", new TableInfo.Column("note", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDailyCashClosings.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDailyCashClosings.put("isSynced", new TableInfo.Column("isSynced", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDailyCashClosings.put("isDeleted", new TableInfo.Column("isDeleted", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysDailyCashClosings = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesDailyCashClosings = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoDailyCashClosings = new TableInfo("daily_cash_closings", _columnsDailyCashClosings, _foreignKeysDailyCashClosings, _indicesDailyCashClosings);
        final TableInfo _existingDailyCashClosings = TableInfo.read(db, "daily_cash_closings");
        if (!_infoDailyCashClosings.equals(_existingDailyCashClosings)) {
          return new RoomOpenHelper.ValidationResult(false, "daily_cash_closings(com.homegoods.tracker.data.local.entity.DailyCashClosingEntity).\n"
                  + " Expected:\n" + _infoDailyCashClosings + "\n"
                  + " Found:\n" + _existingDailyCashClosings);
        }
        return new RoomOpenHelper.ValidationResult(true, null);
      }
    }, "820a2121129ec2e7919991a421ed769e", "a4820606eda0f05fee1828f38afe33bf");
    final SupportSQLiteOpenHelper.Configuration _sqliteConfig = SupportSQLiteOpenHelper.Configuration.builder(config.context).name(config.name).callback(_openCallback).build();
    final SupportSQLiteOpenHelper _helper = config.sqliteOpenHelperFactory.create(_sqliteConfig);
    return _helper;
  }

  @Override
  @NonNull
  protected InvalidationTracker createInvalidationTracker() {
    final HashMap<String, String> _shadowTablesMap = new HashMap<String, String>(0);
    final HashMap<String, Set<String>> _viewTables = new HashMap<String, Set<String>>(0);
    return new InvalidationTracker(this, _shadowTablesMap, _viewTables, "app_settings","workers","products","parties","sales","materials","purchases","sewing","production","transfers","adjustments","debt_payments","expenses","worker_pay","daily_cash_closings");
  }

  @Override
  public void clearAllTables() {
    super.assertNotMainThread();
    final SupportSQLiteDatabase _db = super.getOpenHelper().getWritableDatabase();
    try {
      super.beginTransaction();
      _db.execSQL("DELETE FROM `app_settings`");
      _db.execSQL("DELETE FROM `workers`");
      _db.execSQL("DELETE FROM `products`");
      _db.execSQL("DELETE FROM `parties`");
      _db.execSQL("DELETE FROM `sales`");
      _db.execSQL("DELETE FROM `materials`");
      _db.execSQL("DELETE FROM `purchases`");
      _db.execSQL("DELETE FROM `sewing`");
      _db.execSQL("DELETE FROM `production`");
      _db.execSQL("DELETE FROM `transfers`");
      _db.execSQL("DELETE FROM `adjustments`");
      _db.execSQL("DELETE FROM `debt_payments`");
      _db.execSQL("DELETE FROM `expenses`");
      _db.execSQL("DELETE FROM `worker_pay`");
      _db.execSQL("DELETE FROM `daily_cash_closings`");
      super.setTransactionSuccessful();
    } finally {
      super.endTransaction();
      _db.query("PRAGMA wal_checkpoint(FULL)").close();
      if (!_db.inTransaction()) {
        _db.execSQL("VACUUM");
      }
    }
  }

  @Override
  @NonNull
  protected Map<Class<?>, List<Class<?>>> getRequiredTypeConverters() {
    final HashMap<Class<?>, List<Class<?>>> _typeConvertersMap = new HashMap<Class<?>, List<Class<?>>>();
    _typeConvertersMap.put(SettingsDao.class, SettingsDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(WorkerDao.class, WorkerDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(ProductDao.class, ProductDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(PartyDao.class, PartyDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(SaleDao.class, SaleDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(MaterialDao.class, MaterialDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(PurchaseDao.class, PurchaseDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(SewingDao.class, SewingDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(ProductionDao.class, ProductionDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(TransferDao.class, TransferDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(AdjustmentDao.class, AdjustmentDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(DebtPaymentDao.class, DebtPaymentDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(ExpenseDao.class, ExpenseDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(WorkerPayDao.class, WorkerPayDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(DailyCashClosingDao.class, DailyCashClosingDao_Impl.getRequiredConverters());
    return _typeConvertersMap;
  }

  @Override
  @NonNull
  public Set<Class<? extends AutoMigrationSpec>> getRequiredAutoMigrationSpecs() {
    final HashSet<Class<? extends AutoMigrationSpec>> _autoMigrationSpecsSet = new HashSet<Class<? extends AutoMigrationSpec>>();
    return _autoMigrationSpecsSet;
  }

  @Override
  @NonNull
  public List<Migration> getAutoMigrations(
      @NonNull final Map<Class<? extends AutoMigrationSpec>, AutoMigrationSpec> autoMigrationSpecs) {
    final List<Migration> _autoMigrations = new ArrayList<Migration>();
    return _autoMigrations;
  }

  @Override
  public SettingsDao settingsDao() {
    if (_settingsDao != null) {
      return _settingsDao;
    } else {
      synchronized(this) {
        if(_settingsDao == null) {
          _settingsDao = new SettingsDao_Impl(this);
        }
        return _settingsDao;
      }
    }
  }

  @Override
  public WorkerDao workerDao() {
    if (_workerDao != null) {
      return _workerDao;
    } else {
      synchronized(this) {
        if(_workerDao == null) {
          _workerDao = new WorkerDao_Impl(this);
        }
        return _workerDao;
      }
    }
  }

  @Override
  public ProductDao productDao() {
    if (_productDao != null) {
      return _productDao;
    } else {
      synchronized(this) {
        if(_productDao == null) {
          _productDao = new ProductDao_Impl(this);
        }
        return _productDao;
      }
    }
  }

  @Override
  public PartyDao partyDao() {
    if (_partyDao != null) {
      return _partyDao;
    } else {
      synchronized(this) {
        if(_partyDao == null) {
          _partyDao = new PartyDao_Impl(this);
        }
        return _partyDao;
      }
    }
  }

  @Override
  public SaleDao saleDao() {
    if (_saleDao != null) {
      return _saleDao;
    } else {
      synchronized(this) {
        if(_saleDao == null) {
          _saleDao = new SaleDao_Impl(this);
        }
        return _saleDao;
      }
    }
  }

  @Override
  public MaterialDao materialDao() {
    if (_materialDao != null) {
      return _materialDao;
    } else {
      synchronized(this) {
        if(_materialDao == null) {
          _materialDao = new MaterialDao_Impl(this);
        }
        return _materialDao;
      }
    }
  }

  @Override
  public PurchaseDao purchaseDao() {
    if (_purchaseDao != null) {
      return _purchaseDao;
    } else {
      synchronized(this) {
        if(_purchaseDao == null) {
          _purchaseDao = new PurchaseDao_Impl(this);
        }
        return _purchaseDao;
      }
    }
  }

  @Override
  public SewingDao sewingDao() {
    if (_sewingDao != null) {
      return _sewingDao;
    } else {
      synchronized(this) {
        if(_sewingDao == null) {
          _sewingDao = new SewingDao_Impl(this);
        }
        return _sewingDao;
      }
    }
  }

  @Override
  public ProductionDao productionDao() {
    if (_productionDao != null) {
      return _productionDao;
    } else {
      synchronized(this) {
        if(_productionDao == null) {
          _productionDao = new ProductionDao_Impl(this);
        }
        return _productionDao;
      }
    }
  }

  @Override
  public TransferDao transferDao() {
    if (_transferDao != null) {
      return _transferDao;
    } else {
      synchronized(this) {
        if(_transferDao == null) {
          _transferDao = new TransferDao_Impl(this);
        }
        return _transferDao;
      }
    }
  }

  @Override
  public AdjustmentDao adjustmentDao() {
    if (_adjustmentDao != null) {
      return _adjustmentDao;
    } else {
      synchronized(this) {
        if(_adjustmentDao == null) {
          _adjustmentDao = new AdjustmentDao_Impl(this);
        }
        return _adjustmentDao;
      }
    }
  }

  @Override
  public DebtPaymentDao debtPaymentDao() {
    if (_debtPaymentDao != null) {
      return _debtPaymentDao;
    } else {
      synchronized(this) {
        if(_debtPaymentDao == null) {
          _debtPaymentDao = new DebtPaymentDao_Impl(this);
        }
        return _debtPaymentDao;
      }
    }
  }

  @Override
  public ExpenseDao expenseDao() {
    if (_expenseDao != null) {
      return _expenseDao;
    } else {
      synchronized(this) {
        if(_expenseDao == null) {
          _expenseDao = new ExpenseDao_Impl(this);
        }
        return _expenseDao;
      }
    }
  }

  @Override
  public WorkerPayDao workerPayDao() {
    if (_workerPayDao != null) {
      return _workerPayDao;
    } else {
      synchronized(this) {
        if(_workerPayDao == null) {
          _workerPayDao = new WorkerPayDao_Impl(this);
        }
        return _workerPayDao;
      }
    }
  }

  @Override
  public DailyCashClosingDao dailyCashClosingDao() {
    if (_dailyCashClosingDao != null) {
      return _dailyCashClosingDao;
    } else {
      synchronized(this) {
        if(_dailyCashClosingDao == null) {
          _dailyCashClosingDao = new DailyCashClosingDao_Impl(this);
        }
        return _dailyCashClosingDao;
      }
    }
  }
}

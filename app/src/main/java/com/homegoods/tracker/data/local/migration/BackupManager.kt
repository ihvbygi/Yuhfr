package com.homegoods.tracker.data.local.migration

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.homegoods.tracker.data.local.AppDatabase
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId

data class BackupPreview(
    val schemaVersion: Int,
    val exportedAt: String?,
    val totalRows: Int,
    val tableCounts: Map<String, Int>,
    val isLegacyV3: Boolean
)

/**
 * Versioned full backup & restore engine for AppDatabase v4.
 *
 * - Exports v4 backups with metadata (`schemaVersion`, `exportedAt`, `tables`).
 * - Restores both v4 backups AND legacy v3 backups (from branch `claude/sale-cost-fix`).
 * - Legacy v3 backups are converted using [V3Conversion] — the exact same rules
 *   used by [AppDatabase.MIGRATION_3_4] — so restored totals match migrated totals.
 * - Restore is strictly all-or-nothing inside a single SQLite transaction.
 */
object BackupManager {
    const val KEY_SCHEMA_VERSION = "schemaVersion"
    const val KEY_EXPORTED_AT = "exportedAt"
    const val KEY_APP_VERSION = "appVersion"
    const val KEY_TABLES = "tables"

    val V3_TABLES = listOf(
        "app_settings",
        "workers",
        "products",
        "parties",
        "sales",
        "materials",
        "purchases",
        "sewing",
        "production",
        "transfers",
        "adjustments",
        "debt_payments",
        "expenses",
        "worker_pay",
        "daily_cash_closings"
    )

    val V4_EXTRA_TABLES = listOf(
        "batch_allocations",
        "recipe_versions",
        "work_events",
        "count_sessions",
        "count_session_lines",
        "edit_history",
        "drawer_events"
    )

    private fun listUserTables(sql: androidx.sqlite.db.SupportSQLiteDatabase): List<String> {
        return sql.query(
            "SELECT name FROM sqlite_master WHERE type='table' " +
                "AND name NOT LIKE 'sqlite_%' AND name NOT LIKE 'room_%' AND name != 'android_metadata'"
        ).use { c ->
            buildList {
                while (c.moveToNext()) add(c.getString(0))
            }
        }
    }

    fun exportFullBackupJson(db: AppDatabase, appVersion: String = ""): String {
        val root = JSONObject()
        val tablesObj = JSONObject()
        db.runInTransaction {
            val sql = db.openHelper.writableDatabase
            listUserTables(sql).forEach { table ->
                val rows = JSONArray()
                sql.query("SELECT * FROM `$table`").use { c ->
                    while (c.moveToNext()) {
                        val obj = JSONObject()
                        for (i in 0 until c.columnCount) {
                            obj.put(
                                c.getColumnName(i),
                                when (c.getType(i)) {
                                    Cursor.FIELD_TYPE_NULL -> JSONObject.NULL
                                    Cursor.FIELD_TYPE_INTEGER -> c.getLong(i)
                                    Cursor.FIELD_TYPE_FLOAT -> c.getDouble(i)
                                    else -> c.getString(i)
                                }
                            )
                        }
                        rows.put(obj)
                    }
                }
                tablesObj.put(table, rows)
            }
        }
        root.put(KEY_SCHEMA_VERSION, AppDatabase.CURRENT_VERSION)
        root.put(KEY_EXPORTED_AT, Instant.now().toString())
        if (appVersion.isNotBlank()) root.put(KEY_APP_VERSION, appVersion)
        root.put(KEY_TABLES, tablesObj)
        return root.toString()
    }

    fun inspectBackup(json: String): BackupPreview {
        val root = JSONObject(json)
        val hasV4Envelope = root.has(KEY_SCHEMA_VERSION) && root.has(KEY_TABLES)
        val version = if (hasV4Envelope) root.getInt(KEY_SCHEMA_VERSION) else detectLegacyVersion(root)
        val tablesObj = if (hasV4Envelope) root.getJSONObject(KEY_TABLES) else root
        val counts = linkedMapOf<String, Int>()
        var total = 0
        val expectedTables = if (version == 3) V3_TABLES else V3_TABLES + V4_EXTRA_TABLES
        expectedTables.forEach { t ->
            if (tablesObj.has(t)) {
                val len = tablesObj.getJSONArray(t).length()
                counts[t] = len
                total += len
            }
        }
        val exportedAt = if (root.has(KEY_EXPORTED_AT) && !root.isNull(KEY_EXPORTED_AT)) {
            root.getString(KEY_EXPORTED_AT)
        } else null
        return BackupPreview(
            schemaVersion = version,
            exportedAt = exportedAt,
            totalRows = total,
            tableCounts = counts,
            isLegacyV3 = version == 3
        )
    }

    private fun detectLegacyVersion(root: JSONObject): Int {
        require(V3_TABLES.all { root.has(it) && root.optJSONArray(it) != null }) {
            "Not a valid Home Goods full backup file"
        }
        return 3
    }

    /**
     * Restores a v4 or v3 JSON backup into the v4 [db] in a single transaction.
     * Throws on invalid format or unsupported schema version without modifying existing data.
     */
    fun restoreFullBackup(
        db: AppDatabase,
        json: String,
        zone: ZoneId = ZoneId.systemDefault()
    ): BackupPreview {
        val root = JSONObject(json)
        val preview = inspectBackup(json)
        when (preview.schemaVersion) {
            4 -> restoreV4(db, root.getJSONObject(KEY_TABLES))
            3 -> restoreV3IntoV4(db, if (root.has(KEY_TABLES)) root.getJSONObject(KEY_TABLES) else root, zone)
            else -> error("Unsupported backup schema version: ${preview.schemaVersion}")
        }
        return preview
    }

    private fun restoreV4(db: AppDatabase, tablesObj: JSONObject) {
        db.runInTransaction {
            val sql = db.openHelper.writableDatabase
            val dbTables = listUserTables(sql)
            require(V3_TABLES.all { tablesObj.has(it) && tablesObj.optJSONArray(it) != null }) {
                "Backup is missing required tables"
            }
            dbTables.forEach { table ->
                sql.execSQL("DELETE FROM `$table`")
                val rows = tablesObj.optJSONArray(table) ?: return@forEach
                insertRawRows(sql, table, rows)
            }
        }
    }

    private fun insertRawRows(
        sql: androidx.sqlite.db.SupportSQLiteDatabase,
        table: String,
        rows: JSONArray
    ) {
        for (i in 0 until rows.length()) {
            val o = rows.getJSONObject(i)
            val v = ContentValues()
            val keys = o.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                when (val x = o.get(k)) {
                    JSONObject.NULL -> v.putNull(k)
                    is Boolean -> v.put(k, if (x) 1 else 0)
                    is Int -> v.put(k, x)
                    is Long -> v.put(k, x)
                    is Number -> v.put(k, x.toDouble())
                    else -> v.put(k, x.toString())
                }
            }
            sql.insert(table, SQLiteDatabase.CONFLICT_REPLACE, v)
        }
    }

    /**
     * Converts a v3 backup JSON into v4 rows inside a single transaction using [V3Conversion].
     */
    private fun restoreV3IntoV4(
        db: AppDatabase,
        src: JSONObject,
        zone: ZoneId
    ) {
        require(V3_TABLES.all { src.has(it) && src.optJSONArray(it) != null }) {
            "v3 backup is missing required tables"
        }
        db.runInTransaction {
            val sql = db.openHelper.writableDatabase
            // Clear all v4 tables first
            listUserTables(sql).forEach { sql.execSQL("DELETE FROM `$it`") }

            val v3Workers = src.getJSONArray("workers")
            val v3Products = src.getJSONArray("products")
            val v3Sales = src.getJSONArray("sales")
            val v3Materials = src.getJSONArray("materials")
            val v3Purchases = src.getJSONArray("purchases")

            val hasExistingData = (v3Products.length() + v3Sales.length() + v3Materials.length() + v3Purchases.length()) > 0
            val ownerRow = findFirstOwnerRow(v3Workers)

            // 1. app_settings
            src.getJSONArray("app_settings").forEachObject { o ->
                val cv = ContentValues().apply {
                    put("id", o.optInt("id", 1))
                    put("businessName", o.optString("businessName", "Home Goods Shop"))
                    put("storageName", o.optString("storageName", "Storage"))
                    put("shop1Name", o.optString("shop1Name", "Shop 1"))
                    put("shop1ManagerName", o.optString("shop1ManagerName", "Son & Worker"))
                    put("shop2Name", o.optString("shop2Name", "Shop 2"))
                    put("generalExpenseName", o.optString("generalExpenseName", "General"))
                    put("dailyExtraSantim", V3Conversion.moneyToSantim(o.optDouble("dailyExtraBirr", 0.0)))
                    put("monthlyExtraSantim", V3Conversion.moneyToSantim(o.optDouble("monthlyExtraBirr", 0.0)))
                    put("currencySymbol", o.optString("currencySymbol", "Br"))
                    put("businessPhone", o.optString("businessPhone", ""))
                    put("receiptFooter", o.optString("receiptFooter", "Thank you for shopping with us!"))
                    put("requirePinLock", o.optInt("requirePinLock", 0))
                    putNullableString("ownerPinHash", ownerRow?.optNullableString("pinHash"))
                    putNullableString("ownerPinSalt", ownerRow?.optNullableString("pinSalt"))
                    put("whiteClothMmPerKg", V3Conversion.lengthToMm(o.optDouble("whiteClothMetersPerKg", 4.0)))
                    put("colorClothMmPerKg", V3Conversion.lengthToMm(o.optDouble("colorClothMetersPerKg", 3.5)))
                    put("defaultMmPerCover", V3Conversion.lengthToMm(o.optDouble("defaultMetersPerCover", 0.5)))
                    put("themeMode", "LIGHT")
                    put("onboardingCompleted", if (hasExistingData) 1 else 0)
                    putNull("lastBackupAt")
                    putNull("autoBackupFolderUri")
                    put("syncEnabled", o.optInt("syncEnabled", 0))
                    putNullableLong("lastSyncedAt", o.optNullableLong("lastSyncedAt"))
                    put("updatedAt", o.optLong("updatedAt", System.currentTimeMillis()))
                }
                sql.insert("app_settings", SQLiteDatabase.CONFLICT_REPLACE, cv)
            }

            // 2. workers
            v3Workers.forEachObject { o ->
                val role = o.optString("role", "STORAGE")
                val cv = ContentValues().apply {
                    put("id", o.getLong("id"))
                    put("uuid", o.optString("uuid"))
                    put("name", o.optString("name"))
                    put("role", role)
                    put("workerKind", V3Conversion.workerKindForRole(role))
                    putNullableString("assignedLocation", o.optNullableString("assignedLocation"))
                    put("ratePerPieceSantim", V3Conversion.moneyToSantim(o.optDouble("ratePerPiece", 0.0)))
                    put("baseMonthlySalarySantim", V3Conversion.moneyToSantim(o.optDouble("baseMonthlySalary", 0.0)))
                    putNull("startDate")
                    put("legacyMonthsWorked", o.optDouble("monthsWorked", 0.0))
                    put("pinHash", o.optString("pinHash", ""))
                    put("pinSalt", o.optString("pinSalt", ""))
                    put("isActive", o.optInt("isActive", 1))
                    put("updatedAt", o.optLong("updatedAt"))
                    put("isSynced", o.optInt("isSynced", 0))
                    put("isDeleted", o.optInt("isDeleted", 0))
                }
                sql.insert("workers", SQLiteDatabase.CONFLICT_REPLACE, cv)
            }

            // 3. products + initial recipe_versions for MADE products
            v3Products.forEachObject { o ->
                val id = o.getLong("id")
                val updatedAt = o.optLong("updatedAt")
                val type = o.optString("type", "BOUGHT")
                val sellingSantim = V3Conversion.moneyToSantim(o.optDouble("sellingPrice", 0.0))
                val cottonGrams = V3Conversion.nullableWeightToGrams(o.optNullableDouble("cottonKgPerUnit"))
                val clothKind = o.optNullableString("clothKind")?.let { V3Conversion.normalizeMaterialKind(it) }
                val mmPerCover = V3Conversion.nullableLengthToMm(o.optNullableDouble("metersPerCover"))
                val isDeleted = o.optInt("isDeleted", 0)

                val cv = ContentValues().apply {
                    put("id", id)
                    put("uuid", o.optString("uuid"))
                    put("name", o.optString("name"))
                    put("description", o.optString("description", ""))
                    put("category", o.optString("category", "Other"))
                    put("type", type)
                    put("sellingPriceSantim", sellingSantim)
                    putNullableLong("manualCostSantim", V3Conversion.nullableMoneyToSantim(o.optNullableDouble("manualCost")))
                    putNullableDouble("lowStockLevel", o.optNullableDouble("lowStockLevel"))
                    putNullableDouble("shop1TargetQty", o.optNullableDouble("shop1TargetQty"))
                    putNullableDouble("shop2TargetQty", o.optNullableDouble("shop2TargetQty"))
                    putNullableLong("cottonGramsPerUnit", cottonGrams)
                    putNullableString("clothKind", clothKind)
                    putNullableLong("mmPerCover", mmPerCover)
                    putNull("defaultSewingRateSantim")
                    putNull("defaultFillingRateSantim")
                    put("isActive", o.optInt("isActive", 1))
                    put("createdAt", updatedAt)
                    put("updatedAt", updatedAt)
                    put("isSynced", o.optInt("isSynced", 0))
                    put("isDeleted", isDeleted)
                }
                sql.insert("products", SQLiteDatabase.CONFLICT_REPLACE, cv)

                if (type == "MADE" && isDeleted == 0) {
                    val rv = ContentValues().apply {
                        put("productId", id)
                        put("effectiveFromDate", V3Conversion.DEFAULT_RECIPE_DATE)
                        put("cottonGramsPerUnit", cottonGrams ?: 0L)
                        put("clothKind", clothKind ?: "CLOTH_WHITE")
                        put("mmPerCover", mmPerCover ?: 500L)
                        put("sellingPriceSantim", sellingSantim)
                        put("note", "Migrated from v3 backup")
                        put("createdAt", updatedAt)
                    }
                    sql.insert("recipe_versions", SQLiteDatabase.CONFLICT_REPLACE, rv)
                }
            }

            // 4. parties
            src.getJSONArray("parties").forEachObject { o ->
                val updatedAt = o.optLong("updatedAt")
                val cv = ContentValues().apply {
                    put("id", o.getLong("id"))
                    put("uuid", o.optString("uuid"))
                    put("name", o.optString("name"))
                    put("type", o.optString("type"))
                    put("phone", o.optString("phone", ""))
                    put("openingBalanceSantim", V3Conversion.moneyToSantim(o.optDouble("openingBalance", 0.0)))
                    put("note", o.optString("note", ""))
                    put("createdAt", updatedAt)
                    put("updatedAt", updatedAt)
                    put("isSynced", o.optInt("isSynced", 0))
                    put("isDeleted", o.optInt("isDeleted", 0))
                }
                sql.insert("parties", SQLiteDatabase.CONFLICT_REPLACE, cv)
            }

            // 5. sales
            v3Sales.forEachObject { o ->
                val dateMillis = o.getLong("dateEpochMillis")
                val loc = o.optString("locationCode", "")
                val (costSantim, costStatus) = V3Conversion.convertSaleCost(o.optDouble("unitCostSnapshot", 0.0))
                val cv = ContentValues().apply {
                    put("id", o.getLong("id"))
                    put("uuid", o.optString("uuid"))
                    put("receiptNumber", o.optString("receiptNumber"))
                    put("dateEpochMillis", dateMillis)
                    put("businessDate", V3Conversion.epochToBusinessDate(dateMillis, zone))
                    put("createdAt", dateMillis)
                    put("locationCode", loc)
                    putNullableLong("productId", o.optNullableLong("productId"))
                    putNullableLong("purchaseBatchId", o.optNullableLong("purchaseBatchId"))
                    put("itemDescription", o.optString("itemDescription", ""))
                    put("qty", o.optDouble("qty", 0.0))
                    putNullableLong("customPriceSantim", V3Conversion.nullableMoneyToSantim(o.optNullableDouble("customPrice")))
                    put("priceUsedSantim", V3Conversion.moneyToSantim(o.optDouble("priceUsed", 0.0)))
                    put("discountAmountSantim", V3Conversion.moneyToSantim(o.optDouble("discountAmount", 0.0)))
                    putNullableLong("unitCostSnapshotSantim", costSantim)
                    put("costStatus", costStatus)
                    putNullableLong("customerId", o.optNullableLong("customerId"))
                    put("paymentMethod", o.optString("paymentMethod", "CASH"))
                    put("paidAmountSantim", V3Conversion.moneyToSantim(o.optDouble("paidAmount", 0.0)))
                    put("drawerLocationCode", loc)
                    putNullableLong("recordedByWorkerId", o.optNullableLong("recordedByWorkerId"))
                    put("note", o.optString("note", ""))
                    put("updatedAt", o.optLong("updatedAt", dateMillis))
                    put("isSynced", o.optInt("isSynced", 0))
                    put("isDeleted", o.optInt("isDeleted", 0))
                }
                sql.insert("sales", SQLiteDatabase.CONFLICT_REPLACE, cv)
            }

            // 6. materials
            v3Materials.forEachObject { o ->
                val dateMillis = o.getLong("dateEpochMillis")
                val purchaseUnit = o.optString("purchaseUnit", "kg")
                val conv = V3Conversion.convertMaterialQty(
                    qty = o.optDouble("qty", 0.0),
                    purchaseUnit = purchaseUnit,
                    metersPerKg = o.optNullableDouble("metersPerKg"),
                    totalMetersEstimate = o.optNullableDouble("totalMetersEstimate")
                )
                val cv = ContentValues().apply {
                    put("id", o.getLong("id"))
                    put("uuid", o.optString("uuid"))
                    put("batchNumber", o.optString("batchNumber", ""))
                    put("dateEpochMillis", dateMillis)
                    put("businessDate", V3Conversion.epochToBusinessDate(dateMillis, zone))
                    put("createdAt", dateMillis)
                    put("materialKind", V3Conversion.normalizeMaterialKind(o.optNullableString("materialKind")))
                    put("description", o.optString("description", ""))
                    put("qtyGrams", conv.qtyGrams)
                    putNullableLong("qtyMm", conv.qtyMm)
                    put("purchaseUnit", purchaseUnit)
                    putNullableLong("mmPerKg", conv.mmPerKg)
                    putNullableLong("totalMmEstimate", conv.totalMmEstimate)
                    put("totalCostSantim", V3Conversion.moneyToSantim(o.optDouble("totalCost", 0.0)))
                    put("transportFeeSantim", 0L)
                    put("loadingFeeSantim", 0L)
                    put("otherFeeSantim", 0L)
                    putNullableLong("supplierId", o.optNullableLong("supplierId"))
                    put("paymentMethod", o.optString("paymentMethod", "CASH"))
                    put("paidNowSantim", V3Conversion.moneyToSantim(o.optDouble("paidNow", 0.0)))
                    putNull("paidFromDrawer")
                    put("note", o.optString("note", ""))
                    put("updatedAt", o.optLong("updatedAt", dateMillis))
                    put("isSynced", o.optInt("isSynced", 0))
                    put("isDeleted", o.optInt("isDeleted", 0))
                }
                sql.insert("materials", SQLiteDatabase.CONFLICT_REPLACE, cv)
            }

            // 7. purchases
            v3Purchases.forEachObject { o ->
                val dateMillis = o.getLong("dateEpochMillis")
                val cv = ContentValues().apply {
                    put("id", o.getLong("id"))
                    put("uuid", o.optString("uuid"))
                    put("batchNumber", o.optString("batchNumber", ""))
                    put("category", o.optString("category", ""))
                    put("dateEpochMillis", dateMillis)
                    put("businessDate", V3Conversion.epochToBusinessDate(dateMillis, zone))
                    put("createdAt", dateMillis)
                    putNullableLong("productId", o.optNullableLong("productId"))
                    put("itemDescription", o.optString("itemDescription", ""))
                    put("qty", o.optDouble("qty", 0.0))
                    put("totalCostSantim", V3Conversion.moneyToSantim(o.optDouble("totalCost", 0.0)))
                    put("transportFeeSantim", 0L)
                    put("loadingFeeSantim", 0L)
                    put("otherFeeSantim", 0L)
                    put("receivedAtLocationCode", o.optString("receivedAtLocationCode", "STORAGE"))
                    putNullableLong("supplierId", o.optNullableLong("supplierId"))
                    put("paymentMethod", o.optString("paymentMethod", "CASH"))
                    put("paidNowSantim", V3Conversion.moneyToSantim(o.optDouble("paidNow", 0.0)))
                    putNull("paidFromDrawer")
                    put("note", o.optString("note", ""))
                    put("updatedAt", o.optLong("updatedAt", dateMillis))
                    put("isSynced", o.optInt("isSynced", 0))
                    put("isDeleted", o.optInt("isDeleted", 0))
                }
                sql.insert("purchases", SQLiteDatabase.CONFLICT_REPLACE, cv)
            }

            // 8. sewing
            src.getJSONArray("sewing").forEachObject { o ->
                val dateMillis = o.getLong("dateEpochMillis")
                val bDate = V3Conversion.epochToBusinessDate(dateMillis, zone)
                val cv = ContentValues().apply {
                    put("id", o.getLong("id"))
                    put("uuid", o.optString("uuid"))
                    put("dateEpochMillis", dateMillis)
                    put("businessDate", bDate)
                    put("createdAt", dateMillis)
                    put("workerId", o.getLong("workerId"))
                    put("clothKind", V3Conversion.normalizeMaterialKind(o.optNullableString("clothKind")))
                    putNullableLong("clothBatchId", o.optNullableLong("clothBatchId"))
                    putNullableLong("productId", o.optNullableLong("productId"))
                    put("coverDescription", o.optString("coverDescription", ""))
                    put("clothGivenMm", V3Conversion.lengthToMm(o.optDouble("clothGivenMeters", 0.0)))
                    putNullableLong("clothKgUsedGrams", V3Conversion.nullableWeightToGrams(o.optNullableDouble("clothKgUsed")))
                    put("coversReturned", o.optDouble("coversReturned", 0.0))
                    put("badCoversQty", 0.0)
                    put("ratePerPieceUsedSantim", V3Conversion.moneyToSantim(o.optDouble("ratePerPieceUsed", 0.0)))
                    put("status", V3Conversion.WORK_STATUS_RECEIVED)
                    put("receivedDate", bDate)
                    put("note", o.optString("note", ""))
                    put("updatedAt", o.optLong("updatedAt", dateMillis))
                    put("isSynced", o.optInt("isSynced", 0))
                    put("isDeleted", o.optInt("isDeleted", 0))
                }
                sql.insert("sewing", SQLiteDatabase.CONFLICT_REPLACE, cv)
            }

            // 9. production
            src.getJSONArray("production").forEachObject { o ->
                val dateMillis = o.getLong("dateEpochMillis")
                val bDate = V3Conversion.epochToBusinessDate(dateMillis, zone)
                val cv = ContentValues().apply {
                    put("id", o.getLong("id"))
                    put("uuid", o.optString("uuid"))
                    put("dateEpochMillis", dateMillis)
                    put("businessDate", bDate)
                    put("createdAt", dateMillis)
                    put("workerId", o.getLong("workerId"))
                    put("productId", o.getLong("productId"))
                    put("itemDescription", o.optString("itemDescription", ""))
                    putNullableLong("cottonBatchId", o.optNullableLong("cottonBatchId"))
                    putNullableLong("clothBatchId", o.optNullableLong("clothBatchId"))
                    put("coversGiven", o.optDouble("coversGiven", 0.0))
                    put("cottonGivenGrams", V3Conversion.weightToGrams(o.optDouble("cottonGivenKg", 0.0)))
                    put("standardCottonGramsPerUnit", V3Conversion.weightToGrams(o.optDouble("standardCottonKgPerUnit", 0.0)))
                    put("expectedCottonGrams", V3Conversion.weightToGrams(o.optDouble("expectedCottonKg", 0.0)))
                    put("pillowsMade", o.optDouble("pillowsMade", 0.0))
                    put("badPillowsQty", 0.0)
                    put("ratePerPieceUsedSantim", V3Conversion.moneyToSantim(o.optDouble("ratePerPieceUsed", 0.0)))
                    putNull("coverCostSnapshotSantim")
                    putNull("cottonCostSnapshotSantim")
                    put("status", V3Conversion.WORK_STATUS_RECEIVED)
                    put("receivedDate", bDate)
                    put("note", o.optString("note", ""))
                    put("updatedAt", o.optLong("updatedAt", dateMillis))
                    put("isSynced", o.optInt("isSynced", 0))
                    put("isDeleted", o.optInt("isDeleted", 0))
                }
                sql.insert("production", SQLiteDatabase.CONFLICT_REPLACE, cv)
            }

            // 10. transfers
            src.getJSONArray("transfers").forEachObject { o ->
                val dateMillis = o.getLong("dateEpochMillis")
                val cv = ContentValues().apply {
                    put("id", o.getLong("id"))
                    put("uuid", o.optString("uuid"))
                    put("dateEpochMillis", dateMillis)
                    put("businessDate", V3Conversion.epochToBusinessDate(dateMillis, zone))
                    put("createdAt", dateMillis)
                    putNullableLong("productId", o.optNullableLong("productId"))
                    put("itemDescription", o.optString("itemDescription", ""))
                    put("fromLocationCode", o.optString("fromLocationCode", ""))
                    put("toLocationCode", o.optString("toLocationCode", ""))
                    put("qty", o.optDouble("qty", 0.0))
                    putNullableLong("recordedByWorkerId", o.optNullableLong("recordedByWorkerId"))
                    put("note", o.optString("note", ""))
                    put("updatedAt", o.optLong("updatedAt", dateMillis))
                    put("isSynced", o.optInt("isSynced", 0))
                    put("isDeleted", o.optInt("isDeleted", 0))
                }
                sql.insert("transfers", SQLiteDatabase.CONFLICT_REPLACE, cv)
            }

            // 11. adjustments
            src.getJSONArray("adjustments").forEachObject { o ->
                val dateMillis = o.getLong("dateEpochMillis")
                val reason = o.optString("reason", "")
                val cv = ContentValues().apply {
                    put("id", o.getLong("id"))
                    put("uuid", o.optString("uuid"))
                    put("dateEpochMillis", dateMillis)
                    put("businessDate", V3Conversion.epochToBusinessDate(dateMillis, zone))
                    put("createdAt", dateMillis)
                    put("locationCode", o.optString("locationCode", ""))
                    putNullableLong("productId", o.optNullableLong("productId"))
                    put("itemDescription", o.optString("itemDescription", ""))
                    put("qtyChange", o.optDouble("qtyChange", 0.0))
                    put("kind", V3Conversion.adjustmentKindForReason(reason))
                    putNull("unitCostSnapshotSantim")
                    put("reason", reason)
                    putNullableLong("recordedByWorkerId", o.optNullableLong("recordedByWorkerId"))
                    put("updatedAt", o.optLong("updatedAt", dateMillis))
                    put("isSynced", o.optInt("isSynced", 0))
                    put("isDeleted", o.optInt("isDeleted", 0))
                }
                sql.insert("adjustments", SQLiteDatabase.CONFLICT_REPLACE, cv)
            }

            // 12. debt_payments
            src.getJSONArray("debt_payments").forEachObject { o ->
                val dateMillis = o.getLong("dateEpochMillis")
                val loc = o.optNullableString("locationCode")
                val cv = ContentValues().apply {
                    put("id", o.getLong("id"))
                    put("uuid", o.optString("uuid"))
                    put("dateEpochMillis", dateMillis)
                    put("businessDate", V3Conversion.epochToBusinessDate(dateMillis, zone))
                    put("createdAt", dateMillis)
                    put("partyId", o.getLong("partyId"))
                    put("amountSantim", V3Conversion.moneyToSantim(o.optDouble("amount", 0.0)))
                    put("paymentMethod", o.optString("paymentMethod", "CASH"))
                    putNullableString("locationCode", loc)
                    putNullableString("paidFromDrawer", loc)
                    put("isWriteOff", 0)
                    put("note", o.optString("note", ""))
                    putNullableLong("recordedByWorkerId", o.optNullableLong("recordedByWorkerId"))
                    put("updatedAt", o.optLong("updatedAt", dateMillis))
                    put("isSynced", o.optInt("isSynced", 0))
                    put("isDeleted", o.optInt("isDeleted", 0))
                }
                sql.insert("debt_payments", SQLiteDatabase.CONFLICT_REPLACE, cv)
            }

            // 13. expenses
            src.getJSONArray("expenses").forEachObject { o ->
                val dateMillis = o.getLong("dateEpochMillis")
                val loc = o.optString("locationCode", "")
                val cv = ContentValues().apply {
                    put("id", o.getLong("id"))
                    put("uuid", o.optString("uuid"))
                    put("dateEpochMillis", dateMillis)
                    put("businessDate", V3Conversion.epochToBusinessDate(dateMillis, zone))
                    put("createdAt", dateMillis)
                    put("category", o.optString("category", "Other"))
                    put("locationCode", loc)
                    put("paidFromDrawer", loc)
                    put("description", o.optString("description", ""))
                    put("amountSantim", V3Conversion.moneyToSantim(o.optDouble("amount", 0.0)))
                    put("paymentMethod", o.optString("paymentMethod", "CASH"))
                    put("paidTo", o.optString("paidTo", ""))
                    put("updatedAt", o.optLong("updatedAt", dateMillis))
                    put("isSynced", o.optInt("isSynced", 0))
                    put("isDeleted", o.optInt("isDeleted", 0))
                }
                sql.insert("expenses", SQLiteDatabase.CONFLICT_REPLACE, cv)
            }

            // 14. worker_pay
            src.getJSONArray("worker_pay").forEachObject { o ->
                val dateMillis = o.getLong("dateEpochMillis")
                val cv = ContentValues().apply {
                    put("id", o.getLong("id"))
                    put("uuid", o.optString("uuid"))
                    put("dateEpochMillis", dateMillis)
                    put("businessDate", V3Conversion.epochToBusinessDate(dateMillis, zone))
                    put("createdAt", dateMillis)
                    put("workerId", o.getLong("workerId"))
                    put("payType", o.optString("payType"))
                    put("amountPaidSantim", V3Conversion.moneyToSantim(o.optDouble("amountPaid", 0.0)))
                    put("usedStandardAmount", o.optInt("usedStandardAmount", 0))
                    put("paymentMethod", o.optString("paymentMethod", "CASH"))
                    putNull("paidFromDrawer")
                    put("note", o.optString("note", ""))
                    put("updatedAt", o.optLong("updatedAt", dateMillis))
                    put("isSynced", o.optInt("isSynced", 0))
                    put("isDeleted", o.optInt("isDeleted", 0))
                }
                sql.insert("worker_pay", SQLiteDatabase.CONFLICT_REPLACE, cv)
            }

            // 15. daily_cash_closings
            src.getJSONArray("daily_cash_closings").forEachObject { o ->
                val dateMillis = o.getLong("dateEpochMillis")
                val countedSantim = V3Conversion.moneyToSantim(o.optDouble("countedCash", 0.0))
                val handedOver = o.optInt("handedOverToOwner", 0)
                val cv = ContentValues().apply {
                    put("id", o.getLong("id"))
                    put("uuid", o.optString("uuid"))
                    put("dateEpochMillis", dateMillis)
                    put("businessDate", V3Conversion.epochToBusinessDate(dateMillis, zone))
                    put("createdAt", dateMillis)
                    put("locationCode", o.optString("locationCode", ""))
                    put("closedByWorkerId", o.getLong("closedByWorkerId"))
                    put("openingCashSantim", 0L)
                    put("expectedCashSantim", V3Conversion.moneyToSantim(o.optDouble("expectedCash", 0.0)))
                    put("digitalReceivedSantim", V3Conversion.moneyToSantim(o.optDouble("digitalReceived", 0.0)))
                    put("countedCashSantim", countedSantim)
                    put("handedToOwnerSantim", if (handedOver == 1) countedSantim else 0L)
                    put("varianceSantim", V3Conversion.moneyToSantim(o.optDouble("variance", 0.0)))
                    put("gapReason", "")
                    put("handedOverToOwner", handedOver)
                    put("note", o.optString("note", ""))
                    put("updatedAt", o.optLong("updatedAt", dateMillis))
                    put("isSynced", o.optInt("isSynced", 0))
                    put("isDeleted", o.optInt("isDeleted", 0))
                }
                sql.insert("daily_cash_closings", SQLiteDatabase.CONFLICT_REPLACE, cv)
            }

            // Record restore event in edit_history
            val hist = ContentValues().apply {
                put("tableName", "database")
                put("recordId", 0L)
                put("action", "RESTORE")
                put("summary", "Restored legacy v3 backup converted to v4")
                put("beforeJson", "")
                put("afterJson", "")
                put("createdAt", System.currentTimeMillis())
            }
            sql.insert("edit_history", SQLiteDatabase.CONFLICT_REPLACE, hist)
        }
    }

    private fun findFirstOwnerRow(workers: JSONArray): JSONObject? {
        for (i in 0 until workers.length()) {
            val w = workers.getJSONObject(i)
            if (w.optString("role") == "OWNER" && w.optInt("isDeleted", 0) == 0) return w
        }
        return null
    }

    private inline fun JSONArray.forEachObject(block: (JSONObject) -> Unit) {
        for (i in 0 until length()) block(getJSONObject(i))
    }

    private fun JSONObject.optNullableString(key: String): String? =
        if (!has(key) || isNull(key)) null else getString(key)

    private fun JSONObject.optNullableLong(key: String): Long? =
        if (!has(key) || isNull(key)) null else getLong(key)

    private fun JSONObject.optNullableDouble(key: String): Double? =
        if (!has(key) || isNull(key)) null else getDouble(key)

    private fun ContentValues.putNullableString(key: String, value: String?) {
        if (value == null) putNull(key) else put(key, value)
    }

    private fun ContentValues.putNullableLong(key: String, value: Long?) {
        if (value == null) putNull(key) else put(key, value)
    }

    private fun ContentValues.putNullableDouble(key: String, value: Double?) {
        if (value == null) putNull(key) else put(key, value)
    }
}

package com.homegoods.tracker.data.local.migration

import com.homegoods.tracker.domain.Units
import java.time.ZoneId

/**
 * Single source of truth for converting v3 REAL (Birr / kg / meters) values and timestamps
 * into v4 INTEGER (santim / grams / mm) and Gregorian ISO businessDate values.
 *
 * Used identically by both SQLite MIGRATION_3_4 and V3BackupConverter so a migrated v3
 * database and a restored v3 JSON backup always produce matching totals.
 */
object V3Conversion {
    const val COST_STATUS_SAVED = "SAVED"
    const val COST_STATUS_ESTIMATED = "ESTIMATED"
    const val COST_STATUS_UNKNOWN = "UNKNOWN"

    const val WORK_STATUS_GIVEN = "GIVEN"
    const val WORK_STATUS_RECEIVED = "RECEIVED"

    const val ADJ_KIND_DAMAGED = "DAMAGED"
    const val ADJ_KIND_LOST = "LOST"
    const val ADJ_KIND_COUNT_FIX = "COUNT_FIX"
    const val ADJ_KIND_OTHER = "OTHER"

    const val WORKER_KIND_OWNER = "OWNER"
    const val WORKER_KIND_SHOP = "SHOP"
    const val WORKER_KIND_SEWER = "SEWER"
    const val WORKER_KIND_FILLER = "FILLER"

    const val DEFAULT_RECIPE_DATE = "2000-01-01"

    fun moneyToSantim(birr: Double): Long = Units.birrToSantim(birr)
    fun nullableMoneyToSantim(birr: Double?): Long? = birr?.let { Units.birrToSantim(it) }

    fun weightToGrams(kg: Double): Long = Units.kgToGrams(kg)
    fun nullableWeightToGrams(kg: Double?): Long? = kg?.let { Units.kgToGrams(it) }

    fun lengthToMm(meters: Double): Long = Units.metersToMm(meters)
    fun nullableLengthToMm(meters: Double?): Long? = meters?.let { Units.metersToMm(it) }

    /**
     * Converts v3 sales.unitCostSnapshot to (santim?, costStatus).
     * Positive saved costs are kept unchanged; 0 or negative values become null + UNKNOWN
     * so missing costs are never treated as a real 0 Birr cost.
     */
    fun convertSaleCost(unitCostSnapshot: Double): Pair<Long?, String> {
        return if (unitCostSnapshot > 0.0) {
            moneyToSantim(unitCostSnapshot) to COST_STATUS_SAVED
        } else {
            null to COST_STATUS_UNKNOWN
        }
    }

    /**
     * Normalizes legacy v3 MaterialKind ("CLOTH" -> "CLOTH_WHITE").
     */
    fun normalizeMaterialKind(raw: String?): String = when (raw) {
        "CLOTH", null, "" -> "CLOTH_WHITE"
        else -> raw
    }

    /**
     * Maps v3 UserRole to v4 workerKind.
     */
    fun workerKindForRole(role: String): String = when (role) {
        "OWNER" -> WORKER_KIND_OWNER
        "SHOP" -> WORKER_KIND_SHOP
        "SEWING" -> WORKER_KIND_SEWER
        else -> WORKER_KIND_FILLER
    }

    /**
     * Infers v4 adjustment kind from v3 free-text reason.
     */
    fun adjustmentKindForReason(reason: String): String {
        val r = reason.lowercase()
        return when {
            r.contains("damag") || r.contains("torn") || r.contains("broken") -> ADJ_KIND_DAMAGED
            r.contains("lost") || r.contains("miss") || r.contains("stolen") -> ADJ_KIND_LOST
            r.contains("count") || r.contains("recount") || r.contains("audit") -> ADJ_KIND_COUNT_FIX
            else -> ADJ_KIND_OTHER
        }
    }

    /**
     * Converts v3 dateEpochMillis to Gregorian ISO yyyy-MM-dd using the specified zone.
     */
    fun epochToBusinessDate(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Units.epochMillisToIsoDate(epochMillis, zone)

    /**
     * SQL expression matching [moneyToSantim] using SQLite half-away-from-zero ROUND().
     */
    fun sqlBirrToSantim(col: String): String = "CAST(ROUND(($col) * 100.0) AS INTEGER)"

    /**
     * SQL expression matching [weightToGrams] / [lengthToMm].
     */
    fun sqlThousandths(col: String): String = "CAST(ROUND(($col) * 1000.0) AS INTEGER)"

    /**
     * SQL expression converting epoch millis to local yyyy-MM-dd string.
     */
    fun sqlEpochToBusinessDate(col: String): String =
        "strftime('%Y-%m-%d', ($col) / 1000, 'unixepoch', 'localtime')"

    /**
     * SQL expression converting epoch millis to UTC yyyy-MM-dd string (for deterministic migrations
     * when timezone is UTC).
     */
    fun sqlEpochToBusinessDateUtc(col: String): String =
        "strftime('%Y-%m-%d', ($col) / 1000, 'unixepoch')"

    fun sqlNormalizeMaterialKind(col: String): String =
        "CASE WHEN $col = 'CLOTH' OR $col IS NULL OR $col = '' THEN 'CLOTH_WHITE' ELSE $col END"

    fun sqlWorkerKind(roleCol: String): String =
        "CASE $roleCol WHEN 'OWNER' THEN '$WORKER_KIND_OWNER' WHEN 'SHOP' THEN '$WORKER_KIND_SHOP' WHEN 'SEWING' THEN '$WORKER_KIND_SEWER' ELSE '$WORKER_KIND_FILLER' END"

    fun sqlAdjustmentKind(reasonCol: String): String =
        "CASE " +
            "WHEN LOWER($reasonCol) LIKE '%damag%' OR LOWER($reasonCol) LIKE '%torn%' OR LOWER($reasonCol) LIKE '%broken%' THEN '$ADJ_KIND_DAMAGED' " +
            "WHEN LOWER($reasonCol) LIKE '%lost%' OR LOWER($reasonCol) LIKE '%miss%' OR LOWER($reasonCol) LIKE '%stolen%' THEN '$ADJ_KIND_LOST' " +
            "WHEN LOWER($reasonCol) LIKE '%count%' OR LOWER($reasonCol) LIKE '%recount%' OR LOWER($reasonCol) LIKE '%audit%' THEN '$ADJ_KIND_COUNT_FIX' " +
            "ELSE '$ADJ_KIND_OTHER' END"

    /**
     * Exact v3 material purchase conversion: if legacy purchaseUnit is meters ("m"),
     * stores length in totalMmEstimate and qtyGrams = 0; otherwise stores weight in qtyGrams.
     */
    fun convertMaterialQty(
        qty: Double,
        purchaseUnit: String,
        metersPerKg: Double?,
        totalMetersEstimate: Double?
    ): ConvertedMaterialQty {
        val isMeters = purchaseUnit.equals("m", ignoreCase = true)
        return if (isMeters) {
            val mm = lengthToMm(totalMetersEstimate?.takeIf { it > 0.0 } ?: qty)
            ConvertedMaterialQty(
                qtyGrams = 0L,
                qtyMm = mm,
                mmPerKg = null,
                totalMmEstimate = mm
            )
        } else {
            ConvertedMaterialQty(
                qtyGrams = weightToGrams(qty),
                qtyMm = null,
                mmPerKg = nullableLengthToMm(metersPerKg),
                totalMmEstimate = nullableLengthToMm(totalMetersEstimate)
            )
        }
    }

    data class ConvertedMaterialQty(
        val qtyGrams: Long,
        val qtyMm: Long?,
        val mmPerKg: Long?,
        val totalMmEstimate: Long?
    )

    /**
     * Converts v3 production cotton values cleanly.
     */
    fun convertMaterialUnitToKg(qtyGrams: Long, purchaseUnit: String, qtyMm: Long?): Double {
        return if (purchaseUnit.equals("m", ignoreCase = true)) {
            Units.mmToMeters(qtyMm ?: 0L)
        } else {
            Units.gramsToKg(qtyGrams)
        }
    }
}

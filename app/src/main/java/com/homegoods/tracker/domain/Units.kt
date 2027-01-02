package com.homegoods.tracker.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.floor

/**
 * Exact integer unit conversions for Home Goods Tracker v4.
 *
 * - Money is stored as whole santim (1 Birr = 100 santim).
 * - Weight is stored as whole grams (1 kg = 1,000 grams).
 * - Cloth length is stored as whole millimeters (1 m = 1,000 mm).
 *
 * Rounding uses half-away-from-zero to match SQLite ROUND() identically
 * across both Room migrations and JSON backup conversion.
 */
object Units {
    const val SANTIM_PER_BIRR: Long = 100L
    const val GRAMS_PER_KG: Long = 1_000L
    const val MM_PER_METER: Long = 1_000L

    /**
     * Rounds half away from zero, matching SQLite's ROUND(x).
     * Examples: 2.5 -> 3, 1.5 -> 2, -1.5 -> -2, -2.5 -> -3.
     */
    fun roundHalfAwayFromZero(value: Double): Long {
        if (!value.isFinite()) return 0L
        return if (value >= 0.0) {
            floor(value + 0.5).toLong()
        } else {
            -floor(abs(value) + 0.5).toLong()
        }
    }

    fun birrToSantim(birr: Double): Long = roundHalfAwayFromZero(birr * SANTIM_PER_BIRR)
    fun santimToBirr(santim: Long): Double = santim.toDouble() / SANTIM_PER_BIRR

    fun kgToGrams(kg: Double): Long = roundHalfAwayFromZero(kg * GRAMS_PER_KG)
    fun gramsToKg(grams: Long): Double = grams.toDouble() / GRAMS_PER_KG

    fun metersToMm(meters: Double): Long = roundHalfAwayFromZero(meters * MM_PER_METER)
    fun mmToMeters(mm: Long): Double = mm.toDouble() / MM_PER_METER

    fun epochMillisToIsoDate(
        millis: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): String = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate().toString()

    fun isoDateToEpochMillis(
        isoDate: String,
        zone: ZoneId = ZoneId.systemDefault()
    ): Long = LocalDate.parse(isoDate).atStartOfDay(zone).toInstant().toEpochMilli() + 43_200_000L

    /**
     * Splits [total] proportionally across [weights] using largest-remainder allocation
     * so the returned allocations always sum to the exact [total].
     */
    fun allocateExact(total: Long, weights: List<Long>): List<Long> {
        if (weights.isEmpty()) return emptyList()
        val weightSum = weights.sum()
        if (weightSum <= 0L) {
            val equal = total / weights.size
            val rem = total - equal * weights.size
            return weights.indices.map { i -> if (i == 0) equal + rem else equal }
        }
        val raw = weights.map { w -> (total.toDouble() * w.toDouble()) / weightSum.toDouble() }
        val floored = raw.map { floor(it).toLong() }.toMutableList()
        var remainder = total - floored.sum()
        val order = raw.indices.sortedByDescending { raw[it] - floor(raw[it]) }
        var idx = 0
        while (remainder > 0L) {
            floored[order[idx % order.size]] += 1L
            remainder -= 1L
            idx++
        }
        while (remainder < 0L) {
            floored[order[order.size - 1 - (idx % order.size)]] -= 1L
            remainder += 1L
            idx++
        }
        return floored
    }
}

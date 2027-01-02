package com.homegoods.tracker

import com.homegoods.tracker.data.local.migration.V3Conversion
import com.homegoods.tracker.domain.Units
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class V3ConversionTest {

    @Test
    fun roundHalfAwayFromZeroMatchesSqlite() {
        assertEquals(0L, Units.roundHalfAwayFromZero(0.0))
        assertEquals(2L, Units.roundHalfAwayFromZero(1.5))
        assertEquals(3L, Units.roundHalfAwayFromZero(2.5))
        assertEquals(-2L, Units.roundHalfAwayFromZero(-1.5))
        assertEquals(-3L, Units.roundHalfAwayFromZero(-2.5))
        assertEquals(12346L, Units.birrToSantim(123.455))
        assertEquals(-12346L, Units.birrToSantim(-123.455))
        assertEquals(500L, Units.kgToGrams(0.5))
        assertEquals(800L, Units.kgToGrams(0.8))
        assertEquals(550L, Units.metersToMm(0.55))
    }

    @Test
    fun allocateExactAlwaysSumsToTotal() {
        val alloc1 = Units.allocateExact(100L, listOf(1L, 1L, 1L))
        assertEquals(100L, alloc1.sum())
        assertEquals(listOf(34L, 33L, 33L), alloc1)

        val alloc2 = Units.allocateExact(55500000L, listOf(100L, 60L))
        assertEquals(55500000L, alloc2.sum())

        val alloc3 = Units.allocateExact(-100L, listOf(1L, 1L, 1L))
        assertEquals(-100L, alloc3.sum())
    }

    @Test
    fun convertSaleCostPreservesPositiveAndMarksZeroUnknown() {
        val (saved, savedStatus) = V3Conversion.convertSaleCost(142.75)
        assertEquals(14275L, saved)
        assertEquals(V3Conversion.COST_STATUS_SAVED, savedStatus)

        val (zero, zeroStatus) = V3Conversion.convertSaleCost(0.0)
        assertNull(zero)
        assertEquals(V3Conversion.COST_STATUS_UNKNOWN, zeroStatus)

        val (neg, negStatus) = V3Conversion.convertSaleCost(-5.0)
        assertNull(neg)
        assertEquals(V3Conversion.COST_STATUS_UNKNOWN, negStatus)
    }

    @Test
    fun convertMaterialQtyHandlesKgAndLegacyMeters() {
        val kg = V3Conversion.convertMaterialQty(25.5, "kg", 4.0, 102.0)
        assertEquals(25_500L, kg.qtyGrams)
        assertNull(kg.qtyMm)
        assertEquals(4_000L, kg.mmPerKg)
        assertEquals(102_000L, kg.totalMmEstimate)

        val legacyMeters = V3Conversion.convertMaterialQty(100.0, "m", null, null)
        assertEquals(0L, legacyMeters.qtyGrams)
        assertEquals(100_000L, legacyMeters.qtyMm)
        assertNull(legacyMeters.mmPerKg)
        assertEquals(100_000L, legacyMeters.totalMmEstimate)
    }

    @Test
    fun normalizesLegacyEnumsAndReasons() {
        assertEquals("CLOTH_WHITE", V3Conversion.normalizeMaterialKind("CLOTH"))
        assertEquals("CLOTH_COLOR", V3Conversion.normalizeMaterialKind("CLOTH_COLOR"))
        assertEquals("COTTON", V3Conversion.normalizeMaterialKind("COTTON"))
        assertEquals(V3Conversion.WORKER_KIND_OWNER, V3Conversion.workerKindForRole("OWNER"))
        assertEquals(V3Conversion.WORKER_KIND_SEWER, V3Conversion.workerKindForRole("SEWING"))
        assertEquals(V3Conversion.WORKER_KIND_FILLER, V3Conversion.workerKindForRole("STORAGE"))
        assertEquals(V3Conversion.WORKER_KIND_SHOP, V3Conversion.workerKindForRole("SHOP"))
        assertEquals(V3Conversion.ADJ_KIND_DAMAGED, V3Conversion.adjustmentKindForReason("Torn seam damaged"))
        assertEquals(V3Conversion.ADJ_KIND_LOST, V3Conversion.adjustmentKindForReason("Missing 1 item"))
        assertEquals(V3Conversion.ADJ_KIND_COUNT_FIX, V3Conversion.adjustmentKindForReason("Stock recount"))
        assertEquals(V3Conversion.ADJ_KIND_OTHER, V3Conversion.adjustmentKindForReason("Manual note"))
    }
}

package com.zenkit.weather.domain.weather

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MoonPhaseTest {

    @Test
    fun `major phases map to kinds and illumination`() {
        val new = MoonPhaseCalculator.compute(0.0)
        assertNotNull(new)
        assertEquals(MoonPhaseKind.NEW_MOON, new.kind)
        assertEquals(0f, new.illumination)
        assertEquals(0, MoonPhaseCalculator.illuminationPercent(new))
        assertTrue(new.isWaxing)

        val firstQuarter = MoonPhaseCalculator.compute(0.25)
        assertNotNull(firstQuarter)
        assertEquals(MoonPhaseKind.FIRST_QUARTER, firstQuarter.kind)
        assertTrue(abs(firstQuarter.illumination - 0.5f) < 0.001f)
        assertEquals(50, MoonPhaseCalculator.illuminationPercent(firstQuarter))

        val full = MoonPhaseCalculator.compute(0.5)
        assertNotNull(full)
        assertEquals(MoonPhaseKind.FULL_MOON, full.kind)
        assertTrue(abs(full.illumination - 1f) < 0.001f)
        assertEquals(100, MoonPhaseCalculator.illuminationPercent(full))
        assertFalse(full.isWaxing)

        val lastQuarter = MoonPhaseCalculator.compute(0.75)
        assertNotNull(lastQuarter)
        assertEquals(MoonPhaseKind.LAST_QUARTER, lastQuarter.kind)
        assertTrue(abs(lastQuarter.illumination - 0.5f) < 0.001f)
        assertFalse(lastQuarter.isWaxing)
    }

    @Test
    fun `intermediate phases map to crescents and gibbous`() {
        assertEquals(MoonPhaseKind.WAXING_CRESCENT, MoonPhaseCalculator.compute(0.125)?.kind)
        assertEquals(MoonPhaseKind.WAXING_GIBBOUS, MoonPhaseCalculator.compute(0.375)?.kind)
        assertEquals(MoonPhaseKind.WANING_GIBBOUS, MoonPhaseCalculator.compute(0.625)?.kind)
        assertEquals(MoonPhaseKind.WANING_CRESCENT, MoonPhaseCalculator.compute(0.875)?.kind)
        assertTrue(MoonPhaseCalculator.compute(0.125)!!.isWaxing)
        assertFalse(MoonPhaseCalculator.compute(0.875)!!.isWaxing)
    }

    @Test
    fun `boundaries pick the nearest major phase`() {
        assertEquals(MoonPhaseKind.NEW_MOON, MoonPhaseCalculator.compute(0.06)?.kind)
        assertEquals(MoonPhaseKind.WAXING_CRESCENT, MoonPhaseCalculator.compute(0.07)?.kind)
        assertEquals(MoonPhaseKind.WAXING_CRESCENT, MoonPhaseCalculator.compute(0.18)?.kind)
        assertEquals(MoonPhaseKind.FIRST_QUARTER, MoonPhaseCalculator.compute(0.19)?.kind)
        assertEquals(MoonPhaseKind.FULL_MOON, MoonPhaseCalculator.compute(0.44)?.kind)
        assertEquals(MoonPhaseKind.FULL_MOON, MoonPhaseCalculator.compute(0.56)?.kind)
        assertEquals(MoonPhaseKind.LAST_QUARTER, MoonPhaseCalculator.compute(0.80)?.kind)
        assertEquals(MoonPhaseKind.WANING_CRESCENT, MoonPhaseCalculator.compute(0.82)?.kind)
        assertEquals(MoonPhaseKind.WANING_CRESCENT, MoonPhaseCalculator.compute(0.93)?.kind)
        assertEquals(MoonPhaseKind.NEW_MOON, MoonPhaseCalculator.compute(0.94)?.kind)
    }

    @Test
    fun `fractions outside 0 to 1 are normalized`() {
        assertEquals(MoonPhaseKind.FULL_MOON, MoonPhaseCalculator.compute(1.5)?.kind)
        assertEquals(MoonPhaseKind.FIRST_QUARTER, MoonPhaseCalculator.compute(-0.75)?.kind)
        assertEquals(0f, MoonPhaseCalculator.compute(2.0)?.phaseFraction)
    }

    @Test
    fun `invalid phase inputs return null`() {
        assertNull(MoonPhaseCalculator.compute(null))
        assertNull(MoonPhaseCalculator.compute(Double.NaN))
        assertNull(MoonPhaseCalculator.compute(Double.POSITIVE_INFINITY))
    }

    @Test
    fun `clock formatting extracts local time and rejects invalid values`() {
        assertEquals("00:22", MoonPhaseCalculator.formatClock("2026-12-31T00:22"))
        assertEquals("11:49", MoonPhaseCalculator.formatClock("2026-12-31T11:49"))
        assertNull(MoonPhaseCalculator.formatClock(null))
        assertNull(MoonPhaseCalculator.formatClock("2026-12-31"))
        assertNull(MoonPhaseCalculator.formatClock("2026-12-31T24:00"))
        assertNull(MoonPhaseCalculator.formatClock("2026-12-31T12:60"))
        assertNull(MoonPhaseCalculator.formatClock("bad"))
    }
}

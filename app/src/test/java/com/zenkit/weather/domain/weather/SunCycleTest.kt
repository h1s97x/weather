package com.zenkit.weather.domain.weather

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SunCycleTest {

    @Test
    fun `noon gives expected day length and progress`() {
        val cycle = SunCycleCalculator.compute(
            sunriseIso = "2026-12-28T07:35",
            sunsetIso = "2026-12-28T16:56",
            nowIso = "2026-12-28T12:00",
        )
        assertNotNull(cycle)
        assertEquals("07:35", cycle.sunriseClock)
        assertEquals("16:56", cycle.sunsetClock)
        assertEquals(561, cycle.dayLengthMinutes)
        assertTrue(cycle.isDayTime)
        assertTrue(abs(cycle.progress - 265f / 561f) < 0.001f, "progress=${cycle.progress}")
    }

    @Test
    fun `before sunrise progress is zero and not daytime`() {
        val cycle = SunCycleCalculator.compute("2026-12-28T07:35", "2026-12-28T16:56", "2026-12-28T05:00")
        assertNotNull(cycle)
        assertEquals(0f, cycle.progress)
        assertFalse(cycle.isDayTime)
    }

    @Test
    fun `at sunrise progress is zero and daytime`() {
        val cycle = SunCycleCalculator.compute("2026-12-28T07:35", "2026-12-28T16:56", "2026-12-28T07:35")
        assertNotNull(cycle)
        assertEquals(0f, cycle.progress)
        assertTrue(cycle.isDayTime)
    }

    @Test
    fun `at and after sunset progress is full`() {
        val atSunset = SunCycleCalculator.compute("2026-12-28T07:35", "2026-12-28T16:56", "2026-12-28T16:56")
        assertNotNull(atSunset)
        assertEquals(1f, atSunset.progress)
        assertTrue(atSunset.isDayTime)

        val evening = SunCycleCalculator.compute("2026-12-28T07:35", "2026-12-28T16:56", "2026-12-28T20:00")
        assertNotNull(evening)
        assertEquals(1f, evening.progress)
        assertFalse(evening.isDayTime)
    }

    @Test
    fun `daylight window across midnight wraps correctly`() {
        val afternoon = SunCycleCalculator.compute("2026-12-28T20:00", "2026-12-29T04:00", "2026-12-28T22:00")
        assertNotNull(afternoon)
        assertEquals(480, afternoon.dayLengthMinutes)
        assertTrue(afternoon.isDayTime)
        assertTrue(abs(afternoon.progress - 0.25f) < 0.001f)

        val earlyMorning = SunCycleCalculator.compute("2026-12-28T20:00", "2026-12-29T04:00", "2026-12-29T02:00")
        assertNotNull(earlyMorning)
        assertTrue(earlyMorning.isDayTime)
        assertTrue(abs(earlyMorning.progress - 0.75f) < 0.001f)

        val beforeSunrise = SunCycleCalculator.compute("2026-12-28T20:00", "2026-12-29T04:00", "2026-12-28T18:00")
        assertNotNull(beforeSunrise)
        assertFalse(beforeSunrise.isDayTime)
        assertEquals(0f, beforeSunrise.progress)
    }

    @Test
    fun `day length text uses hours and minutes`() {
        assertEquals("9小时21分", SunCycleCalculator.formatDayLength(561))
        assertEquals("1小时0分", SunCycleCalculator.formatDayLength(60))
        assertEquals("0小时45分", SunCycleCalculator.formatDayLength(45))
    }

    @Test
    fun `invalid inputs return null`() {
        assertNull(SunCycleCalculator.compute(null, "2026-12-28T16:56", "2026-12-28T12:00"))
        assertNull(SunCycleCalculator.compute("2026-12-28T07:35", null, "2026-12-28T12:00"))
        assertNull(SunCycleCalculator.compute("2026-12-28T07:35", "2026-12-28T16:56", "bad"))
        assertNull(SunCycleCalculator.compute("2026-12-28T07:35", "2026-12-28T07:35", "2026-12-28T12:00"))
        assertNull(SunCycleCalculator.compute("2026-12-28", "2026-12-28T16:56", "2026-12-28T12:00"))
    }
}

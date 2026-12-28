package com.zenkit.weather.domain.weather

import com.zenkit.weather.domain.model.HourlyPoint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class HourlyStripTest {

    private fun hour(time: String, temp: Double) = HourlyPoint(time, temp, 0, 0, true)

    private val afternoon = listOf(
        hour("2026-12-28T15:00", 2.5),
        hour("2026-12-28T16:00", 3.1),
        hour("2026-12-28T17:00", 1.8),
        hour("2026-12-28T18:00", 0.9),
    )

    @Test
    fun `sunset is inserted between hour 16 and hour 17`() {
        val items = HourlyStrip.build(
            hourly = afternoon,
            currentTimeIso = "2026-12-28T15:00",
            sunriseIso = "2026-12-28T07:35",
            sunsetIso = "2026-12-28T16:56",
            count = 4,
        )
        assertEquals(5, items.size)
        assertIs<HourlyStripItem.Hour>(items[0])
        assertIs<HourlyStripItem.Hour>(items[1])
        val sunset = assertIs<HourlyStripItem.Sunset>(items[2])
        assertEquals("2026-12-28T16:56", sunset.timeIso)
        val third = assertIs<HourlyStripItem.Hour>(items[3])
        assertEquals("2026-12-28T17:00", third.point.time)
        assertIs<HourlyStripItem.Hour>(items[4])
    }

    @Test
    fun `sunrise inside the window is inserted before the next hour`() {
        val morning = listOf(
            hour("2026-12-28T06:00", -4.0),
            hour("2026-12-28T07:00", -4.2),
            hour("2026-12-28T08:00", -2.0),
        )
        val items = HourlyStrip.build(
            hourly = morning,
            currentTimeIso = "2026-12-28T06:00",
            sunriseIso = "2026-12-28T07:35",
            sunsetIso = null,
        )
        assertEquals(4, items.size)
        assertEquals("2026-12-28T06:00", assertIs<HourlyStripItem.Hour>(items[0]).point.time)
        assertEquals("2026-12-28T07:00", assertIs<HourlyStripItem.Hour>(items[1]).point.time)
        val sunrise = assertIs<HourlyStripItem.Sunrise>(items[2])
        assertEquals("2026-12-28T07:35", sunrise.timeIso)
        assertEquals("2026-12-28T08:00", assertIs<HourlyStripItem.Hour>(items[3]).point.time)
    }

    @Test
    fun `events outside the window are skipped`() {
        val items = HourlyStrip.build(
            hourly = afternoon,
            currentTimeIso = "2026-12-28T15:00",
            sunriseIso = "2026-12-28T07:35",
            sunsetIso = "2026-12-28T16:56",
            count = 2,
        )
        assertEquals(2, items.size)
        assertTrue(items.all { it is HourlyStripItem.Hour })

        val noEvents = HourlyStrip.build(afternoon, "2026-12-28T15:00", null, null, count = 4)
        assertEquals(4, noEvents.size)
        assertTrue(noEvents.all { it is HourlyStripItem.Hour })
    }

    @Test
    fun `empty hourly yields empty strip`() {
        assertTrue(HourlyStrip.build(emptyList(), "2026-12-28T15:00", "2026-12-28T07:35", "2026-12-28T16:56").isEmpty())
    }
}

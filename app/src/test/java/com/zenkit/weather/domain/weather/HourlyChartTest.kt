package com.zenkit.weather.domain.weather

import com.zenkit.weather.domain.model.HourlyPoint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class HourlyChartTest {

    private fun hour(
        time: String,
        temp: Double = 10.0,
        prob: Int? = 0,
    ) = HourlyPoint(
        time = time,
        temperatureC = temp,
        weatherCode = 0,
        precipitationProbability = prob,
        isDay = true,
    )

    @Test
    fun `builds labels min max now fraction and ticks for short series`() {
        val data = assertNotNull(
            HourlyChart.build(
                hourly = listOf(
                    hour("2026-12-28T14:00", 9.0, 80),
                    hour("2026-12-28T15:00", 2.5, 5),
                    hour("2026-12-28T16:00", 3.1, null),
                ),
                currentTimeIso = "2026-12-28T15:30",
            ),
        )
        assertEquals(listOf("15:00", "16:00"), data.points.map { it.label })
        assertEquals(2.5, data.minTemperatureC)
        assertEquals(3.1, data.maxTemperatureC)
        assertEquals(0.5f, data.nowFraction)
        assertEquals(listOf(0, 1), data.tickIndices)
        assertEquals(0, data.points[1].precipitationProbability)
    }

    @Test
    fun `precipitation probability is clamped to zero through one hundred`() {
        val data = assertNotNull(
            HourlyChart.build(
                hourly = listOf(
                    hour("2026-12-28T15:00", 1.0, 150),
                    hour("2026-12-28T16:00", 2.0, -8),
                ),
                currentTimeIso = "2026-12-28T15:00",
            ),
        )
        assertEquals(listOf(100, 0), data.points.map { it.precipitationProbability })
        assertEquals(0f, data.nowFraction)
    }

    @Test
    fun `count truncates hours and non finite temperatures are skipped`() {
        val hours = listOf(
            hour("2026-12-28T15:00", Double.NaN, 10),
            hour("2026-12-28T16:00", 2.0, 10),
            hour("2026-12-28T17:00", 4.0, 20),
            hour("2026-12-28T18:00", 6.0, 30),
        )
        val data = assertNotNull(HourlyChart.build(hours, "2026-12-28T15:00", count = 3))
        assertEquals(listOf("16:00", "17:00", "18:00"), data.points.map { it.label })
        assertEquals(2.0, data.minTemperatureC)
        assertEquals(6.0, data.maxTemperatureC)
        assertEquals(3, data.points.size)
    }

    @Test
    fun `aligned ticks every six hours when there are at least thirteen points`() {
        val start = java.time.LocalDateTime.of(2026, 12, 28, 15, 0)
        val hours = (0 until 24).map { index ->
            val time = start.plusHours(index.toLong())
            hour("${time.year}-%02d-%02dT%02d:00".format(time.monthValue, time.dayOfMonth, time.hour), index.toDouble(), 0)
        }
        val data = assertNotNull(HourlyChart.build(hours, "2026-12-28T15:00", count = 24))
        assertEquals(List(24) { it }, data.points.indices.toList())
        assertEquals(listOf(3, 9, 15, 21), data.tickIndices)
    }

    @Test
    fun `single point and missing data edge cases`() {
        val single = assertNotNull(
            HourlyChart.build(listOf(hour("2026-12-28T15:00", 5.0, 20)), "2026-12-28T15:45"),
        )
        assertEquals(1, single.points.size)
        assertEquals(0f, single.nowFraction)
        assertEquals(listOf(0), single.tickIndices)

        assertNull(HourlyChart.build(emptyList(), "2026-12-28T15:00"))
        assertNull(HourlyChart.build(listOf(hour("2026-12-28T15:00")), "2026-12-28T15:00", count = 0))
        assertNull(HourlyChart.build(listOf(hour("2026-12-27T15:00")), "2026-12-28T15:00"))
        assertNull(HourlyChart.build(listOf(hour("2026-12-28T15:00", Double.POSITIVE_INFINITY)), "2026-12-28T15:00"))
    }

    @Test
    fun `now fraction is zero when current time cannot be parsed`() {
        val data = assertNotNull(
            HourlyChart.build(
                hourly = listOf(
                    hour("2026-12-28T15:00", 1.0),
                    hour("2026-12-28T16:00", 2.0),
                ),
                currentTimeIso = "not-a-time",
            ),
        )
        assertEquals(0f, data.nowFraction)
    }
}

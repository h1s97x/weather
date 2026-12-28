package com.zenkit.weather.domain.weather

import com.zenkit.weather.domain.model.DailyPoint
import com.zenkit.weather.domain.model.HourlyPoint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WeatherSlicesTest {

    private fun hour(time: String, temp: Double = 1.0) = HourlyPoint(
        time = time,
        temperatureC = temp,
        weatherCode = 0,
        precipitationProbability = 0,
        isDay = true,
    )

    private fun day(date: String) = DailyPoint(
        date = date,
        weatherCode = 1,
        maxTempC = 3.0,
        minTempC = -3.0,
        precipitationProbabilityMax = 10,
        windSpeedMaxKmh = 12.0,
        sunrise = "${date}T07:30",
        sunset = "${date}T17:00",
        uvIndexMax = 2.0,
    )

    @Test
    fun `next hours starts at current hour and returns 24 points`() {
        val hourly = (0 until 48).map { i ->
            hour("2026-12-${28 + i / 24}T%02d:00".format(i % 24), temp = i.toDouble())
        }
        val result = WeatherSlices.nextHours(hourly, "2026-12-28T15:00", count = 24)

        assertEquals(24, result.size)
        assertEquals("2026-12-28T15:00", result.first().time)
        assertEquals("2026-12-29T14:00", result.last().time)
    }

    @Test
    fun `next hours skips past hours and handles string boundary`() {
        val hourly = listOf(
            hour("2026-12-28T13:00"),
            hour("2026-12-28T14:00"),
            hour("2026-12-28T15:00"),
            hour("2026-12-28T16:00"),
        )
        val result = WeatherSlices.nextHours(hourly, "2026-12-28T15:00", count = 24)
        assertEquals(listOf("2026-12-28T15:00", "2026-12-28T16:00"), result.map { it.time })
    }

    @Test
    fun `next hours returns empty when nothing matches or list empty`() {
        assertTrue(WeatherSlices.nextHours(emptyList(), "2026-12-28T15:00").isEmpty())
        val past = listOf(hour("2026-12-27T23:00"))
        assertTrue(WeatherSlices.nextHours(past, "2026-12-28T15:00").isEmpty())
        assertTrue(WeatherSlices.nextHours(past, "2026-12-28T15:00", count = 0).isEmpty())
    }

    @Test
    fun `today picks matching date and falls back to first`() {
        val daily = listOf(day("2026-12-28"), day("2026-12-29"), day("2026-12-30"))
        assertEquals("2026-12-28", WeatherSlices.today(daily, "2026-12-28T15:00")?.date)
        assertEquals("2026-12-29", WeatherSlices.today(daily, "2026-12-29T00:30")?.date)
        assertEquals("2026-12-28", WeatherSlices.today(daily, "2027-01-05T08:00")?.date)
        assertEquals(null, WeatherSlices.today(emptyList(), "2026-12-28T15:00"))
    }
}

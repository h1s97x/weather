package com.zenkit.weather.data.remote

import com.zenkit.weather.TestFixtures
import com.zenkit.weather.data.WeatherDataException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OpenMeteoParserTest {

    @Test
    fun `parses current hourly and daily blocks`() {
        val snapshot = OpenMeteoParser.parse(TestFixtures.SAMPLE_JSON, fetchedAtMillis = 12345L)

        assertEquals("Asia/Shanghai", snapshot.timezone)
        assertEquals(28800, snapshot.utcOffsetSeconds)
        assertEquals(12345L, snapshot.fetchedAtMillis)

        val current = snapshot.current
        assertEquals("2026-12-28T15:00", current.time)
        assertEquals(2.5, current.temperatureC)
        assertEquals(-2.1, current.apparentTemperatureC)
        assertEquals(25, current.humidityPercent)
        assertEquals(0, current.weatherCode)
        assertTrue(current.isDay)
        assertEquals(0.0, current.precipitationMm)
        assertEquals(6.5, current.windSpeedKmh)
        assertEquals(188, current.windDirectionDegrees)
        assertEquals(1019.5, current.pressureHpa)

        assertEquals(3, snapshot.hourly.size)
        assertEquals("2026-12-28T16:00", snapshot.hourly[2].time)
        assertEquals(3.1, snapshot.hourly[2].temperatureC)
        assertEquals(2, snapshot.hourly[2].weatherCode)
        assertEquals(10, snapshot.hourly[2].precipitationProbability)
        assertTrue(snapshot.hourly[0].isDay)

        assertEquals(2, snapshot.daily.size)
        val day = snapshot.daily[0]
        assertEquals("2026-12-28", day.date)
        assertEquals(1, day.weatherCode)
        assertEquals(2.8, day.maxTempC)
        assertEquals(-4.7, day.minTempC)
        assertEquals(0, day.precipitationProbabilityMax)
        assertEquals(15.4, day.windSpeedMaxKmh)
        assertEquals("2026-12-28T07:35", day.sunrise)
        assertEquals("2026-12-28T16:56", day.sunset)
        assertEquals(2.35, day.uvIndexMax)
    }

    @Test
    fun `nullable optional fields are kept as null`() {
        val json = """
            {
              "timezone": "Asia/Shanghai",
              "utc_offset_seconds": 28800,
              "current": {
                "time": "2026-12-28T22:00",
                "temperature_2m": -3.0,
                "apparent_temperature": -7.0,
                "relative_humidity_2m": 60,
                "is_day": 0,
                "precipitation": 0.0,
                "weather_code": 0,
                "wind_speed_10m": 3.0,
                "wind_direction_10m": 10
              },
              "hourly": {
                "time": ["2026-12-28T22:00"],
                "temperature_2m": [-3.0],
                "weather_code": [0],
                "precipitation_probability": [null],
                "is_day": [0]
              },
              "daily": {
                "time": ["2026-12-28"],
                "weather_code": [0],
                "temperature_2m_max": [1.0],
                "temperature_2m_min": [-8.0],
                "precipitation_probability_max": [null],
                "wind_speed_10m_max": [null],
                "sunrise": ["2026-12-28T07:35"],
                "sunset": ["2026-12-28T16:56"],
                "uv_index_max": [null]
              }
            }
        """.trimIndent()
        val snapshot = OpenMeteoParser.parse(json, fetchedAtMillis = 1L)

        assertFalse(snapshot.current.isDay)
        assertNull(snapshot.current.pressureHpa)
        assertNull(snapshot.hourly.single().precipitationProbability)
        assertFalse(snapshot.hourly.single().isDay)
        val day = snapshot.daily.single()
        assertNull(day.precipitationProbabilityMax)
        assertNull(day.windSpeedMaxKmh)
        assertNull(day.uvIndexMax)
        assertEquals("2026-12-28T07:35", day.sunrise)
    }

    @Test
    fun `api error payload throws weather data exception with reason`() {
        val json = """{"error":true,"reason":"Latitude must be in range of -90 to 90"}"""
        val error = assertFailsWith<WeatherDataException> { OpenMeteoParser.parse(json, 1L) }
        assertTrue(error.message!!.contains("Latitude"))
    }

    @Test
    fun `missing required block throws weather data exception`() {
        assertFailsWith<WeatherDataException> { OpenMeteoParser.parse("{}", 1L) }
        assertFailsWith<WeatherDataException> { OpenMeteoParser.parse("not json", 1L) }
        assertFailsWith<WeatherDataException> {
            OpenMeteoParser.parse("""{"current":{}}""", 1L)
        }
    }
}

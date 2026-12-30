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
        assertEquals("2026-12-28T22:05", day.moonrise)
        assertEquals("2026-12-28T10:36", day.moonset)
        assertEquals(0.694, day.moonPhase)
        assertNull(snapshot.daily[1].moonrise)
        assertEquals("2026-12-29T11:02", snapshot.daily[1].moonset)
        assertNull(snapshot.daily[1].moonPhase)
    }

    @Test
    fun `parses wind gust dew point and cloud cover from current`() {
        val json = """
            {
              "current": {
                "time": "2026-12-28T15:00",
                "temperature_2m": 2.5,
                "weather_code": 0,
                "wind_gusts_10m": 21.4,
                "dew_point_2m": -7.8,
                "cloud_cover": 42
              },
              "hourly": {"time": [], "temperature_2m": [], "weather_code": []},
              "daily": {"time": [], "weather_code": [], "temperature_2m_max": [], "temperature_2m_min": []}
            }
        """.trimIndent()
        val current = OpenMeteoParser.parse(json, fetchedAtMillis = 1L).current

        assertEquals(21.4, current.windGustKmh)
        assertEquals(-7.8, current.dewPointC)
        assertEquals(42, current.cloudCoverPercent)
    }

    @Test
    fun `moon phase outside 0 to 1 is normalized and missing arrays stay null`() {
        val json = """
            {
              "current": {"time": "2026-12-28T15:00", "temperature_2m": 1.0, "weather_code": 0},
              "hourly": {"time": [], "temperature_2m": [], "weather_code": []},
              "daily": {
                "time": ["2026-12-28", "2026-12-29"],
                "weather_code": [0, 1],
                "temperature_2m_max": [3.0, 4.0],
                "temperature_2m_min": [-1.0, 0.0],
                "moon_phase": [1.25, -0.5]
              }
            }
        """.trimIndent()

        val days = OpenMeteoParser.parse(json, fetchedAtMillis = 1L).daily

        assertEquals(0.25, days[0].moonPhase)
        assertEquals(0.5, days[1].moonPhase)
        assertNull(days[0].moonrise)
        assertNull(days[0].moonset)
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
        assertNull(snapshot.current.visibilityMeters)
        assertNull(snapshot.current.windGustKmh)
        assertNull(snapshot.current.dewPointC)
        assertNull(snapshot.current.cloudCoverPercent)
        assertNull(snapshot.hourly.single().precipitationProbability)
        assertFalse(snapshot.hourly.single().isDay)
        val day = snapshot.daily.single()
        assertNull(day.precipitationProbabilityMax)
        assertNull(day.windSpeedMaxKmh)
        assertNull(day.uvIndexMax)
        assertNull(day.moonPhase)
        assertNull(day.moonrise)
        assertEquals("2026-12-28T07:35", day.sunrise)
    }

    @Test
    fun `parses minutely_15 from current time and caps at eight steps`() {
        val json = """
            {
              "current": {"time": "2026-12-28T15:00", "temperature_2m": 1.0, "weather_code": 0},
              "hourly": {"time": [], "temperature_2m": [], "weather_code": []},
              "daily": {"time": [], "weather_code": [], "temperature_2m_max": [], "temperature_2m_min": []},
              "minutely_15": {
                "time": ["2026-12-28T14:45", "2026-12-28T15:00", "2026-12-28T15:15", "2026-12-28T15:30", "2026-12-28T15:45", "2026-12-28T16:00", "2026-12-28T16:15", "2026-12-28T16:30", "2026-12-28T16:45", "2026-12-28T17:00", "2026-12-28T17:15", "2026-12-28T17:30"],
                "precipitation": [0.4, 0.5, 0.2, 0.0, 0.1, 0.3, 0.0, 0.0, 0.6, 0.7, 0.8, 0.9],
                "precipitation_probability": [5, null, 25, 35, 45, 55, 65, 75, 85, 95, 99, 100]
              }
            }
        """.trimIndent()

        val minutely = OpenMeteoParser.parse(json, fetchedAtMillis = 1L).minutely

        assertEquals(8, minutely.size)
        assertEquals("2026-12-28T15:00", minutely.first().time)
        assertEquals(0.5, minutely.first().precipitationMm)
        assertNull(minutely.first().precipitationProbability)
        assertEquals(25, minutely[1].precipitationProbability)
        assertEquals("2026-12-28T16:45", minutely.last().time)
        assertEquals(0.6, minutely.last().precipitationMm)
        assertEquals(85, minutely.last().precipitationProbability)
    }

    @Test
    fun `minutely_15 entries with null values are skipped`() {
        val json = """
            {
              "current": {"time": "2026-12-28T15:00", "temperature_2m": 1.0, "weather_code": 0},
              "hourly": {"time": [], "temperature_2m": [], "weather_code": []},
              "daily": {"time": [], "weather_code": [], "temperature_2m_max": [], "temperature_2m_min": []},
              "minutely_15": {
                "time": ["2026-12-28T15:00", null, "2026-12-28T15:15", "2026-12-28T15:30"],
                "precipitation": [null, 0.4, 0.0, 0.2],
                "precipitation_probability": [10, 20, null, 30]
              }
            }
        """.trimIndent()

        val minutely = OpenMeteoParser.parse(json, fetchedAtMillis = 1L).minutely

        assertEquals(listOf("2026-12-28T15:15", "2026-12-28T15:30"), minutely.map { it.time })
        assertNull(minutely.first().precipitationProbability)
        assertEquals(0.2, minutely.last().precipitationMm)
        assertEquals(30, minutely.last().precipitationProbability)
    }

    @Test
    fun `missing minutely_15 block yields empty list`() {
        val snapshot = OpenMeteoParser.parse(TestFixtures.SAMPLE_JSON, fetchedAtMillis = 1L)
        assertTrue(snapshot.minutely.isEmpty())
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

    @Test
    fun `null entries in hourly and daily arrays are skipped`() {
        val json = """
            {
              "current": {"time": "2026-12-28T15:00", "temperature_2m": 1.0, "weather_code": 0},
              "hourly": {
                "time": ["2026-12-28T14:00", "2026-12-28T15:00", "2026-12-28T16:00"],
                "temperature_2m": [0.5, null, 2.0],
                "weather_code": [0, 1, 2],
                "is_day": [null, 1, 1]
              },
              "daily": {
                "time": ["2026-12-28", "2026-12-29", "2026-12-30"],
                "weather_code": [0, 1, 2],
                "temperature_2m_max": [3.0, null, 5.0],
                "temperature_2m_min": [-4.0, -3.0, -2.0]
              }
            }
        """.trimIndent()
        val snapshot = OpenMeteoParser.parse(json, fetchedAtMillis = 1L)

        assertEquals(listOf("2026-12-28T14:00", "2026-12-28T16:00"), snapshot.hourly.map { it.time })
        assertEquals(listOf(0.5, 2.0), snapshot.hourly.map { it.temperatureC })
        assertTrue(snapshot.hourly.first().isDay)
        assertEquals(listOf("2026-12-28", "2026-12-30"), snapshot.daily.map { it.date })
        assertEquals(listOf(3.0, 5.0), snapshot.daily.map { it.maxTempC })
    }

    @Test
    fun `null current optional fields fall back to defaults`() {
        val json = """
            {
              "current": {
                "time": "2026-12-28T15:00",
                "temperature_2m": 4.0,
                "apparent_temperature": null,
                "relative_humidity_2m": null,
                "weather_code": 1,
                "is_day": null,
                "precipitation": null,
                "wind_speed_10m": null,
                "wind_direction_10m": null
              },
              "hourly": {"time": [], "temperature_2m": [], "weather_code": []},
              "daily": {"time": [], "weather_code": [], "temperature_2m_max": [], "temperature_2m_min": []}
            }
        """.trimIndent()
        val current = OpenMeteoParser.parse(json, fetchedAtMillis = 1L).current

        assertEquals(4.0, current.apparentTemperatureC)
        assertEquals(0, current.humidityPercent)
        assertTrue(current.isDay)
        assertEquals(0.0, current.precipitationMm)
        assertEquals(0.0, current.windSpeedKmh)
        assertEquals(0, current.windDirectionDegrees)
    }

    @Test
    fun `optional arrays shorter than required arrays default safely`() {
        val json = """
            {
              "current": {"time": "2026-12-28T15:00", "temperature_2m": 1.0, "weather_code": 0},
              "hourly": {
                "time": ["2026-12-28T15:00", "2026-12-28T16:00"],
                "temperature_2m": [1.0, 2.0],
                "weather_code": [0, 1],
                "precipitation_probability": [10],
                "is_day": []
              },
              "daily": {
                "time": ["2026-12-28", "2026-12-29"],
                "weather_code": [0, 1],
                "temperature_2m_max": [3.0, 4.0],
                "temperature_2m_min": [-1.0, 0.0],
                "sunrise": ["2026-12-28T07:35"],
                "uv_index_max": [2.0]
              }
            }
        """.trimIndent()
        val snapshot = OpenMeteoParser.parse(json, fetchedAtMillis = 1L)

        assertEquals(listOf(10, null), snapshot.hourly.map { it.precipitationProbability })
        assertTrue(snapshot.hourly.all { it.isDay })
        assertEquals("2026-12-28T07:35", snapshot.daily.first().sunrise)
        assertNull(snapshot.daily.last().sunrise)
        assertEquals(2.0, snapshot.daily.first().uvIndexMax)
        assertNull(snapshot.daily.last().uvIndexMax)
        assertNull(snapshot.daily.first().windSpeedMaxKmh)
    }

    @Test
    fun `current missing required temperature throws weather data exception`() {
        val json = """
            {
              "current": {"time": "2026-12-28T15:00", "weather_code": 0},
              "hourly": {"time": [], "temperature_2m": [], "weather_code": []},
              "daily": {"time": [], "weather_code": [], "temperature_2m_max": [], "temperature_2m_min": []}
            }
        """.trimIndent()
        assertFailsWith<WeatherDataException> { OpenMeteoParser.parse(json, 1L) }
    }

    @Test
    fun `non-finite numbers are skipped or fall back to defaults`() {
        val json = """
            {
              "current": {
                "time": "2026-12-28T15:00",
                "temperature_2m": 4.0,
                "apparent_temperature": 1e400,
                "wind_speed_10m": 1e400,
                "weather_code": 0
              },
              "hourly": {
                "time": ["2026-12-28T15:00", "2026-12-28T16:00"],
                "temperature_2m": [1.0, 1e400],
                "weather_code": [0, 1],
                "precipitation_probability": [10, 20]
              },
              "daily": {
                "time": ["2026-12-28", "2026-12-29"],
                "weather_code": [0, 1],
                "temperature_2m_max": [1e400, 5.0],
                "temperature_2m_min": [-1.0, -2.0],
                "uv_index_max": [1e400, 2.0]
              }
            }
        """.trimIndent()

        val snapshot = OpenMeteoParser.parse(json, fetchedAtMillis = 1L)

        assertEquals(4.0, snapshot.current.apparentTemperatureC)
        assertEquals(0.0, snapshot.current.windSpeedKmh)
        assertEquals(listOf("2026-12-28T15:00"), snapshot.hourly.map { it.time })
        assertEquals(10, snapshot.hourly.first().precipitationProbability)
        assertEquals(listOf("2026-12-29"), snapshot.daily.map { it.date })
        assertEquals(2.0, snapshot.daily.first().uvIndexMax)
    }

    @Test
    fun `non-finite current temperature throws weather data exception`() {
        val json = """
            {
              "current": {"time": "2026-12-28T15:00", "temperature_2m": 1e400, "weather_code": 0},
              "hourly": {"time": [], "temperature_2m": [], "weather_code": []},
              "daily": {"time": [], "weather_code": [], "temperature_2m_max": [], "temperature_2m_min": []}
            }
        """.trimIndent()
        assertFailsWith<WeatherDataException> { OpenMeteoParser.parse(json, 1L) }
    }

    @Test
    fun `hourly missing required array throws weather data exception`() {
        val json = """
            {
              "current": {"time": "2026-12-28T15:00", "temperature_2m": 1.0, "weather_code": 0},
              "hourly": {"time": ["2026-12-28T15:00"], "weather_code": [0]},
              "daily": {"time": [], "weather_code": [], "temperature_2m_max": [], "temperature_2m_min": []}
            }
        """.trimIndent()
        val error = assertFailsWith<WeatherDataException> { OpenMeteoParser.parse(json, 1L) }
        assertTrue(error.message!!.contains("hourly.temperature_2m"))
    }
}

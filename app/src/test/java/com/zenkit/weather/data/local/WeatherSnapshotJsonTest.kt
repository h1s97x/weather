package com.zenkit.weather.data.local

import com.zenkit.weather.TestFixtures
import com.zenkit.weather.data.WeatherDataException
import com.zenkit.weather.domain.model.AirQualityData
import com.zenkit.weather.domain.model.AirQualityHourlyPoint
import com.zenkit.weather.domain.model.MinutelyPoint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WeatherSnapshotJsonTest {

    @Test
    fun `round trip preserves every field including nulls`() {
        val original = TestFixtures.sampleSnapshot(fetchedAtMillis = 987654321L)

        val decoded = WeatherSnapshotJson.decode(WeatherSnapshotJson.encode(original))

        assertEquals(original, decoded)
        assertNull(decoded.hourly[1].precipitationProbability)
        assertNull(decoded.daily[1].uvIndexMax)
        assertEquals("2026-12-28T22:05", decoded.daily[0].moonrise)
        assertEquals("2026-12-28T10:36", decoded.daily[0].moonset)
        assertEquals(0.694, decoded.daily[0].moonPhase)
        assertNull(decoded.daily[1].moonPhase)
    }

    @Test
    fun `cache without moon fields decodes with nulls and normalizes out of range phases`() {
        val root = org.json.JSONObject(WeatherSnapshotJson.encode(TestFixtures.sampleSnapshot()))
        val first = root.getJSONArray("daily").getJSONObject(0)
        first.remove("moonrise")
        first.remove("moonset")
        first.put("moonPhase", 1.25)

        val decoded = WeatherSnapshotJson.decode(root.toString())

        assertNull(decoded.daily[0].moonrise)
        assertNull(decoded.daily[0].moonset)
        assertEquals(0.25, decoded.daily[0].moonPhase)
    }

    @Test
    fun `non-finite cached numbers decode as null`() {
        val encoded = WeatherSnapshotJson.encode(TestFixtures.sampleSnapshot())
        val patched = encoded.replace("\"pressureHpa\":1019.5", "\"pressureHpa\":1e400")
        assertTrue(patched != encoded, encoded)

        val decoded = WeatherSnapshotJson.decode(patched)

        assertNull(decoded.current.pressureHpa)
    }

    @Test
    fun `round trip keeps negative temperatures and empty lists`() {
        val original = TestFixtures.sampleSnapshot().copy(hourly = emptyList(), daily = emptyList())

        val decoded = WeatherSnapshotJson.decode(WeatherSnapshotJson.encode(original))

        assertEquals(original, decoded)
    }

    @Test
    fun `round trip preserves visibility and air quality`() {
        val base = TestFixtures.sampleSnapshot(fetchedAtMillis = 123L)
        val original = base.copy(
            current = base.current.copy(visibilityMeters = 18880.0),
            airQuality = AirQualityData(
                time = "2026-12-28T15:00",
                pm25 = 23.1,
                pm10 = 45.2,
                ozone = 88.0,
                no2 = 31.5,
                so2 = 4.2,
                co = 540.0,
                usAqi = 52,
                europeanAqi = 41,
            ),
        )

        val decoded = WeatherSnapshotJson.decode(WeatherSnapshotJson.encode(original))

        assertEquals(original, decoded)
        assertEquals(18880.0, decoded.current.visibilityMeters)
        assertEquals(23.1, decoded.airQuality?.pm25)
        assertEquals(52, decoded.airQuality?.usAqi)
        assertTrue(decoded.airQuality?.hourly?.isEmpty() == true)
    }

    @Test
    fun `round trip preserves hourly air quality forecast`() {
        val base = TestFixtures.sampleSnapshot(fetchedAtMillis = 321L)
        val original = base.copy(
            airQuality = AirQualityData(
                time = "2026-12-28T15:00",
                pm25 = 23.1,
                hourly = listOf(
                    AirQualityHourlyPoint("2026-12-28T15:00", pm25 = 23.1, pm10 = 45.2, co = 540.0),
                    AirQualityHourlyPoint("2026-12-28T16:00", pm25 = 61.5),
                ),
            ),
        )

        val decoded = WeatherSnapshotJson.decode(WeatherSnapshotJson.encode(original))

        assertEquals(original, decoded)
        assertEquals(2, decoded.airQuality?.hourly?.size)
        assertEquals(45.2, decoded.airQuality?.hourly?.get(0)?.pm10)
        assertEquals(540.0, decoded.airQuality?.hourly?.get(0)?.co)
        assertNull(decoded.airQuality?.hourly?.get(0)?.ozone)
        assertEquals(61.5, decoded.airQuality?.hourly?.get(1)?.pm25)
        assertNull(decoded.airQuality?.hourly?.get(1)?.pm10)
    }

    @Test
    fun `round trip preserves wind gust dew point and cloud cover`() {
        val base = TestFixtures.sampleSnapshot(fetchedAtMillis = 456L)
        val original = base.copy(
            current = base.current.copy(
                windGustKmh = 21.4,
                dewPointC = -7.8,
                cloudCoverPercent = 42,
            ),
        )

        val decoded = WeatherSnapshotJson.decode(WeatherSnapshotJson.encode(original))

        assertEquals(original, decoded)
        assertEquals(21.4, decoded.current.windGustKmh)
        assertEquals(-7.8, decoded.current.dewPointC)
        assertEquals(42, decoded.current.cloudCoverPercent)
    }

    @Test
    fun `round trip preserves minutely points`() {
        val base = TestFixtures.sampleSnapshot(fetchedAtMillis = 789L)
        val original = base.copy(
            minutely = listOf(
                MinutelyPoint("2026-12-28T15:00", 0.5, 60),
                MinutelyPoint("2026-12-28T15:15", 0.0, null),
            ),
        )

        val decoded = WeatherSnapshotJson.decode(WeatherSnapshotJson.encode(original))

        assertEquals(original, decoded)
        assertEquals(2, decoded.minutely.size)
        assertEquals(0.5, decoded.minutely[0].precipitationMm)
        assertEquals(60, decoded.minutely[0].precipitationProbability)
        assertNull(decoded.minutely[1].precipitationProbability)
    }

    @Test
    fun `v1 cache json without new fields decodes with nulls`() {
        val v1 = """
            {
              "timezone": "Asia/Shanghai",
              "utcOffsetSeconds": 28800,
              "fetchedAtMillis": 1000,
              "current": {
                "time": "2026-12-28T15:00",
                "temperatureC": 2.5,
                "apparentTemperatureC": -2.1,
                "humidityPercent": 25,
                "weatherCode": 0,
                "isDay": true,
                "precipitationMm": 0.0,
                "windSpeedKmh": 6.5,
                "windDirectionDegrees": 188,
                "pressureHpa": 1019.5
              },
              "hourly": [],
              "daily": []
            }
        """.trimIndent()

        val decoded = WeatherSnapshotJson.decode(v1)

        assertEquals(1000L, decoded.fetchedAtMillis)
        assertEquals(2.5, decoded.current.temperatureC)
        assertNull(decoded.current.visibilityMeters)
        assertNull(decoded.current.windGustKmh)
        assertNull(decoded.current.dewPointC)
        assertNull(decoded.current.cloudCoverPercent)
        assertNull(decoded.airQuality)
        assertTrue(decoded.minutely.isEmpty())
    }

    @Test
    fun `invalid json throws weather data exception`() {
        assertFailsWith<WeatherDataException> { WeatherSnapshotJson.decode("not-json") }
        assertFailsWith<WeatherDataException> { WeatherSnapshotJson.decode("{}") }
        assertFailsWith<WeatherDataException> { WeatherSnapshotJson.decode("{") }
        assertFailsWith<WeatherDataException> { WeatherSnapshotJson.decode("null") }
    }

    @Test
    fun `malformed nested entries throw weather data exception`() {
        val encoded = WeatherSnapshotJson.encode(TestFixtures.sampleSnapshot())

        val missingHourlyTime = org.json.JSONObject(encoded).apply {
            getJSONArray("hourly").getJSONObject(0).remove("time")
        }
        assertFailsWith<WeatherDataException> { WeatherSnapshotJson.decode(missingHourlyTime.toString()) }

        val nullDailyDate = org.json.JSONObject(encoded).apply {
            getJSONArray("daily").getJSONObject(0).put("date", org.json.JSONObject.NULL)
        }
        assertFailsWith<WeatherDataException> { WeatherSnapshotJson.decode(nullDailyDate.toString()) }

        val nonObjectDailyEntry = org.json.JSONObject(encoded).apply {
            getJSONArray("daily").put("oops")
        }
        assertFailsWith<WeatherDataException> { WeatherSnapshotJson.decode(nonObjectDailyEntry.toString()) }

        val missingTimezone = org.json.JSONObject(encoded).apply { remove("timezone") }
        assertFailsWith<WeatherDataException> { WeatherSnapshotJson.decode(missingTimezone.toString()) }
    }

    @Test
    fun `non object air quality is ignored instead of failing decode`() {
        val withBrokenAirQuality = org.json.JSONObject(WeatherSnapshotJson.encode(TestFixtures.sampleSnapshot()))
            .put("airQuality", "broken")

        val decoded = WeatherSnapshotJson.decode(withBrokenAirQuality.toString())

        assertEquals(TestFixtures.sampleSnapshot(), decoded)
        assertNull(decoded.airQuality)
    }
}

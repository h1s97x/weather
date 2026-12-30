package com.zenkit.weather.data.remote

import com.zenkit.weather.data.WeatherDataException
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OpenMeteoAirQualityApiTest {

    private class FakeTransport(private val response: String) : HttpTransport {
        var lastUrl: String? = null
        var calls = 0
        override suspend fun get(url: String): String {
            calls++
            lastUrl = url
            return response
        }
    }

    private val sampleJson = """
        {
          "latitude": 39.9,
          "longitude": 116.4,
          "current_units": {"pm2_5": "μg/m³", "us_aqi": "USAQI"},
          "current": {
            "time": "2026-12-28T15:00",
            "interval": 3600,
            "pm10": 45.2,
            "pm2_5": 23.1,
            "carbon_monoxide": 540.0,
            "nitrogen_dioxide": 31.5,
            "sulphur_dioxide": 4.2,
            "ozone": 88.0,
            "us_aqi": 52,
            "european_aqi": 41
          }
        }
    """.trimIndent()

    @Test
    fun `builds air quality url with documented parameters`() {
        val url = OpenMeteoAirQualityApi.buildUrl(39.9042, 116.4074)
        assertTrue(url.startsWith("https://air-quality-api.open-meteo.com/v1/air-quality?"))
        assertTrue(url.contains("latitude=39.9042&longitude=116.4074"))
        assertTrue(url.contains("current=pm10,pm2_5,carbon_monoxide,nitrogen_dioxide,sulphur_dioxide,ozone,us_aqi,european_aqi"))
        assertTrue(url.contains("hourly=pm10,pm2_5,carbon_monoxide,nitrogen_dioxide,sulphur_dioxide,ozone"))
        assertTrue(url.contains("forecast_days=3"))
        assertTrue(url.contains("timezone=auto"))
    }

    @Test
    fun `fetchAirQuality calls transport and parses fields`() = runBlocking {
        val transport = FakeTransport(sampleJson)
        val api = OpenMeteoAirQualityApi(transport)

        val air = api.fetchAirQuality(39.9, 116.4)

        assertEquals(1, transport.calls)
        assertEquals(OpenMeteoAirQualityApi.buildUrl(39.9, 116.4), transport.lastUrl)
        assertEquals("2026-12-28T15:00", air.time)
        assertEquals(23.1, air.pm25)
        assertEquals(45.2, air.pm10)
        assertEquals(88.0, air.ozone)
        assertEquals(31.5, air.no2)
        assertEquals(4.2, air.so2)
        assertEquals(540.0, air.co)
        assertEquals(52, air.usAqi)
        assertEquals(41, air.europeanAqi)
    }

    @Test
    fun `parser treats missing fields as null`() {
        val air = OpenMeteoAirQualityParser.parse("""{"current":{"time":"2026-12-28T15:00","pm2_5":null}}""")
        assertEquals("2026-12-28T15:00", air.time)
        assertNull(air.pm25)
        assertNull(air.pm10)
        assertNull(air.ozone)
        assertNull(air.no2)
        assertNull(air.so2)
        assertNull(air.co)
        assertNull(air.usAqi)
        assertNull(air.europeanAqi)
        assertTrue(air.hourly.isEmpty())
    }

    @Test
    fun `parser reads hourly forecast and skips blank hours`() {
        val json = """
            {
              "current": {"time": "2026-12-28T15:00", "pm2_5": 23.1},
              "hourly": {
                "time": ["2026-12-28T15:00", "2026-12-28T16:00", "2026-12-28T17:00", null],
                "pm2_5": [23.1, null, 61.5, 10.0],
                "pm10": [45.2, null, 88.0, null],
                "ozone": [88.0, null, 70.0, null],
                "nitrogen_dioxide": [31.5, null, 40.0, null],
                "sulphur_dioxide": [4.2, null, 5.0, null],
                "carbon_monoxide": [540.0, null, null, null]
              }
            }
        """.trimIndent()

        val air = OpenMeteoAirQualityParser.parse(json)

        assertEquals(2, air.hourly.size)
        val first = air.hourly[0]
        assertEquals("2026-12-28T15:00", first.time)
        assertEquals(23.1, first.pm25)
        assertEquals(45.2, first.pm10)
        assertEquals(88.0, first.ozone)
        assertEquals(31.5, first.no2)
        assertEquals(4.2, first.so2)
        assertEquals(540.0, first.co)
        val second = air.hourly[1]
        assertEquals("2026-12-28T17:00", second.time)
        assertEquals(61.5, second.pm25)
        assertEquals(88.0, second.pm10)
        assertNull(second.co)
    }

    @Test
    fun `non-finite pollutant values are treated as missing`() {
        val air = OpenMeteoAirQualityParser.parse(
            """{"current":{"time":"2026-12-28T15:00","pm2_5":1e400,"pm10":45.2,"us_aqi":52}}""",
        )
        assertNull(air.pm25)
        assertEquals(45.2, air.pm10)
        assertEquals(52, air.usAqi)
    }

    @Test
    fun `parser rejects error object and missing current block`() {
        val error = assertFailsWith<WeatherDataException> {
            OpenMeteoAirQualityParser.parse("""{"error":true,"reason":"Latitude must be in range"}""")
        }
        assertTrue(error.message!!.contains("Latitude"))
        assertFailsWith<WeatherDataException> { OpenMeteoAirQualityParser.parse("""{"latitude":39.9}""") }
        assertFailsWith<WeatherDataException> { OpenMeteoAirQualityParser.parse("not-json") }
    }
}

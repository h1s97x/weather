package com.zenkit.weather.data.remote

import com.zenkit.weather.TestFixtures
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OpenMeteoApiTest {

    private class FakeTransport(private val response: String) : HttpTransport {
        var lastUrl: String? = null
        override suspend fun get(url: String): String {
            lastUrl = url
            return response
        }
    }

    @Test
    fun `builds forecast url with documented parameters`() {
        val url = OpenMeteoApi.buildForecastUrl(39.9042, 116.4074, 7)
        assertTrue(url.startsWith("https://api.open-meteo.com/v1/forecast?"))
        assertTrue(url.contains("latitude=39.9042"))
        assertTrue(url.contains("longitude=116.4074"))
        assertTrue(url.contains("current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation,weather_code,wind_speed_10m,wind_direction_10m,wind_gusts_10m,dew_point_2m,cloud_cover,surface_pressure,visibility"))
        assertTrue(url.contains("past_days=1"))
        assertTrue(url.contains("hourly=temperature_2m,weather_code,precipitation_probability,is_day"))
        assertTrue(url.contains("minutely_15=precipitation,precipitation_probability"))
        assertTrue(
            url.contains(
                "daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max," +
                    "wind_speed_10m_max,sunrise,sunset,uv_index_max,moonrise,moonset,moon_phase",
            ),
        )
        assertTrue(url.contains("timezone=auto"))
        assertTrue(url.contains("forecast_days=7"))
        assertTrue(url.contains("temperature_unit=celsius"))
        assertTrue(url.contains("wind_speed_unit=kmh"))
        assertTrue(url.contains("precipitation_unit=mm"))
        assertTrue(url.contains("timeformat=iso8601"))
    }

    @Test
    fun `forecast days are clamped to open-meteo range`() {
        assertTrue(OpenMeteoApi.buildForecastUrl(0.0, 0.0, 99).contains("forecast_days=16"))
        assertTrue(OpenMeteoApi.buildForecastUrl(0.0, 0.0, 0).contains("forecast_days=1"))
    }

    @Test
    fun `uses locale-safe decimal coordinates`() {
        val url = OpenMeteoApi.buildForecastUrl(31.2304, 121.4737, 7)
        assertTrue(url.contains("latitude=31.2304&longitude=121.4737"))
    }

    @Test
    fun `fetchForecast calls transport and parses with injected clock`() = runBlocking {
        val transport = FakeTransport(TestFixtures.SAMPLE_JSON)
        val api = OpenMeteoApi(transport, clock = { 42L })

        val snapshot = api.fetchForecast(39.9042, 116.4074)

        assertEquals(42L, snapshot.fetchedAtMillis)
        assertEquals(2.5, snapshot.current.temperatureC)
        assertTrue(transport.lastUrl!!.contains("latitude=39.9042&longitude=116.4074"))
    }
}

package com.zenkit.weather.domain.mapping

import com.zenkit.weather.domain.model.AirQualityData
import com.zenkit.weather.domain.model.AirQualityHourlyPoint
import com.zenkit.weather.domain.text.WeatherTextKey
import com.zenkit.weather.domain.text.WeatherTexts
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class AqiForecastTest {

    private fun hour(
        day: Int,
        hour: Int,
        pm25: Double? = null,
        pm10: Double? = null,
        ozone: Double? = null,
    ): AirQualityHourlyPoint {
        val time = String.format(Locale.US, "2026-12-%02dT%02d:00", day, hour)
        return AirQualityHourlyPoint(time = time, pm25 = pm25, pm10 = pm10, ozone = ozone)
    }

    private fun air(vararg points: AirQualityHourlyPoint): AirQualityData =
        AirQualityData(time = "2026-12-28T15:00", hourly = points.toList())

    @Test
    fun `missing forecast data or unparsable time returns null`() {
        assertNull(AqiForecastCalculator.compute(null, "2026-12-28T15:00"))
        assertNull(AqiForecastCalculator.compute(AirQualityData(time = "2026-12-28T15:00"), "2026-12-28T15:00"))
        val data = air(hour(28, 16, pm25 = 75.0))
        assertNull(AqiForecastCalculator.compute(data, "not-a-time"))
        assertNull(AqiForecastCalculator.compute(data, ""))
    }

    @Test
    fun `hours without any pollutant and hours without a future point return null`() {
        assertNull(AqiForecastCalculator.compute(air(hour(28, 16)), "2026-12-28T15:00"))
        assertNull(AqiForecastCalculator.compute(air(hour(28, 14, pm25 = 115.0)), "2026-12-28T15:00"))
    }

    @Test
    fun `next 24h window excludes current past and beyond 24h hours`() {
        val data = air(
            hour(28, 14, pm25 = 400.0),
            hour(28, 15, pm25 = 300.0),
            hour(28, 16, pm25 = 75.0),
            hour(28, 20, pm25 = 115.0),
            hour(28, 23, pm25 = 10.0),
            hour(29, 0, pm25 = 10.0),
            hour(29, 15, pm25 = 10.0),
            hour(29, 16, pm25 = 350.0),
            hour(30, 1, pm25 = 400.0),
        )

        val forecast = assertNotNull(AqiForecastCalculator.compute(data, "2026-12-28T15:30"))

        val peak = forecast.next24hPeak
        assertEquals(150, peak.aqi)
        assertEquals("轻度污染", peak.levelName)
        assertEquals(ChinaAqi.levelColors[2], peak.colorArgb)
        assertEquals("20:00", peak.timeLabel)
    }

    @Test
    fun `tomorrow peak uses the calendar day even when outside the 24h window`() {
        val data = air(
            hour(28, 14, pm25 = 75.0),
            hour(29, 20, pm25 = 115.0),
            hour(30, 1, pm25 = 250.0),
        )

        val forecast = assertNotNull(AqiForecastCalculator.compute(data, "2026-12-28T01:00"))

        assertEquals(100, forecast.next24hPeak.aqi)
        assertEquals("良", forecast.next24hPeak.levelName)
        assertEquals("14:00", forecast.next24hPeak.timeLabel)
        val tomorrow = assertNotNull(forecast.tomorrowPeak)
        assertEquals(150, tomorrow.aqi)
        assertEquals("轻度污染", tomorrow.levelName)
        assertEquals(ChinaAqi.levelColors[2], tomorrow.colorArgb)
        assertNull(tomorrow.timeLabel)
    }

    @Test
    fun `peak at exactly now plus 24 hours is included`() {
        val data = air(
            hour(28, 15, pm25 = 250.0),
            hour(29, 15, pm25 = 115.0),
        )

        val forecast = assertNotNull(AqiForecastCalculator.compute(data, "2026-12-28T15:00"))

        assertEquals(150, forecast.next24hPeak.aqi)
        assertEquals("15:00", forecast.next24hPeak.timeLabel)
        assertEquals(150, forecast.tomorrowPeak?.aqi)
    }

    @Test
    fun `equal peaks pick the earliest hour`() {
        val data = air(
            hour(28, 18, pm25 = 75.0),
            hour(28, 16, pm25 = 75.0),
            hour(28, 20, pm25 = 75.0),
        )

        val forecast = assertNotNull(AqiForecastCalculator.compute(data, "2026-12-28T15:00"))

        assertEquals(100, forecast.next24hPeak.aqi)
        assertEquals("16:00", forecast.next24hPeak.timeLabel)
        assertNull(forecast.tomorrowPeak)
    }

    @Test
    fun `hours with a single pollutant use its chinese aqi`() {
        val data = air(
            hour(28, 16),
            hour(28, 17, ozone = 88.0),
        )

        val forecast = assertNotNull(AqiForecastCalculator.compute(data, "2026-12-28T15:00"))

        assertEquals(28, forecast.next24hPeak.aqi)
        assertEquals("优", forecast.next24hPeak.levelName)
        assertEquals(ChinaAqi.levelColors[0], forecast.next24hPeak.colorArgb)
        assertEquals("17:00", forecast.next24hPeak.timeLabel)
        assertNull(forecast.tomorrowPeak)
    }

    @Test
    fun `level names come from the supplied text provider`() {
        val custom = object : WeatherTexts {
            override fun text(key: WeatherTextKey, vararg args: Any): String =
                "K:" + key.name + ":" + args.joinToString(",")
        }
        val data = air(
            hour(28, 16, pm25 = 115.0),
            hour(29, 10, pm25 = 75.0),
        )

        val forecast = assertNotNull(AqiForecastCalculator.compute(data, "2026-12-28T15:00", custom))

        assertEquals("K:AQI_LEVEL_3:", forecast.next24hPeak.levelName)
        assertEquals("K:AQI_LEVEL_2:", forecast.tomorrowPeak?.levelName)
    }
}

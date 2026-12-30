package com.zenkit.weather.domain.mapping

import com.zenkit.weather.domain.model.AirQualityData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChinaAqiTest {

    @Test
    fun `level index follows china aqi thresholds`() {
        assertEquals(0, ChinaAqi.levelIndex(0))
        assertEquals(0, ChinaAqi.levelIndex(50))
        assertEquals(1, ChinaAqi.levelIndex(51))
        assertEquals(1, ChinaAqi.levelIndex(100))
        assertEquals(2, ChinaAqi.levelIndex(101))
        assertEquals(2, ChinaAqi.levelIndex(150))
        assertEquals(3, ChinaAqi.levelIndex(151))
        assertEquals(3, ChinaAqi.levelIndex(200))
        assertEquals(4, ChinaAqi.levelIndex(201))
        assertEquals(4, ChinaAqi.levelIndex(300))
        assertEquals(5, ChinaAqi.levelIndex(301))
        assertEquals(5, ChinaAqi.levelIndex(500))
    }

    @Test
    fun `pm25 converts to iaqi with breakpoints and ceiling`() {
        assertEquals(50, aqiOf(pm25 = 35.0).aqi)
        assertEquals(100, aqiOf(pm25 = 75.0).aqi)
        assertEquals(150, aqiOf(pm25 = 115.0).aqi)
        assertEquals(69, aqiOf(pm25 = 50.0).aqi)
        assertEquals(119, aqiOf(pm25 = 90.0).aqi)
        assertEquals(500, aqiOf(pm25 = 600.0).aqi)
        assertEquals(0, aqiOf(pm25 = -5.0).aqi)
    }

    @Test
    fun `compute picks the worst pollutant and names it as primary`() {
        val info = ChinaAqi.compute(
            AirQualityData(
                time = "2026-12-28T15:00",
                pm25 = 50.0,
                pm10 = 30.0,
                ozone = 100.0,
            ),
        )
        assertNotNull(info)
        assertEquals(69, info.aqi)
        assertEquals("良", info.levelName)
        assertEquals("PM2.5", info.primaryPollutant)
    }

    @Test
    fun `compute converts co from micrograms to milligrams`() {
        val info = ChinaAqi.compute(AirQualityData(time = "t", co = 4000.0))
        assertNotNull(info)
        assertEquals(100, info.aqi)
        assertEquals("良", info.levelName)
        assertEquals("CO", info.primaryPollutant)
    }

    @Test
    fun `readings list per pollutant sub indexes in fixed order`() {
        val readings = ChinaAqi.readings(
            AirQualityData(
                time = "2026-12-28T15:00",
                pm25 = 50.0,
                pm10 = null,
                ozone = 100.0,
                no2 = 40.0,
                co = 4000.0,
            ),
        )

        assertEquals(listOf("PM2.5", "O₃", "NO₂", "CO"), readings.map { it.name })
        assertEquals(listOf(69, 32, 50, 100), readings.map { it.iaqi })
        assertEquals(listOf("良", "优", "优", "良"), readings.map { it.levelName })
        assertEquals(listOf(1, 0, 0, 1), readings.map { it.levelIndex })
        assertEquals(ChinaAqi.levelColors[1], readings.first().colorArgb)
        assertTrue(ChinaAqi.readings(null).isEmpty())
        assertTrue(ChinaAqi.readings(AirQualityData(time = "t", usAqi = 30)).isEmpty())
    }

    @Test
    fun `compute gives no primary pollutant when air is excellent`() {
        val info = ChinaAqi.compute(AirQualityData(time = "t", pm25 = 20.0, pm10 = 30.0))
        assertNotNull(info)
        assertEquals(30, info.aqi)
        assertEquals("优", info.levelName)
        assertNull(info.primaryPollutant)
    }

    @Test
    fun `compute falls back to us then european aqi when pollutants missing`() {
        val us = ChinaAqi.compute(AirQualityData(time = "t", usAqi = 42, europeanAqi = 60))
        assertNotNull(us)
        assertEquals(42, us.aqi)
        assertEquals("优", us.levelName)

        val eu = ChinaAqi.compute(AirQualityData(time = "t", europeanAqi = 35))
        assertNotNull(eu)
        assertEquals(35, eu.aqi)

        assertNull(ChinaAqi.compute(AirQualityData(time = "t")))
        assertNull(ChinaAqi.compute(null))
    }

    @Test
    fun `info hides primary pollutant for excellent levels only`() {
        val good = ChinaAqi.info(50, "PM2.5")
        assertEquals("优", good.levelName)
        assertNull(good.primaryPollutant)
        assertTrue(good.advice.isNotBlank())
        assertEquals(ChinaAqi.levelColors[0], good.colorArgb)

        val mild = ChinaAqi.info(120, "PM2.5")
        assertEquals("轻度污染", mild.levelName)
        assertEquals("PM2.5", mild.primaryPollutant)
        assertTrue(mild.advice.contains("户外锻炼"))
        assertEquals(ChinaAqi.levelColors[2], mild.colorArgb)
    }

    @Test
    fun `iaqi returns null for invalid concentration`() {
        assertNull(ChinaAqi.iaqi(null, doubleArrayOf(0.0, 35.0, 75.0)))
        assertNull(ChinaAqi.iaqi(Double.NaN, doubleArrayOf(0.0, 35.0, 75.0)))
    }

    private fun aqiOf(pm25: Double): AqiInfo {
        val info = ChinaAqi.compute(AirQualityData(time = "t", pm25 = pm25))
        assertNotNull(info)
        return info
    }
}

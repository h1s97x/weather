package com.zenkit.weather.domain.mapping

import com.zenkit.weather.domain.model.TemperatureUnit
import com.zenkit.weather.domain.model.VisibilityUnit
import com.zenkit.weather.domain.model.WindUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class UnitFormatterTest {

    @Test
    fun `temperature formats celsius and fahrenheit rounded`() {
        assertEquals("3°", UnitFormatter.formatTemperature(2.5, TemperatureUnit.CELSIUS))
        assertEquals("-5°", UnitFormatter.formatTemperature(-4.7, TemperatureUnit.CELSIUS))
        assertEquals("0°", UnitFormatter.formatTemperature(0.0, TemperatureUnit.CELSIUS))
        assertEquals("37°", UnitFormatter.formatTemperature(2.5, TemperatureUnit.FAHRENHEIT))
        assertEquals("32°", UnitFormatter.formatTemperature(0.0, TemperatureUnit.FAHRENHEIT))
        assertEquals("-2°", UnitFormatter.formatTemperature(-2.1, TemperatureUnit.CELSIUS))
        assertEquals("--°", UnitFormatter.formatTemperature(Double.NaN, TemperatureUnit.CELSIUS))
    }

    @Test
    fun `temperature number returns null for invalid input`() {
        assertEquals(3, UnitFormatter.temperatureNumber(2.5, TemperatureUnit.CELSIUS))
        assertEquals(-5, UnitFormatter.temperatureNumber(-4.7, TemperatureUnit.CELSIUS))
        assertNull(UnitFormatter.temperatureNumber(Double.NaN, TemperatureUnit.CELSIUS))
        assertNull(UnitFormatter.temperatureNumber(Double.POSITIVE_INFINITY, TemperatureUnit.FAHRENHEIT))
    }

    @Test
    fun `wind formats beaufort level or kmh`() {
        assertEquals("东南风 2级", UnitFormatter.formatWind(6.5, 135, WindUnit.BEAUFORT))
        assertEquals("东南风 7 km/h", UnitFormatter.formatWind(6.5, 135, WindUnit.KMH))
        assertEquals("南风 2级", UnitFormatter.formatWind(6.5, 188, WindUnit.BEAUFORT))
    }

    @Test
    fun `wind returns dashes for invalid speed`() {
        assertEquals("--", UnitFormatter.formatWind(Double.NaN, 135, WindUnit.KMH))
        assertEquals("--", UnitFormatter.formatWind(Double.POSITIVE_INFINITY, 135, WindUnit.BEAUFORT))
        assertEquals("--", UnitFormatter.formatWind(Double.NEGATIVE_INFINITY, 0, WindUnit.KMH))
    }

    @Test
    fun `visibility formats kilometers or miles and handles missing`() {
        assertEquals("18.9 km", UnitFormatter.formatVisibility(18880.0, VisibilityUnit.KILOMETER))
        assertEquals("11.7 mile", UnitFormatter.formatVisibility(18880.0, VisibilityUnit.MILE))
        assertEquals("5 km", UnitFormatter.formatVisibility(5000.0, VisibilityUnit.KILOMETER))
        assertEquals("--", UnitFormatter.formatVisibility(null, VisibilityUnit.KILOMETER))
        assertEquals("--", UnitFormatter.formatVisibility(-1.0, VisibilityUnit.KILOMETER))
        assertEquals("--", UnitFormatter.formatVisibility(Double.NaN, VisibilityUnit.MILE))
    }

    @Test
    fun `pressure rounds to whole hectopascals`() {
        assertEquals("1020 hPa", UnitFormatter.formatPressure(1019.5))
        assertEquals("1013 hPa", UnitFormatter.formatPressure(1013.2))
        assertEquals("--", UnitFormatter.formatPressure(null))
    }

    @Test
    fun `precipitation keeps one decimal and drops trailing zero`() {
        assertEquals("0 mm", UnitFormatter.formatPrecipitation(0.0))
        assertEquals("0.5 mm", UnitFormatter.formatPrecipitation(0.5))
        assertEquals("1.3 mm", UnitFormatter.formatPrecipitation(1.25))
        assertEquals("--", UnitFormatter.formatPrecipitation(Double.NaN))
    }

    @Test
    fun `gust formats beaufort level or kmh and handles missing`() {
        assertEquals("5级", UnitFormatter.formatGust(34.0, WindUnit.BEAUFORT))
        assertEquals("34 km/h", UnitFormatter.formatGust(34.0, WindUnit.KMH))
        assertEquals("--", UnitFormatter.formatGust(null, WindUnit.BEAUFORT))
        assertEquals("--", UnitFormatter.formatGust(Double.NaN, WindUnit.KMH))
        assertEquals("--", UnitFormatter.formatGust(Double.POSITIVE_INFINITY, WindUnit.KMH))
    }
}

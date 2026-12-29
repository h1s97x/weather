package com.zenkit.weather.domain.mapping

import kotlin.test.Test
import kotlin.test.assertEquals

class TemperatureFormatterTest {

    @Test
    fun `formats celsius as rounded integer degrees`() {
        assertEquals("3°", TemperatureFormatter.formatCelsius(2.5))
        assertEquals("2°", TemperatureFormatter.formatCelsius(2.4))
        assertEquals("-2°", TemperatureFormatter.formatCelsius(-2.1))
        assertEquals("0°", TemperatureFormatter.formatCelsius(-0.2))
        assertEquals("30°", TemperatureFormatter.formatCelsius(30.0))
    }

    @Test
    fun `invalid numbers become placeholder`() {
        assertEquals("--°", TemperatureFormatter.formatCelsius(Double.NaN))
        assertEquals("--°", TemperatureFormatter.formatCelsius(Double.POSITIVE_INFINITY))
    }

    @Test
    fun `formats one decimal without trailing zero`() {
        assertEquals("6.5", TemperatureFormatter.formatOneDecimal(6.5))
        assertEquals("0", TemperatureFormatter.formatOneDecimal(0.0))
        assertEquals("12", TemperatureFormatter.formatOneDecimal(12.0))
        assertEquals("2.4", TemperatureFormatter.formatOneDecimal(2.35))
        assertEquals("--", TemperatureFormatter.formatOneDecimal(Double.NaN))
    }

    @Test
    fun `uv level follows china meteorological grading`() {
        assertEquals("低", TemperatureFormatter.uvLevel(0.0))
        assertEquals("低", TemperatureFormatter.uvLevel(2.9))
        assertEquals("中等", TemperatureFormatter.uvLevel(3.0))
        assertEquals("中等", TemperatureFormatter.uvLevel(5.9))
        assertEquals("高", TemperatureFormatter.uvLevel(6.0))
        assertEquals("高", TemperatureFormatter.uvLevel(7.9))
        assertEquals("很高", TemperatureFormatter.uvLevel(8.0))
        assertEquals("很高", TemperatureFormatter.uvLevel(10.9))
        assertEquals("极高", TemperatureFormatter.uvLevel(11.0))
    }

    @Test
    fun `uv level returns placeholder for invalid index`() {
        assertEquals("--", TemperatureFormatter.uvLevel(Double.NaN))
        assertEquals("--", TemperatureFormatter.uvLevel(Double.POSITIVE_INFINITY))
        assertEquals("--", TemperatureFormatter.uvLevel(Double.NEGATIVE_INFINITY))
    }
}

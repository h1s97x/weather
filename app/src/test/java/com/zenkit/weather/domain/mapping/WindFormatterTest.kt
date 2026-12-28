package com.zenkit.weather.domain.mapping

import kotlin.test.Test
import kotlin.test.assertEquals

class WindFormatterTest {

    @Test
    fun `direction names cover eight compass points`() {
        assertEquals("北风", WindFormatter.directionName(0))
        assertEquals("北风", WindFormatter.directionName(22))
        assertEquals("东北风", WindFormatter.directionName(23))
        assertEquals("东北风", WindFormatter.directionName(45))
        assertEquals("东风", WindFormatter.directionName(90))
        assertEquals("东南风", WindFormatter.directionName(135))
        assertEquals("南风", WindFormatter.directionName(180))
        assertEquals("西南风", WindFormatter.directionName(225))
        assertEquals("西风", WindFormatter.directionName(270))
        assertEquals("西北风", WindFormatter.directionName(315))
        assertEquals("北风", WindFormatter.directionName(338))
        assertEquals("北风", WindFormatter.directionName(360))
    }

    @Test
    fun `direction normalizes negative and over-range degrees`() {
        assertEquals("西风", WindFormatter.directionName(-90))
        assertEquals("东风", WindFormatter.directionName(450))
    }

    @Test
    fun `beaufort level follows kmh boundaries`() {
        assertEquals(0, WindFormatter.beaufortLevel(0.0))
        assertEquals(0, WindFormatter.beaufortLevel(0.9))
        assertEquals(1, WindFormatter.beaufortLevel(1.0))
        assertEquals(1, WindFormatter.beaufortLevel(5.9))
        assertEquals(2, WindFormatter.beaufortLevel(6.0))
        assertEquals(3, WindFormatter.beaufortLevel(12.0))
        assertEquals(4, WindFormatter.beaufortLevel(20.0))
        assertEquals(5, WindFormatter.beaufortLevel(29.0))
        assertEquals(6, WindFormatter.beaufortLevel(39.0))
        assertEquals(7, WindFormatter.beaufortLevel(50.0))
        assertEquals(8, WindFormatter.beaufortLevel(62.0))
        assertEquals(9, WindFormatter.beaufortLevel(75.0))
        assertEquals(10, WindFormatter.beaufortLevel(89.0))
        assertEquals(11, WindFormatter.beaufortLevel(103.0))
        assertEquals(12, WindFormatter.beaufortLevel(118.0))
        assertEquals(12, WindFormatter.beaufortLevel(200.0))
    }

    @Test
    fun `negative or NaN speed is calm`() {
        assertEquals(0, WindFormatter.beaufortLevel(-3.0))
        assertEquals(0, WindFormatter.beaufortLevel(Double.NaN))
    }

    @Test
    fun `summary combines direction and level`() {
        assertEquals("南风 2级", WindFormatter.summary(6.5, 188))
        assertEquals("东北风 4级", WindFormatter.summary(25.0, 45))
    }
}

package com.zenkit.weather.domain.city

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NearestCityTest {

    @Test
    fun `finds beijing and shanghai for their coordinates`() {
        val beijing = NearestCity.find(39.9, 116.4)
        assertNotNull(beijing)
        assertEquals("北京", beijing.name)

        val shanghai = NearestCity.find(31.2, 121.5)
        assertNotNull(shanghai)
        assertEquals("上海", shanghai.name)
    }

    @Test
    fun `haversine distance between beijing and shanghai is about 1070 km`() {
        val distance = NearestCity.haversineKm(39.9042, 116.4074, 31.2304, 121.4737)
        assertTrue(distance in 1050.0..1090.0, "distance=$distance")
        assertEquals(0.0, NearestCity.haversineKm(39.9042, 116.4074, 39.9042, 116.4074), 1e-6)
    }

    @Test
    fun `can search within custom city list`() {
        val custom = listOf(
            com.zenkit.weather.domain.model.City("geo:1", "测试城", "测试省", "", "", 10.0, 10.0),
        )
        val found = NearestCity.find(10.5, 10.5, custom)
        assertNotNull(found)
        assertEquals("geo:1", found.id)
        assertTrue(abs(found.latitude - 10.0) < 1e-9)
    }

    @Test
    fun `invalid coordinates or empty list return null`() {
        assertNull(NearestCity.find(Double.NaN, 116.4))
        assertNull(NearestCity.find(39.9, Double.POSITIVE_INFINITY))
        assertNull(NearestCity.find(Double.NaN, Double.NaN, emptyList()))
        assertNull(NearestCity.find(39.9, 116.4, emptyList()))
    }
}

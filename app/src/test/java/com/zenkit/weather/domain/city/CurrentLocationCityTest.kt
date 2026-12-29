package com.zenkit.weather.domain.city

import com.zenkit.weather.domain.model.City
import kotlin.test.Test
import kotlin.test.assertEquals

class CurrentLocationCityTest {

    @Test
    fun `province shows nearest city name instead of city object`() {
        val nearest = City("hangzhou", "杭州", "浙江省", "hangzhou", "hz", 30.25, 120.16)

        val city = CurrentLocationCity.create(30.3, 120.2, nearest)

        assertEquals("current_location", city.id)
        assertEquals("当前位置", city.name)
        assertEquals("靠近杭州", city.province)
        assertEquals("", city.pinyin)
        assertEquals("", city.initials)
        assertEquals(30.3, city.latitude)
        assertEquals(120.2, city.longitude)
    }

    @Test
    fun `province is empty when no nearest city is found`() {
        val city = CurrentLocationCity.create(0.0, 0.0, null)

        assertEquals("current_location", city.id)
        assertEquals("当前位置", city.name)
        assertEquals("", city.province)
    }
}

package com.zenkit.weather.domain.city

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CityCatalogTest {

    @Test
    fun `catalog is large enough and ids are unique`() {
        assertTrue(CityCatalog.cities.size >= 80, "内置城市数量不足：${CityCatalog.cities.size}")
        val ids = CityCatalog.cities.map { it.id }
        assertEquals(ids.size, ids.toSet().size, "存在重复的城市 id")
    }

    @Test
    fun `city names are unique within province`() {
        val keys = CityCatalog.cities.map { it.province to it.name }
        assertEquals(keys.size, keys.toSet().size, "存在重复的省市组合")
    }

    @Test
    fun `coordinates are inside china range`() {
        CityCatalog.cities.forEach { city ->
            assertTrue(city.latitude in 18.0..54.0, "${city.name} 纬度异常：${city.latitude}")
            assertTrue(city.longitude in 73.0..135.5, "${city.name} 经度异常：${city.longitude}")
        }
    }

    @Test
    fun `pinyin and initials are consistent`() {
        CityCatalog.cities.forEach { city ->
            assertTrue(city.pinyin.isNotBlank(), "${city.name} 缺少拼音")
            assertTrue(city.initials.isNotBlank(), "${city.name} 缺少拼音首字母")
            assertTrue(city.pinyin.all { it in 'a'..'z' }, "${city.name} 拼音含非小写字母：${city.pinyin}")
            assertEquals(city.pinyin, city.pinyin.lowercase())
            assertEquals(city.initials, city.initials.lowercase())
        }
    }

    @Test
    fun `find locates cities by id`() {
        val beijing = CityCatalog.find("beijing")
        assertNotNull(beijing)
        assertEquals("北京", beijing.name)
        assertEquals(39.9042, beijing.latitude)
        assertNull(CityCatalog.find("not-exist"))
    }

    @Test
    fun `default saved cities all exist in catalog`() {
        CitySelection.DEFAULT.savedCityIds.forEach { id ->
            assertNotNull(CityCatalog.find(id), "默认城市不存在：$id")
        }
        assertNotNull(CityCatalog.find(CitySelection.DEFAULT.selectedCityId))
    }

    @Test
    fun `major cities are included`() {
        listOf("北京", "上海", "广州", "深圳", "成都", "西安", "杭州", "武汉", "哈尔滨", "三亚", "香港", "澳门", "台北")
            .forEach { name ->
                assertTrue(CityCatalog.cities.any { it.name == name }, "缺少城市：$name")
            }
    }
}

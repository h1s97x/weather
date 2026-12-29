package com.zenkit.weather.domain.city

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CitySearchTest {

    @Test
    fun `blank query returns nothing`() {
        assertTrue(CitySearch.search("").isEmpty())
        assertTrue(CitySearch.search("   ").isEmpty())
    }

    @Test
    fun `chinese name searches exact match first`() {
        val result = CitySearch.search("北京")
        assertEquals("beijing", result.first().id)
    }

    @Test
    fun `full pinyin and initials both work`() {
        assertEquals("beijing", CitySearch.search("beijing").first().id)
        assertEquals("hangzhou", CitySearch.search("HangZhou").first().id)
        assertEquals("beijing", CitySearch.search("bj").first().id)
        assertEquals("shanghai", CitySearch.search("sh").first().id)
    }

    @Test
    fun `partial pinyin prefix matches`() {
        val result = CitySearch.search("guang")
        assertTrue(result.any { it.id == "guangzhou" })
        assertTrue(result.all { it.pinyin.contains("guang") || it.initials.startsWith("guang") || it.name.contains("guang") })
    }

    @Test
    fun `chinese substring matches multiple cities`() {
        val ids = CitySearch.search("州").map { it.id }
        assertTrue(ids.containsAll(listOf("guangzhou", "hangzhou", "suzhou", "zhengzhou", "wenzhou")))
    }

    @Test
    fun `province name returns cities of that province`() {
        val result = CitySearch.search("浙江")
        assertTrue(result.size >= 5)
        assertTrue(result.all { it.province == "浙江省" })
    }

    @Test
    fun `unknown query returns empty`() {
        assertTrue(CitySearch.search("不存在的城市").isEmpty())
    }

    @Test
    fun `limit is respected`() {
        val result = CitySearch.search("zh", limit = 3)
        assertEquals(3, result.size)
        assertTrue(CitySearch.search("zh").size > 3)
    }

    @Test
    fun `zero or negative limit returns empty list`() {
        assertTrue(CitySearch.search("zh", limit = 0).isEmpty())
        assertTrue(CitySearch.search("zh", limit = -1).isEmpty())
        assertTrue(CitySearch.search("不存在的城市", limit = -5).isEmpty())
    }
}

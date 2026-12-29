package com.zenkit.weather.data.local

import com.zenkit.weather.domain.model.City
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CityJsonTest {

    private val cities = listOf(
        City("geo:1816670", "北京市", "北京市", "", "", 39.9075, 116.39723),
        City("location", "当前位置", "靠近杭州", "", "", 30.25, 120.16),
    )

    @Test
    fun `round trip preserves custom cities including chinese text`() {
        val decoded = CityJson.decodeList(CityJson.encodeList(cities))
        assertEquals(cities, decoded)
    }

    @Test
    fun `decode handles null blank and garbage`() {
        assertTrue(CityJson.decodeList(null).isEmpty())
        assertTrue(CityJson.decodeList("  ").isEmpty())
        assertTrue(CityJson.decodeList("not-json").isEmpty())
        assertTrue(CityJson.decodeList("""{"id":"x"}""").isEmpty())
        assertTrue(CityJson.decodeList("[]").isEmpty())
    }

    @Test
    fun `decode skips malformed entries`() {
        val raw = """
            [
              {"id": "geo:1", "name": "有效", "province": "省", "latitude": 30.0, "longitude": 120.0},
              {"id": "", "name": "缺 id", "latitude": 30.0, "longitude": 120.0},
              {"id": "geo:2", "name": "", "latitude": 30.0, "longitude": 120.0},
              {"id": "geo:3", "name": "缺经度", "latitude": 30.0},
              {"id": "geo:4", "name": "溢出纬度", "latitude": 1e400, "longitude": 120.0},
              {"id": "geo:5", "name": "溢出经度", "latitude": 30.0, "longitude": 1e400},
              "not-an-object"
            ]
        """.trimIndent()
        val decoded = CityJson.decodeList(raw)
        assertEquals(1, decoded.size)
        assertEquals("geo:1", decoded[0].id)
        assertEquals("有效", decoded[0].name)
    }
}

package com.zenkit.weather.data.remote

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OpenMeteoGeocodingApiTest {

    private class FakeTransport(private val response: String) : HttpTransport {
        var lastUrl: String? = null
        var calls = 0
        override suspend fun get(url: String): String {
            calls++
            lastUrl = url
            return response
        }
    }

    private val sampleJson = """
        {
          "results": [
            {
              "id": 1816670,
              "name": "北京市",
              "latitude": 39.9075,
              "longitude": 116.39723,
              "country_code": "CN",
              "country": "中国",
              "admin1": "北京市"
            },
            {
              "id": 1808926,
              "name": "杭州",
              "latitude": 30.29365,
              "longitude": 120.16142,
              "country_code": "CN",
              "country": "中国",
              "admin1": "浙江省"
            },
            {
              "id": 5128581,
              "name": "纽约",
              "latitude": 40.71427,
              "longitude": -74.00597,
              "country_code": "US",
              "country": "美国"
            }
          ]
        }
    """.trimIndent()

    @Test
    fun `builds geocoding url with encoded chinese query`() {
        val url = OpenMeteoGeocodingApi.buildUrl(" 北京 ", 10)
        assertTrue(url.startsWith("https://geocoding-api.open-meteo.com/v1/search?"))
        assertTrue(url.contains("name=%E5%8C%97%E4%BA%AC"))
        assertTrue(url.contains("count=10"))
        assertTrue(url.contains("language=zh"))
        assertTrue(url.contains("format=json"))
    }

    @Test
    fun `encodes spaces as percent twenty and clamps count`() {
        val url = OpenMeteoGeocodingApi.buildUrl("New York", 999)
        assertTrue(url.contains("name=New%20York"), url)
        assertTrue(url.contains("count=100"))
        assertTrue(OpenMeteoGeocodingApi.buildUrl("x", 0).contains("count=1"))
    }

    @Test
    fun `search parses results into cities with geo prefix`() = runBlocking {
        val transport = FakeTransport(sampleJson)
        val api = OpenMeteoGeocodingApi(transport)

        val cities = api.search("北京")

        assertEquals(1, transport.calls)
        assertEquals(3, cities.size)
        val first = cities[0]
        assertEquals("geo:1816670", first.id)
        assertEquals("北京市", first.name)
        assertEquals("北京市", first.province)
        assertEquals("", first.pinyin)
        assertEquals("", first.initials)
        assertEquals(39.9075, first.latitude)
        assertEquals(116.39723, first.longitude)
        assertEquals("浙江省", cities[1].province)
        assertEquals("美国", cities[2].province)
    }

    @Test
    fun `blank query returns empty without network call`() = runBlocking {
        val transport = FakeTransport(sampleJson)
        val api = OpenMeteoGeocodingApi(transport)

        assertTrue(api.search("   ").isEmpty())
        assertEquals(0, transport.calls)
    }

    @Test
    fun `parser skips invalid entries and handles empty responses`() {
        val cities = OpenMeteoGeocodingParser.parse(
            """
            {
              "results": [
                {"id": 0, "name": "无效", "latitude": 1.0, "longitude": 2.0},
                {"id": 10, "name": "  ", "latitude": 1.0, "longitude": 2.0},
                {"id": 11, "name": "无坐标"},
                {"id": 13, "name": "溢出纬度", "latitude": 1e400, "longitude": 120.0},
                {"id": 14, "name": "溢出经度", "latitude": 30.0, "longitude": -1e400},
                {"id": 12, "name": "有效城市", "latitude": 30.0, "longitude": 120.0, "country": "中国"}
              ]
            }
            """.trimIndent(),
        )
        assertEquals(1, cities.size)
        assertEquals("geo:12", cities[0].id)
        assertEquals("中国", cities[0].province)

        assertTrue(OpenMeteoGeocodingParser.parse("""{"results":[]}""").isEmpty())
        assertTrue(OpenMeteoGeocodingParser.parse("""{"generationtime_ms":0.5}""").isEmpty())
        assertTrue(OpenMeteoGeocodingParser.parse("not-json").isEmpty())
    }
}

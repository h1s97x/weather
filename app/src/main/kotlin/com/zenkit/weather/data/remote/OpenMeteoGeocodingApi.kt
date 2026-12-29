package com.zenkit.weather.data.remote

import com.zenkit.weather.domain.model.City
import java.net.URLEncoder

/**
 * 在线城市搜索抽象（Open-Meteo Geocoding API）。
 */
interface GeocodingApi {
    suspend fun search(query: String, count: Int = DEFAULT_COUNT): List<City>

    companion object {
        const val DEFAULT_COUNT = 10
    }
}

/**
 * Open-Meteo 免费地理编码接口（无需 API key），2026-12 实测：
 * GET https://geocoding-api.open-meteo.com/v1/search?name=杭州&count=10&language=zh&format=json
 * 返回 results[{id,name,latitude,longitude,country_code,country,admin1,admin2,...}]。
 */
class OpenMeteoGeocodingApi(
    private val http: HttpTransport,
) : GeocodingApi {

    override suspend fun search(query: String, count: Int): List<City> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return OpenMeteoGeocodingParser.parse(http.get(buildUrl(q, count)))
    }

    companion object {
        const val BASE_URL = "https://geocoding-api.open-meteo.com/v1/search"

        fun buildUrl(query: String, count: Int): String {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8").replace("+", "%20")
            val n = count.coerceIn(1, 100)
            return "$BASE_URL?name=$encoded&count=$n&language=zh&format=json"
        }
    }
}

/**
 * 地理编码响应解析为 [City]：id 形如 geo:1808926，province 取 admin1（省级）或国家名。
 */
object OpenMeteoGeocodingParser {

    fun parse(json: String): List<City> {
        val root = runCatching { org.json.JSONObject(json) }.getOrNull() ?: return emptyList()
        val results = root.optJSONArray("results") ?: return emptyList()
        val cities = ArrayList<City>(results.length())
        for (i in 0 until results.length()) {
            val o = results.optJSONObject(i) ?: continue
            val id = o.optLong("id", -1L)
            val name = o.optString("name", "").trim()
            if (id <= 0L || name.isEmpty()) continue
            if (!o.has("latitude") || !o.has("longitude")) continue
            val latitude = o.optDouble("latitude", Double.NaN)
            val longitude = o.optDouble("longitude", Double.NaN)
            if (!latitude.isFinite() || !longitude.isFinite()) continue
            val admin1 = o.optString("admin1", "").trim()
            val country = o.optString("country", "").trim()
            val province = admin1.ifEmpty { country }
            cities += City(
                id = "geo:$id",
                name = name,
                province = province,
                pinyin = "",
                initials = "",
                latitude = latitude,
                longitude = longitude,
            )
        }
        return cities
    }
}

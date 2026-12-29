package com.zenkit.weather.data.local

import com.zenkit.weather.domain.model.City
import org.json.JSONArray
import org.json.JSONObject

/**
 * 用户自定义城市（在线搜索添加的城市、定位城市）的 JSON 编解码。
 */
object CityJson {

    fun encodeList(cities: List<City>): String {
        val arr = JSONArray()
        cities.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("province", c.province)
                    put("pinyin", c.pinyin)
                    put("initials", c.initials)
                    put("latitude", c.latitude)
                    put("longitude", c.longitude)
                },
            )
        }
        return arr.toString()
    }

    fun decodeList(raw: String?): List<City> {
        if (raw.isNullOrBlank()) return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val cities = ArrayList<City>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id", "")
            val name = o.optString("name", "")
            val lat = o.optDouble("latitude", Double.NaN)
            val lon = o.optDouble("longitude", Double.NaN)
            if (id.isEmpty() || name.isEmpty() || !lat.isFinite() || !lon.isFinite()) continue
            cities += City(
                id = id,
                name = name,
                province = o.optString("province", ""),
                pinyin = o.optString("pinyin", ""),
                initials = o.optString("initials", ""),
                latitude = lat,
                longitude = lon,
            )
        }
        return cities
    }
}

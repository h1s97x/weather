package com.zenkit.weather.domain.city

import com.zenkit.weather.domain.model.City

/**
 * 纯 Kotlin 城市检索：支持中文名、全拼、拼音首字母和省份匹配，按相关度排序。
 */
object CitySearch {

    fun search(
        query: String,
        cities: List<City> = CityCatalog.cities,
        limit: Int = 30,
    ): List<City> {
        val q = query.trim().lowercase().replace(" ", "")
        if (q.isEmpty() || limit <= 0) return emptyList()
        val order = cities.withIndex().associate { it.value.id to it.index }
        return cities
            .mapNotNull { city -> rankOf(city, q)?.let { rank -> rank to city } }
            .sortedWith(compareBy({ it.first }, { order[it.second.id] ?: Int.MAX_VALUE }))
            .take(limit)
            .map { it.second }
    }

    private fun rankOf(city: City, q: String): Int? = when {
        city.name == q -> 0
        city.name.startsWith(q) -> 1
        city.pinyin == q -> 2
        city.pinyin.startsWith(q) -> 3
        city.initials == q -> 4
        city.initials.startsWith(q) -> 5
        city.name.contains(q) -> 6
        city.pinyin.contains(q) -> 7
        city.province.contains(q) -> 8
        else -> null
    }
}

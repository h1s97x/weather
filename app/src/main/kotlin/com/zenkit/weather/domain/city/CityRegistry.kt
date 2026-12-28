package com.zenkit.weather.domain.city

import com.zenkit.weather.domain.model.City

/**
 * 城市注册表：内置城市 + 用户添加的在线城市 / 定位城市。
 */
data class CityRegistry(
    val customCities: List<City> = emptyList(),
) {
    val allCities: List<City> = CityCatalog.cities + customCities
    val byId: Map<String, City> = allCities.associateBy { it.id }
    val validIds: Set<String> = byId.keys

    fun find(id: String): City? = byId[id]
}

/**
 * 城市列表组合：已添加城市按选择顺序排列。
 */
data class CityStoreState(
    val selection: CitySelection,
    val customCities: List<City>,
) {
    val registry: CityRegistry = CityRegistry(customCities)
    val savedCities: List<City> = selection.savedCityIds.mapNotNull { registry.find(it) }
    val selectedCity: City? = registry.find(selection.selectedCityId) ?: savedCities.firstOrNull()
}

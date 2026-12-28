package com.zenkit.weather.domain.city

import com.zenkit.weather.domain.model.City
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class CityRegistryTest {

    private val custom = City(
        id = "geo:1816670",
        name = "北京市",
        province = "北京市",
        pinyin = "",
        initials = "",
        latitude = 39.9075,
        longitude = 116.39723,
    )

    @Test
    fun `registry appends custom cities after builtin ones`() {
        val registry = CityRegistry(listOf(custom))
        assertEquals(CityCatalog.cities.size + 1, registry.allCities.size)
        assertEquals(custom, registry.find("geo:1816670"))
        assertNotNull(registry.find("beijing"))
        assertNull(registry.find("geo:404"))
    }

    @Test
    fun `store state resolves saved cities including custom ones`() {
        val selection = CitySelection(listOf("beijing", "geo:1816670"), "geo:1816670")
        val state = CityStoreState(selection, listOf(custom))

        assertEquals(listOf("北京", "北京市"), state.savedCities.map { it.name })
        assertEquals("geo:1816670", state.selectedCity?.id)
    }

    @Test
    fun `store state falls back to first saved city when selection is unknown`() {
        val selection = CitySelection(listOf("shanghai", "beijing"), "missing-id")
        val state = CityStoreState(selection, emptyList())

        assertEquals(listOf("上海", "北京"), state.savedCities.map { it.name })
        assertEquals("shanghai", state.selectedCity?.id)
    }

    @Test
    fun `normalize keeps custom ids when they are valid`() {
        val registry = CityRegistry(listOf(custom))
        val normalized = CitySelectionOps.normalize(
            CitySelection(listOf("beijing", "geo:1816670", "geo:404"), "geo:404"),
            registry.validIds,
        )
        assertEquals(listOf("beijing", "geo:1816670"), normalized.savedCityIds)
        assertEquals("beijing", normalized.selectedCityId)
    }
}

package com.zenkit.weather.domain.city

import kotlin.test.Test
import kotlin.test.assertEquals

class CitySelectionOpsTest {

    private val selection = CitySelection(listOf("beijing", "shanghai", "guangzhou"), "beijing")

    @Test
    fun `add appends new city and ignores duplicates`() {
        val added = CitySelectionOps.add(selection, "shenzhen")
        assertEquals(listOf("beijing", "shanghai", "guangzhou", "shenzhen"), added.savedCityIds)
        assertEquals("beijing", added.selectedCityId)
        assertEquals(added, CitySelectionOps.add(added, "shenzhen"))
    }

    @Test
    fun `select only switches to saved city`() {
        val switched = CitySelectionOps.select(selection, "shanghai")
        assertEquals("shanghai", switched.selectedCityId)
        assertEquals(selection, CitySelectionOps.select(selection, "shenzhen"))
    }

    @Test
    fun `addAndSelect adds missing city and selects it`() {
        val result = CitySelectionOps.addAndSelect(selection, "shenzhen")
        assertEquals("shenzhen", result.selectedCityId)
        assertEquals(4, result.savedCityIds.size)
        assertEquals("shenzhen", result.savedCityIds.last())
    }

    @Test
    fun `remove non selected keeps selected`() {
        val result = CitySelectionOps.remove(selection, "shanghai")
        assertEquals(listOf("beijing", "guangzhou"), result.savedCityIds)
        assertEquals("beijing", result.selectedCityId)
    }

    @Test
    fun `remove selected falls back to first remaining`() {
        val result = CitySelectionOps.remove(selection, "beijing")
        assertEquals(listOf("shanghai", "guangzhou"), result.savedCityIds)
        assertEquals("shanghai", result.selectedCityId)
    }

    @Test
    fun `cannot remove the last city`() {
        val single = CitySelection(listOf("beijing"), "beijing")
        assertEquals(single, CitySelectionOps.remove(single, "beijing"))
    }

    @Test
    fun `remove unknown city is no-op`() {
        assertEquals(selection, CitySelectionOps.remove(selection, "shenzhen"))
    }

    @Test
    fun `pin moves city to front without changing selection`() {
        val pinned = CitySelectionOps.pin(selection, "guangzhou")
        assertEquals(listOf("guangzhou", "beijing", "shanghai"), pinned.savedCityIds)
        assertEquals("beijing", pinned.selectedCityId)

        val alreadyFirst = CitySelectionOps.pin(selection, "beijing")
        assertEquals(selection, alreadyFirst)

        assertEquals(selection, CitySelectionOps.pin(selection, "shenzhen"))
    }

    @Test
    fun `normalize drops invalid ids and falls back to defaults`() {
        val normalized = CitySelectionOps.normalize(
            CitySelection(listOf("beijing", "atlantis", "shanghai"), "atlantis"),
            CityCatalog.validIds,
        )
        assertEquals(listOf("beijing", "shanghai"), normalized.savedCityIds)
        assertEquals("beijing", normalized.selectedCityId)

        val empty = CitySelectionOps.normalize(CitySelection(emptyList(), ""), CityCatalog.validIds)
        assertEquals(CitySelection.DEFAULT_SAVED, empty.savedCityIds)
        assertEquals("beijing", empty.selectedCityId)
    }

    @Test
    fun `normalize deduplicates ids`() {
        val normalized = CitySelectionOps.normalize(
            CitySelection(listOf("beijing", "beijing", "shenzhen"), "shenzhen"),
            CityCatalog.validIds,
        )
        assertEquals(listOf("beijing", "shenzhen"), normalized.savedCityIds)
        assertEquals("shenzhen", normalized.selectedCityId)
    }

    @Test
    fun `normalize keeps selection unchanged when no valid ids are provided`() {
        val original = CitySelection(listOf("beijing", "shanghai"), "shanghai")
        assertEquals(original, CitySelectionOps.normalize(original, emptySet()))
        assertEquals(CitySelection(emptyList(), ""), CitySelectionOps.normalize(CitySelection(emptyList(), ""), emptySet()))
    }

    @Test
    fun `normalize falls back to sorted valid id when defaults are unavailable`() {
        val normalized = CitySelectionOps.normalize(
            CitySelection(listOf("stale"), "stale"),
            setOf("zurich", "athens", "geo:1"),
        )
        assertEquals(listOf("athens"), normalized.savedCityIds)
        assertEquals("athens", normalized.selectedCityId)

        val onlyCustom = CitySelectionOps.normalize(
            CitySelection(emptyList(), ""),
            setOf("geo:1"),
        )
        assertEquals(listOf("geo:1"), onlyCustom.savedCityIds)
        assertEquals("geo:1", onlyCustom.selectedCityId)
    }

    @Test
    fun `codec round trips ids and handles blank values`() {
        assertEquals("beijing,shanghai,guangzhou", CitySelectionCodec.encodeIds(listOf("beijing", "shanghai", "guangzhou")))
        assertEquals(listOf("beijing", "shanghai"), CitySelectionCodec.decodeIds(" beijing , shanghai ,, beijing "))
        assertEquals(emptyList(), CitySelectionCodec.decodeIds(null))
        assertEquals(CitySelection.DEFAULT, CitySelectionCodec.decode(null, null))

        val decoded = CitySelectionCodec.decode("beijing,shanghai", "shanghai")
        assertEquals("shanghai", decoded.selectedCityId)

        val fallbackSelected = CitySelectionCodec.decode("beijing,shanghai", "atlantis")
        assertEquals("beijing", fallbackSelected.selectedCityId)

        val blankSelected = CitySelectionCodec.decode("beijing,shanghai", "  ")
        assertEquals("beijing", blankSelected.selectedCityId)
    }

    @Test
    fun `codec default has selected city inside saved list`() {
        val decoded = CitySelectionCodec.decode(null, "anything")
        assertEquals(CitySelection.DEFAULT_SAVED, decoded.savedCityIds)
        assertEquals(true, decoded.selectedCityId in decoded.savedCityIds)
    }
}

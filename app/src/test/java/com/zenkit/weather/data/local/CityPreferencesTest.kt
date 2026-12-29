package com.zenkit.weather.data.local

import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.zenkit.weather.domain.city.CitySelection
import com.zenkit.weather.domain.model.City
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CityPreferencesTest {

    private val savedIdsKey = stringPreferencesKey("saved_city_ids")
    private val selectedKey = stringPreferencesKey("selected_city_id")
    private val customKey = stringPreferencesKey("custom_cities")

    private fun customCity(id: String, name: String = "自定义城"): City =
        City(id, name, "测试省", "", "", 30.0, 120.0)

    @Test
    fun `defaults to builtin selection when nothing is stored`() {
        runBlocking {
            val state = CityPreferences(FakePreferencesDataStore()).state.first()

            assertEquals(CitySelection.DEFAULT, state.selection)
            assertTrue(state.customCities.isEmpty())
        }
    }

    @Test
    fun `addAndSelect persists builtin city and ignores unknown id`() {
        runBlocking {
            val prefs = CityPreferences(FakePreferencesDataStore())

            prefs.addAndSelect("shenzhen")
            val afterAdd = prefs.state.first()
            assertEquals(CitySelection.DEFAULT_SAVED + "shenzhen", afterAdd.selection.savedCityIds)
            assertEquals("shenzhen", afterAdd.selection.selectedCityId)

            prefs.addAndSelect("atlantis")
            assertEquals(afterAdd.selection, prefs.state.first().selection)
        }
    }

    @Test
    fun `select switches to saved city only`() {
        runBlocking {
            val prefs = CityPreferences(FakePreferencesDataStore())

            prefs.select("shanghai")
            assertEquals("shanghai", prefs.state.first().selection.selectedCityId)

            prefs.select("atlantis")
            assertEquals("shanghai", prefs.state.first().selection.selectedCityId)
        }
    }

    @Test
    fun `remove selected city falls back to first remaining`() {
        runBlocking {
            val prefs = CityPreferences(FakePreferencesDataStore())
            prefs.addAndSelect("shenzhen")

            prefs.remove("shenzhen")

            val selection = prefs.state.first().selection
            assertEquals(CitySelection.DEFAULT_SAVED, selection.savedCityIds)
            assertEquals(CitySelection.DEFAULT_SAVED.first(), selection.selectedCityId)
        }
    }

    @Test
    fun `pin moves city to front without changing selection`() {
        runBlocking {
            val prefs = CityPreferences(FakePreferencesDataStore())
            prefs.addAndSelect("shenzhen")
            prefs.select("beijing")

            prefs.pin("shenzhen")

            val selection = prefs.state.first().selection
            assertEquals("shenzhen", selection.savedCityIds.first())
            assertEquals("beijing", selection.selectedCityId)
        }
    }

    @Test
    fun `addCustomAndSelect stores custom city and replaces same id`() {
        runBlocking {
            val prefs = CityPreferences(FakePreferencesDataStore())
            val tokyo = customCity("geo:1", "东京")

            prefs.addCustomAndSelect(tokyo)
            val added = prefs.state.first()
            assertEquals(listOf(tokyo), added.customCities)
            assertEquals("geo:1", added.selection.selectedCityId)
            assertTrue("geo:1" in added.selection.savedCityIds)

            val renamed = customCity("geo:1", "东京都")
            prefs.addCustomAndSelect(renamed)
            val updated = prefs.state.first()
            assertEquals(listOf(renamed), updated.customCities)
            assertEquals(1, updated.selection.savedCityIds.count { it == "geo:1" })
            assertEquals("geo:1", updated.selection.selectedCityId)
        }
    }

    @Test
    fun `updateLocationCity replaces previous location entry`() {
        runBlocking {
            val prefs = CityPreferences(FakePreferencesDataStore())
            val first = City("location", "当前位置", "靠近杭州", "", "", 30.25, 120.16)
            val moved = City("location", "当前位置", "靠近上海", "", "", 31.23, 121.47)

            prefs.updateLocationCity(first)
            prefs.updateLocationCity(moved)

            val state = prefs.state.first()
            assertEquals(listOf(moved), state.customCities)
            assertEquals(1, state.selection.savedCityIds.count { it == "location" })
            assertEquals("location", state.selection.selectedCityId)
        }
    }

    @Test
    fun `corrupted saved ids are normalized against valid cities`() {
        runBlocking {
            val store = FakePreferencesDataStore(
                mutablePreferencesOf(
                    savedIdsKey to "atlantis,beijing,beijing",
                    selectedKey to "atlantis",
                ),
            )

            val selection = CityPreferences(store).state.first().selection

            assertEquals(listOf("beijing"), selection.savedCityIds)
            assertEquals("beijing", selection.selectedCityId)
        }
    }

    @Test
    fun `custom cities reusing builtin ids are dropped`() {
        runBlocking {
            val raw = CityJson.encodeList(
                listOf(City("beijing", "北京（自定义）", "北京市", "", "", 39.9, 116.4)),
            )
            val store = FakePreferencesDataStore(mutablePreferencesOf(customKey to raw))

            val state = CityPreferences(store).state.first()

            assertTrue(state.customCities.isEmpty())
            assertEquals(CitySelection.DEFAULT, state.selection)
        }
    }

    @Test
    fun `io failure falls back to default selection`() {
        runBlocking {
            val state = CityPreferences(FailingPreferencesDataStore()).state.first()

            assertEquals(CitySelection.DEFAULT, state.selection)
            assertTrue(state.customCities.isEmpty())
        }
    }
}

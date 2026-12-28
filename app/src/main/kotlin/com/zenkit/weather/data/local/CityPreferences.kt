package com.zenkit.weather.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.zenkit.weather.domain.city.CitySelection
import com.zenkit.weather.domain.city.CitySelectionCodec
import com.zenkit.weather.domain.city.CitySelectionOps
import com.zenkit.weather.domain.city.CityStoreState
import com.zenkit.weather.domain.model.City
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.weatherCityDataStore: DataStore<Preferences> by preferencesDataStore(name = "weather_cities")

/**
 * 城市相关的本地持久化（DataStore Preferences）：
 * 已添加城市顺序列表 + 当前选中城市 + 自定义城市（在线搜索添加 / 定位城市）。
 */
class CityPreferences(
    private val dataStore: DataStore<Preferences>,
) {
    val state: Flow<CityStoreState> = dataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs -> readState(prefs) }

    /** 添加内置城市并选中。 */
    suspend fun addAndSelect(cityId: String) {
        dataStore.edit { prefs ->
            val store = readState(prefs)
            if (cityId !in store.registry.validIds) return@edit
            write(prefs, CitySelectionOps.addAndSelect(store.selection, cityId))
        }
    }

    suspend fun select(cityId: String) {
        dataStore.edit { prefs ->
            val store = readState(prefs)
            if (cityId !in store.registry.validIds) return@edit
            write(prefs, CitySelectionOps.select(CitySelectionOps.add(store.selection, cityId), cityId))
        }
    }

    suspend fun remove(cityId: String) {
        dataStore.edit { prefs ->
            write(prefs, CitySelectionOps.remove(readState(prefs).selection, cityId))
        }
    }

    /** 置顶 / 关注：把城市移到列表首位。 */
    suspend fun pin(cityId: String) {
        dataStore.edit { prefs ->
            write(prefs, CitySelectionOps.pin(readState(prefs).selection, cityId))
        }
    }

    /** 添加（或更新）在线搜索得到的城市，并立即选中。 */
    suspend fun addCustomAndSelect(city: City) {
        dataStore.edit { prefs ->
            val store = readState(prefs)
            val customs = store.customCities.filterNot { it.id == city.id } + city
            write(prefs, CitySelectionOps.addAndSelect(store.selection, city.id), customs)
        }
    }

    /** 写入 / 更新「当前位置」城市并选中。 */
    suspend fun updateLocationCity(city: City) {
        addCustomAndSelect(city)
    }

    private fun readState(prefs: Preferences): CityStoreState {
        val custom = CityJson.decodeList(prefs[KEY_CUSTOM_CITIES]).filter { it.id !in BUILTIN_IDS_CACHE }
        val raw = CitySelectionCodec.decode(
            rawIds = prefs[KEY_SAVED_CITY_IDS],
            rawSelected = prefs[KEY_SELECTED_CITY_ID],
        )
        val validIds = com.zenkit.weather.domain.city.CityCatalog.validIds + custom.map { it.id }
        return CityStoreState(
            selection = CitySelectionOps.normalize(raw, validIds),
            customCities = custom,
        )
    }

    private fun write(prefs: MutablePreferences, selection: CitySelection) {
        prefs[KEY_SAVED_CITY_IDS] = CitySelectionCodec.encodeIds(selection.savedCityIds)
        prefs[KEY_SELECTED_CITY_ID] = selection.selectedCityId
    }

    private fun write(prefs: MutablePreferences, selection: CitySelection, customCities: List<City>) {
        write(prefs, selection)
        prefs[KEY_CUSTOM_CITIES] = CityJson.encodeList(customCities)
    }

    private companion object {
        val KEY_SAVED_CITY_IDS = stringPreferencesKey("saved_city_ids")
        val KEY_SELECTED_CITY_ID = stringPreferencesKey("selected_city_id")
        val KEY_CUSTOM_CITIES = stringPreferencesKey("custom_cities")
        val BUILTIN_IDS_CACHE = com.zenkit.weather.domain.city.CityCatalog.validIds
    }
}

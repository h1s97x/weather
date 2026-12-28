package com.zenkit.weather.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.zenkit.weather.domain.city.CityCatalog
import com.zenkit.weather.domain.city.CitySelection
import com.zenkit.weather.domain.city.CitySelectionCodec
import com.zenkit.weather.domain.city.CitySelectionOps
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.weatherCityDataStore: DataStore<Preferences> by preferencesDataStore(name = "weather_cities")

/**
 * 城市选择的本地持久化（DataStore Preferences）：已添加城市顺序列表 + 当前选中城市。
 */
class CityPreferences(
    private val dataStore: DataStore<Preferences>,
) {
    val selection: Flow<CitySelection> = dataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs -> CitySelectionOps.normalize(read(prefs), CityCatalog.validIds) }

    suspend fun addAndSelect(cityId: String) {
        if (cityId !in CityCatalog.validIds) return
        dataStore.edit { prefs ->
            write(prefs, CitySelectionOps.addAndSelect(read(prefs), cityId))
        }
    }

    suspend fun select(cityId: String) {
        if (cityId !in CityCatalog.validIds) return
        dataStore.edit { prefs ->
            val current = read(prefs)
            write(prefs, CitySelectionOps.select(CitySelectionOps.add(current, cityId), cityId))
        }
    }

    suspend fun remove(cityId: String) {
        dataStore.edit { prefs ->
            write(prefs, CitySelectionOps.remove(read(prefs), cityId))
        }
    }

    private fun read(prefs: Preferences): CitySelection {
        val saved = CitySelectionCodec.decode(
            rawIds = prefs[KEY_SAVED_CITY_IDS],
            rawSelected = prefs[KEY_SELECTED_CITY_ID],
        )
        return CitySelectionOps.normalize(saved, CityCatalog.validIds)
    }

    private fun write(prefs: MutablePreferences, selection: CitySelection) {
        prefs[KEY_SAVED_CITY_IDS] = CitySelectionCodec.encodeIds(selection.savedCityIds)
        prefs[KEY_SELECTED_CITY_ID] = selection.selectedCityId
    }

    private companion object {
        val KEY_SAVED_CITY_IDS = stringPreferencesKey("saved_city_ids")
        val KEY_SELECTED_CITY_ID = stringPreferencesKey("selected_city_id")
    }
}

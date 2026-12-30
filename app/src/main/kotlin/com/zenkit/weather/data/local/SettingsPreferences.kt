package com.zenkit.weather.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.zenkit.weather.domain.model.TemperatureUnit
import com.zenkit.weather.domain.model.VisibilityUnit
import com.zenkit.weather.domain.model.WeatherSettings
import com.zenkit.weather.domain.model.WindUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.weatherSettingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "weather_settings")

/**
 * 全局显示单位偏好（DataStore Preferences），选择后立即生效并持久化。
 */
class SettingsPreferences(
    private val dataStore: DataStore<Preferences>,
) {
    val settings: Flow<WeatherSettings> = dataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs -> read(prefs) }

    suspend fun setTemperatureUnit(unit: TemperatureUnit) {
        dataStore.edit { it[KEY_TEMP_UNIT] = unit.name }
    }

    suspend fun setWindUnit(unit: WindUnit) {
        dataStore.edit { it[KEY_WIND_UNIT] = unit.name }
    }

    suspend fun setVisibilityUnit(unit: VisibilityUnit) {
        dataStore.edit { it[KEY_VISIBILITY_UNIT] = unit.name }
    }

    suspend fun setOngoingNotification(enabled: Boolean) {
        dataStore.edit { it[KEY_ONGOING_NOTIFICATION] = enabled }
    }

    suspend fun setWeatherAlertsEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_WEATHER_ALERTS] = enabled }
    }

    private fun read(prefs: Preferences): WeatherSettings = WeatherSettings(
        temperatureUnit = enumOrDefault(prefs[KEY_TEMP_UNIT], TemperatureUnit.CELSIUS),
        windUnit = enumOrDefault(prefs[KEY_WIND_UNIT], WindUnit.BEAUFORT),
        visibilityUnit = enumOrDefault(prefs[KEY_VISIBILITY_UNIT], VisibilityUnit.KILOMETER),
        ongoingNotification = prefs[KEY_ONGOING_NOTIFICATION] ?: false,
        weatherAlertsEnabled = prefs[KEY_WEATHER_ALERTS] ?: false,
    )

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T =
        raw?.let { name -> enumValues<T>().firstOrNull { it.name == name } } ?: default

    private companion object {
        val KEY_TEMP_UNIT = stringPreferencesKey("temperature_unit")
        val KEY_WIND_UNIT = stringPreferencesKey("wind_unit")
        val KEY_VISIBILITY_UNIT = stringPreferencesKey("visibility_unit")
        val KEY_ONGOING_NOTIFICATION = booleanPreferencesKey("ongoing_notification_enabled")
        val KEY_WEATHER_ALERTS = booleanPreferencesKey("weather_alerts_enabled")
    }
}

package com.zenkit.weather.data.local

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.zenkit.weather.domain.model.TemperatureUnit
import com.zenkit.weather.domain.model.VisibilityUnit
import com.zenkit.weather.domain.model.WeatherSettings
import com.zenkit.weather.domain.model.WindUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsPreferencesTest {

    private val tempKey = stringPreferencesKey("temperature_unit")
    private val windKey = stringPreferencesKey("wind_unit")
    private val visibilityKey = stringPreferencesKey("visibility_unit")
    private val notificationKey = booleanPreferencesKey("ongoing_notification_enabled")

    @Test
    fun `defaults to celsius beaufort kilometer and notification off`() {
        runBlocking {
            assertEquals(WeatherSettings(), SettingsPreferences(FakePreferencesDataStore()).settings.first())
        }
    }

    @Test
    fun `setters persist every unit choice and notification toggle`() {
        runBlocking {
            val prefs = SettingsPreferences(FakePreferencesDataStore())

            prefs.setTemperatureUnit(TemperatureUnit.FAHRENHEIT)
            prefs.setWindUnit(WindUnit.KMH)
            prefs.setVisibilityUnit(VisibilityUnit.MILE)
            prefs.setOngoingNotification(true)

            val settings = prefs.settings.first()
            assertEquals(TemperatureUnit.FAHRENHEIT, settings.temperatureUnit)
            assertEquals(WindUnit.KMH, settings.windUnit)
            assertEquals(VisibilityUnit.MILE, settings.visibilityUnit)
            assertEquals(true, settings.ongoingNotification)

            prefs.setOngoingNotification(false)
            assertEquals(false, prefs.settings.first().ongoingNotification)
        }
    }

    @Test
    fun `unknown enum names fall back to defaults`() {
        runBlocking {
            val store = FakePreferencesDataStore(
                mutablePreferencesOf(
                    tempKey to "KELVIN",
                    windKey to "knots",
                    visibilityKey to "",
                    notificationKey to true,
                ),
            )

            val settings = SettingsPreferences(store).settings.first()

            assertEquals(TemperatureUnit.CELSIUS, settings.temperatureUnit)
            assertEquals(WindUnit.BEAUFORT, settings.windUnit)
            assertEquals(VisibilityUnit.KILOMETER, settings.visibilityUnit)
            assertEquals(true, settings.ongoingNotification)
        }
    }

    @Test
    fun `io failure falls back to default settings`() {
        runBlocking {
            assertEquals(WeatherSettings(), SettingsPreferences(FailingPreferencesDataStore()).settings.first())
        }
    }
}

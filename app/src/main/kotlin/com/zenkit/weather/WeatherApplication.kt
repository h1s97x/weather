package com.zenkit.weather

import android.app.Application
import android.content.Context
import androidx.room.Room
import com.zenkit.weather.data.OpenMeteoWeatherRepository
import com.zenkit.weather.data.WeatherCacheStore
import com.zenkit.weather.data.WeatherErrors
import com.zenkit.weather.data.WeatherRepository
import com.zenkit.weather.data.background.WeatherRefreshScheduler
import com.zenkit.weather.data.local.CityPreferences
import com.zenkit.weather.data.local.RoomWeatherCacheStore
import com.zenkit.weather.data.local.SettingsPreferences
import com.zenkit.weather.data.local.WeatherDatabase
import com.zenkit.weather.data.local.weatherCityDataStore
import com.zenkit.weather.data.local.weatherSettingsDataStore
import com.zenkit.weather.data.location.AndroidLocationProvider
import com.zenkit.weather.data.location.LocationProvider
import com.zenkit.weather.data.remote.AirQualityApi
import com.zenkit.weather.data.remote.GeocodingApi
import com.zenkit.weather.data.remote.HttpTransport
import com.zenkit.weather.data.remote.OpenMeteoAirQualityApi
import com.zenkit.weather.data.remote.OpenMeteoApi
import com.zenkit.weather.data.remote.OpenMeteoGeocodingApi
import com.zenkit.weather.data.remote.RetryingHttpTransport
import com.zenkit.weather.data.remote.UrlConnectionHttpTransport
import com.zenkit.weather.data.remote.WeatherApi
import com.zenkit.weather.text.AndroidWeatherTexts

/**
 * 极简手动依赖注入容器：数据库、数据源（预报 / 空气质量 / 地理编码）、缓存、仓库、偏好与定位。
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    private val database: WeatherDatabase by lazy {
        Room.databaseBuilder(appContext, WeatherDatabase::class.java, "weather.db").build()
    }

    private val httpTransport: HttpTransport by lazy {
        RetryingHttpTransport(UrlConnectionHttpTransport(userAgent = "ZenKitWeather/0.2 (Android)"))
    }

    private val weatherApi: WeatherApi by lazy { OpenMeteoApi(httpTransport) }

    private val airQualityApi: AirQualityApi by lazy { OpenMeteoAirQualityApi(httpTransport) }

    val geocodingApi: GeocodingApi by lazy { OpenMeteoGeocodingApi(httpTransport) }

    private val cacheStore: WeatherCacheStore by lazy { RoomWeatherCacheStore(database.weatherCacheDao()) }

    val weatherRepository: WeatherRepository by lazy {
        OpenMeteoWeatherRepository(
            api = weatherApi,
            cache = cacheStore,
            airQualityApi = airQualityApi,
            describeError = { WeatherErrors.describe(it, AndroidWeatherTexts(appContext)) },
        )
    }

    val cityPreferences: CityPreferences by lazy {
        CityPreferences(appContext.weatherCityDataStore)
    }

    val settingsPreferences: SettingsPreferences by lazy {
        SettingsPreferences(appContext.weatherSettingsDataStore)
    }

    val locationProvider: LocationProvider by lazy {
        AndroidLocationProvider(appContext)
    }
}

class WeatherApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        WeatherRefreshScheduler.schedule(this)
    }
}

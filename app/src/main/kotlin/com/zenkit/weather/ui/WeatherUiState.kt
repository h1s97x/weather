package com.zenkit.weather.ui

import com.zenkit.weather.domain.city.CityRegistry
import com.zenkit.weather.domain.model.City
import com.zenkit.weather.domain.model.WeatherSettings
import com.zenkit.weather.domain.model.WeatherSnapshot

enum class LocationStatus {
    IDLE,
    LOCATING,
    SUCCESS,
    ERROR,
}

/**
 * 天气首页 / 城市管理 / 设置 共享的界面状态。
 */
data class WeatherUiState(
    val savedCities: List<City> = emptyList(),
    val customCities: List<City> = emptyList(),
    val selectedCity: City? = null,
    val snapshot: WeatherSnapshot? = null,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    /** 当前展示的数据是否来自缓存。 */
    val fromCache: Boolean = false,
    /** 刷新失败回退到旧缓存。 */
    val stale: Boolean = false,
    /** 顶部提示横幅（例如「无法更新，显示缓存数据：网络连接失败…」）。 */
    val bannerMessage: String? = null,
    /** 没有任何可展示数据时的错误信息。 */
    val errorMessage: String? = null,
    val settings: WeatherSettings = WeatherSettings(),
    /** 设置是否已从 DataStore 读取完成（避免用默认值误触发依赖设置的效果）。 */
    val settingsLoaded: Boolean = false,
    /** 各已添加城市最近一次天气快照（城市管理页卡片用）。 */
    val citySnapshots: Map<String, WeatherSnapshot> = emptyMap(),
    /** 城市搜索框内容与在线搜索结果（Open-Meteo Geocoding）。 */
    val searchQuery: String = "",
    val onlineResults: List<City> = emptyList(),
    val onlineSearching: Boolean = false,
    val onlineError: String? = null,
    val locationStatus: LocationStatus = LocationStatus.IDLE,
    val locationMessage: String? = null,
) {
    /** 内置城市 + 自定义城市（在线添加 / 当前位置）。 */
    val allCities: List<City> get() = CityRegistry(customCities).allCities

    /** 列表第一位默认视为「关注」（置顶）城市。 */
    val pinnedCityId: String? get() = savedCities.firstOrNull()?.id
}

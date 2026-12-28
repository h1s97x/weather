package com.zenkit.weather.ui

import com.zenkit.weather.domain.model.City
import com.zenkit.weather.domain.model.WeatherSnapshot

/**
 * 天气首页界面状态。
 */
data class WeatherUiState(
    val savedCities: List<City> = emptyList(),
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
)

package com.zenkit.weather.domain.model

enum class TemperatureUnit(val label: String) {
    CELSIUS("℃"),
    FAHRENHEIT("℉"),
}

enum class WindUnit(val label: String) {
    /** 蒲福风级，例如「东南风 3级」。 */
    BEAUFORT("蒲福风级"),

    /** 风速 km/h，例如「东南风 12 km/h」。 */
    KMH("km/h"),
}

enum class VisibilityUnit(val label: String) {
    KILOMETER("km"),
    MILE("mile"),
}

/**
 * 全局显示单位偏好，持久化在 DataStore。
 */
data class WeatherSettings(
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val windUnit: WindUnit = WindUnit.BEAUFORT,
    val visibilityUnit: VisibilityUnit = VisibilityUnit.KILOMETER,
    /** 是否在通知栏常驻显示当前城市天气（默认关闭）。 */
    val ongoingNotification: Boolean = false,
)

package com.zenkit.weather.domain.mapping

/**
 * 天气图标类型，由 Compose 图标组件渲染。
 */
enum class WeatherIcon {
    CLEAR,
    PARTLY_CLOUDY,
    OVERCAST,
    FOG,
    DRIZZLE,
    RAIN,
    SHOWERS,
    SLEET,
    SNOW,
    THUNDERSTORM,
    UNKNOWN,
}

data class WeatherCondition(
    val code: Int,
    val text: String,
    val icon: WeatherIcon,
)

/**
 * WMO 天气现象码（Open-Meteo weather_code）到中文文案与图标的映射。
 */
object WeatherCodeMapper {

    fun describe(code: Int): WeatherCondition = when (code) {
        0 -> WeatherCondition(code, "晴", WeatherIcon.CLEAR)
        1 -> WeatherCondition(code, "晴间多云", WeatherIcon.PARTLY_CLOUDY)
        2 -> WeatherCondition(code, "多云", WeatherIcon.PARTLY_CLOUDY)
        3 -> WeatherCondition(code, "阴", WeatherIcon.OVERCAST)
        45 -> WeatherCondition(code, "雾", WeatherIcon.FOG)
        48 -> WeatherCondition(code, "雾凇", WeatherIcon.FOG)
        51 -> WeatherCondition(code, "小毛毛雨", WeatherIcon.DRIZZLE)
        53 -> WeatherCondition(code, "毛毛雨", WeatherIcon.DRIZZLE)
        55 -> WeatherCondition(code, "大毛毛雨", WeatherIcon.DRIZZLE)
        56 -> WeatherCondition(code, "冻毛毛雨", WeatherIcon.SLEET)
        57 -> WeatherCondition(code, "强冻毛毛雨", WeatherIcon.SLEET)
        61 -> WeatherCondition(code, "小雨", WeatherIcon.RAIN)
        63 -> WeatherCondition(code, "中雨", WeatherIcon.RAIN)
        65 -> WeatherCondition(code, "大雨", WeatherIcon.RAIN)
        66 -> WeatherCondition(code, "冻雨", WeatherIcon.SLEET)
        67 -> WeatherCondition(code, "强冻雨", WeatherIcon.SLEET)
        71 -> WeatherCondition(code, "小雪", WeatherIcon.SNOW)
        73 -> WeatherCondition(code, "中雪", WeatherIcon.SNOW)
        75 -> WeatherCondition(code, "大雪", WeatherIcon.SNOW)
        77 -> WeatherCondition(code, "米雪", WeatherIcon.SNOW)
        80 -> WeatherCondition(code, "阵雨", WeatherIcon.SHOWERS)
        81 -> WeatherCondition(code, "强阵雨", WeatherIcon.SHOWERS)
        82 -> WeatherCondition(code, "暴雨", WeatherIcon.SHOWERS)
        85 -> WeatherCondition(code, "阵雪", WeatherIcon.SNOW)
        86 -> WeatherCondition(code, "强阵雪", WeatherIcon.SNOW)
        95 -> WeatherCondition(code, "雷阵雨", WeatherIcon.THUNDERSTORM)
        96 -> WeatherCondition(code, "雷阵雨伴冰雹", WeatherIcon.THUNDERSTORM)
        99 -> WeatherCondition(code, "强雷阵雨伴冰雹", WeatherIcon.THUNDERSTORM)
        else -> WeatherCondition(code, "未知", WeatherIcon.UNKNOWN)
    }
}

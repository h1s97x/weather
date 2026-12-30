package com.zenkit.weather.domain.mapping

import com.zenkit.weather.domain.text.DefaultWeatherTexts
import com.zenkit.weather.domain.text.WeatherTextKey
import com.zenkit.weather.domain.text.WeatherTexts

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
 * WMO 天气现象码（Open-Meteo weather_code）到文案与图标的映射。
 * 文案通过 [texts] 解析（默认简体中文），图标与现象码一一对应。
 */
object WeatherCodeMapper {

    fun describe(code: Int, texts: WeatherTexts = DefaultWeatherTexts): WeatherCondition {
        fun of(key: WeatherTextKey, icon: WeatherIcon) = WeatherCondition(code, texts.text(key), icon)
        return when (code) {
            0 -> of(WeatherTextKey.WEATHER_CODE_CLEAR, WeatherIcon.CLEAR)
            1 -> of(WeatherTextKey.WEATHER_CODE_PARTLY_CLOUDY, WeatherIcon.PARTLY_CLOUDY)
            2 -> of(WeatherTextKey.WEATHER_CODE_CLOUDY, WeatherIcon.PARTLY_CLOUDY)
            3 -> of(WeatherTextKey.WEATHER_CODE_OVERCAST, WeatherIcon.OVERCAST)
            45 -> of(WeatherTextKey.WEATHER_CODE_FOG, WeatherIcon.FOG)
            48 -> of(WeatherTextKey.WEATHER_CODE_RIME_FOG, WeatherIcon.FOG)
            51 -> of(WeatherTextKey.WEATHER_CODE_LIGHT_DRIZZLE, WeatherIcon.DRIZZLE)
            53 -> of(WeatherTextKey.WEATHER_CODE_DRIZZLE, WeatherIcon.DRIZZLE)
            55 -> of(WeatherTextKey.WEATHER_CODE_DENSE_DRIZZLE, WeatherIcon.DRIZZLE)
            56 -> of(WeatherTextKey.WEATHER_CODE_FREEZING_DRIZZLE, WeatherIcon.SLEET)
            57 -> of(WeatherTextKey.WEATHER_CODE_HEAVY_FREEZING_DRIZZLE, WeatherIcon.SLEET)
            61 -> of(WeatherTextKey.WEATHER_CODE_LIGHT_RAIN, WeatherIcon.RAIN)
            63 -> of(WeatherTextKey.WEATHER_CODE_MODERATE_RAIN, WeatherIcon.RAIN)
            65 -> of(WeatherTextKey.WEATHER_CODE_HEAVY_RAIN, WeatherIcon.RAIN)
            66 -> of(WeatherTextKey.WEATHER_CODE_FREEZING_RAIN, WeatherIcon.SLEET)
            67 -> of(WeatherTextKey.WEATHER_CODE_HEAVY_FREEZING_RAIN, WeatherIcon.SLEET)
            71 -> of(WeatherTextKey.WEATHER_CODE_LIGHT_SNOW, WeatherIcon.SNOW)
            73 -> of(WeatherTextKey.WEATHER_CODE_MODERATE_SNOW, WeatherIcon.SNOW)
            75 -> of(WeatherTextKey.WEATHER_CODE_HEAVY_SNOW, WeatherIcon.SNOW)
            77 -> of(WeatherTextKey.WEATHER_CODE_SNOW_GRAINS, WeatherIcon.SNOW)
            80 -> of(WeatherTextKey.WEATHER_CODE_RAIN_SHOWERS, WeatherIcon.SHOWERS)
            81 -> of(WeatherTextKey.WEATHER_CODE_HEAVY_RAIN_SHOWERS, WeatherIcon.SHOWERS)
            82 -> of(WeatherTextKey.WEATHER_CODE_VIOLENT_RAIN_SHOWERS, WeatherIcon.SHOWERS)
            85 -> of(WeatherTextKey.WEATHER_CODE_SNOW_SHOWERS, WeatherIcon.SNOW)
            86 -> of(WeatherTextKey.WEATHER_CODE_HEAVY_SNOW_SHOWERS, WeatherIcon.SNOW)
            95 -> of(WeatherTextKey.WEATHER_CODE_THUNDERSTORM, WeatherIcon.THUNDERSTORM)
            96 -> of(WeatherTextKey.WEATHER_CODE_THUNDERSTORM_HAIL, WeatherIcon.THUNDERSTORM)
            99 -> of(WeatherTextKey.WEATHER_CODE_SEVERE_THUNDERSTORM_HAIL, WeatherIcon.THUNDERSTORM)
            else -> of(WeatherTextKey.WEATHER_CODE_UNKNOWN, WeatherIcon.UNKNOWN)
        }
    }
}

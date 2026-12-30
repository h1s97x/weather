package com.zenkit.weather.domain.mapping

import com.zenkit.weather.domain.model.TemperatureUnit
import com.zenkit.weather.domain.model.VisibilityUnit
import com.zenkit.weather.domain.model.WindUnit
import com.zenkit.weather.domain.text.DefaultWeatherTexts
import com.zenkit.weather.domain.text.WeatherTextKey
import com.zenkit.weather.domain.text.WeatherTexts
import kotlin.math.roundToInt

/**
 * 结合用户单位偏好格式化温度 / 风 / 能见度 / 气压；国内习惯温度取整显示。
 */
object UnitFormatter {

    fun formatTemperature(celsius: Double, unit: TemperatureUnit): String {
        if (celsius.isNaN() || celsius.isInfinite()) return "--°"
        val value = when (unit) {
            TemperatureUnit.CELSIUS -> celsius
            TemperatureUnit.FAHRENHEIT -> celsius * 9.0 / 5.0 + 32.0
        }
        return "${value.roundToInt()}°"
    }

    fun temperatureNumber(celsius: Double, unit: TemperatureUnit): Int? {
        if (celsius.isNaN() || celsius.isInfinite()) return null
        val value = when (unit) {
            TemperatureUnit.CELSIUS -> celsius
            TemperatureUnit.FAHRENHEIT -> celsius * 9.0 / 5.0 + 32.0
        }
        return value.roundToInt()
    }

    /** 例如：东南风 3级（蒲福）或 东南风 12 km/h；风速非法时返回 `--`。 */
    fun formatWind(
        speedKmh: Double,
        directionDegrees: Int,
        unit: WindUnit,
        texts: WeatherTexts = DefaultWeatherTexts,
    ): String {
        if (speedKmh.isNaN() || speedKmh.isInfinite()) return "--"
        val direction = WindFormatter.directionName(directionDegrees, texts)
        val beaufort = texts.text(WeatherTextKey.WIND_BEAUFORT_PATTERN, WindFormatter.beaufortLevel(speedKmh))
        return when (unit) {
            WindUnit.BEAUFORT -> "$direction $beaufort"
            WindUnit.KMH -> "$direction ${speedKmh.roundToInt()} km/h"
        }
    }

    /** 阵风：蒲福风级仅显示「N级」，km/h 显示数值；缺测或非法时返回 `--`。 */
    fun formatGust(
        speedKmh: Double?,
        unit: WindUnit,
        texts: WeatherTexts = DefaultWeatherTexts,
    ): String {
        if (speedKmh == null || speedKmh.isNaN() || speedKmh.isInfinite()) return "--"
        return when (unit) {
            WindUnit.BEAUFORT -> texts.text(WeatherTextKey.WIND_BEAUFORT_PATTERN, WindFormatter.beaufortLevel(speedKmh))
            WindUnit.KMH -> "${speedKmh.roundToInt()} km/h"
        }
    }

    /** 例如：18.9 km 或 11.7 mile。 */
    fun formatVisibility(meters: Double?, unit: VisibilityUnit): String {
        if (meters == null || meters.isNaN() || meters.isInfinite() || meters < 0) return "--"
        val km = meters / 1000.0
        val value = when (unit) {
            VisibilityUnit.KILOMETER -> km
            VisibilityUnit.MILE -> km * 0.621371
        }
        val rounded = (value * 10).roundToInt() / 10.0
        val text = if (rounded == rounded.toLong().toDouble()) rounded.toLong().toString() else rounded.toString()
        return "$text ${unit.label}"
    }

    fun formatPressure(hpa: Double?): String {
        if (hpa == null || hpa.isNaN() || hpa.isInfinite()) return "--"
        return "${hpa.roundToInt()} hPa"
    }

    fun formatPrecipitation(mm: Double): String {
        if (mm.isNaN() || mm.isInfinite()) return "--"
        val rounded = (mm * 10).roundToInt() / 10.0
        val text = if (rounded == rounded.toLong().toDouble()) rounded.toLong().toString() else rounded.toString()
        return "$text mm"
    }
}

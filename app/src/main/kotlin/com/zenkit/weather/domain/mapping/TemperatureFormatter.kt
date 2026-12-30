package com.zenkit.weather.domain.mapping

import com.zenkit.weather.domain.text.DefaultWeatherTexts
import com.zenkit.weather.domain.text.WeatherTextKey
import com.zenkit.weather.domain.text.WeatherTexts
import kotlin.math.roundToInt

/**
 * 温度显示按国内习惯取整，例如 2.5 -> "3°"，-2.1 -> "-2°"。
 */
object TemperatureFormatter {

    fun formatCelsius(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "--°"
        return "${value.roundToInt()}°"
    }

    fun formatOneDecimal(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "--"
        val rounded = (value * 10).roundToInt() / 10.0
        return if (rounded == rounded.toLong().toDouble()) rounded.toLong().toString() else rounded.toString()
    }

    /** 紫外线指数等级文案（中国气象 UV 指数分级：0-2 低，3-5 中等，6-7 高，8-10 很高，11+ 极高）；非法值返回 `--`。 */
    fun uvLevel(index: Double, texts: WeatherTexts = DefaultWeatherTexts): String = when {
        index.isNaN() || index.isInfinite() -> "--"
        index < 3 -> texts.text(WeatherTextKey.UV_LEVEL_LOW)
        index < 6 -> texts.text(WeatherTextKey.UV_LEVEL_MODERATE)
        index < 8 -> texts.text(WeatherTextKey.UV_LEVEL_HIGH)
        index < 11 -> texts.text(WeatherTextKey.UV_LEVEL_VERY_HIGH)
        else -> texts.text(WeatherTextKey.UV_LEVEL_EXTREME)
    }
}

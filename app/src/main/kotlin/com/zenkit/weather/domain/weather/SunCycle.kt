package com.zenkit.weather.domain.weather

import com.zenkit.weather.domain.text.DefaultWeatherTexts
import com.zenkit.weather.domain.text.WeatherTextKey
import com.zenkit.weather.domain.text.WeatherTexts

/**
 * 日出日落进度：当前时间在 [sunrise, sunset] 区间中的位置。
 */
data class SunCycle(
    val sunriseClock: String,
    val sunsetClock: String,
    val dayLengthMinutes: Int,
    /** 0..1，日出前为 0，日落后为 1。 */
    val progress: Float,
    val isDayTime: Boolean,
)

object SunCycleCalculator {

    fun compute(sunriseIso: String?, sunsetIso: String?, nowIso: String): SunCycle? {
        val sunrise = parseMinutes(sunriseIso) ?: return null
        val sunset = parseMinutes(sunsetIso) ?: return null
        val now = parseMinutes(nowIso) ?: return null
        val dayLength = ((sunset - sunrise) % MINUTES_PER_DAY + MINUTES_PER_DAY) % MINUTES_PER_DAY
        if (dayLength == 0) return null
        val rawElapsed = now - sunrise
        val wrappedElapsed = ((rawElapsed % MINUTES_PER_DAY) + MINUTES_PER_DAY) % MINUTES_PER_DAY
        // 跨午夜的日照（极少见）用回绕后的分钟数判断；常规白天用 rawElapsed 区分日出前与日落后。
        val isDay = if (rawElapsed >= 0) rawElapsed <= dayLength else wrappedElapsed <= dayLength
        val progress = when {
            isDay -> {
                val elapsed = if (rawElapsed >= 0) rawElapsed else wrappedElapsed
                (elapsed.toFloat() / dayLength.toFloat()).coerceIn(0f, 1f)
            }
            rawElapsed >= 0 -> 1f
            else -> 0f
        }
        return SunCycle(
            sunriseClock = formatMinutes(sunrise),
            sunsetClock = formatMinutes(sunset),
            dayLengthMinutes = dayLength,
            progress = progress,
            isDayTime = isDay,
        )
    }

    fun formatDayLength(minutes: Int, texts: WeatherTexts = DefaultWeatherTexts): String =
        texts.text(WeatherTextKey.DAY_LENGTH_PATTERN, minutes / 60, minutes % 60)

    private fun parseMinutes(iso: String?): Int? {
        if (iso == null) return null
        val timePart = iso.substringAfter('T', missingDelimiterValue = "")
        if (timePart.length < 5) return null
        val hour = timePart.substring(0, 2).toIntOrNull() ?: return null
        val minute = timePart.substring(3, 5).toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour * 60 + minute
    }

    private fun formatMinutes(minutesOfDay: Int): String {
        val m = ((minutesOfDay % MINUTES_PER_DAY) + MINUTES_PER_DAY) % MINUTES_PER_DAY
        return "%02d:%02d".format(m / 60, m % 60)
    }

    private const val MINUTES_PER_DAY = 24 * 60
}

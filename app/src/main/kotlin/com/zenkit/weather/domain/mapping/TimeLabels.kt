package com.zenkit.weather.domain.mapping

import com.zenkit.weather.domain.text.DefaultWeatherTexts
import com.zenkit.weather.domain.text.WeatherTextKey
import com.zenkit.weather.domain.text.WeatherTexts
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * 预报时间的展示文案：今天 / 明天 / 周X、16时、现在、07:35 等。
 */
object TimeLabels {

    private val WEEKDAY_KEYS = listOf(
        WeatherTextKey.WEEKDAY_1,
        WeatherTextKey.WEEKDAY_2,
        WeatherTextKey.WEEKDAY_3,
        WeatherTextKey.WEEKDAY_4,
        WeatherTextKey.WEEKDAY_5,
        WeatherTextKey.WEEKDAY_6,
        WeatherTextKey.WEEKDAY_7,
    )

    fun parseDate(iso: String): LocalDate? =
        runCatching { LocalDate.parse(iso.take(10)) }.getOrNull()

    fun parseDateTime(iso: String): LocalDateTime? =
        runCatching { LocalDateTime.parse(iso.take(16)) }.getOrNull()

    fun dayLabel(dateIso: String, todayDateIso: String, texts: WeatherTexts = DefaultWeatherTexts): String {
        val date = parseDate(dateIso) ?: return dateIso
        val today = parseDate(todayDateIso) ?: return dateIso
        return when (ChronoUnit.DAYS.between(today, date)) {
            -1L -> texts.text(WeatherTextKey.LABEL_YESTERDAY)
            0L -> texts.text(WeatherTextKey.LABEL_TODAY)
            1L -> texts.text(WeatherTextKey.TIME_TOMORROW)
            else -> weekdayName(date, texts)
        }
    }

    fun weekdayName(date: LocalDate, texts: WeatherTexts = DefaultWeatherTexts): String =
        texts.text(WEEKDAY_KEYS[date.dayOfWeek.value - 1])

    fun shortDate(dateIso: String): String {
        val date = parseDate(dateIso) ?: return dateIso
        return String.format(Locale.US, "%02d/%02d", date.monthValue, date.dayOfMonth)
    }

    /** 传入时间与当前时间是否落在同一小时。 */
    fun isCurrentHour(timeIso: String, nowIso: String): Boolean {
        val time = parseDateTime(timeIso) ?: return false
        val now = parseDateTime(nowIso) ?: return false
        if (time.year != now.year) return false
        if (time.monthValue != now.monthValue) return false
        if (time.dayOfMonth != now.dayOfMonth) return false
        return time.hour == now.hour
    }

    /** 当前小时显示「现在」，其余显示「16时」。 */
    fun hourLabel(timeIso: String, nowIso: String, texts: WeatherTexts = DefaultWeatherTexts): String {
        val time = parseDateTime(timeIso) ?: return timeIso
        if (isCurrentHour(timeIso, nowIso)) return texts.text(WeatherTextKey.LABEL_NOW)
        return texts.text(WeatherTextKey.TIME_HOUR_PATTERN, time.hour)
    }

    /** "2026-12-28T15:00" -> "15:00" */
    fun clockLabel(timeIso: String): String {
        val time = parseDateTime(timeIso) ?: return timeIso
        return String.format(Locale.US, "%02d:%02d", time.hour, time.minute)
    }

    fun dateOf(timeIso: String): String = timeIso.take(10)
}

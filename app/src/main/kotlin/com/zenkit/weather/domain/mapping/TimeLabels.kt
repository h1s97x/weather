package com.zenkit.weather.domain.mapping

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * 预报时间的展示文案：今天 / 明天 / 周X、16时、现在、07:35 等。
 */
object TimeLabels {

    private val WEEKDAYS = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

    fun parseDate(iso: String): LocalDate? =
        runCatching { LocalDate.parse(iso.take(10)) }.getOrNull()

    fun parseDateTime(iso: String): LocalDateTime? =
        runCatching { LocalDateTime.parse(iso.take(16)) }.getOrNull()

    fun dayLabel(dateIso: String, todayDateIso: String): String {
        val date = parseDate(dateIso) ?: return dateIso
        val today = parseDate(todayDateIso) ?: return dateIso
        return when (ChronoUnit.DAYS.between(today, date)) {
            -1L -> "昨天"
            0L -> "今天"
            1L -> "明天"
            else -> weekdayName(date)
        }
    }

    fun weekdayName(date: LocalDate): String = WEEKDAYS[date.dayOfWeek.value - 1]

    fun shortDate(dateIso: String): String {
        val date = parseDate(dateIso) ?: return dateIso
        return String.format(Locale.US, "%02d/%02d", date.monthValue, date.dayOfMonth)
    }

    /** 当前小时显示「现在」，其余显示「16时」。 */
    fun hourLabel(timeIso: String, nowIso: String): String {
        val time = parseDateTime(timeIso) ?: return timeIso
        val now = parseDateTime(nowIso)
        if (now != null && time.year == now.year && time.monthValue == now.monthValue &&
            time.dayOfMonth == now.dayOfMonth && time.hour == now.hour
        ) {
            return "现在"
        }
        return "${time.hour}时"
    }

    /** "2026-12-28T15:00" -> "15:00" */
    fun clockLabel(timeIso: String): String {
        val time = parseDateTime(timeIso) ?: return timeIso
        return String.format(Locale.US, "%02d:%02d", time.hour, time.minute)
    }

    fun dateOf(timeIso: String): String = timeIso.take(10)
}

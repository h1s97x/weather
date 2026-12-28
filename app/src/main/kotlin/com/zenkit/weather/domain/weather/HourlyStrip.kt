package com.zenkit.weather.domain.weather

import com.zenkit.weather.domain.model.HourlyPoint

/**
 * 逐小时条目的展示单元：小时点，或在对应时刻插入的日出 / 日落标记。
 */
sealed interface HourlyStripItem {
    data class Hour(val point: HourlyPoint) : HourlyStripItem
    data class Sunrise(val timeIso: String) : HourlyStripItem
    data class Sunset(val timeIso: String) : HourlyStripItem
}

/**
 * 把未来若干小时与今天的日出日落按时间顺序合成一条展示序列。
 * 日出 / 日落早于当前小时起点或晚于窗口末尾时不显示。
 */
object HourlyStrip {

    fun build(
        hourly: List<HourlyPoint>,
        currentTimeIso: String,
        sunriseIso: String?,
        sunsetIso: String?,
        count: Int = 24,
    ): List<HourlyStripItem> {
        val hours = WeatherSlices.nextHours(hourly, currentTimeIso, count)
        if (hours.isEmpty()) return emptyList()
        val windowStart = hours.first().time.take(16)
        val windowEnd = hours.last().time.take(16)
        val events = listOfNotNull(
            sunriseIso?.let { "sunrise" to it.take(16) },
            sunsetIso?.let { "sunset" to it.take(16) },
        )
            .filter { it.second > windowStart && it.second <= windowEnd }
            .sortedBy { it.second }

        val result = ArrayList<HourlyStripItem>(hours.size + events.size)
        var eventIndex = 0
        for (hour in hours) {
            val hourTime = hour.time.take(16)
            while (eventIndex < events.size && events[eventIndex].second <= hourTime) {
                val (kind, time) = events[eventIndex]
                result += if (kind == "sunrise") HourlyStripItem.Sunrise(time) else HourlyStripItem.Sunset(time)
                eventIndex++
            }
            result += HourlyStripItem.Hour(hour)
        }
        return result
    }
}

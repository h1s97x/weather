package com.zenkit.weather.domain.weather

import com.zenkit.weather.domain.model.DailyPoint
import com.zenkit.weather.domain.model.HourlyPoint

/**
 * 从整段预报中截取界面需要的片段。
 */
object WeatherSlices {

    /**
     * 取从当前小时开始的未来 [count] 个小时（含当前小时）。
     * time 均为城市当地时间 ISO 字符串，可直接按字典序比较。
     */
    fun nextHours(
        hourly: List<HourlyPoint>,
        currentTimeIso: String,
        count: Int = 24,
    ): List<HourlyPoint> {
        if (hourly.isEmpty() || count <= 0) return emptyList()
        val currentHour = currentTimeIso.take(13)
        val start = hourly.indexOfFirst { it.time.take(13) >= currentHour }
        if (start < 0) return emptyList()
        return hourly.drop(start).take(count)
    }

    /** 找到今天的日预报；找不到时退回第一条（避免跨时区边界时界面空白）。 */
    fun today(daily: List<DailyPoint>, currentDateIso: String): DailyPoint? =
        daily.firstOrNull { it.date.take(10) == currentDateIso.take(10) } ?: daily.firstOrNull()
}

package com.zenkit.weather.domain.mapping

import com.zenkit.weather.domain.model.AirQualityData
import com.zenkit.weather.domain.model.AirQualityHourlyPoint
import com.zenkit.weather.domain.text.DefaultWeatherTexts
import com.zenkit.weather.domain.text.WeatherTexts
import java.time.LocalDateTime

/**
 * 单个时段或自然日的 AQI 峰值：aqi 为中国 AQI，timeLabel 为峰值出现时刻（HH:mm，明日口径不填）。
 */
data class AqiPeak(
    val aqi: Int,
    val levelName: String,
    val colorArgb: Long,
    val timeLabel: String? = null,
)

/**
 * 空气质量预报摘要：未来 24 小时峰值（含出现时刻）与明日（自然日）峰值，明日无数据时为 null。
 */
data class AqiForecast(
    val next24hPeak: AqiPeak,
    val tomorrowPeak: AqiPeak?,
)

/**
 * 基于 Open-Meteo 空气质量逐小时预报（72 小时）估算 AQI 预报峰值：
 * 每个时次用中国 AQI 分段计算取污染物分指数最大值，再按时间窗口取峰值；同值取最早时次。
 */
object AqiForecastCalculator {

    private const val WINDOW_HOURS = 24L

    private data class HourSample(
        val timeIso: String,
        val at: LocalDateTime,
        val aqi: Int,
        val primaryPollutant: String,
    )

    fun compute(
        air: AirQualityData?,
        nowIso: String,
        texts: WeatherTexts = DefaultWeatherTexts,
    ): AqiForecast? {
        if (air == null || air.hourly.isEmpty()) return null
        val now = TimeLabels.parseDateTime(nowIso) ?: return null
        // 先按时间升序排列，保证同值峰值取最早时次（不依赖输入顺序）
        val samples = air.hourly.mapNotNull { point -> sample(point, texts) }.sortedWith(compareBy { it.at })
        if (samples.isEmpty()) return null
        val windowEnd = now.plusHours(WINDOW_HOURS)
        val windowPeak = samples
            .filter { it.at.isAfter(now) && !it.at.isAfter(windowEnd) }
            .maxByOrNull { it.aqi }
            ?: return null
        val tomorrow = now.toLocalDate().plusDays(1)
        val tomorrowPeak = samples
            .filter { it.at.toLocalDate() == tomorrow }
            .maxByOrNull { it.aqi }
        return AqiForecast(
            next24hPeak = toPeak(windowPeak, TimeLabels.clockLabel(windowPeak.timeIso), texts),
            tomorrowPeak = tomorrowPeak?.let { toPeak(it, null, texts) },
        )
    }

    private fun sample(point: AirQualityHourlyPoint, texts: WeatherTexts): HourSample? {
        val at = TimeLabels.parseDateTime(point.time) ?: return null
        val readings = ChinaAqi.readings(
            AirQualityData(
                time = point.time,
                pm25 = point.pm25,
                pm10 = point.pm10,
                ozone = point.ozone,
                no2 = point.no2,
                so2 = point.so2,
                co = point.co,
            ),
            texts,
        )
        val peak = readings.maxByOrNull { it.iaqi } ?: return null
        return HourSample(point.time, at, peak.iaqi, peak.name)
    }

    private fun toPeak(hour: HourSample, timeLabel: String?, texts: WeatherTexts): AqiPeak {
        val info = ChinaAqi.info(hour.aqi, hour.primaryPollutant, texts)
        return AqiPeak(aqi = info.aqi, levelName = info.levelName, colorArgb = info.colorArgb, timeLabel = timeLabel)
    }
}

package com.zenkit.weather.domain.alert

import com.zenkit.weather.domain.mapping.ChinaAqi
import com.zenkit.weather.domain.mapping.TimeLabels
import com.zenkit.weather.domain.mapping.WeatherCodeMapper
import com.zenkit.weather.domain.mapping.WeatherIcon
import com.zenkit.weather.domain.model.WeatherSnapshot
import com.zenkit.weather.domain.weather.WeatherSlices
import kotlin.math.roundToInt

/**
 * 本地阈值规则评估（纯逻辑，不依赖 Android）：
 * - 降雨：当前正在降雨，或未来 12 小时内任一小时降水概率 ≥ 50%；
 * - 高温：今日最高气温 ≥ 35°C；
 * - 低温：今日最低气温 ≤ 0°C；
 * - 空气质量：中国 AQI > 100（轻度污染及以上）。
 * 阈值与冷却时间均为常量，数据完全复用 Open-Meteo 已拉取的天气快照。
 */
object WeatherAlertEvaluator {

    const val RAIN_PROBABILITY_THRESHOLD: Int = 50
    const val RAIN_LOOKAHEAD_HOURS: Int = 12
    const val HEAT_THRESHOLD_C: Double = 35.0
    const val COLD_THRESHOLD_C: Double = 0.0
    const val AQI_THRESHOLD: Int = 100

    const val RAIN_COOLDOWN_MS: Long = 3 * 60 * 60 * 1000L
    const val TEMPERATURE_COOLDOWN_MS: Long = 12 * 60 * 60 * 1000L
    const val AIR_QUALITY_COOLDOWN_MS: Long = 6 * 60 * 60 * 1000L

    private val RAIN_ICONS = setOf(
        WeatherIcon.DRIZZLE,
        WeatherIcon.RAIN,
        WeatherIcon.SHOWERS,
        WeatherIcon.SLEET,
        WeatherIcon.THUNDERSTORM,
    )

    fun evaluate(snapshot: WeatherSnapshot): List<WeatherAlert> {
        val alerts = mutableListOf<WeatherAlert>()
        evaluateRain(snapshot)?.let { alerts += it }
        evaluateTemperature(snapshot)?.let { alerts += it }
        evaluateAirQuality(snapshot)?.let { alerts += it }
        return alerts
    }

    private fun evaluateRain(snapshot: WeatherSnapshot): WeatherAlert? {
        val current = snapshot.current
        val icon = WeatherCodeMapper.describe(current.weatherCode).icon
        val rainingNow = icon in RAIN_ICONS || current.precipitationMm >= 0.1
        if (rainingNow) {
            return WeatherAlert(
                kind = WeatherAlertKind.RAIN,
                hourLabel = null,
                cooldownMillis = RAIN_COOLDOWN_MS,
            )
        }
        val upcoming = WeatherSlices.nextHours(
            hourly = snapshot.hourly,
            currentTimeIso = current.time,
            count = RAIN_LOOKAHEAD_HOURS,
        ).firstOrNull { (it.precipitationProbability ?: 0) >= RAIN_PROBABILITY_THRESHOLD } ?: return null
        return WeatherAlert(
            kind = WeatherAlertKind.RAIN,
            value = (upcoming.precipitationProbability ?: 0).coerceIn(0, 100),
            hourLabel = TimeLabels.clockLabel(upcoming.time),
            cooldownMillis = RAIN_COOLDOWN_MS,
        )
    }

    private fun evaluateTemperature(snapshot: WeatherSnapshot): List<WeatherAlert> {
        val current = snapshot.current
        val today = WeatherSlices.today(snapshot.daily, current.time)
        val result = mutableListOf<WeatherAlert>()
        val high = today?.maxTempC ?: current.temperatureC
        if (high.isFinite() && high >= HEAT_THRESHOLD_C) {
            result += WeatherAlert(
                kind = WeatherAlertKind.HEAT,
                value = high.roundToInt(),
                cooldownMillis = TEMPERATURE_COOLDOWN_MS,
            )
        }
        val low = today?.minTempC ?: current.temperatureC
        if (low.isFinite() && low <= COLD_THRESHOLD_C) {
            result += WeatherAlert(
                kind = WeatherAlertKind.COLD,
                value = low.roundToInt(),
                cooldownMillis = TEMPERATURE_COOLDOWN_MS,
            )
        }
        return result
    }

    private fun evaluateAirQuality(snapshot: WeatherSnapshot): WeatherAlert? {
        val info = ChinaAqi.compute(snapshot.airQuality) ?: return null
        if (info.aqi <= AQI_THRESHOLD) return null
        return WeatherAlert(
            kind = WeatherAlertKind.AIR_QUALITY,
            value = info.aqi,
            cooldownMillis = AIR_QUALITY_COOLDOWN_MS,
        )
    }
}

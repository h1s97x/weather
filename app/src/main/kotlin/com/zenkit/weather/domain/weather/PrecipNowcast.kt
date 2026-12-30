package com.zenkit.weather.domain.weather

import com.zenkit.weather.domain.model.MinutelyPoint
import com.zenkit.weather.domain.text.DefaultWeatherTexts
import com.zenkit.weather.domain.text.WeatherTextKey
import com.zenkit.weather.domain.text.WeatherTexts

/**
 * 一个 15 分钟降水时次：level 为相对本轮峰值归一化后的柱高（0 表示无降水，1 为峰值时次）。
 */
data class PrecipStep(
    val timeIso: String,
    val precipitationMm: Double,
    val probability: Int?,
    val level: Float,
)

/**
 * 未来 2 小时降水临近预报：steps 最多 8 个 15 分钟时次，summary 为一句趋势摘要。
 */
data class PrecipNowcast(
    val steps: List<PrecipStep>,
    val rainingNow: Boolean,
    val firstWetIndex: Int?,
    val summary: String,
)

/**
 * 基于 15 分钟降水量的临近预报（对应 Open-Meteo minutely_15，免费接口可用）：
 * 0.1 mm/15 分钟及以上视为有降水；柱高按当前窗口内的峰值归一化，便于比较时段强弱。
 */
object PrecipNowcastCalculator {

    const val MAX_STEPS = 8
    const val STEP_MINUTES = 15
    const val WET_THRESHOLD_MM = 0.1
    private const val MIN_WET_LEVEL = 0.15f
    private const val TIME_LENGTH = 16

    fun compute(
        minutely: List<MinutelyPoint>,
        nowIso: String,
        texts: WeatherTexts = DefaultWeatherTexts,
    ): PrecipNowcast? {
        val now = nowIso.take(TIME_LENGTH)
        val window = minutely
            .filter { it.time.take(TIME_LENGTH) >= now }
            .take(MAX_STEPS)
        if (window.isEmpty()) return null
        val wetFlags = window.map { it.precipitationMm >= WET_THRESHOLD_MM }
        val peak = window.maxOf { it.precipitationMm }
        val steps = window.mapIndexed { index, point ->
            val level = if (wetFlags[index]) {
                MIN_WET_LEVEL + (1.0f - MIN_WET_LEVEL) * (point.precipitationMm / peak).toFloat()
            } else {
                0f
            }
            PrecipStep(
                timeIso = point.time,
                precipitationMm = point.precipitationMm,
                probability = point.precipitationProbability,
                level = level.coerceIn(0f, 1f),
            )
        }
        val firstWet = wetFlags.indexOfFirst { it }.takeIf { it >= 0 }
        return PrecipNowcast(
            steps = steps,
            rainingNow = firstWet == 0,
            firstWetIndex = firstWet,
            summary = summarize(wetFlags, texts),
        )
    }

    private fun summarize(wetFlags: List<Boolean>, texts: WeatherTexts): String {
        if (wetFlags.none { it }) return texts.text(WeatherTextKey.PRECIP_NOWCAST_DRY)
        if (!wetFlags.first()) {
            return texts.text(WeatherTextKey.PRECIP_NOWCAST_LATER_PATTERN, wetFlags.indexOfFirst { it } * STEP_MINUTES)
        }
        val dryAfter = wetFlags.indexOfFirst { !it }
        return if (dryAfter < 0) {
            texts.text(WeatherTextKey.PRECIP_NOWCAST_NOW_LONG)
        } else {
            texts.text(WeatherTextKey.PRECIP_NOWCAST_NOW_STOPPING_PATTERN, dryAfter * STEP_MINUTES)
        }
    }
}

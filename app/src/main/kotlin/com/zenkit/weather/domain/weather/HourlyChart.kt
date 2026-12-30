package com.zenkit.weather.domain.weather

import com.zenkit.weather.domain.mapping.TimeLabels
import com.zenkit.weather.domain.model.HourlyPoint
import java.time.Duration
import kotlin.math.roundToInt

/** 逐小时曲线上的单个小时点。 */
data class HourlyChartPoint(
    val timeIso: String,
    val label: String,
    val temperatureC: Double,
    /** 降水概率 0..100；缺失按 0 处理。 */
    val precipitationProbability: Int,
)

/**
 * 逐小时温度 / 降水曲线所需的纯数据：[points] 为当前小时起的连续小时（最多 [HourlyChart.build] 的 count 个），
 * [nowFraction] 是当前时刻在首尾小时之间的横向位置（0..1），用于绘制「现在」指示线。
 */
data class HourlyChartData(
    val points: List<HourlyChartPoint>,
    val minTemperatureC: Double,
    val maxTemperatureC: Double,
    val nowFraction: Float,
    val tickIndices: List<Int>,
)

object HourlyChart {

    fun build(
        hourly: List<HourlyPoint>,
        currentTimeIso: String,
        count: Int = 24,
    ): HourlyChartData? {
        // 当前时间无法解析时退化为整段预报起点，避免整张曲线空白
        val candidates = if (TimeLabels.parseDateTime(currentTimeIso) == null) {
            hourly
        } else {
            WeatherSlices.nextHours(hourly, currentTimeIso, hourly.size)
        }
        val hours = candidates
            .asSequence()
            .filter { it.temperatureC.isFinite() }
            .take(count.coerceAtLeast(0))
            .toList()
        if (hours.isEmpty()) return null
        val points = hours.map { hour ->
            HourlyChartPoint(
                timeIso = hour.time,
                label = TimeLabels.clockLabel(hour.time),
                temperatureC = hour.temperatureC,
                precipitationProbability = (hour.precipitationProbability ?: 0).coerceIn(0, 100),
            )
        }
        return HourlyChartData(
            points = points,
            minTemperatureC = points.minOf { it.temperatureC },
            maxTemperatureC = points.maxOf { it.temperatureC },
            nowFraction = nowFraction(points, currentTimeIso),
            tickIndices = tickIndices(points),
        )
    }

    private fun nowFraction(points: List<HourlyChartPoint>, currentTimeIso: String): Float {
        if (points.size <= 1) return 0f
        val now = TimeLabels.parseDateTime(currentTimeIso) ?: return 0f
        val first = TimeLabels.parseDateTime(points.first().timeIso) ?: return 0f
        val last = TimeLabels.parseDateTime(points.last().timeIso) ?: return 0f
        val spanMinutes = Duration.between(first, last).toMinutes()
        if (spanMinutes <= 0L) return 0f
        val offsetMinutes = Duration.between(first, now).toMinutes()
        return (offsetMinutes.toDouble() / spanMinutes.toDouble()).toFloat().coerceIn(0f, 1f)
    }

    private fun tickIndices(points: List<HourlyChartPoint>): List<Int> {
        if (points.size <= 1) return listOf(0)
        if (points.size >= 13) {
            val aligned = points.indices.filter { index -> hourOf(points[index].timeIso)?.rem(6) == 0 }
            if (aligned.isNotEmpty()) return aligned
        }
        if (points.size <= 3) return points.indices.toList()
        return listOf(0, (points.lastIndex / 2.0).roundToInt(), points.lastIndex).distinct()
    }

    private fun hourOf(timeIso: String): Int? =
        timeIso.take(13).takeLast(2).toIntOrNull()
}

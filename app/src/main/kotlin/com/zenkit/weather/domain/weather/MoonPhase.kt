package com.zenkit.weather.domain.weather

import kotlin.math.cos
import kotlin.math.floor

/**
 * 八个月相区间，用于界面选择本地化名称与绘制月相图标。
 */
enum class MoonPhaseKind {
    NEW_MOON,
    WAXING_CRESCENT,
    FIRST_QUARTER,
    WAXING_GIBBOUS,
    FULL_MOON,
    WANING_GIBBOUS,
    LAST_QUARTER,
    WANING_CRESCENT,
}

/**
 * 月相信息：phaseFraction 为 0..1 的月相周期位置（0 新月 / 0.5 满月），
 * illumination 为月面被照亮比例（0..1）。
 */
data class MoonInfo(
    val kind: MoonPhaseKind,
    val phaseFraction: Float,
    val illumination: Float,
    val isWaxing: Boolean,
)

object MoonPhaseCalculator {

    private const val TWO_PI = 2.0 * Math.PI

    /**
     * 由 Open-Meteo 的 moon_phase（新月 0、上弦 0.25、满月 0.5、下弦 0.75）计算月相；
     * 非法或缺失输入返回 null。
     */
    fun compute(phaseFraction: Double?): MoonInfo? {
        if (phaseFraction == null || phaseFraction.isNaN() || phaseFraction.isInfinite()) return null
        val p = ((phaseFraction % 1.0) + 1.0) % 1.0
        val illumination = ((1.0 - cos(TWO_PI * p)) / 2.0).coerceIn(0.0, 1.0)
        val rawIndex = floor((p + 1.0 / 16.0) * 8.0).toInt() % 8
        val kind = when (rawIndex) {
            0 -> MoonPhaseKind.NEW_MOON
            1 -> MoonPhaseKind.WAXING_CRESCENT
            2 -> MoonPhaseKind.FIRST_QUARTER
            3 -> MoonPhaseKind.WAXING_GIBBOUS
            4 -> MoonPhaseKind.FULL_MOON
            5 -> MoonPhaseKind.WANING_GIBBOUS
            6 -> MoonPhaseKind.LAST_QUARTER
            else -> MoonPhaseKind.WANING_CRESCENT
        }
        return MoonInfo(
            kind = kind,
            phaseFraction = p.toFloat(),
            illumination = illumination.toFloat(),
            isWaxing = p < 0.5,
        )
    }

    /** 从 ISO 时间（yyyy-MM-ddTHH:mm）提取 HH:mm；缺失或非法返回 null。 */
    fun formatClock(iso: String?): String? {
        if (iso == null) return null
        val timePart = iso.substringAfter('T', missingDelimiterValue = "")
        if (timePart.length < 5) return null
        val hour = timePart.substring(0, 2).toIntOrNull() ?: return null
        val minute = timePart.substring(3, 5).toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return "%02d:%02d".format(hour, minute)
    }

    fun illuminationPercent(info: MoonInfo): Int =
        (info.illumination.coerceIn(0f, 1f) * 100f).toInt()
}

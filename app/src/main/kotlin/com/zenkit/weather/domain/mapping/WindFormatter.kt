package com.zenkit.weather.domain.mapping

/**
 * 风速（km/h）换算为蒲福风级，风向角度换算为中文方位，贴合国内天气 App 的「东北风 3级」写法。
 */
object WindFormatter {

    private val DIRECTION_NAMES = listOf("北风", "东北风", "东风", "东南风", "南风", "西南风", "西风", "西北风")

    /** 蒲福风级各等级的上限（km/h，不含）。 */
    private val BEAUFORT_UPPER_BOUNDS_KMH = doubleArrayOf(
        1.0, 6.0, 12.0, 20.0, 29.0, 39.0, 50.0, 62.0, 75.0, 89.0, 103.0, 118.0,
    )

    fun directionName(degrees: Int): String {
        val normalized = ((degrees % 360) + 360) % 360
        val index = ((normalized + 22.5) / 45.0).toInt() % DIRECTION_NAMES.size
        return DIRECTION_NAMES[index]
    }

    fun beaufortLevel(speedKmh: Double): Int {
        if (speedKmh.isNaN() || speedKmh <= 0.0) return 0
        for (level in BEAUFORT_UPPER_BOUNDS_KMH.indices) {
            if (speedKmh < BEAUFORT_UPPER_BOUNDS_KMH[level]) return level
        }
        return BEAUFORT_UPPER_BOUNDS_KMH.size
    }

    /** 例如：东北风 2级 */
    fun summary(speedKmh: Double, directionDegrees: Int): String =
        "${directionName(directionDegrees)} ${beaufortLevel(speedKmh)}级"
}

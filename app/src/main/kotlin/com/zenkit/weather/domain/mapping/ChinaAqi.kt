package com.zenkit.weather.domain.mapping

/**
 * 单个污染物的 IAQI 分指数与对应等级。
 */
data class PollutantReading(
    val name: String,
    val iaqi: Int,
    val levelIndex: Int,
    val levelName: String,
    val colorArgb: Long,
)

/**
 * 中国 AQI（依据 HJ 633-2012 的 IAQI 分段线性计算，取各污染物 IAQI 最大值），
 * 数据缺失时回退到 Open-Meteo 返回的 us_aqi。
 */
data class AqiInfo(
    val aqi: Int,
    val levelName: String,
    /** 等级配色（ARGB），用于卡片进度条和标签。 */
    val colorArgb: Long,
    val advice: String,
    val primaryPollutant: String? = null,
)

object ChinaAqi {

    private val AQI_BREAKPOINTS = intArrayOf(0, 50, 100, 150, 200, 300, 400, 500)

    private val PM25_BREAKPOINTS = doubleArrayOf(0.0, 35.0, 75.0, 115.0, 150.0, 250.0, 350.0, 500.0)
    private val PM10_BREAKPOINTS = doubleArrayOf(0.0, 50.0, 150.0, 250.0, 350.0, 420.0, 500.0, 600.0)
    private val SO2_BREAKPOINTS = doubleArrayOf(0.0, 50.0, 150.0, 475.0, 800.0, 1600.0, 2100.0, 2620.0)
    private val NO2_BREAKPOINTS = doubleArrayOf(0.0, 40.0, 80.0, 180.0, 280.0, 565.0, 750.0, 940.0)
    private val CO_BREAKPOINTS = doubleArrayOf(0.0, 2.0, 4.0, 14.0, 24.0, 36.0, 48.0, 60.0)
    private val O3_BREAKPOINTS = doubleArrayOf(0.0, 160.0, 200.0, 300.0, 400.0, 800.0, 1000.0, 1200.0)

    val levelColors: List<Long> = listOf(
        0xFF4CAF50, // 优
        0xFFFFC107, // 良
        0xFFFF9800, // 轻度污染
        0xFFF44336, // 中度污染
        0xFF9C27B0, // 重度污染
        0xFF7B1FA2, // 严重污染
    )

    val levelNames: List<String> = listOf("优", "良", "轻度污染", "中度污染", "重度污染", "严重污染")

    private val ADVICES = listOf(
        "空气质量令人满意，各类人群可正常户外活动。",
        "空气质量可接受，极少数敏感人群应减少户外活动。",
        "易感人群症状有轻度加剧，健康人群出现刺激症状。儿童、老年人及心脏病、呼吸系统疾病患者应减少长时间、高强度的户外锻炼。",
        "进一步加剧易感人群症状，可能对健康人群心脏、呼吸系统有影响。儿童、老年人及心脏病、呼吸系统疾病患者避免长时间、高强度的户外锻炼，一般人群适量减少户外运动。",
        "心脏病和肺病患者症状显著加剧，运动耐受力降低，健康人群普遍出现症状。儿童、老年人和心脏病、肺病患者应停留在室内，停止户外运动，一般人群减少户外运动。",
        "健康人群运动耐受力降低，有明显强烈症状，提前出现某些疾病。儿童、老年人和病人应当留在室内，避免体力消耗，一般人群应避免户外活动。",
    )

    fun levelIndex(aqi: Int): Int = when {
        aqi <= 50 -> 0
        aqi <= 100 -> 1
        aqi <= 150 -> 2
        aqi <= 200 -> 3
        aqi <= 300 -> 4
        else -> 5
    }

    fun info(aqi: Int, primaryPollutant: String? = null): AqiInfo {
        val level = levelIndex(aqi)
        return AqiInfo(
            aqi = aqi,
            levelName = levelNames[level],
            colorArgb = levelColors[level],
            advice = ADVICES[level],
            primaryPollutant = primaryPollutant.takeIf { aqi > 50 },
        )
    }

    /**
     * 按固定顺序（PM2.5、PM10、O₃、NO₂、SO₂、CO）返回可计算的污染物分指数，
     * 供空气质量卡片展示每项污染物的 IAQI 与等级。
     */
    fun readings(air: com.zenkit.weather.domain.model.AirQualityData?): List<PollutantReading> {
        if (air == null) return emptyList()
        return listOf(
            "PM2.5" to iaqi(air.pm25, PM25_BREAKPOINTS),
            "PM10" to iaqi(air.pm10, PM10_BREAKPOINTS),
            "O₃" to iaqi(air.ozone, O3_BREAKPOINTS),
            "NO₂" to iaqi(air.no2, NO2_BREAKPOINTS),
            "SO₂" to iaqi(air.so2, SO2_BREAKPOINTS),
            "CO" to iaqi(air.co?.div(1000.0), CO_BREAKPOINTS),
        ).mapNotNull { (name, value) ->
            if (value == null) {
                null
            } else {
                val level = levelIndex(value)
                PollutantReading(name, value, level, levelNames[level], levelColors[level])
            }
        }
    }

    fun compute(air: com.zenkit.weather.domain.model.AirQualityData?): AqiInfo? {
        if (air == null) return null
        val readings = readings(air)
        if (readings.isEmpty()) {
            val fallback = air.usAqi ?: air.europeanAqi ?: return null
            return info(fallback.coerceAtLeast(0))
        }
        val max = readings.maxByOrNull { it.iaqi }!!
        return info(max.iaqi, max.name)
    }

    /** 单个污染物浓度换算 IAQI；超出上限按 500 封顶，负值按 0。 */
    fun iaqi(concentration: Double?, breakpoints: DoubleArray): Int? {
        if (concentration == null || concentration.isNaN() || concentration.isInfinite()) return null
        if (concentration >= breakpoints.last()) return AQI_BREAKPOINTS.last()
        val value = concentration.coerceAtLeast(0.0)
        for (i in 1 until breakpoints.size) {
            if (value <= breakpoints[i]) {
                val lowC = breakpoints[i - 1]
                val highC = breakpoints[i]
                val lowI = AQI_BREAKPOINTS[i - 1]
                val highI = AQI_BREAKPOINTS[i]
                val iaqi = (highI - lowI) / (highC - lowC) * (value - lowC) + lowI
                return kotlin.math.ceil(iaqi - 1e-9).toInt().coerceIn(0, 500)
            }
        }
        return AQI_BREAKPOINTS.last()
    }
}

package com.zenkit.weather.domain.mapping

import com.zenkit.weather.domain.text.DefaultWeatherTexts
import com.zenkit.weather.domain.text.WeatherTextKey
import com.zenkit.weather.domain.text.WeatherTexts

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

    private val LEVEL_KEYS = listOf(
        WeatherTextKey.AQI_LEVEL_1,
        WeatherTextKey.AQI_LEVEL_2,
        WeatherTextKey.AQI_LEVEL_3,
        WeatherTextKey.AQI_LEVEL_4,
        WeatherTextKey.AQI_LEVEL_5,
        WeatherTextKey.AQI_LEVEL_6,
    )

    private val ADVICE_KEYS = listOf(
        WeatherTextKey.AQI_ADVICE_1,
        WeatherTextKey.AQI_ADVICE_2,
        WeatherTextKey.AQI_ADVICE_3,
        WeatherTextKey.AQI_ADVICE_4,
        WeatherTextKey.AQI_ADVICE_5,
        WeatherTextKey.AQI_ADVICE_6,
    )

    fun levelIndex(aqi: Int): Int = when {
        aqi <= 50 -> 0
        aqi <= 100 -> 1
        aqi <= 150 -> 2
        aqi <= 200 -> 3
        aqi <= 300 -> 4
        else -> 5
    }

    fun info(aqi: Int, primaryPollutant: String? = null, texts: WeatherTexts = DefaultWeatherTexts): AqiInfo {
        val level = levelIndex(aqi)
        return AqiInfo(
            aqi = aqi,
            levelName = texts.text(LEVEL_KEYS[level]),
            colorArgb = levelColors[level],
            advice = texts.text(ADVICE_KEYS[level]),
            primaryPollutant = primaryPollutant.takeIf { aqi > 50 },
        )
    }

    /**
     * 按固定顺序（PM2.5、PM10、O₃、NO₂、SO₂、CO）返回可计算的污染物分指数，
     * 供空气质量卡片展示每项污染物的 IAQI 与等级。
     */
    fun readings(
        air: com.zenkit.weather.domain.model.AirQualityData?,
        texts: WeatherTexts = DefaultWeatherTexts,
    ): List<PollutantReading> {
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
                PollutantReading(name, value, level, texts.text(LEVEL_KEYS[level]), levelColors[level])
            }
        }
    }

    fun compute(
        air: com.zenkit.weather.domain.model.AirQualityData?,
        texts: WeatherTexts = DefaultWeatherTexts,
    ): AqiInfo? {
        if (air == null) return null
        val readings = readings(air, texts)
        if (readings.isEmpty()) {
            val fallback = air.usAqi ?: air.europeanAqi ?: return null
            return info(fallback.coerceAtLeast(0), texts = texts)
        }
        val max = readings.maxByOrNull { it.iaqi }!!
        return info(max.iaqi, max.name, texts)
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

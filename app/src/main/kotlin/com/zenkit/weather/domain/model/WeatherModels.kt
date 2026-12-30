package com.zenkit.weather.domain.model

/**
 * 当前天气（字段与 Open-Meteo current 块对应，单位：摄氏度 / % / mm / km/h / hPa / 度 / 米）。
 */
data class CurrentWeather(
    val time: String,
    val temperatureC: Double,
    val apparentTemperatureC: Double,
    val humidityPercent: Int,
    val weatherCode: Int,
    val isDay: Boolean,
    val precipitationMm: Double,
    val windSpeedKmh: Double,
    val windDirectionDegrees: Int,
    val pressureHpa: Double?,
    /** 能见度（米），Open-Meteo 免费接口仅提供当前值。 */
    val visibilityMeters: Double? = null,
    /** 阵风风速（km/h，10 米高度）。 */
    val windGustKmh: Double? = null,
    /** 露点温度（°C）。 */
    val dewPointC: Double? = null,
    /** 云量（%）。 */
    val cloudCoverPercent: Int? = null,
)

/**
 * 逐小时预报点。time 为城市当地时间 ISO 字符串，例如 2026-12-28T15:00。
 */
data class HourlyPoint(
    val time: String,
    val temperatureC: Double,
    val weatherCode: Int,
    val precipitationProbability: Int?,
    val isDay: Boolean,
)

/**
 * 逐日预报。date 格式 yyyy-MM-dd。
 */
data class DailyPoint(
    val date: String,
    val weatherCode: Int,
    val maxTempC: Double,
    val minTempC: Double,
    val precipitationProbabilityMax: Int?,
    val windSpeedMaxKmh: Double?,
    val sunrise: String?,
    val sunset: String?,
    val uvIndexMax: Double?,
    /** 月出时刻（城市当地时间 ISO），高纬或极夜可能为 null。 */
    val moonrise: String? = null,
    /** 月落时刻（城市当地时间 ISO），高纬或极夜可能为 null。 */
    val moonset: String? = null,
    /** 月相周期小数：0 新月，0.25 上弦，0.5 满月，0.75 下弦。 */
    val moonPhase: Double? = null,
)

/**
 * 15 分钟降水临近预报点（Open-Meteo minutely_15），precipitationMm 为该 15 分钟区间的降水量（mm）。
 */
data class MinutelyPoint(
    val time: String,
    val precipitationMm: Double,
    val precipitationProbability: Int? = null,
)

/**
 * 空气质量逐小时预报点（Open-Meteo Air Quality API hourly 块），浓度单位 μg/m³。
 */
data class AirQualityHourlyPoint(
    val time: String,
    val pm25: Double? = null,
    val pm10: Double? = null,
    val ozone: Double? = null,
    val no2: Double? = null,
    val so2: Double? = null,
    val co: Double? = null,
)

/**
 * 空气质量（Open-Meteo Air Quality API current 块与逐小时预报），浓度单位 μg/m³。
 */
data class AirQualityData(
    val time: String,
    val pm25: Double? = null,
    val pm10: Double? = null,
    val ozone: Double? = null,
    val no2: Double? = null,
    val so2: Double? = null,
    val co: Double? = null,
    val usAqi: Int? = null,
    val europeanAqi: Int? = null,
    /** 逐小时预报（最多 3 天 72 个时次），用于未来 24 小时与明日 AQI 峰值；旧缓存可能为空。 */
    val hourly: List<AirQualityHourlyPoint> = emptyList(),
)

/**
 * 一次完整的天气快照（当前 + 逐小时 + 逐日 + 空气质量），既用于界面展示也用于本地缓存。
 */
data class WeatherSnapshot(
    val timezone: String,
    val utcOffsetSeconds: Int,
    val current: CurrentWeather,
    val hourly: List<HourlyPoint>,
    val daily: List<DailyPoint>,
    val fetchedAtMillis: Long,
    val airQuality: AirQualityData? = null,
    /** 未来 2 小时 15 分钟降水临近预报（当前时刻起最多 8 个时次）；旧缓存可能为空。 */
    val minutely: List<MinutelyPoint> = emptyList(),
)

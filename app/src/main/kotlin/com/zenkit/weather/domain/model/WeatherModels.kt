package com.zenkit.weather.domain.model

/**
 * 当前天气（字段与 Open-Meteo current 块对应，单位：摄氏度 / % / mm / km/h / hPa / 度）。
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
)

/**
 * 一次完整的天气快照（当前 + 逐小时 + 逐日），既用于界面展示也用于本地缓存。
 */
data class WeatherSnapshot(
    val timezone: String,
    val utcOffsetSeconds: Int,
    val current: CurrentWeather,
    val hourly: List<HourlyPoint>,
    val daily: List<DailyPoint>,
    val fetchedAtMillis: Long,
)

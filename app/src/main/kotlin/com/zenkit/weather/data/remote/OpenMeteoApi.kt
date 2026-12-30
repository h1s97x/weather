package com.zenkit.weather.data.remote

import com.zenkit.weather.domain.model.WeatherSnapshot
import java.util.Locale

/**
 * 天气数据源抽象：首版实现为 Open-Meteo，后续可替换为其他免费或商业数据源。
 */
interface WeatherApi {
    suspend fun fetchForecast(
        latitude: Double,
        longitude: Double,
        forecastDays: Int = DEFAULT_FORECAST_DAYS,
    ): WeatherSnapshot

    companion object {
        const val DEFAULT_FORECAST_DAYS = 7
    }
}

/**
 * Open-Meteo 免费预报接口（无需 API key）。参数与响应字段经 2026-12 实测确认：
 * GET https://api.open-meteo.com/v1/forecast
 *
 * past_days=1 用于拿到昨天的日预报，供多日折线图以虚线展示；
 * minutely_15 提供 15 分钟步长的降水量与降水概率，供未来 2 小时临近预报使用。
 */
class OpenMeteoApi(
    private val http: HttpTransport,
    private val clock: () -> Long = System::currentTimeMillis,
) : WeatherApi {

    override suspend fun fetchForecast(
        latitude: Double,
        longitude: Double,
        forecastDays: Int,
    ): WeatherSnapshot {
        val url = buildForecastUrl(latitude, longitude, forecastDays)
        val body = http.get(url)
        return OpenMeteoParser.parse(body, clock())
    }

    companion object {
        const val BASE_URL = "https://api.open-meteo.com/v1/forecast"
        const val PAST_DAYS = 1

        const val CURRENT_FIELDS =
            "temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation," +
                "weather_code,wind_speed_10m,wind_direction_10m,wind_gusts_10m,dew_point_2m,cloud_cover," +
                "surface_pressure,visibility"

        const val HOURLY_FIELDS = "temperature_2m,weather_code,precipitation_probability,is_day"

        const val MINUTELY_FIELDS = "precipitation,precipitation_probability"

        const val DAILY_FIELDS =
            "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max," +
                "wind_speed_10m_max,sunrise,sunset,uv_index_max,moonrise,moonset,moon_phase"

        fun buildForecastUrl(latitude: Double, longitude: Double, forecastDays: Int): String {
            val lat = String.format(Locale.US, "%.4f", latitude)
            val lon = String.format(Locale.US, "%.4f", longitude)
            val days = forecastDays.coerceIn(1, 16)
            return "$BASE_URL?latitude=$lat&longitude=$lon" +
                "&current=$CURRENT_FIELDS" +
                "&hourly=$HOURLY_FIELDS" +
                "&minutely_15=$MINUTELY_FIELDS" +
                "&daily=$DAILY_FIELDS" +
                "&timezone=auto" +
                "&forecast_days=$days" +
                "&past_days=$PAST_DAYS" +
                "&temperature_unit=celsius" +
                "&wind_speed_unit=kmh" +
                "&precipitation_unit=mm" +
                "&timeformat=iso8601"
        }
    }
}

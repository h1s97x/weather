package com.zenkit.weather.data.remote

import com.zenkit.weather.data.WeatherDataException
import com.zenkit.weather.domain.model.CurrentWeather
import com.zenkit.weather.domain.model.DailyPoint
import com.zenkit.weather.domain.model.HourlyPoint
import com.zenkit.weather.domain.model.WeatherSnapshot
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * Open-Meteo /v1/forecast 响应解析器（纯 Kotlin + org.json，可在 JVM 单元测试中直接运行）。
 *
 * 响应结构参考：https://open-meteo.com/en/docs （2026-12 实测字段）
 */
object OpenMeteoParser {

    fun parse(json: String, fetchedAtMillis: Long): WeatherSnapshot {
        try {
            val root = JSONObject(json)
            if (root.optBoolean("error", false)) {
                throw WeatherDataException(root.optString("reason", "接口返回错误"))
            }
            val timezone = root.optString("timezone", "UTC")
            val utcOffsetSeconds = root.optInt("utc_offset_seconds", 0)

            val currentJson = root.optJSONObject("current")
                ?: throw WeatherDataException("缺少 current 字段")
            val current = parseCurrent(currentJson)

            val hourlyJson = root.optJSONObject("hourly")
                ?: throw WeatherDataException("缺少 hourly 字段")
            val hourly = parseHourly(hourlyJson)

            val dailyJson = root.optJSONObject("daily")
                ?: throw WeatherDataException("缺少 daily 字段")
            val daily = parseDaily(dailyJson)

            return WeatherSnapshot(
                timezone = timezone,
                utcOffsetSeconds = utcOffsetSeconds,
                current = current,
                hourly = hourly,
                daily = daily,
                fetchedAtMillis = fetchedAtMillis,
            )
        } catch (e: JSONException) {
            throw WeatherDataException("天气数据格式异常：${e.message}", e)
        }
    }

    private fun parseCurrent(o: JSONObject): CurrentWeather {
        val temperature = o.optNullableDouble("temperature_2m")
            ?: throw WeatherDataException("缺少有效的当前温度")
        return CurrentWeather(
            time = o.getString("time"),
            temperatureC = temperature,
            apparentTemperatureC = o.optNullableDouble("apparent_temperature") ?: temperature,
            humidityPercent = o.optNullableInt("relative_humidity_2m") ?: 0,
            weatherCode = o.getInt("weather_code"),
            isDay = o.optNullableInt("is_day")?.let { it == 1 } ?: true,
            precipitationMm = o.optNullableDouble("precipitation") ?: 0.0,
            windSpeedKmh = o.optNullableDouble("wind_speed_10m") ?: 0.0,
            windDirectionDegrees = o.optNullableInt("wind_direction_10m") ?: 0,
            pressureHpa = o.optNullableDouble("surface_pressure"),
            visibilityMeters = o.optNullableDouble("visibility"),
            windGustKmh = o.optNullableDouble("wind_gusts_10m"),
            dewPointC = o.optNullableDouble("dew_point_2m"),
            cloudCoverPercent = o.optNullableInt("cloud_cover"),
        )
    }

    private fun parseHourly(o: JSONObject): List<HourlyPoint> {
        val times = o.optJSONArray("time") ?: throw WeatherDataException("缺少 hourly.time")
        val temps = o.optJSONArray("temperature_2m") ?: throw WeatherDataException("缺少 hourly.temperature_2m")
        val codes = o.optJSONArray("weather_code") ?: throw WeatherDataException("缺少 hourly.weather_code")
        val probs = o.optJSONArray("precipitation_probability")
        val isDay = o.optJSONArray("is_day")
        val count = minOf(times.length(), temps.length(), codes.length())
        return buildList {
            // 单个时次缺关键字段时跳过该条，保留其余有效数据，避免整次解析失败
            for (i in 0 until count) {
                val time = times.optNullableString(i) ?: continue
                val temperature = temps.optNullableDouble(i) ?: continue
                val weatherCode = codes.optNullableInt(i) ?: continue
                add(
                    HourlyPoint(
                        time = time,
                        temperatureC = temperature,
                        weatherCode = weatherCode,
                        precipitationProbability = probs?.optNullableInt(i),
                        isDay = isDay?.optNullableInt(i)?.let { it == 1 } ?: true,
                    ),
                )
            }
        }
    }

    private fun parseDaily(o: JSONObject): List<DailyPoint> {
        val dates = o.optJSONArray("time") ?: throw WeatherDataException("缺少 daily.time")
        val codes = o.optJSONArray("weather_code") ?: throw WeatherDataException("缺少 daily.weather_code")
        val maxTemps = o.optJSONArray("temperature_2m_max") ?: throw WeatherDataException("缺少 daily.temperature_2m_max")
        val minTemps = o.optJSONArray("temperature_2m_min") ?: throw WeatherDataException("缺少 daily.temperature_2m_min")
        val probs = o.optJSONArray("precipitation_probability_max")
        val winds = o.optJSONArray("wind_speed_10m_max")
        val sunrises = o.optJSONArray("sunrise")
        val sunsets = o.optJSONArray("sunset")
        val uvs = o.optJSONArray("uv_index_max")
        val moonrises = o.optJSONArray("moonrise")
        val moonsets = o.optJSONArray("moonset")
        val moonPhases = o.optJSONArray("moon_phase")
        val count = minOf(dates.length(), codes.length(), maxTemps.length(), minTemps.length())
        return buildList {
            // 单日缺关键字段时跳过该天，其余日期照常展示
            for (i in 0 until count) {
                val date = dates.optNullableString(i) ?: continue
                val weatherCode = codes.optNullableInt(i) ?: continue
                val maxTemp = maxTemps.optNullableDouble(i) ?: continue
                val minTemp = minTemps.optNullableDouble(i) ?: continue
                add(
                    DailyPoint(
                        date = date,
                        weatherCode = weatherCode,
                        maxTempC = maxTemp,
                        minTempC = minTemp,
                        precipitationProbabilityMax = probs?.optNullableInt(i),
                        windSpeedMaxKmh = winds?.optNullableDouble(i),
                        sunrise = sunrises?.optNullableString(i),
                        sunset = sunsets?.optNullableString(i),
                        uvIndexMax = uvs?.optNullableDouble(i),
                        moonrise = moonrises?.optNullableString(i),
                        moonset = moonsets?.optNullableString(i),
                        moonPhase = moonPhases?.optNullableDouble(i)?.let { fraction ->
                            ((fraction % 1.0) + 1.0) % 1.0
                        },
                    ),
                )
            }
        }
    }
}

private fun JSONObject.optNullableDouble(key: String): Double? =
    if (!has(key) || isNull(key)) null else optDouble(key).takeIf { it.isFinite() }

private fun JSONObject.optNullableInt(key: String): Int? =
    if (!has(key) || isNull(key)) null else optInt(key).takeUnless { opt(key) == null }

private fun JSONArray.optNullableDouble(index: Int): Double? =
    if (index >= length() || isNull(index)) null else optDouble(index).takeIf { it.isFinite() }

private fun JSONArray.optNullableInt(index: Int): Int? =
    if (index >= length() || isNull(index)) null else optInt(index).takeUnless { this.opt(index) == null }

private fun JSONArray.optNullableString(index: Int): String? =
    if (index >= length() || isNull(index)) null else optString(index).takeIf { it.isNotEmpty() && it != "null" }

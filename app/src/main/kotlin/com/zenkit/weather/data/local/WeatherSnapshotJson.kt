package com.zenkit.weather.data.local

import com.zenkit.weather.data.WeatherDataException
import com.zenkit.weather.domain.model.AirQualityData
import com.zenkit.weather.domain.model.AirQualityHourlyPoint
import com.zenkit.weather.domain.model.CurrentWeather
import com.zenkit.weather.domain.model.DailyPoint
import com.zenkit.weather.domain.model.HourlyPoint
import com.zenkit.weather.domain.model.MinutelyPoint
import com.zenkit.weather.domain.model.WeatherSnapshot
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * 缓存快照的 JSON 编解码（org.json），与 Open-Meteo 原始响应解耦，便于缓存结构演进。
 * 新增字段（能见度、空气质量、月相、阵风、露点、云量、15 分钟临近预报、空气质量逐小时预报）
 * 均按可选读取，兼容 v1 旧缓存。
 */
object WeatherSnapshotJson {

    fun encode(snapshot: WeatherSnapshot): String {
        val root = JSONObject()
        root.put("timezone", snapshot.timezone)
        root.put("utcOffsetSeconds", snapshot.utcOffsetSeconds)
        root.put("fetchedAtMillis", snapshot.fetchedAtMillis)

        snapshot.current.let { c ->
            root.put(
                "current",
                JSONObject().apply {
                    put("time", c.time)
                    put("temperatureC", c.temperatureC)
                    put("apparentTemperatureC", c.apparentTemperatureC)
                    put("humidityPercent", c.humidityPercent)
                    put("weatherCode", c.weatherCode)
                    put("isDay", c.isDay)
                    put("precipitationMm", c.precipitationMm)
                    put("windSpeedKmh", c.windSpeedKmh)
                    put("windDirectionDegrees", c.windDirectionDegrees)
                    putNullable("pressureHpa", c.pressureHpa)
                    putNullable("visibilityMeters", c.visibilityMeters)
                    putNullable("windGustKmh", c.windGustKmh)
                    putNullable("dewPointC", c.dewPointC)
                    putNullable("cloudCoverPercent", c.cloudCoverPercent)
                },
            )
        }

        root.put(
            "hourly",
            JSONArray().apply {
                snapshot.hourly.forEach { h ->
                    put(
                        JSONObject().apply {
                            put("time", h.time)
                            put("temperatureC", h.temperatureC)
                            put("weatherCode", h.weatherCode)
                            putNullable("precipitationProbability", h.precipitationProbability)
                            put("isDay", h.isDay)
                        },
                    )
                }
            },
        )

        root.put(
            "daily",
            JSONArray().apply {
                snapshot.daily.forEach { d ->
                    put(
                        JSONObject().apply {
                            put("date", d.date)
                            put("weatherCode", d.weatherCode)
                            put("maxTempC", d.maxTempC)
                            put("minTempC", d.minTempC)
                            putNullable("precipitationProbabilityMax", d.precipitationProbabilityMax)
                            putNullable("windSpeedMaxKmh", d.windSpeedMaxKmh)
                            putNullable("sunrise", d.sunrise)
                            putNullable("sunset", d.sunset)
                            putNullable("uvIndexMax", d.uvIndexMax)
                            putNullable("moonrise", d.moonrise)
                            putNullable("moonset", d.moonset)
                            putNullable("moonPhase", d.moonPhase)
                        },
                    )
                }
            },
        )

        snapshot.airQuality?.let { a ->
            root.put(
                "airQuality",
                JSONObject().apply {
                    put("time", a.time)
                    putNullable("pm25", a.pm25)
                    putNullable("pm10", a.pm10)
                    putNullable("ozone", a.ozone)
                    putNullable("no2", a.no2)
                    putNullable("so2", a.so2)
                    putNullable("co", a.co)
                    putNullable("usAqi", a.usAqi)
                    putNullable("europeanAqi", a.europeanAqi)
                    if (a.hourly.isNotEmpty()) {
                        put(
                            "hourly",
                            JSONArray().apply {
                                a.hourly.forEach { h ->
                                    put(
                                        JSONObject().apply {
                                            put("time", h.time)
                                            putNullable("pm25", h.pm25)
                                            putNullable("pm10", h.pm10)
                                            putNullable("ozone", h.ozone)
                                            putNullable("no2", h.no2)
                                            putNullable("so2", h.so2)
                                            putNullable("co", h.co)
                                        },
                                    )
                                }
                            },
                        )
                    }
                },
            )
        }

        if (snapshot.minutely.isNotEmpty()) {
            root.put(
                "minutely",
                JSONArray().apply {
                    snapshot.minutely.forEach { m ->
                        put(
                            JSONObject().apply {
                                put("time", m.time)
                                put("precipitationMm", m.precipitationMm)
                                putNullable("precipitationProbability", m.precipitationProbability)
                            },
                        )
                    }
                },
            )
        }
        return root.toString()
    }

    fun decode(json: String): WeatherSnapshot {
        try {
            val root = JSONObject(json)
            val currentJson = root.getJSONObject("current")
            val current = CurrentWeather(
                time = currentJson.getString("time"),
                temperatureC = currentJson.getDouble("temperatureC"),
                apparentTemperatureC = currentJson.getDouble("apparentTemperatureC"),
                humidityPercent = currentJson.getInt("humidityPercent"),
                weatherCode = currentJson.getInt("weatherCode"),
                isDay = currentJson.getBoolean("isDay"),
                precipitationMm = currentJson.getDouble("precipitationMm"),
                windSpeedKmh = currentJson.getDouble("windSpeedKmh"),
                windDirectionDegrees = currentJson.getInt("windDirectionDegrees"),
                pressureHpa = currentJson.optNullableDouble("pressureHpa"),
                visibilityMeters = currentJson.optNullableDouble("visibilityMeters"),
                windGustKmh = currentJson.optNullableDouble("windGustKmh"),
                dewPointC = currentJson.optNullableDouble("dewPointC"),
                cloudCoverPercent = currentJson.optNullableInt("cloudCoverPercent"),
            )
            val hourly = root.getJSONArray("hourly").let { arr ->
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    HourlyPoint(
                        time = o.getString("time"),
                        temperatureC = o.getDouble("temperatureC"),
                        weatherCode = o.getInt("weatherCode"),
                        precipitationProbability = o.optNullableInt("precipitationProbability"),
                        isDay = o.getBoolean("isDay"),
                    )
                }
            }
            val daily = root.getJSONArray("daily").let { arr ->
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    DailyPoint(
                        date = o.getString("date"),
                        weatherCode = o.getInt("weatherCode"),
                        maxTempC = o.getDouble("maxTempC"),
                        minTempC = o.getDouble("minTempC"),
                        precipitationProbabilityMax = o.optNullableInt("precipitationProbabilityMax"),
                        windSpeedMaxKmh = o.optNullableDouble("windSpeedMaxKmh"),
                        sunrise = o.optNullableString("sunrise"),
                        sunset = o.optNullableString("sunset"),
                        uvIndexMax = o.optNullableDouble("uvIndexMax"),
                        moonrise = o.optNullableString("moonrise"),
                        moonset = o.optNullableString("moonset"),
                        moonPhase = o.optNullableDouble("moonPhase")?.let { fraction ->
                            ((fraction % 1.0) + 1.0) % 1.0
                        },
                    )
                }
            }
            val airQuality = root.optJSONObject("airQuality")?.let { a ->
                AirQualityData(
                    time = a.optString("time", ""),
                    pm25 = a.optNullableDouble("pm25"),
                    pm10 = a.optNullableDouble("pm10"),
                    ozone = a.optNullableDouble("ozone"),
                    no2 = a.optNullableDouble("no2"),
                    so2 = a.optNullableDouble("so2"),
                    co = a.optNullableDouble("co"),
                    usAqi = a.optNullableInt("usAqi"),
                    europeanAqi = a.optNullableInt("europeanAqi"),
                    hourly = a.optJSONArray("hourly")?.let { arr ->
                        (0 until arr.length()).map { i ->
                            val o = arr.getJSONObject(i)
                            AirQualityHourlyPoint(
                                time = o.getString("time"),
                                pm25 = o.optNullableDouble("pm25"),
                                pm10 = o.optNullableDouble("pm10"),
                                ozone = o.optNullableDouble("ozone"),
                                no2 = o.optNullableDouble("no2"),
                                so2 = o.optNullableDouble("so2"),
                                co = o.optNullableDouble("co"),
                            )
                        }
                    }.orEmpty(),
                )
            }
            val minutely = root.optJSONArray("minutely")?.let { arr ->
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    MinutelyPoint(
                        time = o.getString("time"),
                        precipitationMm = o.getDouble("precipitationMm"),
                        precipitationProbability = o.optNullableInt("precipitationProbability"),
                    )
                }
            }.orEmpty()
            return WeatherSnapshot(
                timezone = root.getString("timezone"),
                utcOffsetSeconds = root.getInt("utcOffsetSeconds"),
                current = current,
                hourly = hourly,
                daily = daily,
                fetchedAtMillis = root.getLong("fetchedAtMillis"),
                airQuality = airQuality,
                minutely = minutely,
            )
        } catch (e: JSONException) {
            throw WeatherDataException("缓存数据损坏：${e.message}", e)
        }
    }
}

private fun JSONObject.putNullable(key: String, value: Any?) {
    if (value == null) put(key, JSONObject.NULL) else put(key, value)
}

private fun JSONObject.optNullableDouble(key: String): Double? =
    if (!has(key) || isNull(key)) null else optDouble(key).takeIf { it.isFinite() }

private fun JSONObject.optNullableInt(key: String): Int? =
    if (!has(key) || isNull(key)) null else optInt(key)

private fun JSONObject.optNullableString(key: String): String? =
    if (!has(key) || isNull(key)) null else optString(key)

package com.zenkit.weather.data.remote

import com.zenkit.weather.data.WeatherDataException
import com.zenkit.weather.domain.model.AirQualityData
import com.zenkit.weather.domain.model.AirQualityHourlyPoint
import java.util.Locale

/**
 * 空气质量数据源抽象（Open-Meteo Air Quality API）。
 */
interface AirQualityApi {
    suspend fun fetchAirQuality(latitude: Double, longitude: Double): AirQualityData
}

/**
 * Open-Meteo 免费空气质量接口（无需 API key），2026-12 实测：
 * GET https://air-quality-api.open-meteo.com/v1/air-quality
 *   ?latitude=..&longitude=..&current=pm10,pm2_5,carbon_monoxide,nitrogen_dioxide,
 *    sulphur_dioxide,ozone,us_aqi,european_aqi&hourly=pm10,pm2_5,carbon_monoxide,
 *    nitrogen_dioxide,sulphur_dioxide,ozone&forecast_days=3&timezone=auto
 * hourly 块返回 72 个逐小时时次（不提供 us_aqi / european_aqi 日聚合），
 * 供本地按中国 AQI 计算未来 24 小时与明日峰值。
 */
class OpenMeteoAirQualityApi(
    private val http: HttpTransport,
) : AirQualityApi {

    override suspend fun fetchAirQuality(latitude: Double, longitude: Double): AirQualityData {
        val body = http.get(buildUrl(latitude, longitude))
        return OpenMeteoAirQualityParser.parse(body)
    }

    companion object {
        const val BASE_URL = "https://air-quality-api.open-meteo.com/v1/air-quality"
        const val CURRENT_FIELDS =
            "pm10,pm2_5,carbon_monoxide,nitrogen_dioxide,sulphur_dioxide,ozone,us_aqi,european_aqi"
        const val HOURLY_FIELDS = "pm10,pm2_5,carbon_monoxide,nitrogen_dioxide,sulphur_dioxide,ozone"
        const val FORECAST_DAYS = 3

        fun buildUrl(latitude: Double, longitude: Double): String {
            val lat = String.format(Locale.US, "%.4f", latitude)
            val lon = String.format(Locale.US, "%.4f", longitude)
            return "$BASE_URL?latitude=$lat&longitude=$lon&current=$CURRENT_FIELDS" +
                "&hourly=$HOURLY_FIELDS&forecast_days=$FORECAST_DAYS&timezone=auto"
        }
    }
}

/**
 * 空气质量响应解析（纯 Kotlin + org.json，可 JVM 单测）。
 */
object OpenMeteoAirQualityParser {

    fun parse(json: String): AirQualityData {
        try {
            val root = org.json.JSONObject(json)
            if (root.optBoolean("error", false)) {
                throw WeatherDataException(root.optString("reason", "空气质量接口返回错误"))
            }
            val current = root.optJSONObject("current")
                ?: throw WeatherDataException("空气质量缺少 current 字段")
            return AirQualityData(
                time = current.optString("time", ""),
                pm25 = current.optNullableDouble("pm2_5"),
                pm10 = current.optNullableDouble("pm10"),
                ozone = current.optNullableDouble("ozone"),
                no2 = current.optNullableDouble("nitrogen_dioxide"),
                so2 = current.optNullableDouble("sulphur_dioxide"),
                co = current.optNullableDouble("carbon_monoxide"),
                usAqi = current.optNullableInt("us_aqi"),
                europeanAqi = current.optNullableInt("european_aqi"),
                hourly = root.optJSONObject("hourly")?.let { parseHourly(it) }.orEmpty(),
            )
        } catch (e: org.json.JSONException) {
            throw WeatherDataException("空气质量数据格式异常：${e.message}", e)
        }
    }

    private fun parseHourly(o: org.json.JSONObject): List<AirQualityHourlyPoint> {
        val times = o.optJSONArray("time") ?: return emptyList()
        val pm25 = o.optJSONArray("pm2_5")
        val pm10 = o.optJSONArray("pm10")
        val ozone = o.optJSONArray("ozone")
        val no2 = o.optJSONArray("nitrogen_dioxide")
        val so2 = o.optJSONArray("sulphur_dioxide")
        val co = o.optJSONArray("carbon_monoxide")
        return buildList {
            for (i in 0 until times.length()) {
                val time = times.optNullableString(i) ?: continue
                val point = AirQualityHourlyPoint(
                    time = time,
                    pm25 = pm25?.optNullableDouble(i),
                    pm10 = pm10?.optNullableDouble(i),
                    ozone = ozone?.optNullableDouble(i),
                    no2 = no2?.optNullableDouble(i),
                    so2 = so2?.optNullableDouble(i),
                    co = co?.optNullableDouble(i),
                )
                if (point.pm25 == null && point.pm10 == null && point.ozone == null &&
                    point.no2 == null && point.so2 == null && point.co == null
                ) {
                    continue
                }
                add(point)
            }
        }
    }
}

private fun org.json.JSONObject.optNullableDouble(key: String): Double? =
    if (!has(key) || isNull(key)) null else optDouble(key).takeIf { it.isFinite() }

private fun org.json.JSONObject.optNullableInt(key: String): Int? =
    if (!has(key) || isNull(key)) null else optInt(key)

private fun org.json.JSONArray.optNullableDouble(index: Int): Double? =
    if (isNull(index)) null else optDouble(index).takeIf { it.isFinite() }

private fun org.json.JSONArray.optNullableString(index: Int): String? =
    if (isNull(index)) null else optString(index).takeIf { it.isNotBlank() }

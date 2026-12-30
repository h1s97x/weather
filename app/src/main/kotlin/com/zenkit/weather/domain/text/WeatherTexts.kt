package com.zenkit.weather.domain.text

import androidx.annotation.StringRes
import com.zenkit.weather.R
import java.util.Locale

/**
 * 领域层生成的文案（天气状况、空气质量等级与建议、时间标签、风力、错误提示等）对应的字符串资源。
 *
 * [zh] 是简体中文兜底文案，供纯 JVM 单测与拿不到 Context 的调用方使用；
 * Android 端由 `AndroidWeatherTexts` 按当前语言读取资源。
 * 枚举名去掉下划线后必须与资源名一致，由 `WeatherTextKeyTest` 校验。
 */
enum class WeatherTextKey(@StringRes val resId: Int, val zh: String) {
    LABEL_NOW(R.string.label_now, "现在"),
    LABEL_TODAY(R.string.label_today, "今天"),
    LABEL_YESTERDAY(R.string.label_yesterday, "昨天"),
    UV_LEVEL_LOW(R.string.uv_level_low, "低"),
    UV_LEVEL_MODERATE(R.string.uv_level_moderate, "中等"),
    UV_LEVEL_HIGH(R.string.uv_level_high, "高"),
    UV_LEVEL_VERY_HIGH(R.string.uv_level_very_high, "很高"),
    UV_LEVEL_EXTREME(R.string.uv_level_extreme, "极高"),
    WEATHER_CODE_CLEAR(R.string.weather_code_clear, "晴"),
    WEATHER_CODE_PARTLY_CLOUDY(R.string.weather_code_partly_cloudy, "晴间多云"),
    WEATHER_CODE_CLOUDY(R.string.weather_code_cloudy, "多云"),
    WEATHER_CODE_OVERCAST(R.string.weather_code_overcast, "阴"),
    WEATHER_CODE_FOG(R.string.weather_code_fog, "雾"),
    WEATHER_CODE_RIME_FOG(R.string.weather_code_rime_fog, "雾凇"),
    WEATHER_CODE_LIGHT_DRIZZLE(R.string.weather_code_light_drizzle, "小毛毛雨"),
    WEATHER_CODE_DRIZZLE(R.string.weather_code_drizzle, "毛毛雨"),
    WEATHER_CODE_DENSE_DRIZZLE(R.string.weather_code_dense_drizzle, "大毛毛雨"),
    WEATHER_CODE_FREEZING_DRIZZLE(R.string.weather_code_freezing_drizzle, "冻毛毛雨"),
    WEATHER_CODE_HEAVY_FREEZING_DRIZZLE(R.string.weather_code_heavy_freezing_drizzle, "强冻毛毛雨"),
    WEATHER_CODE_LIGHT_RAIN(R.string.weather_code_light_rain, "小雨"),
    WEATHER_CODE_MODERATE_RAIN(R.string.weather_code_moderate_rain, "中雨"),
    WEATHER_CODE_HEAVY_RAIN(R.string.weather_code_heavy_rain, "大雨"),
    WEATHER_CODE_FREEZING_RAIN(R.string.weather_code_freezing_rain, "冻雨"),
    WEATHER_CODE_HEAVY_FREEZING_RAIN(R.string.weather_code_heavy_freezing_rain, "强冻雨"),
    WEATHER_CODE_LIGHT_SNOW(R.string.weather_code_light_snow, "小雪"),
    WEATHER_CODE_MODERATE_SNOW(R.string.weather_code_moderate_snow, "中雪"),
    WEATHER_CODE_HEAVY_SNOW(R.string.weather_code_heavy_snow, "大雪"),
    WEATHER_CODE_SNOW_GRAINS(R.string.weather_code_snow_grains, "米雪"),
    WEATHER_CODE_RAIN_SHOWERS(R.string.weather_code_rain_showers, "阵雨"),
    WEATHER_CODE_HEAVY_RAIN_SHOWERS(R.string.weather_code_heavy_rain_showers, "强阵雨"),
    WEATHER_CODE_VIOLENT_RAIN_SHOWERS(R.string.weather_code_violent_rain_showers, "暴雨"),
    WEATHER_CODE_SNOW_SHOWERS(R.string.weather_code_snow_showers, "阵雪"),
    WEATHER_CODE_HEAVY_SNOW_SHOWERS(R.string.weather_code_heavy_snow_showers, "强阵雪"),
    WEATHER_CODE_THUNDERSTORM(R.string.weather_code_thunderstorm, "雷阵雨"),
    WEATHER_CODE_THUNDERSTORM_HAIL(R.string.weather_code_thunderstorm_hail, "雷阵雨伴冰雹"),
    WEATHER_CODE_SEVERE_THUNDERSTORM_HAIL(R.string.weather_code_severe_thunderstorm_hail, "强雷阵雨伴冰雹"),
    WEATHER_CODE_UNKNOWN(R.string.weather_code_unknown, "未知"),
    AQI_LEVEL_1(R.string.aqi_level_1, "优"),
    AQI_LEVEL_2(R.string.aqi_level_2, "良"),
    AQI_LEVEL_3(R.string.aqi_level_3, "轻度污染"),
    AQI_LEVEL_4(R.string.aqi_level_4, "中度污染"),
    AQI_LEVEL_5(R.string.aqi_level_5, "重度污染"),
    AQI_LEVEL_6(R.string.aqi_level_6, "严重污染"),
    AQI_ADVICE_1(R.string.aqi_advice_1, "空气质量令人满意，各类人群可正常户外活动。"),
    AQI_ADVICE_2(R.string.aqi_advice_2, "空气质量可接受，极少数敏感人群应减少户外活动。"),
    AQI_ADVICE_3(R.string.aqi_advice_3, "易感人群症状有轻度加剧，健康人群出现刺激症状。儿童、老年人及心脏病、呼吸系统疾病患者应减少长时间、高强度的户外锻炼。"),
    AQI_ADVICE_4(R.string.aqi_advice_4, "进一步加剧易感人群症状，可能对健康人群心脏、呼吸系统有影响。儿童、老年人及心脏病、呼吸系统疾病患者避免长时间、高强度的户外锻炼，一般人群适量减少户外运动。"),
    AQI_ADVICE_5(R.string.aqi_advice_5, "心脏病和肺病患者症状显著加剧，运动耐受力降低，健康人群普遍出现症状。儿童、老年人和心脏病、肺病患者应停留在室内，停止户外运动，一般人群减少户外运动。"),
    AQI_ADVICE_6(R.string.aqi_advice_6, "健康人群运动耐受力降低，有明显强烈症状，提前出现某些疾病。儿童、老年人和病人应当留在室内，避免体力消耗，一般人群应避免户外活动。"),
    CITY_CARD_AIR_PATTERN(R.string.city_card_air_pattern, "空气%1\$s %2\$d"),
    TIME_TOMORROW(R.string.time_tomorrow, "明天"),
    WEEKDAY_1(R.string.weekday_1, "周一"),
    WEEKDAY_2(R.string.weekday_2, "周二"),
    WEEKDAY_3(R.string.weekday_3, "周三"),
    WEEKDAY_4(R.string.weekday_4, "周四"),
    WEEKDAY_5(R.string.weekday_5, "周五"),
    WEEKDAY_6(R.string.weekday_6, "周六"),
    WEEKDAY_7(R.string.weekday_7, "周日"),
    TIME_HOUR_PATTERN(R.string.time_hour_pattern, "%1\$d时"),
    WIND_DIR_1(R.string.wind_dir_1, "北风"),
    WIND_DIR_2(R.string.wind_dir_2, "东北风"),
    WIND_DIR_3(R.string.wind_dir_3, "东风"),
    WIND_DIR_4(R.string.wind_dir_4, "东南风"),
    WIND_DIR_5(R.string.wind_dir_5, "南风"),
    WIND_DIR_6(R.string.wind_dir_6, "西南风"),
    WIND_DIR_7(R.string.wind_dir_7, "西风"),
    WIND_DIR_8(R.string.wind_dir_8, "西北风"),
    WIND_BEAUFORT_PATTERN(R.string.wind_beaufort_pattern, "%1\$d级"),
    DAY_LENGTH_PATTERN(R.string.day_length_pattern, "%1\$d小时%2\$d分"),
    ERROR_HTTP_STATUS(R.string.error_http_status, "天气服务暂时不可用（HTTP %1\$d），请稍后重试"),
    ERROR_DATA(R.string.error_data, "天气数据异常，请稍后重试"),
    ERROR_NETWORK_UNREACHABLE(R.string.error_network_unreachable, "网络连接失败，请检查网络设置后重试"),
    ERROR_TIMEOUT(R.string.error_timeout, "网络请求超时，请稍后重试"),
    ERROR_REQUEST_FAILED(R.string.error_request_failed, "网络请求失败，请检查网络后重试"),
    ERROR_UNKNOWN_PATTERN(R.string.error_unknown_pattern, "获取天气失败：%1\$s"),
    ERROR_UNKNOWN_REASON(R.string.error_unknown_reason, "未知错误"),
    LOCATION_PERMISSION_MISSING(R.string.location_permission_missing, "未授予定位权限"),
    LOCATION_UNSUPPORTED(R.string.location_unsupported, "设备不支持定位"),
    LOCATION_SERVICE_DISABLED(R.string.location_service_disabled, "系统定位服务未开启，请在系统设置中打开位置信息"),
    LOCATION_UNAVAILABLE(R.string.location_unavailable, "暂时无法获取当前位置，请稍后重试"),
    LOCATION_PERMISSION_MESSAGE(R.string.location_permission_message, "未授予定位权限，无法获取当前位置"),
    LOCATION_SUCCESS_PATTERN(R.string.location_success_pattern, "已定位：%1\$s"),
    LOCATION_FAILED_PATTERN(R.string.location_failed_pattern, "定位失败：%1\$s"),
    CURRENT_LOCATION_NAME(R.string.current_location_name, "当前位置"),
    CURRENT_LOCATION_NEAR_PATTERN(R.string.current_location_near_pattern, "靠近%1\$s"),
    NOTIFICATION_TITLE_PATTERN(R.string.notification_title_pattern, "%1\$s %2\$s %3\$s"),
    NOTIFICATION_TEXT_PATTERN(R.string.notification_text_pattern, "最高 %1\$s · 最低 %2\$s · 体感 %3\$s"),
    FEELS_LIKE_PATTERN(R.string.feels_like_pattern, "体感 %1\$s"),
    WIDGET_RANGE_PATTERN(R.string.widget_range_pattern, "最高 %1\$s / 最低 %2\$s"),
}

/**
 * 文案提供者：领域函数通过它取文案，避免在领域层硬编码中文。
 */
fun interface WeatherTexts {
    fun text(key: WeatherTextKey, vararg args: Any): String
}

/** 默认实现：直接使用 [WeatherTextKey.zh]，等价于原先的中文硬编码。 */
object DefaultWeatherTexts : WeatherTexts {
    override fun text(key: WeatherTextKey, vararg args: Any): String =
        if (args.isEmpty()) key.zh else String.format(Locale.CHINA, key.zh, *args)
}

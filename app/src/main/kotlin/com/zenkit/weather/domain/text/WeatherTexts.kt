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

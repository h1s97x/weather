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

package com.zenkit.weather.text

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.zenkit.weather.domain.text.WeatherTextKey
import com.zenkit.weather.domain.text.WeatherTexts

/**
 * 按当前语言读取领域层文案；[Context] 决定语言（系统语言或应用内语言）。
 */
class AndroidWeatherTexts(private val context: Context) : WeatherTexts {
    override fun text(key: WeatherTextKey, vararg args: Any): String =
        if (args.isEmpty()) context.getString(key.resId) else context.getString(key.resId, *args)
}

/** Compose 侧按当前 Context（语言）解析领域层文案。 */
@Composable
fun rememberWeatherTexts(): WeatherTexts {
    val context = LocalContext.current
    return remember(context) { AndroidWeatherTexts(context) }
}

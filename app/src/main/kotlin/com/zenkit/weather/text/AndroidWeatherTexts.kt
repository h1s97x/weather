package com.zenkit.weather.text

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.zenkit.weather.domain.text.DefaultWeatherTexts
import com.zenkit.weather.domain.text.WeatherTextKey
import com.zenkit.weather.domain.text.WeatherTexts

/**
 * 按当前语言读取领域层文案；[Context] 决定语言（系统语言或应用内语言）。
 */
class AndroidWeatherTexts(private val context: Context) : WeatherTexts {
    override fun text(key: WeatherTextKey, vararg args: Any): String =
        if (args.isEmpty()) context.getString(key.resId) else context.getString(key.resId, *args)
}

/** Compose 侧的文案提供者；未提供时回退到简体中文。 */
val LocalWeatherTexts = staticCompositionLocalOf<WeatherTexts> { DefaultWeatherTexts }

/** 在页面根部提供按当前 Context 解析的领域层文案。 */
@Composable
fun ProvideWeatherTexts(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val texts = remember(context) { AndroidWeatherTexts(context) }
    CompositionLocalProvider(LocalWeatherTexts provides texts, content = content)
}

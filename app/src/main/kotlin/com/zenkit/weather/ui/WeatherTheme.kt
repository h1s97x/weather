package com.zenkit.weather.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * 天气模块统一视觉令牌：主页天空玻璃卡片、子页面卡片、文字层级与控件颜色都由这里派生，
 * 浅色 / 深色模式只切换这一处。
 */
@Immutable
data class WeatherColors(
    val isDark: Boolean,
    val pageBackground: Color,
    /** 主页卡片：略带透明，透出天空渐变。 */
    val card: Color,
    /** 子页面 / 列表卡片：更实、对比度更高。 */
    val cardElevated: Color,
    val cardText: Color,
    val cardMuted: Color,
    val innerTile: Color,
    val accent: Color,
    val onAccent: Color,
    val divider: Color,
    /** 主页玻璃卡片描边。 */
    val cardBorder: Color,
    /** 子页面实体卡片描边。 */
    val cardBorderElevated: Color,
    val cardShadow: Color,
    val track: Color,
    val chip: Color,
    val bannerContainer: Color,
    val bannerText: Color,
    val errorText: Color,
    val successText: Color,
    val rainHint: Color,
    val chartHigh: Color,
    val chartLow: Color,
)

object WeatherRadii {
    val Card = RoundedCornerShape(24.dp)
    val Tile = RoundedCornerShape(16.dp)
    val Small = RoundedCornerShape(12.dp)
}

private val LightWeatherColors = WeatherColors(
    isDark = false,
    pageBackground = Color(0xFFE9EBEF),
    card = Color(0xF2FFFFFF),
    cardElevated = Color(0xFFFFFFFF),
    cardText = Color(0xFF1B2430),
    cardMuted = Color(0xFF5E6673),
    innerTile = Color(0xFFF1F4F8),
    accent = Color(0xFFFE8B28),
    onAccent = Color(0xFF1D1D1D),
    divider = Color(0x121B2430),
    cardBorder = Color(0x99FFFFFF),
    cardBorderElevated = Color(0x0F1B2430),
    cardShadow = Color(0x3320457A),
    track = Color(0x1A1B2430),
    chip = Color(0x0F1B2430),
    bannerContainer = Color(0xFFFFF3E0),
    bannerText = Color(0xFF8A4B00),
    errorText = Color(0xFFD84315),
    successText = Color(0xFF2E7D32),
    rainHint = Color(0xFF2F7FE0),
    chartHigh = Color(0xFFF08A3C),
    chartLow = Color(0xFF4A90E2),
)

private val DarkWeatherColors = WeatherColors(
    isDark = true,
    pageBackground = Color(0xFF111418),
    card = Color(0xE6232832),
    cardElevated = Color(0xFF232832),
    cardText = Color(0xFFF3F5F8),
    cardMuted = Color(0xFF9AA3B0),
    innerTile = Color(0xFF2C323D),
    accent = Color(0xFFFF9A45),
    onAccent = Color(0xFF1D1D1D),
    divider = Color(0x14FFFFFF),
    cardBorder = Color(0x1FFFFFFF),
    cardBorderElevated = Color(0x1AFFFFFF),
    cardShadow = Color(0x66000000),
    track = Color(0x1FFFFFFF),
    chip = Color(0x14FFFFFF),
    bannerContainer = Color(0xFF3A2D1A),
    bannerText = Color(0xFFFFD7A8),
    errorText = Color(0xFFFF8A65),
    successText = Color(0xFF81C784),
    rainHint = Color(0xFF7FB8FF),
    chartHigh = Color(0xFFFFA45C),
    chartLow = Color(0xFF6FB1FF),
)

private val LocalWeatherColors = staticCompositionLocalOf { LightWeatherColors }

fun weatherColors(dark: Boolean): WeatherColors = if (dark) DarkWeatherColors else LightWeatherColors

@Composable
fun ProvideWeatherTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalWeatherColors provides weatherColors(darkTheme), content = content)
}

object WeatherTheme {
    val colors: WeatherColors
        @Composable
        @ReadOnlyComposable
        get() = LocalWeatherColors.current
}

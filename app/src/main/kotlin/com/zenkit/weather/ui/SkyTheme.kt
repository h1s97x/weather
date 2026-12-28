package com.zenkit.weather.ui

import androidx.compose.ui.graphics.Color
import com.zenkit.weather.domain.mapping.WeatherCodeMapper
import com.zenkit.weather.domain.mapping.WeatherIcon

/**
 * 首页天空背景氛围：随天气现象与昼夜切换渐变。
 */
enum class SkyMood {
    CLEAR_DAY,
    CLEAR_NIGHT,
    PARTLY_CLOUDY_DAY,
    PARTLY_CLOUDY_NIGHT,
    CLOUDY_DAY,
    CLOUDY_NIGHT,
    RAIN,
    SNOW,
    THUNDER,
    FOG,
}

data class SkyPalette(
    val top: Color,
    val mid: Color,
    val bottom: Color,
    /** 天空区域的文字颜色（白色）。 */
    val onSky: Color,
    val onSkyMuted: Color,
    /** 页面底部（渐变末端）文字颜色。 */
    val footerText: Color,
)

object SkyThemes {

    fun paletteFor(weatherCode: Int, isDay: Boolean): SkyPalette =
        paletteFor(moodFor(weatherCode, isDay))

    fun moodFor(weatherCode: Int, isDay: Boolean): SkyMood = when (WeatherCodeMapper.describe(weatherCode).icon) {
        WeatherIcon.CLEAR -> if (isDay) SkyMood.CLEAR_DAY else SkyMood.CLEAR_NIGHT
        WeatherIcon.PARTLY_CLOUDY -> if (isDay) SkyMood.PARTLY_CLOUDY_DAY else SkyMood.PARTLY_CLOUDY_NIGHT
        WeatherIcon.OVERCAST -> if (isDay) SkyMood.CLOUDY_DAY else SkyMood.CLOUDY_NIGHT
        WeatherIcon.DRIZZLE, WeatherIcon.RAIN, WeatherIcon.SHOWERS, WeatherIcon.SLEET -> SkyMood.RAIN
        WeatherIcon.SNOW -> SkyMood.SNOW
        WeatherIcon.THUNDERSTORM -> SkyMood.THUNDER
        WeatherIcon.FOG -> SkyMood.FOG
        WeatherIcon.UNKNOWN -> if (isDay) SkyMood.CLEAR_DAY else SkyMood.CLEAR_NIGHT
    }

    fun paletteFor(mood: SkyMood): SkyPalette {
        val onSky = Color.White
        val onSkyMuted = Color.White.copy(alpha = 0.82f)
        return when (mood) {
            SkyMood.CLEAR_DAY -> SkyPalette(
                top = Color(0xFF2F7FE0), mid = Color(0xFF5FA5F0), bottom = Color(0xFFD6E8FB),
                onSky = onSky, onSkyMuted = onSkyMuted, footerText = Color(0xFF3E4C63),
            )
            SkyMood.CLEAR_NIGHT -> SkyPalette(
                top = Color(0xFF0E1B3A), mid = Color(0xFF1C315E), bottom = Color(0xFF4A6390),
                onSky = onSky, onSkyMuted = onSkyMuted, footerText = Color.White.copy(alpha = 0.72f),
            )
            SkyMood.PARTLY_CLOUDY_DAY -> SkyPalette(
                top = Color(0xFF3D86D8), mid = Color(0xFF7FB0E8), bottom = Color(0xFFD8E6F5),
                onSky = onSky, onSkyMuted = onSkyMuted, footerText = Color(0xFF3E4C63),
            )
            SkyMood.PARTLY_CLOUDY_NIGHT -> SkyPalette(
                top = Color(0xFF1B2A4A), mid = Color(0xFF33486F), bottom = Color(0xFF6B80A3),
                onSky = onSky, onSkyMuted = onSkyMuted, footerText = Color.White.copy(alpha = 0.72f),
            )
            SkyMood.CLOUDY_DAY -> SkyPalette(
                top = Color(0xFF6E8AA8), mid = Color(0xFF9AB1C7), bottom = Color(0xFFDAE2EA),
                onSky = onSky, onSkyMuted = onSkyMuted, footerText = Color(0xFF3E4C63),
            )
            SkyMood.CLOUDY_NIGHT -> SkyPalette(
                top = Color(0xFF243044), mid = Color(0xFF3C4C66), bottom = Color(0xFF6F7E95),
                onSky = onSky, onSkyMuted = onSkyMuted, footerText = Color.White.copy(alpha = 0.72f),
            )
            SkyMood.RAIN -> SkyPalette(
                top = Color(0xFF42587A), mid = Color(0xFF6A82A0), bottom = Color(0xFFC4D0DD),
                onSky = onSky, onSkyMuted = onSkyMuted, footerText = Color(0xFF3E4C63),
            )
            SkyMood.SNOW -> SkyPalette(
                top = Color(0xFF7B97B8), mid = Color(0xFFAFC4DA), bottom = Color(0xFFE6EEF5),
                onSky = onSky, onSkyMuted = onSkyMuted, footerText = Color(0xFF3E4C63),
            )
            SkyMood.THUNDER -> SkyPalette(
                top = Color(0xFF333C52), mid = Color(0xFF53607A), bottom = Color(0xFF9DA7B8),
                onSky = onSky, onSkyMuted = onSkyMuted, footerText = Color(0xFF2F394B),
            )
            SkyMood.FOG -> SkyPalette(
                top = Color(0xFF7C8B98), mid = Color(0xFFA6B3BA), bottom = Color(0xFFDCE2E5),
                onSky = onSky, onSkyMuted = onSkyMuted, footerText = Color(0xFF3E4C63),
            )
        }
    }
}

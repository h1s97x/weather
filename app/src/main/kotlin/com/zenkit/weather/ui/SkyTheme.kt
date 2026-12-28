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
    /** 顶部柔光色（已带透明度）。 */
    val glow: Color = Color.Transparent,
    /** 是否为深色模式色板。 */
    val dark: Boolean = false,
)

object SkyThemes {

    fun paletteFor(weatherCode: Int, isDay: Boolean, dark: Boolean = false): SkyPalette =
        paletteFor(moodFor(weatherCode, isDay), dark)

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

    fun paletteFor(mood: SkyMood, dark: Boolean = false): SkyPalette =
        if (dark) darkPaletteFor(mood) else lightPaletteFor(mood)

    private fun lightPaletteFor(mood: SkyMood): SkyPalette {
        val onSky = Color.White
        val onSkyMuted = Color.White.copy(alpha = 0.82f)
        val lightFooter = Color(0xFF3E4C63)
        val darkFooter = Color.White.copy(alpha = 0.72f)
        return when (mood) {
            SkyMood.CLEAR_DAY -> SkyPalette(
                top = Color(0xFF2F7FE0), mid = Color(0xFF5FA5F0), bottom = Color(0xFFD6E8FB),
                onSky = onSky, onSkyMuted = onSkyMuted, footerText = lightFooter,
                glow = Color(0x66FFE29A),
            )
            SkyMood.CLEAR_NIGHT -> SkyPalette(
                top = Color(0xFF0E1B3A), mid = Color(0xFF1C315E), bottom = Color(0xFF4A6390),
                onSky = onSky, onSkyMuted = onSkyMuted, footerText = darkFooter,
                glow = Color(0x338FA8FF),
            )
            SkyMood.PARTLY_CLOUDY_DAY -> SkyPalette(
                top = Color(0xFF3D86D8), mid = Color(0xFF7FB0E8), bottom = Color(0xFFD8E6F5),
                onSky = onSky, onSkyMuted = onSkyMuted, footerText = lightFooter,
                glow = Color(0x55FFF1C9),
            )
            SkyMood.PARTLY_CLOUDY_NIGHT -> SkyPalette(
                top = Color(0xFF1B2A4A), mid = Color(0xFF33486F), bottom = Color(0xFF6B80A3),
                onSky = onSky, onSkyMuted = onSkyMuted, footerText = darkFooter,
                glow = Color(0x2E9FB6EF),
            )
            SkyMood.CLOUDY_DAY -> SkyPalette(
                top = Color(0xFF6E8AA8), mid = Color(0xFF9AB1C7), bottom = Color(0xFFDAE2EA),
                onSky = onSky, onSkyMuted = onSkyMuted, footerText = lightFooter,
                glow = Color(0x40FFFFFF),
            )
            SkyMood.CLOUDY_NIGHT -> SkyPalette(
                top = Color(0xFF243044), mid = Color(0xFF3C4C66), bottom = Color(0xFF6F7E95),
                onSky = onSky, onSkyMuted = onSkyMuted, footerText = darkFooter,
                glow = Color(0x2A9FB2D0),
            )
            SkyMood.RAIN -> SkyPalette(
                top = Color(0xFF42587A), mid = Color(0xFF6A82A0), bottom = Color(0xFFC4D0DD),
                onSky = onSky, onSkyMuted = onSkyMuted, footerText = lightFooter,
                glow = Color(0x33BFD4F2),
            )
            SkyMood.SNOW -> SkyPalette(
                top = Color(0xFF7B97B8), mid = Color(0xFFAFC4DA), bottom = Color(0xFFE6EEF5),
                onSky = onSky, onSkyMuted = onSkyMuted, footerText = lightFooter,
                glow = Color(0x4DFFFFFF),
            )
            SkyMood.THUNDER -> SkyPalette(
                top = Color(0xFF333C52), mid = Color(0xFF53607A), bottom = Color(0xFF9DA7B8),
                onSky = onSky, onSkyMuted = onSkyMuted, footerText = Color(0xFF2F394B),
                glow = Color(0x2EC7D2F0),
            )
            SkyMood.FOG -> SkyPalette(
                top = Color(0xFF7C8B98), mid = Color(0xFFA6B3BA), bottom = Color(0xFFDCE2E5),
                onSky = onSky, onSkyMuted = onSkyMuted, footerText = lightFooter,
                glow = Color(0x3DFFFFFF),
            )
        }
    }

    private fun darkPaletteFor(mood: SkyMood): SkyPalette {
        val onSky = Color.White
        val onSkyMuted = Color.White.copy(alpha = 0.76f)
        val footer = Color.White.copy(alpha = 0.62f)
        return when (mood) {
            SkyMood.CLEAR_DAY -> SkyPalette(
                top = Color(0xFF081A38), mid = Color(0xFF123163), bottom = Color(0xFF1B4078),
                onSky = onSky, onSkyMuted = onSkyMuted, footerText = footer,
                glow = Color(0x40FFD98A), dark = true,
            )
            SkyMood.CLEAR_NIGHT -> SkyPalette(
                top = Color(0xFF060C1C), mid = Color(0xFF0D1A36), bottom = Color(0xFF172C50),
                onSky = onSky, onSkyMuted = onSkyMuted, footerText = footer,
                glow = Color(0x3893AEFF), dark = true,
            )
            SkyMood.PARTLY_CLOUDY_DAY -> SkyPalette(
                top = Color(0xFF0D2142), mid = Color(0xFF193964), bottom = Color(0xFF254C7E),
                onSky = onSky, onSkyMuted = onSkyMuted, footerText = footer,
                glow = Color(0x38FFE0A6), dark = true,
            )
            SkyMood.PARTLY_CLOUDY_NIGHT -> SkyPalette(
                top = Color(0xFF0A1628), mid = Color(0xFF162A4A), bottom = Color(0xFF233C60),
                onSky = onSky, onSkyMuted = onSkyMuted, footerText = footer,
                glow = Color(0x2E9FB6EF), dark = true,
            )
            SkyMood.CLOUDY_DAY -> SkyPalette(
                top = Color(0xFF17222F), mid = Color(0xFF263646), bottom = Color(0xFF36485B),
                onSky = onSky, onSkyMuted = onSkyMuted, footerText = footer,
                glow = Color(0x2EFFFFFF), dark = true,
            )
            SkyMood.CLOUDY_NIGHT -> SkyPalette(
                top = Color(0xFF101823), mid = Color(0xFF1C2938), bottom = Color(0xFF29394B),
                onSky = onSky, onSkyMuted = onSkyMuted, footerText = footer,
                glow = Color(0x269FB2D0), dark = true,
            )
            SkyMood.RAIN -> SkyPalette(
                top = Color(0xFF132030), mid = Color(0xFF223447), bottom = Color(0xFF30465B),
                onSky = onSky, onSkyMuted = onSkyMuted, footerText = footer,
                glow = Color(0x33BFD4F2), dark = true,
            )
            SkyMood.SNOW -> SkyPalette(
                top = Color(0xFF1A2939), mid = Color(0xFF2B4055), bottom = Color(0xFF3D536B),
                onSky = onSky, onSkyMuted = onSkyMuted, footerText = footer,
                glow = Color(0x40FFFFFF), dark = true,
            )
            SkyMood.THUNDER -> SkyPalette(
                top = Color(0xFF0D1019), mid = Color(0xFF1B2233), bottom = Color(0xFF2A3145),
                onSky = onSky, onSkyMuted = onSkyMuted, footerText = footer,
                glow = Color(0x2EC7D2F0), dark = true,
            )
            SkyMood.FOG -> SkyPalette(
                top = Color(0xFF20272F), mid = Color(0xFF2F3842), bottom = Color(0xFF3F4A55),
                onSky = onSky, onSkyMuted = onSkyMuted, footerText = footer,
                glow = Color(0x30FFFFFF), dark = true,
            )
        }
    }
}

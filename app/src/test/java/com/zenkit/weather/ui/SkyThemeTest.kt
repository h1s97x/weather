package com.zenkit.weather.ui

import androidx.compose.ui.graphics.Color
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SkyThemeTest {

    @Test
    fun `moodFor maps weather codes and day night to sky moods`() {
        assertEquals(SkyMood.CLEAR_DAY, SkyThemes.moodFor(0, true))
        assertEquals(SkyMood.CLEAR_NIGHT, SkyThemes.moodFor(0, false))
        assertEquals(SkyMood.PARTLY_CLOUDY_DAY, SkyThemes.moodFor(1, true))
        assertEquals(SkyMood.PARTLY_CLOUDY_DAY, SkyThemes.moodFor(2, true))
        assertEquals(SkyMood.PARTLY_CLOUDY_NIGHT, SkyThemes.moodFor(2, false))
        assertEquals(SkyMood.CLOUDY_DAY, SkyThemes.moodFor(3, true))
        assertEquals(SkyMood.CLOUDY_NIGHT, SkyThemes.moodFor(3, false))
        listOf(51, 61, 66, 80).forEach { code ->
            assertEquals(SkyMood.RAIN, SkyThemes.moodFor(code, true), "code=$code day")
            assertEquals(SkyMood.RAIN, SkyThemes.moodFor(code, false), "code=$code night")
        }
        assertEquals(SkyMood.SNOW, SkyThemes.moodFor(71, true))
        assertEquals(SkyMood.SNOW, SkyThemes.moodFor(85, false))
        assertEquals(SkyMood.THUNDER, SkyThemes.moodFor(95, true))
        assertEquals(SkyMood.FOG, SkyThemes.moodFor(45, true))
        assertEquals(SkyMood.CLEAR_DAY, SkyThemes.moodFor(999, true))
        assertEquals(SkyMood.CLEAR_NIGHT, SkyThemes.moodFor(999, false))
    }

    @Test
    fun `paletteFor weather code equals mood palette in light and dark`() {
        for (code in listOf(0, 2, 3, 45, 61, 71, 95)) {
            for (isDay in listOf(true, false)) {
                for (dark in listOf(false, true)) {
                    assertEquals(
                        SkyThemes.paletteFor(SkyThemes.moodFor(code, isDay), dark),
                        SkyThemes.paletteFor(code, isDay, dark),
                        "code=$code isDay=$isDay dark=$dark",
                    )
                }
            }
        }
        assertFalse(SkyThemes.paletteFor(61, true).dark)
        assertTrue(SkyThemes.paletteFor(61, true, dark = true).dark)
        assertEquals(SkyThemes.paletteFor(SkyMood.THUNDER, true), SkyThemes.paletteFor(95, false, dark = true))
    }

    @Test
    fun `every mood provides opaque gradient and readable sky text`() {
        for (mood in SkyMood.entries) {
            val light = SkyThemes.paletteFor(mood, dark = false)
            assertFalse(light.dark, "$mood light flag")
            assertTrue(light.top.alpha == 1f && light.mid.alpha == 1f && light.bottom.alpha == 1f, "$mood gradient alpha")
            assertTrue(light.top != light.bottom, "$mood gradient should not be flat")
            assertTrue(
                contrastOver(light.onSky, light.top) >= 2.9f,
                "$mood light onSky contrast too low: ${contrastOver(light.onSky, light.top)}",
            )
            assertTrue(
                contrastOver(light.footerText, light.bottom) >= 3.0f,
                "$mood light footer contrast too low: ${contrastOver(light.footerText, light.bottom)}",
            )

            val dark = SkyThemes.paletteFor(mood, dark = true)
            assertTrue(dark.dark, "$mood dark flag")
            assertTrue(dark.top.alpha == 1f && dark.mid.alpha == 1f && dark.bottom.alpha == 1f, "$mood dark gradient alpha")
            assertTrue(
                contrastOver(dark.onSky, dark.top) >= 4.0f,
                "$mood dark onSky contrast too low: ${contrastOver(dark.onSky, dark.top)}",
            )
            assertTrue(
                contrastOver(dark.footerText, dark.bottom) >= 4.5f,
                "$mood dark footer contrast too low: ${contrastOver(dark.footerText, dark.bottom)}",
            )
        }
        // 夜蓝底部页脚与深色模式页脚使用更高不透明度保证可读（Compose 颜色按 8 位通道量化）
        assertEquals(224, alphaByte(SkyThemes.paletteFor(SkyMood.PARTLY_CLOUDY_NIGHT, dark = false).footerText))
        assertEquals(184, alphaByte(SkyThemes.paletteFor(SkyMood.CLEAR_DAY, dark = true).footerText))
    }

    @Test
    fun `dark palettes are darker than light palettes for every mood`() {
        for (mood in SkyMood.entries) {
            val light = SkyThemes.paletteFor(mood, dark = false)
            val dark = SkyThemes.paletteFor(mood, dark = true)
            assertTrue(
                ColorContrast.luminance(argb(dark.top)) < ColorContrast.luminance(argb(light.top)),
                "$mood dark top should be darker",
            )
            assertTrue(
                ColorContrast.luminance(argb(dark.bottom)) < ColorContrast.luminance(argb(light.bottom)),
                "$mood dark bottom should be darker",
            )
        }
    }

    private fun alphaByte(color: Color): Int = (color.alpha * 255f).roundToInt().coerceIn(0, 255)

    private fun contrastOver(foreground: Color, background: Color): Float =
        ColorContrast.contrastRatio(over(foreground, background), argb(background))

    private fun argb(color: Color): Long {
        val a = (color.alpha * 255f).roundToInt().coerceIn(0, 255).toLong()
        val r = (color.red * 255f).roundToInt().coerceIn(0, 255).toLong()
        val g = (color.green * 255f).roundToInt().coerceIn(0, 255).toLong()
        val b = (color.blue * 255f).roundToInt().coerceIn(0, 255).toLong()
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun over(foreground: Color, background: Color): Long {
        val fg = argb(foreground)
        val bg = argb(background)
        val alpha = ((fg shr 24) and 0xFF) / 255.0
        fun channel(shift: Int): Long {
            val f = ((fg shr shift) and 0xFF).toDouble()
            val b = ((bg shr shift) and 0xFF).toDouble()
            return (f * alpha + b * (1.0 - alpha)).roundToInt().coerceIn(0, 255).toLong()
        }
        return (0xFFL shl 24) or (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
    }
}

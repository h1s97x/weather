package com.zenkit.weather.ui

import androidx.compose.ui.graphics.Color
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WeatherThemeTest {

    @Test
    fun `weatherColors switches between light and dark tokens`() {
        val light = weatherColors(dark = false)
        val dark = weatherColors(dark = true)

        assertFalse(light.isDark)
        assertTrue(dark.isDark)
        assertTrue(ColorContrast.luminance(argb(light.pageBackground)) > ColorContrast.luminance(argb(dark.pageBackground)))
        assertTrue(ColorContrast.luminance(argb(light.cardText)) < ColorContrast.luminance(argb(dark.cardText)))
        assertEquals(light, weatherColors(dark = false))
        assertEquals(dark, weatherColors(dark = true))
    }

    @Test
    fun `card text accent and banner pairs keep readable contrast in both modes`() {
        for (dark in listOf(false, true)) {
            val colors = weatherColors(dark)
            val card = over(colors.card, colors.pageBackground)
            val label = if (dark) "dark" else "light"
            assertTrue(ColorContrast.contrastRatio(argb(colors.cardText), card) >= 7f, "$label cardText")
            assertTrue(ColorContrast.contrastRatio(argb(colors.cardMuted), card) >= 4.5f, "$label cardMuted")
            assertTrue(
                ColorContrast.contrastRatio(argb(colors.onAccent), argb(colors.accent)) >= 4.5f,
                "$label onAccent on accent",
            )
            assertTrue(
                ColorContrast.contrastRatio(argb(colors.bannerText), argb(colors.bannerContainer)) >= 4.5f,
                "$label banner",
            )
            assertTrue(ColorContrast.contrastRatio(argb(colors.errorText), card) >= 4f, "$label errorText")
            assertTrue(ColorContrast.contrastRatio(argb(colors.successText), card) >= 4.5f, "$label successText")
            assertTrue(
                ColorContrast.contrastRatio(argb(colors.cardText), argb(colors.cardElevated)) >= 7f,
                "$label cardText on elevated",
            )
        }
    }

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

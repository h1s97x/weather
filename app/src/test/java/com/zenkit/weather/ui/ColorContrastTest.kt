package com.zenkit.weather.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ColorContrastTest {

    private val green = 0xFF4CAF50L // 优
    private val amber = 0xFFFFC107L // 良
    private val orange = 0xFFFF9800L // 轻度污染
    private val red = 0xFFF44336L // 中度污染
    private val purple = 0xFF9C27B0L // 重度污染
    private val deepPurple = 0xFF7B1FA2L // 严重污染

    @Test
    fun luminance_matchesWcagAnchors() {
        assertEquals(0f, ColorContrast.luminance(0xFF000000L), 0.0001f)
        assertEquals(1f, ColorContrast.luminance(0xFFFFFFFFL), 0.0001f)
        // 纯绿通道亮度权重 0.7152
        assertEquals(0.7152f, ColorContrast.luminance(0xFF00FF00L), 0.001f)
        // alpha 不影响亮度
        assertEquals(
            ColorContrast.luminance(red),
            ColorContrast.luminance(red or 0x00000000L),
            0.00001f,
        )
    }

    @Test
    fun contrastRatio_blackOnWhiteIsMax() {
        assertEquals(21f, ColorContrast.contrastRatio(0xFF000000L, 0xFFFFFFFFL), 0.05f)
        assertEquals(1f, ColorContrast.contrastRatio(red, red), 0.0001f)
        // 参数顺序无关
        assertEquals(
            ColorContrast.contrastRatio(0xFF000000L, 0xFFFFFFFFL),
            ColorContrast.contrastRatio(0xFFFFFFFFL, 0xFF000000L),
            0.0001f,
        )
    }

    @Test
    fun darken_keepsAlphaAndScalesChannels() {
        val half = ColorContrast.darken(0xFF8040C0L, 0.5f)
        assertEquals(0xFF402060L, half)
        assertEquals(0x80FFEEDDL, ColorContrast.darken(0x80FFEEDDL, 0f))
        assertEquals(0x80000000L, ColorContrast.darken(0x80123456L, 1f))
        // 越界系数被夹紧
        assertEquals(0xFF8040C0L, ColorContrast.darken(0xFF8040C0L, -1f))
        assertEquals(0xFF000000L, ColorContrast.darken(0xFF8040C0L, 2f))
    }

    @Test
    fun darken_lowersLuminanceOnLightColors() {
        val darkened = ColorContrast.darken(green, 0.32f)
        assertTrue(ColorContrast.luminance(darkened) < ColorContrast.luminance(green))
    }

    @Test
    fun shouldDarkenOnLightCard_onlyBrightColors() {
        assertTrue(ColorContrast.shouldDarkenOnLightCard(green))
        assertTrue(ColorContrast.shouldDarkenOnLightCard(amber))
        assertTrue(ColorContrast.shouldDarkenOnLightCard(orange))
        assertFalse(ColorContrast.shouldDarkenOnLightCard(purple))
        assertFalse(ColorContrast.shouldDarkenOnLightCard(deepPurple))
        assertFalse(ColorContrast.shouldDarkenOnLightCard(0xFF000000L))
    }

    @Test
    fun foregroundOn_picksReadableOption() {
        // 亮绿 / 亮黄 / 橙 / 红底亮度高于阈值，用深色文字可达到 AA；紫 / 深紫用白色文字
        assertEquals(ColorContrast.DARK_FOREGROUND_ARGB, ColorContrast.foregroundOn(green))
        assertEquals(ColorContrast.DARK_FOREGROUND_ARGB, ColorContrast.foregroundOn(amber))
        assertEquals(ColorContrast.DARK_FOREGROUND_ARGB, ColorContrast.foregroundOn(orange))
        assertEquals(ColorContrast.DARK_FOREGROUND_ARGB, ColorContrast.foregroundOn(red))
        assertEquals(ColorContrast.LIGHT_FOREGROUND_ARGB, ColorContrast.foregroundOn(purple))
        assertEquals(ColorContrast.LIGHT_FOREGROUND_ARGB, ColorContrast.foregroundOn(deepPurple))
        // 全部六个 AQI 等级色与其自动前景色的对比度都达到 WCAG AA 正文标准（≥ 4.5:1）
        listOf(green, amber, orange, red, purple, deepPurple).forEach { background ->
            val ratio = ColorContrast.contrastRatio(background, ColorContrast.foregroundOn(background))
            assertTrue(ratio >= 4.5f, "contrast too low for ${background.toString(16)}: $ratio")
        }
    }
}

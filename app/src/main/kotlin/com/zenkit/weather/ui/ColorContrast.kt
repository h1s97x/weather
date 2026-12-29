package com.zenkit.weather.ui

import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * 颜色对比度工具：WCAG 2.x 相对亮度、对比度，以及把动态颜色（如 AQI 等级色）压暗到可读范围的小工具。
 * 纯 Kotlin 实现，不依赖 Compose，便于单元测试；入参均为 ARGB 0xAARRGGBB 的 Long。
 */
object ColorContrast {
    /** 亮黄 / 亮绿等颜色直接当文字放在浅色卡片上对比度不足的亮度阈值。 */
    const val LIGHT_CARD_TEXT_THRESHOLD = 0.30f

    /** 彩色底上用深色文字还是白色文字的亮度阈值。 */
    const val DARK_FOREGROUND_THRESHOLD = 0.20f

    /** 彩色底上使用的深色文字（近黑）。 */
    const val DARK_FOREGROUND_ARGB = 0xFF1D1D1DL

    /** 彩色底上使用的浅色文字。 */
    const val LIGHT_FOREGROUND_ARGB = 0xFFFFFFFFL

    /** WCAG 2.x 相对亮度，范围 0（纯黑）~ 1（纯白）。 */
    fun luminance(argb: Long): Float {
        val r = linearize(((argb shr 16) and 0xFF) / 255f)
        val g = linearize(((argb shr 8) and 0xFF) / 255f)
        val b = linearize((argb and 0xFF) / 255f)
        return 0.2126f * r + 0.7152f * g + 0.0722f * b
    }

    /** WCAG 2.x 对比度，范围 1（同色）~ 21（黑白）。 */
    fun contrastRatio(first: Long, second: Long): Float {
        val l1 = luminance(first)
        val l2 = luminance(second)
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    /** 浅色卡片上直接作为文字太亮、需要压暗一档的颜色。 */
    fun shouldDarkenOnLightCard(argb: Long): Boolean = luminance(argb) > LIGHT_CARD_TEXT_THRESHOLD

    /** 向黑色混合 [factor]（0 = 原色，1 = 纯黑），保留 alpha 通道。 */
    fun darken(argb: Long, factor: Float): Long {
        val keep = 1f - factor.coerceIn(0f, 1f)
        val a = (argb shr 24) and 0xFF
        val r = ((((argb shr 16) and 0xFF) * keep).roundToInt().coerceIn(0, 255)).toLong()
        val g = ((((argb shr 8) and 0xFF) * keep).roundToInt().coerceIn(0, 255)).toLong()
        val b = (((argb and 0xFF) * keep).roundToInt().coerceIn(0, 255)).toLong()
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }

    /** 在 [argb] 底色上自动选择深色或白色文字。 */
    fun foregroundOn(argb: Long): Long =
        if (luminance(argb) > DARK_FOREGROUND_THRESHOLD) DARK_FOREGROUND_ARGB else LIGHT_FOREGROUND_ARGB

    private fun linearize(channel: Float): Float =
        if (channel <= 0.03928f) channel / 12.92f else ((channel + 0.055f) / 1.055f).pow(2.4f)
}

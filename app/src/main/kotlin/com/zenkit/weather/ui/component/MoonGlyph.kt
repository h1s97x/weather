package com.zenkit.weather.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import com.zenkit.weather.domain.weather.MoonInfo
import kotlin.math.abs
import kotlin.math.cos

/**
 * 纯 Canvas 绘制的月相图标：暗面圆底 + 按照亮比例与盈亏方向裁剪出的亮面。
 */
@Composable
fun MoonGlyph(
    info: MoonInfo,
    modifier: Modifier = Modifier.size(28.dp),
    litColor: Color = Color(0xFFFFE08A),
    darkColor: Color = Color(0xFF3B4254),
) {
    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(color = darkColor, radius = radius, center = center)
        val circle = Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius)
        val clip = Path().apply { addOval(circle) }
        val lit = moonLitPath(
            center = center,
            radius = radius,
            waxing = info.isWaxing,
            terminatorCosine = cos(2.0 * Math.PI * info.phaseFraction).toFloat(),
        )
        clipPath(clip) {
            drawPath(path = lit, color = litColor)
        }
        drawCircle(
            color = litColor.copy(alpha = 0.35f),
            radius = radius - 0.5.dp.toPx(),
            center = center,
            style = Stroke(width = 1.dp.toPx()),
        )
    }
}

/**
 * 亮面轮廓：外缘取亮侧半圆，明暗分界线（椭圆弧）按盈亏方向与月相余弦决定凸向。
 */
private fun moonLitPath(
    center: Offset,
    radius: Float,
    waxing: Boolean,
    terminatorCosine: Float,
): Path {
    val top = Offset(center.x, center.y - radius)
    val bottom = Offset(center.x, center.y + radius)
    val outer = Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius)
    val path = Path()
    path.moveTo(top.x, top.y)
    if (waxing) {
        // 右半圆：顶部经右侧到底部
        path.arcTo(outer, -90f, 180f, false)
    } else {
        // 左半圆：顶部经左侧到底部
        path.arcTo(outer, -90f, -180f, false)
    }
    val semiAxis = abs(terminatorCosine) * radius
    if (semiAxis < 0.01f) {
        path.lineTo(top.x, top.y)
    } else {
        val terminator = Rect(
            center.x - semiAxis,
            center.y - radius,
            center.x + semiAxis,
            center.y + radius,
        )
        // 盈月亮面在右：cos > 0 分界向右凸；亏月亮面在左：cos < 0 分界向右凸
        val bulgesRight = if (waxing) terminatorCosine > 0f else terminatorCosine < 0f
        if (bulgesRight) {
            path.arcTo(terminator, 90f, -180f, false)
        } else {
            path.arcTo(terminator, 90f, 180f, false)
        }
    }
    path.close()
    return path
}

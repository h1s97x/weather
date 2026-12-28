package com.zenkit.weather.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.zenkit.weather.domain.mapping.ChinaAqi

/**
 * 空气质量彩色分段进度条：6 段颜色对应 优/良/轻度/中度/重度/严重，圆点标记当前 AQI 位置。
 * AQI 变化时圆点从 0 平滑滑到新位置，已越过的区段高亮。
 */
@Composable
fun AqiScaleBar(
    aqi: Int,
    modifier: Modifier = Modifier,
    markerRingColor: Color = Color.White,
) {
    val colors = ChinaAqi.levelColors
    val target = aqi.coerceIn(0, 500).toFloat()
    val marker = remember { Animatable(0f) }
    LaunchedEffect(target) {
        marker.animateTo(target, tween(durationMillis = 900, easing = FastOutSlowInEasing))
    }
    Canvas(modifier = modifier.fillMaxWidth().height(24.dp)) {
        val gap = 3.dp.toPx()
        val barHeight = 9.dp.toPx()
        val top = (size.height - barHeight) / 2f
        val bounds = floatArrayOf(0f, 50f, 100f, 150f, 200f, 300f, 500f)
        val total = 500f
        val value = marker.value
        val fraction = value / total
        for (i in 0 until 6) {
            val startFrac = bounds[i] / total
            val endFrac = bounds[i + 1] / total
            val x = startFrac * size.width + if (i > 0) gap / 2f else 0f
            val w = (endFrac - startFrac) * size.width - if (i > 0) gap / 2f else 0f
            val passed = fraction >= startFrac
            drawRoundRect(
                color = Color(colors[i]).copy(alpha = if (passed) 0.88f else 0.26f),
                topLeft = Offset(x, top),
                size = Size(w.coerceAtLeast(1f), barHeight),
                cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f),
            )
        }
        // 当前 AQI 在量表上的位置
        val markerX = fraction * size.width
        val levelColor = Color(colors[ChinaAqi.levelIndex(aqi)])
        val center = Offset(markerX, size.height / 2f)
        drawCircle(levelColor.copy(alpha = 0.20f), radius = 11.dp.toPx(), center = center)
        drawCircle(markerRingColor, radius = 7.5.dp.toPx(), center = center)
        drawCircle(levelColor, radius = 4.8.dp.toPx(), center = center)
    }
}

package com.zenkit.weather.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.zenkit.weather.domain.mapping.ChinaAqi

/**
 * 空气质量彩色分段进度条：6 段颜色对应 优/良/轻度/中度/重度/严重，圆点标记当前 AQI 位置。
 */
@Composable
fun AqiScaleBar(
    aqi: Int,
    modifier: Modifier = Modifier,
) {
    val colors = ChinaAqi.levelColors
    Canvas(modifier = modifier.fillMaxWidth().height(22.dp)) {
        val gap = 3.dp.toPx()
        val barHeight = 9.dp.toPx()
        val top = (size.height - barHeight) / 2f
        val bounds = floatArrayOf(0f, 50f, 100f, 150f, 200f, 300f, 500f)
        val total = 500f
        for (i in 0 until 6) {
            val startFrac = bounds[i] / total
            val endFrac = bounds[i + 1] / total
            val x = startFrac * size.width + if (i > 0) gap / 2f else 0f
            val w = (endFrac - startFrac) * size.width - if (i > 0) gap / 2f else 0f
            drawRoundRect(
                color = Color(colors[i]).copy(alpha = 0.32f),
                topLeft = Offset(x, top),
                size = Size(w.coerceAtLeast(1f), barHeight),
                cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f),
            )
        }
        // 当前 AQI 在量表上的位置（各等级区间内线性）
        val value = aqi.coerceIn(0, 500).toFloat()
        val fraction = value / total
        val markerX = fraction * size.width
        val levelColor = Color(colors[ChinaAqi.levelIndex(aqi)])
        drawCircle(Color.White, radius = 8.dp.toPx(), center = Offset(markerX, size.height / 2f))
        drawCircle(levelColor, radius = 5.dp.toPx(), center = Offset(markerX, size.height / 2f))
    }
}

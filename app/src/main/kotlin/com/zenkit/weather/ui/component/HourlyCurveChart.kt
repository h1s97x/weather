package com.zenkit.weather.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkit.weather.R
import com.zenkit.weather.domain.weather.HourlyChartData
import com.zenkit.weather.ui.WeatherTheme
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * 逐小时温度 / 降水概率曲线（Canvas 绘制）：
 * - 上方平滑温度曲线 + 渐变填充，全部 24 小时按小时等距排布；
 * - 下方蓝色降水概率柱（0..100%）；
 * - 每 6 小时对齐的时间刻度与贯穿图表的「现在」虚线指示。
 */
@Composable
fun HourlyCurveChart(data: HourlyChartData, modifier: Modifier = Modifier) {
    val colors = WeatherTheme.colors
    val points = data.points
    if (points.isEmpty()) return
    val progress = remember(data) { Animatable(0f) }
    LaunchedEffect(data) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 720, easing = FastOutSlowInEasing))
    }
    val nowLabel = stringResource(R.string.label_now)
    val tempLabel = stringResource(R.string.label_temperature)
    val rainLabel = stringResource(R.string.label_precip_probability)

    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        LegendDot(color = colors.chartHigh)
        Spacer(Modifier.width(4.dp))
        Text(text = tempLabel, fontSize = 11.sp, color = colors.cardMuted)
        Spacer(Modifier.width(12.dp))
        LegendDot(color = colors.rainHint)
        Spacer(Modifier.width(4.dp))
        Text(text = rainLabel, fontSize = 11.sp, color = colors.cardMuted)
    }
    Spacer(Modifier.height(6.dp))
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(164.dp),
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val padH = with(density) { 18.dp.toPx() }
        val chartTop = with(density) { 14.dp.toPx() }
        val chartBottom = heightPx - with(density) { 22.dp.toPx() }
        val precipHeight = with(density) { 30.dp.toPx() }
        val tempBottom = chartBottom - precipHeight - with(density) { 8.dp.toPx() }
        val xStart = padH
        val xEnd = widthPx - padH
        val span = (xEnd - xStart).coerceAtLeast(1f)
        val step = if (points.size > 1) span / (points.size - 1) else 0f
        val minTemp = data.minTemperatureC
        val maxTemp = data.maxTemperatureC
        val range = max(1.0, maxTemp - minTemp)
        val tempHeight = (tempBottom - chartTop).coerceAtLeast(1f)
        fun xAt(index: Int): Float = if (points.size > 1) xStart + step * index else (xStart + xEnd) / 2f
        fun yAt(temp: Double): Float = chartTop + ((maxTemp - temp) / range).toFloat() * tempHeight
        val tempPoints = points.mapIndexed { index, point -> Offset(xAt(index), yAt(point.temperatureC)) }
        val barWidth = with(density) { 5.dp.toPx() }
        val labelWidthPx = with(density) { 44.dp.toPx() }
        val labelTop = heightPx - with(density) { 18.dp.toPx() }
        val nowX = xStart + span * data.nowFraction.coerceIn(0f, 1f)
        val p = progress.value

        Canvas(modifier = Modifier.fillMaxSize()) {
            // 水平参考线
            val gridColor = colors.divider
            for (i in 0..2) {
                val y = chartTop + tempHeight * i / 2f
                drawLine(gridColor, Offset(xStart, y), Offset(xEnd, y), strokeWidth = 1.dp.toPx())
            }
            drawLine(
                color = colors.track,
                start = Offset(xStart, chartBottom),
                end = Offset(xEnd, chartBottom),
                strokeWidth = 1.dp.toPx(),
            )
            clipRect(right = widthPx * p) {
                // 降水概率柱
                points.forEachIndexed { index, point ->
                    val probability = point.precipitationProbability
                    if (probability > 0) {
                        val barH = (precipHeight * probability / 100f).coerceAtLeast(2.dp.toPx())
                        val cx = xAt(index)
                        drawRoundRect(
                            color = colors.rainHint.copy(alpha = 0.35f + 0.55f * probability / 100f),
                            topLeft = Offset(cx - barWidth / 2f, chartBottom - barH),
                            size = Size(barWidth, barH),
                            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                        )
                    }
                }
                // 温度曲线下方渐变填充
                if (tempPoints.size > 1) {
                    val line = smoothChartPath(tempPoints)
                    val area = smoothChartPath(tempPoints).apply {
                        lineTo(tempPoints.last().x, tempBottom)
                        lineTo(tempPoints.first().x, tempBottom)
                        close()
                    }
                    drawPath(
                        path = area,
                        brush = Brush.verticalGradient(
                            colors = listOf(colors.chartHigh.copy(alpha = 0.24f), colors.chartHigh.copy(alpha = 0f)),
                            startY = chartTop,
                            endY = tempBottom,
                        ),
                    )
                    drawPath(
                        path = line,
                        color = colors.chartHigh,
                        style = Stroke(
                            width = 2.4.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }
                tempPoints.forEachIndexed { index, point ->
                    if (index % 3 == 0 || index == tempPoints.lastIndex) {
                        drawCircle(colors.cardElevated, radius = 2.8.dp.toPx(), center = point)
                        drawCircle(colors.chartHigh, radius = 1.8.dp.toPx(), center = point)
                    }
                }
            }
            // 「现在」虚线指示（始终绘制在裁剪之外，保持当前时间可见）
            val dash = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))
            drawLine(
                color = colors.accent.copy(alpha = 0.85f),
                start = Offset(nowX, chartTop),
                end = Offset(nowX, chartBottom),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = dash,
            )
            // 当前时刻在温度曲线上的插值点
            val currentTemp = interpolatedTemperature(data)
            val markerY = yAt(currentTemp)
            drawCircle(colors.cardElevated, radius = 5.dp.toPx(), center = Offset(nowX, markerY))
            drawCircle(colors.accent, radius = 3.2.dp.toPx(), center = Offset(nowX, markerY))
        }

        val reveal = max(0f, p)
        // 时间刻度：左侧不溢出
        data.tickIndices.forEach { index ->
            if (index in points.indices) {
                val x = xAt(index)
                val left = (x - labelWidthPx / 2f).coerceIn(0f, (widthPx - labelWidthPx).coerceAtLeast(0f))
                Text(
                    text = points[index].label,
                    modifier = Modifier
                        .offset { IntOffset(left.roundToInt(), labelTop.roundToInt()) }
                        .width(44.dp),
                    color = colors.cardMuted.copy(alpha = 0.85f * reveal),
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
        // 「现在」标记：贴在指示线上方并限制在图表内
        val nowLabelWidth = with(density) { 42.dp.toPx() }
        val nowLeft = (nowX - nowLabelWidth / 2f).coerceIn(0f, (widthPx - nowLabelWidth).coerceAtLeast(0f))
        Text(
            text = nowLabel,
            modifier = Modifier
                .offset { IntOffset(nowLeft.roundToInt(), 0) }
                .width(42.dp),
            color = colors.accent,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

@Composable
private fun LegendDot(color: Color) {
    Box(
        modifier = Modifier
            .size(7.dp)
            .clip(CircleShape)
            .background(color),
    )
}

private fun interpolatedTemperature(data: HourlyChartData): Double {
    val points = data.points
    if (points.isEmpty()) return 0.0
    val scaled = data.nowFraction.coerceIn(0f, 1f) * (points.size - 1)
    val low = scaled.toInt().coerceIn(0, points.lastIndex)
    val high = (low + 1).coerceAtMost(points.lastIndex)
    val t = (scaled - low).toFloat().coerceIn(0f, 1f)
    return points[low].temperatureC + (points[high].temperatureC - points[low].temperatureC) * t
}

/** Catmull-Rom 转三次贝塞尔平滑路径。 */
private fun smoothChartPath(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points.first().x, points.first().y)
    for (i in 0 until points.size - 1) {
        val p0 = points[i]
        val p1 = points[i + 1]
        val prev = if (i > 0) points[i - 1] else p0
        val next = if (i + 2 < points.size) points[i + 2] else p1
        val c1 = Offset(p0.x + (p1.x - prev.x) / 6f, p0.y + (p1.y - prev.y) / 6f)
        val c2 = Offset(p1.x - (next.x - p0.x) / 6f, p1.y - (next.y - p0.y) / 6f)
        path.cubicTo(c1.x, c1.y, c2.x, c2.y, p1.x, p1.y)
    }
    return path
}

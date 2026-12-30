package com.zenkit.weather.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkit.weather.domain.mapping.TimeLabels
import com.zenkit.weather.domain.mapping.UnitFormatter
import com.zenkit.weather.domain.mapping.WeatherCodeMapper
import com.zenkit.weather.domain.model.DailyPoint
import com.zenkit.weather.domain.model.TemperatureUnit
import com.zenkit.weather.text.rememberWeatherTexts
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 多日预报折线视图：最高温（橙）/ 最低温（蓝）双折线（平滑曲线 + 最高温下方渐变填充）
 * + 每日气温范围条（蓝→橙渐变，归一化到整段预报的最低温..最高温）
 * + 每日天气图标、高低温数字与日期；昨天及更早的数据用虚线与半透明展示。
 * 数据或单位变化时折线自左向右生长。
 */
@Composable
fun DailyLineChart(
    days: List<DailyPoint>,
    todayDateIso: String,
    tempUnit: TemperatureUnit,
    modifier: Modifier = Modifier,
    highColor: Color = Color(0xFFF08A3C),
    lowColor: Color = Color(0xFF4A90E2),
    labelColor: Color = Color(0xFF1B2430),
    pointRingColor: Color = Color.White,
    rangeTrackColor: Color = labelColor.copy(alpha = 0.12f),
) {
    val texts = rememberWeatherTexts()
    if (days.isEmpty()) return
    val today = todayDateIso.take(10)
    val progress = remember(days, tempUnit) { Animatable(0f) }
    LaunchedEffect(days, tempUnit) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 720, easing = FastOutSlowInEasing))
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(242.dp),
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val n = days.size
        val step = widthPx / n
        val maxTemp = days.maxOf { it.maxTempC }
        val minTemp = days.minOf { it.minTempC }
        val range = (maxTemp - minTemp).coerceAtLeast(1.0)
        val topPad = with(density) { 30.dp.toPx() }
        val bottomPad = with(density) { 110.dp.toPx() }
        val chartHeight = (heightPx - topPad - bottomPad).coerceAtLeast(1f)
        fun yFor(temp: Double): Float = topPad + ((maxTemp - temp) / range).toFloat() * chartHeight

        val highPoints = days.mapIndexed { i, d -> Offset(step * (i + 0.5f), yFor(d.maxTempC)) }
        val lowPoints = days.mapIndexed { i, d -> Offset(step * (i + 0.5f), yFor(d.minTempC)) }
        fun isPast(date: String): Boolean = date < today

        val labelWidthPx = with(density) { 44.dp.toPx() }
        val iconPx = with(density) { 24.dp.toPx() }
        val iconTop = heightPx - with(density) { 54.dp.toPx() }
        val dayLabelTop = heightPx - with(density) { 24.dp.toPx() }
        val rangeBarHeight = with(density) { 6.dp.toPx() }
        val rangeBarTop = heightPx - with(density) { 70.dp.toPx() }
        val rangeBarPad = with(density) { 10.dp.toPx() }
        val rangeBarWidth = (step - rangeBarPad * 2f).coerceAtLeast(4f)
        val minRangePx = with(density) { 5.dp.toPx() }
        val textOffsetTop = with(density) { 26.dp.toPx() }
        val textOffsetBottom = with(density) { 8.dp.toPx() }
        val textHeight = with(density) { 16.dp.toPx() }
        val chartBottom = topPad + chartHeight

        val p = progress.value

        Canvas(modifier = Modifier.fillMaxSize()) {
            clipRect(right = widthPx * p) {
                // 每日气温范围条：整段预报最低温..最高温映射到同一轨道，便于横向比较
                days.forEachIndexed { i, day ->
                    val cx = step * (i + 0.5f)
                    val trackLeft = cx - rangeBarWidth / 2f
                    val barRadius = CornerRadius(rangeBarHeight / 2f, rangeBarHeight / 2f)
                    val past = isPast(day.date)
                    drawRoundRect(
                        color = rangeTrackColor.copy(alpha = if (past) 0.5f else 1f),
                        topLeft = Offset(trackLeft, rangeBarTop),
                        size = Size(rangeBarWidth, rangeBarHeight),
                        cornerRadius = barRadius,
                    )
                    val lowFraction = ((day.minTempC - minTemp) / range).toFloat().coerceIn(0f, 1f)
                    val highFraction = ((day.maxTempC - minTemp) / range).toFloat().coerceIn(0f, 1f)
                    val left = trackLeft + rangeBarWidth * lowFraction
                    var right = trackLeft + rangeBarWidth * highFraction
                    if (right - left < minRangePx) {
                        right = (left + minRangePx).coerceAtMost(trackLeft + rangeBarWidth)
                    }
                    if (right - left > 1f) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(lowColor, highColor),
                                startX = trackLeft,
                                endX = trackLeft + rangeBarWidth,
                            ),
                            topLeft = Offset(left, rangeBarTop),
                            size = Size(right - left, rangeBarHeight),
                            cornerRadius = barRadius,
                            alpha = if (past) 0.45f else 1f,
                        )
                    }
                }

                // 最高温曲线下方渐变填充，增加层次
                val area = smoothPath(highPoints)
                area.lineTo(highPoints.last().x, chartBottom)
                area.lineTo(highPoints.first().x, chartBottom)
                area.close()
                drawPath(
                    path = area,
                    brush = Brush.verticalGradient(
                        colors = listOf(highColor.copy(alpha = 0.22f), highColor.copy(alpha = 0.0f)),
                        startY = topPad,
                        endY = chartBottom,
                    ),
                )

                fun drawSeries(points: List<Offset>, color: Color) {
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 5.dp.toPx()))
                    for (i in 0 until points.size - 1) {
                        val segment = smoothSegment(points, i)
                        val pastSegment = isPast(days[i].date) || isPast(days[i + 1].date)
                        if (pastSegment) {
                            drawPath(
                                path = segment,
                                color = color.copy(alpha = 0.45f),
                                style = Stroke(
                                    width = 1.8.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    pathEffect = dashEffect,
                                ),
                            )
                        } else {
                            drawPath(
                                path = segment,
                                color = color,
                                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                            )
                        }
                    }
                    points.forEachIndexed { i, pt ->
                        if (pt.x <= widthPx * p + 0.5f) {
                            val alpha = if (isPast(days[i].date)) 0.5f else 1f
                            drawCircle(pointRingColor, radius = 4.6.dp.toPx(), center = pt)
                            drawCircle(color.copy(alpha = alpha), radius = 3.1.dp.toPx(), center = pt)
                        }
                    }
                }
                drawSeries(lowPoints, lowColor)
                drawSeries(highPoints, highColor)
            }
        }

        val reveal = min(1f, p * 1.4f)
        days.forEachIndexed { i, day ->
            val cx = step * (i + 0.5f)
            val faded = isPast(day.date)
            val alpha = (if (faded) 0.45f else 1f) * reveal
            if (alpha > 0.01f) {
                val condition = WeatherCodeMapper.describe(day.weatherCode, texts)
                val highText = UnitFormatter.formatTemperature(day.maxTempC, tempUnit)
                val lowText = UnitFormatter.formatTemperature(day.minTempC, tempUnit)
                val highTop = (highPoints[i].y - textOffsetTop).coerceAtLeast(0f)
                val lowTop = (lowPoints[i].y + textOffsetBottom)
                    .coerceAtMost(rangeBarTop - textHeight - with(density) { 3.dp.toPx() })
                val dayLabel = if (day.date == today) "今天" else TimeLabels.dayLabel(day.date, today)

                Text(
                    text = highText,
                    modifier = Modifier
                        .offset { IntOffset((cx - labelWidthPx / 2f).roundToInt(), highTop.roundToInt()) }
                        .width(44.dp),
                    color = labelColor.copy(alpha = alpha),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
                Text(
                    text = lowText,
                    modifier = Modifier
                        .offset { IntOffset((cx - labelWidthPx / 2f).roundToInt(), lowTop.roundToInt()) }
                        .width(44.dp),
                    color = labelColor.copy(alpha = alpha * 0.85f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
                WeatherGlyph(
                    icon = condition.icon,
                    isDay = true,
                    modifier = Modifier
                        .offset { IntOffset((cx - iconPx / 2f).roundToInt(), iconTop.roundToInt()) }
                        .size(24.dp)
                        .alpha(alpha),
                )
                Text(
                    text = dayLabel,
                    modifier = Modifier
                        .offset { IntOffset((cx - labelWidthPx / 2f).roundToInt(), dayLabelTop.roundToInt()) }
                        .width(44.dp),
                    color = labelColor.copy(alpha = alpha * 0.75f),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}

/** 用 Catmull-Rom 转三次贝塞尔构造经过所有点的平滑曲线。 */
private fun smoothPath(points: List<Offset>): Path {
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

private fun smoothSegment(points: List<Offset>, i: Int): Path {
    val path = Path()
    val p0 = points[i]
    val p1 = points[i + 1]
    val prev = if (i > 0) points[i - 1] else p0
    val next = if (i + 2 < points.size) points[i + 2] else p1
    val c1 = Offset(p0.x + (p1.x - prev.x) / 6f, p0.y + (p1.y - prev.y) / 6f)
    val c2 = Offset(p1.x - (next.x - p0.x) / 6f, p1.y - (next.y - p0.y) / 6f)
    path.moveTo(p0.x, p0.y)
    path.cubicTo(c1.x, c1.y, c2.x, c2.y, p1.x, p1.y)
    return path
}

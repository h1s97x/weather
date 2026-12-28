package com.zenkit.weather.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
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
import kotlin.math.roundToInt

/**
 * 多日预报折线视图：最高温（橙）/ 最低温（蓝）双折线 + 每日天气图标、高低温数字与日期；
 * 昨天及更早的数据用虚线与半透明展示。
 */
@Composable
fun DailyLineChart(
    days: List<DailyPoint>,
    todayDateIso: String,
    tempUnit: TemperatureUnit,
    modifier: Modifier = Modifier,
) {
    if (days.isEmpty()) return
    val highColor = Color(0xFFF08A3C)
    val lowColor = Color(0xFF4A90E2)
    val today = todayDateIso.take(10)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(218.dp),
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
        val bottomPad = with(density) { 86.dp.toPx() }
        val chartHeight = (heightPx - topPad - bottomPad).coerceAtLeast(1f)
        fun yFor(temp: Double): Float = topPad + ((maxTemp - temp) / range).toFloat() * chartHeight

        val highPoints = days.mapIndexed { i, d -> Offset(step * (i + 0.5f), yFor(d.maxTempC)) }
        val lowPoints = days.mapIndexed { i, d -> Offset(step * (i + 0.5f), yFor(d.minTempC)) }
        fun isPast(date: String): Boolean = date < today

        val labelWidthPx = with(density) { 44.dp.toPx() }
        val iconPx = with(density) { 24.dp.toPx() }
        val iconTop = heightPx - with(density) { 52.dp.toPx() }
        val dayLabelTop = heightPx - with(density) { 24.dp.toPx() }
        val textOffsetTop = with(density) { 26.dp.toPx() }
        val textOffsetBottom = with(density) { 8.dp.toPx() }
        val textHeight = with(density) { 16.dp.toPx() }

        Canvas(modifier = Modifier.fillMaxSize()) {
            fun drawSeries(points: List<Offset>, color: Color) {
                val solid = Path()
                val dashed = Path()
                for (i in 1 until points.size) {
                    val pastSegment = isPast(days[i - 1].date) || isPast(days[i].date)
                    if (pastSegment) {
                        dashed.moveTo(points[i - 1].x, points[i - 1].y)
                        dashed.lineTo(points[i].x, points[i].y)
                    } else {
                        solid.moveTo(points[i - 1].x, points[i - 1].y)
                        solid.lineTo(points[i].x, points[i].y)
                    }
                }
                drawPath(
                    path = dashed,
                    color = color.copy(alpha = 0.45f),
                    style = Stroke(
                        width = 1.8.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 5.dp.toPx())),
                    ),
                )
                drawPath(
                    path = solid,
                    color = color,
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                points.forEachIndexed { i, pt ->
                    val alpha = if (isPast(days[i].date)) 0.5f else 1f
                    drawCircle(Color.White, radius = 4.4.dp.toPx(), center = pt)
                    drawCircle(color.copy(alpha = alpha), radius = 3.dp.toPx(), center = pt)
                }
            }
            drawSeries(highPoints, highColor)
            drawSeries(lowPoints, lowColor)
        }

        val onSurface = MaterialTheme.colorScheme.onSurface
        days.forEachIndexed { i, day ->
            val cx = step * (i + 0.5f)
            val faded = isPast(day.date)
            val alpha = if (faded) 0.45f else 1f
            val condition = WeatherCodeMapper.describe(day.weatherCode)
            val highText = UnitFormatter.formatTemperature(day.maxTempC, tempUnit)
            val lowText = UnitFormatter.formatTemperature(day.minTempC, tempUnit)
            val highTop = (highPoints[i].y - textOffsetTop).coerceAtLeast(0f)
            val lowTop = (lowPoints[i].y + textOffsetBottom).coerceAtMost(iconTop - textHeight - with(density) { 4.dp.toPx() })
            val dayLabel = if (day.date == today) "今天" else TimeLabels.dayLabel(day.date, today)

            Text(
                text = highText,
                modifier = Modifier
                    .offset { IntOffset((cx - labelWidthPx / 2f).roundToInt(), highTop.roundToInt()) }
                    .width(44.dp),
                color = onSurface.copy(alpha = alpha),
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
                color = onSurface.copy(alpha = alpha * 0.85f),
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
                color = onSurface.copy(alpha = alpha * 0.75f),
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

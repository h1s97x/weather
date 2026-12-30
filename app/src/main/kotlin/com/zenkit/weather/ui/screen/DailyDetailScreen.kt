package com.zenkit.weather.ui.screen

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkit.weather.R
import com.zenkit.weather.domain.mapping.TemperatureFormatter
import com.zenkit.weather.domain.mapping.TimeLabels
import com.zenkit.weather.domain.mapping.UnitFormatter
import com.zenkit.weather.domain.mapping.WeatherCodeMapper
import com.zenkit.weather.domain.mapping.WindFormatter
import com.zenkit.weather.domain.model.DailyPoint
import com.zenkit.weather.domain.model.WeatherSettings
import com.zenkit.weather.domain.model.WeatherSnapshot
import com.zenkit.weather.domain.model.WindUnit
import com.zenkit.weather.domain.text.WeatherTextKey
import com.zenkit.weather.domain.text.WeatherTexts
import com.zenkit.weather.domain.weather.MoonPhaseCalculator
import com.zenkit.weather.text.rememberWeatherTexts
import com.zenkit.weather.ui.WeatherTheme
import com.zenkit.weather.ui.component.WeatherCard
import com.zenkit.weather.ui.component.WeatherGlyph
import com.zenkit.weather.ui.component.WeatherTopBar
import com.zenkit.weather.ui.component.moonPhaseName
import kotlin.math.roundToInt

@Composable
fun DailyDetailScreen(
    snapshot: WeatherSnapshot?,
    settings: WeatherSettings,
    onBack: () -> Unit,
) {
    val colors = WeatherTheme.colors
    val days = snapshot?.daily ?: emptyList()
    val todayDate = snapshot?.let { TimeLabels.dateOf(it.current.time) } ?: ""
    val globalMin = remember(days) { days.minOfOrNull { it.minTempC } ?: 0.0 }
    val globalMax = remember(days) { days.maxOfOrNull { it.maxTempC } ?: 1.0 }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.pageBackground,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
        ) {
            WeatherTopBar(
                title = stringResource(R.string.daily_detail_title),
                onBack = onBack,
            )
            if (days.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 72.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    EmptyDaysArt(
                        fill = colors.cardElevated,
                        ring = colors.cardMuted.copy(alpha = 0.30f),
                        accent = colors.accent,
                        modifier = Modifier.size(88.dp),
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.empty_no_data),
                        fontSize = 14.sp,
                        color = colors.cardMuted,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                ) {
                    items(days, key = { it.date }) { day ->
                        DailyDetailCard(
                            modifier = Modifier.animateItem(),
                            day = day,
                            todayDate = todayDate,
                            settings = settings,
                            globalMin = globalMin,
                            globalMax = globalMax,
                        )
                    }
                    item(key = "attribution") {
                        Text(
                            text = stringResource(R.string.attribution),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            fontSize = 11.sp,
                            color = colors.cardMuted,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyDetailCard(
    day: DailyPoint,
    todayDate: String,
    settings: WeatherSettings,
    globalMin: Double,
    globalMax: Double,
    modifier: Modifier = Modifier,
) {
    val colors = WeatherTheme.colors
    val texts = rememberWeatherTexts()
    val condition = remember(day.weatherCode, texts) { WeatherCodeMapper.describe(day.weatherCode, texts) }
    val tempUnit = settings.temperatureUnit
    val label = when (day.date) {
        todayDate -> stringResource(R.string.label_today)
        else -> if (day.date < todayDate) stringResource(R.string.label_yesterday) else TimeLabels.dayLabel(day.date, todayDate, texts)
    }
    WeatherCard(
        modifier = modifier,
        elevated = true,
        contentPadding = PaddingValues(15.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.width(52.dp)) {
                Text(
                    text = label,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.cardText,
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = TimeLabels.shortDate(day.date),
                    fontSize = 11.sp,
                    color = colors.cardMuted,
                )
            }
            WeatherGlyph(
                icon = condition.icon,
                isDay = true,
                modifier = Modifier.size(32.dp),
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = condition.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.cardText,
                )
                val prob = day.precipitationProbabilityMax
                if (prob != null) {
                    Text(
                        text = stringResource(R.string.detail_precip_prob, prob),
                        fontSize = 11.sp,
                        color = colors.rainHint,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = UnitFormatter.formatTemperature(day.minTempC, tempUnit),
                    fontSize = 14.sp,
                    color = colors.cardMuted,
                )
                Spacer(Modifier.width(6.dp))
                DetailRangeBar(
                    startFraction = if (globalMax - globalMin < 0.01) 0.5f else ((day.minTempC - globalMin) / (globalMax - globalMin)).toFloat().coerceIn(0f, 1f),
                    endFraction = if (globalMax - globalMin < 0.01) 0.5f else ((day.maxTempC - globalMin) / (globalMax - globalMin)).toFloat().coerceIn(0f, 1f),
                    modifier = Modifier
                        .width(56.dp)
                        .height(5.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = UnitFormatter.formatTemperature(day.maxTempC, tempUnit),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.cardText,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = colors.divider, thickness = 1.dp)
        Spacer(Modifier.height(8.dp))
        val uvText = day.uvIndexMax?.let {
            "${TemperatureFormatter.formatOneDecimal(it)}（${TemperatureFormatter.uvLevel(it, texts)}）"
        } ?: "--"
        Text(
            text = "${stringResource(R.string.detail_wind_max)} ${formatWindMax(day.windSpeedMaxKmh, settings.windUnit, texts)}  ·  " +
                "${stringResource(R.string.detail_uv)} $uvText",
            fontSize = 12.sp,
            color = colors.cardMuted,
        )
        val sunrise = day.sunrise?.let { TimeLabels.clockLabel(it) }
        val sunset = day.sunset?.let { TimeLabels.clockLabel(it) }
        if (sunrise != null && sunset != null) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = stringResource(R.string.detail_sunrise_sunset, sunrise, sunset),
                fontSize = 12.sp,
                color = colors.cardMuted,
            )
        }
        val moon = MoonPhaseCalculator.compute(day.moonPhase)
        val moonrise = MoonPhaseCalculator.formatClock(day.moonrise)
        val moonset = MoonPhaseCalculator.formatClock(day.moonset)
        if (moonrise != null || moonset != null) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = stringResource(R.string.detail_moonrise_moonset, moonrise ?: "--", moonset ?: "--"),
                fontSize = 12.sp,
                color = colors.cardMuted,
            )
        }
        if (moon != null) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = "${moonPhaseName(moon.kind)} · " +
                    stringResource(R.string.moon_illumination, MoonPhaseCalculator.illuminationPercent(moon)),
                fontSize = 12.sp,
                color = colors.cardMuted,
            )
        }
    }
}

private fun formatWindMax(speedKmh: Double?, unit: WindUnit, texts: WeatherTexts): String {
    if (speedKmh == null) return "--"
    return when (unit) {
        WindUnit.BEAUFORT -> texts.text(WeatherTextKey.WIND_BEAUFORT_PATTERN, WindFormatter.beaufortLevel(speedKmh))
        WindUnit.KMH -> "${speedKmh.roundToInt()} km/h"
    }
}

@Composable
private fun DetailRangeBar(
    startFraction: Float,
    endFraction: Float,
    modifier: Modifier = Modifier,
) {
    val colors = WeatherTheme.colors
    val progress = remember(startFraction, endFraction) { Animatable(0f) }
    LaunchedEffect(startFraction, endFraction) {
        progress.animateTo(1f, tween(durationMillis = 600, easing = FastOutSlowInEasing))
    }
    Canvas(modifier) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(color = colors.track, cornerRadius = radius)
        val p = progress.value.coerceIn(0f, 1f)
        val left = size.width * startFraction.coerceIn(0f, 1f)
        val fullRight = size.width * endFraction.coerceIn(0f, 1f)
        val right = left + (fullRight - left) * p
        if (right - left > 1f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(colors.chartLow, colors.chartHigh),
                    startX = left,
                    endX = fullRight,
                ),
                topLeft = Offset(left, 0f),
                size = Size(right - left, size.height),
                cornerRadius = radius,
            )
        }
    }
}

@Composable
private fun EmptyDaysArt(fill: Color, ring: Color, accent: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.055f
        // 日历外框
        val left = w * 0.18f
        val top = h * 0.24f
        val bw = w * 0.64f
        val bh = h * 0.56f
        val corner = CornerRadius(w * 0.10f, w * 0.10f)
        drawRoundRect(
            color = fill,
            topLeft = Offset(left, top),
            size = Size(bw, bh),
            cornerRadius = corner,
        )
        drawRoundRect(
            color = ring,
            topLeft = Offset(left, top),
            size = Size(bw, bh),
            cornerRadius = corner,
            style = Stroke(width = stroke),
        )
        drawLine(
            color = ring,
            start = Offset(left, top + bh * 0.30f),
            end = Offset(left + bw, top + bh * 0.30f),
            strokeWidth = stroke,
        )
        // 两个挂环
        drawLine(
            color = accent.copy(alpha = 0.85f),
            start = Offset(left + bw * 0.28f, top - h * 0.05f),
            end = Offset(left + bw * 0.28f, top + h * 0.06f),
            strokeWidth = stroke * 1.2f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = accent.copy(alpha = 0.85f),
            start = Offset(left + bw * 0.72f, top - h * 0.05f),
            end = Offset(left + bw * 0.72f, top + h * 0.06f),
            strokeWidth = stroke * 1.2f,
            cap = StrokeCap.Round,
        )
        // 内部小太阳
        val c = Offset(w * 0.50f, top + bh * 0.62f)
        drawCircle(color = accent.copy(alpha = 0.65f), radius = w * 0.075f, center = c)
    }
}

package com.zenkit.weather.ui.screen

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkit.common.designsystem.ZenKitShapes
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
import com.zenkit.weather.ui.component.WeatherGlyph
import kotlin.math.roundToInt

@Composable
fun DailyDetailScreen(
    snapshot: WeatherSnapshot?,
    settings: WeatherSettings,
    onBack: () -> Unit,
) {
    val muted = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.58f)
    val days = snapshot?.daily ?: emptyList()
    val todayDate = snapshot?.let { TimeLabels.dateOf(it.current.time) } ?: ""
    val globalMin = remember(days) { days.minOfOrNull { it.minTempC } ?: 0.0 }
    val globalMax = remember(days) { days.maxOfOrNull { it.maxTempC } ?: 1.0 }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onBack) {
                    Text(stringResource(R.string.action_back))
                }
                Text(
                    text = stringResource(R.string.daily_detail_title),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            if (days.isEmpty()) {
                Text(
                    text = stringResource(R.string.empty_no_data),
                    modifier = Modifier.padding(top = 48.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = muted,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    items(days, key = { it.date }) { day ->
                        DailyDetailCard(
                            day = day,
                            todayDate = todayDate,
                            settings = settings,
                            globalMin = globalMin,
                            globalMax = globalMax,
                            muted = muted,
                        )
                    }
                    item(key = "attribution") {
                        Text(
                            text = stringResource(R.string.attribution),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            fontSize = 11.sp,
                            color = muted,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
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
    muted: Color,
) {
    val condition = remember(day.weatherCode) { WeatherCodeMapper.describe(day.weatherCode) }
    val onSurface = MaterialTheme.colorScheme.onBackground
    val tempUnit = settings.temperatureUnit
    val label = when (day.date) {
        todayDate -> stringResource(R.string.label_today)
        else -> if (day.date < todayDate) stringResource(R.string.label_yesterday) else TimeLabels.dayLabel(day.date, todayDate)
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ZenKitShapes.Card,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.width(52.dp)) {
                    Text(
                        text = label,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = onSurface,
                    )
                    Text(
                        text = TimeLabels.shortDate(day.date),
                        fontSize = 11.sp,
                        color = muted,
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
                        color = onSurface,
                    )
                    val prob = day.precipitationProbabilityMax
                    if (prob != null) {
                        Text(
                            text = stringResource(R.string.detail_precip_prob, prob),
                            fontSize = 11.sp,
                            color = Color(0xFF2F7FE0),
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = UnitFormatter.formatTemperature(day.minTempC, tempUnit),
                        fontSize = 14.sp,
                        color = muted,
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
                        color = onSurface,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            val uvText = day.uvIndexMax?.let {
                "${TemperatureFormatter.formatOneDecimal(it)}（${TemperatureFormatter.uvLevel(it)}）"
            } ?: "--"
            Text(
                text = "${stringResource(R.string.detail_wind_max)} ${formatWindMax(day.windSpeedMaxKmh, settings.windUnit)}  ·  " +
                    "${stringResource(R.string.detail_uv)} $uvText",
                fontSize = 12.sp,
                color = muted,
            )
            val sunrise = day.sunrise?.let { TimeLabels.clockLabel(it) }
            val sunset = day.sunset?.let { TimeLabels.clockLabel(it) }
            if (sunrise != null && sunset != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.detail_sunrise_sunset, sunrise, sunset),
                    fontSize = 12.sp,
                    color = muted,
                )
            }
        }
    }
}

private fun formatWindMax(speedKmh: Double?, unit: WindUnit): String {
    if (speedKmh == null) return "--"
    return when (unit) {
        WindUnit.BEAUFORT -> "${WindFormatter.beaufortLevel(speedKmh)}级"
        WindUnit.KMH -> "${speedKmh.roundToInt()} km/h"
    }
}

@Composable
private fun DetailRangeBar(
    startFraction: Float,
    endFraction: Float,
    modifier: Modifier = Modifier,
) {
    val trackColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.10f)
    Canvas(modifier) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(color = trackColor, cornerRadius = radius)
        val left = size.width * startFraction.coerceIn(0f, 1f)
        val right = size.width * endFraction.coerceIn(0f, 1f)
        if (right - left > 1f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF64B5F6), Color(0xFFFFB74D)),
                    startX = left,
                    endX = right,
                ),
                topLeft = Offset(left, 0f),
                size = Size(right - left, size.height),
                cornerRadius = radius,
            )
        }
    }
}

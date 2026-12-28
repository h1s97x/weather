package com.zenkit.weather.ui.screen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkit.common.designsystem.ZenKitShapes
import com.zenkit.weather.R
import com.zenkit.weather.domain.mapping.TemperatureFormatter
import com.zenkit.weather.domain.mapping.TimeLabels
import com.zenkit.weather.domain.mapping.WeatherCodeMapper
import com.zenkit.weather.domain.mapping.WindFormatter
import com.zenkit.weather.domain.model.DailyPoint
import com.zenkit.weather.domain.model.WeatherSnapshot
import com.zenkit.weather.domain.weather.WeatherSlices
import com.zenkit.weather.ui.WeatherUiState
import com.zenkit.weather.ui.component.WeatherGlyph
import androidx.compose.ui.res.stringResource
import kotlin.math.roundToInt

private val RainHintColor = Color(0xFF3D8BE0)

@Composable
fun WeatherScreen(
    state: WeatherUiState,
    onRefresh: () -> Unit,
    onOpenCityManager: () -> Unit,
) {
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
            WeatherHeader(
                cityName = state.selectedCity?.name ?: stringResource(R.string.app_name),
                province = state.selectedCity?.province,
                isRefreshing = state.isRefreshing,
                onRefresh = onRefresh,
                onOpenCityManager = onOpenCityManager,
            )
            if (state.isRefreshing) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    state.snapshot != null -> WeatherContent(state)
                    state.errorMessage != null -> ErrorView(message = state.errorMessage, onRetry = onRefresh)
                    else -> LoadingView()
                }
            }
        }
    }
}

@Composable
private fun WeatherHeader(
    cityName: String,
    province: String?,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onOpenCityManager: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = cityName,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (!province.isNullOrEmpty()) {
                Text(
                    text = province,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                )
            }
        }
        TextButton(onClick = onOpenCityManager) {
            Text(stringResource(R.string.action_manage_cities))
        }
        TextButton(onClick = onRefresh, enabled = !isRefreshing) {
            Text(
                stringResource(
                    if (isRefreshing) R.string.action_refreshing else R.string.action_refresh,
                ),
            )
        }
    }
}

@Composable
private fun WeatherContent(state: WeatherUiState) {
    val snapshot = state.snapshot ?: return
    val today = remember(snapshot) {
        WeatherSlices.today(snapshot.daily, TimeLabels.dateOf(snapshot.current.time))
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        val banner = state.bannerMessage
        if (banner != null) {
            item { Banner(stringResource(R.string.banner_stale, banner)) }
        }
        item { CurrentWeatherCard(snapshot, state.fromCache, today) }
        item { HourlyForecastCard(snapshot) }
        item { DailyForecastCard(snapshot) }
        item { DetailsCard(snapshot, today) }
        item { Attribution() }
    }
}

@Composable
private fun Banner(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
        shape = ZenKitShapes.Card,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
private fun SectionCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = ZenKitShapes.Card,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
    )
}

@Composable
private fun CurrentWeatherCard(
    snapshot: WeatherSnapshot,
    fromCache: Boolean,
    today: DailyPoint?,
) {
    val current = snapshot.current
    val condition = remember(current.weatherCode) { WeatherCodeMapper.describe(current.weatherCode) }
    val muted = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f)
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = TemperatureFormatter.formatCelsius(current.temperatureC),
                    fontSize = 72.sp,
                    lineHeight = 76.sp,
                    fontWeight = FontWeight.Light,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = condition.text,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (today != null) {
                    Text(
                        text = stringResource(
                            R.string.label_today_high_low,
                            TemperatureFormatter.formatCelsius(today.maxTempC),
                            TemperatureFormatter.formatCelsius(today.minTempC),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = muted,
                    )
                }
            }
            WeatherGlyph(
                icon = condition.icon,
                isDay = current.isDay,
                modifier = Modifier.size(88.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            QuickStat(
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.label_feels_like),
                value = TemperatureFormatter.formatCelsius(current.apparentTemperatureC),
            )
            QuickStat(
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.label_humidity),
                value = stringResource(R.string.unit_percent, current.humidityPercent),
            )
            QuickStat(
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.label_wind),
                value = WindFormatter.summary(current.windSpeedKmh, current.windDirectionDegrees),
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(
                    R.string.label_updated_at,
                    TimeLabels.clockLabel(current.time),
                ),
                style = MaterialTheme.typography.labelMedium,
                color = muted,
            )
            if (fromCache) {
                Spacer(Modifier.width(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                    shape = ZenKitShapes.Pill,
                ) {
                    Text(
                        text = stringResource(R.string.label_cached),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickStat(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
private fun HourlyForecastCard(snapshot: WeatherSnapshot) {
    val hours = remember(snapshot) {
        WeatherSlices.nextHours(snapshot.hourly, snapshot.current.time, count = 24)
    }
    if (hours.isEmpty()) return
    val muted = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f)
    SectionCard {
        SectionTitle(stringResource(R.string.section_hourly))
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            items(hours, key = { it.time }) { hour ->
                val condition = WeatherCodeMapper.describe(hour.weatherCode)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = TimeLabels.hourLabel(hour.time, snapshot.current.time),
                        style = MaterialTheme.typography.labelMedium,
                        color = muted,
                    )
                    WeatherGlyph(
                        icon = condition.icon,
                        isDay = hour.isDay,
                        modifier = Modifier.size(34.dp),
                    )
                    Text(
                        text = TemperatureFormatter.formatCelsius(hour.temperatureC),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    val prob = hour.precipitationProbability
                    if (prob != null && prob >= 20) {
                        Text(
                            text = stringResource(R.string.unit_percent, prob),
                            style = MaterialTheme.typography.labelSmall,
                            color = RainHintColor,
                        )
                    } else {
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyForecastCard(snapshot: WeatherSnapshot) {
    val daily = remember(snapshot) { snapshot.daily.take(7) }
    if (daily.isEmpty()) return
    val todayDate = TimeLabels.dateOf(snapshot.current.time)
    val globalMin = remember(daily) { daily.minOf { it.minTempC } }
    val globalMax = remember(daily) { daily.maxOf { it.maxTempC } }
    val muted = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f)
    SectionCard {
        SectionTitle(stringResource(R.string.section_daily))
        Spacer(Modifier.height(6.dp))
        daily.forEach { day ->
            val condition = WeatherCodeMapper.describe(day.weatherCode)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.width(52.dp)) {
                    Text(
                        text = TimeLabels.dayLabel(day.date, todayDate),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = TimeLabels.shortDate(day.date),
                        style = MaterialTheme.typography.labelSmall,
                        color = muted,
                    )
                }
                WeatherGlyph(
                    icon = condition.icon,
                    isDay = true,
                    modifier = Modifier.size(30.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = condition.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val prob = day.precipitationProbabilityMax
                    if (prob != null && prob >= 20) {
                        Text(
                            text = stringResource(R.string.label_precip_probability, prob),
                            style = MaterialTheme.typography.labelSmall,
                            color = RainHintColor,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = TemperatureFormatter.formatCelsius(day.minTempC),
                        style = MaterialTheme.typography.bodyMedium,
                        color = muted,
                    )
                    Spacer(Modifier.width(6.dp))
                    TempRangeBar(
                        startFraction = temperatureFraction(day.minTempC, globalMin, globalMax),
                        endFraction = temperatureFraction(day.maxTempC, globalMin, globalMax),
                        modifier = Modifier
                            .width(52.dp)
                            .height(5.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = TemperatureFormatter.formatCelsius(day.maxTempC),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }
    }
}

private fun temperatureFraction(value: Double, min: Double, max: Double): Float {
    val span = max - min
    if (span < 0.01) return 0.5f
    return ((value - min) / span).toFloat().coerceIn(0f, 1f)
}

@Composable
private fun TempRangeBar(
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

private data class DetailItem(val label: String, val value: String, val secondary: String? = null)

@Composable
private fun DetailsCard(snapshot: WeatherSnapshot, today: DailyPoint?) {
    val current = snapshot.current
    val items = listOf(
        DetailItem(
            stringResource(R.string.label_feels_like),
            TemperatureFormatter.formatCelsius(current.apparentTemperatureC),
        ),
        DetailItem(
            stringResource(R.string.label_humidity),
            stringResource(R.string.unit_percent, current.humidityPercent),
        ),
        DetailItem(
            stringResource(R.string.label_wind),
            WindFormatter.summary(current.windSpeedKmh, current.windDirectionDegrees),
            stringResource(R.string.unit_kmh, TemperatureFormatter.formatOneDecimal(current.windSpeedKmh)),
        ),
        DetailItem(
            stringResource(R.string.label_pressure),
            current.pressureHpa?.let { stringResource(R.string.unit_hpa, it.roundToInt()) } ?: "--",
        ),
        DetailItem(
            stringResource(R.string.label_precipitation),
            stringResource(R.string.unit_mm, TemperatureFormatter.formatOneDecimal(current.precipitationMm)),
        ),
        DetailItem(
            stringResource(R.string.label_uv),
            today?.uvIndexMax?.let {
                "${TemperatureFormatter.formatOneDecimal(it)}（${TemperatureFormatter.uvLevel(it)}）"
            } ?: "--",
        ),
        DetailItem(
            stringResource(R.string.label_sunrise),
            today?.sunrise?.let { TimeLabels.clockLabel(it) } ?: "--",
        ),
        DetailItem(
            stringResource(R.string.label_sunset),
            today?.sunset?.let { TimeLabels.clockLabel(it) } ?: "--",
        ),
    )
    SectionCard {
        SectionTitle(stringResource(R.string.section_details))
        Spacer(Modifier.height(8.dp))
        items.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
            ) {
                rowItems.forEach { item ->
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                        )
                        Text(
                            text = item.value,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        if (item.secondary != null) {
                            Text(
                                text = item.secondary,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Attribution() {
    Text(
        text = stringResource(R.string.attribution),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.45f),
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun LoadingView() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.loading_weather),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
        )
    }
}

@Composable
private fun ErrorView(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.empty_no_data),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Text(stringResource(R.string.action_retry))
        }
    }
}

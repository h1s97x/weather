package com.zenkit.weather.ui.screen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkit.common.designsystem.ZenKitShapes
import com.zenkit.weather.R
import com.zenkit.weather.domain.life.LifeIndex
import com.zenkit.weather.domain.life.LifeIndexCalculator
import com.zenkit.weather.domain.mapping.AqiInfo
import com.zenkit.weather.domain.mapping.ChinaAqi
import com.zenkit.weather.domain.mapping.TemperatureFormatter
import com.zenkit.weather.domain.mapping.TimeLabels
import com.zenkit.weather.domain.mapping.UnitFormatter
import com.zenkit.weather.domain.mapping.WeatherCodeMapper
import com.zenkit.weather.domain.model.AirQualityData
import com.zenkit.weather.domain.model.CurrentWeather
import com.zenkit.weather.domain.model.DailyPoint
import com.zenkit.weather.domain.model.TemperatureUnit
import com.zenkit.weather.domain.model.WeatherSettings
import com.zenkit.weather.domain.model.WeatherSnapshot
import com.zenkit.weather.domain.weather.HourlyStrip
import com.zenkit.weather.domain.weather.HourlyStripItem
import com.zenkit.weather.domain.weather.SunCycle
import com.zenkit.weather.domain.weather.SunCycleCalculator
import com.zenkit.weather.domain.weather.WeatherSlices
import com.zenkit.weather.ui.SkyMood
import com.zenkit.weather.ui.SkyPalette
import com.zenkit.weather.ui.SkyThemes
import com.zenkit.weather.ui.WeatherUiState
import com.zenkit.weather.ui.component.AqiScaleBar
import com.zenkit.weather.ui.component.DailyLineChart
import com.zenkit.weather.ui.component.LifeIllustration
import com.zenkit.weather.ui.component.WeatherGlyph
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val CardColor = Color(0xF5FFFFFF)
private val CardText = Color(0xFF1B2430)
private val CardMuted = Color(0xFF1B2430).copy(alpha = 0.58f)
private val InnerTile = Color(0xFFF2F5F9)
private val AccentOrange = Color(0xFFFE8B28)
private val RainHintColor = Color(0xFF2F7FE0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherScreen(
    state: WeatherUiState,
    onRefresh: () -> Unit,
    onOpenCityManager: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDailyDetail: () -> Unit,
) {
    val snapshot = state.snapshot
    val current = snapshot?.current
    val palette = remember(current?.weatherCode, current?.isDay) {
        if (current != null) SkyThemes.paletteFor(current.weatherCode, current.isDay) else SkyThemes.paletteFor(SkyMood.CLEAR_DAY)
    }
    val today = remember(snapshot) {
        snapshot?.let { WeatherSlices.today(it.daily, TimeLabels.dateOf(it.current.time)) }
    }
    val aqi = remember(snapshot?.airQuality) { ChinaAqi.compute(snapshot?.airQuality) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to palette.top,
                    0.42f to palette.mid,
                    1f to palette.bottom,
                ),
            ),
    ) {
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "header") {
                    HeaderRow(
                        state = state,
                        palette = palette,
                        onOpenCityManager = onOpenCityManager,
                        onOpenSettings = onOpenSettings,
                        onRefresh = onRefresh,
                    )
                }
                val banner = state.bannerMessage
                if (banner != null) {
                    item(key = "banner") { Banner(banner) }
                }
                when {
                    snapshot != null -> {
                        item(key = "current") { CurrentBlock(snapshot, state, palette, today, aqi) }
                        item(key = "life") {
                            val lifeItems = remember(snapshot, aqi) { LifeIndexCalculator.compute(snapshot, aqi) }
                            LifeCard(lifeItems)
                        }
                        item(key = "hourly") { HourlyCard(snapshot, state.settings.temperatureUnit, today) }
                        item(key = "daily") {
                            DailyCard(
                                snapshot = snapshot,
                                tempUnit = state.settings.temperatureUnit,
                                todayDate = TimeLabels.dateOf(snapshot.current.time),
                                onOpenDailyDetail = onOpenDailyDetail,
                            )
                        }
                        item(key = "aqi") { AqiCard(snapshot.airQuality, aqi) }
                        item(key = "metrics") { MetricsCard(snapshot, state.settings, today) }
                        item(key = "sun") {
                            val cycle = today?.let {
                                SunCycleCalculator.compute(it.sunrise, it.sunset, snapshot.current.time)
                            }
                            if (cycle != null) SunCard(cycle)
                        }
                        item(key = "footer") { Footer(snapshot, state.fromCache, palette) }
                    }

                    state.errorMessage != null -> {
                        val error = state.errorMessage
                        item(key = "error") { ErrorView(message = error, palette = palette, onRetry = onRefresh) }
                    }

                    else -> item(key = "loading") { LoadingView(palette) }
                }
            }
        }
    }
}

@Composable
private fun HeaderRow(
    state: WeatherUiState,
    palette: SkyPalette,
    onOpenCityManager: () -> Unit,
    onOpenSettings: () -> Unit,
    onRefresh: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = state.selectedCity?.name ?: stringResource(R.string.app_name),
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = palette.onSky,
            )
            val province = state.selectedCity?.province
            if (!province.isNullOrEmpty()) {
                Text(
                    text = province,
                    fontSize = 12.sp,
                    color = palette.onSkyMuted,
                )
            }
        }
        Box {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable { menuOpen = true },
                contentAlignment = Alignment.Center,
            ) {
                MoreDots(color = palette.onSky)
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.cities_title)) },
                    onClick = {
                        menuOpen = false
                        onOpenCityManager()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.settings_title)) },
                    onClick = {
                        menuOpen = false
                        onOpenSettings()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_refresh)) },
                    onClick = {
                        menuOpen = false
                        onRefresh()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_about)) },
                    onClick = {
                        menuOpen = false
                        onOpenSettings()
                    },
                )
            }
        }
    }
}

@Composable
private fun MoreDots(color: Color) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val r = size.minDimension * 0.11f
        val cy = size.height / 2f
        listOf(0.16f, 0.5f, 0.84f).forEach { fx ->
            drawCircle(color = color, radius = r, center = Offset(size.width * fx, cy))
        }
    }
}

@Composable
private fun Banner(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFFFFF3E0),
        shape = ZenKitShapes.Card,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            fontSize = 12.sp,
            color = Color(0xFF8A4B00),
        )
    }
}

@Composable
private fun CurrentBlock(
    snapshot: WeatherSnapshot,
    state: WeatherUiState,
    palette: SkyPalette,
    today: DailyPoint?,
    aqi: AqiInfo?,
) {
    val current: CurrentWeather = snapshot.current
    val condition = remember(current.weatherCode) { WeatherCodeMapper.describe(current.weatherCode) }
    val tempUnit = state.settings.temperatureUnit
    val highLow = today?.let {
        "${UnitFormatter.formatTemperature(it.minTempC, tempUnit)} / ${UnitFormatter.formatTemperature(it.maxTempC, tempUnit)}"
    }
    val aqiText = aqi?.let { stringResource(R.string.label_air_quality_short, it.levelName, it.aqi) }
    val summaryLine = listOfNotNull(condition.text, highLow, aqiText).joinToString("  ")
    val updatedText = stringResource(R.string.label_updated_at, TimeLabels.clockLabel(current.time)) +
        if (state.fromCache) " · " + stringResource(R.string.label_cached) else ""

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            WeatherGlyph(
                icon = condition.icon,
                isDay = current.isDay,
                modifier = Modifier.size(72.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = UnitFormatter.formatTemperature(current.temperatureC, tempUnit),
                fontSize = 88.sp,
                lineHeight = 92.sp,
                fontWeight = FontWeight.Light,
                color = palette.onSky,
            )
        }
        Text(
            text = summaryLine,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = palette.onSky,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = updatedText,
            fontSize = 12.sp,
            color = palette.onSkyMuted,
        )
        if (state.isRefreshing) {
            Spacer(Modifier.height(6.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = palette.onSky,
                strokeWidth = 2.dp,
            )
        }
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
        color = CardColor,
    ) {
        Column(modifier = Modifier.padding(14.dp), content = content)
    }
}

@Composable
private fun CardTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        color = CardText,
    )
}

@Composable
private fun LifeCard(items: List<LifeIndex>) {
    if (items.isEmpty()) return
    SectionCard {
        CardTitle(stringResource(R.string.section_life))
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(items, key = { it.kind.name }) { item ->
                Column(
                    modifier = Modifier
                        .width(140.dp)
                        .height(188.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(InnerTile)
                        .padding(12.dp),
                ) {
                    LifeIllustration(kind = item.kind, modifier = Modifier.size(46.dp))
                    Spacer(Modifier.height(6.dp))
                    Text(text = item.kind.title, fontSize = 12.sp, color = CardMuted)
                    Text(
                        text = item.summary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CardText,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = item.detail,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = CardMuted,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun HourlyCard(snapshot: WeatherSnapshot, tempUnit: TemperatureUnit, today: DailyPoint?) {
    val items = remember(snapshot, today) {
        HourlyStrip.build(
            hourly = snapshot.hourly,
            currentTimeIso = snapshot.current.time,
            sunriseIso = today?.sunrise,
            sunsetIso = today?.sunset,
            count = 24,
        )
    }
    if (items.isEmpty()) return
    SectionCard {
        CardTitle(stringResource(R.string.section_hourly))
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items(
                items = items,
                key = { item ->
                    when (item) {
                        is HourlyStripItem.Hour -> "h_${item.point.time}"
                        is HourlyStripItem.Sunrise -> "sunrise_${item.timeIso}"
                        is HourlyStripItem.Sunset -> "sunset_${item.timeIso}"
                    }
                },
            ) { item ->
                when (item) {
                    is HourlyStripItem.Hour -> {
                        val hour = item.point
                        val condition = remember(hour.weatherCode) { WeatherCodeMapper.describe(hour.weatherCode) }
                        val isNow = TimeLabels.hourLabel(hour.time, snapshot.current.time) == "现在"
                        Column(
                            modifier = Modifier.width(48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = TimeLabels.hourLabel(hour.time, snapshot.current.time),
                                fontSize = 12.sp,
                                fontWeight = if (isNow) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isNow) CardText else CardMuted,
                            )
                            WeatherGlyph(
                                icon = condition.icon,
                                isDay = hour.isDay,
                                modifier = Modifier.size(30.dp),
                            )
                            Text(
                                text = UnitFormatter.formatTemperature(hour.temperatureC, tempUnit),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = CardText,
                            )
                            val prob = hour.precipitationProbability
                            if (prob != null && prob >= 20) {
                                Text(
                                    text = stringResource(R.string.unit_percent, prob),
                                    fontSize = 11.sp,
                                    color = RainHintColor,
                                )
                            } else {
                                Spacer(Modifier.height(14.dp))
                            }
                        }
                    }

                    is HourlyStripItem.Sunrise -> SunEventItem(
                        label = stringResource(R.string.label_sunrise),
                        timeText = TimeLabels.clockLabel(item.timeIso),
                        isSunrise = true,
                    )

                    is HourlyStripItem.Sunset -> SunEventItem(
                        label = stringResource(R.string.label_sunset),
                        timeText = TimeLabels.clockLabel(item.timeIso),
                        isSunrise = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun SunEventItem(label: String, timeText: String, isSunrise: Boolean) {
    Column(
        modifier = Modifier.width(52.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(text = label, fontSize = 12.sp, color = AccentOrange, fontWeight = FontWeight.Medium)
        SunEventIcon(isSunrise = isSunrise, modifier = Modifier.size(30.dp))
        Text(text = timeText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = CardText)
    }
}

@Composable
private fun SunEventIcon(isSunrise: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val horizonY = h * 0.72f
        val cx = w / 2f
        val r = w * 0.17f
        val sun = Color(0xFFFFB300)
        for (i in 0 until 5) {
            val rad = Math.toRadians((200 + i * 35).toDouble())
            val dx = cos(rad).toFloat()
            val dy = sin(rad).toFloat()
            drawLine(
                color = sun,
                start = Offset(cx + dx * r * 1.35f, horizonY + dy * r * 1.35f),
                end = Offset(cx + dx * r * 1.85f, horizonY + dy * r * 1.85f),
                strokeWidth = w * 0.045f,
                cap = StrokeCap.Round,
            )
        }
        drawArc(
            color = sun,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(cx - r, horizonY - r),
            size = Size(r * 2f, r * 2f),
        )
        drawLine(
            color = Color(0xFF7A8BA0),
            start = Offset(w * 0.06f, horizonY),
            end = Offset(w * 0.94f, horizonY),
            strokeWidth = w * 0.055f,
            cap = StrokeCap.Round,
        )
        // 日出向上 / 日落向下的箭头
        val arrowColor = Color(0xFFFF8A3C)
        val ax = w * 0.88f
        val sw = w * 0.05f
        if (isSunrise) {
            drawLine(arrowColor, Offset(ax, h * 0.56f), Offset(ax, h * 0.16f), sw, StrokeCap.Round)
            drawLine(arrowColor, Offset(ax, h * 0.16f), Offset(ax - w * 0.075f, h * 0.3f), sw, StrokeCap.Round)
            drawLine(arrowColor, Offset(ax, h * 0.16f), Offset(ax + w * 0.075f, h * 0.3f), sw, StrokeCap.Round)
        } else {
            drawLine(arrowColor, Offset(ax, h * 0.16f), Offset(ax, h * 0.56f), sw, StrokeCap.Round)
            drawLine(arrowColor, Offset(ax, h * 0.56f), Offset(ax - w * 0.075f, h * 0.42f), sw, StrokeCap.Round)
            drawLine(arrowColor, Offset(ax, h * 0.56f), Offset(ax + w * 0.075f, h * 0.42f), sw, StrokeCap.Round)
        }
    }
}

@Composable
private fun DailyCard(
    snapshot: WeatherSnapshot,
    tempUnit: TemperatureUnit,
    todayDate: String,
    onOpenDailyDetail: () -> Unit,
) {
    var lineView by rememberSaveable { mutableStateOf(true) }
    val allDays = remember(snapshot) { snapshot.daily.takeLast(8) }
    if (allDays.isEmpty()) return
    val listDays = remember(allDays, todayDate) {
        allDays.filter { it.date >= todayDate }.ifEmpty { allDays }
    }
    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CardTitle(stringResource(R.string.section_daily), modifier = Modifier.weight(1f))
            ViewToggle(
                lineSelected = lineView,
                lineLabel = stringResource(R.string.daily_view_line),
                listLabel = stringResource(R.string.daily_view_list),
                onLine = { lineView = true },
                onList = { lineView = false },
            )
        }
        Spacer(Modifier.height(8.dp))
        if (lineView) {
            DailyLineChart(
                days = allDays,
                todayDateIso = todayDate,
                tempUnit = tempUnit,
            )
        } else {
            DailyList(days = listDays, todayDate = todayDate, tempUnit = tempUnit)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(
                onClick = onOpenDailyDetail,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            ) {
                Text(
                    text = stringResource(R.string.daily_view_detail) + " ›",
                    fontSize = 13.sp,
                    color = AccentOrange,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun ViewToggle(
    lineSelected: Boolean,
    lineLabel: String,
    listLabel: String,
    onLine: () -> Unit,
    onList: () -> Unit,
) {
    Surface(color = InnerTile, shape = ZenKitShapes.Pill) {
        Row(modifier = Modifier.padding(2.dp)) {
            listOf(lineLabel to lineSelected, listLabel to !lineSelected).forEachIndexed { index, (label, selected) ->
                Box(
                    modifier = Modifier
                        .clip(ZenKitShapes.Pill)
                        .background(if (selected) AccentOrange else Color.Transparent)
                        .clickable { if (index == 0) onLine() else onList() }
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (selected) Color.White else CardMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyList(days: List<DailyPoint>, todayDate: String, tempUnit: TemperatureUnit) {
    val globalMin = remember(days) { days.minOf { it.minTempC } }
    val globalMax = remember(days) { days.maxOf { it.maxTempC } }
    val todayLabel = stringResource(R.string.label_today)
    Column {
        days.forEach { day ->
            val condition = remember(day.weatherCode) { WeatherCodeMapper.describe(day.weatherCode) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.width(52.dp)) {
                    Text(
                        text = if (day.date == todayDate) todayLabel else TimeLabels.dayLabel(day.date, todayDate),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = CardText,
                    )
                    Text(
                        text = TimeLabels.shortDate(day.date),
                        fontSize = 11.sp,
                        color = CardMuted,
                    )
                }
                WeatherGlyph(
                    icon = condition.icon,
                    isDay = true,
                    modifier = Modifier.size(28.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = condition.text,
                        fontSize = 13.sp,
                        color = CardText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val prob = day.precipitationProbabilityMax
                    if (prob != null && prob >= 20) {
                        Text(
                            text = stringResource(R.string.label_precip_probability_value, prob),
                            fontSize = 11.sp,
                            color = RainHintColor,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = UnitFormatter.formatTemperature(day.minTempC, tempUnit),
                        fontSize = 13.sp,
                        color = CardMuted,
                    )
                    Spacer(Modifier.width(5.dp))
                    TempRangeBar(
                        startFraction = temperatureFraction(day.minTempC, globalMin, globalMax),
                        endFraction = temperatureFraction(day.maxTempC, globalMin, globalMax),
                        modifier = Modifier
                            .width(52.dp)
                            .height(5.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = UnitFormatter.formatTemperature(day.maxTempC, tempUnit),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CardText,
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
    val trackColor = Color(0xFF1B2430).copy(alpha = 0.10f)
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

@Composable
private fun AqiCard(air: AirQualityData?, aqi: AqiInfo?) {
    SectionCard {
        CardTitle(stringResource(R.string.section_aqi))
        Spacer(Modifier.height(8.dp))
        if (aqi == null || air == null) {
            Text(text = stringResource(R.string.aqi_empty), fontSize = 13.sp, color = CardMuted)
            return@SectionCard
        }
        val levelColor = Color(aqi.colorArgb)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = aqi.aqi.toString(),
                fontSize = 38.sp,
                fontWeight = FontWeight.Bold,
                color = levelColor,
            )
            Spacer(Modifier.width(10.dp))
            Surface(color = levelColor, shape = ZenKitShapes.Pill) {
                Text(
                    text = aqi.levelName,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                )
            }
            Spacer(Modifier.weight(1f))
            val primary = aqi.primaryPollutant
            if (primary != null) {
                Text(
                    text = stringResource(R.string.aqi_primary_pollutant, primary),
                    fontSize = 11.sp,
                    color = CardMuted,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        AqiScaleBar(aqi = aqi.aqi)
        Spacer(Modifier.height(6.dp))
        Text(
            text = aqi.advice,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = CardMuted,
        )
        val pollutants = listOfNotNull(
            air.pm25?.let { "PM2.5" to "${it.roundToInt()} μg/m³" },
            air.pm10?.let { "PM10" to "${it.roundToInt()} μg/m³" },
            air.ozone?.let { "O₃" to "${it.roundToInt()} μg/m³" },
            air.no2?.let { "NO₂" to "${it.roundToInt()} μg/m³" },
            air.so2?.let { "SO₂" to "${it.roundToInt()} μg/m³" },
            air.co?.let { "CO" to "${TemperatureFormatter.formatOneDecimal(it / 1000.0)} mg/m³" },
        )
        if (pollutants.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            pollutants.chunked(3).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    row.forEach { (name, value) ->
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = name, fontSize = 11.sp, color = CardMuted)
                            Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = CardText)
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun MetricsCard(snapshot: WeatherSnapshot, settings: WeatherSettings, today: DailyPoint?) {
    val current = snapshot.current
    val tempUnit = settings.temperatureUnit
    val metrics: List<Pair<String, String>> = listOf(
        stringResource(R.string.label_uv) to (
            today?.uvIndexMax?.let {
                "${TemperatureFormatter.formatOneDecimal(it)}（${TemperatureFormatter.uvLevel(it)}）"
            } ?: "--"
            ),
        stringResource(R.string.label_feels_like) to UnitFormatter.formatTemperature(current.apparentTemperatureC, tempUnit),
        stringResource(R.string.label_humidity) to stringResource(R.string.unit_percent, current.humidityPercent),
        stringResource(R.string.label_wind) to UnitFormatter.formatWind(
            current.windSpeedKmh,
            current.windDirectionDegrees,
            settings.windUnit,
        ),
        stringResource(R.string.label_pressure) to UnitFormatter.formatPressure(current.pressureHpa),
        stringResource(R.string.label_visibility) to UnitFormatter.formatVisibility(
            current.visibilityMeters,
            settings.visibilityUnit,
        ),
        stringResource(R.string.label_precipitation) to UnitFormatter.formatPrecipitation(current.precipitationMm),
        stringResource(R.string.label_precip_probability) to (
            today?.precipitationProbabilityMax?.let { stringResource(R.string.unit_percent, it) } ?: "--"
            ),
    )
    SectionCard {
        CardTitle(stringResource(R.string.section_details))
        Spacer(Modifier.height(8.dp))
        metrics.chunked(2).forEach { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                row.forEach { (label, value) ->
                    MetricTile(modifier = Modifier.weight(1f), label = label, value = value)
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MetricTile(modifier: Modifier = Modifier, label: String, value: String) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(InnerTile)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(text = label, fontSize = 11.sp, color = CardMuted)
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = CardText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SunCard(cycle: SunCycle) {
    SectionCard {
        CardTitle(stringResource(R.string.section_sun))
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(R.string.label_sunrise), fontSize = 12.sp, color = CardMuted)
                Text(text = cycle.sunriseClock, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = CardText)
            }
            Text(
                text = stringResource(
                    R.string.sun_day_length,
                    SunCycleCalculator.formatDayLength(cycle.dayLengthMinutes),
                ),
                fontSize = 12.sp,
                color = CardMuted,
            )
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text(text = stringResource(R.string.label_sunset), fontSize = 12.sp, color = CardMuted)
                Text(text = cycle.sunsetClock, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = CardText)
            }
        }
        Spacer(Modifier.height(8.dp))
        SunProgressBar(progress = cycle.progress)
    }
}

@Composable
private fun SunProgressBar(progress: Float) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(24.dp),
    ) {
        val pad = 8.dp.toPx()
        val y = size.height / 2f
        val startX = pad
        val endX = size.width - pad
        val stroke = 5.dp.toPx()
        drawLine(
            color = Color(0xFFE3E8EF),
            start = Offset(startX, y),
            end = Offset(endX, y),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        val fraction = progress.coerceIn(0f, 1f)
        val px = startX + (endX - startX) * fraction
        if (px > startX) {
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFFFFD27D), Color(0xFFFF8A3C)),
                    startX = startX,
                    endX = endX,
                ),
                start = Offset(startX, y),
                end = Offset(px, y),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
        drawCircle(color = Color(0xFFFFF3E0), radius = 9.dp.toPx(), center = Offset(px, y))
        drawCircle(color = Color(0xFFFF9F43), radius = 6.dp.toPx(), center = Offset(px, y))
    }
}

@Composable
private fun Footer(snapshot: WeatherSnapshot, fromCache: Boolean, palette: SkyPalette) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val updated = stringResource(R.string.label_updated_at, TimeLabels.clockLabel(snapshot.current.time)) +
            if (fromCache) " · " + stringResource(R.string.label_cached) else ""
        Text(text = updated, fontSize = 12.sp, color = palette.footerText)
        Spacer(Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.attribution),
            fontSize = 11.sp,
            color = palette.footerText.copy(alpha = 0.8f),
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.attribution_license),
            fontSize = 10.sp,
            color = palette.footerText.copy(alpha = 0.6f),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun LoadingView(palette: SkyPalette) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 140.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp)
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.loading_weather),
            fontSize = 14.sp,
            color = palette.onSkyMuted,
        )
    }
}

@Composable
private fun ErrorView(message: String, palette: SkyPalette, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 110.dp, start = 24.dp, end = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.empty_no_data),
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.onSky,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = message,
            fontSize = 14.sp,
            color = palette.onSkyMuted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onRetry,
            shape = ZenKitShapes.Pill,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = Color(0xFF2F6FBF),
            ),
        ) {
            Text(stringResource(R.string.action_retry), fontWeight = FontWeight.Medium)
        }
    }
}

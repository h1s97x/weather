package com.zenkit.weather.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkit.common.designsystem.ZenKitShapes
import com.zenkit.weather.R
import com.zenkit.weather.domain.life.LifeIndex
import com.zenkit.weather.domain.life.LifeIndexCalculator
import com.zenkit.weather.domain.mapping.AqiForecastCalculator
import com.zenkit.weather.domain.mapping.AqiInfo
import com.zenkit.weather.domain.mapping.ChinaAqi
import com.zenkit.weather.domain.mapping.PollutantReading
import com.zenkit.weather.domain.mapping.TemperatureFormatter
import com.zenkit.weather.domain.mapping.TimeLabels
import com.zenkit.weather.domain.mapping.UnitFormatter
import com.zenkit.weather.domain.mapping.WeatherCodeMapper
import com.zenkit.weather.domain.model.AirQualityData
import com.zenkit.weather.domain.model.CurrentWeather
import com.zenkit.weather.domain.model.DailyPoint
import com.zenkit.weather.domain.model.MinutelyPoint
import com.zenkit.weather.domain.model.TemperatureUnit
import com.zenkit.weather.domain.model.WeatherSettings
import com.zenkit.weather.domain.model.WeatherSnapshot
import com.zenkit.weather.domain.weather.HourlyChart
import com.zenkit.weather.domain.weather.HourlyStrip
import com.zenkit.weather.domain.weather.HourlyStripItem
import com.zenkit.weather.domain.weather.MoonPhaseCalculator
import com.zenkit.weather.domain.weather.PrecipNowcastCalculator
import com.zenkit.weather.domain.weather.SunCycle
import com.zenkit.weather.domain.weather.SunCycleCalculator
import com.zenkit.weather.domain.weather.WeatherSlices
import com.zenkit.weather.text.rememberWeatherTexts
import com.zenkit.weather.ui.ColorContrast
import com.zenkit.weather.ui.SkyMood
import com.zenkit.weather.ui.SkyPalette
import com.zenkit.weather.ui.SkyThemes
import com.zenkit.weather.ui.WeatherRadii
import com.zenkit.weather.ui.WeatherTheme
import com.zenkit.weather.ui.WeatherUiState
import com.zenkit.weather.ui.component.AnimatedValueText
import com.zenkit.weather.ui.component.AqiScaleBar
import com.zenkit.weather.ui.component.DailyLineChart
import com.zenkit.weather.ui.component.HourlyCurveChart
import com.zenkit.weather.ui.component.LifeIllustration
import com.zenkit.weather.ui.component.MoonGlyph
import com.zenkit.weather.ui.component.RevealOnEnter
import com.zenkit.weather.ui.component.SkyBackdrop
import com.zenkit.weather.ui.component.WeatherCard
import com.zenkit.weather.ui.component.WeatherGlyph
import com.zenkit.weather.ui.component.bouncyClickable
import com.zenkit.weather.ui.component.moonPhaseName
import com.zenkit.weather.ui.component.rememberPressScale
import com.zenkit.weather.ui.component.shimmer
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherScreen(
    state: WeatherUiState,
    onRefresh: () -> Unit,
    onOpenCityManager: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenDailyDetail: () -> Unit,
) {
    val colors = WeatherTheme.colors
    val snapshot = state.snapshot
    val current = snapshot?.current
    val dark = colors.isDark
    val palette = remember(current?.weatherCode, current?.isDay, dark) {
        if (current != null) SkyThemes.paletteFor(current.weatherCode, current.isDay, dark) else SkyThemes.paletteFor(SkyMood.CLEAR_DAY, dark)
    }
    val mood = remember(current?.weatherCode, current?.isDay) {
        if (current != null) SkyThemes.moodFor(current.weatherCode, current.isDay) else SkyMood.CLEAR_DAY
    }
    // 城市切换 / 天气变化 / 昼夜切换时，天空渐变平滑过渡
    val skyTop by animateColorAsState(palette.top, tween(durationMillis = 750, easing = FastOutSlowInEasing), label = "skyTop")
    val skyMid by animateColorAsState(palette.mid, tween(durationMillis = 750, easing = FastOutSlowInEasing), label = "skyMid")
    val skyBottom by animateColorAsState(palette.bottom, tween(durationMillis = 750, easing = FastOutSlowInEasing), label = "skyBottom")
    val skyGlow by animateColorAsState(palette.glow, tween(durationMillis = 750, easing = FastOutSlowInEasing), label = "skyGlow")
    val animatedPalette = palette.copy(top = skyTop, mid = skyMid, bottom = skyBottom, glow = skyGlow)

    val today = remember(snapshot) {
        snapshot?.let { WeatherSlices.today(it.daily, TimeLabels.dateOf(it.current.time)) }
    }
    val texts = rememberWeatherTexts()
    val aqi = remember(snapshot?.airQuality, texts) { ChinaAqi.compute(snapshot?.airQuality, texts) }

    // 下拉刷新触发时给一次轻触感
    val haptics = LocalHapticFeedback.current
    var wasRefreshing by remember { mutableStateOf(false) }
    LaunchedEffect(state.isRefreshing) {
        if (state.isRefreshing && !wasRefreshing) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        wasRefreshing = state.isRefreshing
    }

    val pullState = rememberPullToRefreshState()
    val revealKey = "${state.selectedCity?.id}|${snapshot?.current?.time?.take(13)}"

    Box(modifier = Modifier.fillMaxSize()) {
        SkyBackdrop(palette = animatedPalette, modifier = Modifier.fillMaxSize(), mood = mood)
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = onRefresh,
            state = pullState,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullState,
                    isRefreshing = state.isRefreshing,
                    modifier = Modifier.align(Alignment.TopCenter),
                    containerColor = colors.cardElevated,
                    color = colors.accent,
                )
            },
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "header") {
                    HeaderRow(
                        state = state,
                        palette = animatedPalette,
                        onOpenCityManager = onOpenCityManager,
                        onOpenSettings = onOpenSettings,
                        onOpenAbout = onOpenAbout,
                        onRefresh = onRefresh,
                    )
                }
                val banner = state.bannerMessage
                if (banner != null) {
                    item(key = "banner") {
                        RevealOnEnter(key = "banner|$banner", index = 0, offsetY = 14.dp) {
                            Banner(banner)
                        }
                    }
                }
                when {
                    snapshot != null -> {
                        item(key = "current") {
                            RevealOnEnter(key = "current|$revealKey", index = 0) {
                                CurrentBlock(snapshot, state, animatedPalette, today, aqi)
                            }
                        }
                        if (snapshot.minutely.isNotEmpty()) {
                            item(key = "precip") {
                                RevealOnEnter(key = "precip|$revealKey", index = 1) {
                                    PrecipNowcastCard(snapshot.minutely, snapshot.current.time)
                                }
                            }
                        }
                        item(key = "life") {
                            val lifeItems = remember(snapshot, aqi, texts) { LifeIndexCalculator.compute(snapshot, aqi, texts) }
                            RevealOnEnter(key = "life|$revealKey", index = 2) { LifeCard(lifeItems) }
                        }
                        item(key = "hourly") {
                            RevealOnEnter(key = "hourly|$revealKey", index = 3) {
                                HourlyCard(snapshot, state.settings.temperatureUnit, today)
                            }
                        }
                        item(key = "daily") {
                            RevealOnEnter(key = "daily|$revealKey", index = 4) {
                                DailyCard(
                                    snapshot = snapshot,
                                    tempUnit = state.settings.temperatureUnit,
                                    todayDate = TimeLabels.dateOf(snapshot.current.time),
                                    onOpenDailyDetail = onOpenDailyDetail,
                                )
                            }
                        }
                        item(key = "aqi") {
                            RevealOnEnter(key = "aqi|$revealKey", index = 5) { AqiCard(snapshot.airQuality, aqi, snapshot.current.time) }
                        }
                        item(key = "metrics") {
                            RevealOnEnter(key = "metrics|$revealKey", index = 6) {
                                MetricsCard(snapshot, state.settings, today)
                            }
                        }
                        item(key = "sun") {
                            val cycle = today?.let {
                                SunCycleCalculator.compute(it.sunrise, it.sunset, snapshot.current.time)
                            }
                            val hasMoon = today?.let {
                                it.moonPhase != null || it.moonrise != null || it.moonset != null
                            } == true
                            if (cycle != null || hasMoon) {
                                RevealOnEnter(key = "sun|$revealKey", index = 7) { SunCard(cycle, today) }
                            }
                        }
                        item(key = "footer") { Footer(snapshot, state.fromCache, animatedPalette) }
                    }

                    state.errorMessage != null -> {
                        val error = state.errorMessage
                        item(key = "error") {
                            RevealOnEnter(key = "error|$error", index = 0) {
                                ErrorView(message = error, onRetry = onRefresh)
                            }
                        }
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
    onOpenAbout: () -> Unit,
    onRefresh: () -> Unit,
) {
    val colors = WeatherTheme.colors
    val haptics = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction, pressedScale = 0.88f)
    val cityName = state.selectedCity?.name ?: stringResource(R.string.app_name)
    val moreLabel = stringResource(R.string.action_more)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            AnimatedContent(
                targetState = cityName,
                transitionSpec = {
                    (slideInVertically(tween(300, easing = FastOutSlowInEasing)) { -it / 3 } + fadeIn(tween(220))) togetherWith
                        (slideOutVertically(tween(200)) { it / 3 } + fadeOut(tween(150)))
                },
                label = "cityName",
            ) { name ->
                Text(
                    text = name,
                    fontSize = 28.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2).sp,
                    color = palette.onSky,
                )
            }
            val province = state.selectedCity?.province
            if (!province.isNullOrEmpty()) {
                Text(
                    text = province,
                    modifier = Modifier.padding(top = 1.dp),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.3.sp,
                    color = palette.onSkyMuted,
                )
            }
        }
        Box {
            // 触控目标 48dp，内部圆形玻璃底 42dp
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(CircleShape)
                    .semantics { contentDescription = moreLabel }
                    .clickable(
                        interactionSource = interaction,
                        indication = LocalIndication.current,
                        role = Role.Button,
                    ) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        menuOpen = true
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = if (colors.isDark) 0.12f else 0.20f))
                        .border(1.dp, Color.White.copy(alpha = 0.26f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    MoreDots(color = palette.onSky)
                }
            }
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                shape = RoundedCornerShape(20.dp),
                containerColor = colors.cardElevated,
                tonalElevation = 0.dp,
                shadowElevation = 10.dp,
                border = androidx.compose.foundation.BorderStroke(1.dp, colors.cardBorderElevated),
            ) {
                val textColor = colors.cardText
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.cities_title), color = textColor) },
                    onClick = {
                        menuOpen = false
                        onOpenCityManager()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.settings_title), color = textColor) },
                    onClick = {
                        menuOpen = false
                        onOpenSettings()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_refresh), color = textColor) },
                    onClick = {
                        menuOpen = false
                        onRefresh()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_about), color = textColor) },
                    onClick = {
                        menuOpen = false
                        onOpenAbout()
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
    val colors = WeatherTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(WeatherRadii.Card)
            .background(colors.bannerContainer)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(colors.bannerText),
        )
        Spacer(Modifier.width(9.dp))
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            fontSize = 12.sp,
            lineHeight = 17.sp,
            fontWeight = FontWeight.Medium,
            color = colors.bannerText,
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
    val colors = WeatherTheme.colors
    val current: CurrentWeather = snapshot.current
    val texts = rememberWeatherTexts()
    val condition = remember(current.weatherCode, texts) { WeatherCodeMapper.describe(current.weatherCode, texts) }
    val tempUnit = state.settings.temperatureUnit
    val highLow = today?.let {
        "${UnitFormatter.formatTemperature(it.minTempC, tempUnit)} / ${UnitFormatter.formatTemperature(it.maxTempC, tempUnit)}"
    }
    val aqiText = aqi?.let { stringResource(R.string.label_air_quality_short, it.levelName, it.aqi) }
    val updatedText = stringResource(R.string.label_updated_at, TimeLabels.clockLabel(current.time)) +
        if (state.fromCache) " · " + stringResource(R.string.label_cached) else ""
    val feelsLike = UnitFormatter.formatTemperature(current.apparentTemperatureC, tempUnit)
    val humidity = stringResource(R.string.unit_percent, current.humidityPercent)
    val wind = UnitFormatter.formatWind(current.windSpeedKmh, current.windDirectionDegrees, state.settings.windUnit, texts)

    // 温度变化（刷新 / 切换城市 / 切换单位）时数字平滑滚动
    val tempTarget = if (current.temperatureC.isFinite()) current.temperatureC.toFloat() else 0f
    val animatedTemp by animateFloatAsState(
        targetValue = tempTarget,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "temperature",
    )
    val tempText = UnitFormatter.formatTemperature(
        if (current.temperatureC.isFinite()) animatedTemp.toDouble() else Double.NaN,
        tempUnit,
    )
    val glassAlpha = if (colors.isDark) 0.10f else 0.16f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 0.dp, bottom = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            WeatherGlyph(
                icon = condition.icon,
                isDay = current.isDay,
                modifier = Modifier.size(86.dp),
                animated = true,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = tempText,
                style = TextStyle(
                    fontSize = 96.sp,
                    lineHeight = 102.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-2.5).sp,
                    color = palette.onSky,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.16f),
                        offset = Offset(0f, 4f),
                        blurRadius = 16f,
                    ),
                ),
                maxLines = 1,
            )
        }
        Text(
            text = condition.text,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.onSky,
            maxLines = 1,
        )
        Spacer(Modifier.height(3.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (highLow != null) {
                Text(
                    text = highLow,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.onSkyMuted,
                    maxLines = 1,
                )
            }
            if (aqiText != null) {
                if (highLow != null) Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(ZenKitShapes.Pill)
                        .background(Color.White.copy(alpha = glassAlpha + 0.06f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = aqiText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.onSky,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        // 主信息卡：体感 / 湿度 / 风，系统天气式三列玻璃信息条
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White.copy(alpha = glassAlpha))
                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(22.dp))
                .padding(vertical = 11.dp, horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HeroMetric(
                label = stringResource(R.string.label_feels_like),
                value = feelsLike,
                labelColor = palette.onSkyMuted,
                valueColor = palette.onSky,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(28.dp)
                    .background(Color.White.copy(alpha = 0.20f)),
            )
            HeroMetric(
                label = stringResource(R.string.label_humidity),
                value = humidity,
                labelColor = palette.onSkyMuted,
                valueColor = palette.onSky,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(28.dp)
                    .background(Color.White.copy(alpha = 0.20f)),
            )
            HeroMetric(
                label = stringResource(R.string.label_wind),
                value = wind,
                labelColor = palette.onSkyMuted,
                valueColor = palette.onSky,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = updatedText,
            fontSize = 12.sp,
            color = palette.onSkyMuted,
        )
        if (state.isRefreshing) {
            Spacer(Modifier.height(8.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                color = colors.accent,
                trackColor = Color.White.copy(alpha = 0.22f),
                strokeWidth = 2.dp,
            )
        }
    }
}

@Composable
private fun HeroMetric(
    label: String,
    value: String,
    labelColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = labelColor,
            maxLines = 1,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CardTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        color = WeatherTheme.colors.cardText,
    )
}

@Composable
private fun LifeCard(items: List<LifeIndex>) {
    if (items.isEmpty()) return
    val colors = WeatherTheme.colors
    val texts = rememberWeatherTexts()
    WeatherCard {
        CardTitle(stringResource(R.string.section_life))
        Spacer(Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(items, key = { it.kind.name }) { item ->
                Column(
                    modifier = Modifier
                        .width(140.dp)
                        .height(190.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.innerTile)
                        .padding(12.dp),
                ) {
                    LifeIllustration(kind = item.kind, modifier = Modifier.size(46.dp), dark = colors.isDark)
                    Spacer(Modifier.height(8.dp))
                    Text(text = texts.text(item.kind.titleKey), fontSize = 12.sp, color = colors.cardMuted)
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = item.summary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.cardText,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = item.detail,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = colors.cardMuted,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun PrecipNowcastCard(minutely: List<MinutelyPoint>, nowIso: String) {
    val colors = WeatherTheme.colors
    val texts = rememberWeatherTexts()
    val nowcast = remember(minutely, nowIso, texts) {
        PrecipNowcastCalculator.compute(minutely, nowIso, texts)
    }
    if (nowcast == null) return
    val maxBarHeight = 56.dp
    val minBarHeight = 8.dp
    val dryBarHeight = 3.dp
    WeatherCard {
        CardTitle(stringResource(R.string.section_precip_nowcast))
        Spacer(Modifier.height(8.dp))
        Text(
            text = nowcast.summary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = colors.cardText,
        )
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            nowcast.steps.forEachIndexed { index, step ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(maxBarHeight),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        val wet = step.level > 0f
                        val barHeight = if (wet) {
                            minBarHeight + (maxBarHeight - minBarHeight) * step.level
                        } else {
                            dryBarHeight
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.56f)
                                .height(barHeight)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (wet) colors.rainHint else colors.rainHint.copy(alpha = 0.2f)),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    val label = when {
                        index == 0 -> stringResource(R.string.label_now)
                        index % 2 == 0 -> TimeLabels.clockLabel(step.timeIso)
                        else -> ""
                    }
                    Text(
                        text = label,
                        fontSize = 10.sp,
                        color = colors.cardMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                    )
                }
            }
        }
    }
}

@Composable
private fun HourlyCard(snapshot: WeatherSnapshot, tempUnit: TemperatureUnit, today: DailyPoint?) {
    val colors = WeatherTheme.colors
    val texts = rememberWeatherTexts()
    val items = remember(snapshot, today) {
        HourlyStrip.build(
            hourly = snapshot.hourly,
            currentTimeIso = snapshot.current.time,
            sunriseIso = today?.sunrise,
            sunsetIso = today?.sunset,
            count = 24,
        )
    }
    val chart = remember(snapshot) {
        HourlyChart.build(
            hourly = snapshot.hourly,
            currentTimeIso = snapshot.current.time,
            count = 24,
        )
    }
    if (items.isEmpty() && chart == null) return
    WeatherCard {
        CardTitle(stringResource(R.string.section_hourly))
        if (chart != null) {
            Spacer(Modifier.height(10.dp))
            HourlyCurveChart(data = chart)
            Spacer(Modifier.height(8.dp))
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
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
                        val isNow = TimeLabels.isCurrentHour(hour.time, snapshot.current.time)
                        // “现在”格使用实时观测的天气现象与昼夜，避免整点早于日出/日落时与当前天气图标不一致
                        val condition = remember(hour.weatherCode, isNow, snapshot.current.weatherCode, texts) {
                            WeatherCodeMapper.describe(
                                if (isNow) snapshot.current.weatherCode else hour.weatherCode,
                                texts,
                            )
                        }
                        Column(
                            modifier = Modifier
                                .width(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isNow) colors.accent.copy(alpha = 0.16f) else Color.Transparent)
                                .padding(vertical = 8.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = TimeLabels.hourLabel(hour.time, snapshot.current.time, texts),
                                fontSize = 12.sp,
                                fontWeight = if (isNow) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isNow) colors.accent else colors.cardMuted,
                            )
                            WeatherGlyph(
                                icon = condition.icon,
                                isDay = if (isNow) snapshot.current.isDay else hour.isDay,
                                modifier = Modifier.size(30.dp),
                            )
                            Text(
                                text = UnitFormatter.formatTemperature(hour.temperatureC, tempUnit),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.cardText,
                            )
                            val prob = hour.precipitationProbability
                            if (prob != null && prob >= 20) {
                                Text(
                                    text = stringResource(R.string.unit_percent, prob),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.rainHint,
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
    val colors = WeatherTheme.colors
    Column(
        modifier = Modifier
            .width(56.dp)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(text = label, fontSize = 12.sp, color = colors.accent, fontWeight = FontWeight.Medium)
        SunEventIcon(isSunrise = isSunrise, modifier = Modifier.size(30.dp))
        Text(text = timeText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.cardText)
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
    val colors = WeatherTheme.colors
    val haptics = LocalHapticFeedback.current
    var lineView by rememberSaveable { mutableStateOf(true) }
    val allDays = remember(snapshot) { snapshot.daily.takeLast(8) }
    if (allDays.isEmpty()) return
    val listDays = remember(allDays, todayDate) {
        allDays.filter { it.date >= todayDate }.ifEmpty { allDays }
    }
    WeatherCard {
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
        Spacer(Modifier.height(4.dp))
        AnimatedContent(
            targetState = lineView,
            transitionSpec = {
                (fadeIn(tween(260)) + scaleIn(initialScale = 0.97f, animationSpec = tween(260, easing = FastOutSlowInEasing))) togetherWith
                    (fadeOut(tween(160)) + scaleOut(targetScale = 0.98f, animationSpec = tween(160)))
            },
            label = "dailyView",
        ) { showLine ->
            if (showLine) {
                DailyLineChart(
                    days = allDays,
                    todayDateIso = todayDate,
                    tempUnit = tempUnit,
                    highColor = colors.chartHigh,
                    lowColor = colors.chartLow,
                    labelColor = colors.cardText,
                    pointRingColor = colors.cardElevated,
                    rangeTrackColor = colors.track,
                )
            } else {
                DailyList(days = listDays, todayDate = todayDate, tempUnit = tempUnit)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Row(
                modifier = Modifier
                    .clip(ZenKitShapes.Pill)
                    .bouncyClickable(pressedScale = 0.94f, onClick = onOpenDailyDetail)
                    .padding(start = 12.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.daily_view_detail),
                    fontSize = 13.sp,
                    color = colors.accent,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    text = "›",
                    fontSize = 16.sp,
                    lineHeight = 16.sp,
                    color = colors.accent,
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
    val colors = WeatherTheme.colors
    val haptics = LocalHapticFeedback.current
    val segmentWidth = 54.dp
    val thumbOffset by animateDpAsState(
        targetValue = if (lineSelected) 0.dp else segmentWidth,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
        label = "toggleThumb",
    )
    // 视觉胶囊保持紧凑（32dp），外层 48dp 作为最小触控目标；文字放在可选中层上，读屏可获知“已选中”
    Box(
        modifier = Modifier
            .height(48.dp)
            .selectableGroup(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(ZenKitShapes.Pill)
                .background(colors.innerTile)
                .padding(3.dp),
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .width(segmentWidth)
                    .height(26.dp)
                    .shadow(
                        elevation = 2.dp,
                        shape = ZenKitShapes.Pill,
                        ambientColor = colors.accent.copy(alpha = 0.30f),
                        spotColor = colors.accent.copy(alpha = 0.30f),
                    )
                    .clip(ZenKitShapes.Pill)
                    .background(colors.accent),
            )
        }
        Row(
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = 3.dp),
        ) {
            listOf(lineLabel to true, listLabel to false).forEach { (label, isLine) ->
                val selected = lineSelected == isLine
                val textColor by animateColorAsState(
                    targetValue = if (selected) colors.onAccent else colors.cardMuted,
                    animationSpec = tween(220),
                    label = "toggleText",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(
                            selected = selected,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                            onClick = {
                                if (!selected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (isLine) onLine() else onList()
                                }
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = textColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyList(days: List<DailyPoint>, todayDate: String, tempUnit: TemperatureUnit) {
    val colors = WeatherTheme.colors
    val texts = rememberWeatherTexts()
    val globalMin = remember(days) { days.minOf { it.minTempC } }
    val globalMax = remember(days) { days.maxOf { it.maxTempC } }
    val todayLabel = stringResource(R.string.label_today)
    Column {
        days.forEachIndexed { index, day ->
            val condition = remember(day.weatherCode, texts) { WeatherCodeMapper.describe(day.weatherCode, texts) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.width(52.dp)) {
                    Text(
                        text = if (day.date == todayDate) todayLabel else TimeLabels.dayLabel(day.date, todayDate, texts),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.cardText,
                    )
                    Text(
                        text = TimeLabels.shortDate(day.date),
                        fontSize = 11.sp,
                        color = colors.cardMuted,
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
                        color = colors.cardText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val prob = day.precipitationProbabilityMax
                    if (prob != null && prob >= 20) {
                        Text(
                            text = stringResource(R.string.label_precip_probability_value, prob),
                            fontSize = 11.sp,
                            color = colors.rainHint,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = UnitFormatter.formatTemperature(day.minTempC, tempUnit),
                        fontSize = 13.sp,
                        color = colors.cardMuted,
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
                        color = colors.cardText,
                    )
                }
            }
            if (index < days.lastIndex) {
                HorizontalDivider(color = colors.divider, thickness = 1.dp)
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
    val colors = WeatherTheme.colors
    Canvas(modifier) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(color = colors.track, cornerRadius = radius)
        val left = size.width * startFraction.coerceIn(0f, 1f)
        val right = size.width * endFraction.coerceIn(0f, 1f)
        if (right - left > 1f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(colors.chartLow, colors.chartHigh),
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
private fun AqiCard(air: AirQualityData?, aqi: AqiInfo?, nowIso: String) {
    val colors = WeatherTheme.colors
    WeatherCard {
        CardTitle(stringResource(R.string.section_aqi))
        Spacer(Modifier.height(8.dp))
        if (aqi == null || air == null) {
            Text(text = stringResource(R.string.aqi_empty), fontSize = 13.sp, color = colors.cardMuted)
            return@WeatherCard
        }
        val levelColor = Color(aqi.colorArgb)
        // 亮黄 / 亮绿直接当文字在浅色卡片上对比度不足：浅色模式压暗一档，徽章文字按底色亮度自动选黑白
        val numberColor = if (!colors.isDark && ColorContrast.shouldDarkenOnLightCard(aqi.colorArgb)) {
            Color(ColorContrast.darken(aqi.colorArgb, 0.32f))
        } else {
            levelColor
        }
        val badgeContent = Color(ColorContrast.foregroundOn(aqi.colorArgb))
        Row(verticalAlignment = Alignment.CenterVertically) {
            AnimatedValueText(
                text = aqi.aqi.toString(),
                style = TextStyle(
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                ),
                color = numberColor,
            )
            Spacer(Modifier.width(10.dp))
            Surface(color = levelColor, shape = ZenKitShapes.Pill) {
                Text(
                    text = aqi.levelName,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = badgeContent,
                )
            }
            Spacer(Modifier.weight(1f))
            val primary = aqi.primaryPollutant
            if (primary != null) {
                Text(
                    text = stringResource(R.string.aqi_primary_pollutant, primary),
                    fontSize = 11.sp,
                    color = colors.cardMuted,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        AqiScaleBar(aqi = aqi.aqi, markerRingColor = colors.cardElevated)
        Spacer(Modifier.height(6.dp))
        Text(
            text = aqi.advice,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = colors.cardMuted,
        )
        val texts = rememberWeatherTexts()
        val forecast = remember(air, nowIso, texts) { AqiForecastCalculator.compute(air, nowIso, texts) }
        if (forecast != null) {
            Spacer(Modifier.height(6.dp))
            val peak = forecast.next24hPeak
            Text(
                text = stringResource(
                    R.string.aqi_forecast_peak_pattern,
                    peak.aqi,
                    peak.levelName,
                    peak.timeLabel.orEmpty(),
                ),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = colors.cardText,
            )
            val tomorrow = forecast.tomorrowPeak
            if (tomorrow != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.aqi_forecast_tomorrow_pattern, tomorrow.aqi, tomorrow.levelName),
                    fontSize = 12.sp,
                    color = colors.cardMuted,
                )
            }
        }
        val subIndexes = remember(air, texts) { ChinaAqi.readings(air, texts).associateBy { it.name } }
        val pollutants = listOfNotNull(
            air.pm25?.let { PollutantTile("PM2.5", "${it.roundToInt()} μg/m³", subIndexes["PM2.5"]) },
            air.pm10?.let { PollutantTile("PM10", "${it.roundToInt()} μg/m³", subIndexes["PM10"]) },
            air.ozone?.let { PollutantTile("O₃", "${it.roundToInt()} μg/m³", subIndexes["O₃"]) },
            air.no2?.let { PollutantTile("NO₂", "${it.roundToInt()} μg/m³", subIndexes["NO₂"]) },
            air.so2?.let { PollutantTile("SO₂", "${it.roundToInt()} μg/m³", subIndexes["SO₂"]) },
            air.co?.let {
                PollutantTile("CO", "${TemperatureFormatter.formatOneDecimal(it / 1000.0)} mg/m³", subIndexes["CO"])
            },
        )
        if (pollutants.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = colors.divider, thickness = 1.dp)
            Spacer(Modifier.height(4.dp))
            pollutants.chunked(3).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    row.forEach { tile ->
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = tile.name, fontSize = 11.sp, color = colors.cardMuted)
                            Text(
                                text = tile.value,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.cardText,
                            )
                            tile.reading?.let { reading ->
                                Text(
                                    text = stringResource(R.string.aqi_subindex, reading.iaqi),
                                    fontSize = 10.sp,
                                    color = subIndexColor(reading, colors.isDark),
                                )
                            }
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
    val texts = rememberWeatherTexts()
    val tempUnit = settings.temperatureUnit
    val metrics: List<Pair<String, String>> = listOf(
        stringResource(R.string.label_uv) to (
            today?.uvIndexMax?.let {
                "${TemperatureFormatter.formatOneDecimal(it)}（${TemperatureFormatter.uvLevel(it, texts)}）"
            } ?: "--"
            ),
        stringResource(R.string.label_feels_like) to UnitFormatter.formatTemperature(current.apparentTemperatureC, tempUnit),
        stringResource(R.string.label_humidity) to stringResource(R.string.unit_percent, current.humidityPercent),
        stringResource(R.string.label_dew_point) to (
            current.dewPointC?.let { UnitFormatter.formatTemperature(it, tempUnit) } ?: "--"
            ),
        stringResource(R.string.label_wind) to UnitFormatter.formatWind(
            current.windSpeedKmh,
            current.windDirectionDegrees,
            settings.windUnit,
            texts,
        ),
        stringResource(R.string.label_wind_gust) to UnitFormatter.formatGust(current.windGustKmh, settings.windUnit, texts),
        stringResource(R.string.label_pressure) to UnitFormatter.formatPressure(current.pressureHpa),
        stringResource(R.string.label_visibility) to UnitFormatter.formatVisibility(
            current.visibilityMeters,
            settings.visibilityUnit,
        ),
        stringResource(R.string.label_cloud_cover) to (
            current.cloudCoverPercent?.let { stringResource(R.string.unit_percent, it) } ?: "--"
            ),
        stringResource(R.string.label_precipitation) to UnitFormatter.formatPrecipitation(current.precipitationMm),
        stringResource(R.string.label_precip_probability) to (
            today?.precipitationProbabilityMax?.let { stringResource(R.string.unit_percent, it) } ?: "--"
            ),
    )
    WeatherCard {
        CardTitle(stringResource(R.string.section_details))
        Spacer(Modifier.height(10.dp))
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
    val colors = WeatherTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.innerTile)
            .padding(horizontal = 12.dp, vertical = 11.dp),
    ) {
        Text(text = label, fontSize = 11.sp, color = colors.cardMuted)
        Spacer(Modifier.height(3.dp))
        AnimatedValueText(
            text = value,
            style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium),
            color = colors.cardText,
        )
    }
}

@Composable
private fun SunCard(cycle: SunCycle?, day: DailyPoint?) {
    val colors = WeatherTheme.colors
    val texts = rememberWeatherTexts()
    val moon = remember(day?.moonPhase) { MoonPhaseCalculator.compute(day?.moonPhase) }
    val moonrise = remember(day?.moonrise) { MoonPhaseCalculator.formatClock(day?.moonrise) }
    val moonset = remember(day?.moonset) { MoonPhaseCalculator.formatClock(day?.moonset) }
    val hasMoon = moon != null || moonrise != null || moonset != null
    WeatherCard {
        CardTitle(stringResource(R.string.section_sun))
        Spacer(Modifier.height(12.dp))
        if (cycle != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = stringResource(R.string.label_sunrise), fontSize = 12.sp, color = colors.cardMuted)
                    Spacer(Modifier.height(2.dp))
                    Text(text = cycle.sunriseClock, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = colors.cardText)
                }
                Text(
                    text = stringResource(
                        R.string.sun_day_length,
                        SunCycleCalculator.formatDayLength(cycle.dayLengthMinutes, texts),
                    ),
                    fontSize = 12.sp,
                    color = colors.cardMuted,
                )
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text(text = stringResource(R.string.label_sunset), fontSize = 12.sp, color = colors.cardMuted)
                    Spacer(Modifier.height(2.dp))
                    Text(text = cycle.sunsetClock, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = colors.cardText)
                }
            }
            Spacer(Modifier.height(8.dp))
            SunProgressBar(progress = cycle.progress)
        }
        if (hasMoon) {
            if (cycle != null) {
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = colors.divider, thickness = 1.dp)
                Spacer(Modifier.height(8.dp))
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (moon != null) {
                    MoonGlyph(info = moon, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.width(10.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    if (moon != null) {
                        Text(
                            text = moonPhaseName(moon.kind),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.cardText,
                        )
                        Text(
                            text = stringResource(
                                R.string.moon_illumination,
                                MoonPhaseCalculator.illuminationPercent(moon),
                            ),
                            fontSize = 11.sp,
                            color = colors.cardMuted,
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = stringResource(R.string.label_moonrise), fontSize = 11.sp, color = colors.cardMuted)
                    Text(
                        text = moonrise ?: "--",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.cardText,
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = stringResource(R.string.label_moonset), fontSize = 11.sp, color = colors.cardMuted)
                    Text(
                        text = moonset ?: "--",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.cardText,
                    )
                }
            }
        }
    }
}

private data class PollutantTile(
    val name: String,
    val value: String,
    val reading: PollutantReading?,
)

/** 浅色卡片上亮黄 / 亮绿分指数同样压暗一档，保证文字可读。 */
private fun subIndexColor(reading: PollutantReading, isDark: Boolean): Color =
    if (!isDark && ColorContrast.shouldDarkenOnLightCard(reading.colorArgb)) {
        Color(ColorContrast.darken(reading.colorArgb, 0.32f))
    } else {
        Color(reading.colorArgb)
    }

@Composable
private fun SunProgressBar(progress: Float) {
    val colors = WeatherTheme.colors
    val fraction = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(progress) {
        fraction.animateTo(
            targetValue = progress.coerceIn(0f, 1f),
            animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        )
    }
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
            color = colors.track,
            start = Offset(startX, y),
            end = Offset(endX, y),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        val p = fraction.value.coerceIn(0f, 1f)
        val px = startX + (endX - startX) * p
        if (px > startX) {
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFFFFD27D), colors.chartHigh),
                    startX = startX,
                    endX = endX,
                ),
                start = Offset(startX, y),
                end = Offset(px, y),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
        drawCircle(color = colors.cardElevated, radius = 9.dp.toPx(), center = Offset(px, y))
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
    val shape = WeatherRadii.Card
    val base = if (palette.dark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.32f)
    val highlight = if (palette.dark) Color.White.copy(alpha = 0.17f) else Color.White.copy(alpha = 0.62f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { 1f },
                modifier = Modifier.size(34.dp),
                color = Color.White.copy(alpha = 0.20f),
                strokeWidth = 3.dp,
            )
            CircularProgressIndicator(
                modifier = Modifier.size(34.dp),
                color = palette.onSky,
                strokeWidth = 3.dp,
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.loading_weather),
            fontSize = 14.sp,
            color = palette.onSkyMuted,
        )
        Spacer(Modifier.height(30.dp))
        // 骨架屏：大致对应 当前天气 / 逐小时 / 多日 三段结构
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .shimmer(shape, base, highlight),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(164.dp)
                    .shimmer(shape, base, highlight),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
                    .shimmer(shape, base, highlight),
            )
        }
    }
}

@Composable
private fun ErrorView(message: String, onRetry: () -> Unit) {
    val colors = WeatherTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        WeatherCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp, bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                OfflineIllustration(
                    cloud = colors.cardMuted.copy(alpha = 0.35f),
                    slash = colors.errorText,
                    modifier = Modifier.size(92.dp),
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.empty_no_data),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.cardText,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = message,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = colors.cardMuted,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(18.dp))
                Box(
                    modifier = Modifier
                        .clip(ZenKitShapes.Pill)
                        .bouncyClickable(pressedScale = 0.93f, onClick = onRetry)
                        .background(colors.accent)
                        .padding(horizontal = 28.dp, vertical = 11.dp),
                ) {
                    Text(
                        text = stringResource(R.string.action_retry),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onAccent,
                    )
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun OfflineIllustration(cloud: Color, slash: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawCircle(color = cloud, radius = w * 0.145f, center = Offset(w * 0.34f, h * 0.46f))
        drawCircle(color = cloud, radius = w * 0.19f, center = Offset(w * 0.54f, h * 0.38f))
        drawCircle(color = cloud, radius = w * 0.135f, center = Offset(w * 0.72f, h * 0.48f))
        drawRoundRect(
            color = cloud,
            topLeft = Offset(w * 0.22f, h * 0.46f),
            size = Size(w * 0.62f, h * 0.17f),
            cornerRadius = CornerRadius(h * 0.085f, h * 0.085f),
        )
        drawLine(
            color = slash,
            start = Offset(w * 0.16f, h * 0.80f),
            end = Offset(w * 0.84f, h * 0.20f),
            strokeWidth = w * 0.055f,
            cap = StrokeCap.Round,
        )
    }
}

package com.zenkit.weather.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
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
import com.zenkit.weather.domain.city.CitySearch
import com.zenkit.weather.domain.city.NearestCity
import com.zenkit.weather.domain.life.LifeIndexCalculator
import com.zenkit.weather.domain.life.LifeIndexKind
import com.zenkit.weather.domain.mapping.ChinaAqi
import com.zenkit.weather.domain.mapping.UnitFormatter
import com.zenkit.weather.domain.mapping.WeatherCodeMapper
import com.zenkit.weather.domain.model.City
import com.zenkit.weather.domain.model.TemperatureUnit
import com.zenkit.weather.domain.model.WeatherSnapshot
import com.zenkit.weather.domain.text.WeatherTextKey
import com.zenkit.weather.text.rememberWeatherTexts
import com.zenkit.weather.ui.SkyMood
import com.zenkit.weather.ui.SkyThemes
import com.zenkit.weather.ui.WeatherTheme
import com.zenkit.weather.ui.WeatherUiState
import com.zenkit.weather.ui.WeatherViewModel
import com.zenkit.weather.ui.component.WeatherGlyph
import com.zenkit.weather.ui.component.WeatherSectionLabel
import com.zenkit.weather.ui.component.WeatherTopBar
import com.zenkit.weather.ui.component.bouncyClickable
import com.zenkit.weather.ui.component.rememberPressScale
import kotlinx.coroutines.launch

@Composable
fun CityManagerScreen(
    state: WeatherUiState,
    onSelect: (String) -> Unit,
    onAddAndSelect: (City) -> Unit,
    onRemove: (String) -> Unit,
    onPin: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = WeatherTheme.colors
    var editing by rememberSaveable { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val haptics = LocalHapticFeedback.current

    val query = state.searchQuery
    val trimmedQuery = query.trim()
    val savedIds = remember(state.savedCities) { state.savedCities.map { it.id }.toSet() }
    val localResults = remember(trimmedQuery, state.customCities) {
        if (trimmedQuery.isEmpty()) emptyList() else CitySearch.search(trimmedQuery, state.allCities)
    }
    val onlineFiltered = remember(state.onlineResults, localResults) {
        if (state.onlineResults.isEmpty()) {
            emptyList()
        } else {
            state.onlineResults.filter { r ->
                localResults.none { local ->
                    NearestCity.haversineKm(local.latitude, local.longitude, r.latitude, r.longitude) < 30.0
                }
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.pageBackground,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
            ) {
                WeatherTopBar(
                    title = stringResource(R.string.cities_title),
                    onBack = onBack,
                    action = {
                        if (trimmedQuery.isEmpty()) {
                            EditToggle(editing = editing, onToggle = { editing = !editing })
                        }
                    },
                )

                OutlinedTextField(
                    value = query,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .focusRequester(focusRequester),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.cities_search_placeholder),
                            fontSize = 14.sp,
                            color = colors.cardMuted,
                        )
                    },
                    leadingIcon = {
                        Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                            SearchGlyph(color = colors.cardMuted, modifier = Modifier.size(18.dp))
                        }
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            val clearLabel = stringResource(R.string.cities_clear_search_desc)
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .semantics { contentDescription = clearLabel }
                                    .clickable(role = Role.Button, onClick = onClearSearch),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "×",
                                    fontSize = 20.sp,
                                    color = colors.cardMuted,
                                )
                            }
                        } else {
                            Box(modifier = Modifier.width(4.dp))
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    textStyle = TextStyle(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.cardText,
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.cardElevated,
                        unfocusedContainerColor = colors.cardElevated,
                        focusedBorderColor = colors.accent.copy(alpha = 0.75f),
                        unfocusedBorderColor = colors.cardBorderElevated,
                        cursorColor = colors.accent,
                        focusedTextColor = colors.cardText,
                        unfocusedTextColor = colors.cardText,
                    ),
                )
                Spacer(Modifier.height(14.dp))

                if (trimmedQuery.isEmpty()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 100.dp),
                    ) {
                        items(state.savedCities, key = { it.id }) { city ->
                            CityCard(
                                modifier = Modifier.animateItem(),
                                city = city,
                                snapshot = state.citySnapshots[city.id],
                                tempUnit = state.settings.temperatureUnit,
                                isPinned = city.id == state.pinnedCityId,
                                isLocation = city.id == WeatherViewModel.CURRENT_LOCATION_ID,
                                editing = editing,
                                canRemove = state.savedCities.size > 1,
                                onClick = { onSelect(city.id) },
                                onPin = { onPin(city.id) },
                                onRemove = { onRemove(city.id) },
                            )
                        }
                        if (editing && state.savedCities.size <= 1) {
                            item(key = "remove_hint") {
                                Text(
                                    text = stringResource(R.string.cities_remove_last_hint),
                                    modifier = Modifier.padding(start = 4.dp),
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    color = colors.cardMuted,
                                )
                            }
                        }
                        item(key = "saved_hint") {
                            Text(
                                text = stringResource(R.string.cities_search_hint),
                                modifier = Modifier.padding(start = 4.dp, top = 2.dp),
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                color = colors.cardMuted,
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 100.dp),
                    ) {
                        if (localResults.isNotEmpty()) {
                            item(key = "label_local") {
                                WeatherSectionLabel(stringResource(R.string.cities_section_builtin))
                            }
                            items(localResults, key = { "local_${it.id}" }) { city ->
                                SearchResultRow(
                                    modifier = Modifier.animateItem(),
                                    city = city,
                                    alreadySaved = city.id in savedIds,
                                    onClick = { onAddAndSelect(city) },
                                )
                            }
                        }
                        item(key = "label_online") {
                            WeatherSectionLabel(stringResource(R.string.cities_section_online))
                        }
                        when {
                            state.onlineSearching -> {
                                item(key = "online_loading") {
                                    Row(
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            color = colors.accent,
                                            trackColor = colors.track,
                                            strokeWidth = 2.dp,
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = stringResource(R.string.cities_searching),
                                            fontSize = 13.sp,
                                            color = colors.cardMuted,
                                        )
                                    }
                                }
                            }

                            state.onlineError != null -> {
                                val error = state.onlineError
                                item(key = "online_error") {
                                    Text(
                                        text = stringResource(R.string.cities_online_failed, error),
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp,
                                        color = colors.errorText,
                                    )
                                }
                            }

                            onlineFiltered.isNotEmpty() -> {
                                items(onlineFiltered, key = { "online_${it.id}" }) { city ->
                                    SearchResultRow(
                                        modifier = Modifier.animateItem(),
                                        city = city,
                                        alreadySaved = city.id in savedIds,
                                        onClick = { onAddAndSelect(city) },
                                    )
                                }
                            }

                            localResults.isEmpty() -> {
                                item(key = "search_empty") {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 40.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        EmptySearchArt(
                                            backdrop = colors.cardElevated,
                                            ring = colors.cardMuted.copy(alpha = 0.35f),
                                            accent = colors.accent,
                                            modifier = Modifier.size(84.dp),
                                        )
                                        Spacer(Modifier.height(14.dp))
                                        Text(
                                            text = stringResource(R.string.cities_search_empty),
                                            fontSize = 14.sp,
                                            color = colors.cardMuted,
                                        )
                                    }
                                }
                            }

                            else -> {
                                item(key = "online_empty") {
                                    Text(
                                        text = stringResource(R.string.cities_online_empty),
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                        fontSize = 12.sp,
                                        color = colors.cardMuted,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 添加城市悬浮按钮
            val fabInteraction = remember { MutableInteractionSource() }
            val fabScale = rememberPressScale(fabInteraction, pressedScale = 0.88f)
            val fabLabel = stringResource(R.string.action_add)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
                    .size(56.dp)
                    .graphicsLayer {
                        scaleX = fabScale
                        scaleY = fabScale
                    }
                    .shadow(
                        elevation = 12.dp,
                        shape = CircleShape,
                        ambientColor = colors.accent.copy(alpha = 0.35f),
                        spotColor = colors.accent.copy(alpha = 0.35f),
                    )
                    .clip(CircleShape)
                    .background(colors.accent)
                    .semantics { contentDescription = fabLabel }
                    .clickable(
                        interactionSource = fabInteraction,
                        indication = LocalIndication.current,
                        role = Role.Button,
                    ) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        editing = false
                        onClearSearch()
                        focusRequester.requestFocus()
                        keyboard?.show()
                        scope.launch { listState.animateScrollToItem(0) }
                    },
                contentAlignment = Alignment.Center,
            ) {
                PlusGlyph(color = colors.onAccent, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun EditToggle(editing: Boolean, onToggle: () -> Unit) {
    val colors = WeatherTheme.colors
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction, pressedScale = 0.9f)
    val container by animateColorAsState(
        targetValue = if (editing) colors.accent else colors.chip,
        animationSpec = tween(220),
        label = "editPill",
    )
    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(ZenKitShapes.Pill)
            .background(container)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggle()
            }
            .padding(horizontal = 15.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = editing,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(140)) },
            label = "editLabel",
        ) { isEditing ->
            Text(
                text = stringResource(if (isEditing) R.string.action_done else R.string.action_edit),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isEditing) colors.onAccent else colors.cardText,
            )
        }
    }
}

@Composable
private fun SearchGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.11f
        val r = size.minDimension * 0.30f
        val c = Offset(size.width * 0.42f, size.height * 0.42f)
        drawCircle(color = color, radius = r, center = c, style = Stroke(width = stroke))
        drawLine(
            color = color,
            start = Offset(c.x + r * 0.72f, c.y + r * 0.72f),
            end = Offset(size.width * 0.86f, size.height * 0.86f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun PlusGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.13f
        drawLine(
            color = color,
            start = Offset(size.width / 2f, size.height * 0.12f),
            end = Offset(size.width / 2f, size.height * 0.88f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(size.width * 0.12f, size.height / 2f),
            end = Offset(size.width * 0.88f, size.height / 2f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun EmptySearchArt(backdrop: Color, ring: Color, accent: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.065f
        val c = Offset(w * 0.44f, h * 0.44f)
        val r = w * 0.24f
        drawCircle(color = backdrop, radius = r * 1.25f, center = c)
        drawCircle(color = ring, radius = r, center = c, style = Stroke(width = stroke))
        drawLine(
            color = ring,
            start = Offset(c.x + r * 0.72f, c.y + r * 0.72f),
            end = Offset(w * 0.80f, h * 0.80f),
            strokeWidth = stroke * 1.15f,
            cap = StrokeCap.Round,
        )
        // 小星光点缀
        drawCircle(color = accent.copy(alpha = 0.75f), radius = w * 0.035f, center = Offset(w * 0.76f, h * 0.24f))
        drawCircle(color = accent.copy(alpha = 0.45f), radius = w * 0.022f, center = Offset(w * 0.86f, h * 0.34f))
    }
}

@Composable
private fun CityCard(
    city: City,
    snapshot: WeatherSnapshot?,
    tempUnit: TemperatureUnit,
    isPinned: Boolean,
    isLocation: Boolean,
    editing: Boolean,
    canRemove: Boolean,
    onClick: () -> Unit,
    onPin: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = WeatherTheme.colors
    val dark = colors.isDark
    val current = snapshot?.current
    val palette = remember(current?.weatherCode, current?.isDay, dark) {
        if (current != null) {
            SkyThemes.paletteFor(current.weatherCode, current.isDay, dark)
        } else {
            SkyThemes.paletteFor(SkyMood.CLEAR_DAY, dark)
        }
    }
    val texts = rememberWeatherTexts()
    val condition = remember(current?.weatherCode, texts) {
        current?.let { WeatherCodeMapper.describe(it.weatherCode, texts) }
    }
    val conditionText = condition?.text
    val subInfo = remember(snapshot, texts) {
        if (snapshot == null) {
            null
        } else {
            val aqi = ChinaAqi.compute(snapshot.airQuality, texts)
            if (aqi != null) {
                texts.text(WeatherTextKey.CITY_CARD_AIR_PATTERN, aqi.levelName, aqi.aqi)
            } else {
                LifeIndexCalculator.compute(snapshot, null, texts)
                    .firstOrNull { it.kind == LifeIndexKind.COLD }
                    ?.summary
            }
        }
    }
    val infoLine = listOfNotNull(
        city.province.takeIf { it.isNotEmpty() },
        subInfo,
    ).joinToString(" · ").ifEmpty { "--" }

    // 卡片上的温度随快照刷新平滑滚动
    val tempTarget = if (current != null && current.temperatureC.isFinite()) current.temperatureC.toFloat() else 0f
    val animatedTemp by animateFloatAsState(
        targetValue = tempTarget,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "cityTemp",
    )
    val tempText = if (current != null) {
        UnitFormatter.formatTemperature(
            if (current.temperatureC.isFinite()) animatedTemp.toDouble() else Double.NaN,
            tempUnit,
        )
    } else {
        "--°"
    }

    val shape = RoundedCornerShape(24.dp)
    // 卡片底部不使用天空最浅的末端色：向中段色收一点，再用底部压暗，保证白色信息文字在浅色天空下也清晰
    val gradientBottom = remember(palette) { lerp(palette.mid, palette.bottom, 0.35f) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(142.dp)
            .shadow(8.dp, shape, ambientColor = colors.cardShadow, spotColor = colors.cardShadow)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(palette.top, palette.mid, gradientBottom)))
            .border(1.dp, Color.White.copy(alpha = 0.18f), shape)
            .bouncyClickable(enabled = !editing, pressedScale = 0.96f, onClick = onClick),
    ) {
        // 右上角柔光
        Canvas(modifier = Modifier.matchParentSize()) {
            val r = size.width * 0.55f
            val c = Offset(size.width * 0.86f, size.height * 0.04f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (dark) 0.10f else 0.22f),
                        Color.Transparent,
                    ),
                    center = c,
                    radius = r,
                ),
                radius = r,
                center = c,
            )
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.45f to Color.Transparent,
                        1f to Color.Black.copy(alpha = if (dark) 0.26f else 0.22f),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 13.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = city.name,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (isPinned) {
                    Spacer(Modifier.width(6.dp))
                    CityTag(stringResource(R.string.cities_pinned))
                }
                if (isLocation) {
                    Spacer(Modifier.width(6.dp))
                    CityTag(stringResource(R.string.cities_located))
                }
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (condition != null) {
                        WeatherGlyph(
                            icon = condition.icon,
                            isDay = current?.isDay ?: true,
                            modifier = Modifier.size(34.dp),
                        )
                        Spacer(Modifier.width(2.dp))
                    }
                    Text(
                        text = tempText,
                        fontSize = 40.sp,
                        lineHeight = 42.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-1).sp,
                        color = Color.White.copy(alpha = if (current != null) 1f else 0.7f),
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = conditionText ?: stringResource(R.string.loading_weather),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = infoLine,
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.86f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                AnimatedVisibility(
                    visible = editing,
                    enter = fadeIn(tween(200)) + slideInHorizontally(tween(260)) { it / 5 },
                    exit = fadeOut(tween(140)) + slideOutHorizontally(tween(180)) { it / 5 },
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!isPinned) {
                            ActionPill(
                                text = stringResource(R.string.cities_pin),
                                enabled = true,
                                background = Color.White.copy(alpha = 0.92f),
                                foreground = Color(0xFF1B2430),
                                onClick = onPin,
                            )
                        }
                        ActionPill(
                            text = stringResource(R.string.action_delete),
                            enabled = canRemove,
                            background = Color.White.copy(alpha = if (canRemove) 0.92f else 0.32f),
                            foreground = if (canRemove) Color(0xFFD84315) else Color.White.copy(alpha = 0.65f),
                            onClick = onRemove,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CityTag(text: String) {
    Surface(
        color = Color.White.copy(alpha = 0.24f),
        shape = ZenKitShapes.Pill,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White,
        )
    }
}

@Composable
private fun ActionPill(
    text: String,
    enabled: Boolean,
    background: Color,
    foreground: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .bouncyClickable(enabled = enabled, pressedScale = 0.92f, onClick = onClick)
            .clip(ZenKitShapes.Pill)
            .background(background)
            .padding(horizontal = 11.dp, vertical = 6.dp),
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = foreground,
        )
    }
}

@Composable
private fun SearchResultRow(
    city: City,
    alreadySaved: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = WeatherTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(2.dp, shape, ambientColor = colors.cardShadow, spotColor = colors.cardShadow)
            .clip(shape)
            .background(colors.cardElevated)
            .border(1.dp, colors.cardBorderElevated, shape)
            .bouncyClickable(enabled = !alreadySaved, pressedScale = 0.98f, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(colors.innerTile),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = city.name.take(1),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.cardMuted,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = city.name,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.cardText,
            )
            if (city.province.isNotEmpty()) {
                Text(
                    text = city.province,
                    fontSize = 12.sp,
                    color = colors.cardMuted,
                )
            }
        }
        Box(
            modifier = Modifier
                .clip(ZenKitShapes.Pill)
                .background(if (alreadySaved) colors.chip else colors.accent.copy(alpha = 0.16f))
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Text(
                text = if (alreadySaved) {
                    stringResource(R.string.action_added)
                } else {
                    "+ " + stringResource(R.string.action_add)
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (alreadySaved) colors.cardMuted else colors.accent,
            )
        }
    }
}

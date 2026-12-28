package com.zenkit.weather.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import com.zenkit.weather.ui.SkyMood
import com.zenkit.weather.ui.SkyThemes
import com.zenkit.weather.ui.WeatherUiState
import com.zenkit.weather.ui.WeatherViewModel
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
    var editing by rememberSaveable { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current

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
    val muted = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.58f)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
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
                        text = stringResource(R.string.cities_title),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (trimmedQuery.isEmpty()) {
                        TextButton(onClick = { editing = !editing }) {
                            Text(stringResource(if (editing) R.string.action_done else R.string.action_edit))
                        }
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.cities_search_placeholder),
                            fontSize = 13.sp,
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onClearSearch),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "×",
                                    fontSize = 20.sp,
                                    color = muted,
                                )
                            }
                        } else {
                            Box(modifier = Modifier.width(4.dp))
                        }
                    },
                    singleLine = true,
                    shape = ZenKitShapes.Card,
                )
                Spacer(Modifier.height(10.dp))

                if (trimmedQuery.isEmpty()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 100.dp),
                    ) {
                        items(state.savedCities, key = { it.id }) { city ->
                            CityCard(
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
                                    fontSize = 12.sp,
                                    color = muted,
                                )
                            }
                        }
                        item(key = "saved_hint") {
                            Text(
                                text = stringResource(R.string.cities_search_hint),
                                fontSize = 12.sp,
                                color = muted,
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
                                SectionLabel(stringResource(R.string.cities_section_builtin))
                            }
                            items(localResults, key = { "local_${it.id}" }) { city ->
                                SearchResultRow(
                                    city = city,
                                    alreadySaved = city.id in savedIds,
                                    onClick = { onAddAndSelect(city) },
                                )
                            }
                        }
                        item(key = "label_online") {
                            SectionLabel(stringResource(R.string.cities_section_online))
                        }
                        when {
                            state.onlineSearching -> {
                                item(key = "online_loading") {
                                    Row(
                                        modifier = Modifier.padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.cities_searching),
                                            fontSize = 13.sp,
                                            color = muted,
                                        )
                                    }
                                }
                            }

                            state.onlineError != null -> {
                                val error = state.onlineError
                                item(key = "online_error") {
                                    Text(
                                        text = stringResource(R.string.cities_online_failed, error),
                                        fontSize = 12.sp,
                                        color = muted,
                                    )
                                }
                            }

                            onlineFiltered.isNotEmpty() -> {
                                items(onlineFiltered, key = { "online_${it.id}" }) { city ->
                                    SearchResultRow(
                                        city = city,
                                        alreadySaved = city.id in savedIds,
                                        onClick = { onAddAndSelect(city) },
                                    )
                                }
                            }

                            localResults.isEmpty() -> {
                                item(key = "search_empty") {
                                    Text(
                                        text = stringResource(R.string.cities_search_empty),
                                        fontSize = 14.sp,
                                        color = muted,
                                    )
                                }
                            }

                            else -> {
                                item(key = "online_empty") {
                                    Text(
                                        text = stringResource(R.string.cities_online_empty),
                                        fontSize = 12.sp,
                                        color = muted,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            FloatingActionButton(
                onClick = {
                    editing = false
                    onClearSearch()
                    focusRequester.requestFocus()
                    keyboard?.show()
                    scope.launch { listState.animateScrollToItem(0) }
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape,
            ) {
                Text(
                    text = "+",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Light,
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.58f),
    )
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
) {
    val current = snapshot?.current
    val palette = remember(current?.weatherCode, current?.isDay) {
        if (current != null) {
            SkyThemes.paletteFor(current.weatherCode, current.isDay)
        } else {
            SkyThemes.paletteFor(SkyMood.CLEAR_DAY)
        }
    }
    val conditionText = current?.let { WeatherCodeMapper.describe(it.weatherCode).text }
    val subInfo = remember(snapshot) {
        if (snapshot == null) {
            null
        } else {
            val aqi = ChinaAqi.compute(snapshot.airQuality)
            if (aqi != null) {
                "空气${aqi.levelName} ${aqi.aqi}"
            } else {
                LifeIndexCalculator.compute(snapshot, null)
                    .firstOrNull { it.kind == LifeIndexKind.COLD }
                    ?.summary
            }
        }
    }
    val infoLine = listOfNotNull(
        city.province.takeIf { it.isNotEmpty() },
        subInfo,
    ).joinToString(" · ").ifEmpty { "--" }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(138.dp)
            .clip(ZenKitShapes.Card)
            .background(Brush.verticalGradient(listOf(palette.top, palette.mid, palette.bottom)))
            .clickable(enabled = !editing, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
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
                val tempText = if (current != null) {
                    UnitFormatter.formatTemperature(current.temperatureC, tempUnit)
                } else {
                    "--°"
                }
                Text(
                    text = tempText,
                    fontSize = 40.sp,
                    lineHeight = 42.sp,
                    fontWeight = FontWeight.Light,
                    color = Color.White.copy(alpha = if (current != null) 1f else 0.7f),
                )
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
                if (editing) {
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
        color = Color.White.copy(alpha = 0.28f),
        shape = ZenKitShapes.Pill,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
            fontSize = 10.sp,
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
            .clip(ZenKitShapes.Pill)
            .background(background)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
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
) {
    val muted = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.58f)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ZenKitShapes.Card,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !alreadySaved, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = city.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (city.province.isNotEmpty()) {
                    Text(
                        text = city.province,
                        style = MaterialTheme.typography.bodySmall,
                        color = muted,
                    )
                }
            }
            Text(
                text = stringResource(if (alreadySaved) R.string.action_added else R.string.action_add),
                style = MaterialTheme.typography.labelLarge,
                color = if (alreadySaved) muted else MaterialTheme.colorScheme.primary,
            )
        }
    }
}

package com.zenkit.weather.ui.screen

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkit.common.designsystem.ZenKitShapes
import com.zenkit.weather.BuildConfig
import com.zenkit.weather.R
import com.zenkit.weather.domain.model.TemperatureUnit
import com.zenkit.weather.domain.model.VisibilityUnit
import com.zenkit.weather.domain.model.WindUnit
import com.zenkit.weather.ui.LocationStatus
import com.zenkit.weather.ui.WeatherTheme
import com.zenkit.weather.ui.WeatherUiState
import com.zenkit.weather.ui.WeatherViewModel
import com.zenkit.weather.ui.component.WeatherCard
import com.zenkit.weather.ui.component.WeatherSectionLabel
import com.zenkit.weather.ui.component.WeatherTopBar
import com.zenkit.weather.ui.component.bouncyClickable

@Composable
fun SettingsScreen(
    state: WeatherUiState,
    onTemperatureUnitChange: (TemperatureUnit) -> Unit,
    onWindUnitChange: (WindUnit) -> Unit,
    onVisibilityUnitChange: (VisibilityUnit) -> Unit,
    onUseCurrentLocation: () -> Unit,
    onOngoingNotificationChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    focusAbout: Boolean = false,
    onFocusAboutHandled: () -> Unit = {},
    notificationsPermissionGranted: Boolean = true,
    onWeatherAlertsChange: (Boolean) -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {},
) {
    val colors = WeatherTheme.colors
    val settings = state.settings
    val listState = rememberLazyListState()

    // 从首页菜单“关于天气”进入时直接滚到“关于”分组，而不是停在最顶部的单位设置
    LaunchedEffect(focusAbout) {
        if (focusAbout) {
            listState.animateScrollToItem(SETTINGS_ABOUT_INDEX)
            onFocusAboutHandled()
        }
    }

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
                title = stringResource(R.string.settings_title),
                onBack = onBack,
            )

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 28.dp),
            ) {
                item(key = "label_units") { WeatherSectionLabel(stringResource(R.string.settings_units)) }
                item(key = "units") {
                    SettingsCard {
                        OptionRow(
                            label = stringResource(R.string.settings_temperature),
                            options = listOf(TemperatureUnit.CELSIUS.label, TemperatureUnit.FAHRENHEIT.label),
                            selectedIndex = if (settings.temperatureUnit == TemperatureUnit.CELSIUS) 0 else 1,
                            onSelect = { index ->
                                onTemperatureUnitChange(if (index == 0) TemperatureUnit.CELSIUS else TemperatureUnit.FAHRENHEIT)
                            },
                        )
                        RowDivider()
                        OptionRow(
                            label = stringResource(R.string.settings_wind),
                            options = listOf(stringResource(R.string.unit_wind_beaufort), WindUnit.KMH.label),
                            selectedIndex = if (settings.windUnit == WindUnit.BEAUFORT) 0 else 1,
                            onSelect = { index ->
                                onWindUnitChange(if (index == 0) WindUnit.BEAUFORT else WindUnit.KMH)
                            },
                        )
                        RowDivider()
                        OptionRow(
                            label = stringResource(R.string.settings_visibility),
                            options = listOf(VisibilityUnit.KILOMETER.label, VisibilityUnit.MILE.label),
                            selectedIndex = if (settings.visibilityUnit == VisibilityUnit.KILOMETER) 0 else 1,
                            onSelect = { index ->
                                onVisibilityUnitChange(if (index == 0) VisibilityUnit.KILOMETER else VisibilityUnit.MILE)
                            },
                        )
                        RowDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.settings_pressure),
                                modifier = Modifier.weight(1f),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.cardText,
                            )
                            Text(
                                text = stringResource(R.string.settings_pressure_fixed),
                                fontSize = 13.sp,
                                color = colors.cardMuted,
                            )
                        }
                    }
                }

                item(key = "label_location") { WeatherSectionLabel(stringResource(R.string.settings_location)) }
                item(key = "location") {
                    SettingsCard {
                        Text(
                            text = stringResource(R.string.settings_location_city),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.cardText,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.settings_location_desc),
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = colors.cardMuted,
                        )
                        Spacer(Modifier.height(12.dp))
                        val locating = state.locationStatus == LocationStatus.LOCATING
                        Box(
                            modifier = Modifier
                                .bouncyClickable(enabled = !locating, pressedScale = 0.95f, onClick = onUseCurrentLocation)
                                .clip(ZenKitShapes.Pill)
                                .background(if (locating) colors.accent.copy(alpha = 0.65f) else colors.accent)
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                if (locating) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        color = colors.onAccent,
                                        strokeWidth = 2.dp,
                                    )
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text(
                                    text = stringResource(
                                        if (locating) R.string.settings_relocating else R.string.settings_use_location,
                                    ),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onAccent,
                                )
                            }
                        }
                        val message = state.locationMessage
                        if (message != null) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = message,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                color = if (state.locationStatus == LocationStatus.ERROR) colors.errorText else colors.successText,
                            )
                        }
                        val locationCity = state.savedCities.firstOrNull { it.id == WeatherViewModel.CURRENT_LOCATION_ID }
                        if (locationCity != null) {
                            Spacer(Modifier.height(6.dp))
                            val suffix = if (locationCity.province.isNotEmpty()) "（${locationCity.province}）" else ""
                            Text(
                                text = stringResource(R.string.settings_location_added, locationCity.name + suffix),
                                fontSize = 12.sp,
                                color = colors.cardMuted,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                }

                item(key = "label_about") { WeatherSectionLabel(stringResource(R.string.settings_about)) }
                item(key = "about") {
                    SettingsCard {
                        InfoRow(
                            label = stringResource(R.string.settings_about_app),
                            value = stringResource(R.string.app_name),
                        )
                        RowDivider()
                        InfoRow(
                            label = stringResource(R.string.settings_about_version),
                            value = BuildConfig.VERSION_NAME,
                        )
                        RowDivider()
                        InfoRow(
                            label = stringResource(R.string.settings_about_source),
                            value = stringResource(R.string.settings_about_source_value),
                        )
                        RowDivider()
                        InfoRow(
                            label = stringResource(R.string.settings_about_disclaimer),
                            value = stringResource(R.string.settings_about_disclaimer_value),
                        )
                    }
                }

                item(key = "label_privacy") { WeatherSectionLabel(stringResource(R.string.settings_privacy)) }
                item(key = "privacy") {
                    SettingsCard {
                        Text(
                            text = stringResource(R.string.settings_privacy_body),
                            modifier = Modifier.padding(vertical = 2.dp),
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = colors.cardMuted,
                        )
                    }
                }

                item(key = "label_notification") { WeatherSectionLabel(stringResource(R.string.settings_notification)) }
                item(key = "notification") {
                    SettingsCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_ongoing_title),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.cardText,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.settings_ongoing_desc),
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    color = colors.cardMuted,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Switch(
                                checked = settings.ongoingNotification,
                                onCheckedChange = onOngoingNotificationChange,
                            )
                        }
                        RowDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_alerts_title),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.cardText,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.settings_alerts_desc),
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    color = colors.cardMuted,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Switch(
                                checked = settings.weatherAlertsEnabled,
                                onCheckedChange = onWeatherAlertsChange,
                            )
                        }
                        if (!notificationsPermissionGranted) {
                            RowDivider()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp, bottom = 4.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_alerts_permission_hint),
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    color = colors.errorText,
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PermissionActionButton(
                                        label = stringResource(R.string.settings_alerts_grant),
                                        primary = true,
                                        onClick = onRequestNotificationPermission,
                                    )
                                    PermissionActionButton(
                                        label = stringResource(R.string.settings_alerts_open_settings),
                                        primary = false,
                                        onClick = onOpenNotificationSettings,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionActionButton(label: String, primary: Boolean, onClick: () -> Unit) {
    val colors = WeatherTheme.colors
    Box(
        modifier = Modifier
            .bouncyClickable(pressedScale = 0.95f, onClick = onClick)
            .clip(ZenKitShapes.Pill)
            .background(if (primary) colors.accent else colors.innerTile)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (primary) colors.onAccent else colors.cardText,
        )
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    WeatherCard(
        elevated = true,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        content()
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 2.dp),
        color = WeatherTheme.colors.divider,
        thickness = 1.dp,
    )
}

@Composable
private fun OptionRow(
    label: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    val colors = WeatherTheme.colors
    val haptics = LocalHapticFeedback.current
    val segmentWidth = 64.dp
    val thumbOffset by animateDpAsState(
        targetValue = segmentWidth * selectedIndex,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
        label = "segmentThumb",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = colors.cardText,
        )
        // 视觉胶囊保持紧凑（36dp），外层 48dp 作为最小触控目标；选项文字位于可选中层，读屏可读出单选状态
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
                        .height(30.dp)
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
                options.forEachIndexed { index, text ->
                    val selected = index == selectedIndex
                    val textColor by animateColorAsState(
                        targetValue = if (selected) colors.onAccent else colors.cardMuted,
                        animationSpec = tween(220),
                        label = "segmentText",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .selectable(
                                selected = selected,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.RadioButton,
                                onClick = {
                                    if (!selected) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelect(index)
                                    }
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = text,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Clip,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    val colors = WeatherTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            modifier = Modifier.width(84.dp),
            fontSize = 13.sp,
            color = colors.cardMuted,
        )
        Text(
            text = value,
            modifier = Modifier.weight(1f),
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = colors.cardText,
        )
    }
}

/** LazyColumn 中“关于”分组标签所在的下标（label_units、units、label_location、location、label_about）。 */
private const val SETTINGS_ABOUT_INDEX = 4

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkit.common.designsystem.ZenKitShapes
import com.zenkit.weather.R
import com.zenkit.weather.domain.model.TemperatureUnit
import com.zenkit.weather.domain.model.VisibilityUnit
import com.zenkit.weather.domain.model.WindUnit
import com.zenkit.weather.ui.LocationStatus
import com.zenkit.weather.ui.WeatherUiState
import com.zenkit.weather.ui.WeatherViewModel

@Composable
fun SettingsScreen(
    state: WeatherUiState,
    onTemperatureUnitChange: (TemperatureUnit) -> Unit,
    onWindUnitChange: (WindUnit) -> Unit,
    onVisibilityUnitChange: (VisibilityUnit) -> Unit,
    onUseCurrentLocation: () -> Unit,
    onBack: () -> Unit,
) {
    val muted = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.58f)
    val settings = state.settings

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
                    text = stringResource(R.string.settings_title),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
            ) {
                item(key = "label_units") { SectionLabel(stringResource(R.string.settings_units)) }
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
                            options = listOf(WindUnit.BEAUFORT.label, WindUnit.KMH.label),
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
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.settings_pressure),
                                modifier = Modifier.weight(1f),
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = stringResource(R.string.settings_pressure_fixed),
                                fontSize = 13.sp,
                                color = muted,
                            )
                        }
                    }
                }

                item(key = "label_location") { SectionLabel(stringResource(R.string.settings_location)) }
                item(key = "location") {
                    SettingsCard {
                        Text(
                            text = stringResource(R.string.settings_location_city),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.settings_location_desc),
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = muted,
                        )
                        Spacer(Modifier.height(10.dp))
                        val locating = state.locationStatus == LocationStatus.LOCATING
                        Button(
                            onClick = onUseCurrentLocation,
                            enabled = !locating,
                            shape = ZenKitShapes.Pill,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        ) {
                            Text(
                                text = stringResource(
                                    if (locating) R.string.settings_relocating else R.string.settings_use_location,
                                ),
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        val message = state.locationMessage
                        if (message != null) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = message,
                                fontSize = 12.sp,
                                color = if (state.locationStatus == LocationStatus.ERROR) Color(0xFFD84315) else Color(0xFF2E7D32),
                            )
                        }
                        val locationCity = state.savedCities.firstOrNull { it.id == WeatherViewModel.CURRENT_LOCATION_ID }
                        if (locationCity != null) {
                            Spacer(Modifier.height(6.dp))
                            val suffix = if (locationCity.province.isNotEmpty()) "（${locationCity.province}）" else ""
                            Text(
                                text = stringResource(R.string.settings_location_added, locationCity.name + suffix),
                                fontSize = 12.sp,
                                color = muted,
                            )
                        }
                    }
                }

                item(key = "label_about") { SectionLabel(stringResource(R.string.settings_about)) }
                item(key = "about") {
                    SettingsCard {
                        InfoRow(
                            label = stringResource(R.string.settings_about_app),
                            value = stringResource(R.string.app_name),
                        )
                        RowDivider()
                        InfoRow(
                            label = stringResource(R.string.settings_about_version),
                            value = APP_VERSION,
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

                item(key = "label_privacy") { SectionLabel(stringResource(R.string.settings_privacy)) }
                item(key = "privacy") {
                    SettingsCard {
                        Text(
                            text = stringResource(R.string.settings_privacy_body),
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = muted,
                        )
                    }
                }
            }
        }
    }
}

private const val APP_VERSION = "0.2.0"

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(top = 4.dp),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.58f),
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ZenKitShapes.Card,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
            content()
        }
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 2.dp),
        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.07f),
    )
}

@Composable
private fun OptionRow(
    label: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Surface(
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.06f),
            shape = ZenKitShapes.Pill,
        ) {
            Row(modifier = Modifier.padding(2.dp)) {
                options.forEachIndexed { index, text ->
                    val selected = index == selectedIndex
                    Box(
                        modifier = Modifier
                            .clip(ZenKitShapes.Pill)
                            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable { onSelect(index) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = text,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            modifier = Modifier.width(76.dp),
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.58f),
        )
        Text(
            text = value,
            modifier = Modifier.weight(1f),
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

package com.zenkit.weather

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zenkit.common.designsystem.ZenKitTheme
import com.zenkit.weather.ui.WeatherViewModel
import com.zenkit.weather.ui.screen.CityManagerScreen
import com.zenkit.weather.ui.screen.WeatherScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as WeatherApplication).container
        setContent {
            ZenKitTheme(darkTheme = isSystemInDarkTheme()) {
                WeatherApp(container)
            }
        }
    }
}

@Composable
private fun WeatherApp(container: AppContainer) {
    val viewModel: WeatherViewModel = viewModel(
        factory = WeatherViewModel.factory(container.weatherRepository, container.cityPreferences),
    )
    val state by viewModel.uiState.collectAsState()

    var showCityManager by rememberSaveable { mutableStateOf(false) }

    if (showCityManager) {
        BackHandler { showCityManager = false }
        CityManagerScreen(
            savedCities = state.savedCities,
            selectedCityId = state.selectedCity?.id,
            onSelect = { cityId ->
                viewModel.selectCity(cityId)
                showCityManager = false
            },
            onAdd = { cityId ->
                viewModel.addAndSelectCity(cityId)
                showCityManager = false
            },
            onRemove = viewModel::removeCity,
            onBack = { showCityManager = false },
        )
    } else {
        WeatherScreen(
            state = state,
            onRefresh = viewModel::refresh,
            onOpenCityManager = { showCityManager = true },
        )
    }
}

package com.zenkit.weather

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zenkit.common.designsystem.ZenKitTheme
import com.zenkit.weather.ui.WeatherViewModel
import com.zenkit.weather.ui.screen.CityManagerScreen
import com.zenkit.weather.ui.screen.DailyDetailScreen
import com.zenkit.weather.ui.screen.SettingsScreen
import com.zenkit.weather.ui.screen.WeatherScreen

private enum class Screen {
    MAIN,
    CITIES,
    SETTINGS,
    DAILY,
}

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
        factory = WeatherViewModel.factory(
            repository = container.weatherRepository,
            cityPreferences = container.cityPreferences,
            settingsPreferences = container.settingsPreferences,
            geocodingApi = container.geocodingApi,
            locationProvider = container.locationProvider,
        ),
    )
    val state by viewModel.uiState.collectAsState()
    var screen by rememberSaveable { mutableStateOf(Screen.MAIN) }

    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        if (result.values.any { it }) {
            viewModel.fetchCurrentLocation()
        } else {
            viewModel.onLocationPermissionDenied()
        }
    }
    val requestLocation: () -> Unit = {
        val granted = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.fetchCurrentLocation()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    fun closeCities() {
        viewModel.clearSearch()
        screen = Screen.MAIN
    }

    when (screen) {
        Screen.MAIN -> WeatherScreen(
            state = state,
            onRefresh = viewModel::refresh,
            onOpenCityManager = { screen = Screen.CITIES },
            onOpenSettings = { screen = Screen.SETTINGS },
            onOpenDailyDetail = { screen = Screen.DAILY },
        )

        Screen.CITIES -> {
            BackHandler { closeCities() }
            CityManagerScreen(
                state = state,
                onSelect = { cityId ->
                    viewModel.selectCity(cityId)
                    closeCities()
                },
                onAddAndSelect = { city ->
                    viewModel.addAndSelectCity(city)
                    closeCities()
                },
                onRemove = viewModel::removeCity,
                onPin = viewModel::pinCity,
                onSearchQueryChange = viewModel::onSearchQueryChange,
                onClearSearch = viewModel::clearSearch,
                onBack = { closeCities() },
            )
        }

        Screen.SETTINGS -> {
            BackHandler { screen = Screen.MAIN }
            SettingsScreen(
                state = state,
                onTemperatureUnitChange = viewModel::setTemperatureUnit,
                onWindUnitChange = viewModel::setWindUnit,
                onVisibilityUnitChange = viewModel::setVisibilityUnit,
                onUseCurrentLocation = requestLocation,
                onBack = { screen = Screen.MAIN },
            )
        }

        Screen.DAILY -> {
            BackHandler { screen = Screen.MAIN }
            DailyDetailScreen(
                snapshot = state.snapshot,
                settings = state.settings,
                onBack = { screen = Screen.MAIN },
            )
        }
    }
}

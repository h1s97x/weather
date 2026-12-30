package com.zenkit.weather.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.zenkit.weather.data.WeatherErrors
import com.zenkit.weather.data.WeatherRepository
import com.zenkit.weather.data.WeatherResult
import com.zenkit.weather.data.local.CityPreferences
import com.zenkit.weather.data.local.SettingsPreferences
import com.zenkit.weather.data.location.LocationPermissionException
import com.zenkit.weather.data.location.LocationProvider
import com.zenkit.weather.data.location.LocationUnavailableException
import com.zenkit.weather.data.remote.GeocodingApi
import com.zenkit.weather.domain.city.CityCatalog
import com.zenkit.weather.domain.city.CityStoreState
import com.zenkit.weather.domain.city.CurrentLocationCity
import com.zenkit.weather.domain.city.NearestCity
import com.zenkit.weather.domain.model.City
import com.zenkit.weather.domain.model.TemperatureUnit
import com.zenkit.weather.domain.model.VisibilityUnit
import com.zenkit.weather.domain.model.WindUnit
import com.zenkit.weather.domain.text.DefaultWeatherTexts
import com.zenkit.weather.domain.text.WeatherTextKey
import com.zenkit.weather.domain.text.WeatherTexts
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class WeatherViewModel(
    private val repository: WeatherRepository,
    private val cityPreferences: CityPreferences,
    private val settingsPreferences: SettingsPreferences,
    private val geocodingApi: GeocodingApi,
    private val locationProvider: LocationProvider,
    private val texts: WeatherTexts = DefaultWeatherTexts,
) : ViewModel() {

    private val _uiState = MutableStateFlow(WeatherUiState())
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var searchJob: Job? = null
    private var loadedCityId: String? = null

    init {
        viewModelScope.launch {
            cityPreferences.state.collect { store -> onCityStateChanged(store) }
        }
        viewModelScope.launch {
            settingsPreferences.settings.collect { settings ->
                _uiState.update { it.copy(settings = settings, settingsLoaded = true) }
            }
        }
    }

    private fun onCityStateChanged(store: CityStoreState) {
        val saved = store.savedCities
        val selected = store.selectedCity ?: return
        val previous = _uiState.value.selectedCity
        val cityChanged = previous?.id != selected.id ||
            previous?.latitude != selected.latitude ||
            previous?.longitude != selected.longitude

        _uiState.update { state ->
            val updated = if (cityChanged) {
                state.copy(
                    savedCities = saved,
                    customCities = store.customCities,
                    selectedCity = selected,
                    snapshot = null,
                    isLoading = true,
                    isRefreshing = false,
                    fromCache = false,
                    stale = false,
                    bannerMessage = null,
                    errorMessage = null,
                )
            } else {
                state.copy(savedCities = saved, customCities = store.customCities, selectedCity = selected)
            }
            val savedIds = saved.map { it.id }.toSet()
            updated.copy(citySnapshots = updated.citySnapshots.filterKeys { it in savedIds })
        }

        if (cityChanged || loadedCityId != selected.id) {
            loadWeather(selected, forceRefresh = false)
        }
        loadMissingSummaries(saved)
    }

    /** 城市管理页卡片：为还没有快照的已添加城市加载天气（走 30 分钟缓存优先策略）。 */
    private fun loadMissingSummaries(cities: List<City>) {
        val selectedId = _uiState.value.selectedCity?.id
        cities.forEach { city ->
            if (city.id == selectedId) return@forEach
            if (_uiState.value.citySnapshots[city.id] != null) return@forEach
            viewModelScope.launch {
                val result = repository.getWeather(city, forceRefresh = false)
                if (result is WeatherResult.Success && _uiState.value.savedCities.any { it.id == city.id }) {
                    _uiState.update { state ->
                        state.copy(citySnapshots = state.citySnapshots + (city.id to result.snapshot))
                    }
                }
            }
        }
    }

    fun refresh() {
        val city = _uiState.value.selectedCity ?: return
        loadWeather(city, forceRefresh = true)
    }

    fun selectCity(cityId: String) {
        viewModelScope.launch { cityPreferences.select(cityId) }
    }

    /** 从城市管理中添加（内置或在线搜索的城市）并立即切换过去。 */
    fun addAndSelectCity(city: City) {
        viewModelScope.launch {
            if (city.id in CityCatalog.validIds) {
                cityPreferences.addAndSelect(city.id)
            } else {
                cityPreferences.addCustomAndSelect(city)
            }
        }
    }

    fun removeCity(cityId: String) {
        viewModelScope.launch {
            cityPreferences.remove(cityId)
            repository.removeCached(cityId)
            _uiState.update { state -> state.copy(citySnapshots = state.citySnapshots - cityId) }
        }
    }

    /** 置顶 / 关注。 */
    fun pinCity(cityId: String) {
        viewModelScope.launch { cityPreferences.pin(cityId) }
    }

    fun onSearchQueryChange(query: String) {
        val q = query.trim()
        _uiState.update {
            it.copy(
                searchQuery = query,
                onlineError = null,
                onlineResults = emptyList(),
                onlineSearching = q.isNotEmpty(),
            )
        }
        searchJob?.cancel()
        if (q.isEmpty()) {
            return
        }
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            _uiState.update { it.copy(onlineSearching = true, onlineError = null) }
            try {
                val results = geocodingApi.search(q)
                _uiState.update { state ->
                    if (state.searchQuery.trim() == q) {
                        state.copy(onlineResults = results, onlineSearching = false)
                    } else {
                        state
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { state ->
                    if (state.searchQuery.trim() == q) {
                        state.copy(onlineResults = emptyList(), onlineSearching = false, onlineError = WeatherErrors.describe(e, texts))
                    } else {
                        state
                    }
                }
            }
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        _uiState.update { it.copy(searchQuery = "", onlineResults = emptyList(), onlineSearching = false, onlineError = null) }
    }

    fun setTemperatureUnit(unit: TemperatureUnit) {
        viewModelScope.launch { settingsPreferences.setTemperatureUnit(unit) }
    }

    fun setWindUnit(unit: WindUnit) {
        viewModelScope.launch { settingsPreferences.setWindUnit(unit) }
    }

    fun setVisibilityUnit(unit: VisibilityUnit) {
        viewModelScope.launch { settingsPreferences.setVisibilityUnit(unit) }
    }

    fun setOngoingNotification(enabled: Boolean) {
        viewModelScope.launch { settingsPreferences.setOngoingNotification(enabled) }
    }

    fun setWeatherAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsPreferences.setWeatherAlertsEnabled(enabled) }
    }

    /** 已获得定位权限后调用：取当前位置并保存为「当前位置」城市。 */
    fun fetchCurrentLocation() {
        viewModelScope.launch {
            _uiState.update { it.copy(locationStatus = LocationStatus.LOCATING, locationMessage = null) }
            try {
                val point = locationProvider.currentLocation()
                val nearest = NearestCity.find(point.latitude, point.longitude)
                val city = CurrentLocationCity.create(point.latitude, point.longitude, nearest, texts)
                cityPreferences.updateLocationCity(city)
                _uiState.update {
                    it.copy(
                        locationStatus = LocationStatus.SUCCESS,
                        locationMessage = texts.text(
                            WeatherTextKey.LOCATION_SUCCESS_PATTERN,
                            nearest?.name ?: texts.text(WeatherTextKey.CURRENT_LOCATION_NAME),
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: LocationPermissionException) {
                _uiState.update {
                    it.copy(
                        locationStatus = LocationStatus.ERROR,
                        locationMessage = texts.text(WeatherTextKey.LOCATION_PERMISSION_MESSAGE),
                    )
                }
            } catch (e: LocationUnavailableException) {
                _uiState.update {
                    it.copy(locationStatus = LocationStatus.ERROR, locationMessage = texts.text(e.reason))
                }
            } catch (e: Exception) {
                _uiState.update {
                    val reason = e.message ?: texts.text(WeatherTextKey.ERROR_UNKNOWN_REASON)
                    it.copy(
                        locationStatus = LocationStatus.ERROR,
                        locationMessage = texts.text(WeatherTextKey.LOCATION_FAILED_PATTERN, reason),
                    )
                }
            }
        }
    }

    fun onLocationPermissionDenied() {
        _uiState.update {
            it.copy(
                locationStatus = LocationStatus.ERROR,
                locationMessage = texts.text(WeatherTextKey.LOCATION_PERMISSION_MESSAGE),
            )
        }
    }

    private fun loadWeather(city: City, forceRefresh: Boolean) {
        loadJob?.cancel()
        loadedCityId = city.id
        loadJob = viewModelScope.launch {
            _uiState.update { state ->
                val hasSnapshotForCity = state.snapshot != null && state.selectedCity?.id == city.id
                state.copy(
                    snapshot = if (hasSnapshotForCity) state.snapshot else null,
                    isLoading = !hasSnapshotForCity,
                    isRefreshing = hasSnapshotForCity && forceRefresh,
                    errorMessage = null,
                )
            }

            when (val result = repository.getWeather(city, forceRefresh)) {
                is WeatherResult.Success -> _uiState.update { state ->
                    if (state.selectedCity?.id != city.id) {
                        state
                    } else {
                        state.copy(
                            snapshot = result.snapshot,
                            isLoading = false,
                            isRefreshing = false,
                            fromCache = result.fromCache,
                            stale = result.stale,
                            bannerMessage = result.message,
                            errorMessage = null,
                            citySnapshots = state.citySnapshots + (city.id to result.snapshot),
                        )
                    }
                }

                is WeatherResult.Failure -> _uiState.update { state ->
                    if (state.selectedCity?.id != city.id) {
                        state
                    } else {
                        val hasOldSnapshot = state.snapshot != null
                        state.copy(
                            isLoading = false,
                            isRefreshing = false,
                            bannerMessage = if (hasOldSnapshot) result.message else null,
                            errorMessage = if (hasOldSnapshot) null else result.message,
                        )
                    }
                }
            }
        }
    }

    companion object {
        const val CURRENT_LOCATION_ID = CurrentLocationCity.ID
        private const val SEARCH_DEBOUNCE_MS = 350L

        fun factory(
            repository: WeatherRepository,
            cityPreferences: CityPreferences,
            settingsPreferences: SettingsPreferences,
            geocodingApi: GeocodingApi,
            locationProvider: LocationProvider,
            texts: WeatherTexts = DefaultWeatherTexts,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = WeatherViewModel(
                repository = repository,
                cityPreferences = cityPreferences,
                settingsPreferences = settingsPreferences,
                geocodingApi = geocodingApi,
                locationProvider = locationProvider,
                texts = texts,
            ) as T
        }
    }
}

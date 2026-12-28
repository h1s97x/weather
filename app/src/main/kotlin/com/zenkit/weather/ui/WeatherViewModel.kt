package com.zenkit.weather.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.zenkit.weather.data.WeatherRepository
import com.zenkit.weather.data.WeatherResult
import com.zenkit.weather.data.local.CityPreferences
import com.zenkit.weather.domain.city.CityCatalog
import com.zenkit.weather.domain.city.CitySelection
import com.zenkit.weather.domain.model.City
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class WeatherViewModel(
    private val repository: WeatherRepository,
    private val cityPreferences: CityPreferences,
) : ViewModel() {

    private val _uiState = MutableStateFlow(WeatherUiState())
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var loadedCityId: String? = null

    init {
        viewModelScope.launch {
            cityPreferences.selection.collect { selection -> onSelectionChanged(selection) }
        }
    }

    private fun onSelectionChanged(selection: CitySelection) {
        val saved = selection.savedCityIds.mapNotNull(CityCatalog::find)
        val selected = CityCatalog.find(selection.selectedCityId) ?: saved.firstOrNull() ?: return
        val cityChanged = _uiState.value.selectedCity?.id != selected.id

        _uiState.update { state ->
            if (cityChanged) {
                state.copy(
                    savedCities = saved,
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
                state.copy(savedCities = saved, selectedCity = selected)
            }
        }

        if (cityChanged || loadedCityId != selected.id) {
            loadWeather(selected, forceRefresh = false)
        }
    }

    fun refresh() {
        val city = _uiState.value.selectedCity ?: return
        loadWeather(city, forceRefresh = true)
    }

    fun selectCity(cityId: String) {
        viewModelScope.launch { cityPreferences.select(cityId) }
    }

    /** 从城市管理中添加城市并立即切换过去。 */
    fun addAndSelectCity(cityId: String) {
        viewModelScope.launch { cityPreferences.addAndSelect(cityId) }
    }

    fun removeCity(cityId: String) {
        viewModelScope.launch {
            cityPreferences.remove(cityId)
            repository.removeCached(cityId)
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
        fun factory(
            repository: WeatherRepository,
            cityPreferences: CityPreferences,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return WeatherViewModel(repository, cityPreferences) as T
            }
        }
    }
}

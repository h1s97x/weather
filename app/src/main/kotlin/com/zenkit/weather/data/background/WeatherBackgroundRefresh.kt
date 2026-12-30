package com.zenkit.weather.data.background

import com.zenkit.weather.data.WeatherRepository
import com.zenkit.weather.data.WeatherResult
import com.zenkit.weather.domain.city.CityStoreState
import com.zenkit.weather.domain.model.City
import kotlinx.coroutines.CancellationException

/**
 * 后台刷新结果：方便日志与单元测试断言。
 */
sealed interface BackgroundRefreshResult {
    /** 已成功拉取最新天气并写入缓存。 */
    data class Refreshed(val cityId: String) : BackgroundRefreshResult

    /** 拉取失败但仓库回退到了旧缓存（[reason] 为失败原因）。 */
    data class Stale(val cityId: String, val reason: String?) : BackgroundRefreshResult

    /** 拉取失败且没有可用缓存。 */
    data class Failed(val reason: String?) : BackgroundRefreshResult

    /** 没有任何已选城市（正常情况下不应出现）。 */
    data object NoCity : BackgroundRefreshResult
}

/** 单个已添加城市在批量后台刷新中的结果。 */
enum class CityRefreshStatus {
    REFRESHED,
    STALE,
    FAILED,
}

/** 单个已添加城市的后台刷新结果（[reason] 为回退旧缓存或失败的原因）。 */
data class CityRefreshOutcome(
    val cityId: String,
    val status: CityRefreshStatus,
    val reason: String? = null,
)

/** 批量刷新全部已添加城市的结果。 */
sealed interface SavedCitiesRefreshResult {
    /** 已逐个尝试刷新全部已添加城市；单个城市失败不会中断其余城市。 */
    data class Completed(val outcomes: List<CityRefreshOutcome>) : SavedCitiesRefreshResult {
        val cityCount: Int get() = outcomes.size
        val refreshedCount: Int get() = outcomes.count { it.status == CityRefreshStatus.REFRESHED }
        val staleCount: Int get() = outcomes.count { it.status == CityRefreshStatus.STALE }
        val failedCount: Int get() = outcomes.count { it.status == CityRefreshStatus.FAILED }
    }

    /** 读取城市偏好失败。 */
    data class Failed(val reason: String?) : SavedCitiesRefreshResult

    /** 没有任何已添加城市。 */
    data object NoCity : SavedCitiesRefreshResult
}

/**
 * 定时后台刷新的纯逻辑（不依赖 Android 框架类，便于单元测试）：
 * - [refreshSelectedCity] 只刷新当前选中城市；
 * - [refreshSavedCities] 按已添加顺序逐个强制走网络刷新并写入缓存，保证下次打开应用时各城市都能命中较新的缓存。
 */
class WeatherBackgroundRefresh(
    private val repository: WeatherRepository,
    private val cityState: suspend () -> CityStoreState?,
) {
    suspend fun refreshSelectedCity(): BackgroundRefreshResult {
        val city = try {
            cityState()?.selectedCity
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            return BackgroundRefreshResult.Failed(error.message)
        } ?: return BackgroundRefreshResult.NoCity

        val outcome = refreshCity(city)
        return when (outcome.status) {
            CityRefreshStatus.REFRESHED -> BackgroundRefreshResult.Refreshed(outcome.cityId)
            CityRefreshStatus.STALE -> BackgroundRefreshResult.Stale(outcome.cityId, outcome.reason)
            CityRefreshStatus.FAILED -> BackgroundRefreshResult.Failed(outcome.reason)
        }
    }

    suspend fun refreshSavedCities(): SavedCitiesRefreshResult {
        val state = try {
            cityState()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            return SavedCitiesRefreshResult.Failed(error.message)
        } ?: return SavedCitiesRefreshResult.NoCity
        val cities = state.savedCities
            .ifEmpty { listOfNotNull(state.selectedCity) }
            .distinctBy { it.id }
        if (cities.isEmpty()) return SavedCitiesRefreshResult.NoCity
        val outcomes = cities.map { city -> refreshCity(city) }
        return SavedCitiesRefreshResult.Completed(outcomes)
    }

    private suspend fun refreshCity(city: City): CityRefreshOutcome =
        try {
            when (val result = repository.getWeather(city, forceRefresh = true)) {
                is WeatherResult.Success -> if (result.fromCache) {
                    CityRefreshOutcome(city.id, CityRefreshStatus.STALE, result.message)
                } else {
                    CityRefreshOutcome(city.id, CityRefreshStatus.REFRESHED)
                }

                is WeatherResult.Failure -> CityRefreshOutcome(city.id, CityRefreshStatus.FAILED, result.message)
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            CityRefreshOutcome(city.id, CityRefreshStatus.FAILED, error.message)
        }

    companion object {
        /** 后台刷新周期：1 小时（大于 30 分钟缓存有效期，保证打开应用时缓存尽量新鲜）。 */
        const val REFRESH_INTERVAL_MS: Long = 60 * 60 * 1000L
    }
}

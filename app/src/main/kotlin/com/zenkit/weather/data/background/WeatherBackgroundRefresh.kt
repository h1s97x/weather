package com.zenkit.weather.data.background

import com.zenkit.weather.data.WeatherRepository
import com.zenkit.weather.data.WeatherResult
import com.zenkit.weather.domain.city.CityStoreState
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

/**
 * 定时后台刷新的纯逻辑（不依赖 Android 框架类，便于单元测试）：
 * 取当前选中城市，强制走一次网络刷新并写入缓存，保证下次打开应用时能直接命中较新的缓存。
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

        return try {
            when (val result = repository.getWeather(city, forceRefresh = true)) {
                is WeatherResult.Success -> if (result.fromCache) {
                    BackgroundRefreshResult.Stale(city.id, result.message)
                } else {
                    BackgroundRefreshResult.Refreshed(city.id)
                }

                is WeatherResult.Failure -> BackgroundRefreshResult.Failed(result.message)
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            BackgroundRefreshResult.Failed(error.message)
        }
    }

    companion object {
        /** 后台刷新周期：1 小时（大于 30 分钟缓存有效期，保证打开应用时缓存尽量新鲜）。 */
        const val REFRESH_INTERVAL_MS: Long = 60 * 60 * 1000L
    }
}

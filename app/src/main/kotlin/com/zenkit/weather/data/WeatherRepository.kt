package com.zenkit.weather.data

import com.zenkit.weather.domain.model.City
import com.zenkit.weather.domain.model.WeatherSnapshot
import kotlinx.coroutines.CancellationException

/**
 * 界面拿到的天气结果。
 *
 * - [Success.fromCache] 为 true 表示数据来自本地缓存；[Success.stale] 为 true 表示本次刷新失败、回退到了旧缓存，
 *   此时 [Success.message] 给出失败原因，界面以横幅提示。
 * - [Failure] 表示既没有拿到远端数据也没有可用缓存。
 */
sealed interface WeatherResult {
    data class Success(
        val snapshot: WeatherSnapshot,
        val fromCache: Boolean,
        val stale: Boolean = false,
        val message: String? = null,
    ) : WeatherResult

    data class Failure(val message: String) : WeatherResult
}

/**
 * 本地天气缓存抽象（默认 Room 实现，测试可用内存实现替换）。
 */
interface WeatherCacheStore {
    suspend fun read(cityId: String): WeatherSnapshot?
    suspend fun write(cityId: String, snapshot: WeatherSnapshot)
    suspend fun remove(cityId: String)
}

/**
 * 天气仓库抽象：屏蔽数据源（Open-Meteo 或其他）与缓存策略，界面只依赖此接口。
 */
interface WeatherRepository {
    suspend fun getWeather(city: City, forceRefresh: Boolean): WeatherResult
    suspend fun removeCached(cityId: String)
}

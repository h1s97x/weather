package com.zenkit.weather.data

import com.zenkit.weather.data.remote.AirQualityApi
import com.zenkit.weather.data.remote.WeatherApi
import com.zenkit.weather.domain.model.City
import com.zenkit.weather.domain.model.WeatherSnapshot
import kotlinx.coroutines.CancellationException

/**
 * 默认天气仓库：远端走 [WeatherApi] + 可选的 [AirQualityApi]，本地走 [WeatherCacheStore]。
 *
 * 策略：
 * 1. 非强制刷新且缓存仍在有效期（默认 30 分钟）内 → 直接用缓存，不发请求；
 * 2. 否则请求远端预报与空气质量（空气质量失败不影响主流程，复用缓存里的旧 AQI），成功则写入缓存；
 * 3. 远端失败但有旧缓存 → 返回旧缓存并标记 stale，同时带上失败原因；
 * 4. 远端失败且没有缓存 → 返回 Failure。
 */
class OpenMeteoWeatherRepository(
    private val api: WeatherApi,
    private val cache: WeatherCacheStore,
    private val airQualityApi: AirQualityApi? = null,
    private val clock: () -> Long = System::currentTimeMillis,
    private val cacheTtlMillis: Long = DEFAULT_CACHE_TTL_MILLIS,
    private val describeError: (Throwable) -> String = { WeatherErrors.describe(it) },
) : WeatherRepository {

    override suspend fun getWeather(city: City, forceRefresh: Boolean): WeatherResult {
        val cached = readCacheSafely(city.id)
        val now = clock()
        if (!forceRefresh && cached != null && now - cached.fetchedAtMillis in 0..cacheTtlMillis) {
            return WeatherResult.Success(snapshot = cached, fromCache = true, stale = false)
        }
        return try {
            val forecast = api.fetchForecast(city.latitude, city.longitude)
            val airQuality = fetchAirQualitySafely(city) ?: cached?.airQuality
            val snapshot = forecast.copy(airQuality = airQuality)
            writeCacheSafely(city.id, snapshot)
            WeatherResult.Success(snapshot = snapshot, fromCache = false, stale = false)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val reason = describeError(e)
            if (cached != null) {
                WeatherResult.Success(
                    snapshot = cached,
                    fromCache = true,
                    stale = true,
                    message = reason,
                )
            } else {
                WeatherResult.Failure(reason)
            }
        }
    }

    private suspend fun fetchAirQualitySafely(city: City) = try {
        airQualityApi?.fetchAirQuality(city.latitude, city.longitude)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    override suspend fun removeCached(cityId: String) {
        try {
            cache.remove(cityId)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // 清理缓存失败不影响主流程
        }
    }

    private suspend fun readCacheSafely(cityId: String) = try {
        cache.read(cityId)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    private suspend fun writeCacheSafely(cityId: String, snapshot: WeatherSnapshot) {
        try {
            cache.write(cityId, snapshot)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // 写缓存失败不应让刷新失败
        }
    }

    companion object {
        const val DEFAULT_CACHE_TTL_MILLIS: Long = 30 * 60 * 1000L
    }
}

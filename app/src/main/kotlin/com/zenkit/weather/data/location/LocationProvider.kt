package com.zenkit.weather.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import com.zenkit.weather.domain.text.WeatherTextKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * 位置坐标（WGS84 纬度 / 经度）。
 */
data class GeoPoint(val latitude: Double, val longitude: Double)

class LocationUnavailableException(val reason: WeatherTextKey) : Exception(reason.name)

class LocationPermissionException : Exception(WeatherTextKey.LOCATION_PERMISSION_MISSING.name)

/**
 * 定位抽象：默认使用系统 LocationManager（无 GMS 依赖），测试或未授权场景可替换实现。
 */
interface LocationProvider {
    suspend fun currentLocation(): GeoPoint
}

/**
 * 基于系统 LocationManager 的定位实现：
 * 1. 优先使用 10 分钟内的缓存位置（GPS / 网络 / 被动）；
 * 2. 否则向系统请求一次单次定位（API 30+ 用 getCurrentLocation，旧版本用 requestSingleUpdate），最多等待 12 秒；
 * 3. 等待超时则回退到任意历史位置；都没有则抛出 [LocationUnavailableException]。
 */
class AndroidLocationProvider(
    context: Context,
) : LocationProvider {

    private val appContext = context.applicationContext

    @SuppressLint("MissingPermission")
    override suspend fun currentLocation(): GeoPoint {
        val granted = appContext.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            appContext.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!granted) throw LocationPermissionException()

        val manager = appContext.getSystemService(LocationManager::class.java)
            ?: throw LocationUnavailableException(WeatherTextKey.LOCATION_UNSUPPORTED)
        val enabled = runCatching { manager.getProviders(true) }.getOrDefault(emptyList())
        if (enabled.isEmpty()) throw LocationUnavailableException(WeatherTextKey.LOCATION_SERVICE_DISABLED)

        val lastKnown = runCatching {
            enabled.mapNotNull { provider ->
                try {
                    manager.getLastKnownLocation(provider)
                } catch (_: SecurityException) {
                    null
                }
            }.filter { it.time > 0L }.maxByOrNull { it.time }
        }.getOrNull()

        if (lastKnown != null && System.currentTimeMillis() - lastKnown.time <= FRESH_LOCATION_MS) {
            return lastKnown.toGeoPoint()
        }

        val preferred = when {
            enabled.contains(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            enabled.contains(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> enabled.first()
        }
        val fresh = try {
            withTimeoutOrNull(TIMEOUT_MS) { requestSingleLocation(manager, preferred) }
        } catch (e: LocationPermissionException) {
            throw e
        } catch (_: Exception) {
            null
        }
        val location = fresh ?: lastKnown
        return location?.toGeoPoint() ?: throw LocationUnavailableException(WeatherTextKey.LOCATION_UNAVAILABLE)
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleLocation(manager: LocationManager, provider: String): Location? =
        withContext(Dispatchers.Main.immediate) {
            suspendCancellableCoroutine { cont ->
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        val signal = CancellationSignal()
                        cont.invokeOnCancellation { signal.cancel() }
                        manager.getCurrentLocation(provider, signal, appContext.mainExecutor) { location ->
                            if (cont.isActive) cont.resume(location)
                        }
                    } else {
                        @Suppress("DEPRECATION")
                        val listener = object : LocationListener {
                            private var done = false
                            override fun onLocationChanged(location: Location) {
                                if (done) return
                                done = true
                                manager.removeUpdates(this)
                                if (cont.isActive) cont.resume(location)
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
                            override fun onProviderEnabled(provider: String) = Unit
                            override fun onProviderDisabled(provider: String) = Unit
                        }
                        cont.invokeOnCancellation {
                            runCatching { manager.removeUpdates(listener) }
                        }
                        @Suppress("DEPRECATION")
                        manager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                    }
                } catch (e: SecurityException) {
                    if (cont.isActive) cont.resumeWithException(LocationPermissionException())
                }
            }
        }

    private fun Location.toGeoPoint() = GeoPoint(latitude, longitude)

    private companion object {
        const val TIMEOUT_MS = 12_000L
        const val FRESH_LOCATION_MS = 10 * 60 * 1000L
    }
}

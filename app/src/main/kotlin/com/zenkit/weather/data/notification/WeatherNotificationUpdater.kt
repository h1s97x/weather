package com.zenkit.weather.data.notification

import android.content.Context
import com.zenkit.weather.AppContainer
import com.zenkit.weather.data.WeatherResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.firstOrNull

/**
 * 后台刷新完成后同步常驻通知：
 * - 开关开启且当前城市能取到快照（刚刷新的缓存或旧缓存）时写入通知；
 * - 开关关闭或当前城市无可用快照时移除通知，避免残留过期的城市天气；
 * - 读取偏好或取数失败时静默跳过，不影响后台任务收尾。
 */
object WeatherNotificationUpdater {

    suspend fun sync(context: Context, container: AppContainer) {
        val appContext = context.applicationContext
        val settings = try {
            container.settingsPreferences.settings.firstOrNull()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        } ?: return
        if (!settings.ongoingNotification) {
            WeatherNotifier.cancel(appContext)
            return
        }
        val city = try {
            container.cityPreferences.state.firstOrNull()?.selectedCity
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
        if (city == null) {
            WeatherNotifier.cancel(appContext)
            return
        }
        val result = try {
            container.weatherRepository.getWeather(city, forceRefresh = false)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
        val snapshot = (result as? WeatherResult.Success)?.snapshot
        if (snapshot == null) {
            WeatherNotifier.cancel(appContext)
            return
        }
        WeatherNotifier.show(appContext, city.name, snapshot, settings)
    }
}

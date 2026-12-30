package com.zenkit.weather.data.notification

import android.content.Context
import com.zenkit.weather.AppContainer
import com.zenkit.weather.data.WeatherResult
import com.zenkit.weather.domain.alert.WeatherAlertEvaluator
import com.zenkit.weather.domain.alert.WeatherAlertPlanner
import com.zenkit.weather.domain.alert.WeatherAlertState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * 本地阈值提醒同步：读取开关与全部已添加城市，逐城市用本地缓存的 Open-Meteo 快照评估阈值规则，
 * 经冷却规划后发送 / 取消通知并持久化状态。
 * - 开关关闭、无通知权限或无城市时取消全部提醒并清空状态；
 * - 单个城市取数失败跳过，不影响其余城市；
 * - 前台刷新与后台定时任务都会调用，互斥锁避免并发重复发送。
 */
object WeatherAlertUpdater {

    private val mutex = Mutex()

    suspend fun sync(context: Context, container: AppContainer) {
        mutex.withLock {
            val appContext = context.applicationContext
            val settings = try {
                container.settingsPreferences.settings.firstOrNull()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                null
            } ?: return@withLock
            val store = WeatherAlertStore(appContext)

            if (!settings.weatherAlertsEnabled || !WeatherAlertNotifier.canPost(appContext)) {
                WeatherAlertNotifier.cancelAll(appContext)
                if (settings.weatherAlertsEnabled || store.read() != WeatherAlertState()) {
                    store.write(WeatherAlertState())
                }
                return@withLock
            }

            val cityState = try {
                container.cityPreferences.state.firstOrNull()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                null
            } ?: return@withLock
            val cities = cityState.savedCities
                .ifEmpty { listOfNotNull(cityState.selectedCity) }
                .distinctBy { it.id }
            if (cities.isEmpty()) {
                WeatherAlertNotifier.cancelAll(appContext)
                store.write(WeatherAlertState())
                return@withLock
            }

            var state = store.read()
            val cityIds = cities.map { it.id }.toSet()
            val removedKeys = state.active.filter { it.substringBeforeLast(':') !in cityIds }
            if (removedKeys.isNotEmpty()) {
                removedKeys.forEach { WeatherAlertNotifier.cancel(appContext, it) }
                state = state.copy(
                    active = state.active - removedKeys.toSet(),
                    sentAt = state.sentAt.filterKeys { it !in removedKeys },
                )
            }

            val nowMillis = System.currentTimeMillis()
            for (city in cities) {
                val result = try {
                    container.weatherRepository.getWeather(city, forceRefresh = false)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    null
                }
                val snapshot = (result as? WeatherResult.Success)?.snapshot ?: continue
                val alerts = WeatherAlertEvaluator.evaluate(snapshot)
                val plan = WeatherAlertPlanner.plan(city.id, alerts, nowMillis, state)
                state = plan.state
                plan.cancelledKeys.forEach { key -> WeatherAlertNotifier.cancel(appContext, key) }
                plan.alerts.forEach { planned ->
                    WeatherAlertNotifier.show(appContext, city.name, planned.key, planned.alert)
                }
            }
            store.write(state)
        }
    }
}

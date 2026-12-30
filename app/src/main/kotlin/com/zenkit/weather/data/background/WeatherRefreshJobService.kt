package com.zenkit.weather.data.background

import android.app.job.JobParameters
import android.app.job.JobService
import com.zenkit.weather.WeatherApplication
import com.zenkit.weather.data.notification.WeatherAlertUpdater
import com.zenkit.weather.data.notification.WeatherNotificationUpdater
import com.zenkit.weather.data.widget.WeatherWidgetUpdater
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

/**
 * JobScheduler 定时任务：周期性刷新全部已添加（含置顶 / 关注）城市的天气缓存，
 * 完成后同步桌面小组件与常驻通知，不改界面；系统可在低电量 / 无网络时自动延后。
 */
class WeatherRefreshJobService : JobService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartJob(params: JobParameters): Boolean {
        val app = application as? WeatherApplication ?: return false
        scope.launch {
            try {
                val container = app.container
                WeatherBackgroundRefresh(
                    repository = container.weatherRepository,
                    cityState = { container.cityPreferences.state.firstOrNull() },
                ).refreshSavedCities()
                // 后台刷新完成（或单个城市回退到旧缓存）后同步桌面小组件与常驻通知；未放置小组件 / 通知关闭时直接返回
                WeatherWidgetUpdater.refreshWidgets(applicationContext, container)
                WeatherNotificationUpdater.sync(applicationContext, container)
                // 本地阈值提醒：按最新快照评估降雨 / 高低温 / 空气质量规则；失败不影响任务收尾
                try {
                    WeatherAlertUpdater.sync(applicationContext, container)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    // 提醒失败静默跳过
                }
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean = true

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}

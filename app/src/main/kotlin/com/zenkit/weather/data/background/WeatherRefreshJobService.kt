package com.zenkit.weather.data.background

import android.app.job.JobParameters
import android.app.job.JobService
import com.zenkit.weather.WeatherApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

/**
 * JobScheduler 定时任务：周期性刷新当前选中城市的天气缓存。
 * 只读写本地缓存与网络请求，不弹通知、不改界面；系统可在低电量 / 无网络时自动延后。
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
                ).refreshSelectedCity()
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

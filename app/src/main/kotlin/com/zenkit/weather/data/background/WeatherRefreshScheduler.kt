package com.zenkit.weather.data.background

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context

/**
 * 周期性后台刷新的调度入口（使用系统 JobScheduler，零额外依赖）：
 * - 已排期则跳过，重复调用幂等；
 * - 要求有网络（NETWORK_TYPE_ANY），不限制计费网络（天气请求很小）；
 * - setPersisted(true) 配合 RECEIVE_BOOT_COMPLETED 在重启后自动恢复（需系统允许）。
 */
object WeatherRefreshScheduler {

    const val JOB_ID: Int = 0x7e47

    fun schedule(context: Context) {
        val jobScheduler = context.getSystemService(JobScheduler::class.java) ?: return
        if (jobScheduler.getPendingJob(JOB_ID) != null) return
        val job = JobInfo.Builder(
            JOB_ID,
            ComponentName(context.applicationContext, WeatherRefreshJobService::class.java),
        )
            .setPeriodic(WeatherBackgroundRefresh.REFRESH_INTERVAL_MS)
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPersisted(true)
            .build()
        runCatching { jobScheduler.schedule(job) }
    }

    fun cancel(context: Context) {
        val jobScheduler = context.getSystemService(JobScheduler::class.java) ?: return
        runCatching { jobScheduler.cancel(JOB_ID) }
    }
}

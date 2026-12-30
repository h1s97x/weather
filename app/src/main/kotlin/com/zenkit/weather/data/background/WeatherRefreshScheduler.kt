package com.zenkit.weather.data.background

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.os.PersistableBundle

/**
 * 周期性后台刷新的调度入口（使用系统 JobScheduler，零额外依赖）：
 * - 已排期且周期与约束版本一致则跳过，重复调用幂等；旧版本排下的任务（缺少当前约束版本标记）会取消并重新排期；
 * - 要求有网络（NETWORK_TYPE_ANY）且电量不低（setRequiresBatteryNotLow），不限制计费网络（天气请求很小），
 *   低电量或省电模式下由系统延后执行；
 * - setPersisted(true) 配合 RECEIVE_BOOT_COMPLETED 在重启后自动恢复（需系统允许）。
 */
object WeatherRefreshScheduler {

    const val JOB_ID: Int = 0x7e47

    fun schedule(context: Context) {
        val jobScheduler = context.getSystemService(JobScheduler::class.java) ?: return
        val existing = jobScheduler.getPendingJob(JOB_ID)
        if (existing != null && isCurrent(existing)) return
        if (existing != null) runCatching { jobScheduler.cancel(JOB_ID) }
        val extras = PersistableBundle().apply {
            putInt(EXTRA_CONSTRAINTS_VERSION, CONSTRAINTS_VERSION)
        }
        val job = JobInfo.Builder(
            JOB_ID,
            ComponentName(context.applicationContext, WeatherRefreshJobService::class.java),
        )
            .setPeriodic(WeatherBackgroundRefresh.REFRESH_INTERVAL_MS)
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setRequiresBatteryNotLow(true)
            .setPersisted(true)
            .setExtras(extras)
            .build()
        runCatching { jobScheduler.schedule(job) }
    }

    fun cancel(context: Context) {
        val jobScheduler = context.getSystemService(JobScheduler::class.java) ?: return
        runCatching { jobScheduler.cancel(JOB_ID) }
    }

    private fun isCurrent(job: JobInfo): Boolean =
        job.intervalMillis == WeatherBackgroundRefresh.REFRESH_INTERVAL_MS &&
            job.isPersisted &&
            job.extras.getInt(EXTRA_CONSTRAINTS_VERSION, 0) == CONSTRAINTS_VERSION

    // 约束变更（例如新增电量不低要求）时递增版本号，旧任务因缺少对应 extras 会被取消并重新排期
    private const val EXTRA_CONSTRAINTS_VERSION = "constraints_version"
    private const val CONSTRAINTS_VERSION = 2
}

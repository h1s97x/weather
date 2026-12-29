package com.zenkit.weather.data.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import com.zenkit.weather.R
import com.zenkit.weather.WeatherApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * 桌面小组件（AppWidgetProvider）：系统在小组件首次添加、桌面重启与约 30 分钟周期更新时触发 [onUpdate]。
 * 使用 goAsync() 把取数放到 IO 线程，超过 [UPDATE_TIMEOUT_MS] 未完成则显示占位文案，避免占用广播超时。
 */
class WeatherWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val app = context.applicationContext as? WeatherApplication ?: return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                WeatherWidgetUpdater.showMessage(appContext, appContext.getString(R.string.widget_loading))
                val updated = withTimeoutOrNull(UPDATE_TIMEOUT_MS) {
                    WeatherWidgetUpdater.refreshWidgets(appContext, app.container)
                    true
                }
                if (updated == null) {
                    WeatherWidgetUpdater.showMessage(appContext, appContext.getString(R.string.widget_unavailable))
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        /** goAsync 广播的总时长约 10 秒，留 1 秒余量。 */
        const val UPDATE_TIMEOUT_MS: Long = 9_000L
    }
}

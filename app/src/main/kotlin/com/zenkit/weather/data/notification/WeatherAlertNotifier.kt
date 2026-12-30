package com.zenkit.weather.data.notification

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.zenkit.weather.MainActivity
import com.zenkit.weather.R
import com.zenkit.weather.domain.alert.WeatherAlert
import com.zenkit.weather.domain.alert.WeatherAlertKind

/**
 * 本地阈值提醒通知：独立渠道（默认重要性，可单独关闭），
 * 通知 ID 由「城市 ID:提醒类型」稳定映射生成，条件消失或关闭开关时可精确取消。
 */
object WeatherAlertNotifier {

    const val CHANNEL_ID = "weather_alerts"

    /** 通知 ID 基址，避开常驻通知占用的小整数区间。 */
    private const val ID_BASE = 0x01000000

    fun canPost(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    fun notificationId(key: String): Int = ID_BASE + (key.hashCode() and 0x00ffffff)

    fun show(context: Context, cityName: String, key: String, alert: WeatherAlert) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        ensureChannel(context, manager)
        val formatted = format(context, alert)
        val id = notificationId(key)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_weather)
            .setContentTitle("$cityName · ${formatted.first}")
            .setContentText(formatted.second)
            .setStyle(Notification.BigTextStyle().bigText(formatted.second))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setShowWhen(true)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .build()
        runCatching { manager.notify(id, notification) }
    }

    fun cancel(context: Context, key: String) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        runCatching { manager.cancel(notificationId(key)) }
    }

    /** 取消本应用提醒渠道下所有已展示的通知（不影响常驻通知渠道）。 */
    fun cancelAll(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        runCatching {
            manager.activeNotifications.forEach { sbn ->
                if (sbn.notification?.channelId == CHANNEL_ID) {
                    manager.cancel(sbn.id)
                }
            }
        }
    }

    private fun format(context: Context, alert: WeatherAlert): Pair<String, String> = when (alert.kind) {
        WeatherAlertKind.RAIN -> {
            val title = context.getString(R.string.alert_rain_title)
            if (alert.hourLabel == null) {
                title to context.getString(R.string.alert_rain_now_message)
            } else {
                title to context.getString(
                    R.string.alert_rain_upcoming_message,
                    alert.hourLabel,
                    alert.value ?: 0,
                )
            }
        }

        WeatherAlertKind.HEAT -> context.getString(R.string.alert_heat_title) to
            context.getString(R.string.alert_heat_message, alert.value ?: 0)

        WeatherAlertKind.COLD -> context.getString(R.string.alert_cold_title) to
            context.getString(R.string.alert_cold_message, alert.value ?: 0)

        WeatherAlertKind.AIR_QUALITY -> context.getString(R.string.alert_air_title) to
            context.getString(R.string.alert_air_message, alert.value ?: 0)
    }

    private fun ensureChannel(context: Context, manager: NotificationManager) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_alert_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.notification_alert_channel_desc)
        }
        manager.createNotificationChannel(channel)
    }
}

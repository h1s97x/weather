package com.zenkit.weather.data.notification

import android.content.Context
import com.zenkit.weather.domain.alert.AlertStateCodec
import com.zenkit.weather.domain.alert.WeatherAlertState

/**
 * 本地阈值提醒状态持久化（SharedPreferences，JSON 文本）：
 * 记录各城市 / 类型提醒上次发送时间与当前展示中的通知，供后台任务与前台同步共用。
 */
class WeatherAlertStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun read(): WeatherAlertState = AlertStateCodec.decode(prefs.getString(KEY_STATE, null))

    fun write(state: WeatherAlertState) {
        runCatching { prefs.edit().putString(KEY_STATE, AlertStateCodec.encode(state)).apply() }
    }

    private companion object {
        const val PREFS_NAME = "weather_alerts"
        const val KEY_STATE = "state"
    }
}

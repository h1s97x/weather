package com.zenkit.weather.data.notification

import com.zenkit.weather.domain.mapping.UnitFormatter
import com.zenkit.weather.domain.mapping.WeatherCodeMapper
import com.zenkit.weather.domain.model.WeatherSettings
import com.zenkit.weather.domain.model.WeatherSnapshot
import com.zenkit.weather.domain.text.DefaultWeatherTexts
import com.zenkit.weather.domain.text.WeatherTextKey
import com.zenkit.weather.domain.text.WeatherTexts
import com.zenkit.weather.domain.weather.WeatherSlices

/**
 * 常驻通知的标题与正文。
 */
data class WeatherNotificationContent(
    val title: String,
    val text: String,
)

/**
 * 常驻通知文案的纯函数部分（不依赖 Android 框架类，便于单元测试）。
 * 温度与单位跟随用户设置；今日最高 / 最低按 current.time 的日期取当天逐日预报
 * （接口带 past_days=1，daily 第一条可能是昨天），找不到时退回第一条。
 */
object WeatherNotificationFormatter {

    fun build(
        cityName: String,
        snapshot: WeatherSnapshot,
        settings: WeatherSettings,
        texts: WeatherTexts = DefaultWeatherTexts,
    ): WeatherNotificationContent {
        val unit = settings.temperatureUnit
        val current = snapshot.current
        val condition = WeatherCodeMapper.describe(current.weatherCode, texts).text
        val currentTemp = UnitFormatter.formatTemperature(current.temperatureC, unit)
        val feelsLike = UnitFormatter.formatTemperature(current.apparentTemperatureC, unit)
        val today = WeatherSlices.today(snapshot.daily, current.time.take(10))
        val text = if (today != null) {
            val high = UnitFormatter.formatTemperature(today.maxTempC, unit)
            val low = UnitFormatter.formatTemperature(today.minTempC, unit)
            texts.text(WeatherTextKey.NOTIFICATION_TEXT_PATTERN, high, low, feelsLike)
        } else {
            texts.text(WeatherTextKey.FEELS_LIKE_PATTERN, feelsLike)
        }
        return WeatherNotificationContent(
            title = texts.text(WeatherTextKey.NOTIFICATION_TITLE_PATTERN, cityName, currentTemp, condition),
            text = text,
        )
    }
}

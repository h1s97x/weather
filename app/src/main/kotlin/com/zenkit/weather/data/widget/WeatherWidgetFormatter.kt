package com.zenkit.weather.data.widget

import com.zenkit.weather.domain.mapping.UnitFormatter
import com.zenkit.weather.domain.mapping.WeatherCodeMapper
import com.zenkit.weather.domain.model.WeatherSettings
import com.zenkit.weather.domain.model.WeatherSnapshot
import com.zenkit.weather.domain.text.DefaultWeatherTexts
import com.zenkit.weather.domain.text.WeatherTextKey
import com.zenkit.weather.domain.text.WeatherTexts
import com.zenkit.weather.domain.weather.WeatherSlices

/**
 * 桌面小组件要显示的文案字段（与 RemoteViews 布局中的控件一一对应）。
 */
data class WeatherWidgetContent(
    val cityName: String,
    val temperature: String,
    val condition: String,
    val range: String,
    val detail: String,
)

/**
 * 桌面小组件文案的纯函数部分（不依赖 Android 框架类，便于单元测试）。
 * 温度与单位跟随用户设置；今日最高 / 最低按 current.time 的日期取当天逐日预报
 * （接口带 past_days=1，daily 第一条可能是昨天），缺失时回退为体感温度。
 */
object WeatherWidgetFormatter {

    const val PLACEHOLDER_TEMPERATURE = "--°"

    fun build(
        cityName: String,
        snapshot: WeatherSnapshot,
        settings: WeatherSettings,
        texts: WeatherTexts = DefaultWeatherTexts,
    ): WeatherWidgetContent {
        val unit = settings.temperatureUnit
        val current = snapshot.current
        val today = WeatherSlices.today(snapshot.daily, current.time.take(10))
        val feelsLike = texts.text(
            WeatherTextKey.FEELS_LIKE_PATTERN,
            UnitFormatter.formatTemperature(current.apparentTemperatureC, unit),
        )
        val range = if (today != null) {
            val high = UnitFormatter.formatTemperature(today.maxTempC, unit)
            val low = UnitFormatter.formatTemperature(today.minTempC, unit)
            texts.text(WeatherTextKey.WIDGET_RANGE_PATTERN, high, low)
        } else {
            feelsLike
        }
        return WeatherWidgetContent(
            cityName = cityName,
            temperature = UnitFormatter.formatTemperature(current.temperatureC, unit),
            condition = WeatherCodeMapper.describe(current.weatherCode, texts).text,
            range = range,
            detail = if (today != null) feelsLike else "",
        )
    }

    /** 无城市 / 暂无数据 / 正在加载时的占位内容。 */
    fun placeholder(cityName: String?, message: String): WeatherWidgetContent = WeatherWidgetContent(
        cityName = cityName.orEmpty(),
        temperature = PLACEHOLDER_TEMPERATURE,
        condition = message,
        range = "",
        detail = "",
    )
}

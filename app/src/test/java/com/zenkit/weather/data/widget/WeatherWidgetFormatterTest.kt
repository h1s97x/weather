package com.zenkit.weather.data.widget

import com.zenkit.weather.TestFixtures
import com.zenkit.weather.domain.model.DailyPoint
import com.zenkit.weather.domain.model.TemperatureUnit
import com.zenkit.weather.domain.model.WeatherSettings
import kotlin.test.Test
import kotlin.test.assertEquals

class WeatherWidgetFormatterTest {

    private val celsius = WeatherSettings()

    @Test
    fun `content uses celsius and today range by default`() {
        val content = WeatherWidgetFormatter.build("北京", TestFixtures.sampleSnapshot(), celsius)

        assertEquals("北京", content.cityName)
        assertEquals("3°", content.temperature)
        assertEquals("晴", content.condition)
        assertEquals("最高 3° / 最低 -5°", content.range)
        assertEquals("体感 -2°", content.detail)
    }

    @Test
    fun `fahrenheit setting converts temperature range and feels-like`() {
        val settings = WeatherSettings(temperatureUnit = TemperatureUnit.FAHRENHEIT)

        val content = WeatherWidgetFormatter.build("北京", TestFixtures.sampleSnapshot(), settings)

        assertEquals("37°", content.temperature)
        assertEquals("最高 37° / 最低 24°", content.range)
        assertEquals("体感 28°", content.detail)
    }

    @Test
    fun `missing daily forecast falls back to feels-like in range`() {
        val snapshot = TestFixtures.sampleSnapshot().copy(daily = emptyList())

        val content = WeatherWidgetFormatter.build("上海", snapshot, celsius)

        assertEquals("上海", content.cityName)
        assertEquals("3°", content.temperature)
        assertEquals("体感 -2°", content.range)
        assertEquals("", content.detail)
    }

    @Test
    fun `daily list starting with yesterday still uses today range`() {
        val base = TestFixtures.sampleSnapshot()
        val yesterday = DailyPoint("2026-12-27", 0, 10.0, 0.0, 0, 10.0, null, null, null)
        val content = WeatherWidgetFormatter.build("北京", base.copy(daily = listOf(yesterday) + base.daily), celsius)

        assertEquals("最高 3° / 最低 -5°", content.range)
        assertEquals("体感 -2°", content.detail)
    }

    @Test
    fun `daily list without current date falls back to first entry`() {
        val base = TestFixtures.sampleSnapshot()
        val yesterday = DailyPoint("2026-12-27", 0, 10.0, 0.0, 0, 10.0, null, null, null)
        val content = WeatherWidgetFormatter.build("北京", base.copy(daily = listOf(yesterday)), celsius)

        assertEquals("最高 10° / 最低 0°", content.range)
        assertEquals("体感 -2°", content.detail)
    }

    @Test
    fun `placeholder keeps city name and uses dashes for temperature`() {
        val withCity = WeatherWidgetFormatter.placeholder("上海", "暂无天气，点按打开应用")
        assertEquals("上海", withCity.cityName)
        assertEquals("--°", withCity.temperature)
        assertEquals("暂无天气，点按打开应用", withCity.condition)
        assertEquals("", withCity.range)
        assertEquals("", withCity.detail)

        val noCity = WeatherWidgetFormatter.placeholder(null, "打开应用选择城市")
        assertEquals("", noCity.cityName)
        assertEquals("打开应用选择城市", noCity.condition)
    }
}

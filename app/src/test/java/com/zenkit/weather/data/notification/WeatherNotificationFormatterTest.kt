package com.zenkit.weather.data.notification

import com.zenkit.weather.TestFixtures
import com.zenkit.weather.domain.model.TemperatureUnit
import com.zenkit.weather.domain.model.WeatherSettings
import kotlin.test.Test
import kotlin.test.assertEquals

class WeatherNotificationFormatterTest {

    private val celsius = WeatherSettings()

    @Test
    fun `title and text use celsius by default`() {
        val content = WeatherNotificationFormatter.build("北京", TestFixtures.sampleSnapshot(), celsius)

        assertEquals("北京 3° 晴", content.title)
        assertEquals("最高 3° · 最低 -5° · 体感 -2°", content.text)
    }

    @Test
    fun `fahrenheit setting converts all temperatures`() {
        val settings = WeatherSettings(temperatureUnit = TemperatureUnit.FAHRENHEIT)

        val content = WeatherNotificationFormatter.build("北京", TestFixtures.sampleSnapshot(), settings)

        assertEquals("北京 37° 晴", content.title)
        assertEquals("最高 37° · 最低 24° · 体感 28°", content.text)
    }

    @Test
    fun `missing daily forecast falls back to feels-like only`() {
        val snapshot = TestFixtures.sampleSnapshot().copy(daily = emptyList())

        val content = WeatherNotificationFormatter.build("上海", snapshot, celsius)

        assertEquals("上海 3° 晴", content.title)
        assertEquals("体感 -2°", content.text)
    }
}

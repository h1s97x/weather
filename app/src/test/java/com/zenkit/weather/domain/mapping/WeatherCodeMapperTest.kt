package com.zenkit.weather.domain.mapping

import kotlin.test.Test
import kotlin.test.assertEquals

class WeatherCodeMapperTest {

    @Test
    fun `maps clear cloudy and overcast codes`() {
        assertEquals("晴", WeatherCodeMapper.describe(0).text)
        assertEquals(WeatherIcon.CLEAR, WeatherCodeMapper.describe(0).icon)
        assertEquals("晴间多云", WeatherCodeMapper.describe(1).text)
        assertEquals("多云", WeatherCodeMapper.describe(2).text)
        assertEquals(WeatherIcon.PARTLY_CLOUDY, WeatherCodeMapper.describe(2).icon)
        assertEquals("阴", WeatherCodeMapper.describe(3).text)
        assertEquals(WeatherIcon.OVERCAST, WeatherCodeMapper.describe(3).icon)
    }

    @Test
    fun `maps fog and drizzle codes`() {
        assertEquals("雾", WeatherCodeMapper.describe(45).text)
        assertEquals(WeatherIcon.FOG, WeatherCodeMapper.describe(45).icon)
        assertEquals("雾凇", WeatherCodeMapper.describe(48).text)
        assertEquals("小毛毛雨", WeatherCodeMapper.describe(51).text)
        assertEquals("毛毛雨", WeatherCodeMapper.describe(53).text)
        assertEquals("大毛毛雨", WeatherCodeMapper.describe(55).text)
        assertEquals("冻毛毛雨", WeatherCodeMapper.describe(56).text)
        assertEquals("强冻毛毛雨", WeatherCodeMapper.describe(57).text)
        assertEquals(WeatherIcon.SLEET, WeatherCodeMapper.describe(57).icon)
    }

    @Test
    fun `maps rain and freezing rain codes`() {
        assertEquals("小雨", WeatherCodeMapper.describe(61).text)
        assertEquals("中雨", WeatherCodeMapper.describe(63).text)
        assertEquals("大雨", WeatherCodeMapper.describe(65).text)
        assertEquals(WeatherIcon.RAIN, WeatherCodeMapper.describe(65).icon)
        assertEquals("冻雨", WeatherCodeMapper.describe(66).text)
        assertEquals("强冻雨", WeatherCodeMapper.describe(67).text)
        assertEquals(WeatherIcon.SLEET, WeatherCodeMapper.describe(66).icon)
    }

    @Test
    fun `maps snow and shower codes`() {
        assertEquals("小雪", WeatherCodeMapper.describe(71).text)
        assertEquals("中雪", WeatherCodeMapper.describe(73).text)
        assertEquals("大雪", WeatherCodeMapper.describe(75).text)
        assertEquals("米雪", WeatherCodeMapper.describe(77).text)
        assertEquals(WeatherIcon.SNOW, WeatherCodeMapper.describe(75).icon)
        assertEquals("阵雨", WeatherCodeMapper.describe(80).text)
        assertEquals("强阵雨", WeatherCodeMapper.describe(81).text)
        assertEquals("暴雨", WeatherCodeMapper.describe(82).text)
        assertEquals(WeatherIcon.SHOWERS, WeatherCodeMapper.describe(82).icon)
        assertEquals("阵雪", WeatherCodeMapper.describe(85).text)
        assertEquals("强阵雪", WeatherCodeMapper.describe(86).text)
    }

    @Test
    fun `maps thunderstorm codes`() {
        assertEquals("雷阵雨", WeatherCodeMapper.describe(95).text)
        assertEquals("雷阵雨伴冰雹", WeatherCodeMapper.describe(96).text)
        assertEquals("强雷阵雨伴冰雹", WeatherCodeMapper.describe(99).text)
        assertEquals(WeatherIcon.THUNDERSTORM, WeatherCodeMapper.describe(95).icon)
    }

    @Test
    fun `unknown code falls back to friendly text`() {
        val condition = WeatherCodeMapper.describe(999)
        assertEquals("未知", condition.text)
        assertEquals(WeatherIcon.UNKNOWN, condition.icon)
        assertEquals(999, condition.code)
    }
}

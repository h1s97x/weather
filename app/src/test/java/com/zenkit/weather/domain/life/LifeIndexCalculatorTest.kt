package com.zenkit.weather.domain.life

import com.zenkit.weather.TestFixtures
import com.zenkit.weather.domain.mapping.ChinaAqi
import com.zenkit.weather.domain.model.DailyPoint
import com.zenkit.weather.domain.model.WeatherSnapshot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LifeIndexCalculatorTest {

    @Test
    fun `cold sunny winter sample produces expected indices in order`() {
        val indices = LifeIndexCalculator.compute(TestFixtures.sampleSnapshot(), aqi = null)

        assertEquals(
            listOf(
                LifeIndexKind.DRESSING,
                LifeIndexKind.SUNSCREEN,
                LifeIndexKind.COLD,
                LifeIndexKind.CAR_WASH,
                LifeIndexKind.SPORT,
                LifeIndexKind.FISHING,
                LifeIndexKind.ALLERGY,
            ),
            indices.map { it.kind },
        )
        assertEquals("宜穿厚棉衣", indices[0].summary)
        assertTrue(indices[0].detail.contains("羽绒服"))
        assertEquals("无需特别防晒", indices[1].summary)
        assertEquals("易发感冒", indices[2].summary)
        assertEquals("适宜洗车", indices[3].summary)
        assertEquals("适宜运动", indices[4].summary)
        assertEquals("较不宜钓鱼", indices[5].summary)
        assertEquals("较易发过敏", indices[6].summary)
        indices.forEach { assertTrue(it.detail.isNotBlank(), "${it.kind} 缺少文案") }
    }

    @Test
    fun `hot sunny day with heavy pollution limits sport and sunscreen`() {
        val base = TestFixtures.sampleSnapshot()
        val hotDaily = DailyPoint(
            date = "2026-12-28",
            weatherCode = 0,
            maxTempC = 31.0,
            minTempC = 25.0,
            precipitationProbabilityMax = 10,
            windSpeedMaxKmh = 12.0,
            sunrise = "2026-12-28T07:35",
            sunset = "2026-12-28T16:56",
            uvIndexMax = 9.0,
        )
        val snapshot = base.copy(
            current = base.current.copy(
                temperatureC = 30.0,
                apparentTemperatureC = 30.0,
                humidityPercent = 60,
                windSpeedKmh = 10.0,
                weatherCode = 0,
            ),
            daily = listOf(hotDaily),
        )
        val indices = LifeIndexCalculator.compute(snapshot, ChinaAqi.info(180))

        assertEquals("宜穿短袖", indices[0].summary)
        assertEquals("加强防晒", indices[1].summary)
        assertEquals("少发感冒", indices[2].summary)
        assertEquals("适宜洗车", indices[3].summary)
        assertEquals("不宜运动", indices[4].summary)
        assertTrue(indices[4].detail.contains("中度污染"))
        assertEquals("适宜钓鱼", indices[5].summary)
        assertEquals("少发过敏", indices[6].summary)
    }

    @Test
    fun `rainy thunderstorm day advises against washing car and outdoor sport`() {
        val base = TestFixtures.sampleSnapshot()
        val rainyDaily = base.daily.first().copy(
            weatherCode = 95,
            precipitationProbabilityMax = 80,
            uvIndexMax = 4.0,
        )
        val snapshot = base.copy(
            current = base.current.copy(
                apparentTemperatureC = 22.0,
                humidityPercent = 85,
                windSpeedKmh = 20.0,
                weatherCode = 95,
            ),
            daily = listOf(rainyDaily),
        )
        val indices = LifeIndexCalculator.compute(snapshot, ChinaAqi.info(40)).associateBy { it.kind }

        assertEquals("宜穿长袖", indices.getValue(LifeIndexKind.DRESSING).summary)
        assertTrue(indices.getValue(LifeIndexKind.DRESSING).detail.contains("带伞"))
        assertEquals("宜涂防晒", indices.getValue(LifeIndexKind.SUNSCREEN).summary)
        assertEquals("不宜洗车", indices.getValue(LifeIndexKind.CAR_WASH).summary)
        assertEquals("不宜运动", indices.getValue(LifeIndexKind.SPORT).summary)
        assertEquals("不宜钓鱼", indices.getValue(LifeIndexKind.FISHING).summary)
        assertEquals("不易过敏", indices.getValue(LifeIndexKind.ALLERGY).summary)
    }

    @Test
    fun `missing uv and dry windy air fall back to heuristics`() {
        val base = TestFixtures.sampleSnapshot()
        val daily = base.daily.first().copy(uvIndexMax = null, precipitationProbabilityMax = null)
        val snapshot = base.copy(
            current = base.current.copy(
                apparentTemperatureC = 15.0,
                humidityPercent = 30,
                windSpeedKmh = 18.0,
                weatherCode = 3,
            ),
            daily = listOf(daily),
        )
        val indices = LifeIndexCalculator.compute(snapshot, ChinaAqi.info(120)).associateBy { it.kind }

        assertEquals("宜穿夹克", indices.getValue(LifeIndexKind.DRESSING).summary)
        assertEquals("紫外线较弱", indices.getValue(LifeIndexKind.SUNSCREEN).summary)
        assertEquals("易发过敏", indices.getValue(LifeIndexKind.ALLERGY).summary)
        assertEquals("较不宜运动", indices.getValue(LifeIndexKind.SPORT).summary)
    }

    @Test
    fun `missing daily forecast keeps every index usable`() {
        val indices = LifeIndexCalculator.compute(
            snapshot(apparent = 2.5, humidity = 25, wind = 6.5, daily = emptyList()),
            aqi = null,
        ).associateBy { it.kind }

        assertEquals(7, indices.size)
        assertEquals("宜穿厚棉衣", indices.getValue(LifeIndexKind.DRESSING).summary)
        assertEquals("宜涂防晒", indices.getValue(LifeIndexKind.SUNSCREEN).summary)
        assertEquals("易发感冒", indices.getValue(LifeIndexKind.COLD).summary)
        assertEquals("适宜洗车", indices.getValue(LifeIndexKind.CAR_WASH).summary)
        assertEquals("适宜运动", indices.getValue(LifeIndexKind.SPORT).summary)
        assertEquals("适宜钓鱼", indices.getValue(LifeIndexKind.FISHING).summary)
        assertEquals("较易发过敏", indices.getValue(LifeIndexKind.ALLERGY).summary)
    }

    @Test
    fun `dressing follows temperature thresholds and wind rain suffixes`() {
        assertEquals("宜穿短袖", dressingOf(28.0).summary)
        assertEquals("宜穿长袖", dressingOf(20.0).summary)
        assertEquals("宜穿夹克", dressingOf(12.0).summary)
        assertEquals("宜穿棉衣", dressingOf(5.0).summary)
        assertEquals("宜穿厚棉衣", dressingOf(-3.0).summary)
        assertEquals("宜穿羽绒服", dressingOf(-3.1).summary)

        val windy = dressingOf(15.0, wind = 29.0)
        assertTrue(windy.detail.contains("防风外套"))
        val calm = dressingOf(15.0, wind = 28.9)
        assertFalse(calm.detail.contains("防风外套"))

        val rainyWindy = dressingOf(15.0, wind = 30.0, code = 61)
        assertTrue(rainyWindy.detail.contains("带伞"))
        assertTrue(rainyWindy.detail.contains("防风外套"))
    }

    @Test
    fun `sunscreen covers missing uv fallback and uv thresholds`() {
        assertEquals("宜涂防晒", sunscreenOf(uv = null, code = 0).summary)
        assertEquals("紫外线较弱", sunscreenOf(uv = null, code = 3).summary)
        assertEquals("紫外线较弱", sunscreenOf(uv = null, code = 61).summary)
        assertEquals("无需特别防晒", sunscreenOf(uv = 2.9).summary)
        assertEquals("宜涂防晒", sunscreenOf(uv = 3.0).summary)
        assertEquals("注意防晒", sunscreenOf(uv = 6.0).summary)
        assertEquals("加强防晒", sunscreenOf(uv = 8.0).summary)
    }

    @Test
    fun `sport and fishing respect aqi wind and temperature boundaries`() {
        assertEquals("较不宜运动", sportOf(aqi = 150).summary)
        assertEquals("不宜运动", sportOf(aqi = 151).summary)
        assertTrue(sportOf(aqi = 151).detail.contains("中度污染"))
        assertEquals("适宜运动", sportOf(aqi = 100).summary)
        assertEquals("较不宜运动", sportOf(aqi = 40, wind = 29.0).summary)
        assertEquals("不宜运动", sportOf(aqi = 40, wind = 39.0).summary)
        assertEquals("不宜运动", sportOf(aqi = 40, temp = 35.0).summary)
        assertEquals("不宜运动", sportOf(aqi = 40, temp = -10.0).summary)

        assertEquals("较不宜钓鱼", fishingOf(temp = 2.0).summary)
        assertEquals("适宜钓鱼", fishingOf(temp = 2.1).summary)
        assertEquals("较不宜钓鱼", fishingOf(code = 61, rain = 60).summary)
        assertEquals("适宜钓鱼", fishingOf(code = 61, rain = 59).summary)
        assertEquals("不宜钓鱼", fishingOf(wind = 29.0).summary)
    }

    @Test
    fun `allergy and cold react to humidity wind and temperature range`() {
        assertEquals("不易过敏", allergyOf(humidity = 75).summary)
        assertEquals("不易过敏", allergyOf(humidity = 20, code = 71).summary)
        assertEquals("少发过敏", allergyOf(humidity = 74).summary)
        assertEquals("易发过敏", allergyOf(humidity = 35, wind = 15.0).summary)
        assertEquals("较易发过敏", allergyOf(humidity = 35, wind = 14.9).summary)
        assertEquals("较易发过敏", allergyOf(humidity = 40, wind = 20.0).summary)

        assertEquals("少发感冒", coldOf().summary)
        assertEquals("易发感冒", coldOf(todayRange = 10.0).summary)
        assertEquals("易发感冒", coldOf(todayRange = 5.0, yesterdayRange = 13.0).summary)
        assertEquals("少发感冒", coldOf(todayRange = 5.0, yesterdayRange = 12.9).summary)
        assertEquals("易发感冒", coldOf(temp = 11.0, rainProb = 60).summary)
        assertEquals("少发感冒", coldOf(temp = 11.0, rainProb = 59).summary)
        assertEquals("易发感冒", coldOf(temp = 11.0, code = 61, wind = 20.0).summary)
        assertEquals("易发感冒", coldOf(temp = 4.9).summary)
        assertEquals("少发感冒", coldOf(temp = 5.0).summary)
    }

    private fun snapshot(
        apparent: Double = 20.0,
        humidity: Int = 60,
        wind: Double = 10.0,
        weatherCode: Int = 0,
        daily: List<DailyPoint> = listOf(dayRange(5.0)),
    ): WeatherSnapshot {
        val base = TestFixtures.sampleSnapshot()
        return base.copy(
            current = base.current.copy(
                temperatureC = apparent,
                apparentTemperatureC = apparent,
                humidityPercent = humidity,
                windSpeedKmh = wind,
                weatherCode = weatherCode,
            ),
            daily = daily,
        )
    }

    private fun dayRange(
        range: Double,
        uv: Double? = 4.0,
        rain: Int? = 0,
        date: String = "2026-12-28",
    ): DailyPoint = DailyPoint(
        date = date,
        weatherCode = 0,
        maxTempC = 20.0 + range,
        minTempC = 20.0,
        precipitationProbabilityMax = rain,
        windSpeedMaxKmh = 10.0,
        sunrise = null,
        sunset = null,
        uvIndexMax = uv,
    )

    private fun indexOf(kind: LifeIndexKind, snapshot: WeatherSnapshot, aqi: Int? = null): LifeIndex =
        LifeIndexCalculator.compute(snapshot, aqi?.let { ChinaAqi.info(it) }).first { it.kind == kind }

    private fun dressingOf(temp: Double, wind: Double = 10.0, code: Int = 0): LifeIndex =
        indexOf(LifeIndexKind.DRESSING, snapshot(apparent = temp, wind = wind, weatherCode = code))

    private fun sunscreenOf(uv: Double?, code: Int = 0): LifeIndex =
        indexOf(
            LifeIndexKind.SUNSCREEN,
            snapshot(weatherCode = code, daily = listOf(dayRange(5.0, uv = uv))),
        )

    private fun sportOf(aqi: Int, wind: Double = 10.0, temp: Double = 20.0, code: Int = 0): LifeIndex =
        indexOf(LifeIndexKind.SPORT, snapshot(apparent = temp, wind = wind, weatherCode = code), aqi)

    private fun fishingOf(
        temp: Double = 10.0,
        code: Int = 0,
        rain: Int? = 0,
        wind: Double = 10.0,
    ): LifeIndex = indexOf(
        LifeIndexKind.FISHING,
        snapshot(apparent = temp, wind = wind, weatherCode = code, daily = listOf(dayRange(5.0, rain = rain))),
    )

    private fun allergyOf(humidity: Int, wind: Double = 10.0, code: Int = 0): LifeIndex =
        indexOf(LifeIndexKind.ALLERGY, snapshot(humidity = humidity, wind = wind, weatherCode = code))

    private fun coldOf(
        temp: Double = 20.0,
        todayRange: Double = 5.0,
        yesterdayRange: Double = 5.0,
        rainProb: Int = 0,
        wind: Double = 10.0,
        code: Int = 0,
    ): LifeIndex = indexOf(
        LifeIndexKind.COLD,
        snapshot(
            apparent = temp,
            wind = wind,
            weatherCode = code,
            daily = listOf(
                dayRange(yesterdayRange, date = "2026-12-27"),
                dayRange(todayRange, rain = rainProb, date = "2026-12-28"),
            ),
        ),
    )
}

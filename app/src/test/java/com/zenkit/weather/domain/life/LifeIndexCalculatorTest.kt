package com.zenkit.weather.domain.life

import com.zenkit.weather.TestFixtures
import com.zenkit.weather.domain.mapping.ChinaAqi
import com.zenkit.weather.domain.model.DailyPoint
import kotlin.test.Test
import kotlin.test.assertEquals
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
}

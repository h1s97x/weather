package com.zenkit.weather.domain.alert

import com.zenkit.weather.domain.model.AirQualityData
import com.zenkit.weather.domain.model.CurrentWeather
import com.zenkit.weather.domain.model.DailyPoint
import com.zenkit.weather.domain.model.HourlyPoint
import com.zenkit.weather.domain.model.WeatherSnapshot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WeatherAlertEvaluatorTest {

    private fun snapshot(
        current: CurrentWeather = current(),
        hourly: List<HourlyPoint> = emptyList(),
        daily: List<DailyPoint> = emptyList(),
        air: AirQualityData? = null,
    ) = WeatherSnapshot(
        timezone = "Asia/Shanghai",
        utcOffsetSeconds = 28800,
        current = current,
        hourly = hourly,
        daily = daily,
        fetchedAtMillis = 1_000L,
        airQuality = air,
    )

    private fun current(
        time: String = "2026-12-28T15:00",
        temperatureC: Double = 20.0,
        weatherCode: Int = 0,
        precipitationMm: Double = 0.0,
    ) = CurrentWeather(
        time = time,
        temperatureC = temperatureC,
        apparentTemperatureC = temperatureC,
        humidityPercent = 50,
        weatherCode = weatherCode,
        isDay = true,
        precipitationMm = precipitationMm,
        windSpeedKmh = 5.0,
        windDirectionDegrees = 90,
        pressureHpa = 1013.0,
    )

    private fun hour(time: String, prob: Int?) = HourlyPoint(
        time = time,
        temperatureC = 20.0,
        weatherCode = 0,
        precipitationProbability = prob,
        isDay = true,
    )

    private fun day(date: String = "2026-12-28", max: Double = 25.0, min: Double = 15.0) = DailyPoint(
        date = date,
        weatherCode = 1,
        maxTempC = max,
        minTempC = min,
        precipitationProbabilityMax = 10,
        windSpeedMaxKmh = 10.0,
        sunrise = null,
        sunset = null,
        uvIndexMax = null,
    )

    @Test
    fun `mild clear weather triggers no alerts`() {
        assertEquals(emptyList(), WeatherAlertEvaluator.evaluate(snapshot(daily = listOf(day()))))
    }

    @Test
    fun `current rain weather code triggers rain alert without hour label`() {
        val alerts = WeatherAlertEvaluator.evaluate(snapshot(current = current(weatherCode = 63)))
        assertEquals(listOf(WeatherAlertKind.RAIN), alerts.map { it.kind })
        assertEquals(null, alerts.first().hourLabel)
        assertEquals(WeatherAlertEvaluator.RAIN_COOLDOWN_MS, alerts.first().cooldownMillis)
    }

    @Test
    fun `measurable current precipitation triggers rain alert even with clear code`() {
        val alerts = WeatherAlertEvaluator.evaluate(snapshot(current = current(precipitationMm = 0.1)))
        assertEquals(listOf(WeatherAlertKind.RAIN), alerts.map { it.kind })
    }

    @Test
    fun `upcoming hour at or above threshold triggers rain alert with label and value`() {
        val alerts = WeatherAlertEvaluator.evaluate(
            snapshot(
                hourly = listOf(
                    hour("2026-12-28T15:00", 49),
                    hour("2026-12-28T16:00", 50),
                    hour("2026-12-28T17:00", 80),
                ),
            ),
        )
        assertEquals(1, alerts.size)
        val rain = alerts.first()
        assertEquals(WeatherAlertKind.RAIN, rain.kind)
        assertEquals(50, rain.value)
        assertEquals("16:00", rain.hourLabel)
    }

    @Test
    fun `rain below threshold or beyond lookahead window does not alert`() {
        val below = snapshot(
            hourly = listOf(
                hour("2026-12-28T15:00", 49),
                hour("2026-12-28T16:00", 30),
            ),
        )
        assertTrue(WeatherAlertEvaluator.evaluate(below).none { it.kind == WeatherAlertKind.RAIN })

        val late = snapshot(
            hourly = (0..12).map { offset ->
                val time = java.time.LocalDateTime.of(2026, 12, 28, 15, 0).plusHours(offset.toLong())
                val iso = "${time.year}-%02d-%02dT%02d:00".format(time.monthValue, time.dayOfMonth, time.hour)
                hour(iso, if (offset == 12) 90 else 0)
            },
        )
        assertTrue(WeatherAlertEvaluator.evaluate(late).none { it.kind == WeatherAlertKind.RAIN })
    }

    @Test
    fun `heat alert triggers at threshold using today high`() {
        val hot = WeatherAlertEvaluator.evaluate(snapshot(daily = listOf(day(max = 35.0, min = 20.0))))
        val heat = hot.first { it.kind == WeatherAlertKind.HEAT }
        assertEquals(35, heat.value)
        assertEquals(WeatherAlertEvaluator.TEMPERATURE_COOLDOWN_MS, heat.cooldownMillis)

        val almost = WeatherAlertEvaluator.evaluate(snapshot(daily = listOf(day(max = 34.9, min = 20.0))))
        assertTrue(almost.none { it.kind == WeatherAlertKind.HEAT })
    }

    @Test
    fun `cold alert triggers at threshold using today low`() {
        val cold = WeatherAlertEvaluator.evaluate(snapshot(daily = listOf(day(max = 10.0, min = 0.0))))
        assertEquals(0, cold.first { it.kind == WeatherAlertKind.COLD }.value)

        val below = WeatherAlertEvaluator.evaluate(snapshot(daily = listOf(day(max = 10.0, min = 0.1))))
        assertTrue(below.none { it.kind == WeatherAlertKind.COLD })
    }

    @Test
    fun `temperature falls back to current temperature when daily is missing`() {
        val hot = WeatherAlertEvaluator.evaluate(snapshot(current = current(temperatureC = 36.4)))
        assertEquals(36, hot.first { it.kind == WeatherAlertKind.HEAT }.value)

        val cold = WeatherAlertEvaluator.evaluate(snapshot(current = current(temperatureC = -2.2)))
        assertEquals(-2, cold.first { it.kind == WeatherAlertKind.COLD }.value)
    }

    @Test
    fun `air quality alert only above aqi threshold`() {
        val polluted = WeatherAlertEvaluator.evaluate(
            snapshot(air = AirQualityData(time = "2026-12-28T15:00", usAqi = 101)),
        )
        val air = polluted.first { it.kind == WeatherAlertKind.AIR_QUALITY }
        assertEquals(101, air.value)
        assertEquals(WeatherAlertEvaluator.AIR_QUALITY_COOLDOWN_MS, air.cooldownMillis)

        val good = WeatherAlertEvaluator.evaluate(
            snapshot(air = AirQualityData(time = "2026-12-28T15:00", usAqi = 100)),
        )
        assertTrue(good.none { it.kind == WeatherAlertKind.AIR_QUALITY })
        assertTrue(WeatherAlertEvaluator.evaluate(snapshot()).none { it.kind == WeatherAlertKind.AIR_QUALITY })
    }

    @Test
    fun `multiple rules can trigger together`() {
        val alerts = WeatherAlertEvaluator.evaluate(
            snapshot(
                current = current(weatherCode = 80),
                daily = listOf(day(max = 36.0, min = 20.0)),
                air = AirQualityData(time = "2026-12-28T15:00", usAqi = 160),
            ),
        )
        assertEquals(
            listOf(
                WeatherAlertKind.RAIN,
                WeatherAlertKind.HEAT,
                WeatherAlertKind.AIR_QUALITY,
            ),
            alerts.map { it.kind },
        )
    }
}

package com.zenkit.weather

import com.zenkit.weather.domain.model.CurrentWeather
import com.zenkit.weather.domain.model.DailyPoint
import com.zenkit.weather.domain.model.HourlyPoint
import com.zenkit.weather.domain.model.WeatherSnapshot

object TestFixtures {

    val SAMPLE_JSON = """
        {
          "latitude": 39.89455,
          "longitude": 116.35983,
          "generationtime_ms": 0.55,
          "utc_offset_seconds": 28800,
          "timezone": "Asia/Shanghai",
          "timezone_abbreviation": "GMT+8",
          "elevation": 47.0,
          "current_units": {"temperature_2m": "°C", "wind_speed_10m": "km/h"},
          "current": {
            "time": "2026-12-28T15:00",
            "interval": 900,
            "temperature_2m": 2.5,
            "relative_humidity_2m": 25,
            "apparent_temperature": -2.1,
            "is_day": 1,
            "precipitation": 0.0,
            "weather_code": 0,
            "wind_speed_10m": 6.5,
            "wind_direction_10m": 188,
            "surface_pressure": 1019.5
          },
          "hourly": {
            "time": ["2026-12-28T14:00", "2026-12-28T15:00", "2026-12-28T16:00"],
            "temperature_2m": [1.9, 2.5, 3.1],
            "weather_code": [0, 1, 2],
            "precipitation_probability": [0, 5, 10],
            "is_day": [1, 1, 1]
          },
          "daily": {
            "time": ["2026-12-28", "2026-12-29"],
            "weather_code": [1, 2],
            "temperature_2m_max": [2.8, 2.6],
            "temperature_2m_min": [-4.7, -6.6],
            "precipitation_probability_max": [0, 10],
            "wind_speed_10m_max": [15.4, 7.7],
            "sunrise": ["2026-12-28T07:35", "2026-12-29T07:35"],
            "sunset": ["2026-12-28T16:56", "2026-12-29T16:57"],
            "uv_index_max": [2.35, 2.4],
            "moonrise": ["2026-12-28T22:05", null],
            "moonset": ["2026-12-28T10:36", "2026-12-29T11:02"],
            "moon_phase": [0.694, null]
          }
        }
    """.trimIndent()

    fun sampleSnapshot(fetchedAtMillis: Long = 1_000L): WeatherSnapshot = WeatherSnapshot(
        timezone = "Asia/Shanghai",
        utcOffsetSeconds = 28800,
        current = CurrentWeather(
            time = "2026-12-28T15:00",
            temperatureC = 2.5,
            apparentTemperatureC = -2.1,
            humidityPercent = 25,
            weatherCode = 0,
            isDay = true,
            precipitationMm = 0.0,
            windSpeedKmh = 6.5,
            windDirectionDegrees = 188,
            pressureHpa = 1019.5,
        ),
        hourly = listOf(
            HourlyPoint("2026-12-28T15:00", 2.5, 1, 5, true),
            HourlyPoint("2026-12-28T16:00", 3.1, 2, null, true),
        ),
        daily = listOf(
            DailyPoint(
                date = "2026-12-28",
                weatherCode = 1,
                maxTempC = 2.8,
                minTempC = -4.7,
                precipitationProbabilityMax = 0,
                windSpeedMaxKmh = 15.4,
                sunrise = "2026-12-28T07:35",
                sunset = "2026-12-28T16:56",
                uvIndexMax = 2.35,
                moonrise = "2026-12-28T22:05",
                moonset = "2026-12-28T10:36",
                moonPhase = 0.694,
            ),
            DailyPoint("2026-12-29", 2, 2.6, -6.6, null, null, null, null, null),
        ),
        fetchedAtMillis = fetchedAtMillis,
    )
}

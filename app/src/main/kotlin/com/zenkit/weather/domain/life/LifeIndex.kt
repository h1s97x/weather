package com.zenkit.weather.domain.life

import com.zenkit.weather.domain.mapping.AqiInfo
import com.zenkit.weather.domain.mapping.WeatherCodeMapper
import com.zenkit.weather.domain.mapping.WeatherIcon
import com.zenkit.weather.domain.model.WeatherSnapshot
import com.zenkit.weather.domain.text.DefaultWeatherTexts
import com.zenkit.weather.domain.text.WeatherTextKey
import com.zenkit.weather.domain.text.WeatherTexts
import com.zenkit.weather.domain.weather.WeatherSlices
import kotlin.math.abs

/** 生活指数种类；标题文案由 [WeatherTextKey] 资源提供，界面层按当前语言解析。 */
enum class LifeIndexKind(val titleKey: WeatherTextKey) {
    DRESSING(WeatherTextKey.LIFE_TITLE_DRESSING),
    SUNSCREEN(WeatherTextKey.LIFE_TITLE_SUNSCREEN),
    COLD(WeatherTextKey.LIFE_TITLE_COLD),
    CAR_WASH(WeatherTextKey.LIFE_TITLE_CAR_WASH),
    SPORT(WeatherTextKey.LIFE_TITLE_SPORT),
    FISHING(WeatherTextKey.LIFE_TITLE_FISHING),
    ALLERGY(WeatherTextKey.LIFE_TITLE_ALLERGY),
}

/**
 * 一条生活指数：summary 为短结论（例如「宜穿棉衣」），detail 为一句话建议。
 */
data class LifeIndex(
    val kind: LifeIndexKind,
    val summary: String,
    val detail: String,
)

/**
 * 完全本地的生活指数规则（温度 / 紫外线 / 降水 / 湿度 / 风力 / 空气质量），不依赖付费接口。
 */
object LifeIndexCalculator {

    fun compute(snapshot: WeatherSnapshot, aqi: AqiInfo?, texts: WeatherTexts = DefaultWeatherTexts): List<LifeIndex> {
        val current = snapshot.current
        val today = WeatherSlices.today(snapshot.daily, current.time.take(10))
        val yesterday = snapshot.daily.lastOrNull { it.date < current.time.take(10) }
        val condition = WeatherCodeMapper.describe(current.weatherCode)
        val isRainy = condition.icon in setOf(
            WeatherIcon.DRIZZLE, WeatherIcon.RAIN, WeatherIcon.SHOWERS, WeatherIcon.SLEET, WeatherIcon.SNOW, WeatherIcon.THUNDERSTORM,
        )
        val isThunder = condition.icon == WeatherIcon.THUNDERSTORM
        val temp = current.apparentTemperatureC
        val wind = current.windSpeedKmh
        val humidity = current.humidityPercent
        val uv = today?.uvIndexMax
        val precipProb = today?.precipitationProbabilityMax ?: 0
        val dayRange = today?.let { it.maxTempC - it.minTempC } ?: 0.0
        val yesterdayRange = yesterday?.let { it.maxTempC - it.minTempC } ?: 0.0

        return listOf(
            dressing(temp, isRainy, wind, texts),
            sunscreen(uv, condition.icon, texts),
            cold(temp, dayRange, yesterdayRange, precipProb, wind, isRainy, texts),
            carWash(precipProb, isRainy, wind, condition.icon, texts),
            sport(isRainy, isThunder, wind, aqi, temp, texts),
            fishing(isRainy, isThunder, wind, temp, precipProb, texts),
            allergy(humidity, wind, isRainy, condition.icon, texts),
        )
    }

    private fun index(kind: LifeIndexKind, summary: WeatherTextKey, detail: WeatherTextKey, texts: WeatherTexts): LifeIndex =
        LifeIndex(kind, texts.text(summary), texts.text(detail))

    private fun dressing(temp: Double, isRainy: Boolean, wind: Double, texts: WeatherTexts): LifeIndex {
        val keys = when {
            temp >= 28.0 -> WeatherTextKey.LIFE_DRESSING_SHORT_SUMMARY to WeatherTextKey.LIFE_DRESSING_SHORT_DETAIL
            temp >= 20.0 -> WeatherTextKey.LIFE_DRESSING_LONG_SUMMARY to WeatherTextKey.LIFE_DRESSING_LONG_DETAIL
            temp >= 12.0 -> WeatherTextKey.LIFE_DRESSING_JACKET_SUMMARY to WeatherTextKey.LIFE_DRESSING_JACKET_DETAIL
            temp >= 5.0 -> WeatherTextKey.LIFE_DRESSING_COAT_SUMMARY to WeatherTextKey.LIFE_DRESSING_COAT_DETAIL
            temp >= -3.0 -> WeatherTextKey.LIFE_DRESSING_HEAVY_COAT_SUMMARY to WeatherTextKey.LIFE_DRESSING_HEAVY_COAT_DETAIL
            else -> WeatherTextKey.LIFE_DRESSING_DOWN_SUMMARY to WeatherTextKey.LIFE_DRESSING_DOWN_DETAIL
        }
        val summary = texts.text(keys.first)
        val detail = texts.text(keys.second)
        val suffix = buildString {
            if (isRainy) append(texts.text(WeatherTextKey.LIFE_DRESSING_RAIN_SUFFIX))
            if (wind >= 29.0) append(texts.text(WeatherTextKey.LIFE_DRESSING_WIND_SUFFIX))
        }
        return LifeIndex(LifeIndexKind.DRESSING, summary, if (suffix.isEmpty()) detail else detail + suffix)
    }

    private fun sunscreen(uv: Double?, icon: WeatherIcon, texts: WeatherTexts): LifeIndex {
        if (uv == null) {
            val cloudy = icon in setOf(
                WeatherIcon.OVERCAST, WeatherIcon.FOG, WeatherIcon.RAIN, WeatherIcon.SHOWERS, WeatherIcon.DRIZZLE, WeatherIcon.SNOW, WeatherIcon.SLEET,
            )
            if (cloudy) {
                return index(LifeIndexKind.SUNSCREEN, WeatherTextKey.LIFE_SUNSCREEN_WEAK_SUMMARY, WeatherTextKey.LIFE_SUNSCREEN_WEAK_DETAIL, texts)
            }
            return index(LifeIndexKind.SUNSCREEN, WeatherTextKey.LIFE_SUNSCREEN_APPLY_SUMMARY, WeatherTextKey.LIFE_SUNSCREEN_APPLY_DETAIL, texts)
        }
        return when {
            uv < 3.0 -> index(LifeIndexKind.SUNSCREEN, WeatherTextKey.LIFE_SUNSCREEN_NONE_SUMMARY, WeatherTextKey.LIFE_SUNSCREEN_NONE_DETAIL, texts)
            uv < 6.0 -> index(LifeIndexKind.SUNSCREEN, WeatherTextKey.LIFE_SUNSCREEN_MEDIUM_SUMMARY, WeatherTextKey.LIFE_SUNSCREEN_MEDIUM_DETAIL, texts)
            uv < 8.0 -> index(LifeIndexKind.SUNSCREEN, WeatherTextKey.LIFE_SUNSCREEN_STRONG_SUMMARY, WeatherTextKey.LIFE_SUNSCREEN_STRONG_DETAIL, texts)
            else -> index(LifeIndexKind.SUNSCREEN, WeatherTextKey.LIFE_SUNSCREEN_EXTREME_SUMMARY, WeatherTextKey.LIFE_SUNSCREEN_EXTREME_DETAIL, texts)
        }
    }

    private fun cold(
        temp: Double,
        dayRange: Double,
        yesterdayRange: Double,
        precipProb: Int,
        wind: Double,
        isRainy: Boolean,
        texts: WeatherTexts,
    ): LifeIndex {
        val highRisk = temp < 5.0 || dayRange >= 10.0 || abs(dayRange - yesterdayRange) >= 8.0 ||
            (isRainy && wind >= 20.0) || (precipProb >= 60 && temp < 12.0)
        if (highRisk) {
            return index(LifeIndexKind.COLD, WeatherTextKey.LIFE_COLD_HIGH_SUMMARY, WeatherTextKey.LIFE_COLD_HIGH_DETAIL, texts)
        }
        return index(LifeIndexKind.COLD, WeatherTextKey.LIFE_COLD_LOW_SUMMARY, WeatherTextKey.LIFE_COLD_LOW_DETAIL, texts)
    }

    private fun carWash(precipProb: Int, isRainy: Boolean, wind: Double, icon: WeatherIcon, texts: WeatherTexts): LifeIndex = when {
        isRainy || precipProb >= 50 -> LifeIndex(
            LifeIndexKind.CAR_WASH,
            texts.text(if (isRainy) WeatherTextKey.LIFE_CAR_WASH_BAD_SUMMARY else WeatherTextKey.LIFE_CAR_WASH_LESS_SUMMARY),
            texts.text(if (isRainy) WeatherTextKey.LIFE_CAR_WASH_BAD_DETAIL else WeatherTextKey.LIFE_CAR_WASH_LESS_RAIN_DETAIL),
        )
        wind >= 29.0 || icon == WeatherIcon.SNOW || icon == WeatherIcon.SLEET -> index(
            LifeIndexKind.CAR_WASH,
            WeatherTextKey.LIFE_CAR_WASH_LESS_SUMMARY,
            WeatherTextKey.LIFE_CAR_WASH_LESS_WIND_DETAIL,
            texts,
        )
        else -> index(LifeIndexKind.CAR_WASH, WeatherTextKey.LIFE_CAR_WASH_GOOD_SUMMARY, WeatherTextKey.LIFE_CAR_WASH_GOOD_DETAIL, texts)
    }

    private fun sport(isRainy: Boolean, isThunder: Boolean, wind: Double, aqi: AqiInfo?, temp: Double, texts: WeatherTexts): LifeIndex = when {
        isThunder -> index(LifeIndexKind.SPORT, WeatherTextKey.LIFE_SPORT_THUNDER_SUMMARY, WeatherTextKey.LIFE_SPORT_THUNDER_DETAIL, texts)
        isRainy || wind >= 39.0 || temp >= 35.0 || temp <= -10.0 -> index(
            LifeIndexKind.SPORT,
            WeatherTextKey.LIFE_SPORT_BAD_SUMMARY,
            WeatherTextKey.LIFE_SPORT_BAD_DETAIL,
            texts,
        )
        aqi != null && aqi.aqi > 150 -> LifeIndex(
            LifeIndexKind.SPORT,
            texts.text(WeatherTextKey.LIFE_SPORT_AIR_BAD_SUMMARY),
            texts.text(WeatherTextKey.LIFE_SPORT_AIR_BAD_DETAIL, aqi.levelName),
        )
        aqi != null && aqi.aqi > 100 -> LifeIndex(
            LifeIndexKind.SPORT,
            texts.text(WeatherTextKey.LIFE_SPORT_AIR_MODERATE_SUMMARY),
            texts.text(WeatherTextKey.LIFE_SPORT_AIR_MODERATE_DETAIL, aqi.levelName),
        )
        wind >= 29.0 -> index(LifeIndexKind.SPORT, WeatherTextKey.LIFE_SPORT_WIND_SUMMARY, WeatherTextKey.LIFE_SPORT_WIND_DETAIL, texts)
        else -> index(LifeIndexKind.SPORT, WeatherTextKey.LIFE_SPORT_GOOD_SUMMARY, WeatherTextKey.LIFE_SPORT_GOOD_DETAIL, texts)
    }

    private fun fishing(isRainy: Boolean, isThunder: Boolean, wind: Double, temp: Double, precipProb: Int, texts: WeatherTexts): LifeIndex = when {
        isThunder || wind >= 29.0 -> index(LifeIndexKind.FISHING, WeatherTextKey.LIFE_FISHING_BAD_SUMMARY, WeatherTextKey.LIFE_FISHING_BAD_DETAIL, texts)
        isRainy && precipProb >= 60 -> index(LifeIndexKind.FISHING, WeatherTextKey.LIFE_FISHING_LESS_RAIN_SUMMARY, WeatherTextKey.LIFE_FISHING_LESS_RAIN_DETAIL, texts)
        temp <= 2.0 -> index(LifeIndexKind.FISHING, WeatherTextKey.LIFE_FISHING_LESS_COLD_SUMMARY, WeatherTextKey.LIFE_FISHING_LESS_COLD_DETAIL, texts)
        else -> index(LifeIndexKind.FISHING, WeatherTextKey.LIFE_FISHING_GOOD_SUMMARY, WeatherTextKey.LIFE_FISHING_GOOD_DETAIL, texts)
    }

    private fun allergy(humidity: Int, wind: Double, isRainy: Boolean, icon: WeatherIcon, texts: WeatherTexts): LifeIndex = when {
        isRainy || icon == WeatherIcon.SNOW || icon == WeatherIcon.SLEET || humidity >= 75 -> index(
            LifeIndexKind.ALLERGY,
            WeatherTextKey.LIFE_ALLERGY_LOW_SUMMARY,
            WeatherTextKey.LIFE_ALLERGY_LOW_DETAIL,
            texts,
        )
        humidity <= 35 && wind >= 15.0 -> index(
            LifeIndexKind.ALLERGY,
            WeatherTextKey.LIFE_ALLERGY_HIGH_SUMMARY,
            WeatherTextKey.LIFE_ALLERGY_HIGH_DETAIL,
            texts,
        )
        humidity <= 40 -> index(
            LifeIndexKind.ALLERGY,
            WeatherTextKey.LIFE_ALLERGY_MEDIUM_SUMMARY,
            WeatherTextKey.LIFE_ALLERGY_MEDIUM_DETAIL,
            texts,
        )
        else -> index(LifeIndexKind.ALLERGY, WeatherTextKey.LIFE_ALLERGY_LESS_SUMMARY, WeatherTextKey.LIFE_ALLERGY_LESS_DETAIL, texts)
    }
}

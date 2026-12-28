package com.zenkit.weather.domain.life

import com.zenkit.weather.domain.mapping.AqiInfo
import com.zenkit.weather.domain.mapping.WeatherCodeMapper
import com.zenkit.weather.domain.mapping.WeatherIcon
import com.zenkit.weather.domain.model.WeatherSnapshot
import com.zenkit.weather.domain.weather.WeatherSlices
import kotlin.math.abs

enum class LifeIndexKind(val title: String) {
    DRESSING("穿衣"),
    SUNSCREEN("防晒"),
    COLD("感冒"),
    CAR_WASH("洗车"),
    SPORT("运动"),
    FISHING("钓鱼"),
    ALLERGY("过敏"),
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

    fun compute(snapshot: WeatherSnapshot, aqi: AqiInfo?): List<LifeIndex> {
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
            dressing(temp, isRainy, wind),
            sunscreen(uv, condition.icon),
            cold(temp, dayRange, yesterdayRange, precipProb, wind, isRainy),
            carWash(precipProb, isRainy, wind, condition.icon),
            sport(isRainy, isThunder, wind, aqi, temp),
            fishing(isRainy, isThunder, wind, temp, precipProb),
            allergy(humidity, wind, isRainy, condition.icon),
        )
    }

    private fun dressing(temp: Double, isRainy: Boolean, wind: Double): LifeIndex {
        val (summary, detail) = when {
            temp >= 28.0 -> "宜穿短袖" to "天气炎热，建议穿短袖、短裤等清凉透气衣物，注意防暑补水。"
            temp >= 20.0 -> "宜穿长袖" to "体感舒适，建议穿长袖衬衫、T 恤或薄款长裤。"
            temp >= 12.0 -> "宜穿夹克" to "天气微凉，建议穿夹克、风衣或针织开衫，早晚注意添衣。"
            temp >= 5.0 -> "宜穿棉衣" to "天气较冷，建议穿棉衣、薄羽绒服或厚外套，注意保暖。"
            temp >= -3.0 -> "宜穿厚棉衣" to "天气寒冷，建议穿厚棉衣、羽绒服，外出佩戴围巾手套。"
            else -> "宜穿羽绒服" to "天气严寒，建议穿厚羽绒服并做好头部、手部防寒。"
        }
        val suffix = buildString {
            if (isRainy) append("有降水，外出记得带伞。")
            if (wind >= 29.0) append("风力较大，建议加穿防风外套。")
        }
        return LifeIndex(LifeIndexKind.DRESSING, summary, if (suffix.isEmpty()) detail else detail + suffix)
    }

    private fun sunscreen(uv: Double?, icon: WeatherIcon): LifeIndex {
        if (uv == null) {
            val cloudy = icon in setOf(
                WeatherIcon.OVERCAST, WeatherIcon.FOG, WeatherIcon.RAIN, WeatherIcon.SHOWERS, WeatherIcon.DRIZZLE, WeatherIcon.SNOW, WeatherIcon.SLEET,
            )
            return if (cloudy) {
                LifeIndex(LifeIndexKind.SUNSCREEN, "紫外线较弱", "云层较厚，紫外线较弱，长时间户外活动仍建议做好基础防晒。")
            } else {
                LifeIndex(LifeIndexKind.SUNSCREEN, "宜涂防晒", "外出建议涂抹防晒霜，并适当遮阳。")
            }
        }
        return when {
            uv < 3.0 -> LifeIndex(LifeIndexKind.SUNSCREEN, "无需特别防晒", "紫外线强度低，户外活动无需特别防护。")
            uv < 6.0 -> LifeIndex(LifeIndexKind.SUNSCREEN, "宜涂防晒", "紫外线中等，外出建议涂抹 SPF15+ 防晒霜，佩戴遮阳帽。")
            uv < 8.0 -> LifeIndex(LifeIndexKind.SUNSCREEN, "注意防晒", "紫外线较强，建议涂抹 SPF30+ 防晒霜，避免正午长时间暴晒。")
            else -> LifeIndex(LifeIndexKind.SUNSCREEN, "加强防晒", "紫外线很强，外出请涂抹 SPF50+ 防晒霜，尽量避开 10-16 时阳光直射。")
        }
    }

    private fun cold(
        temp: Double,
        dayRange: Double,
        yesterdayRange: Double,
        precipProb: Int,
        wind: Double,
        isRainy: Boolean,
    ): LifeIndex {
        val highRisk = temp < 5.0 || dayRange >= 10.0 || abs(dayRange - yesterdayRange) >= 8.0 ||
            (isRainy && wind >= 20.0) || (precipProb >= 60 && temp < 12.0)
        return if (highRisk) {
            LifeIndex(
                LifeIndexKind.COLD,
                "易发感冒",
                "昼夜温差或降温幅度较大，体弱人群注意及时增减衣物，避免着凉。",
            )
        } else {
            LifeIndex(LifeIndexKind.COLD, "少发感冒", "天气条件较稳定，感冒发生几率较低，注意室内通风。")
        }
    }

    private fun carWash(precipProb: Int, isRainy: Boolean, wind: Double, icon: WeatherIcon): LifeIndex = when {
        isRainy || precipProb >= 50 -> LifeIndex(
            LifeIndexKind.CAR_WASH,
            if (isRainy) "不宜洗车" else "较不宜洗车",
            if (isRainy) "路面有降水，洗车后车辆易再次沾染泥水。" else "未来降水概率较高，洗车后可能被雨水弄脏。",
        )
        wind >= 29.0 || icon == WeatherIcon.SNOW || icon == WeatherIcon.SLEET -> LifeIndex(
            LifeIndexKind.CAR_WASH,
            "较不宜洗车",
            "风力较大或有雨雪天气，洗车后车辆容易蒙尘。",
        )
        else -> LifeIndex(LifeIndexKind.CAR_WASH, "适宜洗车", "天气较好，适合擦洗汽车，保持车身洁净。")
    }

    private fun sport(isRainy: Boolean, isThunder: Boolean, wind: Double, aqi: AqiInfo?, temp: Double): LifeIndex = when {
        isThunder -> LifeIndex(LifeIndexKind.SPORT, "不宜运动", "有雷阵雨，请避免户外运动，注意安全。")
        isRainy || wind >= 39.0 || temp >= 35.0 || temp <= -10.0 -> LifeIndex(
            LifeIndexKind.SPORT,
            "不宜运动",
            "天气条件不佳，建议改为室内运动，注意控制强度。",
        )
        aqi != null && aqi.aqi > 150 -> LifeIndex(
            LifeIndexKind.SPORT,
            "不宜运动",
            "空气质量较差（${aqi.levelName}），建议减少户外活动，改为室内锻炼。",
        )
        aqi != null && aqi.aqi > 100 -> LifeIndex(
            LifeIndexKind.SPORT,
            "较不宜运动",
            "空气质量一般（${aqi.levelName}），敏感人群减少户外运动，一般人群适量控制强度。",
        )
        wind >= 29.0 -> LifeIndex(LifeIndexKind.SPORT, "较不宜运动", "风力较大，户外运动请做好防风准备，注意高空坠物。")
        else -> LifeIndex(LifeIndexKind.SPORT, "适宜运动", "天气条件较好，适合进行户外运动，注意及时补水。")
    }

    private fun fishing(isRainy: Boolean, isThunder: Boolean, wind: Double, temp: Double, precipProb: Int): LifeIndex = when {
        isThunder || wind >= 29.0 -> LifeIndex(LifeIndexKind.FISHING, "不宜钓鱼", "有雷电或风力较大，水面危险，不建议外出垂钓。")
        isRainy && precipProb >= 60 -> LifeIndex(LifeIndexKind.FISHING, "较不宜钓鱼", "降水概率较高，岸边湿滑，垂钓请注意防雨防滑。")
        temp <= 2.0 -> LifeIndex(LifeIndexKind.FISHING, "较不宜钓鱼", "气温较低，鱼儿活性下降，垂钓效果一般，注意防寒。")
        else -> LifeIndex(LifeIndexKind.FISHING, "适宜钓鱼", "天气条件对垂钓较有利，可选择清晨或傍晚出行。")
    }

    private fun allergy(humidity: Int, wind: Double, isRainy: Boolean, icon: WeatherIcon): LifeIndex = when {
        isRainy || icon == WeatherIcon.SNOW || icon == WeatherIcon.SLEET || humidity >= 75 -> LifeIndex(
            LifeIndexKind.ALLERGY,
            "不易过敏",
            "空气湿润或降水会减少花粉等过敏原，过敏发生几率较低。",
        )
        humidity <= 35 && wind >= 15.0 -> LifeIndex(
            LifeIndexKind.ALLERGY,
            "易发过敏",
            "空气干燥且风力较大，花粉、灰尘易扩散，过敏人群外出建议佩戴口罩。",
        )
        humidity <= 40 -> LifeIndex(
            LifeIndexKind.ALLERGY,
            "较易发过敏",
            "空气较干燥，敏感人群注意保湿，减少长时间户外停留。",
        )
        else -> LifeIndex(LifeIndexKind.ALLERGY, "少发过敏", "湿度适中，过敏原不易扩散，过敏发生几率较低。")
    }
}

package com.zenkit.weather.domain.city

import com.zenkit.weather.domain.model.City
import com.zenkit.weather.domain.text.DefaultWeatherTexts
import com.zenkit.weather.domain.text.WeatherTextKey
import com.zenkit.weather.domain.text.WeatherTexts

/**
 * 把定位结果转换为「当前位置」城市条目：
 * 名称按当前语言显示为「当前位置」，省份显示「靠近 XX」（最近的内置 / 自定义城市名），
 * 找不到最近城市时省份留空。
 */
object CurrentLocationCity {
    const val ID = "current_location"

    fun create(
        latitude: Double,
        longitude: Double,
        nearest: City?,
        texts: WeatherTexts = DefaultWeatherTexts,
    ): City = City(
        id = ID,
        name = texts.text(WeatherTextKey.CURRENT_LOCATION_NAME),
        province = nearest?.let { texts.text(WeatherTextKey.CURRENT_LOCATION_NEAR_PATTERN, it.name) } ?: "",
        pinyin = "",
        initials = "",
        latitude = latitude,
        longitude = longitude,
    )
}

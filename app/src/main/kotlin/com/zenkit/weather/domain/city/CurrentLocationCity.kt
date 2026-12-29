package com.zenkit.weather.domain.city

import com.zenkit.weather.domain.model.City

/**
 * 把定位结果转换为「当前位置」城市条目：
 * 名称固定为「当前位置」，省份显示「靠近 XX」（最近的内置 / 自定义城市名），
 * 找不到最近城市时省份留空。
 */
object CurrentLocationCity {
    const val ID = "current_location"

    fun create(latitude: Double, longitude: Double, nearest: City?): City = City(
        id = ID,
        name = "当前位置",
        province = nearest?.let { "靠近${it.name}" } ?: "",
        pinyin = "",
        initials = "",
        latitude = latitude,
        longitude = longitude,
    )
}

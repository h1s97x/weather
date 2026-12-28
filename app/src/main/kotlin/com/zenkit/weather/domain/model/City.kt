package com.zenkit.weather.domain.model

/**
 * 内置城市条目：包含名称、所属省级行政区、拼音（检索用）与经纬度（请求天气用）。
 */
data class City(
    val id: String,
    val name: String,
    val province: String,
    val pinyin: String,
    val initials: String,
    val latitude: Double,
    val longitude: Double,
)

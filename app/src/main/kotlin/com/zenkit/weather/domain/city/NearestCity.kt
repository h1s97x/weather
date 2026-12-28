package com.zenkit.weather.domain.city

import com.zenkit.weather.domain.model.City
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 根据经纬度找最近的内置城市（定位城市展示「靠近 XX」用）。
 */
object NearestCity {

    fun find(latitude: Double, longitude: Double, cities: List<City> = CityCatalog.cities): City? =
        cities.minByOrNull { haversineKm(latitude, longitude, it.latitude, it.longitude) }

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * earthRadiusKm * asin(sqrt(a.coerceIn(0.0, 1.0)))
    }
}

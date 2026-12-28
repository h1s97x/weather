package com.zenkit.weather.data.local

import com.zenkit.weather.data.WeatherCacheStore
import com.zenkit.weather.domain.model.WeatherSnapshot
import kotlinx.coroutines.CancellationException

/**
 * Room 实现的天气缓存：每个城市保存最近一次快照。
 */
class RoomWeatherCacheStore(
    private val dao: WeatherCacheDao,
) : WeatherCacheStore {

    override suspend fun read(cityId: String): WeatherSnapshot? {
        val entity = dao.find(cityId) ?: return null
        return try {
            WeatherSnapshotJson.decode(entity.payloadJson)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // 缓存损坏时视同无缓存，下次刷新会覆盖
            null
        }
    }

    override suspend fun write(cityId: String, snapshot: WeatherSnapshot) {
        dao.upsert(
            WeatherCacheEntity(
                cityId = cityId,
                fetchedAtMillis = snapshot.fetchedAtMillis,
                payloadJson = WeatherSnapshotJson.encode(snapshot),
            ),
        )
    }

    override suspend fun remove(cityId: String) {
        dao.delete(cityId)
    }
}

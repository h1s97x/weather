package com.zenkit.weather.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert

/**
 * 天气缓存表：按城市保存最近一次成功的天气快照（payloadJson 为 WeatherSnapshot 的 JSON 序列化）。
 */
@Entity(tableName = "weather_cache")
data class WeatherCacheEntity(
    @PrimaryKey val cityId: String,
    val fetchedAtMillis: Long,
    val payloadJson: String,
)

@Dao
interface WeatherCacheDao {
    @Query("SELECT * FROM weather_cache WHERE cityId = :cityId LIMIT 1")
    suspend fun find(cityId: String): WeatherCacheEntity?

    @Upsert
    suspend fun upsert(entity: WeatherCacheEntity)

    @Query("DELETE FROM weather_cache WHERE cityId = :cityId")
    suspend fun delete(cityId: String)

    @Query("DELETE FROM weather_cache")
    suspend fun clear()
}

@Database(entities = [WeatherCacheEntity::class], version = 1, exportSchema = false)
abstract class WeatherDatabase : RoomDatabase() {
    abstract fun weatherCacheDao(): WeatherCacheDao
}

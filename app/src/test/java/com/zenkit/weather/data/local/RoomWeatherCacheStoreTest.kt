package com.zenkit.weather.data.local

import com.zenkit.weather.TestFixtures
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class RoomWeatherCacheStoreTest {

    private class FakeWeatherCacheDao : WeatherCacheDao {
        val rows = LinkedHashMap<String, WeatherCacheEntity>()
        var findFailure: Throwable? = null

        override suspend fun find(cityId: String): WeatherCacheEntity? {
            findFailure?.let { throw it }
            return rows[cityId]
        }

        override suspend fun upsert(entity: WeatherCacheEntity) {
            rows[entity.cityId] = entity
        }

        override suspend fun delete(cityId: String) {
            rows.remove(cityId)
        }

        override suspend fun clear() {
            rows.clear()
        }
    }

    @Test
    fun `read returns null when no cache exists for the city`() {
        runBlocking {
            val store = RoomWeatherCacheStore(FakeWeatherCacheDao())
            assertNull(store.read("beijing"))
        }
    }

    @Test
    fun `write then read round trips snapshot and stores fetched time`() {
        runBlocking {
            val dao = FakeWeatherCacheDao()
            val store = RoomWeatherCacheStore(dao)
            val snapshot = TestFixtures.sampleSnapshot(fetchedAtMillis = 4321L)

            store.write("beijing", snapshot)

            val entity = assertNotNull(dao.rows["beijing"])
            assertEquals(4321L, entity.fetchedAtMillis)
            assertEquals(snapshot, store.read("beijing"))
        }
    }

    @Test
    fun `writing same city overwrites previous snapshot`() {
        runBlocking {
            val dao = FakeWeatherCacheDao()
            val store = RoomWeatherCacheStore(dao)
            val first = TestFixtures.sampleSnapshot(fetchedAtMillis = 100L)
            val second = TestFixtures.sampleSnapshot(fetchedAtMillis = 200L).let {
                it.copy(current = it.current.copy(temperatureC = 18.5))
            }

            store.write("beijing", first)
            store.write("beijing", second)

            assertEquals(1, dao.rows.size)
            assertEquals(second, store.read("beijing"))
            assertEquals(200L, dao.rows.getValue("beijing").fetchedAtMillis)
        }
    }

    @Test
    fun `remove deletes only the requested city cache`() {
        runBlocking {
            val store = RoomWeatherCacheStore(FakeWeatherCacheDao())
            val snapshot = TestFixtures.sampleSnapshot()
            store.write("beijing", snapshot)
            store.write("shanghai", snapshot)

            store.remove("beijing")

            assertNull(store.read("beijing"))
            assertEquals(snapshot, store.read("shanghai"))
        }
    }

    @Test
    fun `corrupted or null payload is treated as missing cache`() {
        runBlocking {
            val dao = FakeWeatherCacheDao()
            val store = RoomWeatherCacheStore(dao)

            dao.rows["beijing"] = WeatherCacheEntity("beijing", 1L, "{not-json")
            dao.rows["shanghai"] = WeatherCacheEntity("shanghai", 1L, "null")
            dao.rows["guangzhou"] = WeatherCacheEntity("guangzhou", 1L, "{}")

            assertNull(store.read("beijing"))
            assertNull(store.read("shanghai"))
            assertNull(store.read("guangzhou"))
        }
    }

    @Test
    fun `dao failures and cancellation are not swallowed`() {
        runBlocking {
            val dao = FakeWeatherCacheDao()
            val store = RoomWeatherCacheStore(dao)

            dao.findFailure = IllegalStateException("db closed")
            assertFailsWith<IllegalStateException> { store.read("beijing") }

            dao.findFailure = CancellationException("cancelled")
            assertFailsWith<CancellationException> { store.read("beijing") }
        }
    }
}

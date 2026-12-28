package com.zenkit.weather.data

import com.zenkit.weather.TestFixtures
import com.zenkit.weather.data.remote.WeatherApi
import com.zenkit.weather.domain.city.CityCatalog
import com.zenkit.weather.domain.model.WeatherSnapshot
import kotlinx.coroutines.runBlocking
import java.io.IOException
import java.net.UnknownHostException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OpenMeteoWeatherRepositoryTest {

    private class FakeApi : WeatherApi {
        var calls = 0
        var response: () -> WeatherSnapshot = { error("response not configured") }
        override suspend fun fetchForecast(latitude: Double, longitude: Double, forecastDays: Int): WeatherSnapshot {
            calls++
            return response()
        }
    }

    private class InMemoryCache : WeatherCacheStore {
        val items = mutableMapOf<String, WeatherSnapshot>()
        override suspend fun read(cityId: String): WeatherSnapshot? = items[cityId]
        override suspend fun write(cityId: String, snapshot: WeatherSnapshot) {
            items[cityId] = snapshot
        }
        override suspend fun remove(cityId: String) {
            items.remove(cityId)
        }
    }

    private val city = CityCatalog.find("beijing")!!
    private val ttl = OpenMeteoWeatherRepository.DEFAULT_CACHE_TTL_MILLIS

    @Test
    fun `fresh cache is returned without network call when not forcing refresh`() = runBlocking {
        val api = FakeApi()
        val cache = InMemoryCache().apply { items[city.id] = TestFixtures.sampleSnapshot(fetchedAtMillis = 1_000L) }
        val repository = OpenMeteoWeatherRepository(api, cache, clock = { 1_000L + 60_000L })

        val result = repository.getWeather(city, forceRefresh = false)

        val success = assertIs<WeatherResult.Success>(result)
        assertTrue(success.fromCache)
        assertEquals(false, success.stale)
        assertNull(success.message)
        assertEquals(0, api.calls)
    }

    @Test
    fun `expired cache triggers network call and overwrites cache`() = runBlocking {
        val api = FakeApi().apply { response = { TestFixtures.sampleSnapshot(fetchedAtMillis = 9_000L) } }
        val cache = InMemoryCache().apply { items[city.id] = TestFixtures.sampleSnapshot(fetchedAtMillis = 1_000L) }
        val repository = OpenMeteoWeatherRepository(api, cache, clock = { 1_000L + ttl + 1 })

        val result = repository.getWeather(city, forceRefresh = false)

        val success = assertIs<WeatherResult.Success>(result)
        assertEquals(false, success.fromCache)
        assertEquals(1, api.calls)
        assertEquals(9_000L, cache.items[city.id]?.fetchedAtMillis)
    }

    @Test
    fun `force refresh always calls network even with fresh cache`() = runBlocking {
        val api = FakeApi().apply { response = { TestFixtures.sampleSnapshot(fetchedAtMillis = 5_000L) } }
        val cache = InMemoryCache().apply { items[city.id] = TestFixtures.sampleSnapshot(fetchedAtMillis = 1_000L) }
        val repository = OpenMeteoWeatherRepository(api, cache, clock = { 1_001L })

        val result = repository.getWeather(city, forceRefresh = true)

        val success = assertIs<WeatherResult.Success>(result)
        assertEquals(false, success.fromCache)
        assertEquals(1, api.calls)
        assertEquals(5_000L, cache.items[city.id]?.fetchedAtMillis)
    }

    @Test
    fun `network failure falls back to stale cache with friendly message`() = runBlocking {
        val api = FakeApi().apply { response = { throw UnknownHostException("api.open-meteo.com") } }
        val cache = InMemoryCache().apply { items[city.id] = TestFixtures.sampleSnapshot(fetchedAtMillis = 1_000L) }
        val repository = OpenMeteoWeatherRepository(api, cache, clock = { 100_000L })

        val result = repository.getWeather(city, forceRefresh = true)

        val success = assertIs<WeatherResult.Success>(result)
        assertTrue(success.fromCache)
        assertTrue(success.stale)
        assertTrue(success.message!!.contains("网络连接失败"))
        assertEquals(1_000L, success.snapshot.fetchedAtMillis)
    }

    @Test
    fun `network failure without cache returns failure with friendly message`() = runBlocking {
        val api = FakeApi().apply { response = { throw IOException("boom") } }
        val repository = OpenMeteoWeatherRepository(api, InMemoryCache(), clock = { 100_000L })

        val result = repository.getWeather(city, forceRefresh = false)

        val failure = assertIs<WeatherResult.Failure>(result)
        assertTrue(failure.message.contains("网络请求失败"))
    }

    @Test
    fun `cache write failure does not break successful refresh`() = runBlocking {
        val api = FakeApi().apply { response = { TestFixtures.sampleSnapshot(fetchedAtMillis = 2_000L) } }
        val brokenCache = object : WeatherCacheStore {
            override suspend fun read(cityId: String): WeatherSnapshot? = null
            override suspend fun write(cityId: String, snapshot: WeatherSnapshot) = throw IOException("disk full")
            override suspend fun remove(cityId: String) = Unit
        }
        val repository = OpenMeteoWeatherRepository(api, brokenCache, clock = { 2_000L })

        val result = repository.getWeather(city, forceRefresh = false)

        val success = assertIs<WeatherResult.Success>(result)
        assertEquals(false, success.fromCache)
        assertEquals(2_000L, success.snapshot.fetchedAtMillis)
    }

    @Test
    fun `removeCached evicts city snapshot`() = runBlocking {
        val cache = InMemoryCache().apply { items[city.id] = TestFixtures.sampleSnapshot() }
        val repository = OpenMeteoWeatherRepository(FakeApi(), cache)

        repository.removeCached(city.id)

        assertNull(cache.items[city.id])
    }
}

package com.zenkit.weather.data.background

import com.zenkit.weather.TestFixtures
import com.zenkit.weather.data.WeatherRepository
import com.zenkit.weather.data.WeatherResult
import com.zenkit.weather.domain.city.CitySelection
import com.zenkit.weather.domain.city.CityStoreState
import com.zenkit.weather.domain.model.City
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

class WeatherBackgroundRefreshTest {

    private class FakeRepository : WeatherRepository {
        val requests = mutableListOf<Pair<City, Boolean>>()
        var result: (City) -> WeatherResult = { error("result not configured") }
        override suspend fun getWeather(city: City, forceRefresh: Boolean): WeatherResult {
            requests += city to forceRefresh
            return result(city)
        }

        override suspend fun removeCached(cityId: String) = Unit
    }

    private val beijing = CityStoreState(
        selection = CitySelection(listOf("beijing", "shanghai"), "beijing"),
        customCities = emptyList(),
    )

    @Test
    fun `refreshes selected city with forced network refresh`() = runBlocking {
        val repository = FakeRepository().apply {
            result = { WeatherResult.Success(TestFixtures.sampleSnapshot(), fromCache = false) }
        }
        val refresh = WeatherBackgroundRefresh(repository) { beijing }

        val outcome = refresh.refreshSelectedCity()

        assertEquals(BackgroundRefreshResult.Refreshed("beijing"), outcome)
        assertEquals(1, repository.requests.size)
        assertEquals("beijing", repository.requests.single().first.id)
        assertTrue(repository.requests.single().second)
    }

    @Test
    fun `stale fallback is reported as stale rather than refreshed`() = runBlocking {
        val repository = FakeRepository().apply {
            result = {
                WeatherResult.Success(
                    TestFixtures.sampleSnapshot(),
                    fromCache = true,
                    stale = true,
                    message = "网络连接失败",
                )
            }
        }
        val refresh = WeatherBackgroundRefresh(repository) { beijing }

        val outcome = refresh.refreshSelectedCity()

        assertEquals(BackgroundRefreshResult.Stale("beijing", "网络连接失败"), outcome)
    }

    @Test
    fun `failure result is reported with its message`() = runBlocking {
        val repository = FakeRepository().apply { result = { WeatherResult.Failure("天气服务暂时不可用") } }
        val refresh = WeatherBackgroundRefresh(repository) { beijing }

        val outcome = refresh.refreshSelectedCity()

        assertEquals(BackgroundRefreshResult.Failed("天气服务暂时不可用"), outcome)
    }

    @Test
    fun `unexpected exception is caught and reported as failure`() = runBlocking {
        val repository = FakeRepository().apply { result = { throw IOException("boom") } }
        val refresh = WeatherBackgroundRefresh(repository) { beijing }

        val outcome = refresh.refreshSelectedCity()

        assertEquals(BackgroundRefreshResult.Failed("boom"), outcome)
    }

    @Test
    fun `state read failure is reported as failure without repository call`() = runBlocking {
        val repository = FakeRepository()
        val refresh = WeatherBackgroundRefresh(repository) { throw IllegalStateException("prefs broken") }

        val outcome = refresh.refreshSelectedCity()

        assertEquals(BackgroundRefreshResult.Failed("prefs broken"), outcome)
        assertTrue(repository.requests.isEmpty())
    }

    @Test
    fun `no selected city skips the network refresh`() = runBlocking {
        val repository = FakeRepository()
        val empty = CityStoreState(
            selection = CitySelection(emptyList(), ""),
            customCities = emptyList(),
        )
        val refresh = WeatherBackgroundRefresh(repository) { empty }

        val outcome = refresh.refreshSelectedCity()

        assertIs<BackgroundRefreshResult.NoCity>(outcome)
        assertTrue(repository.requests.isEmpty())
    }

    @Test
    fun `missing city state skips the network refresh`() = runBlocking {
        val repository = FakeRepository()
        val refresh = WeatherBackgroundRefresh(repository) { null }

        val outcome = refresh.refreshSelectedCity()

        assertIs<BackgroundRefreshResult.NoCity>(outcome)
        assertTrue(repository.requests.isEmpty())
    }

    @Test
    fun `cancellation is propagated instead of being swallowed`() {
        runBlocking {
            val repository = FakeRepository().apply { result = { throw CancellationException("cancelled") } }
            val refresh = WeatherBackgroundRefresh(repository) { beijing }

            assertFailsWith<CancellationException> { refresh.refreshSelectedCity() }
        }
    }
}

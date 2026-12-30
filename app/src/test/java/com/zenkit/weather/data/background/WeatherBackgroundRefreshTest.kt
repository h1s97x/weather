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

    private val threeCities = CityStoreState(
        selection = CitySelection(listOf("beijing", "shanghai", "guangzhou"), "shanghai"),
        customCities = emptyList(),
    )

    @Test
    fun `refresh saved cities refreshes every saved city in order with forced refresh`() = runBlocking {
        val repository = FakeRepository().apply {
            result = { WeatherResult.Success(TestFixtures.sampleSnapshot(), fromCache = false) }
        }
        val refresh = WeatherBackgroundRefresh(repository) { threeCities }

        val completed = assertIs<SavedCitiesRefreshResult.Completed>(refresh.refreshSavedCities())

        assertEquals(3, completed.cityCount)
        assertEquals(3, completed.refreshedCount)
        assertEquals(0, completed.staleCount)
        assertEquals(0, completed.failedCount)
        assertEquals(
            listOf(
                CityRefreshOutcome("beijing", CityRefreshStatus.REFRESHED),
                CityRefreshOutcome("shanghai", CityRefreshStatus.REFRESHED),
                CityRefreshOutcome("guangzhou", CityRefreshStatus.REFRESHED),
            ),
            completed.outcomes,
        )
        assertEquals(listOf("beijing", "shanghai", "guangzhou"), repository.requests.map { it.first.id })
        assertTrue(repository.requests.all { it.second })
    }

    @Test
    fun `refresh saved cities continues after failures and records mixed outcomes`() = runBlocking {
        val repository = FakeRepository().apply {
            result = { city ->
                when (city.id) {
                    "beijing" -> WeatherResult.Success(TestFixtures.sampleSnapshot(), fromCache = false)
                    "shanghai" -> WeatherResult.Success(
                        TestFixtures.sampleSnapshot(),
                        fromCache = true,
                        stale = true,
                        message = "网络连接失败",
                    )
                    else -> WeatherResult.Failure("天气服务暂时不可用")
                }
            }
        }
        val refresh = WeatherBackgroundRefresh(repository) { threeCities }

        val completed = assertIs<SavedCitiesRefreshResult.Completed>(refresh.refreshSavedCities())

        assertEquals(
            listOf(
                CityRefreshOutcome("beijing", CityRefreshStatus.REFRESHED),
                CityRefreshOutcome("shanghai", CityRefreshStatus.STALE, "网络连接失败"),
                CityRefreshOutcome("guangzhou", CityRefreshStatus.FAILED, "天气服务暂时不可用"),
            ),
            completed.outcomes,
        )
        assertEquals(1, completed.refreshedCount)
        assertEquals(1, completed.staleCount)
        assertEquals(1, completed.failedCount)
        assertEquals(listOf("beijing", "shanghai", "guangzhou"), repository.requests.map { it.first.id })
    }

    @Test
    fun `refresh saved cities catches unexpected exception per city and keeps going`() = runBlocking {
        val repository = FakeRepository().apply {
            result = { city ->
                if (city.id == "beijing") throw IOException("boom")
                WeatherResult.Success(TestFixtures.sampleSnapshot(), fromCache = false)
            }
        }
        val refresh = WeatherBackgroundRefresh(repository) { threeCities }

        val completed = assertIs<SavedCitiesRefreshResult.Completed>(refresh.refreshSavedCities())

        assertEquals(2, completed.refreshedCount)
        assertEquals(1, completed.failedCount)
        assertEquals(CityRefreshOutcome("beijing", CityRefreshStatus.FAILED, "boom"), completed.outcomes.first())
        assertEquals(listOf("beijing", "shanghai", "guangzhou"), repository.requests.map { it.first.id })
    }

    @Test
    fun `refresh saved cities deduplicates repeated ids`() = runBlocking {
        val repository = FakeRepository().apply {
            result = { WeatherResult.Success(TestFixtures.sampleSnapshot(), fromCache = false) }
        }
        val duplicated = CityStoreState(
            selection = CitySelection(listOf("beijing", "beijing", "shanghai"), "beijing"),
            customCities = emptyList(),
        )
        val refresh = WeatherBackgroundRefresh(repository) { duplicated }

        val completed = assertIs<SavedCitiesRefreshResult.Completed>(refresh.refreshSavedCities())

        assertEquals(listOf("beijing", "shanghai"), completed.outcomes.map { it.cityId })
        assertEquals(listOf("beijing", "shanghai"), repository.requests.map { it.first.id })
    }

    @Test
    fun `refresh saved cities falls back to selected city when saved list is empty`() = runBlocking {
        val repository = FakeRepository().apply {
            result = { WeatherResult.Success(TestFixtures.sampleSnapshot(), fromCache = false) }
        }
        val selectedOnly = CityStoreState(
            selection = CitySelection(emptyList(), "beijing"),
            customCities = emptyList(),
        )
        val refresh = WeatherBackgroundRefresh(repository) { selectedOnly }

        val completed = assertIs<SavedCitiesRefreshResult.Completed>(refresh.refreshSavedCities())

        assertEquals(listOf(CityRefreshOutcome("beijing", CityRefreshStatus.REFRESHED)), completed.outcomes)
        assertEquals(listOf("beijing"), repository.requests.map { it.first.id })
    }

    @Test
    fun `refresh saved cities skips network when no city is saved`() = runBlocking {
        val repository = FakeRepository()
        val empty = CityStoreState(
            selection = CitySelection(emptyList(), ""),
            customCities = emptyList(),
        )
        val refresh = WeatherBackgroundRefresh(repository) { empty }

        assertIs<SavedCitiesRefreshResult.NoCity>(refresh.refreshSavedCities())
        assertTrue(repository.requests.isEmpty())
    }

    @Test
    fun `refresh saved cities handles missing state and state read failure`() = runBlocking {
        val repository = FakeRepository()

        assertIs<SavedCitiesRefreshResult.NoCity>(
            WeatherBackgroundRefresh(repository) { null }.refreshSavedCities(),
        )
        val broken = WeatherBackgroundRefresh(repository) { throw IllegalStateException("prefs broken") }
        assertEquals(SavedCitiesRefreshResult.Failed("prefs broken"), broken.refreshSavedCities())
        assertTrue(repository.requests.isEmpty())
    }

    @Test
    fun `refresh saved cities stops requesting remaining cities when cancelled`() {
        runBlocking {
            val repository = FakeRepository().apply {
                result = { throw CancellationException("cancelled") }
            }
            val refresh = WeatherBackgroundRefresh(repository) { threeCities }

            assertFailsWith<CancellationException> { refresh.refreshSavedCities() }
            assertEquals(listOf("beijing"), repository.requests.map { it.first.id })
        }
    }
}

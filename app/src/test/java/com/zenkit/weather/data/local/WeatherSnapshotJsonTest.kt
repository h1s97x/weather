package com.zenkit.weather.data.local

import com.zenkit.weather.TestFixtures
import com.zenkit.weather.data.WeatherDataException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class WeatherSnapshotJsonTest {

    @Test
    fun `round trip preserves every field including nulls`() {
        val original = TestFixtures.sampleSnapshot(fetchedAtMillis = 987654321L)

        val decoded = WeatherSnapshotJson.decode(WeatherSnapshotJson.encode(original))

        assertEquals(original, decoded)
        assertNull(decoded.hourly[1].precipitationProbability)
        assertNull(decoded.daily[1].uvIndexMax)
    }

    @Test
    fun `round trip keeps negative temperatures and empty lists`() {
        val original = TestFixtures.sampleSnapshot().copy(hourly = emptyList(), daily = emptyList())

        val decoded = WeatherSnapshotJson.decode(WeatherSnapshotJson.encode(original))

        assertEquals(original, decoded)
    }

    @Test
    fun `invalid json throws weather data exception`() {
        assertFailsWith<WeatherDataException> { WeatherSnapshotJson.decode("not-json") }
        assertFailsWith<WeatherDataException> { WeatherSnapshotJson.decode("{}") }
    }
}

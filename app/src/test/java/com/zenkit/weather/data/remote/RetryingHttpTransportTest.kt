package com.zenkit.weather.data.remote

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

class RetryingHttpTransportTest {

    private class FakeTransport : HttpTransport {
        var calls = 0
        val outcomes = ArrayDeque<() -> String>()
        override suspend fun get(url: String): String {
            calls++
            return outcomes.removeFirst().invoke()
        }
    }

    private fun transport(
        delegate: HttpTransport,
        maxAttempts: Int = 3,
        initialDelayMillis: Long = 500L,
        multiplier: Double = 2.0,
        maxDelayMillis: Long = 10_000L,
        sleeps: MutableList<Long> = mutableListOf(),
    ) = RetryingHttpTransport(
        delegate = delegate,
        maxAttempts = maxAttempts,
        initialDelayMillis = initialDelayMillis,
        multiplier = multiplier,
        maxDelayMillis = maxDelayMillis,
        sleep = { sleeps += it },
    )

    @Test
    fun `success on first attempt does not sleep`() = runBlocking {
        val fake = FakeTransport().apply { outcomes += { """{"ok":true}""" } }
        val sleeps = mutableListOf<Long>()
        val result = transport(fake, sleeps = sleeps).get("https://example.test/a")

        assertEquals("""{"ok":true}""", result)
        assertEquals(1, fake.calls)
        assertTrue(sleeps.isEmpty())
    }

    @Test
    fun `server error is retried with exponential backoff until success`() = runBlocking {
        val fake = FakeTransport().apply {
            outcomes += { throw HttpStatusException(503, "busy") }
            outcomes += { throw HttpStatusException(500, "oops") }
            outcomes += { "ok" }
        }
        val sleeps = mutableListOf<Long>()
        val result = transport(fake, sleeps = sleeps).get("https://example.test/a")

        assertEquals("ok", result)
        assertEquals(3, fake.calls)
        assertEquals(listOf(500L, 1_000L), sleeps)
    }

    @Test
    fun `rate limit response 429 honors Retry-After header`() = runBlocking {
        val fake = FakeTransport().apply {
            outcomes += { throw HttpStatusException(429, "slow down", retryAfterSeconds = 2) }
            outcomes += { "ok" }
        }
        val sleeps = mutableListOf<Long>()
        val result = transport(fake, sleeps = sleeps).get("https://example.test/a")

        assertEquals("ok", result)
        assertEquals(2, fake.calls)
        assertEquals(listOf(2_000L), sleeps)
    }

    @Test
    fun `Retry-After is capped by max delay`() = runBlocking {
        val fake = FakeTransport().apply {
            outcomes += { throw HttpStatusException(429, retryAfterSeconds = 120) }
            outcomes += { "ok" }
        }
        val sleeps = mutableListOf<Long>()
        transport(fake, maxDelayMillis = 3_000L, sleeps = sleeps).get("https://example.test/a")

        assertEquals(listOf(3_000L), sleeps)
    }

    @Test
    fun `huge Retry-After is capped without overflowing`() = runBlocking {
        val fake = FakeTransport().apply {
            outcomes += { throw HttpStatusException(429, retryAfterSeconds = Long.MAX_VALUE) }
            outcomes += { "ok" }
        }
        val sleeps = mutableListOf<Long>()
        val result = transport(fake, maxDelayMillis = 10_000L, sleeps = sleeps).get("https://example.test/a")

        assertEquals("ok", result)
        assertEquals(listOf(10_000L), sleeps)
    }

    @Test
    fun `zero or negative Retry-After sleeps nothing`() = runBlocking {
        val fake = FakeTransport().apply {
            outcomes += { throw HttpStatusException(429, retryAfterSeconds = 0L) }
            outcomes += { throw HttpStatusException(429, retryAfterSeconds = -5L) }
            outcomes += { "ok" }
        }
        val sleeps = mutableListOf<Long>()
        val result = transport(fake, sleeps = sleeps).get("https://example.test/a")

        assertEquals("ok", result)
        assertEquals(3, fake.calls)
        assertEquals(listOf(0L, 0L), sleeps)
    }

    @Test
    fun `Retry-After smaller than max delay is used verbatim even below one second cap`() = runBlocking {
        val fake = FakeTransport().apply {
            outcomes += { throw HttpStatusException(429, retryAfterSeconds = 5L) }
            outcomes += { "ok" }
        }
        val sleeps = mutableListOf<Long>()
        transport(fake, maxDelayMillis = 5_500L, sleeps = sleeps).get("https://example.test/a")

        assertEquals(listOf(5_000L), sleeps)
    }

    @Test
    fun `backoff is capped by max delay`() = runBlocking {
        val fake = FakeTransport().apply {
            repeat(4) { outcomes += { throw HttpStatusException(502) } }
        }
        val sleeps = mutableListOf<Long>()
        val error = assertFailsWith<HttpStatusException> {
            transport(fake, maxAttempts = 4, initialDelayMillis = 1_000L, multiplier = 3.0, maxDelayMillis = 5_000L, sleeps = sleeps)
                .get("https://example.test/a")
        }

        assertEquals(502, error.statusCode)
        assertEquals(4, fake.calls)
        assertEquals(listOf(1_000L, 3_000L, 5_000L), sleeps)
    }

    @Test
    fun `client errors other than 429 are not retried`() = runBlocking {
        for (code in listOf(400, 403, 404)) {
            val fake = FakeTransport().apply { outcomes += { throw HttpStatusException(code, "bad request") } }
            val sleeps = mutableListOf<Long>()
            val error = assertFailsWith<HttpStatusException> {
                transport(fake, sleeps = sleeps).get("https://example.test/a")
            }
            assertEquals(code, error.statusCode)
            assertEquals(1, fake.calls)
            assertTrue(sleeps.isEmpty())
        }
    }

    @Test
    fun `io exceptions are retried and the last error is rethrown`() = runBlocking {
        val fake = FakeTransport().apply {
            outcomes += { throw SocketTimeoutException("timeout") }
            outcomes += { throw UnknownHostException("api.open-meteo.com") }
            outcomes += { throw IOException("connection reset") }
        }
        val sleeps = mutableListOf<Long>()
        val error = assertFailsWith<IOException> {
            transport(fake, sleeps = sleeps).get("https://example.test/a")
        }

        assertEquals("connection reset", error.message)
        assertEquals(3, fake.calls)
        assertEquals(listOf(500L, 1_000L), sleeps)
    }

    @Test
    fun `transient io failure recovers on later attempt`() = runBlocking {
        val fake = FakeTransport().apply {
            outcomes += { throw SocketTimeoutException("timeout") }
            outcomes += { "ok" }
        }
        val sleeps = mutableListOf<Long>()
        val result = transport(fake, sleeps = sleeps).get("https://example.test/a")

        assertEquals("ok", result)
        assertEquals(2, fake.calls)
        assertEquals(listOf(500L), sleeps)
    }

    @Test
    fun `single attempt configuration never retries`() = runBlocking {
        val fake = FakeTransport().apply {
            outcomes += { throw HttpStatusException(503) }
        }
        val sleeps = mutableListOf<Long>()
        assertFailsWith<HttpStatusException> {
            transport(fake, maxAttempts = 1, sleeps = sleeps).get("https://example.test/a")
        }

        assertEquals(1, fake.calls)
        assertTrue(sleeps.isEmpty())
    }

    @Test
    fun `non io exceptions are not retried`() = runBlocking {
        val fake = FakeTransport().apply {
            outcomes += { throw IllegalStateException("bad json") }
        }
        val sleeps = mutableListOf<Long>()
        val error = assertFailsWith<IllegalStateException> {
            transport(fake, sleeps = sleeps).get("https://example.test/a")
        }

        assertEquals("bad json", error.message)
        assertEquals(1, fake.calls)
        assertTrue(sleeps.isEmpty())
    }

    @Test
    fun `cancellation propagates immediately without retry`() = runBlocking {
        val fake = FakeTransport().apply {
            outcomes += { throw CancellationException("cancelled") }
        }
        val sleeps = mutableListOf<Long>()
        val error = assertFailsWith<CancellationException> {
            transport(fake, sleeps = sleeps).get("https://example.test/a")
        }

        assertIs<CancellationException>(error)
        assertEquals(1, fake.calls)
        assertTrue(sleeps.isEmpty())
    }

    @Test
    fun `invalid retry configuration is rejected at construction`() {
        val fake = FakeTransport()
        assertFailsWith<IllegalArgumentException> { RetryingHttpTransport(fake, maxAttempts = 0) }
        assertFailsWith<IllegalArgumentException> { RetryingHttpTransport(fake, initialDelayMillis = -1L) }
        assertFailsWith<IllegalArgumentException> { RetryingHttpTransport(fake, multiplier = 0.5) }
        assertFailsWith<IllegalArgumentException> { RetryingHttpTransport(fake, maxDelayMillis = -1L) }
    }
}

package com.zenkit.weather.data.remote

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import java.io.IOException
import kotlin.math.pow

/**
 * 给 [HttpTransport] 增加限流与瞬时故障的重试退避：
 * - 仅对 HTTP 429（限流）、5xx（服务端临时错误）与 IO 异常（超时 / 连接失败 / DNS 失败）重试；
 * - 其余 4xx（请求本身有误）立即失败，不浪费请求；
 * - 退避间隔按指数增长：initialDelayMillis * multiplier^(第 n-1 次重试)，封顶 maxDelayMillis；
 * - 若服务端返回 Retry-After（秒），优先按它等待，同样封顶 maxDelayMillis；
 * - 取消异常立即向上传播，不参与重试。
 */
class RetryingHttpTransport(
    private val delegate: HttpTransport,
    private val maxAttempts: Int = DEFAULT_MAX_ATTEMPTS,
    private val initialDelayMillis: Long = DEFAULT_INITIAL_DELAY_MILLIS,
    private val multiplier: Double = DEFAULT_MULTIPLIER,
    private val maxDelayMillis: Long = DEFAULT_MAX_DELAY_MILLIS,
    private val sleep: suspend (Long) -> Unit = { delay(it) },
) : HttpTransport {

    init {
        require(maxAttempts >= 1) { "maxAttempts must be >= 1" }
        require(initialDelayMillis >= 0) { "initialDelayMillis must be >= 0" }
        require(multiplier >= 1.0) { "multiplier must be >= 1.0" }
        require(maxDelayMillis >= 0) { "maxDelayMillis must be >= 0" }
    }

    override suspend fun get(url: String): String {
        var attempt = 1
        while (true) {
            try {
                return delegate.get(url)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (attempt >= maxAttempts || !isRetryable(error)) throw error
                sleep(delayMillisFor(attempt, error))
                attempt++
            }
        }
    }

    private fun isRetryable(error: Throwable): Boolean = when (error) {
        is HttpStatusException -> error.statusCode == 429 || error.statusCode in 500..599
        is IOException -> true
        else -> false
    }

    internal fun delayMillisFor(attempt: Int, error: Throwable): Long {
        val retryAfterSeconds = (error as? HttpStatusException)?.retryAfterSeconds
        if (retryAfterSeconds != null) {
            // 先判断是否超过上限再换算毫秒，避免超大 Retry-After 乘 1000 溢出成负数后变成 0 等待
            if (retryAfterSeconds <= 0L) return 0L
            val maxSeconds = maxDelayMillis / 1_000L
            return if (retryAfterSeconds > maxSeconds) maxDelayMillis else retryAfterSeconds * 1_000L
        }
        val exponential = initialDelayMillis.toDouble() * multiplier.pow(attempt - 1)
        return exponential.coerceAtMost(maxDelayMillis.toDouble()).toLong()
    }

    companion object {
        const val DEFAULT_MAX_ATTEMPTS = 3
        const val DEFAULT_INITIAL_DELAY_MILLIS = 500L
        const val DEFAULT_MULTIPLIER = 2.0
        const val DEFAULT_MAX_DELAY_MILLIS = 10_000L
    }
}

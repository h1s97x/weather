package com.zenkit.weather.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * 极简 HTTP 传输抽象：便于在单元测试中注入假实现，运行时默认走 HttpURLConnection（零额外依赖）。
 */
interface HttpTransport {
    suspend fun get(url: String): String
}

class HttpStatusException(
    val statusCode: Int,
    body: String? = null,
    /** 服务端通过 Retry-After 响应头给出的建议等待秒数（仅解析纯数字形式）。 */
    val retryAfterSeconds: Long? = null,
) : IOException("HTTP $statusCode")

class UrlConnectionHttpTransport(
    private val connectTimeoutMs: Int = 10_000,
    private val readTimeoutMs: Int = 15_000,
    private val userAgent: String = "ZenKitWeather/0.1 (Android)",
) : HttpTransport {

    override suspend fun get(url: String): String = withContext(Dispatchers.IO) {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", userAgent)
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                val body = runCatching {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull()
                val retryAfter = runCatching {
                    connection.getHeaderField("Retry-After")?.trim()?.toLongOrNull()?.takeIf { it >= 0 }
                }.getOrNull()
                throw HttpStatusException(code, body, retryAfter)
            }
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}

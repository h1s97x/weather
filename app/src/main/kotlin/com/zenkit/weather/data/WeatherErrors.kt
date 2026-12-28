package com.zenkit.weather.data

import com.zenkit.weather.data.remote.HttpStatusException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/** 接口返回内容不符合预期（缺少字段、error=true 等）。 */
class WeatherDataException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * 把网络/解析异常翻译成用户能看懂的中文提示。
 */
object WeatherErrors {

    fun describe(error: Throwable): String = when (error) {
        is HttpStatusException -> "天气服务暂时不可用（HTTP ${error.statusCode}），请稍后重试"
        is WeatherDataException -> "天气数据异常，请稍后重试"
        is UnknownHostException -> "网络连接失败，请检查网络设置后重试"
        is SocketTimeoutException -> "网络请求超时，请稍后重试"
        is IOException -> "网络请求失败，请检查网络后重试"
        else -> "获取天气失败：${error.message ?: "未知错误"}"
    }
}

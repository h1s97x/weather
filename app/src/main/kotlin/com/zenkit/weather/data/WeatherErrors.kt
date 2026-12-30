package com.zenkit.weather.data

import com.zenkit.weather.data.remote.HttpStatusException
import com.zenkit.weather.domain.text.DefaultWeatherTexts
import com.zenkit.weather.domain.text.WeatherTextKey
import com.zenkit.weather.domain.text.WeatherTexts
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/** 接口返回内容不符合预期（缺少字段、error=true 等）。 */
class WeatherDataException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * 把网络/解析异常翻译成用户能看懂的提示；默认中文，界面层可传入按当前语言解析的 [WeatherTexts]。
 */
object WeatherErrors {

    fun describe(error: Throwable, texts: WeatherTexts = DefaultWeatherTexts): String = when (error) {
        is HttpStatusException -> texts.text(WeatherTextKey.ERROR_HTTP_STATUS, error.statusCode)
        is WeatherDataException -> texts.text(WeatherTextKey.ERROR_DATA)
        is UnknownHostException -> texts.text(WeatherTextKey.ERROR_NETWORK_UNREACHABLE)
        is SocketTimeoutException -> texts.text(WeatherTextKey.ERROR_TIMEOUT)
        is IOException -> texts.text(WeatherTextKey.ERROR_REQUEST_FAILED)
        else -> {
            val reason = error.message ?: texts.text(WeatherTextKey.ERROR_UNKNOWN_REASON)
            texts.text(WeatherTextKey.ERROR_UNKNOWN_PATTERN, reason)
        }
    }
}

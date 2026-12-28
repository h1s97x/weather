package com.zenkit.weather.data

import com.zenkit.weather.data.remote.HttpStatusException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WeatherErrorsTest {

    @Test
    fun `translates known exceptions to chinese hints`() {
        assertEquals("天气服务暂时不可用（HTTP 503），请稍后重试", WeatherErrors.describe(HttpStatusException(503)))
        assertEquals("天气数据异常，请稍后重试", WeatherErrors.describe(WeatherDataException("bad json")))
        assertEquals("网络连接失败，请检查网络设置后重试", WeatherErrors.describe(UnknownHostException("api.open-meteo.com")))
        assertEquals("网络请求超时，请稍后重试", WeatherErrors.describe(SocketTimeoutException("timeout")))
        assertEquals("网络请求失败，请检查网络后重试", WeatherErrors.describe(IOException("broken pipe")))
    }

    @Test
    fun `unknown exception keeps its message`() {
        val text = WeatherErrors.describe(IllegalStateException("未知故障"))
        assertTrue(text.contains("获取天气失败"))
        assertTrue(text.contains("未知故障"))
    }
}

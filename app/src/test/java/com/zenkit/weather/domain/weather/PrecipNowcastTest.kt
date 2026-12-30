package com.zenkit.weather.domain.weather

import com.zenkit.weather.domain.model.MinutelyPoint
import com.zenkit.weather.domain.text.DefaultWeatherTexts
import com.zenkit.weather.domain.text.WeatherTextKey
import com.zenkit.weather.domain.text.WeatherTexts
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PrecipNowcastTest {

    private class RecordingTexts : WeatherTexts {
        var lastKey: WeatherTextKey? = null
        var lastArgs: List<Any> = emptyList()

        override fun text(key: WeatherTextKey, vararg args: Any): String {
            lastKey = key
            lastArgs = args.toList()
            return DefaultWeatherTexts.text(key, *args)
        }
    }

    private fun step(minute: Int, mm: Double, prob: Int? = null): MinutelyPoint {
        val total = 15 * 60 + minute
        val time = "2026-12-28T%02d:%02d".format(total / 60, total % 60)
        return MinutelyPoint(time, mm, prob)
    }

    @Test
    fun `empty input or only past steps returns null`() {
        assertNull(PrecipNowcastCalculator.compute(emptyList(), "2026-12-28T15:00"))

        val past = listOf(
            MinutelyPoint("2026-12-28T14:45", 0.4),
            MinutelyPoint("2026-12-28T15:00", 0.4),
        )
        assertNull(PrecipNowcastCalculator.compute(past, "2026-12-28T15:15"))
    }

    @Test
    fun `filters to the current time and keeps at most eight steps`() {
        val input = listOf(
            MinutelyPoint("2026-12-28T14:45", 0.9),
            MinutelyPoint("2026-12-28T15:00", 0.3),
            MinutelyPoint("2026-12-28T15:15", 0.3),
        ) + (2 until 10).map { step(it * 15, 0.2) }

        val nowcast = PrecipNowcastCalculator.compute(input, "2026-12-28T15:00")

        assertNotNull(nowcast)
        assertEquals(8, nowcast.steps.size)
        assertEquals("2026-12-28T15:00", nowcast.steps.first().timeIso)
        assertEquals("2026-12-28T16:45", nowcast.steps.last().timeIso)
    }

    @Test
    fun `dry window reports no precipitation and keeps all levels at zero`() {
        val input = (0 until 8).map { step(it * 15, if (it == 3) 0.09 else 0.0) }

        val nowcast = PrecipNowcastCalculator.compute(input, "2026-12-28T15:00")

        assertNotNull(nowcast)
        assertFalse(nowcast.rainingNow)
        assertNull(nowcast.firstWetIndex)
        assertEquals("未来 2 小时无降水", nowcast.summary)
        assertTrue(nowcast.steps.all { it.level == 0f })
    }

    @Test
    fun `rain starting later reports minutes until the first wet step`() {
        val input = listOf(
            MinutelyPoint("2026-12-28T15:00", 0.0),
            MinutelyPoint("2026-12-28T15:15", 0.0),
            MinutelyPoint("2026-12-28T15:30", 0.5),
            MinutelyPoint("2026-12-28T15:45", 0.1),
        )
        val texts = RecordingTexts()

        val nowcast = PrecipNowcastCalculator.compute(input, "2026-12-28T15:00", texts)

        assertNotNull(nowcast)
        assertFalse(nowcast.rainingNow)
        assertEquals(2, nowcast.firstWetIndex)
        assertEquals("预计约 30 分钟后开始降水", nowcast.summary)
        assertEquals(WeatherTextKey.PRECIP_NOWCAST_LATER_PATTERN, texts.lastKey)
        assertEquals(listOf<Any>(30), texts.lastArgs)
        assertEquals(0f, nowcast.steps[0].level)
        assertEquals(0f, nowcast.steps[1].level)
        assertEquals(1f, nowcast.steps[2].level)
        assertEquals(0.32f, nowcast.steps[3].level, 0.0001f)
    }

    @Test
    fun `raining now and easing reports minutes until the first dry step`() {
        val input = listOf(
            MinutelyPoint("2026-12-28T15:00", 0.5),
            MinutelyPoint("2026-12-28T15:15", 0.3),
            MinutelyPoint("2026-12-28T15:30", 0.1),
            MinutelyPoint("2026-12-28T15:45", 0.0),
            MinutelyPoint("2026-12-28T16:00", 0.0),
        )
        val texts = RecordingTexts()

        val nowcast = PrecipNowcastCalculator.compute(input, "2026-12-28T15:00", texts)

        assertNotNull(nowcast)
        assertTrue(nowcast.rainingNow)
        assertEquals(0, nowcast.firstWetIndex)
        assertEquals("正在降水，预计约 45 分钟后减弱或停止", nowcast.summary)
        assertEquals(WeatherTextKey.PRECIP_NOWCAST_NOW_STOPPING_PATTERN, texts.lastKey)
        assertEquals(listOf<Any>(45), texts.lastArgs)
        assertEquals(1f, nowcast.steps[0].level)
        assertTrue(nowcast.steps[2].level > 0f)
        assertEquals(0f, nowcast.steps[3].level)
    }

    @Test
    fun `raining through the whole window reports likely continuation`() {
        val input = listOf(
            MinutelyPoint("2026-12-28T15:00", 0.2),
            MinutelyPoint("2026-12-28T15:15", 0.4),
            MinutelyPoint("2026-12-28T15:30", 0.2),
        )
        val texts = RecordingTexts()

        val nowcast = PrecipNowcastCalculator.compute(input, "2026-12-28T15:00", texts)

        assertNotNull(nowcast)
        assertTrue(nowcast.rainingNow)
        assertEquals("正在降水，未来 2 小时可能持续", nowcast.summary)
        assertEquals(WeatherTextKey.PRECIP_NOWCAST_NOW_LONG, texts.lastKey)
        assertTrue(texts.lastArgs.isEmpty())
        assertEquals(0.575f, nowcast.steps[0].level, 0.0001f)
        assertEquals(1f, nowcast.steps[1].level)
    }

    @Test
    fun `custom text provider drives the summary`() {
        val custom = object : WeatherTexts {
            override fun text(key: WeatherTextKey, vararg args: Any): String =
                "K:" + key.name + ":" + args.joinToString(",")
        }
        val input = listOf(
            MinutelyPoint("2026-12-28T15:00", 0.0),
            MinutelyPoint("2026-12-28T15:15", 0.2),
        )

        val nowcast = PrecipNowcastCalculator.compute(input, "2026-12-28T15:00", custom)

        assertEquals("K:PRECIP_NOWCAST_LATER_PATTERN:15", assertNotNull(nowcast).summary)
    }
}

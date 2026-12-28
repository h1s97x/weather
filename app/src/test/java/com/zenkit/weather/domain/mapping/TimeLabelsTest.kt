package com.zenkit.weather.domain.mapping

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TimeLabelsTest {

    @Test
    fun `day label uses today tomorrow then weekday`() {
        assertEquals("今天", TimeLabels.dayLabel("2026-12-28", "2026-12-28"))
        assertEquals("昨天", TimeLabels.dayLabel("2026-12-27", "2026-12-28"))
        assertEquals("明天", TimeLabels.dayLabel("2026-12-29", "2026-12-28"))
        assertEquals("周三", TimeLabels.dayLabel("2026-12-30", "2026-12-28"))
        assertEquals("周四", TimeLabels.dayLabel("2026-12-31", "2026-12-28"))
        assertEquals("周日", TimeLabels.dayLabel("2027-01-03", "2026-12-28"))
    }

    @Test
    fun `invalid date falls back to raw input`() {
        assertEquals("bad-date", TimeLabels.dayLabel("bad-date", "2026-12-28"))
        assertEquals("bad", TimeLabels.shortDate("bad"))
        assertNull(TimeLabels.parseDate("not-a-date"))
    }

    @Test
    fun `short date formats month and day`() {
        assertEquals("12/28", TimeLabels.shortDate("2026-12-28"))
        assertEquals("01/03", TimeLabels.shortDate("2027-01-03"))
    }

    @Test
    fun `hour label marks current hour as now`() {
        val now = "2026-12-28T15:00"
        assertEquals("现在", TimeLabels.hourLabel("2026-12-28T15:00", now))
        assertEquals("16时", TimeLabels.hourLabel("2026-12-28T16:00", now))
        assertEquals("0时", TimeLabels.hourLabel("2026-12-29T00:00", now))
    }

    @Test
    fun `clock label trims seconds and pads`() {
        assertEquals("07:35", TimeLabels.clockLabel("2026-12-28T07:35"))
        assertEquals("16:56", TimeLabels.clockLabel("2026-12-28T16:56:00"))
        assertEquals("15:00", TimeLabels.clockLabel("2026-12-28T15:00"))
    }

    @Test
    fun `date of extracts date part`() {
        assertEquals("2026-12-28", TimeLabels.dateOf("2026-12-28T15:00"))
    }
}

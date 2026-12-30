package com.zenkit.weather.domain.alert

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WeatherAlertPlannerTest {

    private fun alert(kind: WeatherAlertKind, cooldown: Long = 60_000L) =
        WeatherAlert(kind = kind, value = 1, hourLabel = null, cooldownMillis = cooldown)

    @Test
    fun `key combines city id and kind name`() {
        assertEquals("beijing:RAIN", WeatherAlertPlanner.key("beijing", WeatherAlertKind.RAIN))
        assertEquals("current_location:AIR_QUALITY", WeatherAlertPlanner.key("current_location", WeatherAlertKind.AIR_QUALITY))
    }

    @Test
    fun `first plan notifies all alerts and records sent time and active keys`() {
        val now = 1_000L
        val plan = WeatherAlertPlanner.plan(
            cityId = "bj",
            alerts = listOf(alert(WeatherAlertKind.RAIN), alert(WeatherAlertKind.COLD)),
            nowMillis = now,
            state = WeatherAlertState(),
        )
        assertEquals(
            listOf("bj:RAIN", "bj:COLD"),
            plan.alerts.map { it.key },
        )
        assertEquals(setOf("bj:RAIN", "bj:COLD"), plan.state.active)
        assertEquals(mapOf("bj:RAIN" to now, "bj:COLD" to now), plan.state.sentAt)
        assertTrue(plan.cancelledKeys.isEmpty())
    }

    @Test
    fun `cooldown suppresses repeat until elapsed`() {
        val first = 1_000L
        val state = WeatherAlertPlanner.plan(
            cityId = "bj",
            alerts = listOf(alert(WeatherAlertKind.RAIN, cooldown = 5_000L)),
            nowMillis = first,
            state = WeatherAlertState(),
        ).state

        val during = WeatherAlertPlanner.plan(
            cityId = "bj",
            alerts = listOf(alert(WeatherAlertKind.RAIN, cooldown = 5_000L)),
            nowMillis = first + 4_999L,
            state = state,
        )
        assertTrue(during.alerts.isEmpty())
        assertTrue(during.cancelledKeys.isEmpty())
        assertEquals(setOf("bj:RAIN"), during.state.active)
        assertEquals(first, during.state.sentAt["bj:RAIN"])

        val after = WeatherAlertPlanner.plan(
            cityId = "bj",
            alerts = listOf(alert(WeatherAlertKind.RAIN, cooldown = 5_000L)),
            nowMillis = first + 5_000L,
            state = state,
        )
        assertEquals(listOf("bj:RAIN"), after.alerts.map { it.key })
        assertEquals(first + 5_000L, after.state.sentAt["bj:RAIN"])
    }

    @Test
    fun `alert that no longer applies is cancelled but keeps its cooldown timestamp`() {
        val first = 1_000L
        val state = WeatherAlertPlanner.plan(
            cityId = "bj",
            alerts = listOf(alert(WeatherAlertKind.RAIN, cooldown = 5_000L)),
            nowMillis = first,
            state = WeatherAlertState(),
        ).state

        val cleared = WeatherAlertPlanner.plan("bj", emptyList(), first + 1_000L, state)
        assertEquals(listOf("bj:RAIN"), cleared.cancelledKeys)
        assertTrue(cleared.resultActiveIsEmpty())
        assertEquals(first, cleared.state.sentAt["bj:RAIN"])

        // 冷却期内再次出现：不重复弹出
        val reappeared = WeatherAlertPlanner.plan(
            cityId = "bj",
            alerts = listOf(alert(WeatherAlertKind.RAIN, cooldown = 5_000L)),
            nowMillis = first + 2_000L,
            state = cleared.state,
        )
        assertTrue(reappeared.alerts.isEmpty())
        assertEquals(setOf("bj:RAIN"), reappeared.state.active)
    }

    @Test
    fun `changing alert kind cancels old key and notifies new key`() {
        val first = 1_000L
        val state = WeatherAlertPlanner.plan(
            cityId = "bj",
            alerts = listOf(alert(WeatherAlertKind.RAIN)),
            nowMillis = first,
            state = WeatherAlertState(),
        ).state

        val next = WeatherAlertPlanner.plan(
            cityId = "bj",
            alerts = listOf(alert(WeatherAlertKind.HEAT)),
            nowMillis = first + 10_000L,
            state = state,
        )
        assertEquals(listOf("bj:RAIN"), next.cancelledKeys)
        assertEquals(listOf("bj:HEAT"), next.alerts.map { it.key })
        assertEquals(setOf("bj:HEAT"), next.state.active)
    }

    @Test
    fun `plan for one city preserves other cities state`() {
        val other = WeatherAlertState(
            sentAt = mapOf("sh:RAIN" to 500L, "bj:AIR_QUALITY" to 600L),
            active = setOf("sh:RAIN", "bj:AIR_QUALITY"),
        )
        val plan = WeatherAlertPlanner.plan(
            cityId = "bj",
            alerts = listOf(alert(WeatherAlertKind.COLD)),
            nowMillis = 1_000L,
            state = other,
        )
        assertEquals(listOf("bj:AIR_QUALITY"), plan.cancelledKeys)
        assertTrue(plan.state.active.contains("sh:RAIN"))
        assertFalse(plan.state.active.contains("bj:AIR_QUALITY"))
        assertTrue(plan.state.active.contains("bj:COLD"))
        assertEquals(500L, plan.state.sentAt["sh:RAIN"])
        assertEquals(600L, plan.state.sentAt["bj:AIR_QUALITY"])
        assertEquals(1_000L, plan.state.sentAt["bj:COLD"])
    }

    private fun AlertPlan.resultActiveIsEmpty(): Boolean = state.active.isEmpty()
}

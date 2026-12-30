package com.zenkit.weather.domain.alert

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AlertStateCodecTest {

    @Test
    fun `round trips sent times and active keys`() {
        val state = WeatherAlertState(
            sentAt = mapOf("beijing:RAIN" to 1_700_000_000_000L, "shanghai:COLD" to 42L),
            active = setOf("beijing:RAIN", "beijing:HEAT"),
        )
        val decoded = AlertStateCodec.decode(AlertStateCodec.encode(state))
        assertEquals(state, decoded)
    }

    @Test
    fun `empty state round trips`() {
        val encoded = AlertStateCodec.encode(WeatherAlertState())
        assertEquals(WeatherAlertState(), AlertStateCodec.decode(encoded))
    }

    @Test
    fun `null blank or corrupt input falls back to empty state`() {
        assertEquals(WeatherAlertState(), AlertStateCodec.decode(null))
        assertEquals(WeatherAlertState(), AlertStateCodec.decode(""))
        assertEquals(WeatherAlertState(), AlertStateCodec.decode("   "))
        assertEquals(WeatherAlertState(), AlertStateCodec.decode("not json"))
        assertEquals(WeatherAlertState(), AlertStateCodec.decode("[1,2,3]"))
        assertEquals(WeatherAlertState(), AlertStateCodec.decode("{"))
    }

    @Test
    fun `missing or invalid fields are ignored gracefully`() {
        val decoded = AlertStateCodec.decode("""{"sent":{"ok:RAIN":123,"bad:RAIN":"oops"},"active":["ok:RAIN","",5]}""")
        assertEquals(mapOf("ok:RAIN" to 123L), decoded.sentAt)
        assertTrue("ok:RAIN" in decoded.active)
        assertTrue("" !in decoded.active)
        assertEquals(2, decoded.active.size)
    }
}

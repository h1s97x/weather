package com.zenkit.weather.domain.alert

import org.json.JSONArray
import org.json.JSONObject

/**
 * [WeatherAlertState] 的 JSON 编解码：{"sent":{"city:RAIN":123},"active":["city:RAIN"]}。
 * 损坏或缺失的输入一律回退为空状态，避免通知状态异常阻断提醒流程。
 */
object AlertStateCodec {

    fun encode(state: WeatherAlertState): String {
        val root = JSONObject()
        val sent = JSONObject()
        state.sentAt.forEach { (key, value) -> sent.put(key, value) }
        root.put("sent", sent)
        val active = JSONArray()
        state.active.sorted().forEach { active.put(it) }
        root.put("active", active)
        return root.toString()
    }

    fun decode(raw: String?): WeatherAlertState {
        if (raw.isNullOrBlank()) return WeatherAlertState()
        return try {
            val root = JSONObject(raw)
            val sentObj = root.optJSONObject("sent") ?: JSONObject()
            val sent = buildMap {
                sentObj.keys().forEach { key ->
                    val value = sentObj.optLong(key, -1L)
                    if (value >= 0L) put(key, value)
                }
            }
            val activeArray = root.optJSONArray("active") ?: JSONArray()
            val active = buildSet {
                for (i in 0 until activeArray.length()) {
                    val value = activeArray.optString(i, "").trim()
                    if (value.isNotEmpty()) add(value)
                }
            }
            WeatherAlertState(sentAt = sent, active = active)
        } catch (_: Exception) {
            WeatherAlertState()
        }
    }
}

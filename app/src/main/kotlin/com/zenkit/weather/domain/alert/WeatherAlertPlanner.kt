package com.zenkit.weather.domain.alert

/**
 * 提醒发送规划（纯逻辑）：按城市与类型组合键记录上次发送时间，
 * 冷却期内不重复提醒；条件消失后取消对应通知并移出 active，但保留冷却时间戳避免短时间反复弹出；
 * 其他城市的状态原样保留。
 */
object WeatherAlertPlanner {

    fun key(cityId: String, kind: WeatherAlertKind): String = "$cityId:${kind.name}"

    fun plan(
        cityId: String,
        alerts: List<WeatherAlert>,
        nowMillis: Long,
        state: WeatherAlertState,
    ): AlertPlan {
        val cityKeys = WeatherAlertKind.entries.map { key(cityId, it) }.toSet()
        val otherActive = state.active.filterNot { it in cityKeys }.toSet()

        val desired = LinkedHashMap<String, WeatherAlert>()
        alerts.forEach { alert -> desired[key(cityId, alert.kind)] = alert }

        val toNotify = mutableListOf<PlannedAlert>()
        // 保留所有既有发送时间戳（包括条件已消失的类型，用于冷却期），仅在新发送时更新
        val newSent = state.sentAt.toMutableMap()
        desired.forEach { (alertKey, alert) ->
            val last = state.sentAt[alertKey]
            val due = last == null || nowMillis - last >= alert.cooldownMillis
            if (due) {
                toNotify += PlannedAlert(alertKey, alert)
                newSent[alertKey] = nowMillis
            }
        }

        val toCancel = state.active.filter { it in cityKeys && it !in desired.keys }
        val newState = WeatherAlertState(
            sentAt = newSent,
            active = otherActive + desired.keys,
        )
        return AlertPlan(alerts = toNotify, cancelledKeys = toCancel, state = newState)
    }
}

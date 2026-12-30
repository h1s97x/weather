package com.zenkit.weather.domain.alert

/** 本地阈值提醒类型。 */
enum class WeatherAlertKind {
    RAIN,
    HEAT,
    COLD,
    AIR_QUALITY,
}

/**
 * 一次本地阈值提醒：[kind] 区分类型，[value] 为触发阈值的核心数值
 * （降雨为降水概率 %，高低温为摄氏温度整数，空气质量为 AQI；当前正在降雨时为空），
 * [hourLabel] 仅降雨提醒使用，表示预计开始降雨的时刻（如 16:00），当前已在下雨时为空。
 */
data class WeatherAlert(
    val kind: WeatherAlertKind,
    val value: Int? = null,
    val hourLabel: String? = null,
    val cooldownMillis: Long,
)

/** 已发送提醒的时间戳（按 [WeatherAlertPlanner.key]）与当前正在通知栏展示的提醒键。 */
data class WeatherAlertState(
    val sentAt: Map<String, Long> = emptyMap(),
    val active: Set<String> = emptySet(),
)

data class PlannedAlert(
    val key: String,
    val alert: WeatherAlert,
)

/** 一次规划的结果：应新发 / 应取消的通知与更新后的状态。 */
data class AlertPlan(
    val alerts: List<PlannedAlert>,
    val cancelledKeys: List<String>,
    val state: WeatherAlertState,
)

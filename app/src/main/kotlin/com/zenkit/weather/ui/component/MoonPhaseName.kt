package com.zenkit.weather.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.zenkit.weather.R
import com.zenkit.weather.domain.weather.MoonPhaseKind

/**
 * 月相名称的本地化文案（领域层只给出枚举，语种文案由字符串资源提供）。
 */
@Composable
fun moonPhaseName(kind: MoonPhaseKind): String = stringResource(
    when (kind) {
        MoonPhaseKind.NEW_MOON -> R.string.moon_phase_new
        MoonPhaseKind.WAXING_CRESCENT -> R.string.moon_phase_waxing_crescent
        MoonPhaseKind.FIRST_QUARTER -> R.string.moon_phase_first_quarter
        MoonPhaseKind.WAXING_GIBBOUS -> R.string.moon_phase_waxing_gibbous
        MoonPhaseKind.FULL_MOON -> R.string.moon_phase_full
        MoonPhaseKind.WANING_GIBBOUS -> R.string.moon_phase_waning_gibbous
        MoonPhaseKind.LAST_QUARTER -> R.string.moon_phase_last_quarter
        MoonPhaseKind.WANING_CRESCENT -> R.string.moon_phase_waning_crescent
    },
)

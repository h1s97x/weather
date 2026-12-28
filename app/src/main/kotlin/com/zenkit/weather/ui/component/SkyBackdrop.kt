package com.zenkit.weather.ui.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.zenkit.weather.ui.SkyPalette

/**
 * 动态天空背景：垂直渐变 + 顶部柔光 + 缓慢漂移的雾气光斑。
 * 颜色由 [SkyPalette] 驱动，主页面会在天气/城市切换时对色板做过渡动画。
 */
@Composable
fun SkyBackdrop(palette: SkyPalette, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "sky")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "drift",
    )
    val breathe by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breathe",
    )
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.verticalGradient(
                0f to palette.top,
                0.42f to palette.mid,
                1f to palette.bottom,
            ),
        )
        // 顶部柔光（晴天暖光 / 夜晚月晕）
        val glowCenter = Offset(w * 0.80f, h * (0.07f + 0.015f * breathe))
        val glowRadius = w * 0.85f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.glow, Color.Transparent),
                center = glowCenter,
                radius = glowRadius,
            ),
            radius = glowRadius,
            center = glowCenter,
        )
        // 底部缓慢漂移的雾气光斑，增加纵深感
        val mistAlpha = if (palette.dark) 0.035f else 0.09f
        drawCircle(
            color = Color.White.copy(alpha = mistAlpha),
            radius = w * 0.58f,
            center = Offset(w * (0.10f + 0.08f * drift), h * 0.92f),
        )
        drawCircle(
            color = Color.White.copy(alpha = mistAlpha * 0.8f),
            radius = w * 0.62f,
            center = Offset(w * (0.98f - 0.07f * drift), h * 0.86f),
        )
        // 地平线附近压暗一点，让底部文字更清晰
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Transparent,
                1f to palette.bottom.copy(alpha = 0.45f),
            ),
            topLeft = Offset(0f, h * 0.60f),
            size = Size(w, h * 0.40f),
        )
    }
}

package com.zenkit.weather.ui.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.zenkit.weather.ui.SkyMood
import com.zenkit.weather.ui.SkyPalette
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

/**
 * 动态天空背景：垂直渐变 + 顶部柔光 + 缓慢漂移的雾气光斑，
 * 并按 [mood]（晴 / 阴 / 雨 / 雪 / 雾 / 雷与昼夜）叠加不同的动态粒子层：
 * 晴昼旋转光束、晴夜闪烁星点、多云 / 阴天漂移云团、雨丝、雪花、雾带与闪电微光。
 * 颜色由 [SkyPalette] 驱动，主页面会在天气/城市切换时对色板做过渡动画。
 */
@Composable
fun SkyBackdrop(
    palette: SkyPalette,
    modifier: Modifier = Modifier,
    mood: SkyMood = SkyMood.CLEAR_DAY,
) {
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
    val rainPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "rain",
    )
    val snowPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "snow",
    )
    val flash by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 7000
                0f at 0
                0f at 6200
                1f at 6450
                0.35f at 6580
                0.9f at 6680
                0f at 6900
            },
            repeatMode = RepeatMode.Restart,
        ),
        label = "flash",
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
        drawMoodEffects(mood, palette, w, h, drift, breathe, rainPhase, snowPhase, flash)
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

private fun DrawScope.drawMoodEffects(
    mood: SkyMood,
    palette: SkyPalette,
    w: Float,
    h: Float,
    drift: Float,
    breathe: Float,
    rainPhase: Float,
    snowPhase: Float,
    flash: Float,
) {
    when (mood) {
        SkyMood.CLEAR_DAY -> drawSunRays(w, h, breathe)
        SkyMood.CLEAR_NIGHT -> drawStars(w, h, breathe)
        SkyMood.PARTLY_CLOUDY_DAY, SkyMood.PARTLY_CLOUDY_NIGHT -> drawCloudBands(w, h, drift, palette.dark, count = 2)
        SkyMood.CLOUDY_DAY, SkyMood.CLOUDY_NIGHT -> drawCloudBands(w, h, drift, palette.dark, count = 3)
        SkyMood.RAIN -> drawRain(w, h, rainPhase, count = 38)
        SkyMood.SNOW -> drawSnow(w, h, snowPhase)
        SkyMood.THUNDER -> {
            drawRain(w, h, rainPhase, count = 30)
            if (flash > 0f) {
                drawRect(color = Color.White.copy(alpha = 0.16f * flash))
            }
        }
        SkyMood.FOG -> drawFogBands(w, h, drift, palette.dark)
    }
}

private fun DrawScope.drawSunRays(w: Float, h: Float, breathe: Float) {
    val center = Offset(w * 0.80f, h * 0.09f)
    val inner = w * 0.13f
    val outer = w * 0.24f
    val color = Color(0xFFFFE9A8).copy(alpha = 0.16f + 0.10f * breathe)
    for (i in 0 until 12) {
        val angle = (i * 30f + breathe * 12f) * PI.toFloat() / 180f
        val dx = kotlin.math.cos(angle)
        val dy = sin(angle)
        drawLine(
            color = color,
            start = Offset(center.x + dx * inner, center.y + dy * inner),
            end = Offset(center.x + dx * outer, center.y + dy * outer),
            strokeWidth = w * 0.012f,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawStars(w: Float, h: Float, breathe: Float) {
    val count = 30
    for (i in 0 until count) {
        val baseX = noise(i, 11) * w
        val baseY = (0.03f + noise(i, 12) * 0.46f) * h
        val twinkle = 0.5f + 0.5f * sin((breathe * 2f + noise(i, 13)) * PI.toFloat() * 2f)
        val alpha = 0.22f + 0.58f * twinkle
        val radius = (1.0f + noise(i, 14) * 1.6f) * density * 1.1f
        drawCircle(
            color = Color.White.copy(alpha = alpha),
            radius = radius,
            center = Offset(baseX, baseY),
        )
    }
}

private fun DrawScope.drawCloudBands(
    w: Float,
    h: Float,
    drift: Float,
    dark: Boolean,
    count: Int,
) {
    val alpha = if (dark) 0.07f else 0.13f
    for (i in 0 until count) {
        val start = noise(i, 21) * 0.9f - 0.15f
        val x = ((start + drift * (0.10f + 0.05f * i)) % 1.1f - 0.05f) * w
        val y = (0.11f + 0.075f * i + noise(i, 22) * 0.04f) * h
        val width = w * (0.42f + 0.12f * noise(i, 23))
        val height = h * 0.055f
        drawCloudBlob(x, y, width, height, Color.White.copy(alpha = alpha))
    }
}

private fun DrawScope.drawCloudBlob(x: Float, y: Float, width: Float, height: Float, color: Color) {
    drawRoundRect(
        color = color,
        topLeft = Offset(x, y),
        size = Size(width, height),
        cornerRadius = CornerRadius(height / 2f, height / 2f),
    )
    drawCircle(color, radius = height * 1.15f, center = Offset(x + width * 0.32f, y + height * 0.18f))
    drawCircle(color, radius = height * 1.5f, center = Offset(x + width * 0.54f, y - height * 0.12f))
    drawCircle(color, radius = height * 1.05f, center = Offset(x + width * 0.76f, y + height * 0.20f))
}

private fun DrawScope.drawRain(w: Float, h: Float, phase: Float, count: Int) {
    val color = Color(0xFFDCEBFF)
    val length = h * 0.035f
    for (i in 0 until count) {
        val baseX = noise(i, 31) * w * 1.1f - w * 0.05f
        val speed = 0.75f + 0.5f * noise(i, 32)
        val y = ((noise(i, 33) + phase * speed) % 1f) * h * 0.9f - length
        val alpha = 0.16f + 0.26f * noise(i, 34)
        val x = baseX - y * 0.06f
        drawLine(
            color = color.copy(alpha = alpha),
            start = Offset(x, y),
            end = Offset(x - length * 0.24f, y + length),
            strokeWidth = 1.6f * density,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawSnow(w: Float, h: Float, phase: Float) {
    val count = 44
    for (i in 0 until count) {
        val speed = 0.55f + 0.55f * noise(i, 42)
        val y = ((noise(i, 41) + phase * speed) % 1f) * h * 0.88f
        val sway = sin((phase * 6f + noise(i, 43) * 4f) * PI.toFloat()) * w * 0.018f
        val x = noise(i, 44) * w + sway
        val radius = (1.3f + 1.9f * noise(i, 45)) * density
        drawCircle(
            color = Color.White.copy(alpha = 0.28f + 0.42f * noise(i, 46)),
            radius = radius,
            center = Offset(x, y),
        )
    }
}

private fun DrawScope.drawFogBands(w: Float, h: Float, drift: Float, dark: Boolean) {
    val alpha = if (dark) 0.055f else 0.14f
    for (i in 0 until 4) {
        val width = w * (0.65f + 0.15f * noise(i, 51))
        val x = ((noise(i, 52) * 0.4f + drift * 0.25f * (if (i % 2 == 0) 1f else -1f)) * w)
        val y = (0.22f + 0.12f * i) * h
        val height = h * (0.035f + 0.01f * noise(i, 53))
        drawRoundRect(
            color = Color.White.copy(alpha = alpha),
            topLeft = Offset(x, y),
            size = Size(width, height),
            cornerRadius = CornerRadius(height / 2f, height / 2f),
        )
    }
}

/** 确定性伪随机：同一索引在每帧得到相同值，避免雨雪粒子闪烁跳动。 */
private fun noise(index: Int, salt: Int): Float {
    val raw = sin(index * 12.9898 + salt * 78.233) * 43758.5453
    return (raw - floor(raw)).toFloat()
}

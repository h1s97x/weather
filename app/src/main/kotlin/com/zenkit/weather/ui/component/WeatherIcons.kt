package com.zenkit.weather.ui.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.zenkit.weather.domain.mapping.WeatherIcon
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val CloudColor = Color(0xFF9EB1C1)
private val CloudBackColor = Color(0xFFC7D3DD)
private val CloudDarkColor = Color(0xFF7D8FA0)
private val SunColor = Color(0xFFFFB300)
private val MoonColor = Color(0xFFFFD54F)
private val RainColor = Color(0xFF4A9BE8)
private val SnowColor = Color(0xFF7FC4F5)
private val FogColor = Color(0xFF90A4AE)
private val BoltColor = Color(0xFFFFC107)

/**
 * 纯 Compose Canvas 绘制的天气图标，不依赖图标库或位图资源。
 * [animated] 为 true 时（主页首屏大图标）按天气类型叠加动效：
 * 太阳光束呼吸 / 云朵轻摆 / 雨滴下落 / 雪花飘落 / 闪电闪烁 / 雾线漂移。
 */
@Composable
fun WeatherGlyph(
    icon: WeatherIcon,
    isDay: Boolean,
    modifier: Modifier = Modifier.size(40.dp),
    animated: Boolean = false,
) {
    if (!animated) {
        Canvas(modifier = modifier) {
            val unit = size.minDimension / 100f
            val ox = (size.width - unit * 100f) / 2f
            val oy = (size.height - unit * 100f) / 2f
            GlyphPainter(unit, ox, oy).run { drawStatic(icon, isDay) }
        }
        return
    }
    val transition = rememberInfiniteTransition(label = "glyph")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "glyphPhase",
    )
    Canvas(modifier = modifier) {
        val unit = size.minDimension / 100f
        val ox = (size.width - unit * 100f) / 2f
        val oy = (size.height - unit * 100f) / 2f
        GlyphPainter(unit, ox, oy).run { drawAnimated(icon, isDay, phase) }
    }
}

private class GlyphPainter(
    private val unit: Float,
    private val ox: Float,
    private val oy: Float,
) {
    private fun p(x: Float, y: Float) = Offset(ox + x * unit, oy + y * unit)

    fun DrawScope.drawStatic(icon: WeatherIcon, isDay: Boolean) {
        when (icon) {
            WeatherIcon.CLEAR -> if (isDay) sun(50f, 50f, 15f) else moon(50f, 50f, 20f)
            WeatherIcon.PARTLY_CLOUDY -> {
                if (isDay) sun(36f, 34f, 10f) else moon(34f, 34f, 12f)
                cloud(56f, 64f, 0.82f, CloudColor)
            }
            WeatherIcon.OVERCAST -> {
                cloud(44f, 44f, 0.78f, CloudBackColor)
                cloud(56f, 64f, 0.88f, CloudColor)
            }
            WeatherIcon.FOG -> {
                cloud(50f, 40f, 0.8f, CloudColor)
                fogLines(0f)
            }
            WeatherIcon.DRIZZLE -> {
                cloud(50f, 42f, 0.86f, CloudColor)
                drop(38f, 72f, 8f)
                drop(52f, 77f, 8f)
                drop(66f, 72f, 8f)
            }
            WeatherIcon.RAIN -> {
                cloud(50f, 42f, 0.86f, CloudColor)
                drop(36f, 70f, 13f)
                drop(50f, 75f, 13f)
                drop(64f, 70f, 13f)
            }
            WeatherIcon.SHOWERS -> {
                cloud(50f, 40f, 0.84f, CloudColor)
                drop(32f, 68f, 11f)
                drop(46f, 73f, 11f)
                drop(60f, 68f, 11f)
                drop(72f, 74f, 10f)
            }
            WeatherIcon.SLEET -> {
                cloud(50f, 40f, 0.86f, CloudColor)
                drop(38f, 70f, 12f)
                drop(58f, 70f, 12f)
                drawCircle(SnowColor, 5.5f * unit, p(51f, 88f))
            }
            WeatherIcon.SNOW -> {
                cloud(50f, 40f, 0.86f, CloudColor)
                snowflake(34f, 80f)
                snowflake(52f, 86f)
                snowflake(68f, 76f)
            }
            WeatherIcon.THUNDERSTORM -> {
                cloud(50f, 38f, 0.86f, CloudDarkColor)
                bolt()
            }
            WeatherIcon.UNKNOWN -> cloud(50f, 54f, 0.95f, CloudColor)
        }
    }

    fun DrawScope.drawAnimated(icon: WeatherIcon, isDay: Boolean, phase: Float) {
        val wave = sin(phase * 2f * PI.toFloat())
        val pulse = 1f + 0.06f * wave
        when (icon) {
            WeatherIcon.CLEAR -> if (isDay) {
                sun(50f, 50f, 15f, raySway = wave * 10f, pulse = pulse)
            } else {
                moon(50f, 50f + wave * 2.5f, 20f)
            }
            WeatherIcon.PARTLY_CLOUDY -> {
                if (isDay) sun(36f, 34f, 10f, raySway = wave * 10f, pulse = pulse) else moon(34f, 34f + wave * 2f, 12f)
                cloud(56f + wave * 2.5f, 64f, 0.82f, CloudColor)
            }
            WeatherIcon.OVERCAST -> {
                cloud(44f - wave * 2.2f, 44f, 0.78f, CloudBackColor)
                cloud(56f + wave * 2.2f, 64f, 0.88f, CloudColor)
            }
            WeatherIcon.FOG -> {
                cloud(50f, 40f + wave * 1.2f, 0.8f, CloudColor)
                fogLines(wave * 4f)
            }
            WeatherIcon.DRIZZLE -> {
                cloud(50f, 42f, 0.86f, CloudColor)
                fallingDrop(38f, 72f, 8f, phase, 0f)
                fallingDrop(52f, 77f, 8f, phase, 0.33f)
                fallingDrop(66f, 72f, 8f, phase, 0.66f)
            }
            WeatherIcon.RAIN -> {
                cloud(50f, 42f, 0.86f, CloudColor)
                fallingDrop(36f, 70f, 13f, phase, 0f)
                fallingDrop(50f, 75f, 13f, phase, 0.33f)
                fallingDrop(64f, 70f, 13f, phase, 0.66f)
            }
            WeatherIcon.SHOWERS -> {
                cloud(50f, 40f, 0.84f, CloudColor)
                fallingDrop(32f, 68f, 11f, phase, 0f)
                fallingDrop(46f, 73f, 11f, phase, 0.25f)
                fallingDrop(60f, 68f, 11f, phase, 0.5f)
                fallingDrop(72f, 74f, 10f, phase, 0.75f)
            }
            WeatherIcon.SLEET -> {
                cloud(50f, 40f, 0.86f, CloudColor)
                fallingDrop(38f, 70f, 12f, phase, 0f)
                fallingDrop(58f, 70f, 12f, phase, 0.5f)
                val t = phase % 1f
                drawCircle(
                    SnowColor.copy(alpha = 1f - 0.65f * t),
                    5.5f * unit,
                    p(51f, 88f + t * 8f),
                )
            }
            WeatherIcon.SNOW -> {
                cloud(50f, 40f, 0.86f, CloudColor)
                fallingSnowflake(34f, 80f, phase, 0f)
                fallingSnowflake(52f, 86f, phase, 0.4f)
                fallingSnowflake(68f, 76f, phase, 0.7f)
            }
            WeatherIcon.THUNDERSTORM -> {
                cloud(50f + wave * 1.2f, 38f, 0.86f, CloudDarkColor)
                val flicker = 0.55f + 0.45f * abs(sin(phase * 4f * PI.toFloat()))
                bolt(flicker)
            }
            WeatherIcon.UNKNOWN -> cloud(50f, 54f + wave * 1.5f, 0.95f, CloudColor)
        }
    }

    private fun DrawScope.fogLines(shift: Float) {
        val sw = 6f * unit
        drawLine(FogColor, p(20f + shift, 70f), p(80f + shift, 70f), sw, StrokeCap.Round)
        drawLine(FogColor, p(28f - shift, 80f), p(72f - shift, 80f), sw, StrokeCap.Round)
        drawLine(FogColor, p(22f + shift * 0.7f, 90f), p(64f + shift * 0.7f, 90f), sw, StrokeCap.Round)
    }

    private fun DrawScope.cloud(cx: Float, cy: Float, scale: Float, color: Color) {
        fun t(x: Float, y: Float): Offset = p(cx + (x - 50f) * scale, cy + (y - 60f) * scale)
        drawRoundRect(
            color = color,
            topLeft = t(18f, 52f),
            size = Size(64f * scale * unit, 24f * scale * unit),
            cornerRadius = CornerRadius(12f * scale * unit, 12f * scale * unit),
        )
        drawCircle(color, radius = 15f * scale * unit, center = t(38f, 52f))
        drawCircle(color, radius = 19f * scale * unit, center = t(57f, 44f))
        drawCircle(color, radius = 13f * scale * unit, center = t(73f, 54f))
    }

    private fun DrawScope.sun(
        cx: Float,
        cy: Float,
        r: Float,
        raySway: Float = 0f,
        pulse: Float = 1f,
    ) {
        val c = p(cx, cy)
        drawCircle(SunColor, radius = r * unit * pulse, center = c)
        val strokeWidth = 5f * unit
        for (i in 0 until 8) {
            val angle = Math.toRadians((i * 45 + raySway).toDouble())
            val dx = cos(angle).toFloat()
            val dy = sin(angle).toFloat()
            drawLine(
                color = SunColor,
                start = Offset(c.x + dx * r * 1.5f * pulse * unit, c.y + dy * r * 1.5f * pulse * unit),
                end = Offset(c.x + dx * r * 2.0f * pulse * unit, c.y + dy * r * 2.0f * pulse * unit),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
            )
        }
    }

    private fun DrawScope.moon(cx: Float, cy: Float, r: Float) {
        val c = p(cx, cy)
        val rp = r * unit
        val outer = Path().apply { addOval(Rect(center = c, radius = rp)) }
        val cut = Path().apply {
            addOval(Rect(center = Offset(c.x + rp * 0.5f, c.y - rp * 0.35f), radius = rp * 0.82f))
        }
        val crescent = Path().apply { op(outer, cut, PathOperation.Difference) }
        drawPath(crescent, MoonColor)
    }

    private fun DrawScope.drop(x: Float, y: Float, length: Float) {
        drawLine(
            color = RainColor,
            start = p(x, y),
            end = p(x - 3f, y + length),
            strokeWidth = 5f * unit,
            cap = StrokeCap.Round,
        )
    }

    private fun DrawScope.fallingDrop(x: Float, y: Float, length: Float, phase: Float, offset: Float) {
        val t = (phase + offset) % 1f
        val shiftY = t * 12f
        val alpha = 1f - 0.7f * t
        drawLine(
            color = RainColor.copy(alpha = alpha),
            start = p(x - shiftY * 0.25f, y + shiftY),
            end = p(x - 3f - shiftY * 0.25f, y + length + shiftY),
            strokeWidth = 5f * unit,
            cap = StrokeCap.Round,
        )
    }

    private fun DrawScope.snowflake(x: Float, y: Float) {
        drawSnowflake(x, y, SnowColor)
    }

    private fun DrawScope.fallingSnowflake(x: Float, y: Float, phase: Float, offset: Float) {
        val t = (phase + offset) % 1f
        val shiftY = t * 10f
        val sway = sin(t * 2f * PI.toFloat()) * 3f
        drawSnowflake(x + sway, y + shiftY, SnowColor.copy(alpha = 1f - 0.65f * t))
    }

    private fun DrawScope.drawSnowflake(x: Float, y: Float, color: Color) {
        val c = p(x, y)
        val len = 6.5f * unit
        val sw = 3.4f * unit
        for (i in 0 until 3) {
            val angle = Math.toRadians((i * 60 + 90).toDouble())
            val dx = cos(angle).toFloat() * len
            val dy = sin(angle).toFloat() * len
            drawLine(
                color = color,
                start = Offset(c.x - dx, c.y - dy),
                end = Offset(c.x + dx, c.y + dy),
                strokeWidth = sw,
                cap = StrokeCap.Round,
            )
        }
    }

    private fun DrawScope.bolt(alpha: Float = 1f) {
        val path = Path().apply {
            moveTo(p(54f, 60f).x, p(54f, 60f).y)
            lineTo(p(40f, 82f).x, p(40f, 82f).y)
            lineTo(p(51f, 82f).x, p(51f, 82f).y)
            lineTo(p(46f, 98f).x, p(46f, 98f).y)
            lineTo(p(64f, 74f).x, p(64f, 74f).y)
            lineTo(p(53f, 74f).x, p(53f, 74f).y)
            lineTo(p(60f, 60f).x, p(60f, 60f).y)
            close()
        }
        drawPath(path, BoltColor.copy(alpha = alpha))
    }
}

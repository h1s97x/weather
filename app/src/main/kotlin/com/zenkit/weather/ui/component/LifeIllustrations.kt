package com.zenkit.weather.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.zenkit.weather.domain.life.LifeIndexKind

/**
 * 生活指数插画：纯 Compose Canvas 绘制的扁平插画（衣服、防晒、温度计、洗车、运动、钓鱼、过敏）。
 */
@Composable
fun LifeIllustration(
    kind: LifeIndexKind,
    modifier: Modifier = Modifier.size(48.dp),
    dark: Boolean = false,
) {
    Canvas(modifier = modifier) {
        val unit = size.minDimension / 100f
        val ox = (size.width - unit * 100f) / 2f
        val oy = (size.height - unit * 100f) / 2f
        fun p(x: Float, y: Float) = Offset(ox + x * unit, oy + y * unit)
        val painter = LifePainter(unit, ::p, dark)
        with(painter) { draw(kind) }
    }
}

private class LifePainter(
    private val u: Float,
    private val p: (Float, Float) -> Offset,
    private val dark: Boolean,
) {
    // 深色模式下把浅色圆形底板压暗，避免在深色卡片上显得刺眼
    private fun backdrop(color: Color): Color =
        if (dark) lerp(color, Color(0xFF262C36), 0.6f) else color

    fun DrawScope.draw(kind: LifeIndexKind) {
        when (kind) {
            LifeIndexKind.DRESSING -> drawDressing()
            LifeIndexKind.SUNSCREEN -> drawSunscreen()
            LifeIndexKind.COLD -> drawCold()
            LifeIndexKind.CAR_WASH -> drawCarWash()
            LifeIndexKind.SPORT -> drawSport()
            LifeIndexKind.FISHING -> drawFishing()
            LifeIndexKind.ALLERGY -> drawAllergy()
        }
    }

    private fun DrawScope.drawDressing() {
        drawCircle(backdrop(Color(0xFFFFE7CC)), 46f * u, p(50f, 52f))
        val coat = Color(0xFFF08A3C)
        val path = Path().apply {
            moveTo(p(34f, 26f).x, p(34f, 26f).y)
            lineTo(p(40f, 22f).x, p(40f, 22f).y)
            lineTo(p(50f, 30f).x, p(50f, 30f).y)
            lineTo(p(60f, 22f).x, p(60f, 22f).y)
            lineTo(p(66f, 26f).x, p(66f, 26f).y)
            lineTo(p(78f, 38f).x, p(78f, 38f).y)
            lineTo(p(70f, 48f).x, p(70f, 48f).y)
            lineTo(p(66f, 44f).x, p(66f, 44f).y)
            lineTo(p(66f, 78f).x, p(66f, 78f).y)
            lineTo(p(34f, 78f).x, p(34f, 78f).y)
            lineTo(p(34f, 44f).x, p(34f, 44f).y)
            lineTo(p(30f, 48f).x, p(30f, 48f).y)
            lineTo(p(22f, 38f).x, p(22f, 38f).y)
            close()
        }
        drawPath(path, coat)
        drawLine(Color.White, p(50f, 30f), p(50f, 78f), 2.4f * u, StrokeCap.Round)
        for (i in 0 until 3) {
            drawCircle(Color.White, 2.6f * u, p(56f, 44f + i * 10f))
        }
        drawLine(Color(0xFFD9732A), p(36f, 60f), p(44f, 60f), 2.4f * u, StrokeCap.Round)
    }

    private fun DrawScope.drawSunscreen() {
        drawCircle(backdrop(Color(0xFFFFF3D6)), 46f * u, p(50f, 52f))
        val sun = Color(0xFFFFB300)
        drawCircle(sun, 17f * u, p(38f, 38f))
        for (i in 0 until 8) {
            val angle = Math.toRadians((i * 45).toDouble())
            val dx = kotlin.math.cos(angle).toFloat()
            val dy = kotlin.math.sin(angle).toFloat()
            drawLine(
                sun,
                Offset(p(38f, 38f).x + dx * 23f * u, p(38f, 38f).y + dy * 23f * u),
                Offset(p(38f, 38f).x + dx * 30f * u, p(38f, 38f).y + dy * 30f * u),
                3.4f * u,
                StrokeCap.Round,
            )
        }
        // 防晒霜软管
        drawRoundRect(Color(0xFF4A90E2), topLeft = p(58f, 52f), size = Size(26f * u, 34f * u), cornerRadius = CornerRadius(6f * u, 6f * u))
        drawRoundRect(Color(0xFF2F6FBF), topLeft = p(64f, 44f), size = Size(14f * u, 10f * u), cornerRadius = CornerRadius(3f * u, 3f * u))
        drawRoundRect(Color.White, topLeft = p(63f, 62f), size = Size(16f * u, 10f * u), cornerRadius = CornerRadius(3f * u, 3f * u))
    }

    private fun DrawScope.drawCold() {
        drawCircle(backdrop(Color(0xFFE3F0FB)), 46f * u, p(50f, 52f))
        val red = Color(0xFFE5534B)
        drawRoundRect(Color.White, topLeft = p(40f, 18f), size = Size(20f * u, 56f * u), cornerRadius = CornerRadius(10f * u, 10f * u))
        drawRoundRect(Color(0xFFD5DEE8), topLeft = p(40f, 18f), size = Size(20f * u, 56f * u), cornerRadius = CornerRadius(10f * u, 10f * u), style = Stroke(3.2f * u))
        drawCircle(red, 15f * u, p(50f, 74f))
        drawLine(red, p(50f, 54f), p(50f, 74f), 6f * u, StrokeCap.Round)
        for (i in 0 until 3) {
            drawLine(Color(0xFF9AA9BA), p(66f, 32f + i * 10f), p(76f, 32f + i * 10f), 2.6f * u, StrokeCap.Round)
        }
    }

    private fun DrawScope.drawCarWash() {
        drawCircle(backdrop(Color(0xFFE4F1F8)), 46f * u, p(50f, 52f))
        val blue = Color(0xFF4A90E2)
        drawRoundRect(blue, topLeft = p(18f, 52f), size = Size(64f * u, 22f * u), cornerRadius = CornerRadius(8f * u, 8f * u))
        drawRoundRect(Color(0xFF2F6FBF), topLeft = p(30f, 40f), size = Size(38f * u, 16f * u), cornerRadius = CornerRadius(8f * u, 8f * u))
        drawRoundRect(Color(0xFFCFE6F8), topLeft = p(35f, 44f), size = Size(12f * u, 9f * u), cornerRadius = CornerRadius(3f * u, 3f * u))
        drawRoundRect(Color(0xFFCFE6F8), topLeft = p(51f, 44f), size = Size(12f * u, 9f * u), cornerRadius = CornerRadius(3f * u, 3f * u))
        drawCircle(Color(0xFF33414F), 7f * u, p(32f, 75f))
        drawCircle(Color(0xFF33414F), 7f * u, p(68f, 75f))
        drawCircle(Color(0xFFBFE0F5), 4.2f * u, p(40f, 30f))
        drawCircle(Color(0xFFBFE0F5), 3.2f * u, p(56f, 25f))
        drawCircle(Color(0xFFBFE0F5), 3.6f * u, p(70f, 32f))
    }

    private fun DrawScope.drawSport() {
        drawCircle(backdrop(Color(0xFFE6F4E6)), 46f * u, p(50f, 52f))
        val green = Color(0xFF43A047)
        drawLine(green, p(30f, 52f), p(70f, 52f), 8f * u, StrokeCap.Round)
        drawRoundRect(Color(0xFF2E7D32), topLeft = p(20f, 34f), size = Size(12f * u, 36f * u), cornerRadius = CornerRadius(5f * u, 5f * u))
        drawRoundRect(Color(0xFF2E7D32), topLeft = p(12f, 42f), size = Size(8f * u, 20f * u), cornerRadius = CornerRadius(4f * u, 4f * u))
        drawRoundRect(Color(0xFF2E7D32), topLeft = p(68f, 34f), size = Size(12f * u, 36f * u), cornerRadius = CornerRadius(5f * u, 5f * u))
        drawRoundRect(Color(0xFF2E7D32), topLeft = p(80f, 42f), size = Size(8f * u, 20f * u), cornerRadius = CornerRadius(4f * u, 4f * u))
    }

    private fun DrawScope.drawFishing() {
        drawCircle(backdrop(Color(0xFFE3F1FB)), 46f * u, p(50f, 52f))
        val blue = Color(0xFF3D8FE0)
        drawOval(blue, topLeft = p(22f, 38f), size = Size(46f * u, 28f * u))
        val tail = Path().apply {
            moveTo(p(68f, 52f).x, p(68f, 52f).y)
            lineTo(p(84f, 38f).x, p(84f, 38f).y)
            lineTo(p(84f, 66f).x, p(84f, 66f).y)
            close()
        }
        drawPath(tail, blue)
        drawCircle(Color.White, 4f * u, p(32f, 48f))
        drawCircle(Color(0xFF22303F), 2.2f * u, p(32f, 48f))
        drawLine(Color(0xFFFFB300), p(78f, 20f), p(86f, 34f), 2.6f * u, StrokeCap.Round)
    }

    private fun DrawScope.drawAllergy() {
        drawCircle(backdrop(Color(0xFFFCE9F1)), 46f * u, p(50f, 52f))
        val pink = Color(0xFFEC6FA3)
        val center = p(50f, 44f)
        for (i in 0 until 5) {
            val angle = Math.toRadians((i * 72 - 90).toDouble())
            val cx = center.x + kotlin.math.cos(angle).toFloat() * 16f * u
            val cy = center.y + kotlin.math.sin(angle).toFloat() * 16f * u
            drawCircle(pink, 11f * u, Offset(cx, cy))
        }
        drawCircle(Color(0xFFFFD54F), 9f * u, center)
        drawLine(Color(0xFF43A047), p(50f, 56f), p(50f, 84f), 4f * u, StrokeCap.Round)
        drawOval(Color(0xFF66BB6A), topLeft = p(52f, 66f), size = Size(18f * u, 10f * u))
    }
}

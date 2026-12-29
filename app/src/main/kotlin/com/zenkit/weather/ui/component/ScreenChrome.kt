package com.zenkit.weather.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkit.weather.R
import com.zenkit.weather.ui.WeatherRadii
import com.zenkit.weather.ui.WeatherTheme

/**
 * 子页面统一顶栏：圆形玻璃返回键 + 大标题 + 可选右侧操作。
 */
@Composable
fun WeatherTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    val colors = WeatherTheme.colors
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction, pressedScale = 0.88f)
    val backLabel = stringResource(R.string.action_back)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 触控目标 48dp，内部圆形玻璃底 40dp
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .size(48.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .semantics { contentDescription = backLabel }
                .clickable(
                    interactionSource = interaction,
                    indication = androidx.compose.foundation.LocalIndication.current,
                    role = Role.Button,
                ) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onBack()
                },
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .size(40.dp)
                    .shadow(4.dp, CircleShape, ambientColor = colors.cardShadow, spotColor = colors.cardShadow)
                    .clip(CircleShape)
                    .background(colors.cardElevated)
                    .border(1.dp, colors.cardBorderElevated, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                BackChevron(color = colors.cardText)
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.sp,
            color = colors.cardText,
        )
        action?.invoke()
    }
}

@Composable
private fun BackChevron(color: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val path = Path().apply {
            moveTo(size.width * 0.64f, size.height * 0.16f)
            lineTo(size.width * 0.32f, size.height * 0.5f)
            lineTo(size.width * 0.64f, size.height * 0.84f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(
                width = size.minDimension * 0.13f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}

/**
 * 天气统一卡片：大圆角 + 柔和阴影 + 描边。
 * [elevated] 为 true 时用于浅色/深色实体背景页面（城市管理、设置、多日详情），
 * 为 false 时用于主页透出天空渐变的玻璃卡片。
 */
@Composable
fun WeatherCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = WeatherTheme.colors
    val shape = WeatherRadii.Card
    val container = if (elevated) colors.cardElevated else colors.card
    val borderColor = if (elevated) colors.cardBorderElevated else colors.cardBorder
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (elevated) 6.dp else 12.dp,
                shape = shape,
                ambientColor = colors.cardShadow,
                spotColor = colors.cardShadow,
            )
            .clip(shape)
            .background(container)
            .border(1.dp, borderColor, shape)
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun WeatherSectionLabel(text: String, modifier: Modifier = Modifier) {
    val colors = WeatherTheme.colors
    Text(
        text = text,
        modifier = modifier.padding(top = 6.dp, bottom = 2.dp, start = 4.dp),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.4.sp,
        color = colors.cardMuted,
    )
}

package com.example.joyit.core.designsystem.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyTheme

/** Four small bars that dance while [playing] and rest low when paused. */
@Composable
fun EqualizerBars(
    playing: Boolean,
    modifier: Modifier = Modifier,
    color: Color = if (JoyTheme.colors.isLight) JoyTheme.colors.accentStart else JoyTheme.colors.accentEnd,
    barsSize: Dp = 22.dp,
) {
    val transition = rememberInfiniteTransition(label = "equalizer")
    val bars = (0 until 4).map { index ->
        transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 420 + index * 110, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "bar$index",
        )
    }
    Canvas(modifier = modifier.size(barsSize)) {
        val barWidth = this.size.width / 7f
        bars.forEachIndexed { index, state ->
            val fraction = if (playing) state.value else 0.3f
            val barHeight = this.size.height * fraction
            drawRoundRect(
                color = color,
                topLeft = Offset(index * 2f * barWidth, (this.size.height - barHeight) / 2f),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f),
            )
        }
    }
}
package com.example.joyit.core.designsystem.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme

/** Soft theme-tinted indeterminate line shown only if playback stalls >700ms. */
@Composable
fun GlassBufferingIndicator(
    modifier: Modifier = Modifier,
    height: Dp = JoyDimensions.BufferIndicatorHeight,
) {
    val colors = JoyTheme.colors
    val transition = rememberInfiniteTransition(label = "buffering")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_150, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "bufferingPhase",
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clipToBounds(),
    ) {
        val segment = size.width * 0.28f
        val x = -segment + (size.width + segment) * phase
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    colors.accentStart.copy(alpha = 0.55f),
                    colors.accentEnd.copy(alpha = 0.72f),
                    Color.Transparent,
                ),
                startX = x,
                endX = x + segment,
            ),
            topLeft = Offset(x, 0f),
            size = Size(segment, size.height),
        )
    }
}
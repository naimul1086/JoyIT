package com.example.joyit.core.designsystem.nothing

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyTheme

/** Signature Nothing OS dot-matrix segmented progress bar. */
@Composable
fun NothingProgressIndicator(
    progress: Float,
    modifier: Modifier = Modifier,
    buffered: Float = 0f,
    height: Dp = 4.dp,
    activeColor: Color = JoyTheme.colors.progressActive,
    trackColor: Color = JoyTheme.colors.nothingDot,
    bufferColor: Color = JoyTheme.colors.bufferTrack,
) {
    val colors = JoyTheme.colors
    val isDarkOverlay = trackColor != colors.progressTrack &&
            trackColor != colors.neuInset &&
            trackColor != colors.nothingDot &&
            trackColor.luminance() > 0.7f
    val resolvedTrack = when {
        isDarkOverlay -> Color.White.copy(alpha = trackColor.alpha.coerceAtLeast(0.36f))
        trackColor == colors.progressTrack || trackColor == colors.neuInset -> colors.nothingDot.copy(alpha = 0.65f)
        else -> trackColor.copy(alpha = trackColor.alpha.coerceAtLeast(0.48f))
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
    ) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val played = progress.coerceIn(0f, 1f)
        val bufferedFraction = buffered.coerceIn(0f, 1f)
        val dotR = (size.height * 0.45f).coerceIn(1.3.dp.toPx(), 2.8.dp.toPx())
        val step = (dotR * 3.1f).coerceAtLeast(5.2.dp.toPx())
        val count = ((size.width - dotR * 2f) / step).toInt().coerceAtLeast(2)
        val actualStep = (size.width - dotR * 2f) / (count - 1).coerceAtLeast(1)
        val cy = size.height * 0.5f

        for (i in 0 until count) {
            val frac = i.toFloat() / (count - 1).coerceAtLeast(1)
            val cx = dotR + i * actualStep
            val dotColor = when {
                played > 0f && frac <= played -> activeColor
                bufferedFraction > 0f && frac <= bufferedFraction -> bufferColor
                else -> resolvedTrack
            }
            drawCircle(
                color = dotColor,
                radius = if (frac <= played && played > 0f) dotR * 1.12f else dotR * 0.86f,
                center = Offset(cx, cy),
            )
        }
    }
}
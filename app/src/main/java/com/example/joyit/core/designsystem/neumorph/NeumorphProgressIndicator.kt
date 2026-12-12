package com.example.joyit.core.designsystem.neumorph

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyTheme

/** Clean Solid Neumorph progress bar (smooth flat track, ZERO inner shadows). */
@Composable
fun NeumorphProgressIndicator(
    progress: Float,
    modifier: Modifier = Modifier,
    buffered: Float = 0f,
    height: Dp = 4.dp,
    activeColor: Color = JoyTheme.colors.accentEnd,
    trackColor: Color = JoyTheme.colors.dividerPrimary,
    bufferColor: Color = JoyTheme.colors.bufferTrack,
    activeStartColor: Color? = JoyTheme.colors.accentStart,
) {
    val colors = JoyTheme.colors
    val resolvedTrack = if (trackColor == colors.progressTrack || trackColor == colors.neuInset) {
        if (colors.isLight) colors.neuShadowDark.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.14f)
    } else {
        trackColor
    }
    val clipPathObj = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
    ) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val h = size.height
        val corner = CornerRadius(h / 2f, h / 2f)
        val played = progress.coerceIn(0f, 1f)
        val bufferedFraction = buffered.coerceIn(0f, 1f)
        val startColor = activeStartColor ?: activeColor

        clipPathObj.reset()
        clipPathObj.addRoundRect(RoundRect(0f, 0f, size.width, h, corner))

        clipPath(clipPathObj) {
            drawRect(color = resolvedTrack)
            if (bufferedFraction > 0f) {
                val bufW = (size.width * bufferedFraction).coerceAtLeast(h.coerceAtMost(size.width))
                drawRoundRect(
                    color = bufferColor,
                    topLeft = Offset.Zero,
                    size = Size(bufW, h),
                    cornerRadius = corner,
                )
            }
            if (played > 0f) {
                val fillW = (size.width * played).coerceAtLeast(h.coerceAtMost(size.width))
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(startColor, activeColor),
                        startX = 0f,
                        endX = size.width.coerceAtLeast(1f),
                    ),
                    topLeft = Offset.Zero,
                    size = Size(fillW, h),
                    cornerRadius = corner,
                )
            }
        }
    }
}
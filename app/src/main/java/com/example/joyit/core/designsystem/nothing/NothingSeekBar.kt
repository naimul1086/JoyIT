package com.example.joyit.core.designsystem.nothing

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyTheme

/** Signature Nothing OS dot-matrix seekbar with concentric geometric thumb. */
@Composable
fun NothingSeekBar(
    progress: Float,
    buffered: Float,
    onSeekPreview: (Float) -> Unit,
    onSeekCommit: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    activeColor: Color = JoyTheme.colors.progressActive,
    trackColor: Color = JoyTheme.colors.nothingDot,
    bufferColor: Color = JoyTheme.colors.bufferTrack,
    trackHeight: Dp = 5.dp,
) {
    val colors = JoyTheme.colors
    val latestPreview by rememberUpdatedState(onSeekPreview)
    val latestCommit by rememberUpdatedState(onSeekCommit)

    val isDarkOverlay = trackColor != colors.progressTrack &&
            trackColor != colors.nothingDot &&
            trackColor.luminance() > 0.7f &&
            trackColor.alpha < 0.55f

    var dragging by remember { mutableStateOf(false) }
    var lastFraction by remember { mutableFloatStateOf(0f) }

    val animatedTrackHeight by animateDpAsState(
        targetValue = if (dragging) trackHeight + 1.5.dp else trackHeight,
        label = "nothingSeekTrackHeight",
    )
    val thumbRadius by animateDpAsState(
        targetValue = if (dragging) 9.dp else 7.dp,
        label = "nothingSeekThumb",
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .semantics { contentDescription = "Seek bar" }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val fraction = (offset.x / size.width).coerceIn(0f, 1f)
                    latestPreview(fraction)
                    latestCommit(fraction)
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        lastFraction = (offset.x / size.width).coerceIn(0f, 1f)
                        latestPreview(lastFraction)
                    },
                    onDragEnd = {
                        dragging = false
                        latestCommit(lastFraction)
                    },
                    onDragCancel = { dragging = false },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        lastFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                        latestPreview(lastFraction)
                    },
                )
            },
    ) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val barHeight = animatedTrackHeight.toPx()
        val cy = size.height * 0.5f
        val played = progress.coerceIn(0f, 1f)
        val bufferedFraction = buffered.coerceIn(0f, 1f)
        val activeX = size.width * played

        // Pure Nothing OS dot-matrix track across the full width
        val baseDotR = (barHeight * 0.36f).coerceIn(1.5.dp.toPx(), 2.6.dp.toPx())
        val step = (baseDotR * 3.1f).coerceAtLeast(6.2.dp.toPx())
        val startMargin = baseDotR * 1.2f
        val usableWidth = (size.width - startMargin * 2f).coerceAtLeast(1f)
        val count = (usableWidth / step).toInt().coerceAtLeast(2)
        val actualStep = usableWidth / (count - 1).coerceAtLeast(1)

        val unplayedColor = when {
            isDarkOverlay -> Color.White.copy(alpha = 0.38f)
            trackColor == colors.progressTrack -> colors.nothingDot.copy(alpha = 0.72f)
            else -> trackColor.copy(alpha = trackColor.alpha.coerceAtLeast(0.45f))
        }
        val resolvedBufferColor = if (isDarkOverlay) {
            Color.White.copy(alpha = 0.62f)
        } else {
            bufferColor.copy(alpha = 0.78f)
        }

        for (i in 0 until count) {
            val frac = i.toFloat() / (count - 1).coerceAtLeast(1)
            val cx = startMargin + i * actualStep
            val isPlayedDot = played > 0f && frac <= played
            val isBufferedDot = !isPlayedDot && bufferedFraction > 0f && frac <= bufferedFraction
            val dotColor = when {
                isPlayedDot -> activeColor
                isBufferedDot -> resolvedBufferColor
                else -> unplayedColor
            }
            val dotRadius = when {
                isPlayedDot -> baseDotR * 1.16f
                isBufferedDot -> baseDotR * 0.96f
                else -> baseDotR * 0.86f
            }
            drawCircle(
                color = dotColor,
                radius = dotRadius,
                center = Offset(cx, cy),
            )
        }

        // Sharp concentric geometric thumb
        val r = thumbRadius.toPx()
        val thumbCenter = Offset(
            x = activeX.coerceIn(r, (size.width - r).coerceAtLeast(r)),
            y = cy,
        )
        drawCircle(
            color = if (isDarkOverlay) Color(0xFF141418) else colors.nothingSurface,
            radius = r,
            center = thumbCenter,
        )
        drawCircle(
            color = activeColor,
            radius = r,
            center = thumbCenter,
            style = Stroke(width = 1.6.dp.toPx()),
        )
        drawCircle(
            color = activeColor,
            radius = r * 0.44f,
            center = thumbCenter,
        )
    }
}
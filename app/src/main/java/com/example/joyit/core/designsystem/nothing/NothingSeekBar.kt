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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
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
        val barHeight = animatedTrackHeight.toPx()
        val cy = size.height * 0.5f
        val played = progress.coerceIn(0f, 1f)
        val bufferedFraction = buffered.coerceIn(0f, 1f)
        val activeX = size.width * played

        // Dotted unplayed track across full width
        val dotR = (barHeight * 0.36f).coerceIn(1.3.dp.toPx(), 2.4.dp.toPx())
        val step = 6.5.dp.toPx()
        var x = dotR
        while (x <= size.width - dotR) {
            val frac = x / size.width.coerceAtLeast(1f)
            if (frac > played) {
                val c = if (frac <= bufferedFraction) bufferColor else trackColor.copy(alpha = 0.55f)
                drawCircle(color = c, radius = dotR, center = Offset(x, cy))
            }
            x += step
        }

        // Crisp solid played bar
        if (played > 0f) {
            val r = CornerRadius(barHeight * 0.5f, barHeight * 0.5f)
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(0f, cy - barHeight * 0.5f),
                size = Size(activeX.coerceAtLeast(barHeight), barHeight),
                cornerRadius = r,
            )
        }

        // Sharp concentric geometric thumb
        val r = thumbRadius.toPx()
        val thumbCenter = Offset(
            x = activeX.coerceIn(r, (size.width - r).coerceAtLeast(r)),
            y = cy,
        )
        drawCircle(
            color = colors.nothingSurface,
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
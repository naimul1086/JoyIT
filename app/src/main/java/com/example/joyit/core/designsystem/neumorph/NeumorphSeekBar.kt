package com.example.joyit.core.designsystem.neumorph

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
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyTheme

/** Solid Neumorph seekbar (clean smooth track, raised circular thumb, ZERO inner shadows). */
@Composable
fun NeumorphSeekBar(
    progress: Float,
    buffered: Float,
    onSeekPreview: (Float) -> Unit,
    onSeekCommit: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    activeColor: Color = JoyTheme.colors.progressActive,
    trackColor: Color = JoyTheme.colors.progressTrack,
    bufferColor: Color = JoyTheme.colors.bufferTrack,
    activeStartColor: Color? = null,
    trackHeight: Dp = 6.dp,
) {
    val colors = JoyTheme.colors
    val latestPreview by rememberUpdatedState(onSeekPreview)
    val latestCommit by rememberUpdatedState(onSeekCommit)
    val startCol = activeStartColor ?: if (activeColor == colors.accentEnd || activeColor == colors.progressActive) {
        colors.accentStart
    } else {
        lerp(activeColor, Color.White, 0.22f)
    }
    val cleanTrackColor = if (trackColor == colors.progressTrack || trackColor == colors.neuInset) {
        if (colors.isLight) colors.neuShadowDark.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.16f)
    } else {
        trackColor
    }

    var dragging by remember { mutableStateOf(false) }
    var lastFraction by remember { mutableFloatStateOf(0f) }

    val animatedTrackHeight by animateDpAsState(
        targetValue = if (dragging) trackHeight + 1.5.dp else trackHeight,
        label = "neuSeekTrackHeight",
    )
    val thumbRadius by animateDpAsState(
        targetValue = if (dragging) 8.5.dp else 6.8.dp,
        label = "neuSeekThumb",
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
        val radius = CornerRadius(barHeight / 2f, barHeight / 2f)
        val top = (size.height - barHeight) / 2f
        val played = progress.coerceIn(0f, 1f)
        val bufferedFraction = buffered.coerceIn(0f, 1f)

        val trackPath = Path().apply {
            addRoundRect(
                RoundRect(left = 0f, top = top, right = size.width, bottom = top + barHeight, cornerRadius = radius),
            )
        }

        drawPath(path = trackPath, color = cleanTrackColor)

        clipPath(trackPath) {
            if (bufferedFraction > 0f) {
                drawRect(
                    color = bufferColor,
                    topLeft = Offset(0f, top),
                    size = Size(size.width * bufferedFraction, barHeight),
                )
            }
            if (played > 0f) {
                val activeWidth = size.width * played
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(startCol, activeColor),
                        startX = 0f,
                        endX = activeWidth.coerceAtLeast(1f),
                    ),
                    topLeft = Offset(0f, top),
                    size = Size(activeWidth, barHeight),
                )
            }
        }

        val r = thumbRadius.toPx()
        val thumbCenter = Offset(
            x = (size.width * played).coerceIn(r, (size.width - r).coerceAtLeast(r)),
            y = size.height / 2f,
        )

        drawCircle(
            color = colors.neuShadowDark.copy(alpha = if (colors.isLight) 0.28f else 0.62f),
            radius = r * 1.04f,
            center = Offset(thumbCenter.x + 1.5.dp.toPx(), thumbCenter.y + 2.dp.toPx()),
        )
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(
                    lerp(colors.neuSurface, Color.White, if (colors.isLight) 0.65f else 0.16f),
                    colors.neuSurface,
                ),
                start = Offset(thumbCenter.x - r, thumbCenter.y - r),
                end = Offset(thumbCenter.x + r, thumbCenter.y + r),
            ),
            radius = r,
            center = thumbCenter,
        )
        drawCircle(
            color = Color.White.copy(alpha = if (colors.isLight) 0.72f else 0.18f),
            radius = r,
            center = thumbCenter,
            style = Stroke(width = 0.8.dp.toPx()),
        )
        drawCircle(
            color = activeColor,
            radius = r * 0.46f,
            center = thumbCenter,
        )
    }
}
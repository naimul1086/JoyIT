package com.example.joyit.core.designsystem.components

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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyTheme

/** Theme-synced seek bar: clean matte groove in Neumorph, hairline flat track in Nothing UI, crystal tube in Liquid Glass. */
@Composable
fun GlassSeekBar(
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
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val isGlass = !isNeumorph && !isNothing

    // Detects dark video overlays / dark surfaces even when the active app theme is Light.
    val isDarkOverlay = trackColor != colors.progressTrack &&
            trackColor.luminance() > 0.7f &&
            trackColor.alpha < 0.55f
    val onDarkBackdrop = !colors.isLight || isDarkOverlay

    val latestPreview by rememberUpdatedState(onSeekPreview)
    val latestCommit by rememberUpdatedState(onSeekCommit)

    val startCol = activeStartColor ?: if (activeColor == colors.accentEnd || activeColor == colors.progressActive) {
        colors.accentStart
    } else {
        lerp(activeColor, Color.White, 0.22f)
    }

    var dragging by remember { mutableStateOf(false) }
    var lastFraction by remember { mutableFloatStateOf(0f) }

    val animatedTrackHeight by animateDpAsState(
        targetValue = if (dragging) trackHeight + 1.5.dp else trackHeight,
        label = "seekTrackHeight",
    )
    val thumbRadius by animateDpAsState(
        targetValue = if (dragging) 8.5.dp else 6.8.dp,
        label = "seekThumb",
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .semantics { contentDescription = "Seek bar" }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onTap = { offset ->
                        latestCommit((offset.x / size.width).coerceIn(0f, 1f))
                    },
                )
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
                RoundRect(
                    left = 0f,
                    top = top,
                    right = size.width,
                    bottom = top + barHeight,
                    cornerRadius = radius,
                ),
            )
        }

        // 1. Track groove
        when {
            isNothing -> {
                val baseTrack = if (trackColor != colors.progressTrack) {
                    trackColor
                } else {
                    colors.nothingBorder.copy(alpha = if (colors.isLight) 0.24f else 0.30f)
                }
                drawPath(path = trackPath, color = baseTrack)
            }

            isNeumorph -> {
                val grooveColor = if (trackColor != colors.progressTrack) {
                    trackColor
                } else if (colors.isLight) {
                    colors.neuShadowDark.copy(alpha = 0.28f)
                } else {
                    Color.White.copy(alpha = 0.14f)
                }
                drawPath(path = trackPath, color = grooveColor)
            }

            else -> {
                val trackTopColor = lerp(trackColor, Color.White, 0.16f)
                    .copy(alpha = (trackColor.alpha + 0.06f).coerceIn(0.14f, 0.40f))
                val trackBottomColor = trackColor.copy(alpha = trackColor.alpha.coerceIn(0.10f, 0.32f))
                drawPath(
                    path = trackPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(trackTopColor, trackBottomColor),
                        startY = top,
                        endY = (top + barHeight).coerceAtLeast(top + 1f),
                    ),
                )
            }
        }

        // 2. Buffered + active fill clipped cleanly inside the track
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
                if (isNothing) {
                    drawRect(
                        color = activeColor,
                        topLeft = Offset(0f, top),
                        size = Size(activeWidth, barHeight),
                    )
                } else {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(startCol, activeColor),
                            startX = 0f,
                            endX = activeWidth.coerceAtLeast(1f),
                        ),
                        topLeft = Offset(0f, top),
                        size = Size(activeWidth, barHeight),
                    )
                    if (isGlass) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.42f),
                                    Color.Transparent,
                                ),
                                startY = top,
                                endY = (top + barHeight * 0.62f).coerceAtLeast(top + 1f),
                            ),
                            topLeft = Offset(0f, top),
                            size = Size(activeWidth, barHeight * 0.62f),
                        )
                    }
                }
            }
        }

        // 3. Rim border (Nothing hairline & Liquid Glass rim)
        if (isNothing) {
            drawRoundRect(
                color = colors.nothingBorder.copy(alpha = if (isDarkOverlay) 0.36f else 0.55f),
                topLeft = Offset(0f, top),
                size = Size(size.width, barHeight),
                cornerRadius = radius,
                style = Stroke(width = 0.9.dp.toPx()),
            )
        } else if (isGlass) {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (enabled) 0.52f else 0.22f),
                        Color.White.copy(alpha = 0.14f),
                    ),
                    startY = top,
                    endY = (top + barHeight).coerceAtLeast(top + 1f),
                ),
                topLeft = Offset(0f, top),
                size = Size(size.width, barHeight),
                cornerRadius = radius,
                style = Stroke(width = 0.85.dp.toPx()),
            )
        }

        // 4. Thumb knob
        val r = thumbRadius.toPx()
        val thumbCenter = Offset(
            x = (size.width * played).coerceIn(r, (size.width - r).coerceAtLeast(r)),
            y = size.height / 2f,
        )

        when {
            isNothing -> {
                val knobColor = if (isDarkOverlay) Color(0xFFF5F5F7) else colors.nothingSurface
                drawCircle(
                    color = knobColor,
                    radius = r,
                    center = thumbCenter,
                )
                drawCircle(
                    color = colors.nothingBorder.copy(alpha = if (isDarkOverlay) 0.45f else 0.85f),
                    radius = r,
                    center = thumbCenter,
                    style = Stroke(width = 1.dp.toPx()),
                )
                drawCircle(
                    color = activeColor,
                    radius = r * 0.44f,
                    center = thumbCenter,
                )
            }

            isNeumorph -> {
                // Soft diffused ambient shadow — zero hard offset ring / double shadow
                val shadowRadius = (r * 1.45f).coerceAtLeast(1f)
                val shadowCenter = if (onDarkBackdrop) {
                    thumbCenter
                } else {
                    Offset(thumbCenter.x, thumbCenter.y + 0.9.dp.toPx())
                }
                val shadowTint = if (onDarkBackdrop) Color.Black else colors.neuShadowDark
                val shadowPeakAlpha = if (onDarkBackdrop) 0.34f else 0.32f
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to shadowTint.copy(alpha = shadowPeakAlpha),
                        0.68f to shadowTint.copy(alpha = shadowPeakAlpha * 0.32f),
                        1.0f to Color.Transparent,
                        center = shadowCenter,
                        radius = shadowRadius,
                    ),
                    radius = shadowRadius,
                    center = shadowCenter,
                )

                val knobSurface = if (isDarkOverlay && colors.isLight) {
                    Color(0xFFF4F5F7)
                } else {
                    colors.neuSurface
                }
                val knobHighlight = if (isDarkOverlay && colors.isLight) {
                    Color.White
                } else {
                    lerp(colors.neuSurface, colors.neuShadowLight, if (colors.isLight) 0.32f else 0.14f)
                }

                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(knobHighlight, knobSurface),
                        start = Offset(thumbCenter.x - r, thumbCenter.y - r),
                        end = Offset(thumbCenter.x + r, thumbCenter.y + r),
                    ),
                    radius = r,
                    center = thumbCenter,
                )
                drawCircle(
                    color = if (onDarkBackdrop) {
                        Color.White.copy(alpha = if (colors.isLight) 0.55f else 0.16f)
                    } else {
                        colors.neuShadowLight.copy(alpha = 0.65f)
                    },
                    radius = r,
                    center = thumbCenter,
                    style = Stroke(width = 0.75.dp.toPx()),
                )
                drawCircle(
                    color = activeColor,
                    radius = r * 0.44f,
                    center = thumbCenter,
                )
            }

            else -> {
                // Soft outer halo + smooth diffused shadow + crystal droplet orb
                drawCircle(
                    color = activeColor.copy(alpha = if (dragging) 0.34f else 0.18f),
                    radius = r * 1.55f,
                    center = thumbCenter,
                )
                val glassShadowRadius = (r * 1.38f).coerceAtLeast(1f)
                val glassShadowCenter = Offset(thumbCenter.x, thumbCenter.y + 0.8.dp.toPx())
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to Color.Black.copy(alpha = 0.24f),
                        0.68f to Color.Black.copy(alpha = 0.08f),
                        1.0f to Color.Transparent,
                        center = glassShadowCenter,
                        radius = glassShadowRadius,
                    ),
                    radius = glassShadowRadius,
                    center = glassShadowCenter,
                )
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.96f),
                            lerp(activeColor, Color.White, 0.42f).copy(alpha = 0.84f),
                        ),
                        start = Offset(thumbCenter.x - r, thumbCenter.y - r),
                        end = Offset(thumbCenter.x + r, thumbCenter.y + r),
                    ),
                    radius = r,
                    center = thumbCenter,
                )
                drawCircle(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.96f),
                            Color.White.copy(alpha = 0.36f),
                        ),
                        startY = thumbCenter.y - r,
                        endY = thumbCenter.y + r,
                    ),
                    radius = r,
                    center = thumbCenter,
                    style = Stroke(width = 1.dp.toPx()),
                )
                drawCircle(
                    color = activeColor,
                    radius = r * 0.46f,
                    center = thumbCenter,
                )
            }
        }
    }
}
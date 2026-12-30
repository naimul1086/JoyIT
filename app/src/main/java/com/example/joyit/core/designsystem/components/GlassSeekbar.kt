package com.example.joyit.core.designsystem.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.nothing.NothingSeekBar
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.data.local.PlayerControlsStore
import com.example.joyit.data.local.SeekBarStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Theme-synced seek bar:
 * - For playback progress (`isPlaybackProgress = true` or explicit `styleOverride`), follows the user's
 *   selected [SeekBarStyle] (`Classic`, `Wavy`, `Fluid Wave`, `Waveform`, `Shimmer`).
 * - For utility sliders (EQ, Volume, Voice Boost), keeps the crisp classic groove.
 */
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
    isPlaybackProgress: Boolean = false,
    isPlaying: Boolean = true,
    styleOverride: SeekBarStyle? = null,
) {
    val context = LocalContext.current
    val colors = JoyTheme.colors
    remember(context) { PlayerControlsStore.ensureLoaded(context) }
    val controlPrefs by PlayerControlsStore.prefs.collectAsState()
    val effectiveStyle = styleOverride ?: if (isPlaybackProgress) controlPrefs.seekBarStyle else SeekBarStyle.CLASSIC

    if (colors.isNothing && effectiveStyle == SeekBarStyle.CLASSIC) {
        NothingSeekBar(
            progress = progress,
            buffered = buffered,
            onSeekPreview = onSeekPreview,
            onSeekCommit = onSeekCommit,
            modifier = modifier,
            enabled = enabled,
            activeColor = activeColor,
            trackColor = trackColor,
            bufferColor = bufferColor,
            trackHeight = trackHeight,
        )
        return
    }

    val startCol = activeStartColor ?: if (activeColor == colors.accentEnd || activeColor == colors.progressActive) {
        colors.accentStart
    } else {
        lerp(activeColor, Color.White, 0.22f)
    }

    if (effectiveStyle != SeekBarStyle.CLASSIC) {
        StyledAnimatedSeekBar(
            style = effectiveStyle,
            progress = progress,
            buffered = buffered,
            isPlaying = isPlaying,
            enabled = enabled,
            activeColor = activeColor,
            startColor = startCol,
            trackColor = trackColor,
            bufferColor = bufferColor,
            onSeekPreview = onSeekPreview,
            onSeekCommit = onSeekCommit,
            modifier = modifier,
        )
        return
    }

    val isNeumorph = colors.isNeumorph
    val isGlass = !isNeumorph

    // Detects dark video overlays / dark surfaces even when the active app theme is Light.
    val isDarkOverlay = trackColor != colors.progressTrack &&
            trackColor.luminance() > 0.7f &&
            trackColor.alpha < 0.55f
    val onDarkBackdrop = !colors.isLight || isDarkOverlay

    val latestPreview by rememberUpdatedState(onSeekPreview)
    val latestCommit by rememberUpdatedState(onSeekCommit)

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

        // 3. Rim border (Liquid Glass frosted rim)
        if (isGlass) {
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
            isNeumorph -> {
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

/**
 * Interactive animated seek bar implementing Wavy, Fluid Wave, Waveform, and Shimmer styles.
 */
@Composable
private fun StyledAnimatedSeekBar(
    style: SeekBarStyle,
    progress: Float,
    buffered: Float,
    isPlaying: Boolean,
    enabled: Boolean,
    activeColor: Color,
    startColor: Color,
    trackColor: Color,
    bufferColor: Color,
    onSeekPreview: (Float) -> Unit,
    onSeekCommit: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val latestPreview by rememberUpdatedState(onSeekPreview)
    val latestCommit by rememberUpdatedState(onSeekCommit)
    var dragging by remember { mutableStateOf(false) }
    var lastFraction by remember { mutableFloatStateOf(0f) }

    val phase = if (isPlaying || dragging) {
        val transition = rememberInfiniteTransition(label = "seekAnim")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2_400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "seekPhase",
        ).value
    } else {
        0.8f
    }

    val shimmerFrac = if (style == SeekBarStyle.SHIMMER && (isPlaying || dragging)) {
        val transition = rememberInfiniteTransition(label = "seekShimmer")
        transition.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1_800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "shimmerPos",
        ).value
    } else {
        -1f
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .semantics { contentDescription = "Seek bar" }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    latestCommit((offset.x / size.width).coerceIn(0f, 1f))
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
        drawStyledSeekTrack(
            style = style,
            played = progress.coerceIn(0f, 1f),
            buffered = buffered.coerceIn(0f, 1f),
            phase = phase,
            shimmerFrac = shimmerFrac,
            activeColor = activeColor,
            startColor = startColor,
            trackColor = trackColor,
            bufferColor = bufferColor,
            dragging = dragging,
        )
    }
}

/**
 * Live non-interactive preview bar for Settings screen so users see each progress bar animation
 * moving in real time before selecting it.
 */
@Composable
fun SeekBarStylePreview(
    style: SeekBarStyle,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val startCol = if (colors.isLight) colors.accentStart else lerp(accent, Color.White, 0.25f)
    val trackCol = colors.textSecondary.copy(alpha = if (colors.isLight) 0.24f else 0.28f)
    val transition = rememberInfiniteTransition(label = "previewSeek")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2_200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "previewPhase",
    )
    val shimmerFrac by transition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "previewShimmer",
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp),
    ) {
        drawStyledSeekTrack(
            style = style,
            played = 0.60f,
            buffered = 0.78f,
            phase = phase,
            shimmerFrac = shimmerFrac,
            activeColor = accent,
            startColor = startCol,
            trackColor = trackCol,
            bufferColor = accent.copy(alpha = 0.20f),
            dragging = false,
        )
    }
}

private fun DrawScope.drawStyledSeekTrack(
    style: SeekBarStyle,
    played: Float,
    buffered: Float,
    phase: Float,
    shimmerFrac: Float,
    activeColor: Color,
    startColor: Color,
    trackColor: Color,
    bufferColor: Color,
    dragging: Boolean,
) {
    val midY = size.height / 2f
    val activeX = (size.width * played).coerceIn(0f, size.width)
    val thumbH = if (dragging) 20.dp.toPx() else 15.dp.toPx()
    val thumbW = if (dragging) 4.dp.toPx() else 3.dp.toPx()

    when (style) {
        SeekBarStyle.CLASSIC -> {
            val barH = 5.5.dp.toPx()
            val top = midY - barH / 2f
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(0f, top),
                size = Size(size.width, barH),
                cornerRadius = CornerRadius(barH / 2f, barH / 2f),
            )
            if (activeX > 0f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(startColor, activeColor), 0f, activeX.coerceAtLeast(1f)),
                    topLeft = Offset(0f, top),
                    size = Size(activeX, barH),
                    cornerRadius = CornerRadius(barH / 2f, barH / 2f),
                )
            }
            val r = 6.5.dp.toPx()
            drawCircle(color = activeColor.copy(alpha = 0.24f), radius = r * 1.45f, center = Offset(activeX.coerceIn(r, (size.width - r).coerceAtLeast(r)), midY))
            drawCircle(color = Color.White, radius = r, center = Offset(activeX.coerceIn(r, (size.width - r).coerceAtLeast(r)), midY))
            drawCircle(color = activeColor, radius = r * 0.48f, center = Offset(activeX.coerceIn(r, (size.width - r).coerceAtLeast(r)), midY))
        }

        SeekBarStyle.WAVY -> {
            val unplayedH = 2.6.dp.toPx()
            if (buffered > played) {
                drawLine(
                    color = bufferColor,
                    start = Offset(activeX, midY),
                    end = Offset(size.width * buffered, midY),
                    strokeWidth = unplayedH,
                    cap = StrokeCap.Round,
                )
            }
            drawLine(
                color = trackColor,
                start = Offset(activeX, midY),
                end = Offset(size.width, midY),
                strokeWidth = unplayedH,
                cap = StrokeCap.Round,
            )
            if (activeX > 2f) {
                val amp = 4.5.dp.toPx()
                val wavelength = 30.dp.toPx()
                val path = Path()
                val step = 2.dp.toPx()
                var x = 0f
                var first = true
                while (x <= activeX) {
                    val y = midY + sin((x / wavelength) * (2f * PI.toFloat()) - phase) * amp
                    if (first) {
                        path.moveTo(x, y)
                        first = false
                    } else {
                        path.lineTo(x, y)
                    }
                    x += step
                }
                val endY = midY + sin((activeX / wavelength) * (2f * PI.toFloat()) - phase) * amp
                path.lineTo(activeX, endY)
                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(listOf(startColor, activeColor), 0f, activeX.coerceAtLeast(1f)),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
            drawRoundRect(
                color = activeColor,
                topLeft = Offset((activeX - thumbW / 2f).coerceIn(0f, (size.width - thumbW).coerceAtLeast(0f)), midY - thumbH / 2f),
                size = Size(thumbW, thumbH),
                cornerRadius = CornerRadius(thumbW / 2f, thumbW / 2f),
            )
        }

        SeekBarStyle.FLUID_WAVE -> {
            // Dual intertwined sine ribbon waves (matching reference Fluid Wave style)
            val unplayedH = 2.2.dp.toPx()
            if (buffered > played) {
                drawLine(
                    color = bufferColor,
                    start = Offset(activeX, midY),
                    end = Offset(size.width * buffered, midY),
                    strokeWidth = unplayedH,
                    cap = StrokeCap.Round,
                )
            }
            drawLine(
                color = trackColor,
                start = Offset(activeX, midY),
                end = Offset(size.width, midY),
                strokeWidth = unplayedH,
                cap = StrokeCap.Round,
            )
            if (activeX > 2f) {
                val amp = 5.6.dp.toPx()
                val wavelength = 34.dp.toPx()
                val step = 2.dp.toPx()
                val wave1 = Path()
                val wave2 = Path()
                var x = 0f
                var first = true
                while (x <= activeX) {
                    val taper = ((activeX - x) / 14.dp.toPx()).coerceIn(0.25f, 1f)
                    val a1 = sin((x / wavelength) * (2f * PI.toFloat()) - phase) * amp * taper
                    val a2 = sin((x / wavelength) * (2f * PI.toFloat()) - phase + PI.toFloat()) * amp * 0.85f * taper
                    if (first) {
                        wave1.moveTo(x, midY + a1)
                        wave2.moveTo(x, midY + a2)
                        first = false
                    } else {
                        wave1.lineTo(x, midY + a1)
                        wave2.lineTo(x, midY + a2)
                    }
                    x += step
                }
                drawPath(
                    path = wave2,
                    brush = Brush.horizontalGradient(
                        listOf(startColor.copy(alpha = 0.45f), activeColor.copy(alpha = 0.72f)),
                        0f,
                        activeX.coerceAtLeast(1f),
                    ),
                    style = Stroke(width = 2.1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                drawPath(
                    path = wave1,
                    brush = Brush.horizontalGradient(
                        listOf(startColor, activeColor),
                        0f,
                        activeX.coerceAtLeast(1f),
                    ),
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
            drawRoundRect(
                color = activeColor,
                topLeft = Offset((activeX - thumbW / 2f).coerceIn(0f, (size.width - thumbW).coerceAtLeast(0f)), midY - thumbH / 2f),
                size = Size(thumbW, thumbH),
                cornerRadius = CornerRadius(thumbW / 2f, thumbW / 2f),
            )
        }

        SeekBarStyle.WAVEFORM -> {
            val barCount = 46
            val slotW = size.width / barCount
            val barW = (slotW * 0.56f).coerceAtLeast(2.dp.toPx())
            val maxH = size.height * 0.72f
            for (i in 0 until barCount) {
                val frac = (i + 0.5f) / barCount
                val hSeed = abs(sin((i * 1.45f + 0.6f).toDouble())).toFloat()
                val h2 = abs(sin((i * 0.58f + 1.9f).toDouble())).toFloat()
                val pulse = if (frac <= played) {
                    0.86f + 0.14f * sin(phase + i * 0.45f)
                } else {
                    1f
                }
                val barH = ((0.24f + 0.76f * (0.55f * hSeed + 0.45f * h2)) * maxH * pulse).coerceAtLeast(4.dp.toPx())
                val bx = i * slotW + (slotW - barW) / 2f
                val col = when {
                    frac <= played -> activeColor
                    frac <= buffered -> bufferColor
                    else -> trackColor
                }
                drawRoundRect(
                    color = col,
                    topLeft = Offset(bx, midY - barH / 2f),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                )
            }
            drawRoundRect(
                color = Color.White,
                topLeft = Offset((activeX - thumbW / 2f).coerceIn(0f, (size.width - thumbW).coerceAtLeast(0f)), midY - (thumbH + 2.dp.toPx()) / 2f),
                size = Size(thumbW, thumbH + 2.dp.toPx()),
                cornerRadius = CornerRadius(thumbW / 2f, thumbW / 2f),
            )
        }

        SeekBarStyle.SHIMMER -> {
            val barH = 7.dp.toPx()
            val top = midY - barH / 2f
            val r = CornerRadius(barH / 2f, barH / 2f)
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(0f, top),
                size = Size(size.width, barH),
                cornerRadius = r,
            )
            if (buffered > played) {
                drawRoundRect(
                    color = bufferColor,
                    topLeft = Offset(0f, top),
                    size = Size(size.width * buffered, barH),
                    cornerRadius = r,
                )
            }
            if (activeX > 1f) {
                val activePath = Path().apply {
                    addRoundRect(RoundRect(0f, top, activeX, top + barH, r))
                }
                clipPath(activePath) {
                    drawRect(
                        brush = Brush.horizontalGradient(listOf(startColor, activeColor), 0f, activeX.coerceAtLeast(1f)),
                        topLeft = Offset(0f, top),
                        size = Size(activeX, barH),
                    )
                    if (shimmerFrac >= -0.3f) {
                        val center = shimmerFrac * activeX
                        val bandW = (activeX * 0.34f).coerceAtLeast(26.dp.toPx())
                        drawRect(
                            brush = Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.65f),
                                    Color.Transparent,
                                ),
                                startX = center - bandW / 2f,
                                endX = center + bandW / 2f,
                            ),
                            topLeft = Offset(center - bandW / 2f, top),
                            size = Size(bandW, barH),
                        )
                    }
                }
            }
            drawRoundRect(
                color = activeColor,
                topLeft = Offset((activeX - thumbW / 2f).coerceIn(0f, (size.width - thumbW).coerceAtLeast(0f)), midY - thumbH / 2f),
                size = Size(thumbW, thumbH),
                cornerRadius = CornerRadius(thumbW / 2f, thumbW / 2f),
            )
        }
    }
}
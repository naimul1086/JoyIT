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
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.designsystem.theme.JoyUiStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Theme-synced indeterminate buffering indicator (Nothing dot-matrix, Neumorph pill, Liquid Glass shimmer). */
@Composable
fun GlassBufferingIndicator(
    modifier: Modifier = Modifier,
    height: Dp = JoyDimensions.BufferIndicatorHeight,
) {
    val colors = JoyTheme.colors
    val uiStyle = JoyTheme.uiStyle
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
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
            .height(if (uiStyle == JoyUiStyle.NOTHING) height.coerceAtLeast(5.dp) else height)
            .clipToBounds(),
    ) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        when (uiStyle) {
            JoyUiStyle.NOTHING -> {
                val cy = size.height * 0.5f
                val dotR = (size.height * 0.38f).coerceIn(1.5.dp.toPx(), 2.8.dp.toPx())
                val step = (dotR * 3.1f).coerceAtLeast(6.5.dp.toPx())
                val usableW = (size.width - dotR * 2f).coerceAtLeast(1f)
                val count = (usableW / step).toInt().coerceAtLeast(4)
                val actualStep = usableW / (count - 1).coerceAtLeast(1)
                val headPos = -0.15f + 1.30f * phase
                for (i in 0 until count) {
                    val frac = i.toFloat() / (count - 1).coerceAtLeast(1)
                    val dist = abs(frac - headPos)
                    val intensity = (1f - (dist / 0.16f)).coerceIn(0f, 1f)
                    val cx = dotR + i * actualStep
                    val c = if (intensity > 0.05f) {
                        accent.copy(alpha = (0.35f + 0.65f * intensity).coerceIn(0f, 1f))
                    } else {
                        colors.nothingDot.copy(alpha = 0.42f)
                    }
                    drawCircle(
                        color = c,
                        radius = dotR * (0.78f + 0.46f * intensity),
                        center = Offset(cx, cy),
                    )
                }
            }

            JoyUiStyle.NEUMORPH -> {
                val grooveColor = if (colors.isLight) {
                    colors.neuShadowDark.copy(alpha = 0.28f)
                } else {
                    Color.White.copy(alpha = 0.14f)
                }
                val corner = CornerRadius(size.height * 0.5f, size.height * 0.5f)
                drawRoundRect(
                    color = grooveColor,
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = corner,
                )
                val segment = size.width * 0.26f
                val x = -segment + (size.width + segment) * phase
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(colors.accentStart, colors.accentEnd),
                        startX = x,
                        endX = x + segment,
                    ),
                    topLeft = Offset(x, 0f),
                    size = Size(segment, size.height),
                    cornerRadius = corner,
                )
            }

            JoyUiStyle.GLASS -> {
                val corner = CornerRadius(size.height * 0.5f, size.height * 0.5f)
                drawRoundRect(
                    color = Color.White.copy(alpha = if (colors.isLight) 0.26f else 0.14f),
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = corner,
                )
                val segment = size.width * 0.30f
                val x = -segment + (size.width + segment) * phase
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            colors.accentStart.copy(alpha = 0.65f),
                            colors.accentEnd.copy(alpha = 0.88f),
                            Color.Transparent,
                        ),
                        startX = x,
                        endX = x + segment,
                    ),
                    topLeft = Offset(x, 0f),
                    size = Size(segment, size.height),
                    cornerRadius = corner,
                )
            }
        }
    }
}

/** Theme-synced circular loading spinner: 8-dot matrix in Nothing UI, matte ring in Neumorph, crystal arc in Liquid Glass. */
@Composable
fun JoyLoadingSpinner(
    modifier: Modifier = Modifier,
    color: Color = if (JoyTheme.colors.isLight) JoyTheme.colors.accentStart else JoyTheme.colors.accentEnd,
    size: Dp = 28.dp,
) {
    val colors = JoyTheme.colors
    val uiStyle = JoyTheme.uiStyle
    val transition = rememberInfiniteTransition(label = "joySpinner")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "joySpinnerPhase",
    )

    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width * 0.5f
        val cy = this.size.height * 0.5f
        val r = (minOf(this.size.width, this.size.height) * 0.38f).coerceAtLeast(4f)
        when (uiStyle) {
            JoyUiStyle.NOTHING -> {
                val dotCount = 8
                val dotRadius = (minOf(this.size.width, this.size.height) * 0.085f).coerceIn(1.8.dp.toPx(), 3.6.dp.toPx())
                for (i in 0 until dotCount) {
                    val angle = (i.toFloat() / dotCount) * (2f * PI.toFloat()) - (PI.toFloat() / 2f)
                    val delta = ((phase * dotCount) - i + dotCount) % dotCount
                    val brightness = (1f - (delta / dotCount)).coerceIn(0.18f, 1f)
                    val dx = cx + r * cos(angle)
                    val dy = cy + r * sin(angle)
                    drawCircle(
                        color = if (brightness > 0.45f) {
                            color.copy(alpha = brightness)
                        } else {
                            colors.nothingDot.copy(alpha = 0.55f)
                        },
                        radius = dotRadius * (0.72f + 0.45f * brightness),
                        center = Offset(dx, dy),
                    )
                }
            }

            JoyUiStyle.NEUMORPH -> {
                val stroke = 2.6.dp.toPx()
                val track = if (colors.isLight) colors.neuShadowDark.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.14f)
                drawCircle(
                    color = track,
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = stroke),
                )
                drawArc(
                    brush = Brush.sweepGradient(listOf(colors.accentStart, color, Color.Transparent)),
                    startAngle = phase * 360f - 90f,
                    sweepAngle = 240f,
                    useCenter = false,
                    topLeft = Offset(cx - r, cy - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }

            JoyUiStyle.GLASS -> {
                val stroke = 2.6.dp.toPx()
                drawCircle(
                    color = Color.White.copy(alpha = if (colors.isLight) 0.35f else 0.16f),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = stroke),
                )
                drawArc(
                    brush = Brush.sweepGradient(listOf(Color.Transparent, colors.accentStart, color)),
                    startAngle = phase * 360f - 90f,
                    sweepAngle = 250f,
                    useCenter = false,
                    topLeft = Offset(cx - r, cy - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
    }
}
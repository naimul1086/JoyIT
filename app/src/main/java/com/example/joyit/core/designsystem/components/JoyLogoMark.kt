package com.example.joyit.core.designsystem.components

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Concept 2 ("Sonic Reel") brand mark:
 * Circular outer medallion with Cinema frame + film notches + grooved vinyl disc + soundwave + coral play.
 * Adapts automatically to Light/Dark, Glass / Neumorph / Nothing UI, and any active Surface/Accent preset.
 */
@Composable
fun JoyLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 148.dp,
    isCircle: Boolean = true,
    cornerRadius: Dp = size * 0.5f,
    wavePhase: Float = 0f,
    compact: Boolean = size < 56.dp,
) {
    val colors = JoyTheme.colors
    val isLight = colors.isLight
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    val accentStart = JoyAccent.start
    val accentEnd = JoyAccent.end
    val accentGlow = JoyAccent.glow
    val accentBrush = Brush.linearGradient(listOf(accentStart, accentEnd))

    val baseSurface = when {
        isNothing -> colors.nothingSurface
        isNeumorph -> colors.neuSurface
        else -> colors.glassElevated
    }
    val frameFill = when {
        isNothing -> if (isLight) colors.backgroundSecondary else colors.nothingCanvas
        isNeumorph -> if (isLight) lerp(colors.neuSurface, colors.backgroundSecondary, 0.45f) else lerp(colors.neuSurface, Color.Black, 0.24f)
        else -> if (isLight) lerp(colors.backgroundSecondary, accentStart, 0.08f) else Color.Black.copy(alpha = 0.28f)
    }
    val discFill = when {
        isNothing -> colors.nothingSurfaceElevated
        isNeumorph -> if (isLight) colors.neuSurface else lerp(colors.neuSurface, Color.White, 0.04f)
        else -> if (isLight) Color.White.copy(alpha = 0.85f) else colors.backgroundSecondary.copy(alpha = 0.90f)
    }

    Box(modifier = modifier.size(size)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val circleRadius = minOf(w, h) / 2f
            val sqRadius = cornerRadius.toPx()

            // 1. Outer Circular Base (elevated drop shadow in Neumorph, crisp 1dp frame in Nothing)
            if (isNeumorph) {
                val shadowOffset = (w * 0.048f).coerceAtLeast(2.dp.toPx())
                val shadowBlur = (w * 0.095f).coerceAtLeast(4.dp.toPx())

                drawIntoCanvas { canvas ->
                    val native = canvas.nativeCanvas
                    val lightPaint = Paint().apply {
                        isAntiAlias = true
                        color = colors.neuShadowLight.copy(alpha = if (isLight) 0.92f else 0.72f).toArgb()
                        maskFilter = BlurMaskFilter(shadowBlur, BlurMaskFilter.Blur.NORMAL)
                    }
                    val darkPaint = Paint().apply {
                        isAntiAlias = true
                        color = colors.neuShadowDark.copy(alpha = if (isLight) 0.68f else 0.86f).toArgb()
                        maskFilter = BlurMaskFilter(shadowBlur, BlurMaskFilter.Blur.NORMAL)
                    }
                    if (isCircle) {
                        native.drawCircle(cx - shadowOffset, cy - shadowOffset, circleRadius, lightPaint)
                        native.drawCircle(cx + shadowOffset, cy + shadowOffset, circleRadius, darkPaint)
                    } else {
                        native.drawRoundRect(
                            -shadowOffset,
                            -shadowOffset,
                            w - shadowOffset,
                            h - shadowOffset,
                            sqRadius,
                            sqRadius,
                            lightPaint,
                        )
                        native.drawRoundRect(
                            shadowOffset,
                            shadowOffset,
                            w + shadowOffset,
                            h + shadowOffset,
                            sqRadius,
                            sqRadius,
                            darkPaint,
                        )
                    }
                }
            }

            val rimWidth = if (isNothing) 1.dp.toPx() else (w * 0.011f).coerceAtLeast(0.8.dp.toPx())
            val rimBrush = if (isNothing) {
                Brush.linearGradient(listOf(colors.nothingBorder, colors.nothingBorder))
            } else {
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (isLight) 0.78f else 0.14f),
                        colors.neuShadowDark.copy(alpha = if (isLight) 0.16f else 0.42f),
                    ),
                )
            }

            if (isCircle) {
                drawCircle(
                    color = baseSurface,
                    radius = circleRadius,
                    center = Offset(cx, cy),
                )
                drawCircle(
                    brush = rimBrush,
                    radius = circleRadius - rimWidth / 2f,
                    center = Offset(cx, cy),
                    style = Stroke(width = rimWidth),
                )
            } else {
                drawRoundRect(
                    color = baseSurface,
                    cornerRadius = CornerRadius(sqRadius, sqRadius),
                )
                drawRoundRect(
                    brush = rimBrush,
                    cornerRadius = CornerRadius(sqRadius, sqRadius),
                    style = Stroke(width = rimWidth),
                )
            }

            // 2. Clean Cinema Frame fitted inside Circular Medallion (zero inner shadows)
            val frameW = if (isCircle) w * 0.68f else w * 0.72f
            val frameH = if (isCircle) h * 0.52f else h * 0.56f
            val frameLeft = cx - frameW / 2f
            val frameTop = cy - frameH / 2f
            val frameCorner = frameH * 0.22f

            drawRoundRect(
                color = frameFill,
                topLeft = Offset(frameLeft, frameTop),
                size = Size(frameW, frameH),
                cornerRadius = CornerRadius(frameCorner, frameCorner),
            )
            drawRoundRect(
                color = if (isNothing) {
                    colors.nothingBorder
                } else if (isLight) {
                    colors.dividerPrimary.copy(alpha = 0.75f)
                } else {
                    Color.White.copy(alpha = 0.10f)
                },
                topLeft = Offset(frameLeft, frameTop),
                size = Size(frameW, frameH),
                cornerRadius = CornerRadius(frameCorner, frameCorner),
                style = Stroke(width = (w * 0.011f).coerceAtLeast(0.8.dp.toPx())),
            )

            // Film sprocket notches on left & right inside cinema frame
            val notchColor = when {
                isNothing -> colors.textTertiary.copy(alpha = 0.55f)
                isLight -> colors.neuShadowDark.copy(alpha = 0.40f)
                else -> Color.White.copy(alpha = 0.22f)
            }
            if (compact) {
                val notchW = frameW * 0.042f
                val notchH = frameH * 0.28f
                val leftNotchX = frameLeft + frameW * 0.055f
                val rightNotchX = frameLeft + frameW - frameW * 0.055f - notchW
                val notchY = cy - notchH / 2f
                val nr = CornerRadius(notchW / 2f, notchW / 2f)
                drawRoundRect(notchColor, Offset(leftNotchX, notchY), Size(notchW, notchH), nr)
                drawRoundRect(notchColor, Offset(rightNotchX, notchY), Size(notchW, notchH), nr)
            } else {
                val notchCount = 4
                val notchW = frameW * 0.044f
                val notchH = frameH * 0.115f
                val gap = (frameH * 0.72f - notchCount * notchH) / (notchCount - 1)
                val startY = frameTop + frameH * 0.14f
                val leftX = frameLeft + frameW * 0.052f
                val rightX = frameLeft + frameW - frameW * 0.052f - notchW
                val nr = CornerRadius(notchW * 0.38f, notchW * 0.38f)
                for (i in 0 until notchCount) {
                    val y = startY + i * (notchH + gap)
                    drawRoundRect(notchColor, Offset(leftX, y), Size(notchW, notchH), nr)
                    drawRoundRect(notchColor, Offset(rightX, y), Size(notchW, notchH), nr)
                }
            }

            // 3. Accent Soundwave Arc & Pulse hugging the Vinyl Disc
            val discRadius = frameH * 0.39f
            val waveBaseRadius = discRadius * 1.15f
            val waveStroke = (w * 0.024f).coerceAtLeast(1.4.dp.toPx())

            if (!isNothing) {
                drawIntoCanvas { canvas ->
                    val glowPaint = Paint().apply {
                        isAntiAlias = true
                        color = accentGlow.copy(alpha = if (isLight) 0.24f else 0.42f).toArgb()
                        maskFilter = BlurMaskFilter((w * 0.05f).coerceAtLeast(3.dp.toPx()), BlurMaskFilter.Blur.NORMAL)
                        style = Paint.Style.STROKE
                        strokeWidth = waveStroke * 1.9f
                    }
                    canvas.nativeCanvas.drawCircle(cx, cy, waveBaseRadius, glowPaint)
                }
            }

            val arcAngles = listOf(128f to 104f, -52f to 104f)
            arcAngles.forEach { (startDeg, sweepDeg) ->
                drawArc(
                    brush = accentBrush,
                    startAngle = startDeg,
                    sweepAngle = sweepDeg,
                    useCenter = false,
                    topLeft = Offset(cx - waveBaseRadius, cy - waveBaseRadius),
                    size = Size(waveBaseRadius * 2f, waveBaseRadius * 2f),
                    style = Stroke(width = waveStroke, cap = StrokeCap.Round),
                )
            }

            if (!compact) {
                val pulseAnglesDeg = listOf(165f, 180f, 195f, -15f, 0f, 15f)
                pulseAnglesDeg.forEachIndexed { idx, deg ->
                    val rad = (deg * PI / 180.0).toFloat()
                    val waveAmp = 0.45f + 0.55f * ((sin(wavePhase + idx * 1.1f) + 1f) * 0.5f)
                    val innerR = waveBaseRadius + waveStroke * 0.35f
                    val outerR = innerR + (w * 0.030f) * waveAmp
                    drawLine(
                        brush = accentBrush,
                        start = Offset(cx + innerR * cos(rad), cy + innerR * sin(rad)),
                        end = Offset(cx + outerR * cos(rad), cy + outerR * sin(rad)),
                        strokeWidth = (w * 0.017f).coerceAtLeast(1.2.dp.toPx()),
                        cap = StrokeCap.Round,
                    )
                }
            }

            // 4. Raised Circular Audio Vinyl Disc
            if (!isNothing) {
                drawIntoCanvas { canvas ->
                    val discShadowPaint = Paint().apply {
                        isAntiAlias = true
                        color = colors.neuShadowDark.copy(alpha = if (isLight) 0.44f else 0.72f).toArgb()
                        maskFilter = BlurMaskFilter((w * 0.045f).coerceAtLeast(2.dp.toPx()), BlurMaskFilter.Blur.NORMAL)
                    }
                    val dOff = (w * 0.018f).coerceAtLeast(1.dp.toPx())
                    canvas.nativeCanvas.drawCircle(cx + dOff, cy + dOff, discRadius, discShadowPaint)
                }
            }
            drawCircle(
                color = discFill,
                radius = discRadius,
                center = Offset(cx, cy),
            )
            val grooveColor = when {
                isNothing -> colors.nothingBorder
                isLight -> colors.neuShadowDark.copy(alpha = 0.24f)
                else -> Color.White.copy(alpha = 0.07f)
            }
            drawCircle(
                color = grooveColor,
                radius = discRadius * 0.78f,
                center = Offset(cx, cy),
                style = Stroke(width = (w * 0.009f).coerceAtLeast(0.7.dp.toPx())),
            )
            if (!compact) {
                drawCircle(
                    color = grooveColor.copy(alpha = grooveColor.alpha * 0.7f),
                    radius = discRadius * 0.62f,
                    center = Offset(cx, cy),
                    style = Stroke(width = (w * 0.008f).coerceAtLeast(0.6.dp.toPx())),
                )
            }

            // Inner Raised Center Hub
            val hubRadius = discRadius * 0.47f
            drawCircle(
                color = if (isNeumorph || isNothing) baseSurface else discFill,
                radius = hubRadius,
                center = Offset(cx, cy),
            )
            drawCircle(
                brush = if (isNothing) {
                    Brush.linearGradient(listOf(colors.nothingBorder, colors.nothingBorder))
                } else {
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (isLight) 0.80f else 0.14f),
                            colors.neuShadowDark.copy(alpha = if (isLight) 0.18f else 0.48f),
                        ),
                    )
                },
                radius = hubRadius,
                center = Offset(cx, cy),
                style = Stroke(width = (w * 0.009f).coerceAtLeast(0.7.dp.toPx())),
            )

            // 5. Rounded Glowing Play Triangle in Center Hub
            val playR = hubRadius * 0.80f
            val playCenterX = cx + playR * 0.08f
            val left = playCenterX - playR * 0.40f
            val right = playCenterX + playR * 0.66f
            val top = cy - playR * 0.56f
            val bottom = cy + playR * 0.56f
            val c = playR * 0.17f

            val playPath = Path().apply {
                moveTo(left, top + c)
                lineTo(left, bottom - c)
                quadraticTo(left, bottom, left + c * 0.90f, bottom - c * 0.48f)
                lineTo(right - c * 0.90f, cy + c * 0.48f)
                quadraticTo(right, cy, right - c * 0.90f, cy - c * 0.48f)
                lineTo(left + c * 0.90f, top + c * 0.48f)
                quadraticTo(left, top, left, top + c)
                close()
            }

            if (!isNothing) {
                drawIntoCanvas { canvas ->
                    val glowPaint = Paint().apply {
                        isAntiAlias = true
                        color = accentGlow.copy(alpha = if (isLight) 0.30f else 0.46f).toArgb()
                        maskFilter = BlurMaskFilter((w * 0.032f).coerceAtLeast(2.dp.toPx()), BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.nativeCanvas.drawCircle(playCenterX, cy, playR * 0.62f, glowPaint)
                }
            }
            drawPath(path = playPath, brush = accentBrush)
        }
    }
}
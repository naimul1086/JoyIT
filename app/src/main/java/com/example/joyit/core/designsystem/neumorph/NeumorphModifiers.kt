package com.example.joyit.core.designsystem.neumorph

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyTheme
import kotlin.math.abs
import kotlin.math.min

/**
 * Calibrated Solid Neumorph outer elevation (light top-left + dark bottom-right).
 *
 * Uses dp-scaled blur clamps and respects full stadium/pill outlines even when
 * callers pass `CircleShape` (which equals `RoundedCornerShape(50)` in Compose).
 */
fun Modifier.neumorphicShadow(
    shape: Shape = RoundedCornerShape(20.dp),
    surfaceColor: Color? = null,
    offset: Dp = 5.dp,
    blur: Dp = 10.dp,
    cornerRadius: Dp = 20.dp,
    isCircle: Boolean = false,
    floating: Boolean = false,
    elevation: Dp = 5.dp,
    spread: Dp = 0.dp,
    depth: Dp = 4.dp,
): Modifier = composed {
    val colors = JoyTheme.colors
    val resolvedColor = surfaceColor ?: colors.neuSurface

    this.drawBehind {
        if (size.width <= 0f || size.height <= 0f) return@drawBehind
        val outline = shape.createOutline(size, layoutDirection, this)
        val useCircle = isCircle && abs(size.width - size.height) <= 2f
        val compactControl = offset < 5.dp || size.minDimension <= 46.dp.toPx()
        val effectiveOffset = if (floating) offset else offset.coerceAtLeast(if (compactControl) 3.5.dp else 4.5.dp)
        val offsetPx = effectiveOffset.toPx()
        val blurPx = blur.toPx().coerceAtLeast(2.dp.toPx())
        val fallbackCornerPx = cornerRadius.toPx().coerceAtMost(size.minDimension * 0.5f)

        if (floating) {
            val ambientAlpha = if (colors.isLight) 0.16f else 0.36f
            val keyAlpha = if (colors.isLight) 0.28f else 0.56f
            val ambientBase = if (colors.isLight) Color(0xFF141824) else Color.Black
            val ambientColor = ambientBase.copy(alpha = ambientAlpha)
            val keyColor = ambientBase.copy(alpha = keyAlpha)
            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                val ambientPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = ambientColor.toArgb()
                    maskFilter = BlurMaskFilter(
                        (blurPx * 1.30f).coerceIn(5.dp.toPx(), 18.dp.toPx()),
                        BlurMaskFilter.Blur.NORMAL,
                    )
                }
                drawNeuShapeToNativeCanvas(nc, outline, size, useCircle, fallbackCornerPx, 0f, offsetPx * 0.34f, ambientPaint)

                val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = keyColor.toArgb()
                    maskFilter = BlurMaskFilter(
                        blurPx.coerceIn(4.dp.toPx(), 14.dp.toPx()),
                        BlurMaskFilter.Blur.NORMAL,
                    )
                }
                drawNeuShapeToNativeCanvas(nc, outline, size, useCircle, fallbackCornerPx, offsetPx * 0.22f, offsetPx * 0.80f, keyPaint)
            }
        } else {
            val lightAlpha = when {
                compactControl && colors.isLight -> 0.92f
                compactControl -> 0.34f
                colors.isLight -> 0.96f
                else -> 0.38f
            }
            val darkAlpha = when {
                compactControl && colors.isLight -> 0.62f
                compactControl -> 0.78f
                colors.isLight -> 0.68f
                else -> 0.84f
            }
            val lightOffsetPx = if (compactControl) offsetPx * 0.68f else offsetPx * 0.76f
            val lightBlurPx = if (compactControl) {
                (blurPx * 0.68f).coerceIn(3.dp.toPx(), 10.dp.toPx())
            } else {
                (blurPx * 0.78f).coerceIn(4.dp.toPx(), 14.dp.toPx())
            }
            val darkBlurPx = if (compactControl) {
                (blurPx * 0.95f).coerceIn(4.dp.toPx(), 12.dp.toPx())
            } else {
                (blurPx * 1.05f).coerceIn(5.dp.toPx(), 16.dp.toPx())
            }

            val darkBase = if (colors.isLight) {
                lerp(colors.neuShadowDark, Color(0xFF7B859A), 0.30f)
            } else {
                Color.Black
            }
            val lightShadow = colors.neuShadowLight.copy(alpha = lightAlpha)
            val darkShadow = darkBase.copy(alpha = darkAlpha)

            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                val darkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = darkShadow.toArgb()
                    maskFilter = BlurMaskFilter(darkBlurPx, BlurMaskFilter.Blur.NORMAL)
                }
                drawNeuShapeToNativeCanvas(nc, outline, size, useCircle, fallbackCornerPx, offsetPx, offsetPx, darkPaint)

                val lightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = lightShadow.toArgb()
                    maskFilter = BlurMaskFilter(lightBlurPx, BlurMaskFilter.Blur.NORMAL)
                }
                drawNeuShapeToNativeCanvas(nc, outline, size, useCircle, fallbackCornerPx, -lightOffsetPx, -lightOffsetPx, lightPaint)
            }
        }

        drawNeuOutlineFill(outline, resolvedColor)

        val bevelTop = colors.neuShadowLight.copy(alpha = if (colors.isLight) 0.72f else 0.16f)
        val bevelBottom = if (colors.isLight) {
            lerp(colors.neuShadowDark, Color(0xFF7B859A), 0.25f).copy(alpha = 0.20f)
        } else {
            Color.Black.copy(alpha = 0.28f)
        }
        val bevelBrush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to bevelTop,
                0.48f to Color.Transparent,
                1.00f to bevelBottom,
            ),
            start = Offset.Zero,
            end = Offset(size.width, size.height),
        )
        drawNeuOutlineStroke(outline, size, useCircle, fallbackCornerPx, bevelBrush, 0.85.dp.toPx())
    }
}

/**
 * Calibrated recessed inner-shadow well using clipped expanded-rim blurred strokes.
 *
 * Works identically on wide pills, rounded cards, and circles across all Android GPUs
 * with zero centered-circle or EVEN_ODD winding artifacts.
 */
fun Modifier.neumorphicInset(
    shape: Shape = RoundedCornerShape(20.dp),
    surfaceColor: Color? = null,
    offset: Dp = 2.6.dp,
    blur: Dp = 5.5.dp,
    cornerRadius: Dp = 20.dp,
    isCircle: Boolean = false,
): Modifier = composed {
    val colors = JoyTheme.colors
    val fill = surfaceColor ?: colors.neuInset

    this.drawBehind {
        if (size.width <= 0f || size.height <= 0f) return@drawBehind
        val outline = shape.createOutline(size, layoutDirection, this)
        val useCircle = isCircle && abs(size.width - size.height) <= 2f
        val maxR = size.minDimension * 0.5f
        val fallbackCornerPx = cornerRadius.toPx().coerceAtMost(maxR)
        val insetOffsetPx = offset.toPx().coerceAtLeast(2.dp.toPx())
        val insetBlurPx = blur.toPx().coerceIn(3.5.dp.toPx(), 10.dp.toPx())

        drawNeuOutlineFill(outline, fill)

        val clipTarget = Path().apply {
            if (useCircle) {
                addOval(Rect(0f, 0f, size.width, size.height))
            } else {
                when (outline) {
                    is Outline.Rectangle -> addRect(Rect(0f, 0f, size.width, size.height))
                    is Outline.Rounded -> addRoundRect(outline.roundRect)
                    is Outline.Generic -> addPath(outline.path)
                }
            }
        }

        val resolvedRx = when {
            useCircle -> maxR
            outline is Outline.Rounded -> (outline.roundRect.topLeftCornerRadius.x.takeIf { it > 0f } ?: fallbackCornerPx).coerceAtMost(maxR)
            outline is Outline.Rectangle -> 0f
            else -> fallbackCornerPx
        }
        val resolvedRy = when {
            useCircle -> maxR
            outline is Outline.Rounded -> (outline.roundRect.topLeftCornerRadius.y.takeIf { it > 0f } ?: fallbackCornerPx).coerceAtMost(maxR)
            outline is Outline.Rectangle -> 0f
            else -> fallbackCornerPx
        }

        val darkColor = if (colors.isLight) {
            lerp(colors.neuShadowDark, Color(0xFF727C92), 0.42f).copy(alpha = 0.72f)
        } else {
            Color.Black.copy(alpha = 0.80f)
        }
        val lightColor = colors.neuShadowLight.copy(alpha = if (colors.isLight) 0.92f else 0.34f)

        val strokePx = insetBlurPx * 2f
        val halfS = insetBlurPx
        val bleedGuard = insetBlurPx * 0.45f
        val outerRx = resolvedRx + halfS
        val outerRy = resolvedRy + halfS
        val lightShift = insetOffsetPx * 0.82f

        clipPath(clipTarget) {
            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas

                val darkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = strokePx
                    color = darkColor.toArgb()
                    maskFilter = BlurMaskFilter(insetBlurPx, BlurMaskFilter.Blur.NORMAL)
                }
                nc.drawRoundRect(
                    -halfS + insetOffsetPx,
                    -halfS + insetOffsetPx,
                    size.width + halfS + insetOffsetPx + bleedGuard,
                    size.height + halfS + insetOffsetPx + bleedGuard,
                    outerRx,
                    outerRy,
                    darkPaint,
                )

                val lightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = strokePx
                    color = lightColor.toArgb()
                    maskFilter = BlurMaskFilter((insetBlurPx * 0.85f).coerceAtLeast(2.dp.toPx()), BlurMaskFilter.Blur.NORMAL)
                }
                nc.drawRoundRect(
                    -halfS - lightShift - bleedGuard,
                    -halfS - lightShift - bleedGuard,
                    size.width + halfS - lightShift,
                    size.height + halfS - lightShift,
                    outerRx,
                    outerRy,
                    lightPaint,
                )
            }

            // Crisp directional inner rim for sharp tactile carved definition
            val innerRim = Brush.linearGradient(
                colorStops = arrayOf(
                    0.00f to darkColor.copy(alpha = if (colors.isLight) 0.30f else 0.48f),
                    0.46f to Color.Transparent,
                    1.00f to lightColor.copy(alpha = if (colors.isLight) 0.55f else 0.16f),
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            )
            drawNeuOutlineStroke(outline, size, useCircle, fallbackCornerPx, innerRim, 1.dp.toPx())
        }
    }
}

/**
 * Clean flat/subtle bordered surface for non-shadowed neutral containers.
 */
fun Modifier.neumorphicFlatWell(
    shape: Shape = RoundedCornerShape(20.dp),
    surfaceColor: Color? = null,
): Modifier = composed {
    val colors = JoyTheme.colors
    val fill = surfaceColor ?: colors.neuSurface
    val borderColor = if (colors.isLight) {
        colors.neuShadowDark.copy(alpha = 0.28f)
    } else {
        Color.White.copy(alpha = 0.10f)
    }
    this.drawBehind {
        if (size.width <= 0f || size.height <= 0f) return@drawBehind
        val outline = shape.createOutline(size, layoutDirection, this)
        drawNeuOutlineFill(outline, fill)
        drawNeuOutlineStroke(
            outline = outline,
            size = size,
            isCircle = false,
            fallbackCornerPx = 20.dp.toPx().coerceAtMost(size.minDimension * 0.5f),
            brush = Brush.linearGradient(listOf(borderColor, borderColor)),
            strokePx = 0.75.dp.toPx(),
        )
    }
}

private fun drawNeuShapeToNativeCanvas(
    canvas: android.graphics.Canvas,
    outline: Outline,
    size: Size,
    isCircle: Boolean,
    fallbackCornerPx: Float,
    dx: Float,
    dy: Float,
    paint: Paint,
) {
    val maxR = size.minDimension * 0.5f
    if (isCircle) {
        canvas.drawCircle(size.width * 0.5f + dx, size.height * 0.5f + dy, maxR, paint)
        return
    }
    when (outline) {
        is Outline.Rectangle -> canvas.drawRect(dx, dy, size.width + dx, size.height + dy, paint)
        is Outline.Rounded -> {
            val rr = outline.roundRect
            val rx = (rr.topLeftCornerRadius.x.takeIf { it > 0f } ?: fallbackCornerPx).coerceAtMost(maxR)
            val ry = (rr.topLeftCornerRadius.y.takeIf { it > 0f } ?: fallbackCornerPx).coerceAtMost(maxR)
            canvas.drawRoundRect(rr.left + dx, rr.top + dy, rr.right + dx, rr.bottom + dy, rx, ry, paint)
        }
        is Outline.Generic -> {
            val rx = fallbackCornerPx.coerceAtMost(maxR)
            canvas.drawRoundRect(dx, dy, size.width + dx, size.height + dy, rx, rx, paint)
        }
    }
}

private fun DrawScope.drawNeuOutlineFill(
    outline: Outline,
    color: Color,
) {
    when (outline) {
        is Outline.Rectangle -> drawRect(color = color)
        is Outline.Rounded -> {
            val rr = outline.roundRect
            val maxR = size.minDimension * 0.5f
            val rx = rr.topLeftCornerRadius.x.coerceAtMost(maxR)
            val ry = rr.topLeftCornerRadius.y.coerceAtMost(maxR)
            drawRoundRect(
                color = color,
                topLeft = Offset(rr.left, rr.top),
                size = Size(rr.width, rr.height),
                cornerRadius = CornerRadius(rx, ry),
            )
        }
        is Outline.Generic -> drawPath(path = outline.path, color = color)
    }
}

private fun DrawScope.drawNeuOutlineStroke(
    outline: Outline,
    size: Size,
    isCircle: Boolean,
    fallbackCornerPx: Float,
    brush: Brush,
    strokePx: Float,
) {
    val half = strokePx * 0.5f
    val maxR = size.minDimension * 0.5f
    if (isCircle) {
        drawCircle(
            brush = brush,
            radius = (maxR - half).coerceAtLeast(1f),
            style = Stroke(width = strokePx),
        )
        return
    }
    when (outline) {
        is Outline.Rectangle -> {
            drawRect(
                brush = brush,
                topLeft = Offset(half, half),
                size = Size((size.width - strokePx).coerceAtLeast(1f), (size.height - strokePx).coerceAtLeast(1f)),
                style = Stroke(width = strokePx),
            )
        }
        is Outline.Rounded -> {
            val rr = outline.roundRect
            val baseR = min(rr.topLeftCornerRadius.x, rr.topLeftCornerRadius.y).coerceAtMost(maxR)
            val r = (baseR - half).coerceAtLeast(0f)
            drawRoundRect(
                brush = brush,
                topLeft = Offset(rr.left + half, rr.top + half),
                size = Size((rr.width - strokePx).coerceAtLeast(1f), (rr.height - strokePx).coerceAtLeast(1f)),
                cornerRadius = CornerRadius(r, r),
                style = Stroke(width = strokePx),
            )
        }
        is Outline.Generic -> {
            val path = Path().apply { addPath(outline.path) }
            drawPath(path = path, brush = brush, style = Stroke(width = strokePx))
        }
    }
}
package com.example.joyit.core.designsystem.neumorph

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyTheme

/**
 * Elevated Solid Neumorph shadow + matte surface fill (strictly ZERO inner shadows).
 */
fun Modifier.neumorphicShadow(
    shape: Shape = RoundedCornerShape(20.dp),
    surfaceColor: Color? = null,
    offset: Dp = 6.dp,
    blur: Dp = 13.dp,
    cornerRadius: Dp = 20.dp,
    isCircle: Boolean = false,
    floating: Boolean = false,
    elevation: Dp = 6.dp,
    spread: Dp = 0.dp,
    depth: Dp = 4.dp,
): Modifier = composed {
    val colors = JoyTheme.colors
    val resolvedColor = surfaceColor ?: colors.neuSurface
    val circleShape = isCircle || shape == CircleShape
    val compactControl = circleShape || offset < 5.dp

    this.drawBehind {
        val offsetPx = offset.toPx()
        val blurPx = blur.toPx().coerceAtLeast(1f)
        val outline = shape.createOutline(size, layoutDirection, this)
        val fallbackCornerPx = cornerRadius.toPx()

        if (floating) {
            val ambientAlpha = if (colors.isLight) 0.14f else 0.34f
            val keyAlpha = if (colors.isLight) 0.24f else 0.56f
            val ambientColor = if (colors.isLight) Color(0xFF141824).copy(alpha = ambientAlpha) else Color.Black.copy(alpha = ambientAlpha)
            val keyColor = if (colors.isLight) Color(0xFF141824).copy(alpha = keyAlpha) else Color.Black.copy(alpha = keyAlpha)
            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                val ambientPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = ambientColor.toArgb()
                    maskFilter = BlurMaskFilter((blurPx * 1.45f).coerceAtLeast(10f), BlurMaskFilter.Blur.NORMAL)
                }
                drawNeuShapeToNativeCanvas(nc, outline, size, circleShape, fallbackCornerPx, 0f, offsetPx * 0.35f, ambientPaint)

                val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = keyColor.toArgb()
                    maskFilter = BlurMaskFilter(blurPx.coerceAtLeast(8f), BlurMaskFilter.Blur.NORMAL)
                }
                drawNeuShapeToNativeCanvas(nc, outline, size, circleShape, fallbackCornerPx, offsetPx * 0.22f, offsetPx * 0.85f, keyPaint)
            }
        } else {
            val lightAlpha = when {
                compactControl && colors.isLight -> 0.18f
                compactControl -> 0.44f
                colors.isLight -> 0.46f
                else -> 0.58f
            }
            val darkAlpha = when {
                compactControl && colors.isLight -> 0.62f
                compactControl -> 0.84f
                colors.isLight -> 0.68f
                else -> 0.88f
            }
            val lightOffsetPx = if (compactControl) offsetPx * 0.60f else offsetPx * 0.78f
            val lightBlurPx = if (compactControl) (blurPx * 0.45f).coerceIn(2f, 12f) else (blurPx * 0.60f).coerceIn(4f, 18f)
            val darkBlurPx = if (compactControl) (blurPx * 0.95f).coerceAtLeast(6f) else (blurPx * 1.12f).coerceAtLeast(10f)

            val lightShadow = colors.neuShadowLight.copy(alpha = lightAlpha)
            val darkShadow = colors.neuShadowDark.copy(alpha = darkAlpha)

            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                val darkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = darkShadow.toArgb()
                    maskFilter = BlurMaskFilter(darkBlurPx, BlurMaskFilter.Blur.NORMAL)
                }
                drawNeuShapeToNativeCanvas(nc, outline, size, circleShape, fallbackCornerPx, offsetPx, offsetPx, darkPaint)

                val lightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = lightShadow.toArgb()
                    maskFilter = BlurMaskFilter(lightBlurPx, BlurMaskFilter.Blur.NORMAL)
                }
                drawNeuShapeToNativeCanvas(nc, outline, size, circleShape, fallbackCornerPx, -lightOffsetPx, -lightOffsetPx, lightPaint)
            }
        }

        drawNeuOutlineFill(outline, resolvedColor)

        if (!floating) {
            val bevelAlphaTop = if (colors.isLight) 0.38f else 0.09f
            val bevelBrush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.00f to colors.neuShadowLight.copy(alpha = bevelAlphaTop),
                    0.42f to Color.Transparent,
                    1.00f to Color.Transparent,
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            )
            drawNeuOutlineStroke(outline, size, circleShape, fallbackCornerPx, bevelBrush, 0.55.dp.toPx())
        }
    }
}

/**
 * Clean flat/subtle bordered surface replacement where recessed pockets previously lived (zero inner shadows).
 */
fun Modifier.neumorphicFlatWell(
    shape: Shape = RoundedCornerShape(20.dp),
    surfaceColor: Color? = null,
): Modifier = composed {
    val colors = JoyTheme.colors
    val fill = surfaceColor ?: colors.neuSurface
    val borderColor = if (colors.isLight) {
        colors.neuShadowDark.copy(alpha = 0.24f)
    } else {
        Color.White.copy(alpha = 0.08f)
    }
    this.drawBehind {
        if (size.width <= 0f || size.height <= 0f) return@drawBehind
        val outline = shape.createOutline(size, layoutDirection, this)
        drawNeuOutlineFill(outline, fill)
        drawNeuOutlineStroke(
            outline = outline,
            size = size,
            isCircle = shape == CircleShape,
            fallbackCornerPx = 20.dp.toPx(),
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
    if (isCircle) {
        val r = size.minDimension * 0.5f
        canvas.drawCircle(size.width * 0.5f + dx, size.height * 0.5f + dy, r, paint)
        return
    }
    when (outline) {
        is Outline.Rectangle -> canvas.drawRect(dx, dy, size.width + dx, size.height + dy, paint)
        is Outline.Rounded -> {
            val rr = outline.roundRect
            val rx = rr.topLeftCornerRadius.x.takeIf { it > 0f } ?: fallbackCornerPx
            val ry = rr.topLeftCornerRadius.y.takeIf { it > 0f } ?: fallbackCornerPx
            canvas.drawRoundRect(rr.left + dx, rr.top + dy, rr.right + dx, rr.bottom + dy, rx, ry, paint)
        }
        is Outline.Generic -> {
            val rx = fallbackCornerPx.coerceAtMost(size.minDimension * 0.5f)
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
            drawRoundRect(
                color = color,
                topLeft = Offset(rr.left, rr.top),
                size = Size(rr.width, rr.height),
                cornerRadius = rr.topLeftCornerRadius,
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
    if (isCircle) {
        drawCircle(
            brush = brush,
            radius = (size.minDimension * 0.5f - half).coerceAtLeast(1f),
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
            val r = (rr.topLeftCornerRadius.x - half).coerceAtLeast(0f)
            drawRoundRect(
                brush = brush,
                topLeft = Offset(rr.left + half, rr.top + half),
                size = Size((rr.width - strokePx).coerceAtLeast(1f), (rr.height - strokePx).coerceAtLeast(1f)),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(r, r),
                style = Stroke(width = strokePx),
            )
        }
        is Outline.Generic -> {
            val path = Path().apply { addPath(outline.path) }
            drawPath(path = path, brush = brush, style = Stroke(width = strokePx))
        }
    }
}
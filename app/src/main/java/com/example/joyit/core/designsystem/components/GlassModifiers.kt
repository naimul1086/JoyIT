package com.example.joyit.core.designsystem.components

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyColors
import com.example.joyit.core.designsystem.theme.JoyTheme

/**
 * Click with the JoyIT glass press feedback: a gentle scale and opacity change.
 * No ripple, to keep the glass & neumorph look clean.
 */
fun Modifier.glassClickable(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = Role.Button,
    onClick: () -> Unit,
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "glassPressScale",
    )
    val alpha by animateFloatAsState(
        targetValue = if (pressed) 0.85f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "glassPressAlpha",
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            this.alpha = alpha
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClickLabel = onClickLabel,
            role = role,
            onClick = onClick,
        )
}

/**
 * Sculpted Neumorph shadow + surface fill + soft top highlight.
 *
 * - When [floating] is true (dialogs, menus, sheets, miniplayer/bars over dark/scrolling content):
 *   renders a clean ambient + key dark drop shadow with ZERO outer white blur halo and zero double rim.
 * - When [floating] is false and the element is a compact button/badge (`isCircle` or `offset < 5.dp`):
 *   minimizes outer white bloom while keeping crisp depth.
 * - When [floating] is false and the element is a card/surface:
 *   draws sculpted dual-tone Neumorph elevation with smooth Gaussian shadows.
 */
fun Modifier.neumorphicShadow(
    shape: Shape = RoundedCornerShape(20.dp),
    surfaceColor: Color? = null,
    offset: Dp = 6.dp,
    blur: Dp = 13.dp,
    cornerRadius: Dp = 20.dp,
    isCircle: Boolean = false,
    floating: Boolean = false,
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
            // Floating overlays: single smooth ambient + key dark drop shadow (zero double edge)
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
                drawShapeToNativeCanvas(nc, outline, size, circleShape, fallbackCornerPx, 0f, offsetPx * 0.35f, ambientPaint)

                val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = keyColor.toArgb()
                    maskFilter = BlurMaskFilter(blurPx.coerceAtLeast(8f), BlurMaskFilter.Blur.NORMAL)
                }
                drawShapeToNativeCanvas(nc, outline, size, circleShape, fallbackCornerPx, offsetPx * 0.22f, offsetPx * 0.85f, keyPaint)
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
                drawShapeToNativeCanvas(
                    nc, outline, size, circleShape, fallbackCornerPx,
                    offsetPx, offsetPx, darkPaint,
                )

                val lightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = lightShadow.toArgb()
                    maskFilter = BlurMaskFilter(lightBlurPx, BlurMaskFilter.Blur.NORMAL)
                }
                drawShapeToNativeCanvas(
                    nc, outline, size, circleShape, fallbackCornerPx,
                    -lightOffsetPx, -lightOffsetPx, lightPaint,
                )
            }
        }

        // Solid sculpted matte surface fill
        drawOutlineFill(outline, resolvedColor)

        // Subtle top-left catch highlight only on non-floating cards (never a bottom dark double line)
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
            drawOutlineStroke(outline, size, circleShape, fallbackCornerPx, bevelBrush, 0.55.dp.toPx())
        }
    }
}

/**
 * Recessed carved Neumorph well / track with smooth clipped Gaussian BlurMaskFilter inner shadows.
 * Eliminates hard double-stroke edges on cards, speed pills, icons, and tracks.
 */
fun Modifier.neumorphicInset(
    shape: Shape = RoundedCornerShape(20.dp),
    insetColor: Color? = null,
    depth: Dp = 4.dp,
    blur: Dp = 7.dp,
): Modifier = composed {
    val colors = JoyTheme.colors
    val fill = insetColor ?: colors.neuInset
    val isCircle = shape == CircleShape

    this.drawBehind {
        if (size.width <= 0f || size.height <= 0f) return@drawBehind
        val outline = shape.createOutline(size, layoutDirection, this)
        val depthPx = depth.toPx().coerceAtLeast(1f)
        val darkBlurPx = blur.toPx().coerceIn(3.5.dp.toPx(), 7.5.dp.toPx())
        val lightBlurPx = (darkBlurPx * 0.85f).coerceAtLeast(3.dp.toPx())
        val strokeW = maxOf(5.5.dp.toPx(), darkBlurPx * 1.1f)
        val halfW = strokeW * 0.5f

        drawOutlineFill(outline, fill)

        val darkColor = colors.neuShadowDark.copy(alpha = if (colors.isLight) 0.46f else 0.74f).toArgb()
        val lightColor = colors.neuShadowLight.copy(alpha = if (colors.isLight) 0.80f else 0.20f).toArgb()

        val outlinePath = Path().apply {
            when (outline) {
                is Outline.Rectangle -> addRect(outline.rect)
                is Outline.Rounded -> addRoundRect(outline.roundRect)
                is Outline.Generic -> addPath(outline.path)
            }
        }

        val cornerR = when {
            isCircle -> size.minDimension * 0.5f + halfW
            outline is Outline.Rounded -> outline.roundRect.topLeftCornerRadius.x + halfW
            outline is Outline.Rectangle -> halfW
            else -> 12.dp.toPx() + halfW
        }

        val ox = minOf(depthPx * 0.48f, 1.8.dp.toPx())
        val oy = ox
        val clearDark = darkBlurPx + 4.dp.toPx()
        val oxL = ox * 0.80f
        val oyL = oy * 0.80f
        val clearLight = lightBlurPx + 4.dp.toPx()

        clipPath(outlinePath) {
            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                val darkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = strokeW
                    color = darkColor
                    maskFilter = BlurMaskFilter(darkBlurPx, BlurMaskFilter.Blur.NORMAL)
                }
                val lightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = strokeW
                    color = lightColor
                    maskFilter = BlurMaskFilter(lightBlurPx, BlurMaskFilter.Blur.NORMAL)
                }

                val boundsLeft = if (outline is Outline.Rounded) outline.roundRect.left else 0f
                val boundsTop = if (outline is Outline.Rounded) outline.roundRect.top else 0f
                val boundsRight = if (outline is Outline.Rounded) outline.roundRect.right else size.width
                val boundsBottom = if (outline is Outline.Rounded) outline.roundRect.bottom else size.height

                // Top-left dark inner shadow
                nc.drawRoundRect(
                    boundsLeft - halfW + ox,
                    boundsTop - halfW + oy,
                    boundsRight + halfW + clearDark,
                    boundsBottom + halfW + clearDark,
                    cornerR,
                    cornerR,
                    darkPaint,
                )

                // Bottom-right catch light
                nc.drawRoundRect(
                    boundsLeft - halfW - clearLight,
                    boundsTop - halfW - clearLight,
                    boundsRight + halfW - oxL,
                    boundsBottom + halfW - oyL,
                    cornerR,
                    cornerR,
                    lightPaint,
                )
            }
        }
    }
}

/**
 * Compatibility overload for `NeumorphCompat.kt` forwarding `offset`/`blur`/`cornerRadius`/`isCircle`.
 */
fun Modifier.neumorphicInset(
    shape: Shape,
    offset: Dp,
    blur: Dp = 6.dp,
    cornerRadius: Dp = 20.dp,
    isCircle: Boolean = false,
    insetColor: Color? = null,
): Modifier {
    val resolvedShape = if (isCircle) CircleShape else shape
    return neumorphicInset(
        shape = resolvedShape,
        insetColor = insetColor,
        depth = offset,
        blur = blur,
    )
}

/**
 * Soft accent-tinted glow shadow behind active accent pills and FABs.
 */
fun Modifier.accentGlowShadow(
    glowColor: Color,
    offsetY: Dp = 4.dp,
    blur: Dp = 12.dp,
    cornerRadius: Dp = 22.dp,
    isCircle: Boolean = false,
): Modifier = this.drawBehind {
    val offsetYPx = offsetY.toPx()
    val blurPx = blur.toPx().coerceAtLeast(1f)
    val radiusPx = cornerRadius.toPx()
    drawIntoCanvas { canvas ->
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = glowColor.copy(alpha = 0.42f).toArgb()
            maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
        }
        val nc = canvas.nativeCanvas
        if (isCircle) {
            val r = size.minDimension * 0.5f
            nc.drawCircle(size.width * 0.5f, size.height * 0.5f + offsetYPx, r, paint)
        } else {
            nc.drawRoundRect(
                0f,
                offsetYPx,
                size.width,
                size.height + offsetYPx,
                radiusPx,
                radiusPx,
                paint,
            )
        }
    }
}

/**
 * Multi-stop crystalline refractive gradient fill for Liquid Glass surfaces.
 */
fun liquidGlassBodyBrush(
    colors: JoyColors,
    baseFill: Color = colors.glassPrimary,
    floating: Boolean = false,
): Brush {
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    return if (colors.isLight) {
        val topMax = if (floating) 0.98f else 0.88f
        val midMax = if (floating) 0.95f else 0.80f
        val botMax = if (floating) 0.97f else 0.84f
        val topTint = lerp(Color.White, accent, 0.08f).copy(
            alpha = (baseFill.alpha * if (floating) 1.02f else 0.92f).coerceIn(0.32f, topMax),
        )
        val midTint = lerp(baseFill, accent, 0.06f).copy(
            alpha = (baseFill.alpha * if (floating) 0.96f else 0.68f).coerceIn(0.22f, midMax),
        )
        val bottomTint = lerp(colors.backgroundSecondary, accent, 0.14f).copy(
            alpha = (baseFill.alpha * if (floating) 0.98f else 0.82f).coerceIn(0.28f, botMax),
        )
        Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to topTint,
                0.48f to midTint,
                1.00f to bottomTint,
            ),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
    } else {
        val topAlpha = if (floating) {
            maxOf(baseFill.alpha, 0.80f).coerceIn(0.76f, 0.95f)
        } else {
            maxOf(baseFill.alpha, 0.18f).coerceIn(0.16f, 0.82f)
        }
        val midAlpha = if (floating) {
            (maxOf(baseFill.alpha, 0.72f) * 0.95f).coerceIn(0.66f, 0.90f)
        } else {
            maxOf(baseFill.alpha, 0.12f).coerceIn(0.12f, 0.72f)
        }
        val botAlpha = if (floating) {
            maxOf(baseFill.alpha, 0.78f).coerceIn(0.74f, 0.94f)
        } else {
            maxOf(baseFill.alpha, 0.18f).coerceIn(0.16f, 0.80f)
        }
        val topTint = lerp(colors.backgroundTertiary, accent, 0.16f).copy(alpha = topAlpha)
        val midTint = lerp(baseFill, colors.backgroundSecondary, 0.55f).copy(alpha = midAlpha)
        val bottomTint = lerp(colors.background, accent, 0.14f).copy(alpha = botAlpha)
        Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to topTint,
                0.50f to midTint,
                1.00f to bottomTint,
            ),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
    }
}

/**
 * Diagonal optical glass sheen catching specular light across the top edge.
 */
fun liquidGlassSheenBrush(
    colors: JoyColors,
    floating: Boolean = false,
): Brush {
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val topAlpha = when {
        colors.isLight && floating -> 0.42f
        colors.isLight -> 0.52f
        floating -> 0.16f
        else -> 0.14f
    }
    return Brush.linearGradient(
        colorStops = arrayOf(
            0.00f to Color.White.copy(alpha = topAlpha),
            0.28f to Color.White.copy(alpha = topAlpha * 0.25f),
            0.62f to accent.copy(alpha = if (colors.isLight) 0.04f else 0.06f),
            1.00f to Color.Transparent,
        ),
        start = Offset.Zero,
        end = Offset(0f, Float.POSITIVE_INFINITY),
    )
}

/**
 * Crisp prismatic edge rim for Liquid Glass surfaces.
 */
fun liquidGlassRimBrush(colors: JoyColors): Brush {
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    return if (colors.isLight) {
        Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to Color.White.copy(alpha = 0.96f),
                0.28f to Color.White.copy(alpha = 0.50f),
                0.68f to accent.copy(alpha = 0.28f),
                1.00f to Color.White.copy(alpha = 0.84f),
            ),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
    } else {
        Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to Color.White.copy(alpha = 0.52f),
                0.30f to Color.White.copy(alpha = 0.14f),
                0.70f to accent.copy(alpha = 0.34f),
                1.00f to Color.White.copy(alpha = 0.38f),
            ),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
    }
}

private fun drawShapeToNativeCanvas(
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
        is Outline.Rectangle -> {
            canvas.drawRect(dx, dy, size.width + dx, size.height + dy, paint)
        }
        is Outline.Rounded -> {
            val rr = outline.roundRect
            val rx = rr.topLeftCornerRadius.x.takeIf { it > 0f } ?: fallbackCornerPx
            val ry = rr.topLeftCornerRadius.y.takeIf { it > 0f } ?: fallbackCornerPx
            canvas.drawRoundRect(
                rr.left + dx,
                rr.top + dy,
                rr.right + dx,
                rr.bottom + dy,
                rx,
                ry,
                paint,
            )
        }
        is Outline.Generic -> {
            val rx = fallbackCornerPx.coerceAtMost(size.minDimension * 0.5f)
            canvas.drawRoundRect(dx, dy, size.width + dx, size.height + dy, rx, rx, paint)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawOutlineFill(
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

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawOutlineStroke(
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

private fun Shape.createOutlineOrNull(
    size: Size,
    layoutDirection: LayoutDirection,
    density: Density,
): Outline = createOutline(size, layoutDirection, density)
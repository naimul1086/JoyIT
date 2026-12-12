package com.example.joyit.core.designsystem.glass

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyColors

/**
 * Gentle scale & opacity press feedback without Material ripple.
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
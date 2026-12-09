package com.example.joyit.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme

/**
 * Reusable badge supporting both Liquid Glass and Solid Neumorph UI styles.
 */
@Composable
fun GlassIconBadge(
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    fill: Color = JoyTheme.colors.iconGlassFill,
    elevation: Dp = 4.dp,
    floating: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = JoyTheme.colors

    if (colors.isNeumorph) {
        val resolvedSurface = if (fill == colors.iconGlassFill || fill == colors.glassPrimary) {
            colors.neuSurface
        } else {
            fill
        }
        Box(
            modifier = modifier
                .neumorphicShadow(
                    shape = shape,
                    surfaceColor = resolvedSurface,
                    offset = if (elevation >= 6.dp) 5.dp else 3.5.dp,
                    blur = if (elevation >= 6.dp) 10.dp else 7.dp,
                    isCircle = shape == CircleShape,
                    floating = floating,
                )
                .clip(shape),
            contentAlignment = Alignment.Center,
            content = content,
        )
        return
    }

    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd

    if (!floating) {
        val flatFill = if (fill == colors.iconGlassFill || fill == colors.glassPrimary) {
            lerp(colors.backgroundSecondary, accent, if (colors.isLight) 0.12f else 0.18f)
                .copy(alpha = if (colors.isLight) 0.94f else 0.24f)
        } else {
            fill
        }
        val flatBorder = if (colors.isLight) {
            accent.copy(alpha = 0.16f)
        } else {
            Color.White.copy(alpha = 0.18f)
        }
        Box(
            modifier = modifier
                .clip(shape)
                .background(flatFill)
                .border(0.75.dp, flatBorder, shape),
            contentAlignment = Alignment.Center,
            content = content,
        )
        return
    }

    val resolvedFill = if (fill == colors.iconGlassFill) {
        lerp(Color.White, colors.backgroundSecondary, if (colors.isLight) 0.22f else 0.85f)
            .copy(alpha = if (colors.isLight) 0.88f else 0.76f)
    } else {
        fill
    }
    val rimBrush = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = if (colors.isLight) 0.85f else 0.36f),
            colors.iconGlassBorder.copy(alpha = if (colors.isLight) 0.45f else 0.50f),
        ),
    )
    val sheenBrush = Brush.verticalGradient(
        0.0f to Color.White.copy(alpha = if (colors.isLight) 0.22f else 0.12f),
        1.0f to Color.Transparent,
    )
    val dropShadow = Color.Black.copy(alpha = if (colors.isLight) 0.12f else 0.28f)
    val shadowModifier = if (resolvedFill.alpha >= 0.82f) {
        Modifier.shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = dropShadow,
            spotColor = dropShadow,
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(shadowModifier)
            .clip(shape)
            .background(resolvedFill)
            .background(sheenBrush)
            .border(0.8.dp, rimBrush, shape),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = JoyDimensions.MinTouchTarget,
    iconSize: Dp = 22.dp,
    enabled: Boolean = true,
    fill: Color = JoyTheme.colors.iconGlassFill,
    tint: Color = JoyTheme.colors.iconPrimary,
    floating: Boolean = true,
) {
    GlassIconBadge(
        modifier = modifier
            .size(size)
            .glassClickable(enabled = enabled, onClick = onClick),
        shape = CircleShape,
        fill = fill,
        floating = floating,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else JoyTheme.colors.iconDisabled,
            modifier = Modifier.size(iconSize),
        )
    }
}
package com.example.joyit.core.designsystem.neumorph

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.glass.glassClickable
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme

@Composable
fun NeumorphIconBadge(
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    fill: Color = JoyTheme.colors.neuSurface,
    elevation: Dp = 4.dp,
    floating: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = JoyTheme.colors
    val subtleSurface = if (colors.isLight) {
        lerp(colors.neuSurface, Color.White, 0.08f)
    } else {
        lerp(colors.neuSurface, Color.White, 0.025f)
    }
    val resolvedSurface = if (fill == colors.iconGlassFill || fill == colors.glassPrimary || fill == colors.neuSurface) {
        subtleSurface
    } else {
        fill
    }
    val neuOffset = if (floating) 4.dp else if (elevation >= 6.dp) 3.5.dp else 2.6.dp
    val neuBlur = if (floating) 9.dp else if (elevation >= 6.dp) 7.5.dp else 5.5.dp
    Box(
        modifier = modifier
            .neumorphicShadow(
                shape = shape,
                surfaceColor = resolvedSurface,
                offset = neuOffset,
                blur = neuBlur,
                isCircle = shape == CircleShape,
                floating = floating,
            )
            .clip(shape),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
fun NeumorphIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = JoyDimensions.MinTouchTarget,
    iconSize: Dp = 22.dp,
    enabled: Boolean = true,
    fill: Color = JoyTheme.colors.neuSurface,
    tint: Color = if (JoyTheme.colors.isLight) JoyTheme.colors.accentStart else JoyTheme.colors.accentEnd,
    floating: Boolean = false,
) {
    NeumorphIconBadge(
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
package com.example.joyit.core.designsystem.neumorph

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
    floating: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = JoyTheme.colors
    val elevatedSurface = lerp(
        colors.neuSurface,
        Color.White,
        if (colors.isLight) 0.58f else 0.12f,
    )
    val resolvedSurface = if (fill == colors.iconGlassFill || fill == colors.glassPrimary || fill == colors.neuSurface) {
        elevatedSurface
    } else {
        fill
    }
    val rimColor = Color.White.copy(alpha = if (colors.isLight) 0.76f else 0.14f)
    Box(
        modifier = modifier
            .neumorphicShadow(
                shape = shape,
                surfaceColor = resolvedSurface,
                offset = if (elevation >= 6.dp) 4.dp else 2.5.dp,
                blur = if (elevation >= 6.dp) 8.5.dp else 5.5.dp,
                isCircle = shape == CircleShape,
                floating = true,
            )
            .clip(shape)
            .border(0.6.dp, rimColor, shape),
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
    floating: Boolean = true,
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
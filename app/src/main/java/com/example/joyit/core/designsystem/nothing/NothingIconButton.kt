package com.example.joyit.core.designsystem.nothing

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.glass.glassClickable
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme

@Composable
fun NothingIconBadge(
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    fill: Color = JoyTheme.colors.nothingSurface,
    floating: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = JoyTheme.colors
    val resolvedFill = if (fill == colors.iconGlassFill || fill == colors.glassPrimary || fill == colors.neuSurface) {
        colors.nothingSurface
    } else {
        fill
    }
    val borderColor = if (floating) colors.nothingDot else colors.nothingBorder
    Box(
        modifier = modifier
            .clip(shape)
            .background(resolvedFill)
            .border(1.dp, borderColor, shape),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
fun NothingIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = JoyDimensions.MinTouchTarget,
    iconSize: Dp = 22.dp,
    enabled: Boolean = true,
    fill: Color = JoyTheme.colors.nothingSurface,
    tint: Color = if (JoyTheme.colors.isLight) JoyTheme.colors.accentStart else JoyTheme.colors.accentEnd,
    floating: Boolean = false,
) {
    NothingIconBadge(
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
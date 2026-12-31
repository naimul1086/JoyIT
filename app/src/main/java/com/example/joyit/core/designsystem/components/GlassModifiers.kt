package com.example.joyit.core.designsystem.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.glass.accentGlowShadow as glassAccentGlowShadow
import com.example.joyit.core.designsystem.glass.glassClickable as implGlassClickable
import com.example.joyit.core.designsystem.glass.liquidGlassBodyBrush as implBodyBrush
import com.example.joyit.core.designsystem.glass.liquidGlassRimBrush as implRimBrush
import com.example.joyit.core.designsystem.glass.liquidGlassSheenBrush as implSheenBrush
import com.example.joyit.core.designsystem.neumorph.neumorphicInset as implNeumorphicInset
import com.example.joyit.core.designsystem.neumorph.neumorphicShadow as implNeumorphicShadow
import com.example.joyit.core.designsystem.theme.JoyColors

fun Modifier.glassClickable(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = Role.Button,
    onClick: () -> Unit,
): Modifier = implGlassClickable(enabled = enabled, onClickLabel = onClickLabel, role = role, onClick = onClick)

fun Modifier.neumorphicShadow(
    shape: Shape = RoundedCornerShape(20.dp),
    surfaceColor: Color? = null,
    offset: Dp = 4.5.dp,
    blur: Dp = 10.dp,
    cornerRadius: Dp = 20.dp,
    isCircle: Boolean = false,
    floating: Boolean = false,
): Modifier = implNeumorphicShadow(
    shape = shape,
    surfaceColor = surfaceColor,
    offset = offset,
    blur = blur,
    cornerRadius = cornerRadius,
    isCircle = isCircle,
    floating = floating,
)

fun Modifier.neumorphicInset(
    shape: Shape = RoundedCornerShape(20.dp),
    insetColor: Color? = null,
    depth: Dp = 4.dp,
    blur: Dp = 4.5.dp,
): Modifier = implNeumorphicInset(
    shape = shape,
    surfaceColor = insetColor,
    offset = (depth * 0.5f).coerceIn(1.5.dp, 3.dp),
    blur = blur,
)

fun Modifier.neumorphicInset(
    shape: Shape,
    offset: Dp,
    blur: Dp = 4.5.dp,
    cornerRadius: Dp = 20.dp,
    isCircle: Boolean = false,
    insetColor: Color? = null,
): Modifier = implNeumorphicInset(
    shape = if (isCircle) CircleShape else shape,
    surfaceColor = insetColor,
    offset = offset,
    blur = blur,
    cornerRadius = cornerRadius,
    isCircle = isCircle,
)

fun Modifier.accentGlowShadow(
    glowColor: Color,
    offsetY: Dp = 3.dp,
    blur: Dp = 9.dp,
    cornerRadius: Dp = 22.dp,
    isCircle: Boolean = false,
): Modifier = glassAccentGlowShadow(
    glowColor = glowColor,
    offsetY = offsetY,
    blur = blur,
    cornerRadius = cornerRadius,
    isCircle = isCircle,
)

fun liquidGlassBodyBrush(
    colors: JoyColors,
    baseFill: Color = colors.glassPrimary,
    floating: Boolean = false,
): Brush = implBodyBrush(colors = colors, baseFill = baseFill, floating = floating)

fun liquidGlassSheenBrush(
    colors: JoyColors,
    floating: Boolean = false,
): Brush = implSheenBrush(colors = colors, floating = floating)

fun liquidGlassRimBrush(colors: JoyColors): Brush = implRimBrush(colors = colors)
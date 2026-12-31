package com.example.joyit.core.designsystem.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.neumorph.neumorphicInset as baseNeumorphicInset
import com.example.joyit.core.designsystem.neumorph.neumorphicShadow as baseNeumorphicShadow

@Composable
fun Modifier.neumorphicShadow(
    shape: Shape = RoundedCornerShape(20.dp),
    elevation: Dp = 6.dp,
    offset: Dp = 4.5.dp,
    spread: Dp = 0.dp,
    blur: Dp = 10.dp,
    cornerRadius: Dp = 20.dp,
    depth: Dp = 4.dp,
    isCircle: Boolean = false,
    surfaceColor: Color? = null,
    floating: Boolean = false,
): Modifier = this.baseNeumorphicShadow(
    shape = shape,
    surfaceColor = surfaceColor,
    offset = offset,
    blur = blur,
    cornerRadius = cornerRadius,
    isCircle = isCircle,
    floating = floating,
    elevation = elevation,
    spread = spread,
    depth = depth,
)

@Composable
fun Modifier.neumorphicInset(
    shape: Shape = RoundedCornerShape(12.dp),
    elevation: Dp = 4.dp,
    depth: Dp = 4.dp,
    offset: Dp = 2.dp,
    blur: Dp = 4.5.dp,
    cornerRadius: Dp = 12.dp,
    insetColor: Color? = null,
    isCircle: Boolean = false,
): Modifier = this.baseNeumorphicInset(
    shape = if (isCircle) CircleShape else shape,
    surfaceColor = insetColor,
    offset = offset,
    blur = blur,
    cornerRadius = cornerRadius,
    isCircle = isCircle,
)
package com.example.joyit.core.designsystem.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun Modifier.neumorphicShadow(
    shape: Shape,
    elevation: Dp,
    offset: Dp = 3.dp,
    spread: Dp = 0.dp,
    blur: Dp = 6.dp,
    cornerRadius: Dp = 12.dp,
    depth: Dp = 4.dp,
    isCircle: Boolean = false,
): Modifier = this.neumorphicShadow(shape, offset = offset)

@Composable
fun Modifier.neumorphicShadow(
    shape: Shape,
    spread: Dp,
    offset: Dp = 3.dp,
    blur: Dp = 6.dp,
    cornerRadius: Dp = 12.dp,
    surfaceColor: Color? = null,
    isCircle: Boolean = false,
): Modifier = this.neumorphicShadow(shape, offset = offset)

@Composable
fun Modifier.neumorphicShadow(
    shape: Shape,
    depth: Dp,
    offset: Dp = 3.dp,
    blur: Dp = 6.dp,
    cornerRadius: Dp = 12.dp,
    isCircle: Boolean = false,
): Modifier = this.neumorphicShadow(shape, offset = offset)

@Composable
fun Modifier.neumorphicShadow(
    cornerRadius: Dp,
    offset: Dp = 3.dp,
    blur: Dp = 6.dp,
    spread: Dp = 0.dp,
    elevation: Dp = 4.dp,
    depth: Dp = 4.dp,
    isCircle: Boolean = false,
): Modifier = this.neumorphicShadow(
    shape = if (isCircle) CircleShape else RoundedCornerShape(cornerRadius),
    offset = offset,
)

@Composable
fun Modifier.neumorphicInset(
    shape: Shape,
    elevation: Dp,
    offset: Dp = 2.dp,
    blur: Dp = 5.dp,
    cornerRadius: Dp = 12.dp,
    depth: Dp = 4.dp,
    insetColor: Color? = null,
    isCircle: Boolean = false,
): Modifier = this.neumorphicInset(
    shape = shape,
    insetColor = insetColor,
    offset = offset,
    blur = blur,
    cornerRadius = cornerRadius,
    isCircle = isCircle,
)

@Composable
fun Modifier.neumorphicInset(
    shape: Shape,
    depth: Dp,
    offset: Dp = 2.dp,
    blur: Dp = 5.dp,
    cornerRadius: Dp = 12.dp,
    insetColor: Color? = null,
    isCircle: Boolean = false,
): Modifier = this.neumorphicInset(
    shape = shape,
    insetColor = insetColor,
    offset = offset,
    blur = blur,
    cornerRadius = cornerRadius,
    isCircle = isCircle,
)

@Composable
fun Modifier.neumorphicInset(
    cornerRadius: Dp,
    depth: Dp = 4.dp,
    elevation: Dp = 4.dp,
    offset: Dp = 2.dp,
    blur: Dp = 5.dp,
    insetColor: Color? = null,
    isCircle: Boolean = false,
): Modifier = this.neumorphicInset(
    shape = if (isCircle) CircleShape else RoundedCornerShape(cornerRadius),
    insetColor = insetColor,
    offset = offset,
    blur = blur,
    cornerRadius = cornerRadius,
    isCircle = isCircle,
)
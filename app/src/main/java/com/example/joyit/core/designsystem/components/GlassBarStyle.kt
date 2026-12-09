package com.example.joyit.core.designsystem.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyTheme

val GlassBarShape = RoundedCornerShape(18.dp)
val GlassBarInnerShape = RoundedCornerShape(14.dp)

@Composable
fun glassBarFill(): Color = JoyTheme.colors.barFill

@Composable
fun glassBarIdleTint(): Color = JoyTheme.colors.barIdle

@Composable
fun glassBarActiveTint(): Color = JoyTheme.colors.barText

@Composable
fun glassBarIndicator(): Color = JoyTheme.colors.accentGlow
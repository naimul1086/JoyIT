package com.example.joyit.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.dp

@Immutable
data class JoyShapes(
    val small: RoundedCornerShape = RoundedCornerShape(12.dp),
    val button: RoundedCornerShape = RoundedCornerShape(16.dp),
    val card: RoundedCornerShape = RoundedCornerShape(22.dp),
    val panel: RoundedCornerShape = RoundedCornerShape(24.dp),
    val dialog: RoundedCornerShape = RoundedCornerShape(28.dp),
    val navigation: RoundedCornerShape = RoundedCornerShape(32.dp),
    val sheet: RoundedCornerShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    val pill: RoundedCornerShape = RoundedCornerShape(percent = 50),
)
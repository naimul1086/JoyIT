package com.example.joyit.core.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.joyit.core.designsystem.glass.LiquidGlassButton
import com.example.joyit.core.designsystem.neumorph.NeumorphButton
import com.example.joyit.core.designsystem.nothing.NothingButton
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.designsystem.theme.JoyUiStyle

enum class JoyButtonSize {
    COMPACT,
    STANDARD,
    HERO,
}

@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    fill: Color = JoyTheme.colors.controlGlass,
    size: JoyButtonSize = JoyButtonSize.STANDARD,
) {
    when (JoyTheme.uiStyle) {
        JoyUiStyle.GLASS -> LiquidGlassButton(text, onClick, modifier, icon, enabled, fill, size)
        JoyUiStyle.NEUMORPH -> NeumorphButton(text, onClick, modifier, icon, enabled, fill, size)
        JoyUiStyle.NOTHING -> NothingButton(text, onClick, modifier, icon, enabled, fill, size)
    }
}
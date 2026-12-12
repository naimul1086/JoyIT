package com.example.joyit.core.designsystem.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.example.joyit.core.designsystem.glass.LiquidGlassCard
import com.example.joyit.core.designsystem.neumorph.NeumorphCard
import com.example.joyit.core.designsystem.nothing.NothingCard
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.designsystem.theme.JoyUiStyle

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    fill: Color = JoyTheme.colors.glassPrimary,
    contentPadding: Dp = JoyDimensions.CardPadding,
    content: @Composable ColumnScope.() -> Unit,
) {
    when (JoyTheme.uiStyle) {
        JoyUiStyle.GLASS -> LiquidGlassCard(modifier, onClick, fill, contentPadding, content)
        JoyUiStyle.NEUMORPH -> NeumorphCard(modifier, onClick, fill, contentPadding, content)
        JoyUiStyle.NOTHING -> NothingCard(modifier, onClick, fill, contentPadding, content)
    }
}
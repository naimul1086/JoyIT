package com.example.joyit.core.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.glass.LiquidGlassProgressIndicator
import com.example.joyit.core.designsystem.neumorph.NeumorphProgressIndicator
import com.example.joyit.core.designsystem.nothing.NothingProgressIndicator
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.designsystem.theme.JoyUiStyle

@Composable
fun GlassProgressIndicator(
    progress: Float,
    modifier: Modifier = Modifier,
    buffered: Float = 0f,
    height: Dp = 4.dp,
    activeColor: Color = JoyTheme.colors.accentEnd,
    trackColor: Color = JoyTheme.colors.progressTrack,
    bufferColor: Color = JoyTheme.colors.bufferTrack,
    activeStartColor: Color? = JoyTheme.colors.accentStart,
    glass: Boolean = true,
) {
    when (JoyTheme.uiStyle) {
        JoyUiStyle.GLASS -> LiquidGlassProgressIndicator(
            progress = progress,
            modifier = modifier,
            buffered = buffered,
            height = height,
            activeColor = activeColor,
            trackColor = trackColor,
            bufferColor = bufferColor,
            activeStartColor = activeStartColor,
            glass = glass,
        )
        JoyUiStyle.NEUMORPH -> NeumorphProgressIndicator(
            progress = progress,
            modifier = modifier,
            buffered = buffered,
            height = height,
            activeColor = activeColor,
            trackColor = trackColor,
            bufferColor = bufferColor,
            activeStartColor = activeStartColor,
        )
        JoyUiStyle.NOTHING -> NothingProgressIndicator(
            progress = progress,
            modifier = modifier,
            buffered = buffered,
            height = height,
            activeColor = activeColor,
            trackColor = trackColor,
            bufferColor = bufferColor,
        )
    }
}
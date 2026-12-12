package com.example.joyit.core.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.layer.GraphicsLayer
import com.example.joyit.core.designsystem.glass.LiquidGlassSegmentedControl
import com.example.joyit.core.designsystem.neumorph.NeumorphSegmentedControl
import com.example.joyit.core.designsystem.nothing.NothingSegmentedControl
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.designsystem.theme.JoyUiStyle

@Composable
fun GlassSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    backdropLayer: GraphicsLayer? = null,
    backdropOriginInRoot: Offset = Offset.Zero,
) {
    when (JoyTheme.uiStyle) {
        JoyUiStyle.GLASS -> LiquidGlassSegmentedControl(options, selectedIndex, onSelect, modifier, backdropLayer, backdropOriginInRoot)
        JoyUiStyle.NEUMORPH -> NeumorphSegmentedControl(options, selectedIndex, onSelect, modifier)
        JoyUiStyle.NOTHING -> NothingSegmentedControl(options, selectedIndex, onSelect, modifier)
    }
}
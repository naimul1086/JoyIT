package com.example.joyit.core.designsystem.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.glass.LiquidGlassToolbar
import com.example.joyit.core.designsystem.neumorph.NeumorphToolbar
import com.example.joyit.core.designsystem.nothing.NothingToolbar
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.designsystem.theme.JoyUiStyle

class ToolbarSearch(
    val active: Boolean,
    val query: String,
    val onQueryChange: (String) -> Unit,
    val onOpen: () -> Unit,
    val onClose: () -> Unit,
    val placeholder: String = "Search videos",
)

@Composable
fun GlassToolbar(
    title: String,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    titleContent: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    search: ToolbarSearch? = null,
    endSpacer: Dp = 0.dp,
) {
    when (JoyTheme.uiStyle) {
        JoyUiStyle.GLASS -> LiquidGlassToolbar(title, modifier, leading, titleContent, actions, search, endSpacer)
        JoyUiStyle.NEUMORPH -> NeumorphToolbar(title, modifier, leading, titleContent, actions, search, endSpacer)
        JoyUiStyle.NOTHING -> NothingToolbar(title, modifier, leading, titleContent, actions, search, endSpacer)
    }
}
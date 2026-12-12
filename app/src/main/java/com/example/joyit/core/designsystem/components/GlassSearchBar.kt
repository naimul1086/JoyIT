package com.example.joyit.core.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.glass.LiquidGlassSearchBar
import com.example.joyit.core.designsystem.neumorph.NeumorphSearchBar
import com.example.joyit.core.designsystem.nothing.NothingSearchBar
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.designsystem.theme.JoyUiStyle

@Composable
fun GlassSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search videos",
    height: Dp = 52.dp,
    focusRequester: FocusRequester? = null,
    onCloseClick: (() -> Unit)? = null,
) {
    when (JoyTheme.uiStyle) {
        JoyUiStyle.GLASS -> LiquidGlassSearchBar(query, onQueryChange, modifier, placeholder, height, focusRequester, onCloseClick)
        JoyUiStyle.NEUMORPH -> NeumorphSearchBar(query, onQueryChange, modifier, placeholder, height, focusRequester, onCloseClick)
        JoyUiStyle.NOTHING -> NothingSearchBar(query, onQueryChange, modifier, placeholder, height, focusRequester, onCloseClick)
    }
}
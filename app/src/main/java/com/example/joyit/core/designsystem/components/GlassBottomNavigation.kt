package com.example.joyit.core.designsystem.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.glass.LiquidGlassBottomNavigation
import com.example.joyit.core.designsystem.neumorph.NeumorphBottomNavigation
import com.example.joyit.core.designsystem.nothing.NothingBottomNavigation
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.designsystem.theme.JoyUiStyle

val GlassNavHeight = 56.dp
val GlassNavShape = CircleShape

data class GlassNavItem(
    val label: String,
    val icon: ImageVector,
)

@Composable
fun GlassBottomNavigation(
    items: List<GlassNavItem>,
    selectedIndex: Int,
    onItemClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    backdropLayer: GraphicsLayer? = null,
    backdropOriginInRoot: Offset = Offset.Zero,
) {
    when (JoyTheme.uiStyle) {
        JoyUiStyle.GLASS -> LiquidGlassBottomNavigation(
            items = items,
            selectedIndex = selectedIndex,
            onItemClick = onItemClick,
            modifier = modifier,
            backdropLayer = backdropLayer,
            backdropOriginInRoot = backdropOriginInRoot,
        )
        JoyUiStyle.NEUMORPH -> NeumorphBottomNavigation(
            items = items,
            selectedIndex = selectedIndex,
            onItemClick = onItemClick,
            modifier = modifier,
        )
        JoyUiStyle.NOTHING -> NothingBottomNavigation(
            items = items,
            selectedIndex = selectedIndex,
            onItemClick = onItemClick,
            modifier = modifier,
        )
    }
}
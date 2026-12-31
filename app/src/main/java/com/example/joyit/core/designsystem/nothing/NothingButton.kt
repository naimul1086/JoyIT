package com.example.joyit.core.designsystem.nothing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.joyit.core.designsystem.components.JoyButtonSize
import com.example.joyit.core.designsystem.glass.glassClickable
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme

@Composable
fun NothingButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    fill: Color = JoyTheme.colors.nothingSurface,
    size: JoyButtonSize = JoyButtonSize.STANDARD,
) {
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val resolvedFill = if (fill == colors.controlGlass) colors.nothingSurface else fill
    val buttonHeight = when (size) {
        JoyButtonSize.COMPACT -> 34.dp
        JoyButtonSize.STANDARD -> 40.dp
        JoyButtonSize.HERO -> 46.dp
    }
    val horizontalPad = when (size) {
        JoyButtonSize.COMPACT -> 13.dp
        JoyButtonSize.STANDARD -> 16.dp
        JoyButtonSize.HERO -> 20.dp
    }
    val iconSize = when (size) {
        JoyButtonSize.COMPACT -> 16.dp
        JoyButtonSize.STANDARD -> 18.dp
        JoyButtonSize.HERO -> 20.dp
    }
    val textStyle = when (size) {
        JoyButtonSize.COMPACT -> JoyTheme.typography.labelMedium.copy(fontSize = 12.5.sp)
        JoyButtonSize.STANDARD -> JoyTheme.typography.titleMedium.copy(fontSize = 14.sp)
        JoyButtonSize.HERO -> JoyTheme.typography.titleMedium
    }

    NothingSurface(
        modifier = modifier
            .height(buttonHeight)
            .glassClickable(enabled = enabled, onClick = onClick),
        shape = CircleShape,
        fill = resolvedFill,
        borderWidth = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = horizontalPad),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (size == JoyButtonSize.COMPACT) 6.dp else 8.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) accent else colors.iconDisabled,
                    modifier = Modifier.size(iconSize),
                )
            }
            Text(
                text = text,
                style = textStyle,
                color = if (enabled) colors.textPrimary else colors.textDisabled,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun NothingCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    fill: Color = JoyTheme.colors.nothingSurface,
    contentPadding: Dp = JoyDimensions.CardPadding,
    content: @Composable ColumnScope.() -> Unit,
) {
    val clickModifier = if (onClick != null) Modifier.glassClickable(onClick = onClick) else Modifier
    NothingSurface(
        modifier = modifier.then(clickModifier),
        shape = JoyTheme.shapes.card,
        fill = fill,
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}
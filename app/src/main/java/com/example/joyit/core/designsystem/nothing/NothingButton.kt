package com.example.joyit.core.designsystem.nothing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
) {
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val resolvedFill = if (fill == colors.controlGlass) colors.nothingSurface else fill
    NothingSurface(
        modifier = modifier
            .heightIn(min = JoyDimensions.MinTouchTarget)
            .glassClickable(enabled = enabled, onClick = onClick),
        shape = CircleShape,
        fill = resolvedFill,
        borderWidth = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) accent else colors.iconDisabled,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = text,
                style = JoyTheme.typography.titleMedium,
                color = if (enabled) colors.textPrimary else colors.textDisabled,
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
package com.example.joyit.core.designsystem.neumorph

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.joyit.core.designsystem.theme.JoyTheme

/**
 * Calibrated Solid Neumorph Segmented Control:
 * Separate spaced pills with clean gaps — unselected options float with elevated drop shadow,
 * while the active option presses inward with crisp clipped inner shadow and accent ink.
 */
@Composable
fun NeumorphSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (options.isEmpty()) return
    val colors = JoyTheme.colors
    val pillShape = CircleShape
    val safeSelected = selectedIndex.coerceIn(0, options.lastIndex)
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEachIndexed { index, label ->
            val isSelected = index == safeSelected
            val pillModifier = if (isSelected) {
                Modifier
                    .neumorphicInset(
                        shape = pillShape,
                        surfaceColor = colors.neuInset,
                        offset = 2.6.dp,
                        blur = 5.5.dp,
                        cornerRadius = 19.dp,
                    )
                    .clip(pillShape)
                    .border(0.9.dp, accent.copy(alpha = 0.58f), pillShape)
            } else {
                Modifier
                    .neumorphicShadow(
                        shape = pillShape,
                        surfaceColor = colors.neuSurface,
                        offset = 4.5.dp,
                        blur = 9.dp,
                        cornerRadius = 19.dp,
                    )
                    .clip(pillShape)
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .then(pillModifier)
                    .semantics { this.selected = isSelected }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.RadioButton,
                        onClick = { onSelect(index) },
                    )
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = JoyTheme.typography.labelMedium.copy(
                        fontSize = 12.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (isSelected) accent else colors.textSecondary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
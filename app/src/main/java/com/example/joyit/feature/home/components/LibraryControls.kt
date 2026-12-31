package com.example.joyit.feature.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.joyit.core.designsystem.components.GlassIconButton
import com.example.joyit.core.designsystem.components.GlassSurface
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.domain.model.VideoSort
import java.util.Locale

@Composable
fun LibraryHeader(
    count: Int,
    sort: VideoSort,
    ascending: Boolean,
    isGrid: Boolean,
    onSortSelected: (VideoSort) -> Unit,
    onToggleLayout: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = "All Videos ($count)",
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = JoyDimensions.ScreenHorizontal),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (isNothing) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
                Text(
                    text = "// ${title.uppercase(Locale.ROOT)}",
                    style = JoyTheme.typography.titleLarge.copy(
                        fontSize = 16.sp,
                        letterSpacing = 0.6.sp,
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Text(
                text = title,
                style = JoyTheme.typography.titleLarge,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        actions()
        SortMenuButton(
            sort = sort,
            ascending = ascending,
            onSortSelected = onSortSelected,
        )
        GlassIconButton(
            icon = if (isGrid) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
            contentDescription = if (isGrid) "Switch to list view" else "Switch to grid view",
            onClick = onToggleLayout,
            size = 36.dp,
            iconSize = 18.dp,
        )
    }
}

@Composable
fun SortMenuButton(
    sort: VideoSort,
    ascending: Boolean,
    onSortSelected: (VideoSort) -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = "Sort videos",
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val density = LocalDensity.current
    var expanded by remember { mutableStateOf(false) }
    val shadowPad = 16.dp

    val popupFill = when {
        isNothing -> colors.nothingSurface
        colors.isNeumorph -> colors.neuSurface
        colors.isLight -> Color.White.copy(alpha = 0.84f)
        else -> colors.backgroundSecondary.copy(alpha = 0.82f)
    }

    Box(modifier = modifier) {
        GlassIconButton(
            icon = Icons.AutoMirrored.Rounded.Sort,
            contentDescription = contentDescription,
            onClick = { expanded = true },
            size = 36.dp,
            iconSize = 18.dp,
        )

        if (expanded) {
            Popup(
                alignment = Alignment.TopEnd,
                offset = with(density) {
                    IntOffset(shadowPad.roundToPx(), (40.dp - shadowPad).roundToPx())
                },
                onDismissRequest = { expanded = false },
                properties = PopupProperties(focusable = true),
            ) {
                Box(modifier = Modifier.padding(shadowPad)) {
                    GlassSurface(
                        modifier = Modifier.width(204.dp),
                        shape = JoyTheme.shapes.card,
                        fill = popupFill,
                        elevation = 12.dp,
                        floating = true,
                    ) {
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            Text(
                                text = if (isNothing) "SORT BY" else "Sort by",
                                style = if (isNothing) {
                                    JoyTheme.typography.labelMedium.copy(letterSpacing = 0.7.sp)
                                } else {
                                    JoyTheme.typography.bodySmall
                                },
                                color = colors.textTertiary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                            )
                            VideoSort.entries.forEach { option ->
                                SortRow(
                                    option = option,
                                    selected = option == sort,
                                    ascending = ascending,
                                    onClick = {
                                        onSortSelected(option)
                                        expanded = false
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SortRow(
    option: VideoSort,
    selected: Boolean,
    ascending: Boolean,
    onClick: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val rowBg = when {
        !selected -> Color.Transparent
        isNothing -> accent.copy(alpha = 0.14f)
        isNeumorph -> accent.copy(alpha = if (colors.isLight) 0.14f else 0.22f)
        else -> accent.copy(alpha = 0.13f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 1.dp)
            .clip(JoyTheme.shapes.small)
            .background(rowBg)
            .then(
                if (isNothing && selected) {
                    Modifier.border(0.9.dp, accent.copy(alpha = 0.55f), JoyTheme.shapes.small)
                } else {
                    Modifier
                },
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = option.label,
            style = if (selected) {
                JoyTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
            } else {
                JoyTheme.typography.bodyLarge
            },
            color = if (selected) colors.textPrimary else colors.textSecondary,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                imageVector = if (ascending) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                contentDescription = if (ascending) "Ascending" else "Descending",
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
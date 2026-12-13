package com.example.joyit.feature.recyclebin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.joyit.core.designsystem.components.GlassButton
import com.example.joyit.core.designsystem.components.GlassCard
import com.example.joyit.core.designsystem.components.GlassIconButton
import com.example.joyit.core.designsystem.components.GlassToolbar
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.util.formatSize
import com.example.joyit.domain.model.MediaType
import com.example.joyit.domain.model.TrashedItem
import com.example.joyit.domain.model.toTarget
import com.example.joyit.feature.files.LocalMediaActions

@Composable
fun RecycleBinScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    viewModel: RecycleBinViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val actions = LocalMediaActions.current
    val colors = JoyTheme.colors
    val h = JoyDimensions.ScreenHorizontal
    // Reload when the screen opens and after every restore or delete.
    LaunchedEffect(actions.changeTick) { viewModel.refresh() }

    val selectedItems = state.items.filter { it.key in state.selected }
    val allSelected = state.items.isNotEmpty() && selectedItems.size == state.items.size

    Column(modifier = Modifier.fillMaxSize()) {
        GlassToolbar(
            title = "Recycle bin",
            leading = {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    size = 40.dp,
                    iconSize = 20.dp,
                )
            },
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(
                top = 12.dp,
                bottom = contentPadding.calculateBottomPadding() + JoyDimensions.SpaceStandard,
            ),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            when {
                !state.supported -> item(key = "unsupported") {
                    GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = h)) {
                        Text("Not available on this phone", style = JoyTheme.typography.titleLarge, color = colors.textPrimary)
                        Text(
                            "A recycle bin needs Android 11 or newer. On this Android version deleted files are removed permanently.",
                            style = JoyTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
                state.isLoading -> Unit
                state.items.isEmpty() -> item(key = "empty") {
                    GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = h)) {
                        Text("Recycle bin is empty", style = JoyTheme.typography.titleLarge, color = colors.textPrimary)
                        Text(
                            "Deleted videos and songs wait here for 30 days before Android removes them for good.",
                            style = JoyTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
                else -> {
                    item(key = "actions") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = h),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Files are removed automatically after 30 days.",
                                style = JoyTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                GlassButton(
                                    text = if (allSelected) "Deselect all" else "Select all",
                                    onClick = { if (allSelected) viewModel.clearSelection() else viewModel.selectAll() },
                                    modifier = Modifier.weight(1f),
                                )
                                GlassButton(
                                    text = "Empty bin",
                                    onClick = {
                                        actions.askDeleteForever(
                                            targets = state.items.map { it.toTarget() },
                                            title = "Empty Recycle bin?",
                                            message = "All ${state.items.size} files will be deleted permanently. This can't be undone.",
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                GlassButton(
                                    text = "Restore (${selectedItems.size})",
                                    enabled = selectedItems.isNotEmpty(),
                                    onClick = {
                                        actions.restore(selectedItems.map { it.toTarget() })
                                        viewModel.clearSelection()
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                GlassButton(
                                    text = "Delete (${selectedItems.size})",
                                    enabled = selectedItems.isNotEmpty(),
                                    onClick = {
                                        actions.askDeleteForever(
                                            targets = selectedItems.map { it.toTarget() },
                                            title = "Delete forever?",
                                            message = "The selected files will be deleted permanently. This can't be undone.",
                                        )
                                        viewModel.clearSelection()
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                    items(state.items, key = { it.key }) { item ->
                        TrashedRow(
                            item = item,
                            selected = item.key in state.selected,
                            onToggle = { viewModel.toggle(item.key) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrashedRow(
    item: TrashedItem,
    selected: Boolean,
    onToggle: () -> Unit,
) {
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassClickable(onClick = onToggle)
            .padding(horizontal = JoyDimensions.ScreenHorizontal, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = if (selected) "Selected" else "Not selected",
            tint = if (selected) accent else accent.copy(alpha = 0.55f),
            modifier = Modifier.size(24.dp),
        )
        Icon(
            imageVector = if (item.type == MediaType.VIDEO) Icons.Rounded.Movie else Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = JoyTheme.typography.bodyLarge,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = buildString {
                    if (item.folder.isNotBlank()) append(item.folder).append(" · ")
                    append(formatSize(item.sizeBytes))
                    append(" · ")
                    append(if (item.daysLeft == 1) "1 day left" else "${item.daysLeft} days left")
                },
                style = JoyTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
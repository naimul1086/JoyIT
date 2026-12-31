package com.example.joyit.feature.nowplaying

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items as lazyRowItems
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.QueueMusic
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.joyit.core.designsystem.components.EqualizerBars
import com.example.joyit.core.designsystem.components.GlassDialog
import com.example.joyit.core.designsystem.components.GlassIconBadge
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.components.neumorphicInset
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.data.local.QueuePresetNames
import com.example.joyit.data.local.SavedQueue
import com.example.joyit.feature.player.components.PlayerPanel

@Composable
fun QueuePanel(
    queue: List<QueueEntry>,
    currentIndex: Int,
    isPlaying: Boolean,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
    savedQueues: List<SavedQueue>? = null,
    onSaveQueue: ((String, String?) -> Unit)? = null,
    onLoadSavedQueue: ((SavedQueue) -> Unit)? = null,
    onDeleteSavedQueue: ((String) -> Unit)? = null,
    vm: NowPlayingViewModel = hiltViewModel(),
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val accentOnInk = if (accent.luminance() > 0.65f) Color(0xFF111111) else Color.White
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (currentIndex - 1).coerceAtLeast(0))

    val vmQueues by vm.savedQueues.collectAsStateWithLifecycle()
    val resolvedSaved = savedQueues ?: vmQueues
    val resolvedSave = onSaveQueue ?: vm::saveCurrentQueue
    val resolvedLoad = onLoadSavedQueue ?: vm::loadSavedQueue
    val resolvedDelete = onDeleteSavedQueue ?: vm::deleteSavedQueue

    var showSaveDialog by remember { mutableStateOf(false) }
    var draftName by remember { mutableStateOf("") }
    var activeSavedId by remember { mutableStateOf<String?>(null) }

    val hasAudioQueue = remember(queue) { queue.any { !it.isVideo } }

    PlayerPanel(
        title = "Up next (${queue.size})",
        onDismiss = onDismiss,
        scrollBody = false,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (hasAudioQueue) {
                MultiQueueBar(
                    savedQueues = resolvedSaved,
                    activeSavedId = activeSavedId,
                    onSaveClick = {
                        draftName = ""
                        showSaveDialog = true
                    },
                    onSavePreset = { preset ->
                        resolvedSave(preset, preset)
                    },
                    onLoadSaved = { saved ->
                        activeSavedId = saved.id
                        resolvedLoad(saved)
                    },
                    onDeleteSaved = { id ->
                        if (activeSavedId == id) activeSavedId = null
                        resolvedDelete(id)
                    },
                )
            }

            LazyColumn(
                state = listState,
                contentPadding = if (isNeumorph || isNothing) PaddingValues(horizontal = 16.dp, vertical = 10.dp) else PaddingValues(0.dp),
                verticalArrangement = Arrangement.spacedBy(if (isNeumorph || isNothing) 10.dp else 0.dp),
            ) {
                itemsIndexed(queue, key = { index, _ -> index }) { index, entry ->
                    val isCurrent = index == currentIndex
                    if (isNothing) {
                        val cardShape = RoundedCornerShape(16.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(cardShape)
                                .background(if (isCurrent) accent.copy(alpha = 0.12f) else colors.nothingSurface)
                                .border(
                                    width = 1.dp,
                                    color = if (isCurrent) accent else colors.nothingBorder,
                                    shape = cardShape,
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = { onSelect(index) },
                                )
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            GlassIconBadge(
                                modifier = Modifier.size(30.dp),
                                shape = CircleShape,
                                elevation = 0.dp,
                                floating = false,
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    style = JoyTheme.typography.labelMedium.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (isCurrent) accent else colors.textTertiary,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.title,
                                    style = if (isCurrent) JoyTheme.typography.titleMedium else JoyTheme.typography.bodyLarge,
                                    color = if (isCurrent) accent else colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (entry.subtitle.isNotBlank()) {
                                    Text(
                                        text = entry.subtitle,
                                        style = JoyTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (isCurrent) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(colors.accentStart, colors.accentEnd))),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    EqualizerBars(
                                        playing = isPlaying,
                                        color = accentOnInk,
                                    )
                                }
                            }
                        }
                    } else if (isNeumorph) {
                        val cardShape = RoundedCornerShape(18.dp)
                        val rowMod = if (isCurrent) {
                            Modifier
                                .neumorphicInset(
                                    shape = cardShape,
                                    insetColor = colors.neuInset,
                                    offset = 2.dp,
                                    blur = 4.5.dp,
                                    cornerRadius = 18.dp,
                                )
                                .clip(cardShape)
                                .border(0.9.dp, accent.copy(alpha = 0.55f), cardShape)
                        } else {
                            Modifier
                                .neumorphicShadow(
                                    shape = cardShape,
                                    surfaceColor = colors.neuSurface,
                                    offset = 3.dp,
                                    blur = 6.dp,
                                    cornerRadius = 18.dp,
                                )
                                .clip(cardShape)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(rowMod)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = { onSelect(index) },
                                )
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            GlassIconBadge(
                                modifier = Modifier.size(30.dp),
                                shape = CircleShape,
                                elevation = 3.dp,
                                floating = false,
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    style = JoyTheme.typography.labelMedium.copy(
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (isCurrent) accent else colors.textTertiary,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.title,
                                    style = if (isCurrent) JoyTheme.typography.titleMedium else JoyTheme.typography.bodyLarge,
                                    color = if (isCurrent) accent else colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (entry.subtitle.isNotBlank()) {
                                    Text(
                                        text = entry.subtitle,
                                        style = JoyTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (isCurrent) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .shadow(
                                            elevation = 6.dp,
                                            shape = CircleShape,
                                            clip = false,
                                            ambientColor = colors.accentGlow.copy(alpha = 0.24f),
                                            spotColor = colors.accentGlow.copy(alpha = 0.24f),
                                        )
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(colors.accentStart, colors.accentEnd))),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    EqualizerBars(
                                        playing = isPlaying,
                                        color = accentOnInk,
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = { onSelect(index) },
                                )
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = JoyTheme.typography.bodySmall,
                                color = if (isCurrent) accent else colors.textTertiary,
                                modifier = Modifier.widthIn(min = 28.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.title,
                                    style = if (isCurrent) JoyTheme.typography.titleMedium else JoyTheme.typography.bodyLarge,
                                    color = if (isCurrent) accent else colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (entry.subtitle.isNotBlank()) {
                                    Text(
                                        text = entry.subtitle,
                                        style = JoyTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (isCurrent) EqualizerBars(playing = isPlaying, color = accent)
                        }
                    }
                }
            }
        }
    }

    val fieldShape = RoundedCornerShape(if (isNeumorph || isNothing) 12.dp else 8.dp)
    GlassDialog(
        visible = showSaveDialog,
        title = "Save queue snapshot",
        message = "Save all audio tracks in this queue for instant one-tap recall later.",
        confirmText = "Save",
        onConfirm = {
            if (draftName.isNotBlank()) {
                resolvedSave(draftName.trim(), null)
                showSaveDialog = false
            }
        },
        dismissText = "Cancel",
        onDismiss = { showSaveDialog = false },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                lazyRowItems(QueuePresetNames, key = { it }) { preset ->
                    QueuePillChip(
                        label = preset,
                        selected = draftName.equals(preset, ignoreCase = true),
                        onClick = { draftName = preset },
                    )
                }
            }
            BasicTextField(
                value = draftName,
                onValueChange = { draftName = it.take(40) },
                singleLine = true,
                textStyle = JoyTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                cursorBrush = SolidColor(accent),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(fieldShape)
                            .background(
                                when {
                                    isNothing -> colors.nothingCanvas
                                    isNeumorph -> colors.neuInset.copy(alpha = 0.85f)
                                    else -> colors.textPrimary.copy(alpha = 0.08f)
                                },
                            )
                            .border(
                                width = 1.dp,
                                color = when {
                                    isNothing -> colors.nothingBorder
                                    isNeumorph -> accent.copy(alpha = 0.35f)
                                    else -> colors.dividerPrimary
                                },
                                shape = fieldShape,
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        if (draftName.isEmpty()) {
                            Text("Queue name (e.g. Workout)", style = JoyTheme.typography.bodyLarge, color = colors.textSecondary)
                        }
                        inner()
                    }
                },
            )
        }
    }
}

@Composable
private fun MultiQueueBar(
    savedQueues: List<SavedQueue>,
    activeSavedId: String?,
    onSaveClick: () -> Unit,
    onSavePreset: (String) -> Unit,
    onLoadSaved: (SavedQueue) -> Unit,
    onDeleteSaved: (String) -> Unit,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val savedByName = remember(savedQueues) {
        savedQueues.associateBy { it.name.lowercase() }
    }

    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item("save_btn") {
            QueueActionChip(
                label = "Save",
                icon = Icons.Rounded.BookmarkAdd,
                onClick = onSaveClick,
            )
        }
        lazyRowItems(savedQueues, key = { "sq_${it.id}" }) { saved ->
            val selected = saved.id == activeSavedId
            val chipShape = if (isNothing) RoundedCornerShape(10.dp) else CircleShape
            val chipMod = when {
                isNothing && selected -> Modifier
                    .clip(chipShape)
                    .background(accent.copy(alpha = 0.22f))
                    .border(1.dp, accent, chipShape)
                isNothing -> Modifier
                    .clip(chipShape)
                    .background(colors.nothingSurface)
                    .border(1.dp, colors.nothingBorder, chipShape)
                isNeumorph && selected -> Modifier
                    .neumorphicInset(
                        shape = chipShape,
                        insetColor = colors.neuInset,
                        offset = 1.6.dp,
                        blur = 3.8.dp,
                        cornerRadius = 16.dp,
                    )
                    .clip(chipShape)
                    .border(0.85.dp, accent.copy(alpha = 0.55f), chipShape)
                isNeumorph -> Modifier
                    .neumorphicShadow(
                        shape = chipShape,
                        surfaceColor = colors.neuSurface,
                        offset = 2.5.dp,
                        blur = 5.5.dp,
                        cornerRadius = 16.dp,
                    )
                    .clip(chipShape)
                selected -> Modifier
                    .clip(chipShape)
                    .background(accent.copy(alpha = 0.18f))
                    .border(0.8.dp, accent, chipShape)
                else -> Modifier
                    .clip(chipShape)
                    .background(colors.glassPrimary)
                    .border(0.7.dp, colors.glassBorder, chipShape)
            }
            Row(
                modifier = Modifier
                    .height(32.dp)
                    .then(chipMod)
                    .glassClickable { onLoadSaved(saved) }
                    .padding(start = 10.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.QueueMusic,
                    contentDescription = null,
                    tint = if (selected) accent else colors.iconSecondary,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "${saved.name} (${saved.audioIds.size})",
                    style = JoyTheme.typography.labelMedium.copy(
                        fontSize = 11.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (selected) accent else colors.textPrimary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .glassClickable { onDeleteSaved(saved.id) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Delete saved queue",
                        tint = colors.textTertiary,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
        lazyRowItems(
            items = QueuePresetNames.filter { it.lowercase() !in savedByName },
            key = { "pr_$it" },
        ) { preset ->
            QueuePillChip(
                label = "+ $preset",
                selected = false,
                onClick = { onSavePreset(preset) },
            )
        }
    }
}

@Composable
private fun QueueActionChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val shape = if (isNothing) RoundedCornerShape(10.dp) else CircleShape
    val mod = when {
        isNothing -> Modifier
            .clip(shape)
            .background(colors.nothingSurfaceElevated)
            .border(1.dp, accent, shape)
        isNeumorph -> Modifier
            .neumorphicShadow(
                shape = shape,
                surfaceColor = colors.neuSurface,
                offset = 2.5.dp,
                blur = 5.5.dp,
                cornerRadius = 16.dp,
            )
            .clip(shape)
            .border(0.7.dp, accent.copy(alpha = 0.45f), shape)
        else -> Modifier
            .clip(shape)
            .background(accent.copy(alpha = 0.16f))
            .border(0.75.dp, accent.copy(alpha = 0.65f), shape)
    }
    Row(
        modifier = Modifier
            .height(32.dp)
            .then(mod)
            .glassClickable(onClick = onClick)
            .padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = label,
            style = JoyTheme.typography.labelMedium.copy(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
            color = accent,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun QueuePillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val shape = if (isNothing) RoundedCornerShape(10.dp) else CircleShape
    val mod = when {
        isNothing && selected -> Modifier
            .clip(shape)
            .background(accent.copy(alpha = 0.22f))
            .border(1.dp, accent, shape)
        isNothing -> Modifier
            .clip(shape)
            .background(colors.nothingSurface)
            .border(1.dp, colors.nothingBorder, shape)
        isNeumorph && selected -> Modifier
            .neumorphicInset(
                shape = shape,
                insetColor = colors.neuInset,
                offset = 1.6.dp,
                blur = 3.8.dp,
                cornerRadius = 16.dp,
            )
            .clip(shape)
            .border(0.85.dp, accent.copy(alpha = 0.55f), shape)
        isNeumorph -> Modifier
            .neumorphicShadow(
                shape = shape,
                surfaceColor = colors.neuSurface,
                offset = 2.5.dp,
                blur = 5.5.dp,
                cornerRadius = 16.dp,
            )
            .clip(shape)
        selected -> Modifier
            .clip(shape)
            .background(accent.copy(alpha = 0.18f))
            .border(0.8.dp, accent, shape)
        else -> Modifier
            .clip(shape)
            .background(colors.glassPrimary)
            .border(0.7.dp, colors.glassBorder, shape)
    }
    Box(
        modifier = Modifier
            .height(32.dp)
            .then(mod)
            .glassClickable(onClick = onClick)
            .padding(horizontal = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = JoyTheme.typography.labelMedium.copy(
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) accent else colors.textSecondary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
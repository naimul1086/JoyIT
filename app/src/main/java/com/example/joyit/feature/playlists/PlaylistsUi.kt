package com.example.joyit.feature.playlists

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items as lazyRowItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.joyit.core.designsystem.components.GlassButton
import com.example.joyit.core.designsystem.components.GlassDialog
import com.example.joyit.core.designsystem.components.GlassIconButton
import com.example.joyit.core.designsystem.components.JoyButtonSize
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.domain.model.AudioItem
import com.example.joyit.domain.model.Playlist
import com.example.joyit.feature.audio.components.SongRow
import com.example.joyit.feature.home.fullSpan
import com.example.joyit.service.playback.MediaIds

/** The list of playlists + optional Smart Auto-Playlists shelf. [itemLabel] is "song" or "video". */
fun LazyGridScope.playlistsTab(
    playlists: List<Playlist>,
    horizontal: Dp,
    onCreate: () -> Unit,
    onOpen: (Playlist) -> Unit,
    onRename: (Playlist) -> Unit,
    onDelete: (Playlist) -> Unit,
    itemLabel: String = "song",
    smartPlaylists: List<SmartAudioPlaylist> = emptyList(),
    onOpenSmart: (SmartAudioPlaylistKind) -> Unit = {},
) {
    if (smartPlaylists.isNotEmpty()) {
        fullSpan("smart_audio_playlists_shelf") {
            SmartAudioPlaylistsShelf(
                smartPlaylists = smartPlaylists,
                horizontal = horizontal,
                onOpenSmart = onOpenSmart,
            )
        }
    }

    fullSpan("playlists_header") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontal),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Playlists (${playlists.size})",
                style = JoyTheme.typography.titleLarge,
                color = JoyTheme.colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            GlassButton(
                text = "New",
                icon = Icons.Rounded.Add,
                onClick = onCreate,
                size = JoyButtonSize.COMPACT,
            )
        }
    }
    if (playlists.isEmpty()) {
        fullSpan("playlists_none") {
            Text(
                text = "No playlists yet. Tap New to make one.",
                style = JoyTheme.typography.bodyMedium,
                color = JoyTheme.colors.textSecondary,
                modifier = Modifier.padding(horizontal = horizontal),
            )
        }
    }
    items(
        items = playlists,
        key = { "pl${it.id}" },
        span = { GridItemSpan(maxLineSpan) },
    ) { playlist ->
        PlaylistRow(
            playlist = playlist,
            itemLabel = itemLabel,
            onClick = { onOpen(playlist) },
            onRename = { onRename(playlist) },
            onDelete = { onDelete(playlist) },
            modifier = Modifier.padding(horizontal = horizontal),
        )
    }
}

@Composable
private fun SmartAudioPlaylistsShelf(
    smartPlaylists: List<SmartAudioPlaylist>,
    horizontal: Dp,
    onOpenSmart: (SmartAudioPlaylistKind) -> Unit,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "SMART MIXES",
            style = JoyTheme.typography.labelMedium.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp,
            ),
            color = colors.textTertiary,
            modifier = Modifier.padding(horizontal = horizontal),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = horizontal, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            lazyRowItems(smartPlaylists, key = { it.kind.name }) { item ->
                val cardShape = RoundedCornerShape(16.dp)
                val icon = when (item.kind) {
                    SmartAudioPlaylistKind.MOST_PLAYED -> Icons.Rounded.AutoGraph
                    SmartAudioPlaylistKind.RECENTLY_ADDED -> Icons.Rounded.AutoAwesome
                    SmartAudioPlaylistKind.FORGOTTEN_GEMS -> Icons.Rounded.LibraryMusic
                    SmartAudioPlaylistKind.HI_RES -> Icons.Rounded.GraphicEq
                }
                val cardMod = when {
                    isNothing -> Modifier
                        .clip(cardShape)
                        .background(colors.nothingSurface)
                        .border(1.dp, colors.nothingBorder, cardShape)
                    isNeumorph -> Modifier
                        .neumorphicShadow(
                            shape = cardShape,
                            surfaceColor = colors.neuSurface,
                            offset = 3.5.dp,
                            blur = 8.dp,
                            cornerRadius = 16.dp,
                        )
                        .clip(cardShape)
                    else -> Modifier
                        .clip(cardShape)
                        .background(colors.glassPrimary)
                        .border(0.75.dp, colors.glassBorder, cardShape)
                }

                Column(
                    modifier = Modifier
                        .width(154.dp)
                        .then(cardMod)
                        .glassClickable { onOpenSmart(item.kind) }
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Text(
                            text = "${item.songs.size}",
                            style = JoyTheme.typography.labelMedium.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = accent,
                        )
                    }
                    Text(
                        text = item.kind.title,
                        style = JoyTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = item.kind.subtitle,
                        style = JoyTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** One opened Smart Audio Playlist: back, Play / Shuffle, then its tracks. */
fun LazyGridScope.smartPlaylistDetailTab(
    smart: SmartAudioPlaylist,
    horizontal: Dp,
    currentMediaId: String?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onPlay: (AudioItem) -> Unit,
) {
    fullSpan("spld_header") {
        Column(
            modifier = Modifier.padding(horizontal = horizontal),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    size = 38.dp,
                    iconSize = 19.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = smart.kind.title,
                        style = JoyTheme.typography.titleLarge,
                        color = JoyTheme.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${smart.kind.subtitle} · ${smart.songs.size} songs",
                        style = JoyTheme.typography.bodySmall,
                        color = JoyTheme.colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (smart.songs.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassButton(
                        text = "Play",
                        icon = Icons.Rounded.PlayArrow,
                        onClick = onPlayAll,
                        size = JoyButtonSize.STANDARD,
                        modifier = Modifier.weight(1f),
                    )
                    GlassButton(
                        text = "Shuffle",
                        icon = Icons.Rounded.Shuffle,
                        onClick = onShuffle,
                        size = JoyButtonSize.STANDARD,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
    if (smart.songs.isEmpty()) {
        fullSpan("spld_none") {
            Text(
                text = "No matching tracks for this smart mix yet. Play some music to populate it.",
                style = JoyTheme.typography.bodyMedium,
                color = JoyTheme.colors.textSecondary,
                modifier = Modifier.padding(horizontal = horizontal),
            )
        }
    }
    itemsIndexed(
        items = smart.songs,
        key = { _, song -> "spls${song.id}" },
        span = { _, _ -> GridItemSpan(maxLineSpan) },
    ) { _, song ->
        SongRow(
            song = song,
            isCurrent = currentMediaId == MediaIds.audio(song.id),
            isPlaying = isPlaying,
            onClick = { onPlay(song) },
        )
    }
}

/** One opened playlist: back, Play / Shuffle, then its songs. */
fun LazyGridScope.playlistDetailTab(
    detail: PlaylistDetail,
    horizontal: Dp,
    currentMediaId: String?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onPlay: (AudioItem) -> Unit,
) {
    fullSpan("pld_header") {
        Column(
            modifier = Modifier.padding(horizontal = horizontal),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    size = 38.dp,
                    iconSize = 19.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = detail.playlist.name,
                        style = JoyTheme.typography.titleLarge,
                        color = JoyTheme.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${detail.songs.size} songs",
                        style = JoyTheme.typography.bodySmall,
                        color = JoyTheme.colors.textSecondary,
                    )
                }
            }
            if (detail.songs.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassButton(
                        text = "Play",
                        icon = Icons.Rounded.PlayArrow,
                        onClick = onPlayAll,
                        size = JoyButtonSize.STANDARD,
                        modifier = Modifier.weight(1f),
                    )
                    GlassButton(
                        text = "Shuffle",
                        icon = Icons.Rounded.Shuffle,
                        onClick = onShuffle,
                        size = JoyButtonSize.STANDARD,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
    if (detail.songs.isEmpty()) {
        fullSpan("pld_none") {
            Text(
                text = "This playlist is empty. Use the three-dot menu on a song and choose Add to playlist.",
                style = JoyTheme.typography.bodyMedium,
                color = JoyTheme.colors.textSecondary,
                modifier = Modifier.padding(horizontal = horizontal),
            )
        }
    }
    itemsIndexed(
        items = detail.songs,
        key = { _, song -> "pls${song.id}" },
        span = { _, _ -> GridItemSpan(maxLineSpan) },
    ) { _, song ->
        SongRow(
            song = song,
            isCurrent = currentMediaId == MediaIds.audio(song.id),
            isPlaying = isPlaying,
            onClick = { onPlay(song) },
        )
    }
}

@Composable
private fun PlaylistRow(
    playlist: Playlist,
    itemLabel: String,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val artShape = RoundedCornerShape(if (isNeumorph || isNothing) 12.dp else 2.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .glassClickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .then(
                    when {
                        isNothing -> Modifier
                            .clip(artShape)
                            .background(colors.nothingSurface)
                            .border(1.dp, colors.nothingBorder, artShape)
                        isNeumorph -> Modifier
                            .neumorphicShadow(
                                shape = artShape,
                                offset = 3.dp,
                                spread = 4.dp,
                            )
                            .clip(artShape)
                            .background(colors.neuSurface)
                        else -> Modifier
                            .clip(artShape)
                            .background(colors.backgroundTertiary)
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(26.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = playlist.name,
                style = JoyTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (playlist.itemCount == 1) "1 $itemLabel" else "${playlist.itemCount} ${itemLabel}s",
                style = JoyTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
        GlassIconButton(
            icon = Icons.Rounded.Edit,
            contentDescription = "Rename",
            onClick = onRename,
            size = 36.dp,
            iconSize = 18.dp,
        )
        GlassIconButton(
            icon = Icons.Rounded.Delete,
            contentDescription = "Delete",
            onClick = onDelete,
            size = 36.dp,
            iconSize = 18.dp,
        )
    }
}

/** Name box used for both creating and renaming. */
@Composable
fun PlaylistNameDialog(
    visible: Boolean,
    title: String,
    initial: String,
    confirmText: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val fieldShape = RoundedCornerShape(if (isNeumorph || isNothing) 12.dp else 8.dp)
    var text by remember(visible, initial) { mutableStateOf(initial) }
    GlassDialog(
        visible = visible,
        title = title,
        message = "",
        confirmText = confirmText,
        onConfirm = { if (text.isNotBlank()) onConfirm(text) },
        dismissText = "Cancel",
        onDismiss = onDismiss,
    ) {
        BasicTextField(
            value = text,
            onValueChange = { text = it.take(60) },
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
                                isNeumorph -> colors.neuCanvas.copy(alpha = 0.78f)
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
                    if (text.isEmpty()) {
                        Text("Playlist name", style = JoyTheme.typography.bodyLarge, color = colors.textSecondary)
                    }
                    inner()
                }
            },
        )
    }
}

@Composable
fun PlaylistDeleteDialog(
    target: Playlist?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    itemsLabel: String = "songs",
) {
    GlassDialog(
        visible = target != null,
        title = "Delete playlist?",
        message = "\"${target?.name.orEmpty()}\" will be removed. Your $itemsLabel are not deleted.",
        confirmText = "Delete",
        onConfirm = onConfirm,
        dismissText = "Cancel",
        onDismiss = onDismiss,
    )
}
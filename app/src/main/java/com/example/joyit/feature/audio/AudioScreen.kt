package com.example.joyit.feature.audio

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.joyit.core.designsystem.components.GlassButton
import com.example.joyit.core.designsystem.components.GlassCard
import com.example.joyit.core.designsystem.components.GlassSearchBar
import com.example.joyit.core.designsystem.components.GlassSegmentedControl
import com.example.joyit.core.designsystem.components.SkeletonBox
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.permission.MediaAccessCard
import com.example.joyit.core.util.smartSearchFilter
import com.example.joyit.domain.model.AudioAlbum
import com.example.joyit.domain.model.AudioItem
import com.example.joyit.domain.model.MediaFolderOption
import com.example.joyit.domain.model.MediaType
import com.example.joyit.domain.model.Playlist
import com.example.joyit.domain.model.toTarget
import com.example.joyit.feature.audio.components.AlbumCard
import com.example.joyit.feature.audio.components.SongRow
import com.example.joyit.feature.files.AlbumActionTarget
import com.example.joyit.feature.files.LocalMediaActions
import com.example.joyit.feature.files.ProvideSelectAll
import com.example.joyit.feature.home.components.SortMenuButton
import com.example.joyit.feature.home.fullSpan
import com.example.joyit.feature.playlists.PlaylistDeleteDialog
import com.example.joyit.feature.playlists.PlaylistNameDialog
import com.example.joyit.feature.playlists.PlaylistsViewModel
import com.example.joyit.feature.playlists.playlistDetailTab
import com.example.joyit.feature.playlists.playlistsTab
import com.example.joyit.service.playback.MediaIds

private sealed interface AudioAlbumDisplayItem {
    data class Device(val album: AudioAlbum) : AudioAlbumDisplayItem
    data class Custom(val option: MediaFolderOption) : AudioAlbumDisplayItem
}

@Composable
fun AudioScreen(
    contentPadding: PaddingValues,
    onOpenAlbum: (Long) -> Unit,
    viewModel: AudioViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = JoyTheme.colors
    val h = JoyDimensions.ScreenHorizontal
    val gate = rememberNotificationGate()
    val mediaActions = LocalMediaActions.current

    val playlistsVm: PlaylistsViewModel = hiltViewModel()
    val playlists by playlistsVm.playlists.collectAsStateWithLifecycle()
    val selectedId by playlistsVm.selectedId.collectAsStateWithLifecycle()
    val detail by playlistsVm.detail.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<Playlist?>(null) }
    var deleteTarget by remember { mutableStateOf<Playlist?>(null) }

    var tab by rememberSaveable { mutableStateOf(0) }
    var queryText by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(queryText) { viewModel.onQueryChange(queryText) }

    val customAudioFolders by remember { mediaActions.customFoldersFlow(MediaType.AUDIO) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val albumDisplayItems = remember(state.albums, customAudioFolders, queryText) {
        val needle = queryText.trim()
        val existingNames = state.albums.mapTo(HashSet()) { it.name.lowercase() }
        val deviceItems = state.albums.map { AudioAlbumDisplayItem.Device(it) }
        val customCandidates = customAudioFolders.filter { it.name.lowercase() !in existingNames }
        val customItems = (if (needle.isEmpty()) {
            customCandidates
        } else {
            smartSearchFilter(customCandidates, needle, { it.name })
        }).map { AudioAlbumDisplayItem.Custom(it) }
        deviceItems + customItems
    }

    ProvideSelectAll {
        val shown: List<AudioItem> = when (tab) {
            0 -> state.songs
            2 -> state.favorites
            3 -> detail?.songs.orEmpty()
            else -> emptyList()
        }
        shown.map { it.toTarget() }
    }

    BackHandler(enabled = tab == 3 && selectedId != null) { playlistsVm.close() }
    DisposableEffect(tab, selectedId) {
        mediaActions.activePlaylistId = if (tab == 3) selectedId else null
        onDispose { mediaActions.activePlaylistId = null }
    }

    val gridState = rememberLazyGridState()
    LaunchedEffect(tab) { gridState.scrollToItem(0) }
    val gridBackdropLayer = rememberGraphicsLayer()
    var gridBackdropOriginInRoot by remember { mutableStateOf(Offset.Zero) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = contentPadding.calculateTopPadding()),
        ) {
            GlassSearchBar(
                query = queryText,
                onQueryChange = { queryText = it },
                placeholder = "Search songs, folders, artists",
                modifier = Modifier.padding(horizontal = h, vertical = 8.dp),
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    state = gridState,
                    modifier = Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { coords ->
                            gridBackdropOriginInRoot = coords.positionInRoot()
                        }
                        .drawWithContent {
                            gridBackdropLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            drawLayer(gridBackdropLayer)
                        },
                    contentPadding = PaddingValues(
                        top = 60.dp,
                        bottom = contentPadding.calculateBottomPadding() + JoyDimensions.SpaceStandard,
                    ),
                    verticalArrangement = Arrangement.spacedBy(if (tab == 1) 16.dp else 8.dp),
                ) {
                    when {
                        state.isLoading -> {
                            repeat(6) { index ->
                                fullSpan("skeleton$index") {
                                    SkeletonBox(
                                        modifier = Modifier
                                            .padding(horizontal = h, vertical = 6.dp)
                                            .fillMaxWidth()
                                            .height(52.dp),
                                    )
                                }
                            }
                        }

                        !state.access.canReadAudio -> {
                            fullSpan("permission") {
                                MediaAccessCard(
                                    partial = false,
                                    onPermissionResult = viewModel::onPermissionResult,
                                    modifier = Modifier.padding(horizontal = h),
                                )
                            }
                        }

                        state.totalSongs == 0 && tab != 1 && tab != 3 -> {
                            fullSpan("empty") {
                                GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = h)) {
                                    Text("No music found", style = JoyTheme.typography.titleLarge, color = colors.textPrimary)
                                    Text(
                                        "Songs stored on this device will appear here.",
                                        style = JoyTheme.typography.bodyMedium,
                                        color = colors.textSecondary,
                                        modifier = Modifier.padding(top = 4.dp),
                                    )
                                }
                            }
                        }

                        tab == 0 -> {
                            fullSpan("songs_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = h),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .height(18.dp)
                                                .clip(CircleShape)
                                                .background(Brush.verticalGradient(listOf(colors.accentStart, colors.accentEnd))),
                                        )
                                        Text(
                                            text = "Songs (${state.songs.size})",
                                            style = JoyTheme.typography.titleLarge,
                                            color = colors.textPrimary,
                                        )
                                    }
                                    SortMenuButton(
                                        sort = state.sort,
                                        ascending = state.ascending,
                                        onSortSelected = viewModel::onSortSelected,
                                        contentDescription = "Sort songs",
                                    )
                                    if (state.songs.isNotEmpty()) {
                                        GlassButton(
                                            text = "Shuffle",
                                            icon = Icons.Rounded.Shuffle,
                                            onClick = { gate { viewModel.playAll(state.songs, shuffle = true) } },
                                        )
                                    }
                                }
                            }
                            if (state.songs.isEmpty()) {
                                fullSpan("songs_none") { NoResults(h) }
                            }
                            itemsIndexed(
                                items = state.songs,
                                key = { _, song -> "s${song.id}" },
                                span = { _, _ -> GridItemSpan(maxLineSpan) },
                            ) { _, song ->
                                SongRow(
                                    song = song,
                                    isCurrent = state.currentMediaId == MediaIds.audio(song.id),
                                    isPlaying = state.isPlaying,
                                    onClick = { gate { viewModel.play(song, state.songs) } },
                                )
                            }
                        }

                        tab == 1 -> {
                            fullSpan("albums_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = h),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .height(18.dp)
                                                .clip(CircleShape)
                                                .background(Brush.verticalGradient(listOf(colors.accentStart, colors.accentEnd))),
                                        )
                                        Text(
                                            text = "Albums (${albumDisplayItems.size})",
                                            style = JoyTheme.typography.titleLarge,
                                            color = colors.textPrimary,
                                        )
                                    }
                                    SortMenuButton(
                                        sort = state.sort,
                                        ascending = state.ascending,
                                        onSortSelected = viewModel::onSortSelected,
                                        contentDescription = "Sort albums",
                                    )
                                }
                            }
                            fullSpan("albums_create") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = h),
                                    horizontalArrangement = Arrangement.Start,
                                ) {
                                    GlassButton(
                                        text = "Create album",
                                        icon = Icons.Rounded.CreateNewFolder,
                                        onClick = { mediaActions.askCreateAlbum(MediaType.AUDIO) },
                                    )
                                }
                            }
                            if (albumDisplayItems.isEmpty()) {
                                fullSpan("albums_none") {
                                    if (queryText.isNotBlank()) {
                                        NoResults(h)
                                    } else {
                                        Text(
                                            text = "No albums yet. Tap Create album to make one.",
                                            style = JoyTheme.typography.bodyMedium,
                                            color = colors.textSecondary,
                                            modifier = Modifier.padding(horizontal = h),
                                        )
                                    }
                                }
                            }
                            itemsIndexed(
                                items = albumDisplayItems,
                                key = { _, item ->
                                    when (item) {
                                        is AudioAlbumDisplayItem.Device -> "al${item.album.albumId}"
                                        is AudioAlbumDisplayItem.Custom -> "cal_${item.option.relativePath}"
                                    }
                                },
                            ) { index, item ->
                                val left = index % 2 == 0
                                val album = when (item) {
                                    is AudioAlbumDisplayItem.Device -> item.album
                                    is AudioAlbumDisplayItem.Custom -> AudioAlbum(
                                        albumId = -1L,
                                        name = item.option.name,
                                        artist = "Empty album",
                                        songCount = 0,
                                        totalDurationMs = 0L,
                                        coverSongUri = "",
                                        albumArtUri = "",
                                    )
                                }
                                val onClick: () -> Unit = when (item) {
                                    is AudioAlbumDisplayItem.Device -> ({ onOpenAlbum(item.album.albumId) })
                                    is AudioAlbumDisplayItem.Custom -> ({
                                        mediaActions.openAlbumMenu(
                                            AlbumActionTarget.CustomFolder(MediaType.AUDIO, item.option),
                                        )
                                    })
                                }
                                val onMenuClick: () -> Unit = when (item) {
                                    is AudioAlbumDisplayItem.Device -> ({
                                        mediaActions.openAlbumMenu(AlbumActionTarget.Audio(item.album))
                                    })
                                    is AudioAlbumDisplayItem.Custom -> ({
                                        mediaActions.openAlbumMenu(
                                            AlbumActionTarget.CustomFolder(MediaType.AUDIO, item.option),
                                        )
                                    })
                                }
                                AlbumCard(
                                    album = album,
                                    onClick = onClick,
                                    onMenuClick = onMenuClick,
                                    modifier = Modifier.padding(
                                        start = if (left) h else 6.dp,
                                        end = if (left) 6.dp else h,
                                    ),
                                )
                            }
                        }

                        tab == 2 -> {
                            fullSpan("favorites_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = h),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .height(18.dp)
                                                .clip(CircleShape)
                                                .background(Brush.verticalGradient(listOf(colors.accentStart, colors.accentEnd))),
                                        )
                                        Text(
                                            text = "Favorites",
                                            style = JoyTheme.typography.titleLarge,
                                            color = colors.textPrimary,
                                        )
                                    }
                                    Text(
                                        text = if (state.favorites.size == 1) "1 song" else "${state.favorites.size} songs",
                                        style = JoyTheme.typography.labelMedium,
                                        color = colors.textSecondary,
                                        modifier = Modifier
                                            .then(
                                                if (colors.isNeumorph) {
                                                    Modifier.neumorphicShadow(CircleShape, elevation = 4.dp, offset = 2.5.dp)
                                                } else {
                                                    Modifier
                                                        .clip(CircleShape)
                                                        .background(colors.glassPrimary)
                                                        .border(0.6.dp, colors.glassBorder.copy(alpha = 0.65f), CircleShape)
                                                },
                                            )
                                            .padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            if (state.favorites.isEmpty()) {
                                fullSpan("favorites_none") {
                                    Text(
                                        text = "Tap the heart in the player to add a song here.",
                                        style = JoyTheme.typography.bodyMedium,
                                        color = colors.textSecondary,
                                        modifier = Modifier.padding(horizontal = h),
                                    )
                                }
                            }
                            itemsIndexed(
                                items = state.favorites,
                                key = { _, song -> "f${song.id}" },
                                span = { _, _ -> GridItemSpan(maxLineSpan) },
                            ) { _, song ->
                                SongRow(
                                    song = song,
                                    isCurrent = state.currentMediaId == MediaIds.audio(song.id),
                                    isPlaying = state.isPlaying,
                                    onClick = { gate { viewModel.play(song, state.favorites) } },
                                )
                            }
                        }

                        else -> {
                            val open = detail
                            if (selectedId != null && open != null) {
                                playlistDetailTab(
                                    detail = open,
                                    horizontal = h,
                                    currentMediaId = state.currentMediaId,
                                    isPlaying = state.isPlaying,
                                    onBack = { playlistsVm.close() },
                                    onPlayAll = { gate { viewModel.playAll(open.songs, shuffle = false) } },
                                    onShuffle = { gate { viewModel.playAll(open.songs, shuffle = true) } },
                                    onPlay = { song -> gate { viewModel.play(song, open.songs) } },
                                )
                            } else {
                                playlistsTab(
                                    playlists = playlists,
                                    horizontal = h,
                                    onCreate = { showCreate = true },
                                    onOpen = { playlistsVm.open(it.id) },
                                    onRename = { renameTarget = it },
                                    onDelete = { deleteTarget = it },
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = h, vertical = 4.dp),
                ) {
                    GlassSegmentedControl(
                        options = listOf("Songs", "Albums", "Favorites", "Playlists"),
                        selectedIndex = tab,
                        onSelect = { tab = it },
                        backdropLayer = gridBackdropLayer,
                        backdropOriginInRoot = gridBackdropOriginInRoot,
                    )
                }
            }
        }

        PlaylistNameDialog(
            visible = showCreate,
            title = "New playlist",
            initial = "",
            confirmText = "Create",
            onConfirm = { name ->
                playlistsVm.create(name)
                showCreate = false
            },
            onDismiss = { showCreate = false },
        )
        PlaylistNameDialog(
            visible = renameTarget != null,
            title = "Rename playlist",
            initial = renameTarget?.name.orEmpty(),
            confirmText = "Save",
            onConfirm = { name ->
                renameTarget?.let { playlistsVm.rename(it.id, name) }
                renameTarget = null
            },
            onDismiss = { renameTarget = null },
        )
        PlaylistDeleteDialog(
            target = deleteTarget,
            onConfirm = {
                deleteTarget?.let { playlistsVm.delete(it.id) }
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null },
        )
    }
}

@Composable
private fun NoResults(horizontal: androidx.compose.ui.unit.Dp) {
    Text(
        text = "Nothing matches your search.",
        style = JoyTheme.typography.bodyMedium,
        color = JoyTheme.colors.textSecondary,
        modifier = Modifier.padding(horizontal = horizontal),
    )
}
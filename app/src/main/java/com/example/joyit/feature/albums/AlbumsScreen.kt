package com.example.joyit.feature.albums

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.Icon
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
import com.example.joyit.core.designsystem.components.GlassSegmentedControl
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.permission.MediaAccessCard
import com.example.joyit.domain.model.MediaFolderOption
import com.example.joyit.domain.model.MediaType
import com.example.joyit.domain.model.Playlist
import com.example.joyit.domain.model.VideoFolder
import com.example.joyit.domain.model.VideoItem
import com.example.joyit.domain.model.toTarget
import com.example.joyit.feature.albums.components.AlbumsSkeleton
import com.example.joyit.feature.albums.components.FolderGridCard
import com.example.joyit.feature.albums.components.FolderListRow
import com.example.joyit.feature.files.AlbumActionTarget
import com.example.joyit.feature.files.LocalMediaActions
import com.example.joyit.feature.files.ProvideSelectAll
import com.example.joyit.feature.home.components.LibraryHeader
import com.example.joyit.feature.home.components.VideoRow
import com.example.joyit.feature.home.fullSpan
import com.example.joyit.feature.playlists.PlaylistDeleteDialog
import com.example.joyit.feature.playlists.PlaylistNameDialog
import com.example.joyit.feature.playlists.VideoPlaylistsViewModel
import com.example.joyit.feature.playlists.playlistsTab
import com.example.joyit.feature.playlists.videoPlaylistDetailTab
import com.example.joyit.service.playback.VideoQueueViewModel

private sealed interface FolderDisplayItem {
    data class Device(val folder: VideoFolder) : FolderDisplayItem
    data class Custom(val option: MediaFolderOption) : FolderDisplayItem
}

@Composable
fun AlbumsScreen(
    contentPadding: PaddingValues,
    onOpenFolder: (Long) -> Unit,
    viewModel: AlbumsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = JoyTheme.colors
    val h = JoyDimensions.ScreenHorizontal
    val partial = state.access.videoPartial && !state.access.videoGranted

    // Playing a video: set the queue first, then open the player (same as the Home screen).
    val actions = LocalMediaActions.current
    val customFolders by remember { actions.customFoldersFlow(MediaType.VIDEO) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val folderDisplayItems = remember(state.folders, customFolders) {
        val existingNames = state.folders.mapTo(HashSet()) { it.name.lowercase() }
        val deviceItems = state.folders.map { FolderDisplayItem.Device(it) }
        val customItems = customFolders
            .filter { it.name.lowercase() !in existingNames }
            .map { FolderDisplayItem.Custom(it) }
        deviceItems + customItems
    }

    val queueHolder = hiltViewModel<VideoQueueViewModel>().queue
    val playVideos: (List<Long>, Long) -> Unit = { ids, id ->
        queueHolder.set(ids)
        actions.onPlayVideo(id)
    }

    // Video playlists and favorites
    val playlistsVm: VideoPlaylistsViewModel = hiltViewModel()
    val playlists by playlistsVm.playlists.collectAsStateWithLifecycle()
    val favorites by playlistsVm.favorites.collectAsStateWithLifecycle()
    val selectedId by playlistsVm.selectedId.collectAsStateWithLifecycle()
    val detail by playlistsVm.detail.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<Playlist?>(null) }
    var deleteTarget by remember { mutableStateOf<Playlist?>(null) }

    var tab by rememberSaveable { mutableStateOf(0) }

    // "Select all" in the selection bar picks the videos of the tab that is open.
    ProvideSelectAll {
        val shown: List<VideoItem> = when (tab) {
            1 -> detail?.videos.orEmpty()
            2 -> favorites
            else -> emptyList()
        }
        shown.map { it.toTarget() }
    }

    // Back closes an opened playlist before leaving the screen.
    BackHandler(enabled = tab == 1 && selectedId != null) { playlistsVm.close() }

    // While a playlist is open, the three-dot menu of its videos offers "Remove from playlist".
    DisposableEffect(tab, selectedId) {
        actions.activePlaylistId = if (tab == 1) selectedId else null
        onDispose { actions.activePlaylistId = null }
    }

    val gridState = rememberLazyGridState()
    LaunchedEffect(tab) { gridState.scrollToItem(0) }

    val gridBackdropLayer = rememberGraphicsLayer()
    var gridBackdropOriginInRoot by remember { mutableStateOf(Offset.Zero) }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = contentPadding.calculateTopPadding()),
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
                    top = 66.dp,
                    bottom = contentPadding.calculateBottomPadding() + JoyDimensions.SpaceStandard,
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                when {
                    state.isLoading -> {
                        fullSpan("skeleton") { AlbumsSkeleton() }
                    }

                    !state.access.canReadVideo -> {
                        fullSpan("permission") {
                            MediaAccessCard(
                                partial = false,
                                onPermissionResult = viewModel::onPermissionResult,
                                modifier = Modifier.padding(horizontal = h),
                            )
                        }
                    }

                    tab == 1 -> {
                        val open = detail
                        if (selectedId != null && open != null) {
                            videoPlaylistDetailTab(
                                detail = open,
                                horizontal = h,
                                onBack = { playlistsVm.close() },
                                onPlayAll = {
                                    val ids = open.videos.map { it.id }
                                    ids.firstOrNull()?.let { first -> playVideos(ids, first) }
                                },
                                onShuffle = {
                                    val ids = open.videos.map { it.id }.shuffled()
                                    ids.firstOrNull()?.let { first -> playVideos(ids, first) }
                                },
                                onPlay = { video -> playVideos(open.videos.map { it.id }, video.id) },
                            )
                        } else {
                            playlistsTab(
                                playlists = playlists,
                                horizontal = h,
                                onCreate = { showCreate = true },
                                onOpen = { playlistsVm.open(it.id) },
                                onRename = { renameTarget = it },
                                onDelete = { deleteTarget = it },
                                itemLabel = "video",
                            )
                        }
                    }

                    tab == 2 -> {
                        fullSpan("vfav_header") {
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
                                    text = if (favorites.size == 1) "1 video" else "${favorites.size} videos",
                                    style = JoyTheme.typography.labelMedium,
                                    color = colors.textSecondary,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(colors.glassPrimary)
                                        .border(0.6.dp, colors.glassBorder.copy(alpha = 0.65f), CircleShape)
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                        if (favorites.isEmpty()) {
                            fullSpan("vfav_none") {
                                Text(
                                    text = "Use the three-dot menu on a video and choose Add to favorites.",
                                    style = JoyTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(horizontal = h),
                                )
                            }
                        }
                        itemsIndexed(
                            items = favorites,
                            key = { _, video -> "vf${video.id}" },
                            span = { _, _ -> GridItemSpan(maxLineSpan) },
                        ) { _, video ->
                            VideoRow(
                                video = video,
                                onClick = { playVideos(favorites.map { it.id }, video.id) },
                                modifier = Modifier.padding(horizontal = h),
                            )
                        }
                    }

                    folderDisplayItems.isEmpty() -> {
                        fullSpan("empty") {
                            GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = h)) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(colors.accentEnd.copy(alpha = 0.16f))
                                            .border(0.75.dp, colors.glassBorder, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.FolderOpen,
                                            contentDescription = null,
                                            tint = colors.accentEnd,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                    Text("No video folders", style = JoyTheme.typography.titleLarge, color = colors.textPrimary)
                                    Text(
                                        "Folders that contain videos will appear here, or tap Create album to make a new one.",
                                        style = JoyTheme.typography.bodyMedium,
                                        color = colors.textSecondary,
                                    )
                                    GlassButton(
                                        text = "Create album",
                                        icon = Icons.Rounded.CreateNewFolder,
                                        onClick = { actions.askCreateAlbum(MediaType.VIDEO) },
                                    )
                                }
                            }
                        }
                        if (partial) {
                            fullSpan("partial") {
                                MediaAccessCard(
                                    partial = true,
                                    onPermissionResult = viewModel::onPermissionResult,
                                    modifier = Modifier.padding(horizontal = h),
                                )
                            }
                        }
                    }

                    else -> {
                        if (partial) {
                            fullSpan("partial") {
                                MediaAccessCard(
                                    partial = true,
                                    onPermissionResult = viewModel::onPermissionResult,
                                    modifier = Modifier.padding(horizontal = h),
                                )
                            }
                        }
                        fullSpan("controls") {
                            LibraryHeader(
                                count = folderDisplayItems.size,
                                title = "Folders (${folderDisplayItems.size})",
                                sort = state.sort,
                                ascending = state.ascending,
                                isGrid = state.isGrid,
                                onSortSelected = viewModel::onSortSelected,
                                onToggleLayout = viewModel::onToggleLayout,
                            )
                        }
                        fullSpan("create_album") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = h),
                                horizontalArrangement = Arrangement.Start,
                            ) {
                                GlassButton(
                                    text = "Create album",
                                    icon = Icons.Rounded.CreateNewFolder,
                                    onClick = { actions.askCreateAlbum(MediaType.VIDEO) },
                                )
                            }
                        }
                        itemsIndexed(
                            items = folderDisplayItems,
                            key = { _, item ->
                                when (item) {
                                    is FolderDisplayItem.Device -> "f${item.folder.bucketId}"
                                    is FolderDisplayItem.Custom -> "cf_${item.option.relativePath}"
                                }
                            },
                            span = { _, _ ->
                                if (state.isGrid) GridItemSpan(1) else GridItemSpan(maxLineSpan)
                            },
                        ) { index, item ->
                            val folder = when (item) {
                                is FolderDisplayItem.Device -> item.folder
                                is FolderDisplayItem.Custom -> VideoFolder(
                                    bucketId = -1L,
                                    name = item.option.name,
                                    videoCount = 0,
                                    totalDurationMs = 0L,
                                    totalSizeBytes = 0L,
                                    thumbnailUri = "",
                                    latestDateAddedSec = 0L,
                                )
                            }
                            val onClick: () -> Unit = when (item) {
                                is FolderDisplayItem.Device -> ({ onOpenFolder(item.folder.bucketId) })
                                is FolderDisplayItem.Custom -> ({
                                    actions.openAlbumMenu(AlbumActionTarget.CustomFolder(MediaType.VIDEO, item.option))
                                })
                            }
                            val onMenuClick: () -> Unit = when (item) {
                                is FolderDisplayItem.Device -> ({
                                    actions.openAlbumMenu(AlbumActionTarget.Video(item.folder))
                                })
                                is FolderDisplayItem.Custom -> ({
                                    actions.openAlbumMenu(AlbumActionTarget.CustomFolder(MediaType.VIDEO, item.option))
                                })
                            }

                            if (state.isGrid) {
                                val left = index % 2 == 0
                                FolderGridCard(
                                    folder = folder,
                                    onClick = onClick,
                                    onMenuClick = onMenuClick,
                                    modifier = Modifier.padding(
                                        start = if (left) h else 6.dp,
                                        end = if (left) 6.dp else h,
                                    ),
                                )
                            } else {
                                FolderListRow(
                                    folder = folder,
                                    onClick = onClick,
                                    onMenuClick = onMenuClick,
                                    modifier = Modifier.padding(horizontal = h),
                                )
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = h, vertical = 8.dp),
            ) {
                GlassSegmentedControl(
                    options = listOf("Folders", "Playlists", "Favorites"),
                    selectedIndex = tab,
                    onSelect = { tab = it },
                    backdropLayer = gridBackdropLayer,
                    backdropOriginInRoot = gridBackdropOriginInRoot,
                )
            }
        }

        // Dialogs sit last so they are drawn above everything.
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
            itemsLabel = "videos",
        )
    }
}
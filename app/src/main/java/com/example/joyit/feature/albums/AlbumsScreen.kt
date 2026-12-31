package com.example.joyit.feature.albums

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.joyit.core.designsystem.components.GlassButton
import com.example.joyit.core.designsystem.components.GlassCard
import com.example.joyit.core.designsystem.components.GlassDialog
import com.example.joyit.core.designsystem.components.GlassIconButton
import com.example.joyit.core.designsystem.components.GlassSegmentedControl
import com.example.joyit.core.designsystem.components.JoyButtonSize
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.components.neumorphicInset
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.permission.MediaAccessCard
import com.example.joyit.data.local.FolderTagPalette
import com.example.joyit.data.local.SuggestedJunkFolderNames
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
import com.example.joyit.feature.playlists.smartVideoPlaylistDetailTab
import com.example.joyit.feature.playlists.smartVideoPlaylistsShelf
import com.example.joyit.feature.playlists.videoPlaylistDetailTab
import com.example.joyit.service.playback.VideoQueueViewModel
import java.util.Locale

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
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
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
    val smartPlaylists by playlistsVm.smartPlaylists.collectAsStateWithLifecycle()
    val detail by playlistsVm.detail.collectAsStateWithLifecycle()
    val selectedSmart by playlistsVm.selectedSmart.collectAsStateWithLifecycle()
    val smartDetail by playlistsVm.smartDetail.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<Playlist?>(null) }
    var deleteTarget by remember { mutableStateOf<Playlist?>(null) }
    var showOrganize by remember { mutableStateOf(false) }

    var tab by rememberSaveable { mutableStateOf(0) }

    // "Select all" in the selection bar picks the videos of the tab that is open.
    ProvideSelectAll {
        val shown: List<VideoItem> = when (tab) {
            1 -> (smartDetail?.videos ?: detail?.videos).orEmpty()
            2 -> favorites
            else -> emptyList()
        }
        shown.map { it.toTarget() }
    }

    // Back closes an opened playlist before leaving the screen.
    BackHandler(enabled = tab == 1 && (selectedId != null || selectedSmart != null)) { playlistsVm.close() }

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
                        val openSmart = smartDetail
                        if (selectedSmart != null && openSmart != null) {
                            smartVideoPlaylistDetailTab(
                                smart = openSmart,
                                horizontal = h,
                                onBack = { playlistsVm.close() },
                                onPlayAll = {
                                    val ids = openSmart.videos.map { it.id }
                                    ids.firstOrNull()?.let { first -> playVideos(ids, first) }
                                },
                                onShuffle = {
                                    val ids = openSmart.videos.map { it.id }.shuffled()
                                    ids.firstOrNull()?.let { first -> playVideos(ids, first) }
                                },
                                onPlay = { video -> playVideos(openSmart.videos.map { it.id }, video.id) },
                            )
                        } else if (selectedId != null && open != null) {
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
                            smartVideoPlaylistsShelf(
                                smartPlaylists = smartPlaylists,
                                horizontal = h,
                                onOpenSmart = playlistsVm::openSmart,
                            )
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
                                            .background(accent.copy(alpha = 0.16f))
                                            .border(0.75.dp, colors.glassBorder, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.FolderOpen,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                    Text("No video folders", style = JoyTheme.typography.titleLarge, color = colors.textPrimary)
                                    Text(
                                        if (state.excludedFolders.isNotEmpty()) {
                                            "Some folders are currently hidden in Organize. Restore them or create a new album."
                                        } else {
                                            "Folders that contain videos will appear here, or tap New Album to make one."
                                        },
                                        style = JoyTheme.typography.bodyMedium,
                                        color = colors.textSecondary,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        GlassButton(
                                            text = "New album",
                                            icon = Icons.Rounded.CreateNewFolder,
                                            onClick = { actions.askCreateAlbum(MediaType.VIDEO) },
                                        )
                                        if (state.excludedFolders.isNotEmpty()) {
                                            GlassButton(
                                                text = "Organize",
                                                icon = Icons.Rounded.Tune,
                                                onClick = { showOrganize = true },
                                            )
                                        }
                                    }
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
                                actions = {
                                    GlassButton(
                                        text = "New",
                                        icon = Icons.Rounded.CreateNewFolder,
                                        onClick = { actions.askCreateAlbum(MediaType.VIDEO) },
                                        size = JoyButtonSize.COMPACT,
                                    )
                                    GlassIconButton(
                                        icon = Icons.Rounded.Tune,
                                        contentDescription = "Organize folders",
                                        onClick = { showOrganize = true },
                                        size = 36.dp,
                                        iconSize = 18.dp,
                                        tint = if (state.excludedFolders.isNotEmpty() || state.pinnedFolderIds.isNotEmpty()) {
                                            accent
                                        } else {
                                            colors.iconPrimary
                                        },
                                    )
                                },
                            )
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
                            val isPinned = folder.bucketId in state.pinnedFolderIds
                            val tagColor = state.folderColorTags[folder.bucketId]?.let { idx ->
                                FolderTagPalette.firstOrNull { it.id == idx }?.color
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
                                    isPinned = isPinned,
                                    tagColor = tagColor,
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
                                    isPinned = isPinned,
                                    tagColor = tagColor,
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
        FolderOrganizeDialog(
            visible = showOrganize,
            folders = state.allDeviceFolders,
            pinnedIds = state.pinnedFolderIds,
            excludedFolders = state.excludedFolders,
            colorTags = state.folderColorTags,
            onTogglePin = viewModel::togglePin,
            onSetColorTag = viewModel::setFolderColorTag,
            onToggleExclude = viewModel::toggleExcludeFolder,
            onClearExcluded = viewModel::clearExcludedFolders,
            onDismiss = { showOrganize = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FolderOrganizeDialog(
    visible: Boolean,
    folders: List<VideoFolder>,
    pinnedIds: Set<Long>,
    excludedFolders: Set<String>,
    colorTags: Map<Long, Int>,
    onTogglePin: (Long) -> Unit,
    onSetColorTag: (Long, Int?) -> Unit,
    onToggleExclude: (String) -> Unit,
    onClearExcluded: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val normalizedExcluded = remember(excludedFolders) {
        excludedFolders.map { it.trim().lowercase(Locale.ROOT) }.toSet()
    }

    GlassDialog(
        visible = visible,
        title = "Organize folders",
        message = "Pin favorites to top, assign accent color tags, or hide unwanted junk folders.",
        confirmText = "Done",
        onConfirm = onDismiss,
        dismissText = if (excludedFolders.isNotEmpty()) "Unhide all" else null,
        onDismiss = if (excludedFolders.isNotEmpty()) onClearExcluded else onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 320.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (folders.isNotEmpty()) {
                Text(
                    text = "PIN & COLOR TAGS",
                    style = JoyTheme.typography.labelMedium.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp,
                    ),
                    color = colors.textTertiary,
                )

                folders.forEach { folder ->
                    val pinned = folder.bucketId in pinnedIds
                    val hidden = folder.name.trim().lowercase(Locale.ROOT) in normalizedExcluded
                    val currentTag = colorTags[folder.bucketId]
                    val rowShape = RoundedCornerShape(14.dp)

                    val rowModifier = when {
                        isNothing -> Modifier
                            .clip(rowShape)
                            .background(colors.nothingSurfaceElevated)
                            .border(1.dp, colors.nothingBorder, rowShape)
                        isNeumorph -> Modifier
                            .neumorphicShadow(
                                shape = rowShape,
                                surfaceColor = colors.neuSurface,
                                offset = 2.5.dp,
                                blur = 5.5.dp,
                                cornerRadius = 14.dp,
                            )
                            .clip(rowShape)
                        else -> Modifier
                            .clip(rowShape)
                            .background(colors.glassPrimary)
                            .border(0.7.dp, colors.glassBorder, rowShape)
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(rowModifier)
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = folder.name,
                                style = JoyTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
                                color = if (hidden) colors.textTertiary else colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )

                            OrganizeToggleChip(
                                active = pinned,
                                activeColor = accent,
                                icon = Icons.Rounded.PushPin,
                                contentDescription = if (pinned) "Unpin" else "Pin",
                                onClick = { onTogglePin(folder.bucketId) },
                            )
                            OrganizeToggleChip(
                                active = hidden,
                                activeColor = colors.accentStart,
                                icon = if (hidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (hidden) "Show folder" else "Hide folder",
                                onClick = { onToggleExclude(folder.name) },
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FolderTagPalette.forEach { swatch ->
                                val selected = currentTag == swatch.id
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(swatch.color)
                                        .then(
                                            if (selected) Modifier.border(2.dp, colors.textPrimary, CircleShape)
                                            else Modifier,
                                        )
                                        .glassClickable {
                                            onSetColorTag(folder.bucketId, if (selected) null else swatch.id)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp),
                                        )
                                    }
                                }
                            }
                            if (currentTag != null) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(colors.backgroundTertiary)
                                        .glassClickable { onSetColorTag(folder.bucketId, null) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear color tag",
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "QUICK JUNK FOLDER FILTER",
                style = JoyTheme.typography.labelMedium.copy(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                ),
                color = colors.textTertiary,
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SuggestedJunkFolderNames.forEach { junkName ->
                    val hidden = junkName.trim().lowercase(Locale.ROOT) in normalizedExcluded
                    val chipModifier = when {
                        isNothing -> Modifier
                            .clip(CircleShape)
                            .background(if (hidden) accent.copy(alpha = 0.22f) else colors.nothingSurfaceElevated)
                            .border(1.dp, if (hidden) accent else colors.nothingBorder, CircleShape)
                        isNeumorph && hidden -> Modifier
                            .neumorphicInset(
                                shape = CircleShape,
                                insetColor = colors.neuInset,
                                offset = 1.8.dp,
                                blur = 4.dp,
                                cornerRadius = 16.dp,
                            )
                            .clip(CircleShape)
                            .border(0.85.dp, accent.copy(alpha = 0.52f), CircleShape)
                        isNeumorph -> Modifier
                            .neumorphicShadow(
                                shape = CircleShape,
                                surfaceColor = colors.neuSurface,
                                offset = 2.5.dp,
                                blur = 5.5.dp,
                                cornerRadius = 16.dp,
                            )
                            .clip(CircleShape)
                        else -> Modifier
                            .clip(CircleShape)
                            .background(if (hidden) accent.copy(alpha = 0.20f) else colors.glassPrimary)
                            .border(0.7.dp, if (hidden) accent else colors.glassBorder, CircleShape)
                    }
                    Box(
                        modifier = chipModifier
                            .height(32.dp)
                            .glassClickable { onToggleExclude(junkName) }
                            .padding(horizontal = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (hidden) "Hidden: $junkName" else junkName,
                            style = JoyTheme.typography.labelMedium.copy(
                                fontSize = 11.sp,
                                fontWeight = if (hidden) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = if (hidden) accent else colors.textSecondary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OrganizeToggleChip(
    active: Boolean,
    activeColor: Color,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing

    val mod = when {
        isNothing -> Modifier
            .clip(CircleShape)
            .background(if (active) activeColor.copy(alpha = 0.22f) else colors.nothingSurface)
            .border(1.dp, if (active) activeColor else colors.nothingBorder, CircleShape)
        isNeumorph && active -> Modifier
            .neumorphicInset(
                shape = CircleShape,
                insetColor = colors.neuInset,
                offset = 1.6.dp,
                blur = 3.5.dp,
                cornerRadius = 15.dp,
            )
            .clip(CircleShape)
            .border(0.85.dp, activeColor.copy(alpha = 0.55f), CircleShape)
        isNeumorph -> Modifier
            .neumorphicShadow(
                shape = CircleShape,
                surfaceColor = colors.neuSurface,
                offset = 2.2.dp,
                blur = 5.dp,
                cornerRadius = 15.dp,
            )
            .clip(CircleShape)
        else -> Modifier
            .clip(CircleShape)
            .background(if (active) activeColor.copy(alpha = 0.20f) else colors.glassPrimary)
            .border(0.7.dp, if (active) activeColor else colors.glassBorder, CircleShape)
    }

    Box(
        modifier = mod
            .size(30.dp)
            .glassClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) activeColor else colors.iconSecondary,
            modifier = Modifier.size(15.dp),
        )
    }
}
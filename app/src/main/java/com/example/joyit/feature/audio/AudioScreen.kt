package com.example.joyit.feature.audio

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.joyit.core.designsystem.components.GlassCard
import com.example.joyit.core.designsystem.components.GlassSearchBar
import com.example.joyit.core.designsystem.components.SkeletonBox
import com.example.joyit.core.designsystem.components.accentGlowShadow
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.components.liquidGlassBodyBrush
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
import java.util.Locale

private val AudioTabs = listOf("Songs", "Albums", "Favorites", "Playlists")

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

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var queryText by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(queryText) { viewModel.onQueryChange(queryText) }

    val customAudioFolders by remember { mediaActions.customFoldersFlow(MediaType.AUDIO) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val albumDisplayItems = remember(state.albums, customAudioFolders, queryText) {
        val needle = queryText.trim()
        val existingNames = state.albums.mapTo(HashSet()) { it.name.lowercase(Locale.ROOT) }
        val deviceItems = state.albums.map { AudioAlbumDisplayItem.Device(it) }
        val customCandidates = customAudioFolders.filter { it.name.lowercase(Locale.ROOT) !in existingNames }
        val customItems = (if (needle.isEmpty()) {
            customCandidates
        } else {
            smartSearchFilter(customCandidates, needle, { it.name })
        }).map { AudioAlbumDisplayItem.Custom(it) }
        deviceItems + customItems
    }
    val filteredPlaylists = remember(playlists, queryText) {
        val needle = queryText.trim()
        if (needle.isEmpty()) playlists else smartSearchFilter(playlists, needle, { it.name })
    }

    val searchPlaceholder = when (tab) {
        1 -> "Search albums, folders"
        2 -> "Search favorite songs"
        3 -> "Search playlists"
        else -> "Search songs, artists"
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

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = contentPadding.calculateTopPadding()),
        ) {
            GlassSearchBar(
                query = queryText,
                onQueryChange = { queryText = it },
                placeholder = searchPlaceholder,
                height = 46.dp,
                modifier = Modifier.padding(start = h, end = h, top = 6.dp, bottom = 10.dp),
            )

            AudioTabStrip(
                options = AudioTabs,
                selectedIndex = tab,
                onSelect = { tab = it },
                modifier = Modifier.padding(start = h, end = h, bottom = 8.dp),
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                state = gridState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(
                    top = 6.dp,
                    bottom = contentPadding.calculateBottomPadding() + JoyDimensions.SpaceStandard,
                ),
                verticalArrangement = Arrangement.spacedBy(if (tab == 1) 14.dp else 8.dp),
            ) {
                when {
                    state.isLoading -> {
                        if (tab == 1) {
                            items(6, key = { "alsk$it" }) { index ->
                                val left = index % 2 == 0
                                Column(
                                    modifier = Modifier.padding(
                                        start = if (left) h else 6.dp,
                                        end = if (left) 6.dp else h,
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    SkeletonBox(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f),
                                        shape = RoundedCornerShape(14.dp),
                                    )
                                    SkeletonBox(
                                        modifier = Modifier
                                            .fillMaxWidth(0.7f)
                                            .height(14.dp),
                                        shape = RoundedCornerShape(6.dp),
                                    )
                                }
                            }
                        } else {
                            items(
                                count = 7,
                                key = { "sk$it" },
                                span = { GridItemSpan(maxLineSpan) },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = h, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    SkeletonBox(
                                        modifier = Modifier.size(48.dp),
                                        shape = if (colors.isNeumorph && !colors.isNothing) {
                                            CircleShape
                                        } else {
                                            RoundedCornerShape(11.dp)
                                        },
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(7.dp),
                                    ) {
                                        SkeletonBox(
                                            modifier = Modifier
                                                .fillMaxWidth(0.68f)
                                                .height(14.dp),
                                            shape = RoundedCornerShape(6.dp),
                                        )
                                        SkeletonBox(
                                            modifier = Modifier
                                                .fillMaxWidth(0.42f)
                                                .height(11.dp),
                                            shape = RoundedCornerShape(5.dp),
                                        )
                                    }
                                }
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
                            AudioEmptyCard(
                                icon = Icons.Rounded.LibraryMusic,
                                title = "No music found",
                                subtitle = "Songs stored on this device will appear here.",
                                horizontal = h,
                            )
                        }
                    }

                    tab == 0 -> {
                        fullSpan("songs_header") {
                            AudioSectionHeader(
                                title = "Songs",
                                count = state.songs.size,
                                horizontal = h,
                            ) {
                                SortMenuButton(
                                    sort = state.sort,
                                    ascending = state.ascending,
                                    onSortSelected = viewModel::onSortSelected,
                                    contentDescription = "Sort songs",
                                )
                            }
                        }
                        if (state.songs.isNotEmpty()) {
                            fullSpan("songs_actions") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = h, end = h, top = 2.dp, bottom = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    AudioActionPill(
                                        text = "Play all",
                                        icon = Icons.Rounded.PlayArrow,
                                        primary = true,
                                        onClick = { gate { viewModel.playAll(state.songs, shuffle = false) } },
                                        modifier = Modifier.weight(1f),
                                    )
                                    AudioActionPill(
                                        text = "Shuffle",
                                        icon = Icons.Rounded.Shuffle,
                                        primary = false,
                                        onClick = { gate { viewModel.playAll(state.songs, shuffle = true) } },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                        if (state.songs.isEmpty()) {
                            fullSpan("songs_none") {
                                AudioEmptyCard(
                                    icon = Icons.Rounded.SearchOff,
                                    title = "No matching songs",
                                    subtitle = "Try another song title, artist, or folder name.",
                                    horizontal = h,
                                )
                            }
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
                            AudioSectionHeader(
                                title = "Albums",
                                count = albumDisplayItems.size,
                                horizontal = h,
                            ) {
                                AudioActionPill(
                                    text = "New",
                                    icon = Icons.Rounded.CreateNewFolder,
                                    primary = false,
                                    height = 40.dp,
                                    onClick = { mediaActions.askCreateAlbum(MediaType.AUDIO) },
                                )
                                SortMenuButton(
                                    sort = state.sort,
                                    ascending = state.ascending,
                                    onSortSelected = viewModel::onSortSelected,
                                    contentDescription = "Sort albums",
                                )
                            }
                        }
                        if (albumDisplayItems.isEmpty()) {
                            fullSpan("albums_none") {
                                if (queryText.isNotBlank()) {
                                    AudioEmptyCard(
                                        icon = Icons.Rounded.SearchOff,
                                        title = "No matching albums",
                                        subtitle = "Try searching with a different folder or album name.",
                                        horizontal = h,
                                    )
                                } else {
                                    AudioEmptyCard(
                                        icon = Icons.Rounded.Album,
                                        title = "No albums yet",
                                        subtitle = "Tap New above to organize your songs into an album.",
                                        horizontal = h,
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
                            AudioSectionHeader(
                                title = "Favorites",
                                count = state.favorites.size,
                                horizontal = h,
                            ) {
                                if (state.favorites.isNotEmpty()) {
                                    AudioActionPill(
                                        text = "Shuffle",
                                        icon = Icons.Rounded.Shuffle,
                                        primary = false,
                                        height = 38.dp,
                                        onClick = { gate { viewModel.playAll(state.favorites, shuffle = true) } },
                                    )
                                }
                            }
                        }
                        if (state.favorites.isEmpty()) {
                            fullSpan("favorites_none") {
                                if (queryText.isNotBlank()) {
                                    AudioEmptyCard(
                                        icon = Icons.Rounded.SearchOff,
                                        title = "No matching favorites",
                                        subtitle = "Try another keyword or clear your search.",
                                        horizontal = h,
                                    )
                                } else {
                                    AudioEmptyCard(
                                        icon = Icons.Rounded.FavoriteBorder,
                                        title = "No favorites yet",
                                        subtitle = "Tap the heart in the player to save songs here.",
                                        horizontal = h,
                                    )
                                }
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
                                playlists = filteredPlaylists,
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
private fun AudioTabStrip(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (options.isEmpty()) return
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val onAccent = if (accent.luminance() > 0.65f) Color(0xFF14161D) else Color.White
    val safeSelected = selectedIndex.coerceIn(0, options.lastIndex)
    val trackShape = if (isNothing) RoundedCornerShape(14.dp) else CircleShape
    val thumbShape = if (isNothing) RoundedCornerShape(10.dp) else CircleShape

    val trackModifier = when {
        isNothing -> Modifier
            .clip(trackShape)
            .background(colors.nothingSurface)
            .border(1.dp, colors.nothingBorder, trackShape)

        isNeumorph -> Modifier
            .neumorphicShadow(
                shape = trackShape,
                surfaceColor = colors.neuSurface,
                elevation = 5.dp,
                offset = 3.dp,
                cornerRadius = 22.dp,
            )
            .clip(trackShape)
            .background(colors.neuSurface)

        else -> Modifier
            .clip(trackShape)
            .background(liquidGlassBodyBrush(colors = colors, baseFill = colors.glassPrimary))
            .border(0.75.dp, colors.glassBorder, trackShape)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .then(trackModifier),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp),
        ) {
            val itemWidth = maxWidth / options.size
            val indicatorX by animateDpAsState(
                targetValue = itemWidth * safeSelected,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                label = "audioTabIndicator",
            )

            Box(
                modifier = Modifier
                    .offset(x = indicatorX)
                    .width(itemWidth)
                    .fillMaxHeight()
                    .then(
                        if (!isNothing) {
                            Modifier.accentGlowShadow(
                                glowColor = colors.accentGlow.copy(alpha = 0.36f),
                                offsetY = 2.dp,
                                blur = 8.dp,
                                cornerRadius = 19.dp,
                            )
                        } else Modifier,
                    )
                    .clip(thumbShape)
                    .then(
                        if (isNothing || isNeumorph) {
                            Modifier.background(accent)
                        } else {
                            Modifier.background(
                                Brush.linearGradient(listOf(colors.accentStart, colors.accentEnd)),
                            )
                        },
                    ),
            )

            Row(modifier = Modifier.fillMaxSize()) {
                options.forEachIndexed { index, label ->
                    val isSelected = index == safeSelected
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .semantics { this.selected = isSelected }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab,
                                onClick = { onSelect(index) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = JoyTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (isSelected) onAccent else colors.textSecondary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioSectionHeader(
    title: String,
    count: Int,
    horizontal: Dp,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontal),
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
                val chipShape = RoundedCornerShape(7.dp)
                Text(
                    text = count.toString().padStart(2, '0'),
                    style = JoyTheme.typography.labelMedium.copy(fontSize = 11.sp),
                    color = colors.textSecondary,
                    modifier = Modifier
                        .clip(chipShape)
                        .background(colors.nothingSurface)
                        .border(1.dp, colors.nothingBorder, chipShape)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        } else {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(18.dp)
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(colors.accentStart, colors.accentEnd))),
                )
                Text(
                    text = title,
                    style = JoyTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val badgeModifier = if (isNeumorph) {
                    Modifier
                        .neumorphicShadow(
                            shape = CircleShape,
                            surfaceColor = colors.neuSurface,
                            elevation = 3.dp,
                            offset = 2.dp,
                            cornerRadius = 12.dp,
                        )
                        .clip(CircleShape)
                        .background(colors.neuSurface)
                } else {
                    Modifier
                        .clip(CircleShape)
                        .background(colors.glassPrimary)
                        .border(0.6.dp, colors.glassBorder.copy(alpha = 0.7f), CircleShape)
                }
                Text(
                    text = count.toString(),
                    style = JoyTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textSecondary,
                    maxLines = 1,
                    modifier = badgeModifier.padding(horizontal = 8.dp, vertical = 2.5.dp),
                )
            }
        }
        trailing()
    }
}

@Composable
private fun AudioActionPill(
    text: String,
    icon: ImageVector,
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 42.dp,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val onAccent = if (accent.luminance() > 0.65f) Color(0xFF14161D) else Color.White
    val shape = if (isNothing) RoundedCornerShape(12.dp) else CircleShape

    val containerModifier = when {
        primary && isNothing -> Modifier
            .clip(shape)
            .background(accent)

        primary -> Modifier
            .accentGlowShadow(
                glowColor = colors.accentGlow.copy(alpha = 0.34f),
                offsetY = 3.dp,
                blur = 10.dp,
                cornerRadius = height / 2,
            )
            .clip(shape)
            .background(Brush.linearGradient(listOf(colors.accentStart, colors.accentEnd)))

        isNothing -> Modifier
            .clip(shape)
            .background(colors.nothingSurface)
            .border(1.dp, colors.nothingBorder, shape)

        isNeumorph -> Modifier
            .neumorphicShadow(
                shape = shape,
                surfaceColor = colors.neuSurface,
                elevation = 5.dp,
                offset = 3.dp,
                cornerRadius = height / 2,
            )
            .clip(shape)
            .background(colors.neuSurface)

        else -> Modifier
            .clip(shape)
            .background(liquidGlassBodyBrush(colors = colors, baseFill = colors.glassPrimary))
            .border(0.75.dp, colors.glassBorder, shape)
    }

    Row(
        modifier = modifier
            .height(height)
            .then(containerModifier)
            .glassClickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (primary) onAccent else accent,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = if (isNothing) text.uppercase(Locale.ROOT) else text,
            style = JoyTheme.typography.bodyMedium.copy(
                fontSize = if (isNothing) 12.sp else 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = if (isNothing) 0.5.sp else 0.sp,
            ),
            color = if (primary) onAccent else colors.textPrimary,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun AudioEmptyCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    horizontal: Dp,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd

    val iconModifier = when {
        isNothing -> Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(colors.nothingSurfaceElevated)
            .border(1.dp, colors.nothingBorder, CircleShape)

        isNeumorph -> Modifier
            .size(44.dp)
            .neumorphicShadow(
                shape = CircleShape,
                surfaceColor = colors.neuSurface,
                elevation = 4.dp,
                offset = 2.5.dp,
                isCircle = true,
            )
            .clip(CircleShape)
            .background(colors.neuSurface)

        else -> Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(colors.iconGlassFill)
            .border(0.75.dp, colors.iconGlassBorder, CircleShape)
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontal, vertical = 4.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = iconModifier,
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                style = JoyTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
            )
            Text(
                text = subtitle,
                style = JoyTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
    }
}
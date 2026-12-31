package com.example.joyit.feature.audio

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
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
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.joyit.core.designsystem.components.GlassIconButton
import com.example.joyit.core.designsystem.components.GlassSearchBar
import com.example.joyit.core.designsystem.components.SkeletonBox
import com.example.joyit.core.designsystem.components.accentGlowShadow
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.components.liquidGlassBodyBrush
import com.example.joyit.core.designsystem.components.neumorphicInset
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.permission.MediaAccessCard
import com.example.joyit.core.util.formatDuration
import com.example.joyit.core.util.smartSearchFilter
import com.example.joyit.data.local.FolderTagPalette
import com.example.joyit.domain.model.AudioAlbum
import com.example.joyit.domain.model.AudioItem
import com.example.joyit.domain.model.MediaFolderOption
import com.example.joyit.domain.model.MediaType
import com.example.joyit.domain.model.Playlist
import com.example.joyit.domain.model.toTarget
import com.example.joyit.feature.audio.components.AlbumCard
import com.example.joyit.feature.audio.components.AlbumVinylCard
import com.example.joyit.feature.audio.components.AlphabetFastScroller
import com.example.joyit.feature.audio.components.AudioArtistRow
import com.example.joyit.feature.audio.components.AudioFolderCard
import com.example.joyit.feature.audio.components.SongRow
import com.example.joyit.feature.audio.components.leadingIndexChar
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
import com.example.joyit.feature.playlists.smartPlaylistDetailTab
import com.example.joyit.service.playback.MediaIds
import kotlinx.coroutines.launch
import java.util.Locale

private val AudioTabs = listOf("Songs", "Folders", "Artists", "Albums", "Favorites", "Playlists")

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
    val scope = rememberCoroutineScope()

    val playlistsVm: PlaylistsViewModel = hiltViewModel()
    val playlists by playlistsVm.playlists.collectAsStateWithLifecycle()
    val selectedId by playlistsVm.selectedId.collectAsStateWithLifecycle()
    val smartPlaylists by playlistsVm.smartPlaylists.collectAsStateWithLifecycle()
    val detail by playlistsVm.detail.collectAsStateWithLifecycle()
    val selectedSmart by playlistsVm.selectedSmart.collectAsStateWithLifecycle()
    val smartDetail by playlistsVm.smartDetail.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<Playlist?>(null) }
    var deleteTarget by remember { mutableStateOf<Playlist?>(null) }

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var selectedFolderId by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedArtistName by rememberSaveable { mutableStateOf<String?>(null) }
    var queryText by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(queryText) { viewModel.onQueryChange(queryText) }

    val openFolder = remember(state.folders, selectedFolderId) {
        selectedFolderId?.let { id -> state.folders.firstOrNull { it.folderId == id } }
    }
    val openArtist = remember(state.artists, selectedArtistName) {
        selectedArtistName?.let { name -> state.artists.firstOrNull { it.name == name } }
    }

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
        1 -> "Search audio folders"
        2 -> "Search artists, albums"
        3 -> "Search albums, folders"
        4 -> "Search favorite songs"
        5 -> "Search playlists"
        else -> "Search songs, artists"
    }

    ProvideSelectAll {
        val shown: List<AudioItem> = when (tab) {
            0 -> state.songs
            1 -> openFolder?.tracks.orEmpty()
            2 -> openArtist?.tracks.orEmpty()
            4 -> state.favorites
            5 -> (smartDetail?.songs ?: detail?.songs).orEmpty()
            else -> emptyList()
        }
        shown.map { it.toTarget() }
    }

    BackHandler(
        enabled = (tab == 1 && openFolder != null) ||
                (tab == 2 && openArtist != null) ||
                (tab == 5 && (selectedId != null || selectedSmart != null)),
    ) {
        when (tab) {
            1 -> selectedFolderId = null
            2 -> selectedArtistName = null
            5 -> playlistsVm.close()
        }
    }
    DisposableEffect(tab, selectedId) {
        mediaActions.activePlaylistId = if (tab == 5) selectedId else null
        onDispose { mediaActions.activePlaylistId = null }
    }

    val gridState = rememberLazyGridState()
    LaunchedEffect(tab, selectedFolderId, selectedArtistName) { gridState.scrollToItem(0) }

    val fastScrollerMap: Map<Char, Int> = remember(
        tab,
        state.songs,
        state.artists,
        albumDisplayItems,
        openArtist,
    ) {
        when {
            tab == 0 && state.songs.size >= 8 -> {
                val offset = 2
                buildMap {
                    state.songs.forEachIndexed { idx, song ->
                        putIfAbsent(leadingIndexChar(song.title), offset + idx)
                    }
                }
            }
            tab == 2 && openArtist == null && state.artists.size >= 8 -> {
                val offset = 1
                buildMap {
                    state.artists.forEachIndexed { idx, artist ->
                        putIfAbsent(leadingIndexChar(artist.name), offset + idx)
                    }
                }
            }
            tab == 3 && albumDisplayItems.size >= 8 -> {
                val offset = 1
                buildMap {
                    albumDisplayItems.forEachIndexed { idx, item ->
                        val label = when (item) {
                            is AudioAlbumDisplayItem.Device -> item.album.name
                            is AudioAlbumDisplayItem.Custom -> item.option.name
                        }
                        putIfAbsent(leadingIndexChar(label), offset + idx)
                    }
                }
            }
            else -> emptyMap()
        }
    }

    val showFastScroller = fastScrollerMap.size >= 3 && state.access.canReadAudio && !state.isLoading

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
                modifier = Modifier.padding(start = h, end = h, top = 6.dp, bottom = 8.dp),
            )

            AudioTabStrip(
                options = AudioTabs,
                selectedIndex = tab,
                onSelect = { next ->
                    tab = next
                    if (next != 1) selectedFolderId = null
                    if (next != 2) selectedArtistName = null
                },
                horizontal = h,
                modifier = Modifier.padding(bottom = 6.dp),
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    state = gridState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = 6.dp,
                        bottom = contentPadding.calculateBottomPadding() + JoyDimensions.SpaceStandard,
                    ),
                    verticalArrangement = Arrangement.spacedBy(if (tab == 1 || tab == 3) 14.dp else 8.dp),
                ) {
                    when {
                        state.isLoading -> {
                            if (tab == 1 || tab == 3) {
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

                        state.totalSongs == 0 && tab != 3 && tab != 5 -> {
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
                                    modifier = if (showFastScroller) Modifier.padding(end = 18.dp) else Modifier,
                                )
                            }
                        }

                        tab == 1 -> {
                            if (openFolder != null) {
                                fullSpan("folder_detail_header") {
                                    AudioDrilldownHeader(
                                        title = openFolder.name,
                                        subtitle = "${openFolder.songCount} songs · ${formatDuration(openFolder.totalDurationMs)}",
                                        horizontal = h,
                                        onBack = { selectedFolderId = null },
                                        trailing = {
                                            AudioModeChip(
                                                text = if (openFolder.isPinned) "Pinned" else "Pin",
                                                icon = Icons.Rounded.PushPin,
                                                selected = openFolder.isPinned,
                                                onClick = { viewModel.togglePinFolder(openFolder.folderId) },
                                            )
                                        },
                                    )
                                }
                                fullSpan("folder_detail_actions") {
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
                                            onClick = { gate { viewModel.playAll(openFolder.tracks, shuffle = false) } },
                                            modifier = Modifier.weight(1f),
                                        )
                                        AudioActionPill(
                                            text = "Shuffle",
                                            icon = Icons.Rounded.Shuffle,
                                            primary = false,
                                            onClick = { gate { viewModel.playAll(openFolder.tracks, shuffle = true) } },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                                itemsIndexed(
                                    items = openFolder.tracks,
                                    key = { _, song -> "fd${song.id}" },
                                    span = { _, _ -> GridItemSpan(maxLineSpan) },
                                ) { _, song ->
                                    SongRow(
                                        song = song,
                                        isCurrent = state.currentMediaId == MediaIds.audio(song.id),
                                        isPlaying = state.isPlaying,
                                        onClick = { gate { viewModel.play(song, openFolder.tracks) } },
                                    )
                                }
                            } else {
                                fullSpan("folders_header") {
                                    AudioSectionHeader(
                                        title = "Folders",
                                        count = state.folders.size,
                                        horizontal = h,
                                    ) {
                                        SortMenuButton(
                                            sort = state.sort,
                                            ascending = state.ascending,
                                            onSortSelected = viewModel::onSortSelected,
                                            contentDescription = "Sort audio folders",
                                        )
                                    }
                                }
                                if (state.folders.isEmpty()) {
                                    fullSpan("folders_none") {
                                        AudioEmptyCard(
                                            icon = Icons.Rounded.FolderOpen,
                                            title = "No matching folders",
                                            subtitle = "Try another keyword or clear hidden folders in Settings.",
                                            horizontal = h,
                                        )
                                    }
                                }
                                itemsIndexed(
                                    items = state.folders,
                                    key = { _, folder -> "af${folder.folderId}" },
                                ) { index, folder ->
                                    val left = index % 2 == 0
                                    val tagColor = state.folderColorTags[folder.folderId]?.let { tagId ->
                                        FolderTagPalette.firstOrNull { it.id == tagId }?.color
                                    }
                                    AudioFolderCard(
                                        folder = folder,
                                        tagColor = tagColor,
                                        onClick = { selectedFolderId = folder.folderId },
                                        onPinToggle = { viewModel.togglePinFolder(folder.folderId) },
                                        modifier = Modifier.padding(
                                            start = if (left) h else 6.dp,
                                            end = if (left) 6.dp else h,
                                        ),
                                    )
                                }
                            }
                        }

                        tab == 2 -> {
                            if (openArtist != null) {
                                fullSpan("artist_detail_header") {
                                    val albumLabel = if (openArtist.albumCount == 1) "1 album" else "${openArtist.albumCount} albums"
                                    AudioDrilldownHeader(
                                        title = openArtist.name,
                                        subtitle = "$albumLabel · ${openArtist.songCount} songs · ${formatDuration(openArtist.totalDurationMs)}",
                                        horizontal = h,
                                        onBack = { selectedArtistName = null },
                                    )
                                }
                                fullSpan("artist_detail_actions") {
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
                                            onClick = { gate { viewModel.playAll(openArtist.tracks, shuffle = false) } },
                                            modifier = Modifier.weight(1f),
                                        )
                                        AudioActionPill(
                                            text = "Shuffle",
                                            icon = Icons.Rounded.Shuffle,
                                            primary = false,
                                            onClick = { gate { viewModel.playAll(openArtist.tracks, shuffle = true) } },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                                itemsIndexed(
                                    items = openArtist.tracks,
                                    key = { _, song -> "ar${song.id}" },
                                    span = { _, _ -> GridItemSpan(maxLineSpan) },
                                ) { _, song ->
                                    SongRow(
                                        song = song,
                                        isCurrent = state.currentMediaId == MediaIds.audio(song.id),
                                        isPlaying = state.isPlaying,
                                        onClick = { gate { viewModel.play(song, openArtist.tracks) } },
                                    )
                                }
                            } else {
                                fullSpan("artists_header") {
                                    AudioSectionHeader(
                                        title = "Artists",
                                        count = state.artists.size,
                                        horizontal = h,
                                    ) {
                                        SortMenuButton(
                                            sort = state.sort,
                                            ascending = state.ascending,
                                            onSortSelected = viewModel::onSortSelected,
                                            contentDescription = "Sort artists",
                                        )
                                    }
                                }
                                if (state.artists.isEmpty()) {
                                    fullSpan("artists_none") {
                                        AudioEmptyCard(
                                            icon = Icons.Rounded.Person,
                                            title = "No matching artists",
                                            subtitle = "Try another artist name or clear your search.",
                                            horizontal = h,
                                        )
                                    }
                                }
                                itemsIndexed(
                                    items = state.artists,
                                    key = { _, artist -> "art_${artist.name.lowercase(Locale.ROOT)}" },
                                    span = { _, _ -> GridItemSpan(maxLineSpan) },
                                ) { _, artist ->
                                    val isCurrentArtist = state.currentMediaId != null &&
                                            artist.tracks.any { MediaIds.audio(it.id) == state.currentMediaId }
                                    AudioArtistRow(
                                        artist = artist,
                                        isCurrentArtist = isCurrentArtist,
                                        onClick = { selectedArtistName = artist.name },
                                        modifier = if (showFastScroller) Modifier.padding(end = 18.dp) else Modifier,
                                    )
                                }
                            }
                        }

                        tab == 3 -> {
                            fullSpan("albums_header") {
                                AudioSectionHeader(
                                    title = "Albums",
                                    count = albumDisplayItems.size,
                                    horizontal = h,
                                ) {
                                    AudioModeChip(
                                        text = if (state.vinylWallMode) "Vinyl" else "Cover",
                                        icon = if (state.vinylWallMode) Icons.Rounded.Album else Icons.Rounded.GridView,
                                        selected = state.vinylWallMode,
                                        onClick = viewModel::toggleVinylWall,
                                    )
                                    AudioActionPill(
                                        text = "New",
                                        icon = Icons.Rounded.CreateNewFolder,
                                        primary = false,
                                        height = 34.dp,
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
                                val cardPad = Modifier.padding(
                                    start = if (left) h else 6.dp,
                                    end = if (left) 6.dp else h + if (showFastScroller) 14.dp else 0.dp,
                                )
                                if (state.vinylWallMode) {
                                    val isCurrentAlbum = state.isPlaying &&
                                            item is AudioAlbumDisplayItem.Device &&
                                            state.folders.firstOrNull { it.folderId == item.album.albumId }
                                                ?.tracks
                                                ?.any { MediaIds.audio(it.id) == state.currentMediaId } == true
                                    AlbumVinylCard(
                                        album = album,
                                        isSpinning = isCurrentAlbum,
                                        onClick = onClick,
                                        onMenuClick = onMenuClick,
                                        modifier = cardPad,
                                    )
                                } else {
                                    AlbumCard(
                                        album = album,
                                        onClick = onClick,
                                        onMenuClick = onMenuClick,
                                        modifier = cardPad,
                                    )
                                }
                            }
                        }

                        tab == 4 -> {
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
                                            height = 34.dp,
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
                            val openSmart = smartDetail
                            if (selectedSmart != null && openSmart != null) {
                                smartPlaylistDetailTab(
                                    smart = openSmart,
                                    horizontal = h,
                                    currentMediaId = state.currentMediaId,
                                    isPlaying = state.isPlaying,
                                    onBack = { playlistsVm.close() },
                                    onPlayAll = { gate { viewModel.playAll(openSmart.songs, shuffle = false) } },
                                    onShuffle = { gate { viewModel.playAll(openSmart.songs, shuffle = true) } },
                                    onPlay = { song -> gate { viewModel.play(song, openSmart.songs) } },
                                )
                            } else if (selectedId != null && open != null) {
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
                                    smartPlaylists = if (queryText.isBlank()) smartPlaylists else emptyList(),
                                    onOpenSmart = playlistsVm::openSmart,
                                )
                            }
                        }
                    }
                }

                if (showFastScroller) {
                    AlphabetFastScroller(
                        letterIndices = fastScrollerMap,
                        onSelectIndex = { idx ->
                            scope.launch { gridState.scrollToItem(idx) }
                        },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(
                                top = 28.dp,
                                bottom = contentPadding.calculateBottomPadding() + 18.dp,
                            ),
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
private fun AudioTabStrip(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    horizontal: Dp,
    modifier: Modifier = Modifier,
) {
    if (options.isEmpty()) return
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val onAccent = if (accent.luminance() > 0.65f) Color(0xFF14161D) else Color.White
    val safeSelected = selectedIndex.coerceIn(0, options.lastIndex)
    val chipShape = if (isNothing) RoundedCornerShape(10.dp) else CircleShape

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = horizontal, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEachIndexed { index, label ->
            val isSelected = index == safeSelected
            val chipModifier = when {
                isNothing && isSelected -> Modifier
                    .clip(chipShape)
                    .background(accent.copy(alpha = 0.22f))
                    .border(1.dp, accent, chipShape)
                isNothing -> Modifier
                    .clip(chipShape)
                    .background(colors.nothingSurface)
                    .border(1.dp, colors.nothingBorder, chipShape)
                isNeumorph && isSelected -> Modifier
                    .neumorphicInset(
                        shape = chipShape,
                        insetColor = colors.neuInset,
                        offset = 2.6.dp,
                        blur = 5.5.dp,
                        cornerRadius = 18.dp,
                    )
                    .clip(chipShape)
                    .border(0.9.dp, accent.copy(alpha = 0.60f), chipShape)
                isNeumorph -> Modifier
                    .neumorphicShadow(
                        shape = chipShape,
                        surfaceColor = colors.neuSurface,
                        offset = 4.5.dp,
                        blur = 9.dp,
                        cornerRadius = 18.dp,
                    )
                    .clip(chipShape)
                isSelected -> Modifier
                    .accentGlowShadow(
                        glowColor = colors.accentGlow.copy(alpha = 0.30f),
                        offsetY = 2.dp,
                        blur = 7.dp,
                        cornerRadius = 18.dp,
                    )
                    .clip(chipShape)
                    .background(Brush.linearGradient(listOf(colors.accentStart, colors.accentEnd)))
                else -> Modifier
                    .clip(chipShape)
                    .background(liquidGlassBodyBrush(colors = colors, baseFill = colors.glassPrimary))
                    .border(0.75.dp, colors.glassBorder, chipShape)
            }

            Box(
                modifier = Modifier
                    .height(35.dp)
                    .then(chipModifier)
                    .semantics { this.selected = isSelected }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Tab,
                        onClick = { onSelect(index) },
                    )
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (isNothing) label.uppercase(Locale.ROOT) else label,
                    style = JoyTheme.typography.labelMedium.copy(
                        fontSize = if (isNothing) 11.5.sp else 12.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = when {
                        isSelected && (isNothing || isNeumorph) -> accent
                        isSelected -> onAccent
                        else -> colors.textSecondary
                    },
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun AudioDrilldownHeader(
    title: String,
    subtitle: String,
    horizontal: Dp,
    onBack: () -> Unit,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val colors = JoyTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontal),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        GlassIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
            onClick = onBack,
            size = 36.dp,
            iconSize = 18.dp,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = JoyTheme.typography.titleLarge,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = JoyTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        trailing()
    }
}

@Composable
private fun AudioModeChip(
    text: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val shape = if (isNothing) RoundedCornerShape(10.dp) else CircleShape

    val chipMod = when {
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
                offset = 1.8.dp,
                blur = 4.dp,
                cornerRadius = 17.dp,
            )
            .clip(shape)
            .border(0.85.dp, accent.copy(alpha = 0.55f), shape)
        isNeumorph -> Modifier
            .neumorphicShadow(
                shape = shape,
                surfaceColor = colors.neuSurface,
                offset = 2.8.dp,
                blur = 6.dp,
                cornerRadius = 17.dp,
            )
            .clip(shape)
        selected -> Modifier
            .clip(shape)
            .background(accent.copy(alpha = if (colors.isLight) 0.16f else 0.22f))
            .border(0.85.dp, accent.copy(alpha = 0.72f), shape)
        else -> Modifier
            .clip(shape)
            .background(liquidGlassBodyBrush(colors = colors, baseFill = colors.glassPrimary))
            .border(0.75.dp, colors.glassBorder, shape)
    }

    Row(
        modifier = Modifier
            .height(34.dp)
            .then(chipMod)
            .glassClickable(onClick = onClick)
            .padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) accent else colors.iconSecondary,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = if (isNothing) text.uppercase(Locale.ROOT) else text,
            style = JoyTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            ),
            color = if (selected) accent else colors.textPrimary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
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
    height: Dp = 38.dp,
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
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (primary) onAccent else accent,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = if (isNothing) text.uppercase(Locale.ROOT) else text,
            style = JoyTheme.typography.bodyMedium.copy(
                fontSize = if (isNothing) 11.5.sp else 13.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = if (isNothing) 0.5.sp else 0.sp,
            ),
            color = if (primary) onAccent else colors.textPrimary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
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
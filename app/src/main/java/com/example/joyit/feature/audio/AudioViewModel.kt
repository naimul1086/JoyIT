package com.example.joyit.feature.audio

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.joyit.core.permission.MediaAccessState
import com.example.joyit.core.permission.MediaAccessTracker
import com.example.joyit.core.util.smartSearchFilter
import com.example.joyit.data.local.LibraryOrganizationStore
import com.example.joyit.domain.model.AudioAlbum
import com.example.joyit.domain.model.AudioItem
import com.example.joyit.domain.model.MediaType
import com.example.joyit.domain.model.VideoSort
import com.example.joyit.domain.model.sortedAlbums
import com.example.joyit.domain.model.sortedAudio
import com.example.joyit.domain.model.toAlbums
import com.example.joyit.domain.repository.MediaRepository
import com.example.joyit.domain.repository.PreferencesRepository
import com.example.joyit.domain.repository.UserDataRepository
import com.example.joyit.service.playback.AudioPlayer
import com.example.joyit.service.playback.PlaybackObserver
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

data class AudioFolderGroup(
    val folderId: Long,
    val name: String,
    val tracks: List<AudioItem>,
    val songCount: Int,
    val totalDurationMs: Long,
    val totalSizeBytes: Long,
    val latestDateAddedSec: Long,
    val coverUri: String,
    val coverArtUri: String,
    val mosaicCovers: List<Pair<String, String?>>,
    val isPinned: Boolean = false,
)

data class AudioArtistGroup(
    val name: String,
    val tracks: List<AudioItem>,
    val albumCount: Int,
    val songCount: Int,
    val totalDurationMs: Long,
    val totalSizeBytes: Long,
    val latestDateAddedSec: Long,
    val coverUri: String,
    val coverArtUri: String,
    val coverFallbacks: List<Pair<String, String?>>,
)

data class AudioUiState(
    val isLoading: Boolean = true,
    val access: MediaAccessState = MediaAccessState(
        videoGranted = false,
        audioGranted = false,
        videoPartial = false,
    ),
    /** All visible songs on the device (after short-audio & hidden-folder filters), before searching. */
    val totalSongs: Int = 0,
    val songs: List<AudioItem> = emptyList(),
    val folders: List<AudioFolderGroup> = emptyList(),
    val artists: List<AudioArtistGroup> = emptyList(),
    val albums: List<AudioAlbum> = emptyList(),
    val favorites: List<AudioItem> = emptyList(),
    val pinnedFolderIds: Set<Long> = emptySet(),
    val folderColorTags: Map<Long, Int> = emptyMap(),
    val vinylWallMode: Boolean = false,
    val hideShortAudio: Boolean = false,
    val sort: VideoSort = VideoSort.DATE_ADDED,
    val ascending: Boolean = false,
    val currentMediaId: String? = null,
    val isPlaying: Boolean = false,
)

@HiltViewModel
class AudioViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    repository: MediaRepository,
    observer: PlaybackObserver,
    userData: UserDataRepository,
    private val preferences: PreferencesRepository,
    private val audioPlayer: AudioPlayer,
    private val accessTracker: MediaAccessTracker,
) : ViewModel() {

    init {
        observer.start()
        LibraryOrganizationStore.ensureLoaded(context)
    }

    private val query = MutableStateFlow("")

    private val library = combine(
        accessTracker.state,
        repository.observeAudio(),
        userData.observeFavorites(MediaType.AUDIO),
    ) { access, all, favoriteRefs -> Triple(access, all, favoriteRefs) }

    val uiState: StateFlow<AudioUiState> = combine(
        library,
        observer.nowPlaying,
        preferences.audioPrefs,
        query,
        LibraryOrganizationStore.state,
    ) { (access, rawAll, favoriteRefs), nowPlaying, audioPrefs, q, org ->
        val visibleAll = rawAll.filter { song ->
            !org.isExcludedName(song.folderName) &&
                    (!org.hideShortAudio || song.durationMs <= 0L || song.durationMs >= 30_000L)
        }
        val needle = q.trim()
        val byId = visibleAll.associateBy { it.id }

        val sortedSongsBase = visibleAll.sortedAudio(audioPrefs.sort, audioPrefs.ascending)
        val sortedSongs = if (needle.isEmpty()) {
            sortedSongsBase
        } else {
            smartSearchFilter(
                items = sortedSongsBase,
                query = needle,
                primary = { it.title },
                secondary = { listOf(it.artist, it.album, it.folderName) },
            )
        }

        val foldersBase = buildFolders(
            songs = visibleAll,
            pinnedIds = org.pinnedFolderIds,
            sort = audioPrefs.sort,
            ascending = audioPrefs.ascending,
        )
        val filteredFolders = if (needle.isEmpty()) {
            foldersBase
        } else {
            smartSearchFilter(
                items = foldersBase,
                query = needle,
                primary = { it.name },
                secondary = { it.tracks.map { t -> t.artist }.distinct().take(6) },
            )
        }

        val artistsBase = buildArtists(
            songs = visibleAll,
            sort = audioPrefs.sort,
            ascending = audioPrefs.ascending,
        )
        val filteredArtists = if (needle.isEmpty()) {
            artistsBase
        } else {
            smartSearchFilter(
                items = artistsBase,
                query = needle,
                primary = { it.name },
                secondary = { it.tracks.map { t -> t.album }.distinct().take(6) },
            )
        }

        val albumsBase = visibleAll.toAlbums().sortedAlbums(audioPrefs.sort, audioPrefs.ascending)
        val sortedAlbums = if (needle.isEmpty()) {
            albumsBase
        } else {
            smartSearchFilter(
                items = albumsBase,
                query = needle,
                primary = { it.name },
                secondary = { listOf(it.artist) },
            )
        }

        val favBase = favoriteRefs.mapNotNull { byId[it.id] }
        val filteredFavs = if (needle.isEmpty()) {
            favBase
        } else {
            smartSearchFilter(
                items = favBase,
                query = needle,
                primary = { it.title },
                secondary = { listOf(it.artist, it.album, it.folderName) },
            )
        }

        AudioUiState(
            isLoading = false,
            access = access,
            totalSongs = visibleAll.size,
            songs = sortedSongs,
            folders = filteredFolders,
            artists = filteredArtists,
            albums = sortedAlbums,
            favorites = filteredFavs,
            pinnedFolderIds = org.pinnedFolderIds,
            folderColorTags = org.folderColorTags,
            vinylWallMode = org.vinylWallMode,
            hideShortAudio = org.hideShortAudio,
            sort = audioPrefs.sort,
            ascending = audioPrefs.ascending,
            currentMediaId = nowPlaying?.mediaId,
            isPlaying = nowPlaying?.isPlaying == true,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AudioUiState(),
        )

    fun onQueryChange(value: String) {
        query.value = value
    }

    /** Picking a new option uses its natural direction; picking the current one flips the direction. */
    fun onSortSelected(sort: VideoSort) {
        viewModelScope.launch {
            preferences.updateAudioPrefs { current ->
                if (current.sort == sort) {
                    current.copy(ascending = !current.ascending)
                } else {
                    current.copy(sort = sort, ascending = sort.defaultAscending)
                }
            }
        }
    }

    fun toggleVinylWall() {
        LibraryOrganizationStore.setVinylWallMode(context, !uiState.value.vinylWallMode)
    }

    fun togglePinFolder(folderId: Long) {
        LibraryOrganizationStore.togglePin(context, folderId)
    }

    fun play(song: AudioItem, queue: List<AudioItem>) {
        viewModelScope.launch {
            audioPlayer.play(queue, queue.indexOfFirst { it.id == song.id })
        }
    }

    fun playAll(queue: List<AudioItem>, shuffle: Boolean) {
        viewModelScope.launch {
            val start = if (shuffle && queue.isNotEmpty()) queue.indices.random() else 0
            audioPlayer.play(queue, start, shuffle = shuffle)
        }
    }

    fun onPermissionResult() = accessTracker.refresh()
}

private fun buildFolders(
    songs: List<AudioItem>,
    pinnedIds: Set<Long>,
    sort: VideoSort,
    ascending: Boolean,
): List<AudioFolderGroup> {
    val groups = songs.groupBy { it.folderId }.map { (folderId, rawTracks) ->
        val tracks = rawTracks.sortedAudio(sort, ascending)
        val newest = rawTracks.maxByOrNull { it.dateAddedSec } ?: rawTracks.first()
        val distinctAlbumCovers = rawTracks
            .asSequence()
            .sortedByDescending { it.dateAddedSec }
            .distinctBy { if (it.albumArtUri.isNotBlank()) it.albumArtUri else it.albumId.toString() }
            .map { it.uri to it.albumArtUri.ifBlank { null } }
            .take(4)
            .toList()
        val mosaic = if (distinctAlbumCovers.size >= 4) {
            distinctAlbumCovers
        } else {
            (distinctAlbumCovers + rawTracks.map { it.uri to it.albumArtUri.ifBlank { null } })
                .distinctBy { it.first }
                .take(4)
        }
        AudioFolderGroup(
            folderId = folderId,
            name = rawTracks.first().folderName.ifBlank { "Music" },
            tracks = tracks,
            songCount = tracks.size,
            totalDurationMs = tracks.sumOf { it.durationMs },
            totalSizeBytes = tracks.sumOf { it.sizeBytes },
            latestDateAddedSec = newest.dateAddedSec,
            coverUri = newest.uri,
            coverArtUri = newest.albumArtUri,
            mosaicCovers = mosaic,
            isPinned = folderId in pinnedIds,
        )
    }

    val comparator: Comparator<AudioFolderGroup> = when (sort) {
        VideoSort.NAME -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
        VideoSort.DATE_ADDED -> compareBy { it.latestDateAddedSec }
        VideoSort.DURATION -> compareBy { it.totalDurationMs }
        VideoSort.SIZE -> compareBy { it.totalSizeBytes }
    }
    val directed = if (ascending) comparator else comparator.reversed()
    return groups.sortedWith(
        compareByDescending<AudioFolderGroup> { it.isPinned }.then(directed),
    )
}

private fun buildArtists(
    songs: List<AudioItem>,
    sort: VideoSort,
    ascending: Boolean,
): List<AudioArtistGroup> {
    val groups = songs.groupBy { song ->
        song.artist.trim().ifBlank { "Unknown artist" }.lowercase(Locale.ROOT)
    }.map { (_, rawTracks) ->
        val tracks = rawTracks.sortedAudio(sort, ascending)
        val displayName = rawTracks
            .firstNotNullOfOrNull { it.artist.trim().takeIf(String::isNotEmpty) }
            ?: "Unknown artist"
        val byRecent = rawTracks.sortedByDescending { it.dateAddedSec }
        val lead = byRecent.first()
        val fallbacks = byRecent
            .drop(1)
            .distinctBy { it.albumId }
            .take(12)
            .map { it.uri to it.albumArtUri.ifBlank { null } }
        AudioArtistGroup(
            name = displayName,
            tracks = tracks,
            albumCount = tracks.map { it.albumId }.distinct().size.coerceAtLeast(1),
            songCount = tracks.size,
            totalDurationMs = tracks.sumOf { it.durationMs },
            totalSizeBytes = tracks.sumOf { it.sizeBytes },
            latestDateAddedSec = lead.dateAddedSec,
            coverUri = lead.uri,
            coverArtUri = lead.albumArtUri,
            coverFallbacks = fallbacks,
        )
    }

    val comparator: Comparator<AudioArtistGroup> = when (sort) {
        VideoSort.NAME -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
        VideoSort.DATE_ADDED -> compareBy { it.latestDateAddedSec }
        VideoSort.DURATION -> compareBy { it.totalDurationMs }
        VideoSort.SIZE -> compareBy { it.totalSizeBytes }
    }
    return groups.sortedWith(if (ascending) comparator else comparator.reversed())
}
package com.example.joyit.feature.playlists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.joyit.domain.model.MediaType
import com.example.joyit.domain.model.Playlist
import com.example.joyit.domain.model.VideoItem
import com.example.joyit.domain.repository.MediaRepository
import com.example.joyit.domain.repository.UserDataRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class SmartVideoPlaylistKind(
    val title: String,
    val subtitle: String,
) {
    MOST_WATCHED("Most Watched", "Frequently replayed"),
    RECENTLY_ADDED("Recently Added", "Fresh clips on device"),
    HD_4K("HD & 4K Cinema", "1080p, 2K & 4K quality"),
    UNWATCHED("Unwatched", "Videos waiting to play"),
}

data class SmartVideoPlaylist(
    val kind: SmartVideoPlaylistKind,
    val videos: List<VideoItem>,
)

/** An opened video playlist with the videos that still exist on the device, in playlist order. */
data class VideoPlaylistDetail(
    val playlist: Playlist,
    val videos: List<VideoItem>,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class VideoPlaylistsViewModel @Inject constructor(
    private val userData: UserDataRepository,
    mediaRepository: MediaRepository,
) : ViewModel() {

    val playlists: StateFlow<List<Playlist>> = userData.observePlaylists(MediaType.VIDEO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favorites: StateFlow<List<VideoItem>> = combine(
        userData.observeFavorites(MediaType.VIDEO),
        mediaRepository.observeVideos(),
    ) { refs, videos ->
        val byId = videos.associateBy { it.id }
        refs.mapNotNull { byId[it.id] }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val smartPlaylists: StateFlow<List<SmartVideoPlaylist>> = combine(
        mediaRepository.observeVideos(),
        userData.observeAllHistory(),
    ) { videos, history ->
        if (videos.isEmpty()) {
            emptyList()
        } else {
            val byId = videos.associateBy { it.id }
            val videoHistory = history.filter { it.ref.type == MediaType.VIDEO }
            val playedIds = videoHistory.mapTo(HashSet()) { it.ref.id }

            val mostWatched = videoHistory
                .sortedWith(
                    compareByDescending<com.example.joyit.domain.model.HistoryEntry> { it.playCount }
                        .thenByDescending { it.lastPlayedAt },
                )
                .mapNotNull { byId[it.ref.id] }
                .take(30)

            val recentlyAdded = videos
                .sortedByDescending { it.dateAddedSec }
                .take(30)

            val hd4k = videos
                .filter { maxOf(it.width, it.height) >= 1920 || minOf(it.width, it.height) >= 1080 }
                .sortedByDescending { maxOf(it.width, it.height) }

            val unwatched = videos
                .filterNot { it.id in playedIds }
                .sortedByDescending { it.dateAddedSec }

            buildList {
                add(SmartVideoPlaylist(SmartVideoPlaylistKind.MOST_WATCHED, mostWatched))
                add(SmartVideoPlaylist(SmartVideoPlaylistKind.RECENTLY_ADDED, recentlyAdded))
                add(SmartVideoPlaylist(SmartVideoPlaylistKind.HD_4K, hd4k))
                add(SmartVideoPlaylist(SmartVideoPlaylistKind.UNWATCHED, unwatched))
            }
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _selectedId = MutableStateFlow<Long?>(null)
    val selectedId: StateFlow<Long?> = _selectedId.asStateFlow()

    private val _selectedSmart = MutableStateFlow<SmartVideoPlaylistKind?>(null)
    val selectedSmart: StateFlow<SmartVideoPlaylistKind?> = _selectedSmart.asStateFlow()

    val detail: StateFlow<VideoPlaylistDetail?> = _selectedId
        .flatMapLatest { id ->
            if (id == null) {
                flowOf(null)
            } else {
                combine(
                    userData.observePlaylist(id),
                    userData.observePlaylistItems(id),
                    mediaRepository.observeVideos(),
                ) { playlist, refs, videos ->
                    if (playlist == null) {
                        null
                    } else {
                        val byId = videos.associateBy { it.id }
                        VideoPlaylistDetail(
                            playlist = playlist,
                            videos = refs.filter { it.type == MediaType.VIDEO }.mapNotNull { byId[it.id] },
                        )
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val smartDetail: StateFlow<SmartVideoPlaylist?> = combine(
        _selectedSmart,
        smartPlaylists,
    ) { kind, list ->
        kind?.let { k -> list.firstOrNull { it.kind == k } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun open(id: Long) {
        _selectedSmart.value = null
        _selectedId.value = id
    }

    fun openSmart(kind: SmartVideoPlaylistKind) {
        _selectedId.value = null
        _selectedSmart.value = kind
    }

    fun close() {
        _selectedId.value = null
        _selectedSmart.value = null
    }

    fun create(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch { userData.createPlaylist(clean, MediaType.VIDEO) }
    }

    fun rename(id: Long, name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch { userData.renamePlaylist(id, clean) }
    }

    fun delete(id: Long) {
        if (_selectedId.value == id) _selectedId.value = null
        viewModelScope.launch { userData.deletePlaylist(id) }
    }
}
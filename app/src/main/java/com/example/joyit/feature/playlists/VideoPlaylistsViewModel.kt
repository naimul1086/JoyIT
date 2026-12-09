package com.example.joyit.feature.playlists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.joyit.domain.model.MediaType
import com.example.joyit.domain.model.Playlist
import com.example.joyit.domain.model.VideoItem
import com.example.joyit.domain.repository.MediaRepository
import com.example.joyit.domain.repository.UserDataRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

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

    private val _selectedId = MutableStateFlow<Long?>(null)
    val selectedId: StateFlow<Long?> = _selectedId.asStateFlow()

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

    fun open(id: Long) {
        _selectedId.value = id
    }

    fun close() {
        _selectedId.value = null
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
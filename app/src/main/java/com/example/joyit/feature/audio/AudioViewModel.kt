package com.example.joyit.feature.audio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.joyit.core.permission.MediaAccessState
import com.example.joyit.core.permission.MediaAccessTracker
import com.example.joyit.core.util.smartSearchFilter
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AudioUiState(
    val isLoading: Boolean = true,
    val access: MediaAccessState = MediaAccessState(
        videoGranted = false,
        audioGranted = false,
        videoPartial = false,
    ),
    /** All songs on the device, before searching. */
    val totalSongs: Int = 0,
    val songs: List<AudioItem> = emptyList(),
    val albums: List<AudioAlbum> = emptyList(),
    val favorites: List<AudioItem> = emptyList(),
    val sort: VideoSort = VideoSort.DATE_ADDED,
    val ascending: Boolean = false,
    val currentMediaId: String? = null,
    val isPlaying: Boolean = false,
)

@HiltViewModel
class AudioViewModel @Inject constructor(
    repository: MediaRepository,
    observer: PlaybackObserver,
    userData: UserDataRepository,
    private val preferences: PreferencesRepository,
    private val audioPlayer: AudioPlayer,
    private val accessTracker: MediaAccessTracker,
) : ViewModel() {

    init {
        observer.start()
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
    ) { (access, all, favoriteRefs), nowPlaying, audioPrefs, q ->
        val needle = q.trim()
        val byId = all.associateBy { it.id }

        val sortedSongs = if (needle.isEmpty()) {
            all.sortedAudio(audioPrefs.sort, audioPrefs.ascending)
        } else {
            smartSearchFilter(
                items = all.sortedAudio(audioPrefs.sort, audioPrefs.ascending),
                query = needle,
                primary = { it.title },
                secondary = { listOf(it.artist, it.album, it.folderName) },
            )
        }

        val albumsBase = all.toAlbums().sortedAlbums(audioPrefs.sort, audioPrefs.ascending)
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
            totalSongs = all.size,
            songs = sortedSongs,
            albums = sortedAlbums,
            favorites = filteredFavs,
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
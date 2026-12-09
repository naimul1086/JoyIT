package com.example.joyit.feature.audio

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.joyit.core.navigation.JoyRoutes
import com.example.joyit.domain.model.AudioItem
import com.example.joyit.domain.model.sortedAudio
import com.example.joyit.domain.repository.MediaRepository
import com.example.joyit.domain.repository.PreferencesRepository
import com.example.joyit.service.playback.AudioPlayer
import com.example.joyit.service.playback.PlaybackObserver
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AlbumDetailUiState(
    val isLoading: Boolean = true,
    val name: String = "",
    val artist: String = "",
    val songs: List<AudioItem> = emptyList(),
    val totalDurationMs: Long = 0,
    val currentMediaId: String? = null,
    val isPlaying: Boolean = false,
)

@HiltViewModel
class AlbumDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    repository: MediaRepository,
    observer: PlaybackObserver,
    preferences: PreferencesRepository,
    private val audioPlayer: AudioPlayer,
) : ViewModel() {

    private val folderId: Long = requireNotNull(savedStateHandle.get<Long>(JoyRoutes.AUDIO_ALBUM_ARG)) {
        "Album id missing from navigation arguments"
    }

    init {
        observer.start()
    }

    val uiState: StateFlow<AlbumDetailUiState> = combine(
        repository.observeAudio(),
        observer.nowPlaying,
        preferences.audioPrefs,
    ) { all, nowPlaying, audioPrefs ->
        val songs = all
            .filter { it.folderId == folderId }
            .sortedAudio(audioPrefs.sort, audioPrefs.ascending)
        val artists = songs.map { it.artist }.distinct()
        AlbumDetailUiState(
            isLoading = false,
            name = songs.firstOrNull()?.folderName.orEmpty(),
            artist = if (artists.size == 1) artists.first() else if (artists.isEmpty()) "" else "Various artists",
            songs = songs,
            totalDurationMs = songs.sumOf { it.durationMs },
            currentMediaId = nowPlaying?.mediaId,
            isPlaying = nowPlaying?.isPlaying == true,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AlbumDetailUiState(),
        )

    fun play(song: AudioItem) {
        viewModelScope.launch {
            val queue = uiState.value.songs
            audioPlayer.play(queue, queue.indexOfFirst { it.id == song.id })
        }
    }

    fun playAll(shuffle: Boolean) {
        viewModelScope.launch {
            val queue = uiState.value.songs
            val start = if (shuffle && queue.isNotEmpty()) queue.indices.random() else 0
            audioPlayer.play(queue, start, shuffle = shuffle)
        }
    }
}
package com.example.joyit.feature.playlists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.joyit.domain.model.AudioItem
import com.example.joyit.domain.model.MediaType
import com.example.joyit.domain.model.Playlist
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
import java.util.Locale
import javax.inject.Inject

enum class SmartAudioPlaylistKind(
    val title: String,
    val subtitle: String,
) {
    MOST_PLAYED("Most Played", "Your heavy rotation"),
    RECENTLY_ADDED("Recently Added", "Fresh tracks on device"),
    FORGOTTEN_GEMS("Forgotten Gems", "Untapped tracks waiting"),
    HI_RES("Hi-Res & Lossless", "FLAC, WAV, ALAC & studio"),
}

data class SmartAudioPlaylist(
    val kind: SmartAudioPlaylistKind,
    val songs: List<AudioItem>,
)

/** An opened playlist with the songs that still exist on the device, in playlist order. */
data class PlaylistDetail(
    val playlist: Playlist,
    val songs: List<AudioItem>,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PlaylistsViewModel @Inject constructor(
    private val userData: UserDataRepository,
    mediaRepository: MediaRepository,
) : ViewModel() {

    val playlists: StateFlow<List<Playlist>> = userData.observePlaylists(MediaType.AUDIO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val smartPlaylists: StateFlow<List<SmartAudioPlaylist>> = combine(
        mediaRepository.observeAudio(),
        userData.observeAllHistory(),
    ) { audio, history ->
        if (audio.isEmpty()) {
            emptyList()
        } else {
            val byId = audio.associateBy { it.id }
            val audioHistory = history.filter { it.ref.type == MediaType.AUDIO }
            val historyMap = audioHistory.associateBy { it.ref.id }

            val mostPlayed = audioHistory
                .sortedWith(
                    compareByDescending<com.example.joyit.domain.model.HistoryEntry> { it.playCount }
                        .thenByDescending { it.lastPlayedAt },
                )
                .mapNotNull { byId[it.ref.id] }
                .take(30)

            val recentlyAdded = audio
                .sortedByDescending { it.dateAddedSec }
                .take(30)

            val forgottenGems = audio
                .sortedWith(
                    compareBy<AudioItem> { historyMap[it.id]?.playCount ?: 0 }
                        .thenBy { historyMap[it.id]?.lastPlayedAt ?: 0L }
                        .thenBy { it.dateAddedSec },
                )
                .take(30)

            val hiRes = audio.filter(::isLosslessOrHiRes)

            buildList {
                add(SmartAudioPlaylist(SmartAudioPlaylistKind.MOST_PLAYED, mostPlayed))
                add(SmartAudioPlaylist(SmartAudioPlaylistKind.RECENTLY_ADDED, recentlyAdded))
                add(SmartAudioPlaylist(SmartAudioPlaylistKind.FORGOTTEN_GEMS, forgottenGems))
                add(SmartAudioPlaylist(SmartAudioPlaylistKind.HI_RES, hiRes))
            }
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _selectedId = MutableStateFlow<Long?>(null)
    val selectedId: StateFlow<Long?> = _selectedId.asStateFlow()

    private val _selectedSmart = MutableStateFlow<SmartAudioPlaylistKind?>(null)
    val selectedSmart: StateFlow<SmartAudioPlaylistKind?> = _selectedSmart.asStateFlow()

    val detail: StateFlow<PlaylistDetail?> = _selectedId
        .flatMapLatest { id ->
            if (id == null) {
                flowOf(null)
            } else {
                combine(
                    userData.observePlaylist(id),
                    userData.observePlaylistItems(id),
                    mediaRepository.observeAudio(),
                ) { playlist, refs, audio ->
                    if (playlist == null) {
                        null
                    } else {
                        val byId = audio.associateBy { it.id }
                        PlaylistDetail(
                            playlist = playlist,
                            songs = refs.filter { it.type == MediaType.AUDIO }.mapNotNull { byId[it.id] },
                        )
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val smartDetail: StateFlow<SmartAudioPlaylist?> = combine(
        _selectedSmart,
        smartPlaylists,
    ) { kind, list ->
        kind?.let { k -> list.firstOrNull { it.kind == k } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun open(id: Long) {
        _selectedSmart.value = null
        _selectedId.value = id
    }

    fun openSmart(kind: SmartAudioPlaylistKind) {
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
        viewModelScope.launch { userData.createPlaylist(clean, MediaType.AUDIO) }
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

private fun isLosslessOrHiRes(song: AudioItem): Boolean {
    val mime = song.mimeType.lowercase(Locale.ROOT)
    val path = song.filePath.lowercase(Locale.ROOT)
    return "flac" in mime ||
            "wav" in mime ||
            "alac" in mime ||
            "aiff" in mime ||
            "dsd" in mime ||
            "dsf" in mime ||
            path.endsWith(".flac") ||
            path.endsWith(".wav") ||
            path.endsWith(".alac") ||
            path.endsWith(".aiff") ||
            path.endsWith(".dsf") ||
            path.endsWith(".ape")
}
package com.example.joyit.feature.stats

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.joyit.data.local.ListeningTimeStore
import com.example.joyit.domain.model.MediaType
import com.example.joyit.domain.repository.MediaRepository
import com.example.joyit.domain.repository.UserDataRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TopTrackStat(
    val id: Long,
    val title: String,
    val artist: String,
    val uri: String,
    val albumArtUri: String,
    val playCount: Int,
    val listenedMs: Long,
) {
    val estimatedMinutes: Long get() = listenedMs / 60_000L
}

data class TopArtistStat(
    val name: String,
    val playCount: Int,
    val listenedMs: Long,
) {
    val estimatedMinutes: Long get() = listenedMs / 60_000L
}

data class ListeningStatsUiState(
    val totalPlays: Int = 0,
    val audioPlays: Int = 0,
    val videoPlays: Int = 0,
    val audioListenedMs: Long = 0L,
    val videoWatchedMs: Long = 0L,
    val totalListenedMs: Long = 0L,
    val uniqueItemsPlayed: Int = 0,
    val favoritesCount: Int = 0,
    val playlistsCount: Int = 0,
    val topTracks: List<TopTrackStat> = emptyList(),
    val topArtists: List<TopArtistStat> = emptyList(),
    val latestPlayedTitle: String? = null,
) {
    val estimatedMinutes: Long get() = totalListenedMs / 60_000L
}

@HiltViewModel
class ListeningStatsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val userData: UserDataRepository,
    mediaRepository: MediaRepository,
) : ViewModel() {

    private val historyWithTime = combine(
        userData.observeAllHistory(),
        ListeningTimeStore.revision,
    ) { history, _ -> history }

    val uiState: StateFlow<ListeningStatsUiState> = combine(
        historyWithTime,
        mediaRepository.observeAudio(),
        mediaRepository.observeVideos(),
        userData.observeFavorites(MediaType.AUDIO),
        userData.observePlaylists(MediaType.AUDIO),
    ) { history, audios, videos, favs, playlists ->
        val audioMap = audios.associateBy { it.id }
        val videoMap = videos.associateBy { it.id }

        var totalPlays = 0
        var audioPlays = 0
        var videoPlays = 0
        var audioListenedMs = 0L
        var videoWatchedMs = 0L
        var totalListenedMs = 0L
        val trackStats = ArrayList<TopTrackStat>()
        val artistAgg = LinkedHashMap<String, Pair<Int, Long>>()

        val sortedByRecent = history.sortedByDescending { it.lastPlayedAt }
        val latestTitle = sortedByRecent.firstNotNullOfOrNull { entry ->
            when (entry.ref.type) {
                MediaType.AUDIO -> audioMap[entry.ref.id]?.title
                MediaType.VIDEO -> videoMap[entry.ref.id]?.title
            }
        }

        for (entry in history) {
            val count = entry.playCount.coerceAtLeast(1)
            val exactMs = ListeningTimeStore.getMs(context, entry.ref.type, entry.ref.id)
            totalPlays += count
            totalListenedMs += exactMs

            when (entry.ref.type) {
                MediaType.AUDIO -> {
                    audioPlays += count
                    audioListenedMs += exactMs
                    val track = audioMap[entry.ref.id]
                    if (track != null) {
                        trackStats += TopTrackStat(
                            id = track.id,
                            title = track.title.ifBlank { "Untitled Track" },
                            artist = track.artist.ifBlank { "Unknown Artist" },
                            uri = track.uri,
                            albumArtUri = track.albumArtUri,
                            playCount = count,
                            listenedMs = exactMs,
                        )
                        val artistName = track.artist.takeIf {
                            it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true)
                        } ?: "Unknown Artist"
                        val prev = artistAgg[artistName] ?: (0 to 0L)
                        artistAgg[artistName] = (prev.first + count) to (prev.second + exactMs)
                    }
                }
                MediaType.VIDEO -> {
                    videoPlays += count
                    videoWatchedMs += exactMs
                }
            }
        }

        val topArtists = artistAgg.entries
            .sortedWith(compareByDescending<Map.Entry<String, Pair<Int, Long>>> { it.value.second }.thenByDescending { it.value.first })
            .take(5)
            .map { (name, pair) ->
                TopArtistStat(
                    name = name,
                    playCount = pair.first,
                    listenedMs = pair.second,
                )
            }

        ListeningStatsUiState(
            totalPlays = totalPlays,
            audioPlays = audioPlays,
            videoPlays = videoPlays,
            audioListenedMs = audioListenedMs,
            videoWatchedMs = videoWatchedMs,
            totalListenedMs = totalListenedMs,
            uniqueItemsPlayed = history.size,
            favoritesCount = favs.size,
            playlistsCount = playlists.size,
            topTracks = trackStats
                .sortedWith(compareByDescending<TopTrackStat> { it.listenedMs }.thenByDescending { it.playCount })
                .take(5),
            topArtists = topArtists,
            latestPlayedTitle = latestTitle,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ListeningStatsUiState(),
    )

    fun resetStats() {
        viewModelScope.launch {
            userData.clearHistory()
            ListeningTimeStore.clear(context)
        }
    }
}
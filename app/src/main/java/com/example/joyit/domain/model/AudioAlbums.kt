package com.example.joyit.domain.model

data class AudioCoverCandidate(
    val audioUri: String,
    val albumArtUri: String,
)

data class AudioAlbum(
    /** Folder bucket id (groups all songs inside the same storage folder together). */
    val albumId: Long,
    val name: String,
    val artist: String,
    val songCount: Int,
    val totalDurationMs: Long,
    /** Newest song of the folder, used first to look up its artwork. */
    val coverSongUri: String,
    val albumArtUri: String,
    val latestDateAddedSec: Long = 0L,
    val totalSizeBytes: Long = 0L,
    /** Fallback songs (newest first, plus distinct albums) tried if the newest song has no cover art. */
    val coverFallbacks: List<AudioCoverCandidate> = emptyList(),
)

fun List<AudioItem>.toAlbums(): List<AudioAlbum> =
    groupBy { it.folderId }
        .map { (folderId, songs) ->
            val ordered = songs.sortedByDescending { it.dateAddedSec }
            val newest = ordered.first()
            val rest = ordered.drop(1)
            val recentSlice = rest.take(24)
            val distinctAlbums = rest.drop(24).distinctBy { it.albumId }
            val fallbacks = (recentSlice + distinctAlbums)
                .distinctBy { it.uri }
                .take(40)
                .map { AudioCoverCandidate(audioUri = it.uri, albumArtUri = it.albumArtUri) }
            val artists = songs.map { it.artist }.distinct()
            AudioAlbum(
                albumId = folderId,
                name = songs.first().folderName,
                artist = if (artists.size == 1) artists.first() else "Various artists",
                songCount = songs.size,
                totalDurationMs = songs.sumOf { it.durationMs },
                coverSongUri = newest.uri,
                albumArtUri = newest.albumArtUri,
                latestDateAddedSec = newest.dateAddedSec,
                totalSizeBytes = songs.sumOf { it.sizeBytes },
                coverFallbacks = fallbacks,
            )
        }
        .sortedBy { it.name.lowercase() }

fun List<AudioAlbum>.sortedAlbums(sort: VideoSort, ascending: Boolean): List<AudioAlbum> {
    val comparator: Comparator<AudioAlbum> = when (sort) {
        VideoSort.NAME -> compareBy<AudioAlbum, String>(String.CASE_INSENSITIVE_ORDER) { it.name }
        VideoSort.DATE_ADDED -> compareBy<AudioAlbum> { it.latestDateAddedSec }
        VideoSort.DURATION -> compareBy<AudioAlbum> { it.totalDurationMs }
        VideoSort.SIZE -> compareBy<AudioAlbum> { it.totalSizeBytes }
    }
    return sortedWith(if (ascending) comparator else comparator.reversed())
}
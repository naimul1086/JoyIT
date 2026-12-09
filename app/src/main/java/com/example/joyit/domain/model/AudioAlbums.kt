package com.example.joyit.domain.model

data class AudioAlbum(
    /** Folder bucket id (groups all songs inside the same storage folder together). */
    val albumId: Long,
    val name: String,
    val artist: String,
    val songCount: Int,
    val totalDurationMs: Long,
    /** A song of the folder, used to look up its artwork. */
    val coverSongUri: String,
    val albumArtUri: String,
    val latestDateAddedSec: Long = 0L,
    val totalSizeBytes: Long = 0L,
)

fun List<AudioItem>.toAlbums(): List<AudioAlbum> =
    groupBy { it.folderId }
        .map { (folderId, songs) ->
            val newest = songs.maxBy { it.dateAddedSec }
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
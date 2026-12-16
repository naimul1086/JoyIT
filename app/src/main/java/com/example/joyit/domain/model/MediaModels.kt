package com.example.joyit.domain.model

data class VideoItem(
    val id: Long,
    val uri: String,
    val title: String,
    val displayName: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val bucketId: Long,
    val bucketName: String,
    val width: Int,
    val height: Int,
    val mimeType: String,
    val relativePath: String = "",
    val filePath: String = "",
)

data class AudioItem(
    val id: Long,
    val uri: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val albumArtUri: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val mimeType: String,
    val track: Int = 0,
    val folderId: Long = 0L,
    val folderName: String = "Music",
    val relativePath: String = "",
    val filePath: String = "",
)

data class VideoFolder(
    val bucketId: Long,
    val name: String,
    val videoCount: Int,
    val totalDurationMs: Long,
    val totalSizeBytes: Long,
    /** A frame of the newest playable video in the folder. */
    val thumbnailUri: String,
    /** Date the newest video was added; used for "Date added" sorting. */
    val latestDateAddedSec: Long,
    /** Fallback URIs tried when the primary thumbnail fails to decode (e.g. audio-only container). */
    val fallbackThumbnailUris: List<String> = emptyList(),
)

data class MediaFolderOption(
    val name: String,
    val relativePath: String,
    val itemCount: Int = 0,
    val isCustom: Boolean = false,
)

fun List<VideoItem>.toFolders(): List<VideoFolder> =
    groupBy { it.bucketId }
        .map { (bucketId, items) ->
            val byNewest = items.sortedByDescending { it.dateAddedSec }
            val newest = byNewest.first()
            val withVideoTrack = byNewest.filter { it.width > 0 && it.height > 0 }
            val primary = withVideoTrack.firstOrNull() ?: newest
            val fallbacks = (withVideoTrack + byNewest)
                .asSequence()
                .map { it.uri }
                .distinct()
                .filter { it != primary.uri }
                .take(12)
                .toList()
            VideoFolder(
                bucketId = bucketId,
                name = items.first().bucketName,
                videoCount = items.size,
                totalDurationMs = items.sumOf { it.durationMs },
                totalSizeBytes = items.sumOf { it.sizeBytes },
                thumbnailUri = primary.uri,
                latestDateAddedSec = newest.dateAddedSec,
                fallbackThumbnailUris = fallbacks,
            )
        }

fun List<VideoFolder>.sortedFolders(sort: VideoSort, ascending: Boolean): List<VideoFolder> {
    val comparator: Comparator<VideoFolder> = when (sort) {
        VideoSort.NAME -> compareBy<VideoFolder, String>(String.CASE_INSENSITIVE_ORDER) { it.name }
        VideoSort.DATE_ADDED -> compareBy<VideoFolder> { it.latestDateAddedSec }
        VideoSort.DURATION -> compareBy<VideoFolder> { it.totalDurationMs }
        VideoSort.SIZE -> compareBy<VideoFolder> { it.totalSizeBytes }
    }
    return sortedWith(if (ascending) comparator else comparator.reversed())
}

fun List<AudioItem>.sortedAudio(sort: VideoSort, ascending: Boolean): List<AudioItem> {
    val comparator: Comparator<AudioItem> = when (sort) {
        VideoSort.NAME -> compareBy<AudioItem, String>(String.CASE_INSENSITIVE_ORDER) { it.title }
        VideoSort.DATE_ADDED -> compareBy<AudioItem> { it.dateAddedSec }
        VideoSort.DURATION -> compareBy<AudioItem> { it.durationMs }
        VideoSort.SIZE -> compareBy<AudioItem> { it.sizeBytes }
    }
    return sortedWith(if (ascending) comparator else comparator.reversed())
}
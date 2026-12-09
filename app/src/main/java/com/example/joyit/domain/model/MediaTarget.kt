package com.example.joyit.domain.model

/** One file the user can act on (share, rename, delete ...). */
data class MediaTarget(
    val type: MediaType,
    val id: Long,
    val uri: String,
    val title: String,
    val mimeType: String,
)

fun VideoItem.toTarget() = MediaTarget(MediaType.VIDEO, id, uri, title, mimeType)

fun AudioItem.toTarget() = MediaTarget(MediaType.AUDIO, id, uri, title, mimeType)

data class DetailRow(
    val label: String,
    val value: String,
)

/** A file in the recycle bin. */
data class TrashedItem(
    val type: MediaType,
    val id: Long,
    val uri: String,
    val name: String,
    val folder: String,
    val sizeBytes: Long,
    val daysLeft: Int,
    val mimeType: String,
) {
    val key: String get() = "${type.name}$id"
}

fun TrashedItem.toTarget() = MediaTarget(type, id, uri, name, mimeType)
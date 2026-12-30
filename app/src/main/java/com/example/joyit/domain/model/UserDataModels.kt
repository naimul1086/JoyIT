package com.example.joyit.domain.model

enum class MediaType { VIDEO, AUDIO }

data class MediaRef(
    val type: MediaType,
    val id: Long,
)

data class PlaybackPosition(
    val ref: MediaRef,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long,
)

data class Playlist(
    val id: Long,
    val name: String,
    val type: MediaType,
    val itemCount: Int,
)

data class HistoryEntry(
    val ref: MediaRef,
    val lastPlayedAt: Long,
    val playCount: Int,
)
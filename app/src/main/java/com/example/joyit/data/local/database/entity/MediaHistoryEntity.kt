package com.example.joyit.data.local.database.entity

import androidx.room.Entity
import androidx.room.Index
import com.example.joyit.domain.model.MediaType

@Entity(
    tableName = "media_history",
    primaryKeys = ["mediaType", "mediaId"],
    indices = [Index("lastPlayedAt")],
)
data class MediaHistoryEntity(
    val mediaType: MediaType,
    val mediaId: Long,
    val lastPlayedAt: Long,
    val playCount: Int,
)
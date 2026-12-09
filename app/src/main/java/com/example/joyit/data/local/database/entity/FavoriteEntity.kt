package com.example.joyit.data.local.database.entity

import androidx.room.Entity
import androidx.room.Index
import com.example.joyit.domain.model.MediaType

@Entity(
    tableName = "favorites",
    primaryKeys = ["mediaType", "mediaId"],
    indices = [Index("addedAt")],
)
data class FavoriteEntity(
    val mediaType: MediaType,
    val mediaId: Long,
    val addedAt: Long,
)
package com.example.joyit.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.joyit.data.local.database.dao.FavoriteDao
import com.example.joyit.data.local.database.dao.HistoryDao
import com.example.joyit.data.local.database.dao.PlaybackPositionDao
import com.example.joyit.data.local.database.dao.PlaylistDao
import com.example.joyit.data.local.database.entity.FavoriteEntity
import com.example.joyit.data.local.database.entity.MediaHistoryEntity
import com.example.joyit.data.local.database.entity.PlaybackPositionEntity
import com.example.joyit.data.local.database.entity.PlaylistEntity
import com.example.joyit.data.local.database.entity.PlaylistItemEntity

@Database(
    entities = [
        MediaHistoryEntity::class,
        PlaybackPositionEntity::class,
        FavoriteEntity::class,
        PlaylistEntity::class,
        PlaylistItemEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class JoyDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao
    abstract fun playbackPositionDao(): PlaybackPositionDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun playlistDao(): PlaylistDao

    // Future schema changes: bump `version` and add a Migration in DatabaseModule.
    // We deliberately do NOT use fallbackToDestructiveMigration, so user data is never wiped silently.
}
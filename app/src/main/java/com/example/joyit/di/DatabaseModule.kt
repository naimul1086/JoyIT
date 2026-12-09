package com.example.joyit.di

import android.content.Context
import androidx.room.Room
import com.example.joyit.data.local.database.JoyDatabase
import com.example.joyit.data.local.database.MIGRATION_1_2
import com.example.joyit.data.local.database.dao.FavoriteDao
import com.example.joyit.data.local.database.dao.HistoryDao
import com.example.joyit.data.local.database.dao.PlaybackPositionDao
import com.example.joyit.data.local.database.dao.PlaylistDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): JoyDatabase =
        Room.databaseBuilder(context, JoyDatabase::class.java, "joyit.db").addMigrations(MIGRATION_1_2).build()

    @Provides fun provideHistoryDao(db: JoyDatabase): HistoryDao = db.historyDao()
    @Provides fun providePlaybackPositionDao(db: JoyDatabase): PlaybackPositionDao = db.playbackPositionDao()
    @Provides fun provideFavoriteDao(db: JoyDatabase): FavoriteDao = db.favoriteDao()
    @Provides fun providePlaylistDao(db: JoyDatabase): PlaylistDao = db.playlistDao()
}
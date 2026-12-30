package com.example.joyit.data.repository

import android.content.Context
import com.example.joyit.core.permission.MediaAccessTracker
import com.example.joyit.data.local.TrackMetadataStore
import com.example.joyit.data.mediastore.MediaStoreDataSource
import com.example.joyit.domain.model.AudioItem
import com.example.joyit.domain.model.VideoItem
import com.example.joyit.domain.repository.MediaRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class MediaRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dataSource: MediaStoreDataSource,
    private val accessTracker: MediaAccessTracker,
) : MediaRepository {

    override fun observeVideos(): Flow<List<VideoItem>> =
        accessTracker.state
            .map { it.canReadVideo }
            .distinctUntilChanged()
            .flatMapLatest { allowed ->
                if (allowed) dataSource.observeVideos() else flowOf(emptyList())
            }

    override fun observeAudio(): Flow<List<AudioItem>> =
        accessTracker.state
            .map { it.canReadAudio }
            .distinctUntilChanged()
            .flatMapLatest { allowed ->
                if (!allowed) {
                    flowOf(emptyList())
                } else {
                    combine(
                        dataSource.observeAudio(),
                        TrackMetadataStore.revision,
                    ) { items, _ ->
                        items.map { TrackMetadataStore.applyTo(context, it) }
                    }
                }
            }
}
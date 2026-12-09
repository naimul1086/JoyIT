package com.example.joyit.feature.files

import android.content.Intent
import androidx.lifecycle.ViewModel
import com.example.joyit.data.files.MediaFileManager
import com.example.joyit.data.files.OpResult
import com.example.joyit.domain.model.DetailRow
import com.example.joyit.domain.model.MediaFolderOption
import com.example.joyit.domain.model.MediaRef
import com.example.joyit.domain.model.MediaTarget
import com.example.joyit.domain.model.MediaType
import com.example.joyit.domain.model.toTarget
import com.example.joyit.domain.repository.MediaRepository
import com.example.joyit.domain.repository.UserDataRepository
import com.example.joyit.service.convert.AudioConverter
import com.example.joyit.service.convert.AudioExportOptions
import com.example.joyit.service.playback.AudioPlayer
import com.example.joyit.service.playback.AudioVibeManager
import com.example.joyit.service.playback.AudioVibeState
import com.example.joyit.service.playback.MediaIds
import com.example.joyit.service.playback.PlaybackObserver
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import javax.inject.Inject

@HiltViewModel
class MediaActionsViewModel @Inject constructor(
    private val files: MediaFileManager,
    private val userData: UserDataRepository,
    private val repository: MediaRepository,
    private val audioPlayer: AudioPlayer,
    private val converter: AudioConverter,
    private val vibeManager: AudioVibeManager,
    private val playbackObserver: PlaybackObserver,
) : ViewModel() {

    val trashSupported: Boolean get() = files.trashSupported
    val currentVibeState: StateFlow<AudioVibeState> get() = vibeManager.state

    private var pendingDeletedTargets: List<MediaTarget> = emptyList()

    fun isFavorite(target: MediaTarget): Flow<Boolean> =
        userData.observeIsFavorite(MediaRef(target.type, target.id))

    suspend fun toggleFavorite(target: MediaTarget): Boolean {
        val ref = MediaRef(target.type, target.id)
        val now = !userData.observeIsFavorite(ref).first()
        userData.setFavorite(ref, now)
        return now
    }

    suspend fun toggleFavorites(targets: List<MediaTarget>): Boolean {
        val refs = targets.map { MediaRef(it.type, it.id) }
        val allFavorite = refs.all { userData.observeIsFavorite(it).first() }
        val makeFavorite = !allFavorite
        refs.forEach { userData.setFavorite(it, makeFavorite) }
        return makeFavorite
    }

    suspend fun targetFor(mediaId: String?): MediaTarget? {
        if (mediaId == null) return null
        val videoId = MediaIds.videoIdOrNull(mediaId)
        return if (videoId != null) {
            repository.observeVideos().first().firstOrNull { it.id == videoId }?.toTarget()
        } else {
            repository.observeAudio().first().firstOrNull { MediaIds.audio(it.id) == mediaId }?.toTarget()
        }
    }

    fun shareIntent(targets: List<MediaTarget>): Intent = files.shareIntent(targets)

    suspend fun details(target: MediaTarget): List<DetailRow> = files.details(target)

    suspend fun baseName(target: MediaTarget): String = files.baseName(target)

    suspend fun rename(target: MediaTarget, name: String): OpResult = files.rename(target, name)

    suspend fun trash(targets: List<MediaTarget>): OpResult {
        pendingDeletedTargets = targets
        val result = files.moveToTrash(targets)
        if (result is OpResult.Done) {
            playbackObserver.onTargetsDeleted(targets)
            pendingDeletedTargets = emptyList()
        } else if (result is OpResult.Failed) {
            pendingDeletedTargets = emptyList()
        }
        return result
    }

    suspend fun restore(targets: List<MediaTarget>): OpResult = files.restore(targets)

    suspend fun deleteForever(targets: List<MediaTarget>): OpResult {
        pendingDeletedTargets = targets
        val result = files.deleteForever(targets)
        if (result is OpResult.Done) {
            playbackObserver.onTargetsDeleted(targets)
            pendingDeletedTargets = emptyList()
        } else if (result is OpResult.Failed) {
            pendingDeletedTargets = emptyList()
        }
        return result
    }

    fun notifyDeleteCompleted() {
        val targets = pendingDeletedTargets
        pendingDeletedTargets = emptyList()
        if (targets.isNotEmpty()) {
            playbackObserver.onTargetsDeleted(targets)
        }
    }

    fun clearPendingDeletedTargets() {
        pendingDeletedTargets = emptyList()
    }

    suspend fun listFolders(type: MediaType): List<MediaFolderOption> = files.listFolders(type)

    fun observeCustomFolders(type: MediaType): Flow<List<MediaFolderOption>> = files.observeCustomFolders(type)

    suspend fun createCustomFolder(type: MediaType, name: String): Result<MediaFolderOption> =
        files.createCustomFolder(type, name)

    suspend fun renameCustomFolder(
        type: MediaType,
        relativePath: String,
        newName: String,
    ): Result<MediaFolderOption> = files.renameCustomFolder(type, relativePath, newName)

    suspend fun deleteCustomFolder(type: MediaType, relativePath: String): Boolean =
        files.deleteCustomFolder(type, relativePath)

    suspend fun cleanupCustomFolder(type: MediaType, name: String) {
        files.cleanupCustomFolderByName(type, name)
    }

    fun notifyLibraryChanged() {
        files.notifyLibraryChanged()
    }

    suspend fun renameVideoFolder(bucketId: Long, oldName: String, newName: String): OpResult {
        val allVideos = repository.observeVideos().first()
        val targets = allVideos
            .filter { it.bucketId == bucketId }
            .ifEmpty { allVideos.filter { it.bucketName.equals(oldName, ignoreCase = true) } }
            .map { it.toTarget() }
        return files.renameVideoFolder(targets, oldName, newName)
    }

    suspend fun deleteVideoFolder(bucketId: Long, folderName: String): OpResult {
        val allVideos = repository.observeVideos().first()
        val targets = allVideos
            .filter { it.bucketId == bucketId }
            .ifEmpty { allVideos.filter { it.bucketName.equals(folderName, ignoreCase = true) } }
            .map { it.toTarget() }
        if (targets.isEmpty()) {
            val isCustom = files.observeCustomFolders(MediaType.VIDEO).first()
                .any { it.name.equals(folderName, ignoreCase = true) }
            files.cleanupCustomFolderByName(MediaType.VIDEO, folderName)
            return if (isCustom) OpResult.Done else OpResult.Failed("No videos found in this album.")
        }
        pendingDeletedTargets = targets
        val result = files.moveToTrash(targets)
        if (result is OpResult.Done) {
            playbackObserver.onTargetsDeleted(targets)
            pendingDeletedTargets = emptyList()
        } else if (result is OpResult.Failed) {
            pendingDeletedTargets = emptyList()
        }
        return result
    }

    suspend fun renameAudioAlbum(albumId: Long, oldName: String, newName: String): OpResult {
        val allAudio = repository.observeAudio().first()
        val targets = allAudio
            .filter { it.albumId == albumId }
            .ifEmpty { allAudio.filter { it.album.equals(oldName, ignoreCase = true) } }
            .map { it.toTarget() }
        return files.renameAudioAlbum(targets, oldName, newName)
    }

    suspend fun deleteAudioAlbum(albumId: Long, albumName: String): OpResult {
        val allAudio = repository.observeAudio().first()
        val targets = allAudio
            .filter { it.albumId == albumId }
            .ifEmpty { allAudio.filter { it.album.equals(albumName, ignoreCase = true) } }
            .map { it.toTarget() }
        if (targets.isEmpty()) {
            val isCustom = files.observeCustomFolders(MediaType.AUDIO).first()
                .any { it.name.equals(albumName, ignoreCase = true) }
            files.cleanupCustomFolderByName(MediaType.AUDIO, albumName)
            return if (isCustom) OpResult.Done else OpResult.Failed("No songs found in this album.")
        }
        pendingDeletedTargets = targets
        val result = files.moveToTrash(targets)
        if (result is OpResult.Done) {
            playbackObserver.onTargetsDeleted(targets)
            pendingDeletedTargets = emptyList()
        } else if (result is OpResult.Failed) {
            pendingDeletedTargets = emptyList()
        }
        return result
    }

    suspend fun copyOrMove(
        targets: List<MediaTarget>,
        destRelativePath: String,
        move: Boolean,
    ): OpResult = if (move) {
        files.moveToFolder(targets, destRelativePath)
    } else {
        files.copyToFolder(targets, destRelativePath)
    }

    fun convertToAudio(
        target: MediaTarget,
        options: AudioExportOptions = AudioExportOptions(),
    ): Boolean = converter.convert(target, options)

    fun convertWithVibe(
        target: MediaTarget,
        vibe: AudioVibeState,
        options: AudioExportOptions = AudioExportOptions(),
    ): Boolean = converter.convertWithVibe(target, vibe, options)

    suspend fun isConverted(target: MediaTarget): Boolean = converter.isConverted(target)

    suspend fun playAudio(target: MediaTarget) {
        val songs = repository.observeAudio().first()
        val index = songs.indexOfFirst { it.id == target.id }
        if (index >= 0) audioPlayer.play(songs, index)
    }
}
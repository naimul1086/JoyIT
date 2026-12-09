package com.example.joyit.core.navigation

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.example.joyit.domain.model.MediaType
import com.example.joyit.domain.repository.MediaRepository
import com.example.joyit.service.playback.AudioPlayer
import com.example.joyit.service.playback.ExternalVideoPayload
import com.example.joyit.service.playback.MediaIds
import com.example.joyit.service.playback.PlaybackConnection
import com.example.joyit.service.playback.PlayerNavigator
import com.example.joyit.service.playback.VideoQueue
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject

sealed interface ExternalOpenDestination {
    data class Video(val videoId: Long) : ExternalOpenDestination
    data object Audio : ExternalOpenDestination
    data class Failed(val message: String) : ExternalOpenDestination
}

@HiltViewModel
class JoyAppViewModel @Inject constructor(
    navigator: PlayerNavigator,
    @ApplicationContext private val context: Context,
    private val repository: MediaRepository,
    private val audioPlayer: AudioPlayer,
    private val videoQueue: VideoQueue,
    private val playbackConnection: PlaybackConnection,
) : ViewModel() {

    val openPlayerRequests: SharedFlow<Unit> = navigator.openRequests

    private val _externalDestinations = Channel<ExternalOpenDestination>(Channel.BUFFERED)
    val externalDestinations: Flow<ExternalOpenDestination> = _externalDestinations.receiveAsFlow()

    private var lastSubmittedId = -1L

    fun submitExternalRequest(request: ExternalMediaRequest) {
        if (request.id == lastSubmittedId) return
        lastSubmittedId = request.id
        viewModelScope.launch {
            val destination = openExternalUri(request.uri, request.mimeType)
            _externalDestinations.send(destination)
        }
    }

    private suspend fun openExternalUri(uriString: String, mimeType: String?): ExternalOpenDestination {
        val uri = uriString.toUri()
        val probe = withContext(Dispatchers.IO) { probeUri(uri, mimeType) }
            ?: return ExternalOpenDestination.Failed("Could not open this file.")

        return when (probe.type) {
            MediaType.VIDEO -> openExternalVideo(uri, probe)
            MediaType.AUDIO -> openExternalAudio(uri, probe)
        }
    }

    private suspend fun openExternalVideo(uri: Uri, probe: UriProbe): ExternalOpenDestination {
        val videos = repository.observeVideos().first()
        val matched = videos.firstOrNull { video ->
            (probe.mediaStoreId != null && video.id == probe.mediaStoreId) ||
                    video.uri == uri.toString() ||
                    (probe.displayName.isNotBlank() &&
                            video.displayName.equals(probe.displayName, ignoreCase = true) &&
                            (probe.sizeBytes <= 0L || video.sizeBytes == probe.sizeBytes))
        }
        if (matched != null) {
            return ExternalOpenDestination.Video(matched.id)
        }

        val cleanTitle = (probe.tagTitle ?: probe.displayName.substringBeforeLast('.', probe.displayName))
            .ifBlank { "Video" }
        videoQueue.setExternal(
            ExternalVideoPayload(
                uri = uri.toString(),
                title = cleanTitle,
                mimeType = probe.mimeType,
            ),
        )
        return ExternalOpenDestination.Video(-1L)
    }

    private suspend fun openExternalAudio(uri: Uri, probe: UriProbe): ExternalOpenDestination {
        val songs = repository.observeAudio().first()
        val cleanBase = probe.displayName.substringBeforeLast('.', "")
        val matchedIndex = songs.indexOfFirst { song ->
            (probe.mediaStoreId != null && song.id == probe.mediaStoreId) ||
                    song.uri == uri.toString() ||
                    (probe.sizeBytes > 0L && song.sizeBytes == probe.sizeBytes &&
                            ((cleanBase.isNotBlank() && song.title.equals(cleanBase, ignoreCase = true)) ||
                                    (probe.tagTitle != null && song.title.equals(probe.tagTitle, ignoreCase = true))))
        }
        if (matchedIndex >= 0) {
            audioPlayer.play(songs, matchedIndex)
            return ExternalOpenDestination.Audio
        }

        playbackConnection.connect()
        val controller = playbackConnection.controller.filterNotNull().first()
        val title = (probe.tagTitle ?: cleanBase.ifBlank { probe.displayName }).ifBlank { "Audio track" }
        val builder = MediaItem.Builder()
            .setMediaId(MediaIds.externalAudio(uri.toString()))
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(probe.artist.ifBlank { "External audio" })
                    .setAlbumTitle(probe.album.ifBlank { null })
                    .setArtworkUri(uri)
                    .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                    .setIsPlayable(true)
                    .build(),
            )
        if (probe.mimeType.isNotBlank() && probe.mimeType != "*/*" && probe.mimeType != "application/octet-stream") {
            builder.setMimeType(probe.mimeType)
        }
        controller.setMediaItems(listOf(builder.build()), 0, 0L)
        controller.prepare()
        controller.play()
        return ExternalOpenDestination.Audio
    }

    private data class UriProbe(
        val type: MediaType,
        val mediaStoreId: Long?,
        val displayName: String,
        val sizeBytes: Long,
        val mimeType: String,
        val tagTitle: String?,
        val artist: String,
        val album: String,
    )

    private fun probeUri(uri: Uri, hintMime: String?): UriProbe? {
        val resolver = context.contentResolver
        var displayName = ""
        var sizeBytes = 0L

        runCatching {
            resolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { c ->
                if (c.moveToFirst()) {
                    val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !c.isNull(nameIdx)) displayName = c.getString(nameIdx).orEmpty()
                    if (sizeIdx >= 0 && !c.isNull(sizeIdx)) sizeBytes = c.getLong(sizeIdx)
                }
            }
        }
        if (displayName.isBlank()) {
            displayName = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':').orEmpty()
        }

        val ext = displayName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val extMime = if (ext.isNotBlank()) {
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
        } else {
            null
        }

        var resolvedMime = hintMime
            ?.takeIf { it.isNotBlank() && it != "*/*" && it != "application/octet-stream" }
            ?: runCatching { resolver.getType(uri) }.getOrNull()
                ?.takeIf { it.isNotBlank() && it != "*/*" && it != "application/octet-stream" }
            ?: extMime.orEmpty()

        var mediaStoreId: Long? = null
        var docMediaHint: MediaType? = null
        if (uri.authority == MediaStore.AUTHORITY) {
            mediaStoreId = runCatching { ContentUris.parseId(uri) }.getOrNull()
            val path = uri.path.orEmpty().lowercase(Locale.ROOT)
            if (path.contains("/video/")) docMediaHint = MediaType.VIDEO
            else if (path.contains("/audio/")) docMediaHint = MediaType.AUDIO
        } else if (DocumentsContract.isDocumentUri(context, uri)) {
            val docId = runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull().orEmpty()
            when {
                docId.startsWith("video:") -> {
                    docMediaHint = MediaType.VIDEO
                    mediaStoreId = docId.removePrefix("video:").toLongOrNull()
                }
                docId.startsWith("audio:") -> {
                    docMediaHint = MediaType.AUDIO
                    mediaStoreId = docId.removePrefix("audio:").toLongOrNull()
                }
            }
        }

        var tagTitle: String? = null
        var artist = ""
        var album = ""
        var retrieverHasVideo: Boolean? = null
        var retrieverHasAudio: Boolean? = null
        var retrieverMime = ""

        val retriever = MediaMetadataRetriever()
        runCatching {
            if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                retriever.setDataSource(uri.path)
            } else {
                retriever.setDataSource(context, uri)
            }
            tagTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
            artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST).orEmpty()
            album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM).orEmpty()
            retrieverMime = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE).orEmpty()
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO)?.let {
                retrieverHasVideo = it.equals("yes", ignoreCase = true) || it == "1"
            }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)?.let {
                retrieverHasAudio = it.equals("yes", ignoreCase = true) || it == "1"
            }
        }
        runCatching { retriever.release() }

        if (resolvedMime.isBlank() && retrieverMime.isNotBlank()) {
            resolvedMime = retrieverMime
        }

        val lowerMime = resolvedMime.lowercase(Locale.ROOT)
        val mediaType = when {
            lowerMime.startsWith("audio/") || lowerMime == "application/ogg" || lowerMime == "application/x-ogg" ->
                MediaType.AUDIO
            lowerMime.startsWith("video/") ->
                MediaType.VIDEO
            docMediaHint != null ->
                docMediaHint
            ext in AUDIO_EXTENSIONS ->
                MediaType.AUDIO
            ext in VIDEO_EXTENSIONS ->
                MediaType.VIDEO
            retrieverHasVideo == true ->
                MediaType.VIDEO
            retrieverHasAudio == true ->
                MediaType.AUDIO
            else ->
                return null
        }

        return UriProbe(
            type = mediaType,
            mediaStoreId = mediaStoreId,
            displayName = displayName,
            sizeBytes = sizeBytes,
            mimeType = resolvedMime,
            tagTitle = tagTitle,
            artist = artist,
            album = album,
        )
    }

    private companion object {
        val AUDIO_EXTENSIONS = setOf(
            "mp3", "m4a", "aac", "flac", "wav", "ogg", "opus", "wma", "amr", "alac", "mid", "3ga",
        )
        val VIDEO_EXTENSIONS = setOf(
            "mp4", "mkv", "webm", "avi", "mov", "m4v", "3gp", "ts", "flv", "wmv",
        )
    }
}
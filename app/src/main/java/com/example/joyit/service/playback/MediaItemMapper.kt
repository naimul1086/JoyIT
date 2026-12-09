package com.example.joyit.service.playback

import android.content.ContentUris
import android.net.Uri
import android.provider.MediaStore
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.example.joyit.domain.model.AudioItem
import com.example.joyit.domain.model.VideoItem

/** MediaStore ids of videos and songs can collide, so every media id carries its type. */
object MediaIds {
    private const val VIDEO_PREFIX = "video:"
    private const val AUDIO_PREFIX = "audio:"
    private const val EXTERNAL_VIDEO_PREFIX = "ext_video:"
    private const val EXTERNAL_AUDIO_PREFIX = "ext_audio:"

    fun video(id: Long): String = "$VIDEO_PREFIX$id"

    fun audio(id: Long): String = "$AUDIO_PREFIX$id"

    fun externalVideo(uri: String): String = "$EXTERNAL_VIDEO_PREFIX$uri"

    fun externalAudio(uri: String): String = "$EXTERNAL_AUDIO_PREFIX$uri"

    fun videoIdOrNull(mediaId: String?): Long? =
        mediaId
            ?.takeIf { it.startsWith(VIDEO_PREFIX) }
            ?.removePrefix(VIDEO_PREFIX)
            ?.toLongOrNull()

    fun audioIdOrNull(mediaId: String?): Long? =
        mediaId
            ?.takeIf { it.startsWith(AUDIO_PREFIX) }
            ?.removePrefix(AUDIO_PREFIX)
            ?.toLongOrNull()

    fun isExternalVideo(mediaId: String?): Boolean =
        mediaId != null && mediaId.startsWith(EXTERNAL_VIDEO_PREFIX)

    fun isVideo(mediaId: String?): Boolean =
        mediaId != null && (mediaId.startsWith(VIDEO_PREFIX) || mediaId.startsWith(EXTERNAL_VIDEO_PREFIX))

    /** The MediaStore address of a queued item, rebuilt from its id. */
    fun contentUriOrNull(mediaId: String?): Uri? {
        videoIdOrNull(mediaId)?.let {
            return ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, it)
        }
        audioIdOrNull(mediaId)?.let {
            return ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, it)
        }
        return null
    }
}

fun VideoItem.toMediaItem(): MediaItem =
    MediaItem.Builder()
        .setMediaId(MediaIds.video(id))
        .setUri(uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setDisplayTitle(title)
                .setArtist(bucketName.ifBlank { "JoyIT Audio" })
                .setAlbumTitle("JoyIT")
                .setArtworkUri(Uri.parse(uri))
                .setMediaType(MediaMetadata.MEDIA_TYPE_VIDEO)
                .setIsPlayable(true)
                .setIsBrowsable(false)
                .build(),
        )
        .build()

fun AudioItem.toMediaItem(): MediaItem =
    MediaItem.Builder()
        .setMediaId(MediaIds.audio(id))
        .setUri(uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setDisplayTitle(title)
                .setArtist(artist.ifBlank { "Unknown artist" })
                .setAlbumTitle(
                    album.takeIf { it.isNotBlank() && it != "Unknown album" }
                        ?: folderName.ifBlank { "JoyIT" },
                )
                .setArtworkUri(Uri.parse(uri))
                .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                .setIsPlayable(true)
                .setIsBrowsable(false)
                .build(),
        )
        .build()
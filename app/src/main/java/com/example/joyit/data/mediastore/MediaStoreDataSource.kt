package com.example.joyit.data.mediastore

import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import com.example.joyit.domain.model.AudioItem
import com.example.joyit.domain.model.VideoItem
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaStoreDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    fun observeVideos(): Flow<List<VideoItem>> =
        contentChanges(VIDEO_COLLECTION)
            .map { queryVideos() }
            .flowOn(Dispatchers.IO)

    fun observeAudio(): Flow<List<AudioItem>> =
        contentChanges(AUDIO_COLLECTION)
            .map { queryAudio() }
            .flowOn(Dispatchers.IO)

    /** Emits once immediately, then every time MediaStore reports a change under [uri]. */
    private fun contentChanges(uri: Uri): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        context.contentResolver.registerContentObserver(uri, true, observer)
        trySend(Unit)
        awaitClose { context.contentResolver.unregisterContentObserver(observer) }
    }.conflate()

    @Suppress("DEPRECATION")
    private fun queryVideos(): List<VideoItem> {
        val hasQ = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        val projection = buildList {
            add(MediaStore.Video.Media._ID)
            add(MediaStore.Video.Media.DISPLAY_NAME)
            add(MediaStore.Video.Media.TITLE)
            add(MediaStore.Video.Media.DURATION)
            add(MediaStore.Video.Media.SIZE)
            add(MediaStore.Video.Media.DATE_ADDED)
            add(MediaStore.Video.Media.BUCKET_ID)
            add(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            add(MediaStore.Video.Media.WIDTH)
            add(MediaStore.Video.Media.HEIGHT)
            add(MediaStore.Video.Media.MIME_TYPE)
            add(MediaStore.Video.Media.DATA)
            if (hasQ) add(MediaStore.Video.Media.RELATIVE_PATH)
        }.toTypedArray()

        val result = ArrayList<VideoItem>()
        context.contentResolver.query(
            VIDEO_COLLECTION,
            projection,
            null,
            null,
            "${MediaStore.Video.Media.DATE_ADDED} DESC",
        )?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val durationCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val sizeCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            val dateCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
            val bucketIdCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_ID)
            val bucketNameCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            val widthCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
            val heightCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
            val mimeCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
            val dataCol = c.getColumnIndex(MediaStore.Video.Media.DATA)
            val relCol = if (hasQ) c.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH) else -1

            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                val displayName = c.getString(nameCol).orEmpty()
                val filePath = if (dataCol >= 0) c.getString(dataCol).orEmpty() else ""
                val rawRel = if (relCol >= 0) c.getString(relCol).orEmpty() else ""
                val relPath = normalizeRelPath(rawRel, filePath)
                result += VideoItem(
                    id = id,
                    uri = ContentUris.withAppendedId(VIDEO_COLLECTION, id).toString(),
                    // The file name decides what the list shows, so a rename always appears.
                    title = displayName.substringBeforeLast('.', displayName).ifBlank { displayName },
                    displayName = displayName,
                    durationMs = c.getLong(durationCol),
                    sizeBytes = c.getLong(sizeCol),
                    dateAddedSec = c.getLong(dateCol),
                    bucketId = c.getLong(bucketIdCol),
                    bucketName = c.getString(bucketNameCol)?.takeIf { it.isNotBlank() } ?: "Unknown",
                    width = c.getInt(widthCol),
                    height = c.getInt(heightCol),
                    mimeType = c.getString(mimeCol).orEmpty(),
                    relativePath = relPath,
                    filePath = filePath,
                )
            }
        }
        return result
    }

    @Suppress("DEPRECATION")
    private fun queryAudio(): List<AudioItem> {
        val hasQ = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.TRACK)
            add(MediaStore.Audio.Media.DATA)
            if (hasQ) {
                add(MediaStore.Audio.Media.BUCKET_ID)
                add(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            }
        }.toTypedArray()

        // Skip system ringtones, notification sounds and alarms, but always keep
        // JoyIT-created clips & ringtones visible immediately in the library.
        val selection = if (hasQ) {
            "(${MediaStore.Audio.Media.DURATION} >= 1000 OR ${MediaStore.Audio.Media.RELATIVE_PATH} LIKE '%JoyIT/%') AND " +
                    "(${MediaStore.Audio.Media.IS_RINGTONE} = 0 OR ${MediaStore.Audio.Media.RELATIVE_PATH} LIKE '%JoyIT/Ringtones%') AND " +
                    "${MediaStore.Audio.Media.IS_NOTIFICATION} = 0 AND " +
                    "${MediaStore.Audio.Media.IS_ALARM} = 0"
        } else {
            "${MediaStore.Audio.Media.DURATION} >= 1000 AND " +
                    "${MediaStore.Audio.Media.IS_RINGTONE} = 0 AND " +
                    "${MediaStore.Audio.Media.IS_NOTIFICATION} = 0 AND " +
                    "${MediaStore.Audio.Media.IS_ALARM} = 0"
        }

        val sortColumn = if (FILE_NAME_AS_TITLE) MediaStore.Audio.Media.DISPLAY_NAME else MediaStore.Audio.Media.TITLE

        val result = ArrayList<AudioItem>()
        context.contentResolver.query(
            AUDIO_COLLECTION,
            projection,
            selection,
            null,
            "$sortColumn COLLATE NOCASE ASC",
        )?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val nameCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durationCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val sizeCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val dateCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val mimeCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val trackCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val dataCol = c.getColumnIndex(MediaStore.Audio.Media.DATA)
            val bucketIdCol = if (hasQ) c.getColumnIndex(MediaStore.Audio.Media.BUCKET_ID) else -1
            val bucketNameCol = if (hasQ) c.getColumnIndex(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME) else -1
            val relCol = if (hasQ) c.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH) else -1

            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                val albumId = c.getLong(albumIdCol)
                val fileTitle = c.getString(nameCol).orEmpty().substringBeforeLast('.', "")
                val tagTitle = c.getString(titleCol).orEmpty()

                val filePath = if (dataCol >= 0) c.getString(dataCol).orEmpty() else ""
                val rawRel = if (relCol >= 0) c.getString(relCol).orEmpty() else ""
                val relPath = normalizeRelPath(rawRel, filePath)
                val parentDir = filePath.takeIf { it.isNotBlank() }?.let { File(it).parent }.orEmpty()

                val rawBucketId = if (bucketIdCol >= 0) c.getLong(bucketIdCol) else 0L
                val rawBucketName = if (bucketNameCol >= 0) c.getString(bucketNameCol).orEmpty() else ""

                val folderName = rawBucketName.takeIf { it.isNotBlank() }
                    ?: File(parentDir).name.takeIf { it.isNotBlank() }
                    ?: relPath.trimEnd('/').substringAfterLast('/', "").ifBlank { "Music" }

                val folderId = when {
                    rawBucketId != 0L -> rawBucketId
                    parentDir.isNotBlank() -> parentDir.lowercase().hashCode().toLong()
                    relPath.isNotBlank() -> relPath.lowercase().hashCode().toLong()
                    else -> folderName.lowercase().hashCode().toLong()
                }

                result += AudioItem(
                    id = id,
                    uri = ContentUris.withAppendedId(AUDIO_COLLECTION, id).toString(),
                    title = if (FILE_NAME_AS_TITLE && fileTitle.isNotBlank()) fileTitle else tagTitle,
                    artist = c.getString(artistCol).cleanUnknown("Unknown artist"),
                    album = c.getString(albumCol).cleanUnknown("Unknown album"),
                    albumId = albumId,
                    albumArtUri = ContentUris.withAppendedId(ALBUM_ART_BASE, albumId).toString(),
                    track = c.getInt(trackCol) % 1000,
                    durationMs = c.getLong(durationCol),
                    sizeBytes = c.getLong(sizeCol),
                    dateAddedSec = c.getLong(dateCol),
                    mimeType = c.getString(mimeCol).orEmpty(),
                    folderId = folderId,
                    folderName = folderName,
                    relativePath = relPath,
                    filePath = filePath,
                )
            }
        }
        return result
    }

    private fun normalizeRelPath(rawRel: String, filePath: String): String {
        val clean = rawRel.trim().replace('\\', '/')
        if (clean.isNotBlank()) return if (clean.endsWith("/")) clean else "$clean/"
        val parent = File(filePath).parent ?: return ""
        val marker = "/storage/emulated/0/"
        val idx = parent.indexOf(marker, ignoreCase = true)
        if (idx >= 0) {
            val sub = parent.substring(idx + marker.length).trim('/')
            return if (sub.isBlank()) "" else "$sub/"
        }
        return ""
    }

    private fun String?.cleanUnknown(fallback: String): String =
        if (this.isNullOrBlank() || this == MediaStore.UNKNOWN_STRING) fallback else this

    private companion object {
        val VIDEO_COLLECTION: Uri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        val AUDIO_COLLECTION: Uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val ALBUM_ART_BASE: Uri = Uri.parse("content://media/external/audio/albumart")
        /** true: songs are named by their file name, so a rename shows up. false: the name from the song's tags. */
        const val FILE_NAME_AS_TITLE = true
    }
}
package com.example.joyit.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import coil.imageLoader
import com.example.joyit.core.image.AudioArtworkLoader
import com.example.joyit.core.image.CONVERTED_COVER_DIR
import com.example.joyit.domain.model.AudioItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

data class TrackTagOverride(
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
) {
    val isEmpty: Boolean get() = title.isNullOrBlank() && artist.isNullOrBlank() && album.isNullOrBlank()
}

/**
 * Stores offline custom song metadata (title, artist, album) in SharedPreferences
 * and custom cover art directly inside filesDir/covers/<id>.jpg so AudioArtworkLoader,
 * Now Playing, Mini Players, Story Cards, Wrapped Stats, and Widgets all pick it up automatically.
 */
object TrackMetadataStore {
    private const val PREFS_NAME = "joyit_track_overrides"
    private val _revision = MutableStateFlow(0)
    val revision: StateFlow<Int> = _revision.asStateFlow()

    fun getOverride(context: Context, audioId: Long): TrackTagOverride? {
        if (audioId <= 0L) return null
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val t = prefs.getString("t_$audioId", null)
        val a = prefs.getString("a_$audioId", null)
        val al = prefs.getString("al_$audioId", null)
        val override = TrackTagOverride(title = t, artist = a, album = al)
        return if (override.isEmpty) null else override
    }

    fun saveTags(
        context: Context,
        audioId: Long,
        title: String,
        artist: String,
        album: String,
    ) {
        if (audioId <= 0L) return
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        val cleanT = title.trim()
        val cleanA = artist.trim()
        val cleanAl = album.trim()
        if (cleanT.isNotEmpty()) editor.putString("t_$audioId", cleanT) else editor.remove("t_$audioId")
        if (cleanA.isNotEmpty()) editor.putString("a_$audioId", cleanA) else editor.remove("a_$audioId")
        if (cleanAl.isNotEmpty()) editor.putString("al_$audioId", cleanAl) else editor.remove("al_$audioId")
        editor.apply()
        _revision.value = _revision.value + 1
    }

    fun clearAllOverrides(context: Context, audioId: Long) {
        if (audioId <= 0L) return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .remove("t_$audioId")
            .remove("a_$audioId")
            .remove("al_$audioId")
            .apply()
        runCatching { coverFile(context, audioId).delete() }
        AudioArtworkLoader.clearMisses()
        runCatching { context.imageLoader.memoryCache?.clear() }
        _revision.value = _revision.value + 1
    }

    fun coverFile(context: Context, audioId: Long): File =
        File(File(context.filesDir, CONVERTED_COVER_DIR).apply { mkdirs() }, "$audioId.jpg")

    suspend fun saveCustomCover(
        context: Context,
        audioId: Long,
        imageUri: Uri,
    ): Boolean = withContext(Dispatchers.IO) {
        if (audioId <= 0L) return@withContext false
        runCatching {
            val raw = context.contentResolver.openInputStream(imageUri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return@withContext false
            val cropped = centerCropMax(raw, 720)
            val file = coverFile(context, audioId)
            FileOutputStream(file).use { out ->
                cropped.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            if (cropped !== raw) cropped.recycle()
            raw.recycle()
            AudioArtworkLoader.clearMisses()
            context.imageLoader.memoryCache?.clear()
            _revision.value = _revision.value + 1
            true
        }.getOrDefault(false)
    }

    /** Saves an already-decoded cover bitmap for [audioId] and refreshes artwork caches immediately. */
    fun saveCoverBitmap(
        context: Context,
        audioId: Long,
        raw: Bitmap,
    ): Boolean {
        if (audioId <= 0L) return false
        return runCatching {
            val cropped = centerCropMax(raw, 720)
            val file = coverFile(context, audioId)
            FileOutputStream(file).use { out ->
                cropped.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            if (cropped !== raw) cropped.recycle()
            AudioArtworkLoader.clearMisses()
            runCatching { context.imageLoader.memoryCache?.clear() }
            _revision.value = _revision.value + 1
            true
        }.getOrDefault(false)
    }

    /**
     * Copies custom cover art (and optionally edited artist/album tags) from [sourceAudioId]
     * to a newly created trimmed clip / ringtone [targetAudioId].
     */
    fun inheritFrom(
        context: Context,
        sourceAudioId: Long,
        targetAudioId: Long,
        copyTags: Boolean = true,
    ): Boolean {
        if (sourceAudioId <= 0L || targetAudioId <= 0L || sourceAudioId == targetAudioId) return false
        var changed = false
        val srcCover = coverFile(context, sourceAudioId)
        if (srcCover.exists() && srcCover.length() > 0L) {
            runCatching {
                srcCover.copyTo(coverFile(context, targetAudioId), overwrite = true)
                changed = true
            }
        }
        if (copyTags) {
            val srcOverride = getOverride(context, sourceAudioId)
            if (srcOverride != null) {
                val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                val cleanA = srcOverride.artist?.trim().orEmpty()
                val cleanAl = srcOverride.album?.trim().orEmpty()
                if (cleanA.isNotEmpty()) {
                    editor.putString("a_$targetAudioId", cleanA)
                    changed = true
                }
                if (cleanAl.isNotEmpty()) {
                    editor.putString("al_$targetAudioId", cleanAl)
                    changed = true
                }
                editor.apply()
            }
        }
        if (changed) {
            AudioArtworkLoader.clearMisses()
            runCatching { context.imageLoader.memoryCache?.clear() }
            _revision.value = _revision.value + 1
        }
        return changed
    }

    fun applyTo(context: Context, item: AudioItem): AudioItem {
        val ov = getOverride(context, item.id) ?: return item
        return item.copy(
            title = ov.title?.takeIf { it.isNotBlank() } ?: item.title,
            artist = ov.artist?.takeIf { it.isNotBlank() } ?: item.artist,
            album = ov.album?.takeIf { it.isNotBlank() } ?: item.album,
        )
    }

    private fun centerCropMax(src: Bitmap, maxSide: Int): Bitmap {
        val side = min(src.width, src.height).coerceAtLeast(1)
        val x = (src.width - side) / 2
        val y = (src.height - side) / 2
        val sq = Bitmap.createBitmap(src, x, y, side, side)
        return if (side > maxSide) {
            val scaled = Bitmap.createScaledBitmap(sq, maxSide, maxSide, true)
            if (scaled !== sq) sq.recycle()
            scaled
        } else {
            sq
        }
    }
}
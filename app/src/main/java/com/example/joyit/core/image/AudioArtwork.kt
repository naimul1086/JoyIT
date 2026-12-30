package com.example.joyit.core.image

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.MediaStore
import android.util.Log
import android.util.Size
import androidx.core.graphics.drawable.toDrawable
import androidx.core.net.toUri
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSourceBitmapLoader
import coil.ImageLoader
import coil.decode.DataSource
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.key.Keyer
import coil.request.Options
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.Callable
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

private const val TAG = "JoyArtwork"
private const val MISS_TTL_MS = 60_000L
private const val MAX_MISS_ENTRIES = 600

/** Folder (inside the app's files) that keeps the pictures of songs made by "Convert to audio". */
const val CONVERTED_COVER_DIR = "covers"

object AudioArtworkLoader {

    private val recentMisses = ConcurrentHashMap<String, Long>()

    internal fun isRecentMiss(key: String): Boolean {
        val ts = recentMisses[key] ?: return false
        if (SystemClock.elapsedRealtime() - ts < MISS_TTL_MS) return true
        recentMisses.remove(key)
        return false
    }

    internal fun recordMiss(key: String) {
        if (recentMisses.size >= MAX_MISS_ENTRIES) {
            recentMisses.clear()
        }
        recentMisses[key] = SystemClock.elapsedRealtime()
    }

    fun clearMisses() {
        recentMisses.clear()
    }

    private fun isValidBitmap(bitmap: Bitmap): Boolean = bitmap.width > 1 && bitmap.height > 1

    private fun cleanUri(raw: String?): Uri? = raw?.takeIf { it.isNotBlank() }?.toUri()

    private fun convertedCover(context: Context, uri: Uri): Bitmap? {
        val id = uri.lastPathSegment?.toLongOrNull() ?: return null
        val file = File(context.filesDir, "$CONVERTED_COVER_DIR/$id.jpg")
        return if (file.exists()) BitmapFactory.decodeFile(file.path) else null
    }

    /** Resolves albumart content URI via MediaStore ALBUM_ID when available. */
    private fun queryAlbumArtUri(context: Context, audioUri: Uri): Uri? {
        if (audioUri.scheme != "content" || audioUri.authority != MediaStore.AUTHORITY) return null
        if (!audioUri.toString().contains("/audio/")) return null
        return runCatching {
            context.contentResolver.query(
                audioUri,
                arrayOf(MediaStore.Audio.Media.ALBUM_ID),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val albumId = cursor.getLong(0)
                    if (albumId > 0L) {
                        ContentUris.withAppendedId(
                            Uri.parse("content://media/external/audio/albumart"),
                            albumId,
                        )
                    } else null
                } else null
            }
        }.getOrNull()
    }

    /** Artwork of one song or video frame (for Audio Mode), or null when none exists. Blocking: call from a background thread. */
    fun load(context: Context, audioUri: Uri, albumArtUri: Uri?, sizePx: Int): Bitmap? =
        loadSingle(context, audioUri, albumArtUri, sizePx, failedAlbumArts = null)

    /**
     * Tries the primary song first, then walks through optional fallback (audioUri, albumArtUri)
     * candidates until a valid cover bitmap is found. Blocking: call from a background thread.
     */
    fun loadFirst(
        context: Context,
        primaryUri: String,
        primaryAlbumArtUri: String?,
        fallbacks: List<Pair<String, String?>>,
        sizePx: Int,
    ): Bitmap? {
        val seenUris = HashSet<String>()
        val failedAlbumArts = HashSet<String>()

        if (primaryUri.isNotBlank()) {
            seenUris += primaryUri
            loadSingle(
                context = context,
                audioUri = primaryUri.toUri(),
                albumArtUri = cleanUri(primaryAlbumArtUri),
                sizePx = sizePx,
                failedAlbumArts = failedAlbumArts,
            )?.let { return it }
        }

        if (fallbacks.isEmpty()) return null

        // Fast pass: check local converted covers first so scrolling stays instant.
        for ((uriStr, _) in fallbacks) {
            if (uriStr.isBlank() || uriStr in seenUris) continue
            convertedCover(context, uriStr.toUri())?.takeIf(::isValidBitmap)?.let { return it }
        }

        for ((uriStr, artStr) in fallbacks) {
            if (uriStr.isBlank() || !seenUris.add(uriStr)) continue
            loadSingle(
                context = context,
                audioUri = uriStr.toUri(),
                albumArtUri = cleanUri(artStr),
                sizePx = sizePx,
                failedAlbumArts = failedAlbumArts,
            )?.let { return it }
        }

        return null
    }

    private fun loadSingle(
        context: Context,
        audioUri: Uri,
        albumArtUri: Uri?,
        sizePx: Int,
        failedAlbumArts: MutableSet<String>?,
    ): Bitmap? {
        if (audioUri == Uri.EMPTY) return null
        convertedCover(context, audioUri)?.takeIf(::isValidBitmap)?.let { return it }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            audioUri.scheme == "content" &&
            audioUri.authority == MediaStore.AUTHORITY
        ) {
            try {
                val thumb = context.contentResolver.loadThumbnail(audioUri, Size(sizePx, sizePx), null)
                if (isValidBitmap(thumb)) return thumb
            } catch (e: Exception) {
                Log.d(TAG, "No MediaStore thumbnail for $audioUri: ${e.message}")
            }
        }
        embeddedPicture(context, audioUri)?.takeIf(::isValidBitmap)?.let { return it }
        val resolvedAlbumArt = albumArtUri?.takeIf { it != Uri.EMPTY } ?: queryAlbumArtUri(context, audioUri)
        if (resolvedAlbumArt != null) {
            val artKey = resolvedAlbumArt.toString()
            if (failedAlbumArts == null || artKey !in failedAlbumArts) {
                fromStream(context, resolvedAlbumArt)?.takeIf(::isValidBitmap)?.let { return it }
                failedAlbumArts?.add(artKey)
            }
        }
        if (isVideoUri(context, audioUri)) {
            videoFrame(context, audioUri, sizePx)?.takeIf(::isValidBitmap)?.let { return it }
        }
        return null
    }

    fun isVideoUri(context: Context, uri: Uri): Boolean {
        val path = uri.toString().lowercase()
        if (path.contains("/video/")) return true
        val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
        if (mime != null && mime.startsWith("video/")) return true
        return path.endsWith(".mp4") ||
                path.endsWith(".mkv") ||
                path.endsWith(".webm") ||
                path.endsWith(".mov") ||
                path.endsWith(".avi") ||
                path.endsWith(".3gp") ||
                path.endsWith(".m4v")
    }

    private fun embeddedPicture(context: Context, uri: Uri): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            retriever.embeddedPicture?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
        } catch (e: Exception) {
            Log.w(TAG, "Could not read the embedded picture of $uri", e)
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun videoFrame(context: Context, uri: Uri, maxSizePx: Int): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val frame = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                retriever.getScaledFrameAtTime(
                    1_000_000L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    maxSizePx,
                    maxSizePx,
                )
            } else {
                retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            } ?: retriever.frameAtTime
            frame
        } catch (e: Exception) {
            Log.d(TAG, "Could not extract video frame of $uri: ${e.message}")
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun fromStream(context: Context, uri: Uri): Bitmap? =
        try {
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        } catch (e: Exception) {
            Log.d(TAG, "No album art at $uri: ${e.message}")
            null
        }
}

/** Coil request data for a song's artwork, with optional fallback song pairs for folder/album covers. */
data class AudioArtwork(
    val audioUri: String,
    val albumArtUri: String?,
    val fallbacks: List<Pair<String, String?>> = emptyList(),
    val revision: Int = 0,
)

class AudioArtworkKeyer : Keyer<AudioArtwork> {
    override fun key(data: AudioArtwork, options: Options): String = cacheKey(data)

    companion object {
        fun cacheKey(data: AudioArtwork): String {
            val base = if (data.fallbacks.isEmpty()) {
                "audio_art:${data.audioUri}"
            } else {
                "audio_art:${data.audioUri}|${data.fallbacks.size}|${data.fallbacks.hashCode()}"
            }
            return if (data.revision > 0) "$base|r${data.revision}" else base
        }
    }
}

class AudioArtworkFetcher(
    private val data: AudioArtwork,
    private val options: Options,
) : Fetcher {

    override suspend fun fetch(): FetchResult? {
        if (data.audioUri.isBlank() && data.fallbacks.isEmpty()) return null
        val key = AudioArtworkKeyer.cacheKey(data)
        if (AudioArtworkLoader.isRecentMiss(key)) return null

        val bitmap = withContext(Dispatchers.IO) {
            AudioArtworkLoader.loadFirst(
                context = options.context,
                primaryUri = data.audioUri,
                primaryAlbumArtUri = data.albumArtUri,
                fallbacks = data.fallbacks,
                sizePx = 512,
            )
        }
        if (bitmap == null) {
            AudioArtworkLoader.recordMiss(key)
            return null
        }
        return DrawableResult(
            drawable = bitmap.toDrawable(options.context.resources),
            isSampled = false,
            dataSource = DataSource.DISK,
        )
    }

    class Factory : Fetcher.Factory<AudioArtwork> {
        override fun create(data: AudioArtwork, options: Options, imageLoader: ImageLoader): Fetcher =
            AudioArtworkFetcher(data, options)
    }
}

/**
 * Notification & Lock-Screen artwork loader.
 * Falls back to a Coral Studio Vinyl cover when a song has no embedded cover art
 * so system media controls never display a blank empty card.
 */
@androidx.annotation.OptIn(UnstableApi::class)
class JoyBitmapLoader(private val context: Context) : BitmapLoader {
    private val fallback = DataSourceBitmapLoader(context)
    private val executor = MoreExecutors.listeningDecorator(Executors.newSingleThreadExecutor())

    private val defaultCover: Bitmap by lazy { createDefaultVinylCover(512) }

    override fun supportsMimeType(mimeType: String): Boolean = fallback.supportsMimeType(mimeType)

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> = fallback.decodeBitmap(data)

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> {
        val shouldUseJoyLoader = (uri.scheme == "content" && uri.authority == MediaStore.AUTHORITY) ||
                AudioArtworkLoader.isVideoUri(context, uri)
        if (shouldUseJoyLoader) {
            return executor.submit(
                Callable {
                    AudioArtworkLoader.load(context, uri, null, 512) ?: defaultCover
                },
            )
        }
        return fallback.loadBitmap(uri)
    }

    private fun createDefaultVinylCover(sizePx: Int): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = sizePx / 2f
        val cy = sizePx / 2f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
                intArrayOf(Color.parseColor("#2A2B30"), Color.parseColor("#1D1E22")),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), bgPaint)

        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, sizePx * 0.45f,
                intArrayOf(Color.parseColor("#44F35627"), Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(cx, cy, sizePx * 0.45f, glowPaint)

        val discPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#141519")
        }
        canvas.drawCircle(cx, cy, sizePx * 0.34f, discPaint)

        val groovePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.006f
            color = Color.parseColor("#28FFFFFF")
        }
        canvas.drawCircle(cx, cy, sizePx * 0.28f, groovePaint)
        canvas.drawCircle(cx, cy, sizePx * 0.22f, groovePaint)

        val coralRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.014f
            strokeCap = Paint.Cap.ROUND
            color = Color.parseColor("#FFF35627")
        }
        val arcR = sizePx * 0.36f
        canvas.drawArc(cx - arcR, cy - arcR, cx + arcR, cy + arcR, -45f, 90f, false, coralRingPaint)

        val hubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#212226")
        }
        canvas.drawCircle(cx, cy, sizePx * 0.13f, hubPaint)

        val playPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFF35627")
        }
        val r = sizePx * 0.07f
        val path = Path().apply {
            moveTo(cx + r * 0.95f, cy)
            lineTo(cx - r * 0.65f, cy - r * 0.85f)
            lineTo(cx - r * 0.65f, cy + r * 0.85f)
            close()
        }
        canvas.drawPath(path, playPaint)

        return bmp
    }
}
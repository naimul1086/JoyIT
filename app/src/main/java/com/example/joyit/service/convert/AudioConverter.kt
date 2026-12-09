@file:OptIn(UnstableApi::class)

package com.example.joyit.service.convert

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.res.AssetFileDescriptor
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Looper
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Log
import android.util.Size
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.example.joyit.core.image.AudioArtworkLoader
import com.example.joyit.core.image.CONVERTED_COVER_DIR
import com.example.joyit.data.files.MediaFileManager
import com.example.joyit.domain.model.MediaTarget
import com.example.joyit.domain.model.MediaType
import com.example.joyit.service.playback.AudioVibeState
import com.example.joyit.service.playback.LofiReverbAudioProcessor
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs

private const val TAG = "JoyConvert"
private const val MAX_CONVERT_SIZE_BYTES = 1L * 1024L * 1024L * 1024L // 1 GB

/** Where converted audio is saved. Android only allows audio inside Music, so the folder lives there. */
const val CONVERT_FOLDER = "Music/JoyIT/Audios"

sealed interface ConvertState {
    data object Idle : ConvertState

    data class Running(
        val title: String,
        val percent: Int,
        val modeLabel: String? = null,
        val extension: String = AudioExportFormat.MP3.extension,
    ) : ConvertState

    data class Done(
        val title: String,
        val folder: String,
        val modeLabel: String? = null,
        val extension: String = AudioExportFormat.MP3.extension,
    ) : ConvertState

    data class Failed(val title: String, val message: String) : ConvertState
}

/**
 * Exports video or audio into true MP3 (CBR 128/192/320 kbps with ID3v2.3 tags & cover art)
 * or M4A (AAC) inside Music/JoyIT/Audios.
 * Also supports baking real-time Slowed + Reverb, Lo-fi Chill, Deep Slowed, Sped Up, or Custom DSP modes!
 */
@Singleton
class AudioConverter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val files: MediaFileManager,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow<ConvertState>(ConvertState.Idle)
    val state: StateFlow<ConvertState> = _state.asStateFlow()

    private var transformer: Transformer? = null
    private var progressJob: Job? = null
    private var exportJob: Job? = null
    private var tempFile: File? = null
    private var fallbackTempFile: File? = null

    /** Plain video-to-audio extraction. */
    fun convert(
        target: MediaTarget,
        options: AudioExportOptions = AudioExportOptions(),
    ): Boolean {
        if (target.type != MediaType.VIDEO) return false
        return convertWithVibe(target, AudioVibeState(), options)
    }

    /**
     * Exports [target] (audio OR video) with [vibe] effects baked in using [options] (MP3 or M4A).
     * Saved filename becomes `<song>_JoyITLofi.mp3` (or `.m4a`).
     */
    fun convertWithVibe(
        target: MediaTarget,
        vibe: AudioVibeState,
        options: AudioExportOptions = AudioExportOptions(),
    ): Boolean {
        if (_state.value is ConvertState.Running) return false

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            _state.value = ConvertState.Failed(target.title, "Converting needs Android 10 or newer.")
            return true
        }

        val modeLabel = if (vibe.isActive) vibe.preset.title else null
        val ext = options.format.extension
        _state.value = ConvertState.Running(target.title, 0, modeLabel, ext)

        exportJob = scope.launch {
            val sizeBytes = withContext(Dispatchers.IO) {
                resolveFileSizeBytes(target.uri.toUri())
            }
            if (sizeBytes > MAX_CONVERT_SIZE_BYTES) {
                _state.value = ConvertState.Failed(
                    title = target.title,
                    message = "Files larger than 1 GB cannot be converted.",
                )
                return@launch
            }

            startKeepAliveService()

            val cleanBase = safeName(files.baseName(target))
            val outputBase = if (vibe.isActive) {
                safeName("${cleanBase}_${vibe.preset.fileTag}")
            } else {
                cleanBase
            }
            val displayTitle = if (vibe.isActive) {
                "$cleanBase (${vibe.preset.title})"
            } else {
                cleanBase
            }
            _state.value = ConvertState.Running(outputBase, 0, modeLabel, ext)

            when (options.format) {
                AudioExportFormat.MP3 -> runMp3Export(
                    target = target,
                    vibe = vibe,
                    options = options,
                    outputBase = outputBase,
                    displayTitle = displayTitle,
                    modeLabel = modeLabel,
                )

                AudioExportFormat.M4A -> runM4aExport(
                    target = target,
                    vibe = vibe,
                    outputBase = outputBase,
                    displayTitle = displayTitle,
                    modeLabel = modeLabel,
                )
            }
        }
        return true
    }

    private suspend fun runMp3Export(
        target: MediaTarget,
        vibe: AudioVibeState,
        options: AudioExportOptions,
        outputBase: String,
        displayTitle: String,
        modeLabel: String?,
    ) {
        val folder = File(context.cacheDir, "convert").apply { mkdirs() }
        val tempMp3 = File(folder, "${System.nanoTime()}.mp3")
        tempFile = tempMp3

        try {
            val sourceUri = target.uri.toUri()
            val coverAndTags = withContext(Dispatchers.IO) {
                val bitmap = loadCoverBitmap(sourceUri, target.type)
                val jpegBytes = bitmap?.let { bmp ->
                    ByteArrayOutputStream().use { bos ->
                        bmp.compress(Bitmap.CompressFormat.JPEG, 88, bos)
                        bos.toByteArray()
                    }
                }
                val sourceMeta = readSourceAudioMetadata(sourceUri)
                val id3Bytes = Id3TagWriter.buildTag(
                    title = displayTitle,
                    artist = sourceMeta.first ?: "JoyIT",
                    album = sourceMeta.second ?: if (vibe.isActive) vibe.preset.title else "JoyIT Audios",
                    coverJpeg = jpegBytes,
                )
                Triple(bitmap, sourceMeta, id3Bytes)
            }

            val id3Bytes = coverAndTags.third
            try {
                withContext(Dispatchers.IO) {
                    Mp3ExportPipeline.exportToMp3(
                        context = context,
                        sourceUri = sourceUri,
                        outputFile = tempMp3,
                        bitrateKbps = options.bitrate.kbps,
                        vibe = vibe,
                        id3TagBytes = id3Bytes,
                        onProgress = { pct ->
                            val current = _state.value
                            if (current is ConvertState.Running) {
                                _state.value = current.copy(percent = pct.coerceIn(0, 99))
                            }
                        },
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (primaryError: Exception) {
                // Fallback for containers/codecs that MediaExtractor/MediaCodec cannot decode directly:
                // render via Media3 Transformer (with Vibe effects) into a temp AAC file, then encode MP3.
                Log.w(TAG, "Direct MP3 pipeline failed, trying Transformer intermediate decode", primaryError)
                val tempIntermediate = File(folder, "${System.nanoTime()}_mid.m4a")
                fallbackTempFile = tempIntermediate
                runTransformerToFile(
                    sourceUri = sourceUri,
                    vibe = vibe,
                    tempOut = tempIntermediate,
                    progressScale = 0.65f,
                    progressOffset = 0,
                )
                withContext(Dispatchers.IO) {
                    Mp3ExportPipeline.exportToMp3(
                        context = context,
                        sourceUri = Uri.fromFile(tempIntermediate),
                        outputFile = tempMp3,
                        bitrateKbps = options.bitrate.kbps,
                        vibe = AudioVibeState(),
                        id3TagBytes = id3Bytes,
                        onProgress = { pct ->
                            val scaled = 65 + (pct * 0.34f).toInt()
                            val current = _state.value
                            if (current is ConvertState.Running) {
                                _state.value = current.copy(percent = scaled.coerceIn(65, 99))
                            }
                        },
                    )
                }
            }

            val saved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                withContext(Dispatchers.IO) {
                    saveToMusic(
                        fileBase = outputBase,
                        mediaTitle = displayTitle,
                        artist = coverAndTags.second.first,
                        album = coverAndTags.second.second,
                        temp = tempMp3,
                        format = AudioExportFormat.MP3,
                        sourceUri = target.uri,
                        sourceType = target.type,
                        preloadedCover = coverAndTags.first,
                    )
                }
            } else {
                false
            }
            cleanup()
            _state.value = if (saved) {
                ConvertState.Done(outputBase, CONVERT_FOLDER, modeLabel, AudioExportFormat.MP3.extension)
            } else {
                ConvertState.Failed(outputBase, "The MP3 file could not be saved to $CONVERT_FOLDER.")
            }
        } catch (e: CancellationException) {
            cleanup()
            _state.value = ConvertState.Idle
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "MP3 export failed", e)
            fail(outputBase, "Could not export MP3. ${e.message.orEmpty()}".trim())
        }
    }

    private fun runM4aExport(
        target: MediaTarget,
        vibe: AudioVibeState,
        outputBase: String,
        displayTitle: String,
        modeLabel: String?,
    ) {
        val folder = File(context.cacheDir, "convert").apply { mkdirs() }
        val temp = File(folder, "${System.nanoTime()}.m4a")
        tempFile = temp

        try {
            val processors = buildProcessors(vibe)
            val built = Transformer.Builder(context)
                .setLooper(Looper.getMainLooper())
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(
                        composition: Composition,
                        exportResult: ExportResult,
                    ) {
                        finishM4aExport(
                            fileBase = outputBase,
                            mediaTitle = displayTitle,
                            modeLabel = modeLabel,
                            temp = temp,
                            sourceUri = target.uri,
                            sourceType = target.type,
                        )
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException,
                    ) {
                        Log.w(TAG, "M4A export failed", exportException)
                        fail(
                            outputBase,
                            "Could not export audio. ${exportException.message.orEmpty()}".trim(),
                        )
                    }
                })
                .build()
            transformer = built

            val itemBuilder = EditedMediaItem.Builder(MediaItem.fromUri(target.uri.toUri()))
                .setRemoveVideo(true)
            if (processors.isNotEmpty()) {
                itemBuilder.setEffects(Effects(processors, emptyList()))
            }

            built.start(itemBuilder.build(), temp.absolutePath)
            watchProgress(built, scale = 1f, offset = 0)
        } catch (e: Exception) {
            Log.w(TAG, "Could not start the M4A export", e)
            fail(outputBase, "The export could not start. ${e.message.orEmpty()}".trim())
        }
    }

    private suspend fun runTransformerToFile(
        sourceUri: Uri,
        vibe: AudioVibeState,
        tempOut: File,
        progressScale: Float,
        progressOffset: Int,
    ) = suspendCancellableCoroutine { cont ->
        val processors = buildProcessors(vibe)
        val built = Transformer.Builder(context)
            .setLooper(Looper.getMainLooper())
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    progressJob?.cancel()
                    transformer = null
                    if (cont.isActive) cont.resume(Unit)
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException,
                ) {
                    progressJob?.cancel()
                    transformer = null
                    if (cont.isActive) cont.resumeWithException(exportException)
                }
            })
            .build()
        transformer = built

        cont.invokeOnCancellation {
            runCatching { built.cancel() }
            progressJob?.cancel()
            transformer = null
        }

        val itemBuilder = EditedMediaItem.Builder(MediaItem.fromUri(sourceUri))
            .setRemoveVideo(true)
        if (processors.isNotEmpty()) {
            itemBuilder.setEffects(Effects(processors, emptyList()))
        }
        built.start(itemBuilder.build(), tempOut.absolutePath)
        watchProgress(built, scale = progressScale, offset = progressOffset)
    }

    private fun buildProcessors(vibe: AudioVibeState): List<AudioProcessor> = buildList {
        if (abs(vibe.effectiveSpeed - 1f) > 0.005f || abs(vibe.effectivePitch - 1f) > 0.005f) {
            add(
                SonicAudioProcessor().apply {
                    setSpeed(vibe.effectiveSpeed)
                    setPitch(vibe.effectivePitch)
                },
            )
        }
        if (vibe.reverb > 0.005f || vibe.warmth > 0.005f) {
            add(
                LofiReverbAudioProcessor().apply {
                    setImmediateSmoothing(true)
                    updateTargets(reverb = vibe.reverb, warmth = vibe.warmth)
                },
            )
        }
    }

    private fun resolveFileSizeBytes(uri: Uri): Long {
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(MediaStore.MediaColumns.SIZE, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val mediaCol = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
                    if (mediaCol >= 0 && !cursor.isNull(mediaCol)) {
                        val value = cursor.getLong(mediaCol)
                        if (value > 0L) return value
                    }
                    val openCol = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (openCol >= 0 && !cursor.isNull(openCol)) {
                        val value = cursor.getLong(openCol)
                        if (value > 0L) return value
                    }
                }
            }
        }
        runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                if (afd.length != AssetFileDescriptor.UNKNOWN_LENGTH && afd.length > 0L) {
                    return afd.length
                }
            }
        }
        return 0L
    }

    private fun readSourceAudioMetadata(uri: Uri): Pair<String?, String?> {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.trim()?.takeIf { it.isNotBlank() }
            val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.trim()?.takeIf { it.isNotBlank() }
            artist to album
        } catch (_: Exception) {
            null to null
        } finally {
            runCatching { retriever.release() }
        }
    }

    /** Keeps the app alive (with a notification) while a long file is exported. */
    private fun startKeepAliveService() {
        try {
            ContextCompat.startForegroundService(context, Intent(context, ConvertService::class.java))
        } catch (e: Exception) {
            Log.w(TAG, "Could not start the keep-alive service", e)
        }
    }

    /** Stops the running conversion. Nothing is saved. */
    fun cancel() {
        if (_state.value !is ConvertState.Running) return
        exportJob?.cancel()
        runCatching { transformer?.cancel() }
        cleanup()
        _state.value = ConvertState.Idle
    }

    /** Hides a finished or failed message. */
    fun dismiss() {
        val current = _state.value
        if (current is ConvertState.Done || current is ConvertState.Failed) {
            _state.value = ConvertState.Idle
        }
    }

    private fun watchProgress(running: Transformer, scale: Float, offset: Int) {
        progressJob?.cancel()
        progressJob = scope.launch {
            val holder = ProgressHolder()
            while (isActive) {
                if (running.getProgress(holder) == Transformer.PROGRESS_STATE_AVAILABLE) {
                    val current = _state.value
                    if (current is ConvertState.Running) {
                        val mapped = (offset + holder.progress * scale).toInt().coerceIn(0, 100)
                        _state.value = current.copy(percent = mapped)
                    }
                }
                delay(300)
            }
        }
    }

    private fun finishM4aExport(
        fileBase: String,
        mediaTitle: String,
        modeLabel: String?,
        temp: File,
        sourceUri: String,
        sourceType: MediaType,
    ) {
        progressJob?.cancel()
        scope.launch {
            val saved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                withContext(Dispatchers.IO) {
                    val meta = readSourceAudioMetadata(sourceUri.toUri())
                    saveToMusic(
                        fileBase = fileBase,
                        mediaTitle = mediaTitle,
                        artist = meta.first,
                        album = meta.second,
                        temp = temp,
                        format = AudioExportFormat.M4A,
                        sourceUri = sourceUri,
                        sourceType = sourceType,
                        preloadedCover = null,
                    )
                }
            } else {
                false
            }
            cleanup()
            _state.value = if (saved) {
                ConvertState.Done(fileBase, CONVERT_FOLDER, modeLabel, AudioExportFormat.M4A.extension)
            } else {
                ConvertState.Failed(fileBase, "The audio file could not be saved to $CONVERT_FOLDER.")
            }
        }
    }

    /** Copies the finished file into the Music collection, so it shows up in JoyIT Audio & system MP3 players. */
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveToMusic(
        fileBase: String,
        mediaTitle: String,
        artist: String?,
        album: String?,
        temp: File,
        format: AudioExportFormat,
        sourceUri: String,
        sourceType: MediaType,
        preloadedCover: Bitmap?,
    ): Boolean {
        val resolver = context.contentResolver
        val collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "$fileBase.${format.extension}")
            put(MediaStore.MediaColumns.MIME_TYPE, format.mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, CONVERT_FOLDER)
            put(MediaStore.Audio.Media.TITLE, mediaTitle)
            artist?.let { put(MediaStore.Audio.Media.ARTIST, it) }
            album?.let { put(MediaStore.Audio.Media.ALBUM, it) }
            put(MediaStore.Audio.Media.IS_MUSIC, 1)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(collection, values) ?: return false
        return try {
            val out = resolver.openOutputStream(uri) ?: throw IOException("No output stream")
            out.use { stream -> temp.inputStream().use { it.copyTo(stream) } }
            // Write the cover file before clearing IS_PENDING so Coil finds it as soon as MediaStore emits the row.
            saveCover(uri, sourceUri.toUri(), sourceType, preloadedCover)
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            files.notifyLibraryChanged()
            true
        } catch (e: Exception) {
            Log.w(TAG, "Could not save the audio", e)
            runCatching { resolver.delete(uri, null, null) }
            false
        }
    }

    /** Preserves artwork from the source video frame, converted cover cache, MediaStore thumbnail, or embedded tags. */
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveCover(
        audioUri: Uri,
        sourceUri: Uri,
        sourceType: MediaType,
        preloadedCover: Bitmap?,
    ) {
        try {
            val bitmap = preloadedCover ?: loadCoverBitmap(sourceUri, sourceType)
            if (bitmap != null) {
                val folder = File(context.filesDir, CONVERTED_COVER_DIR).apply { mkdirs() }
                File(folder, "${ContentUris.parseId(audioUri)}.jpg").outputStream().use {
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not keep a cover picture", e)
        }
    }

    private fun loadCoverBitmap(sourceUri: Uri, sourceType: MediaType): Bitmap? =
        if (sourceType == MediaType.VIDEO) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    context.contentResolver.loadThumbnail(sourceUri, Size(640, 640), null)
                } else {
                    null
                }
            }.getOrNull() ?: extractVideoFrame(sourceUri)
        } else {
            AudioArtworkLoader.load(
                context = context,
                audioUri = sourceUri,
                albumArtUri = resolveAlbumArtUri(sourceUri),
                sizePx = 640,
            )
        }

    private fun extractVideoFrame(videoUri: Uri): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, videoUri)
            retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
        } catch (e: Exception) {
            Log.w(TAG, "Could not extract video frame for cover", e)
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun resolveAlbumArtUri(audioUri: Uri): Uri? = runCatching {
        context.contentResolver.query(
            audioUri,
            arrayOf(MediaStore.Audio.Media.ALBUM_ID),
            null,
            null,
            null,
        )?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            val col = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
            if (col < 0 || cursor.isNull(col)) return@use null
            val albumId = cursor.getLong(col)
            if (albumId <= 0L) return@use null
            ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId)
        }
    }.getOrNull()

    /** True when this video was already extracted in plain mode (MP3 or M4A) to Music/JoyIT/Audios. */
    suspend fun isConverted(target: MediaTarget): Boolean = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@withContext false
        val base = safeName(files.baseName(target))
        val collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        context.contentResolver.query(
            collection,
            arrayOf(MediaStore.MediaColumns._ID),
            "${MediaStore.MediaColumns.DISPLAY_NAME} IN (?, ?) AND ${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?",
            arrayOf("$base.mp3", "$base.m4a", "$CONVERT_FOLDER/%"),
            null,
        )?.use { it.moveToFirst() } ?: false
    }

    private fun fail(title: String, message: String) {
        progressJob?.cancel()
        cleanup()
        _state.value = ConvertState.Failed(title, message)
    }

    private fun cleanup() {
        progressJob?.cancel()
        progressJob = null
        exportJob = null
        transformer = null
        tempFile?.let { runCatching { it.delete() } }
        tempFile = null
        fallbackTempFile?.let { runCatching { it.delete() } }
        fallbackTempFile = null
    }

    private fun safeName(name: String): String =
        name.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().ifBlank { "audio" }
}
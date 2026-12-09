package com.example.joyit.data.subtitle

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.media3.common.MimeTypes
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

data class DeviceSubtitleFile(
    val uri: Uri,
    val displayName: String,
    val folderName: String,
    val sizeBytes: Long,
    val extension: String,
    val isBestMatch: Boolean = false,
)

data class PreparedSubtitle(
    val localUri: Uri,
    val mimeType: String,
    val label: String,
)

@Singleton
class DeviceSubtitleScanner @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val supportedExts = setOf("srt", "vtt", "ass", "ssa", "ttml", "xml", "dfxp", "sbv", "lrc")

    suspend fun findAllSubtitles(videoTitle: String): List<DeviceSubtitleFile> = withContext(Dispatchers.IO) {
        val found = ArrayList<DeviceSubtitleFile>()
        val seenKeys = HashSet<String>()
        val tokens = tokenizeTitle(videoTitle)

        runCatching {
            val collection = MediaStore.Files.getContentUri("external")
            val hasRelPath = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
            val projection = buildList {
                add(MediaStore.Files.FileColumns._ID)
                add(MediaStore.Files.FileColumns.DISPLAY_NAME)
                add(MediaStore.Files.FileColumns.SIZE)
                add(MediaStore.Files.FileColumns.DATE_MODIFIED)
                if (hasRelPath) add(MediaStore.Files.FileColumns.RELATIVE_PATH)
                add(MediaStore.Files.FileColumns.DATA)
            }.toTypedArray()

            val selection = supportedExts.joinToString(" OR ") {
                "LOWER(${MediaStore.Files.FileColumns.DISPLAY_NAME}) LIKE '%.$it'"
            }
            context.contentResolver.query(
                collection,
                projection,
                selection,
                null,
                "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndex(MediaStore.Files.FileColumns._ID)
                val nameCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.SIZE)
                val relCol = if (hasRelPath) cursor.getColumnIndex(MediaStore.Files.FileColumns.RELATIVE_PATH) else -1
                val dataCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATA)

                while (cursor.moveToNext()) {
                    val id = if (idCol >= 0) cursor.getLong(idCol) else continue
                    val name = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""
                    val dataPath = if (dataCol >= 0) cursor.getString(dataCol) else null
                    val resolvedName = name.ifBlank { dataPath?.let { File(it).name }.orEmpty() }
                    val ext = resolvedName.substringAfterLast('.', "").lowercase()
                    if (ext !in supportedExts) continue

                    val size = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L
                    if (size <= 0L) continue
                    if (!seenKeys.add("${resolvedName.lowercase()}|$size")) continue

                    val relFolder = when {
                        relCol >= 0 -> cursor.getString(relCol)?.trimEnd('/')?.substringAfterLast('/')
                        !dataPath.isNullOrBlank() -> File(dataPath).parentFile?.name
                        else -> null
                    }.orEmpty().ifBlank { "Storage" }

                    val contentUri = ContentUris.withAppendedId(collection, id)
                    val fileUri = if (!dataPath.isNullOrBlank() && File(dataPath).canRead()) {
                        Uri.fromFile(File(dataPath))
                    } else {
                        contentUri
                    }

                    found += DeviceSubtitleFile(
                        uri = fileUri,
                        displayName = resolvedName,
                        folderName = relFolder,
                        sizeBytes = size,
                        extension = ext.uppercase(),
                        isBestMatch = isMatch(resolvedName, tokens),
                    )
                }
            }
        }

        runCatching {
            val root = Environment.getExternalStorageDirectory()
            if (root != null && root.exists()) {
                val rootsToWalk = listOf(
                    File(root, "Download"),
                    File(root, "Downloads"),
                    File(root, "Movies"),
                    File(root, "Videos"),
                    File(root, "Video"),
                    File(root, "Subtitles"),
                    File(root, "Documents"),
                    File(root, "Telegram"),
                    root,
                )
                val visitedDirs = HashSet<String>()
                rootsToWalk.forEach { dir ->
                    if (dir.exists() && dir.isDirectory) {
                        walkForSubtitles(dir, if (dir == root) 2 else 4, visitedDirs, seenKeys, tokens, found)
                    }
                }
            }
        }

        found.sortedWith(
            compareByDescending<DeviceSubtitleFile> { it.isBestMatch }
                .thenBy { it.displayName.lowercase() },
        )
    }

    private fun walkForSubtitles(
        dir: File,
        depthLeft: Int,
        visitedDirs: MutableSet<String>,
        seenKeys: MutableSet<String>,
        tokens: List<String>,
        out: MutableList<DeviceSubtitleFile>,
    ) {
        if (depthLeft < 0 || out.size >= 400) return
        val canonical = runCatching { dir.canonicalPath }.getOrNull() ?: return
        if (!visitedDirs.add(canonical)) return
        val nameLower = dir.name.lowercase()
        if (nameLower.startsWith(".") || nameLower == "android") return

        val children = dir.listFiles() ?: return
        for (child in children) {
            if (child.isDirectory) {
                walkForSubtitles(child, depthLeft - 1, visitedDirs, seenKeys, tokens, out)
            } else if (child.isFile && child.canRead()) {
                val ext = child.extension.lowercase()
                if (ext in supportedExts && child.length() > 0L) {
                    if (seenKeys.add("${child.name.lowercase()}|${child.length()}")) {
                        out += DeviceSubtitleFile(
                            uri = Uri.fromFile(child),
                            displayName = child.name,
                            folderName = dir.name.ifBlank { "Storage" },
                            sizeBytes = child.length(),
                            extension = ext.uppercase(),
                            isBestMatch = isMatch(child.name, tokens),
                        )
                    }
                }
            }
        }
    }

    suspend fun prepareSubtitleForPlayback(uri: Uri, displayName: String?): PreparedSubtitle? =
        withContext(Dispatchers.IO) {
            val rawName = displayName?.takeIf { it.isNotBlank() }
                ?: uri.lastPathSegment?.substringAfterLast('/')
                ?: "subtitle.srt"
            val ext = rawName.substringAfterLast('.', "").lowercase()
            if (ext !in supportedExts) return@withContext null

            val rawBytes = runCatching {
                if (uri.scheme == "file") uri.path?.let { File(it).readBytes() }
                else context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull() ?: return@withContext null

            if (rawBytes.isEmpty()) return@withContext null

            val decodedText = decodeSubtitleText(rawBytes)
            val (finalExt, finalMime, finalText) = when (ext) {
                "sbv" -> Triple("srt", MimeTypes.APPLICATION_SUBRIP, convertSbvToSrt(decodedText))
                "lrc" -> Triple("srt", MimeTypes.APPLICATION_SUBRIP, convertLrcToSrt(decodedText))
                "srt" -> Triple("srt", MimeTypes.APPLICATION_SUBRIP, normalizeLineEndings(decodedText))
                "vtt" -> Triple("vtt", MimeTypes.TEXT_VTT, normalizeLineEndings(decodedText))
                "ass", "ssa" -> Triple(ext, MimeTypes.TEXT_SSA, normalizeLineEndings(decodedText))
                "ttml", "xml", "dfxp" -> Triple(ext, MimeTypes.APPLICATION_TTML, normalizeLineEndings(decodedText))
                else -> return@withContext null
            }

            if (finalText.isBlank()) return@withContext null

            val cacheDir = File(context.cacheDir, "subtitles").apply { mkdirs() }
            val outFile = File(cacheDir, "${sha16("${uri}|$rawName|${rawBytes.size}")}.$finalExt")
            outFile.writeText(finalText, StandardCharsets.UTF_8)

            PreparedSubtitle(Uri.fromFile(outFile), finalMime, rawName)
        }

    private fun decodeSubtitleText(bytes: ByteArray): String {
        val (charset: Charset, offset: Int) = when {
            bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte() ->
                StandardCharsets.UTF_8 to 3
            bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte() ->
                StandardCharsets.UTF_16LE to 2
            bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte() ->
                StandardCharsets.UTF_16BE to 2
            else -> StandardCharsets.UTF_8 to 0
        }
        val text = String(bytes, offset, bytes.size - offset, charset)
        return if (text.contains('\uFFFD')) String(bytes, offset, bytes.size - offset, StandardCharsets.ISO_8859_1) else text
    }

    private fun normalizeLineEndings(text: String): String =
        text.replace("\r\n", "\n").replace('\r', '\n').trimStart('\uFEFF')

    private fun convertSbvToSrt(raw: String): String {
        val blocks = normalizeLineEndings(raw).split(Regex("\n\\s*\n"))
        val sb = StringBuilder()
        var index = 1
        val timeRegex = Regex("""(\d+):(\d{2}):(\d{2})[.,](\d{3})\s*,\s*(\d+):(\d{2}):(\d{2})[.,](\d{3})""")
        for (block in blocks) {
            val lines = block.lines().filter { it.isNotBlank() }
            if (lines.size < 2) continue
            val m = timeRegex.find(lines.first()) ?: continue
            val start = String.format("%02d:%s:%s,%s", m.groupValues[1].toIntOrNull() ?: 0, m.groupValues[2], m.groupValues[3], m.groupValues[4])
            val end = String.format("%02d:%s:%s,%s", m.groupValues[5].toIntOrNull() ?: 0, m.groupValues[6], m.groupValues[7], m.groupValues[8])
            sb.append(index++).append('\n').append(start).append(" --> ").append(end).append('\n')
            sb.append(lines.drop(1).joinToString("\n")).append("\n\n")
        }
        return sb.toString()
    }

    private fun convertLrcToSrt(raw: String): String {
        val regex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")
        val entries = ArrayList<Pair<Long, String>>()
        for (line in normalizeLineEndings(raw).lines()) {
            val matches = regex.findAll(line).toList()
            if (matches.isEmpty()) continue
            val text = regex.replace(line, "").trim()
            if (text.isBlank()) continue
            for (m in matches) {
                val ms = when (m.groupValues[3].length) {
                    0 -> 0L
                    1 -> (m.groupValues[3].toLongOrNull() ?: 0L) * 100L
                    2 -> (m.groupValues[3].toLongOrNull() ?: 0L) * 10L
                    else -> m.groupValues[3].take(3).toLongOrNull() ?: 0L
                }
                entries += ((m.groupValues[1].toLongOrNull() ?: 0L) * 60_000L + (m.groupValues[2].toLongOrNull() ?: 0L) * 1_000L + ms) to text
            }
        }
        if (entries.isEmpty()) return ""
        entries.sortBy { it.first }
        val sb = StringBuilder()
        for (i in entries.indices) {
            val startMs = entries[i].first
            val endMs = if (i + 1 < entries.size) (entries[i + 1].first - 50L).coerceAtLeast(startMs + 800L) else startMs + 4_000L
            sb.append(i + 1).append('\n').append(formatSrtTime(startMs)).append(" --> ").append(formatSrtTime(endMs)).append('\n')
            sb.append(entries[i].second).append("\n\n")
        }
        return sb.toString()
    }

    private fun formatSrtTime(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        return String.format("%02d:%02d:%02d,%03d", safe / 3_600_000L, (safe % 3_600_000L) / 60_000L, (safe % 60_000L) / 1_000L, safe % 1_000L)
    }

    private fun tokenizeTitle(title: String): List<String> =
        title.lowercase().split(Regex("""[^a-z0-9]+"""))
            .filter { it.length >= 3 && it !in setOf("1080p", "720p", "480p", "x264", "x265", "hevc", "webrip", "bluray", "mp4", "mkv") }

    private fun isMatch(subName: String, titleTokens: List<String>): Boolean {
        if (titleTokens.isEmpty()) return false
        val lower = subName.lowercase()
        val hits = titleTokens.count { lower.contains(it) }
        return hits >= minOf(2, titleTokens.size) || (titleTokens.first().length >= 5 && lower.contains(titleTokens.first()))
    }

    private fun sha16(input: String): String =
        MessageDigest.getInstance("SHA-256").digest(input.toByteArray()).take(8).joinToString("") { "%02x".format(it) }
}
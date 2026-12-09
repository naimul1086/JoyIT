@file:OptIn(UnstableApi::class)

package com.example.joyit.feature.player

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import com.example.joyit.core.util.formatDuration
import com.example.joyit.core.util.formatSize
import com.example.joyit.domain.model.VideoItem
import java.util.Locale

/** One selectable audio or subtitle track. The indices point into Player.currentTracks. */
data class TrackOption(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val detail: String,
    val selected: Boolean,
    val supported: Boolean,
)

data class InfoRow(
    val label: String,
    val value: String,
)

fun trackOptions(tracks: Tracks, type: Int): List<TrackOption> {
    val result = ArrayList<TrackOption>()
    tracks.groups.forEachIndexed { groupIndex, group ->
        if (group.type != type) return@forEachIndexed
        for (trackIndex in 0 until group.length) {
            val format = group.getTrackFormat(trackIndex)
            val number = result.size + 1
            val (label, detail) = if (type == C.TRACK_TYPE_AUDIO) {
                audioText(format, number)
            } else {
                subtitleText(format, number)
            }
            result += TrackOption(
                groupIndex = groupIndex,
                trackIndex = trackIndex,
                label = label,
                detail = detail,
                selected = group.isTrackSelected(trackIndex),
                supported = group.isTrackSupported(trackIndex),
            )
        }
    }
    return result
}

fun selectedFormat(tracks: Tracks, type: Int): Format? {
    for (group in tracks.groups) {
        if (group.type != type) continue
        for (i in 0 until group.length) {
            if (group.isTrackSelected(i)) return group.getTrackFormat(i)
        }
    }
    return null
}

fun mediaInfoRows(video: VideoItem?, tracks: Tracks): List<InfoRow> {
    val rows = ArrayList<InfoRow>()
    if (video != null) {
        rows += InfoRow("Name", video.displayName)
        rows += InfoRow("Folder", video.bucketName)
        rows += InfoRow("Size", formatSize(video.sizeBytes))
        rows += InfoRow("Duration", formatDuration(video.durationMs))
        if (video.width > 0 && video.height > 0) {
            rows += InfoRow("Resolution", "${video.width} × ${video.height}")
        }
        if (video.mimeType.isNotBlank()) rows += InfoRow("Container", video.mimeType)
    }
    selectedFormat(tracks, C.TRACK_TYPE_VIDEO)?.let { f ->
        rows += InfoRow("Video codec", videoCodecName(f.sampleMimeType))
        if (f.frameRate > 0f) rows += InfoRow("Frame rate", String.format(Locale.ROOT, "%.2f fps", f.frameRate))
        if (f.bitrate > 0) rows += InfoRow("Video bitrate", "${f.bitrate / 1000} kbps")
    }
    selectedFormat(tracks, C.TRACK_TYPE_AUDIO)?.let { f ->
        rows += InfoRow("Audio codec", audioCodecName(f.sampleMimeType) ?: "Unknown")
        channelText(f.channelCount)?.let { rows += InfoRow("Channels", it) }
        if (f.sampleRate > 0) rows += InfoRow("Sample rate", "${f.sampleRate} Hz")
        if (f.bitrate > 0) rows += InfoRow("Audio bitrate", "${f.bitrate / 1000} kbps")
    }
    return rows
}

private fun audioText(format: Format, number: Int): Pair<String, String> {
    val language = languageName(format.language)
    val custom = format.label?.takeIf { it.isNotBlank() }
    val title = custom ?: language ?: "Audio $number"
    val parts = listOfNotNull(
        language?.takeIf { custom != null },
        audioCodecName(format.sampleMimeType),
        channelText(format.channelCount),
    )
    return title to parts.joinToString(" · ")
}

private fun subtitleText(format: Format, number: Int): Pair<String, String> {
    val language = languageName(format.language)
    val custom = format.label?.takeIf { it.isNotBlank() }
    val title = custom ?: language ?: "Subtitle $number"
    val forced = (format.selectionFlags and C.SELECTION_FLAG_FORCED) != 0
    val parts = listOfNotNull(
        language?.takeIf { custom != null },
        subtitleFormatName(format.sampleMimeType),
        if (forced) "Forced" else null,
    )
    return title to parts.joinToString(" · ")
}

private fun languageName(code: String?): String? {
    if (code.isNullOrBlank() || code == C.LANGUAGE_UNDETERMINED) return null
    val name = Locale.forLanguageTag(code).getDisplayLanguage(Locale.ENGLISH)
    return when {
        name.isBlank() -> null
        name.equals(code, ignoreCase = true) -> code.uppercase(Locale.ROOT)
        else -> name
    }
}

private fun audioCodecName(mime: String?): String? = when (mime) {
    null -> null
    MimeTypes.AUDIO_AC3 -> "AC3"
    MimeTypes.AUDIO_E_AC3 -> "E-AC3"
    MimeTypes.AUDIO_E_AC3_JOC -> "E-AC3 (Atmos)"
    MimeTypes.AUDIO_AAC -> "AAC"
    MimeTypes.AUDIO_MPEG -> "MP3"
    MimeTypes.AUDIO_OPUS -> "Opus"
    MimeTypes.AUDIO_VORBIS -> "Vorbis"
    MimeTypes.AUDIO_FLAC -> "FLAC"
    MimeTypes.AUDIO_TRUEHD -> "TrueHD"
    MimeTypes.AUDIO_DTS, MimeTypes.AUDIO_DTS_HD, MimeTypes.AUDIO_DTS_EXPRESS -> "DTS"
    else -> mime.substringAfter('/').uppercase(Locale.ROOT)
}

private fun videoCodecName(mime: String?): String = when (mime) {
    null -> "Unknown"
    MimeTypes.VIDEO_H264 -> "H.264 (AVC)"
    MimeTypes.VIDEO_H265 -> "H.265 (HEVC)"
    MimeTypes.VIDEO_VP8 -> "VP8"
    MimeTypes.VIDEO_VP9 -> "VP9"
    MimeTypes.VIDEO_AV1 -> "AV1"
    MimeTypes.VIDEO_MP4V -> "MPEG-4"
    MimeTypes.VIDEO_MPEG2 -> "MPEG-2"
    else -> mime.substringAfter('/').uppercase(Locale.ROOT)
}

private fun subtitleFormatName(mime: String?): String? = when (mime) {
    null -> null
    MimeTypes.APPLICATION_SUBRIP -> "SubRip"
    MimeTypes.TEXT_VTT -> "WebVTT"
    MimeTypes.TEXT_SSA -> "SSA/ASS"
    MimeTypes.APPLICATION_TTML -> "TTML"
    MimeTypes.APPLICATION_TX3G -> "TX3G"
    MimeTypes.APPLICATION_PGS -> "PGS (image)"
    MimeTypes.APPLICATION_DVBSUBS -> "DVB (image)"
    MimeTypes.APPLICATION_VOBSUB -> "VobSub (image)"
    else -> mime.substringAfter('/').uppercase(Locale.ROOT)
}

private fun channelText(count: Int): String? = when (count) {
    Format.NO_VALUE, 0 -> null
    1 -> "Mono"
    2 -> "Stereo"
    6 -> "5.1"
    8 -> "7.1"
    else -> "$count ch"
}
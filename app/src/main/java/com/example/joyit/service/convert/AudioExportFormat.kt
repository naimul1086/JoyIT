package com.example.joyit.service.convert

enum class AudioExportFormat(
    val extension: String,
    val mimeType: String,
    val label: String,
    val subtitle: String,
) {
    MP3(
        extension = "mp3",
        mimeType = "audio/mpeg",
        label = "MP3",
        subtitle = "Universal format · works in all MP3 players",
    ),
    M4A(
        extension = "m4a",
        mimeType = "audio/mp4",
        label = "M4A",
        subtitle = "Fast AAC export · smaller file size",
    ),
}

enum class Mp3Bitrate(
    val kbps: Int,
    val label: String,
) {
    KBPS_128(128, "128 kbps"),
    KBPS_192(192, "192 kbps"),
    KBPS_320(320, "320 kbps"),
}

data class AudioExportOptions(
    val format: AudioExportFormat = AudioExportFormat.MP3,
    val bitrate: Mp3Bitrate = Mp3Bitrate.KBPS_192,
)
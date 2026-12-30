package com.example.joyit.domain.model

data class LibraryPrefs(
    val sort: VideoSort = VideoSort.DATE_ADDED,
    val ascending: Boolean = false,
    val grid: Boolean = true,
)

data class AlbumPrefs(
    val sort: VideoSort = VideoSort.DATE_ADDED,
    val ascending: Boolean = false,
    val grid: Boolean = true,
)

data class AudioPrefs(
    val sort: VideoSort = VideoSort.DATE_ADDED,
    val ascending: Boolean = false,
)

enum class NowPlayingArtworkStyle(
    val title: String,
    val subtitle: String,
) {
    CLASSIC("Classic Stage", "Vinyl artwork disc & centered controls"),
    COVER_FLOW("3D CoverFlow", "Fanned 3D album cards & floating dock"),
    CHARACTER("Vibe Companion", "Animated headphone character synced to the beat"),
    RETRO_DECK("Retro Deck", "Cassette deck & sunset live waveform"),
    ARCHIVE_CASSETTE("Archive Tape", "Minimal cream cassette poster & spec sheet"),
    CLEAR_CHROME("Clear Chrome", "Transparent vertical tape with live reels"),
    TURNTABLE("Turntable", "Half-cropped vinyl record, tonearm & side dock"),
}

enum class SubtitleSize(val label: String, val fraction: Float) {
    SMALL("S", 0.042f),
    MEDIUM("M", 0.0533f),
    LARGE("L", 0.068f),
    EXTRA_LARGE("XL", 0.085f),
}

enum class SubtitleTextColor(val label: String, val argb: Int) {
    THEME("Theme", 0xFFEAD5FF.toInt()),
    WHITE("White", 0xFFFFFFFF.toInt()),
    YELLOW("Yellow", 0xFFFFE066.toInt()),
    CYAN("Cyan", 0xFF7CE8FF.toInt()),
    PURPLE("Purple", 0xFFD4A5FF.toInt()),
    ROSE("Rose", 0xFFFFB3D9.toInt()),
    MINT("Mint", 0xFF8FF5C4.toInt()),
    GRAY("Gray", 0xFFCFCFCF.toInt()),
}

enum class SubtitleBackground(val label: String) {
    NONE("None"),
    OUTLINE("Outline"),
    BOX("Box"),
}

enum class SubtitlePosition(val label: String, val bottomFraction: Float) {
    LOW("Low", 0.02f),
    NORMAL("Normal", 0.08f),
    HIGH("High", 0.16f),
}

data class SubtitlePrefs(
    val size: SubtitleSize = SubtitleSize.MEDIUM,
    val color: SubtitleTextColor = SubtitleTextColor.THEME,
    val background: SubtitleBackground = SubtitleBackground.OUTLINE,
    val position: SubtitlePosition = SubtitlePosition.NORMAL,
)
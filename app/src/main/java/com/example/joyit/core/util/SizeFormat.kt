package com.example.joyit.core.util

import java.util.Locale

fun formatSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.ROOT, "%.0f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(Locale.ROOT, "%.1f MB", mb)
    return String.format(Locale.ROOT, "%.2f GB", mb / 1024.0)
}

fun formatResolutionBadge(width: Int, height: Int): String? {
    if (width <= 0 || height <= 0) return null
    val longSide = maxOf(width, height)
    val shortSide = minOf(width, height)
    return when {
        longSide >= 3800 || shortSide >= 2100 -> "4K"
        longSide >= 2500 || shortSide >= 1400 -> "2K"
        longSide >= 1900 || shortSide >= 1060 -> "1080p"
        longSide >= 1260 || shortSide >= 700 -> "720p"
        longSide >= 840 || shortSide >= 460 -> "480p"
        shortSide >= 340 -> "360p"
        else -> "${shortSide}p"
    }
}
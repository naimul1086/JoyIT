package com.example.joyit.domain.model

/**
 * Same rule as PlaybackPositionDao.observeContinue (keep the two in sync):
 * started = 5 seconds in (or 10% for videos under 50 seconds), not finished = under 95%.
 */
fun PlaybackPosition.isResumable(): Boolean {
    if (positionMs <= 0) return false
    val shortVideo = durationMs > 0 && durationMs < 50_000
    val minStart = if (shortVideo) durationMs / 10 else 5_000L
    if (positionMs < minStart) return false
    return durationMs <= 0 || positionMs < durationMs * 0.95
}
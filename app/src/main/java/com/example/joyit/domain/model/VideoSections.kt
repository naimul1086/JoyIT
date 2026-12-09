package com.example.joyit.domain.model

import java.time.Instant
import java.time.Year
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class VideoSort(val label: String, val defaultAscending: Boolean) {
    NAME("Name", true),
    DATE_ADDED("Date added", false),
    DURATION("Duration", false),
    SIZE("Size", false),
}

data class VideoSection(
    val key: String,
    /** Month label when sorted by date, otherwise null (one flat section). */
    val title: String?,
    val videos: List<VideoItem>,
)

fun buildVideoSections(
    videos: List<VideoItem>,
    sort: VideoSort,
    ascending: Boolean,
    zone: ZoneId = ZoneId.systemDefault(),
): List<VideoSection> {
    if (videos.isEmpty()) return emptyList()

    if (sort == VideoSort.DATE_ADDED) {
        val currentYear = Year.now(zone).value
        val sameYear = DateTimeFormatter.ofPattern("MMMM", Locale.ENGLISH)
        val otherYear = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
        val byMonth = videos.groupBy {
            YearMonth.from(Instant.ofEpochSecond(it.dateAddedSec).atZone(zone))
        }
        val months = if (ascending) byMonth.keys.sorted() else byMonth.keys.sortedDescending()
        return months.map { month ->
            val inMonth = byMonth.getValue(month)
            VideoSection(
                key = "month_$month",
                title = month.format(if (month.year == currentYear) sameYear else otherYear),
                videos = if (ascending) {
                    inMonth.sortedBy { it.dateAddedSec }
                } else {
                    inMonth.sortedByDescending { it.dateAddedSec }
                },
            )
        }
    }

    val comparator: Comparator<VideoItem> = when (sort) {
        VideoSort.NAME -> compareBy<VideoItem, String>(String.CASE_INSENSITIVE_ORDER) { it.title }
        VideoSort.DURATION -> compareBy<VideoItem> { it.durationMs }
        VideoSort.SIZE -> compareBy<VideoItem> { it.sizeBytes }
        VideoSort.DATE_ADDED -> compareBy<VideoItem> { it.dateAddedSec }
    }
    val sorted = videos.sortedWith(if (ascending) comparator else comparator.reversed())
    return listOf(VideoSection(key = "all", title = null, videos = sorted))
}
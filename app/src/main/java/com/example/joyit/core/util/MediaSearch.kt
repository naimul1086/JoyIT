package com.example.joyit.core.util

import java.util.Locale

private val SEARCH_SPLIT_REGEX = Regex("[\\s_\\-.,/()\\[\\]{}:;!?'\"]+")

private fun normalizeWords(raw: String): List<String> =
    raw.lowercase(Locale.ROOT)
        .split(SEARCH_SPLIT_REGEX)
        .filter { it.isNotEmpty() }

private fun normalizeJoined(raw: String): String =
    normalizeWords(raw).joinToString(" ")

/**
 * Smart ranked search:
 * Tier 0 -> Title directly starts with the query.
 * Tier 1 -> Words in the title start with the query word(s).
 * Tier 2 -> Title contains / consists of all typed words.
 * Tier 3 -> Folder / artist / album / filename starts with the query.
 * Tier 4 -> All typed words appear across combined title & metadata fields.
 */
fun <T> smartSearchFilter(
    items: List<T>,
    query: String,
    primary: (T) -> String,
    secondary: (T) -> List<String> = { emptyList() },
): List<T> {
    val rawTrimmed = query.trim()
    if (rawTrimmed.isEmpty()) return items

    val rawLower = rawTrimmed.lowercase(Locale.ROOT)
    val queryTokens = normalizeWords(rawTrimmed).ifEmpty { listOf(rawLower) }
    val cleanQuery = queryTokens.joinToString(" ")

    data class Ranked<E>(
        val item: E,
        val tier: Int,
        val position: Int,
        val primaryLower: String,
    )

    val scored = ArrayList<Ranked<T>>(items.size)
    for (item in items) {
        val titleRaw = primary(item)
        val titleLower = titleRaw.lowercase(Locale.ROOT)
        val titleWords = normalizeWords(titleRaw)
        val titleClean = titleWords.joinToString(" ")

        val secondaryCleans = secondary(item)
            .map(::normalizeJoined)
            .filter { it.isNotEmpty() }
        val combinedClean = (listOf(titleClean) + secondaryCleans).joinToString(" ")
        val combinedWords = combinedClean.split(' ').filter { it.isNotEmpty() }

        val tier: Int
        val position: Int
        when {
            titleLower.startsWith(rawLower) || titleClean.startsWith(cleanQuery) -> {
                tier = 0
                position = 0
            }

            queryTokens.all { token -> titleWords.any { w -> w.startsWith(token) } } -> {
                tier = 1
                position = titleClean.indexOf(queryTokens.first()).coerceAtLeast(0)
            }

            titleLower.contains(rawLower) ||
                    titleClean.contains(cleanQuery) ||
                    queryTokens.all { token -> titleClean.contains(token) } -> {
                tier = 2
                position = titleClean.indexOf(queryTokens.first()).coerceAtLeast(0)
            }

            secondaryCleans.any { sec ->
                sec.startsWith(cleanQuery) ||
                        (sec.split(' ').any { w -> w.startsWith(queryTokens.first()) } &&
                                queryTokens.all { token -> combinedClean.contains(token) })
            } -> {
                tier = 3
                position = combinedClean.indexOf(queryTokens.first()).coerceAtLeast(0)
            }

            queryTokens.all { token ->
                combinedClean.contains(token) || combinedWords.any { w -> w.startsWith(token) }
            } -> {
                tier = 4
                position = combinedClean.indexOf(queryTokens.first()).coerceAtLeast(0)
            }

            else -> continue
        }

        scored += Ranked(
            item = item,
            tier = tier,
            position = position,
            primaryLower = titleLower,
        )
    }

    scored.sortWith(
        compareBy<Ranked<T>> { it.tier }
            .thenBy { it.position }
            .thenBy { it.primaryLower },
    )
    return scored.map { it.item }
}
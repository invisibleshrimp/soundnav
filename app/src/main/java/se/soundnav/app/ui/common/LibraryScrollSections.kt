package se.soundnav.app.ui.common

import se.soundnav.app.data.local.LibrarySortOrder
import java.text.SimpleDateFormat
import java.util.Locale

private val yearFormat = SimpleDateFormat("yyyy", Locale.getDefault())

fun buildScrollSections(
    sortOrder: LibrarySortOrder,
    itemLabels: List<String>,
    itemIndexes: List<Int> = itemLabels.indices.toList(),
    addedTimestamps: List<Long?>? = null,
    years: List<Int?>? = null,
    progressValues: List<Float?>? = null,
): List<AlphabetScrollbarSection> {
    if (itemLabels.isEmpty() || itemLabels.size != itemIndexes.size) return emptyList()
    val bucketLabels = when (sortOrder) {
        LibrarySortOrder.NAME,
        LibrarySortOrder.AUTHOR,
        LibrarySortOrder.SIZE,
        LibrarySortOrder.DURATION,
        -> itemLabels.map { it.alphabetBucket() }
        LibrarySortOrder.ADDED -> {
            val timestamps = addedTimestamps ?: List(itemLabels.size) { null }
            timestamps.map { timestamp ->
                timestamp?.let { yearFormat.format(it) } ?: "#"
            }
        }
        LibrarySortOrder.YEAR -> {
            val yearList = years ?: List(itemLabels.size) { null }
            yearList.map { year -> year?.toString() ?: "#" }
        }
        LibrarySortOrder.PROGRESS -> {
            val progress = progressValues ?: List(itemLabels.size) { null }
            progress.map { value ->
                when {
                    value == null -> "#"
                    value >= 0.99f -> "100%"
                    value >= 0.75f -> "75%"
                    value >= 0.5f -> "50%"
                    value >= 0.25f -> "25%"
                    value > 0f -> "1%"
                    else -> "0%"
                }
            }
        }
    }
    val trackOrder = when (sortOrder) {
        LibrarySortOrder.NAME,
        LibrarySortOrder.AUTHOR,
        LibrarySortOrder.SIZE,
        LibrarySortOrder.DURATION,
        -> buildAlphabetTrackOrder(bucketLabels)
        LibrarySortOrder.ADDED -> bucketLabels.distinct().sortedDescending()
        LibrarySortOrder.YEAR -> bucketLabels.distinct().sortedWith { a, b ->
            when {
                a == "#" -> 1
                b == "#" -> -1
                else -> b.toIntOrNull()?.compareTo(a.toIntOrNull() ?: Int.MIN_VALUE) ?: a.compareTo(b)
            }
        }
        LibrarySortOrder.PROGRESS -> listOf("100%", "75%", "50%", "25%", "1%", "0%", "#")
            .filter { it in bucketLabels }
    }
    return listOf(
        AlphabetScrollbarSection(
            itemLabels = itemLabels,
            itemIndexes = itemIndexes,
            bucketLabels = bucketLabels,
            trackLabelOrder = trackOrder,
        ),
    )
}

private fun buildAlphabetTrackOrder(bucketLabels: List<String>): List<String> {
    val letters = ('A'..'Z').map { it.toString() }
    val extras = bucketLabels.filter { it !in letters && it != "#" }.distinct().sorted()
    return letters.filter { it in bucketLabels } + extras + listOf("#").filter { "#" in bucketLabels }
}

private fun String.alphabetBucket(): String {
    val first = trim().firstOrNull() ?: return "#"
    return if (Character.isLetter(first)) {
        first.toString().uppercase(Locale.getDefault())
    } else {
        "#"
    }
}

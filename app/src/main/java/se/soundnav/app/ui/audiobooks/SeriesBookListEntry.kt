package se.soundnav.app.ui.audiobooks

import se.soundnav.app.data.audiobookshelf.AbsBook
import se.soundnav.app.data.metadata.RemoteSeriesBook
import se.soundnav.app.data.metadata.SeriesTitleMatcher
import java.math.BigDecimal

sealed class SeriesBookListEntry {
    data class Owned(val book: AbsBook) : SeriesBookListEntry()
    data class Missing(val remote: RemoteSeriesBook) : SeriesBookListEntry()

    val stableKey: String
        get() = when (this) {
            is Owned -> "owned:${book.id}"
            is Missing -> "missing:${remote.key}"
        }
}

fun mergeOwnedAndMissingSeriesBooks(
    owned: List<AbsBook>,
    remote: List<RemoteSeriesBook>,
    seriesName: String,
): List<SeriesBookListEntry> {
    if (remote.isEmpty()) {
        return owned.map { SeriesBookListEntry.Owned(it) }
    }
    val missing = remote.filterNot { candidate ->
        owned.any { book ->
            SeriesTitleMatcher.ownedMatchesRemote(
                ownedTitle = book.title,
                ownedSequence = book.sequence,
                remote = candidate,
                seriesName = seriesName,
            )
        }
    }
    if (missing.isEmpty()) {
        return owned.map { SeriesBookListEntry.Owned(it) }
    }

    data class SortRow(
        val entry: SeriesBookListEntry,
        val sequence: BigDecimal?,
        val year: Int?,
        val title: String,
    )

    val rows = buildList {
        owned.forEach { book ->
            add(
                SortRow(
                    entry = SeriesBookListEntry.Owned(book),
                    sequence = SeriesTitleMatcher.sequenceSortKey(book.sequence)
                        ?: SeriesTitleMatcher.sequenceSortKey(
                            SeriesTitleMatcher.sequenceFromTitle(book.title, seriesName),
                        ),
                    year = null,
                    title = book.title,
                ),
            )
        }
        missing.forEach { remoteBook ->
            add(
                SortRow(
                    entry = SeriesBookListEntry.Missing(remoteBook),
                    sequence = SeriesTitleMatcher.sequenceSortKey(remoteBook.sequence),
                    year = remoteBook.firstPublishYear,
                    title = remoteBook.title,
                ),
            )
        }
    }

    return rows
        .sortedWith(
            compareBy<SortRow>(
                { it.sequence == null },
                { it.sequence },
                { it.year ?: Int.MAX_VALUE },
                { it.title.lowercase() },
            ),
        )
        .map { it.entry }
}

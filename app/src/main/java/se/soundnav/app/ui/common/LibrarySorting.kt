package se.soundnav.app.ui.common

import java.text.Collator
import java.text.SimpleDateFormat
import java.util.Locale
import se.soundnav.app.data.audiobookshelf.AbsAuthor
import se.soundnav.app.data.audiobookshelf.AbsBook
import se.soundnav.app.data.audiobookshelf.AbsCollection
import se.soundnav.app.data.audiobookshelf.AbsSeries
import se.soundnav.app.data.local.LibrarySecondaryFilterType
import se.soundnav.app.data.local.LibrarySortOrder
import se.soundnav.app.data.network.model.Album
import se.soundnav.app.data.network.model.Artist
import se.soundnav.app.data.network.model.Playlist
import se.soundnav.app.data.network.model.Song

private val addedDateFormats = listOf(
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US),
    SimpleDateFormat("yyyy-MM-dd", Locale.US),
)

/** Stable storage/display keys for audiobook progress filter chips. */
object LibraryProgressFilter {
    const val NOT_STARTED = "not_started"
    const val IN_PROGRESS = "in_progress"
    const val FINISHED = "finished"
}

/** Stable storage/display keys for explicit filter chips. */
object LibraryExplicitFilter {
    const val EXPLICIT = "explicit"
    const val NOT_EXPLICIT = "not_explicit"
}

fun parseAddedTimestamp(value: String?): Long? {
    if (value.isNullOrBlank()) return null
    value.toLongOrNull()?.let { epoch ->
        // ABS sometimes serializes addedAt as a numeric string of epoch millis.
        if (epoch > 1_000_000_000_000L) return epoch
        if (epoch > 1_000_000_000L) return epoch * 1000L
    }
    runCatching { java.time.Instant.parse(value).toEpochMilli() }.getOrNull()?.let { return it }
    addedDateFormats.forEach { format ->
        runCatching { format.parse(value)?.time }.getOrNull()?.let { return it }
    }
    return null
}

fun Collator.compareStrings(a: String?, b: String?): Int {
    return compare(a.orEmpty(), b.orEmpty())
}

fun sortPlaylists(
    playlists: List<Playlist>,
    order: LibrarySortOrder,
    collator: Collator,
): List<Playlist> = when (order) {
    LibrarySortOrder.NAME,
    LibrarySortOrder.AUTHOR,
    LibrarySortOrder.YEAR,
    LibrarySortOrder.SIZE,
    LibrarySortOrder.DURATION,
    LibrarySortOrder.PROGRESS,
    -> playlists.sortedWith(compareBy(collator) { it.name })
    LibrarySortOrder.ADDED -> playlists.sortedByDescending { parseAddedTimestamp(it.created) ?: 0L }
}

fun sortSongs(
    songs: List<Song>,
    order: LibrarySortOrder,
    collator: Collator,
): List<Song> = when (order) {
    LibrarySortOrder.NAME -> songs.sortedWith(compareBy(collator) { it.displayTitle })
    LibrarySortOrder.AUTHOR -> songs.sortedWith(
        compareBy(collator) { song: Song -> song.artist.orEmpty() }
            .thenBy(collator) { it.displayTitle },
    )
    LibrarySortOrder.ADDED -> songs.sortedByDescending { parseAddedTimestamp(it.created) ?: 0L }
    LibrarySortOrder.YEAR -> songs.sortedWith(
        compareByDescending<Song> { it.year ?: Int.MIN_VALUE }
            .thenBy(collator) { it.displayTitle },
    )
    LibrarySortOrder.SIZE -> songs.sortedWith(
        compareByDescending<Song> { it.size ?: Long.MIN_VALUE }
            .thenBy(collator) { it.displayTitle },
    )
    LibrarySortOrder.DURATION -> songs.sortedWith(
        compareByDescending<Song> { it.duration ?: Int.MIN_VALUE }
            .thenBy(collator) { it.displayTitle },
    )
    LibrarySortOrder.PROGRESS -> songs.sortedWith(compareBy(collator) { it.displayTitle })
}

fun sortAlbums(
    albums: List<Album>,
    order: LibrarySortOrder,
    collator: Collator,
): List<Album> = when (order) {
    LibrarySortOrder.AUTHOR -> albums.sortedWith(
        compareBy(collator) { album: Album -> album.artist.orEmpty() }
            .thenBy(collator) { it.displayTitle },
    )
    LibrarySortOrder.ADDED -> albums.sortedWith(
        compareByDescending<Album> { parseAddedTimestamp(it.created) ?: 0L }
            .thenBy(collator) { it.displayTitle },
    )
    LibrarySortOrder.YEAR -> albums.sortedWith(
        compareByDescending<Album> { it.year ?: Int.MIN_VALUE }
            .thenBy(collator) { it.displayTitle },
    )
    LibrarySortOrder.NAME,
    LibrarySortOrder.SIZE,
    LibrarySortOrder.DURATION,
    LibrarySortOrder.PROGRESS,
    -> albums.sortedWith(compareBy(collator) { it.displayTitle })
}

fun sortArtists(
    artists: List<Artist>,
    order: LibrarySortOrder,
    collator: Collator,
): List<Artist> = artists.sortedWith(compareBy(collator) { it.name })

fun filterSongsBySecondary(
    songs: List<Song>,
    type: LibrarySecondaryFilterType?,
    value: String?,
): List<Song> {
    if (type == null || value.isNullOrBlank()) return songs
    return songs.filter { song ->
        when (type) {
            LibrarySecondaryFilterType.ARTIST ->
                song.artist?.equals(value, ignoreCase = true) == true
            LibrarySecondaryFilterType.ALBUM ->
                song.album?.equals(value, ignoreCase = true) == true
            LibrarySecondaryFilterType.GENRE,
            LibrarySecondaryFilterType.TAG,
            -> song.genre?.equals(value, ignoreCase = true) == true
            else -> true
        }
    }
}

fun filterAlbumsBySecondary(
    albums: List<Album>,
    type: LibrarySecondaryFilterType?,
    value: String?,
): List<Album> {
    if (type == null || value.isNullOrBlank()) return albums
    return albums.filter { album ->
        when (type) {
            LibrarySecondaryFilterType.ARTIST ->
                album.artist?.equals(value, ignoreCase = true) == true
            else -> true
        }
    }
}

fun sortBooks(
    books: List<AbsBook>,
    order: LibrarySortOrder,
    collator: Collator,
): List<AbsBook> = when (order) {
    LibrarySortOrder.NAME -> books.sortedWith(compareBy(collator) { it.title })
    LibrarySortOrder.AUTHOR -> books.sortedWith(
        compareBy(collator) { book: AbsBook -> book.author.orEmpty() }
            .thenBy(collator) { it.title },
    )
    LibrarySortOrder.SIZE -> books.sortedWith(
        compareByDescending<AbsBook> { it.sizeBytes ?: Long.MIN_VALUE }
            .thenBy(collator) { it.title },
    )
    LibrarySortOrder.DURATION -> books.sortedWith(
        compareByDescending<AbsBook> { it.durationSeconds ?: Double.NEGATIVE_INFINITY }
            .thenBy(collator) { it.title },
    )
    LibrarySortOrder.PROGRESS -> books.sortedWith(
        compareByDescending<AbsBook> { it.playProgress ?: 0f }
            .thenBy(collator) { it.title },
    )
    LibrarySortOrder.ADDED -> books.sortedWith(
        compareByDescending<AbsBook> { it.addedAtMs ?: 0L }
            .thenBy(collator) { it.title },
    )
    LibrarySortOrder.YEAR -> books.sortedWith(
        compareByDescending<AbsBook> { it.publishedYear ?: Int.MIN_VALUE }
            .thenBy(collator) { it.title },
    )
}

fun sortSeries(
    series: List<AbsSeries>,
    order: LibrarySortOrder,
    collator: Collator,
): List<AbsSeries> = when (order) {
    LibrarySortOrder.NAME,
    LibrarySortOrder.AUTHOR,
    LibrarySortOrder.SIZE,
    LibrarySortOrder.DURATION,
    LibrarySortOrder.ADDED,
    LibrarySortOrder.YEAR,
    -> series.sortedWith(compareBy(collator) { it.name })
    LibrarySortOrder.PROGRESS -> series.sortedWith(
        compareByDescending<AbsSeries> { it.playProgress ?: 0f }
            .thenBy(collator) { it.name },
    )
}

fun sortCollections(
    collections: List<AbsCollection>,
    order: LibrarySortOrder,
    collator: Collator,
): List<AbsCollection> = collections.sortedWith(compareBy(collator) { it.name })

fun sortAbsAuthors(
    authors: List<AbsAuthor>,
    order: LibrarySortOrder,
    collator: Collator,
): List<AbsAuthor> = authors.sortedWith(compareBy(collator) { it.name })

fun filterBooksBySecondary(
    books: List<AbsBook>,
    type: LibrarySecondaryFilterType?,
    value: String?,
): List<AbsBook> {
    if (type == null || value.isNullOrBlank()) return books
    return books.filter { book ->
        when (type) {
            LibrarySecondaryFilterType.AUTHOR ->
                book.author?.equals(value, ignoreCase = true) == true
            LibrarySecondaryFilterType.NARRATOR ->
                book.narrator?.equals(value, ignoreCase = true) == true
            LibrarySecondaryFilterType.SERIES ->
                book.seriesNames.any { it.equals(value, ignoreCase = true) }
            LibrarySecondaryFilterType.TAG ->
                book.tags.any { it.equals(value, ignoreCase = true) }
            LibrarySecondaryFilterType.LANGUAGE ->
                book.language?.equals(value, ignoreCase = true) == true
            LibrarySecondaryFilterType.PROGRESS -> when (value) {
                LibraryProgressFilter.NOT_STARTED ->
                    !book.isFinished && (book.playProgress ?: 0f) <= 0f
                LibraryProgressFilter.IN_PROGRESS ->
                    !book.isFinished && (book.playProgress ?: 0f) > 0f
                LibraryProgressFilter.FINISHED -> book.isFinished
                else -> true
            }
            LibrarySecondaryFilterType.EXPLICIT -> when (value) {
                LibraryExplicitFilter.EXPLICIT -> book.explicit == true
                LibraryExplicitFilter.NOT_EXPLICIT -> book.explicit != true
                else -> true
            }
            else -> true
        }
    }
}

fun secondaryFilterValuesForSongs(songs: List<Song>, type: LibrarySecondaryFilterType): List<String> {
    val values = when (type) {
        LibrarySecondaryFilterType.ARTIST -> songs.mapNotNull { it.artist }
        LibrarySecondaryFilterType.ALBUM -> songs.mapNotNull { it.album }
        LibrarySecondaryFilterType.GENRE,
        LibrarySecondaryFilterType.TAG,
        -> songs.mapNotNull { it.genre }
        else -> emptyList()
    }
    return values.distinctBy { it.lowercase(Locale.getDefault()) }
        .sortedWith(Collator.getInstance(Locale.getDefault()))
}

fun secondaryFilterValuesForAlbums(albums: List<Album>, type: LibrarySecondaryFilterType): List<String> {
    if (type != LibrarySecondaryFilterType.ARTIST) return emptyList()
    return albums.mapNotNull { it.artist }
        .distinctBy { it.lowercase(Locale.getDefault()) }
        .sortedWith(Collator.getInstance(Locale.getDefault()))
}

fun secondaryFilterValuesForBooks(books: List<AbsBook>, type: LibrarySecondaryFilterType): List<String> {
    val values = when (type) {
        LibrarySecondaryFilterType.AUTHOR -> books.mapNotNull { it.author }
        LibrarySecondaryFilterType.NARRATOR -> books.mapNotNull { it.narrator }
        LibrarySecondaryFilterType.SERIES -> books.flatMap { it.seriesNames }
        LibrarySecondaryFilterType.TAG -> books.flatMap { it.tags }
        LibrarySecondaryFilterType.LANGUAGE -> books.mapNotNull { it.language }
        LibrarySecondaryFilterType.PROGRESS -> listOf(
            LibraryProgressFilter.NOT_STARTED,
            LibraryProgressFilter.IN_PROGRESS,
            LibraryProgressFilter.FINISHED,
        ).filter { key ->
            books.any { book ->
                when (key) {
                    LibraryProgressFilter.NOT_STARTED ->
                        !book.isFinished && (book.playProgress ?: 0f) <= 0f
                    LibraryProgressFilter.IN_PROGRESS ->
                        !book.isFinished && (book.playProgress ?: 0f) > 0f
                    LibraryProgressFilter.FINISHED -> book.isFinished
                    else -> false
                }
            }
        }
        LibrarySecondaryFilterType.EXPLICIT -> buildList {
            if (books.any { it.explicit == true }) add(LibraryExplicitFilter.EXPLICIT)
            if (books.any { it.explicit != true }) add(LibraryExplicitFilter.NOT_EXPLICIT)
        }
        else -> emptyList()
    }
    return if (type == LibrarySecondaryFilterType.PROGRESS || type == LibrarySecondaryFilterType.EXPLICIT) {
        values
    } else {
        values.distinctBy { it.lowercase(Locale.getDefault()) }
            .sortedWith(Collator.getInstance(Locale.getDefault()))
    }
}

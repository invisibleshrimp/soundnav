package se.soundnav.app.data.export

import se.soundnav.app.data.audiobookshelf.AudiobookshelfRepository
import se.soundnav.app.data.local.PlaylistOverlay
import se.soundnav.app.data.local.PlaylistOverlaySlot
import se.soundnav.app.data.local.PlaylistOverlayStore
import se.soundnav.app.data.network.NavidromeRepository
import se.soundnav.app.data.network.model.Song

data class ImportResult(
    val name: String,
    val restoredCount: Int,
    val skippedCount: Int,
    val playlistId: String? = null,
    val seriesId: String? = null,
)

class CollectionExportImportService(
    private val navidromeRepository: NavidromeRepository,
    private val audiobookshelfRepository: AudiobookshelfRepository,
    private val playlistOverlayStore: PlaylistOverlayStore,
) {

    suspend fun importPlaylist(document: SoundnavExportDocument): ImportResult {
        require(document.type == SoundnavExportType.Playlist) { "Not a playlist export" }

        val librarySongs = navidromeRepository.getLibrarySongs()
        val songsById = librarySongs.associateBy { it.id }
        val songsByTitleArtist = librarySongs.groupBy { titleArtistKey(it.displayTitle, it.artist) }

        val playlist = navidromeRepository.createPlaylist(document.name)
        val overlaySlots = mutableListOf<PlaylistOverlaySlot>()
        val matchedSongIds = mutableListOf<String>()

        for (item in document.items) {
            val song = matchSong(item, songsById, songsByTitleArtist)
            if (song != null) {
                matchedSongIds += song.id
                overlaySlots += PlaylistOverlaySlot.Matched(song.id)
            } else {
                overlaySlots += PlaylistOverlaySlot.Missing(
                    title = item.title,
                    artist = item.artist.orEmpty(),
                    album = item.album,
                )
            }
        }

        if (matchedSongIds.isNotEmpty()) {
            navidromeRepository.updatePlaylist(
                playlistId = playlist.id,
                songIdsToAdd = matchedSongIds,
            )
        }

        val hasMissing = overlaySlots.any { it is PlaylistOverlaySlot.Missing }
        if (hasMissing || overlaySlots.size != matchedSongIds.size) {
            playlistOverlayStore.save(
                PlaylistOverlay(
                    playlistId = playlist.id,
                    slots = overlaySlots,
                ),
            )
        }

        return ImportResult(
            name = document.name,
            restoredCount = matchedSongIds.size,
            skippedCount = document.items.size - matchedSongIds.size,
            playlistId = playlist.id,
        )
    }

    suspend fun importSeries(document: SoundnavExportDocument): ImportResult {
        require(document.type == SoundnavExportType.Series) { "Not a series export" }

        val books = audiobookshelfRepository.getBooks()
        val booksById = books.associateBy { it.id }
        val booksByTitleAuthor = books.groupBy { titleArtistKey(it.title, it.author) }

        val matchedBookIds = document.items.mapNotNull { item ->
            matchBook(item, booksById, booksByTitleAuthor)?.id
        }

        require(matchedBookIds.isNotEmpty()) { "No books could be matched" }

        audiobookshelfRepository.createSeries(document.name, matchedBookIds)

        val seriesId = audiobookshelfRepository.getSeries()
            .firstOrNull { it.name.equals(document.name, ignoreCase = true) }
            ?.id

        return ImportResult(
            name = document.name,
            restoredCount = matchedBookIds.size,
            skippedCount = document.items.size - matchedBookIds.size,
            seriesId = seriesId,
        )
    }

    private suspend fun matchSong(
        item: SoundnavExportItem,
        songsById: Map<String, Song>,
        songsByTitleArtist: Map<String, List<Song>>,
    ): Song? {
        val id = item.id?.trim().orEmpty()
        if (id.isNotBlank()) {
            songsById[id]?.let { return it }
        }
        songsByTitleArtist[titleArtistKey(item.title, item.artist)]?.firstOrNull()?.let { return it }
        return navidromeRepository.search(item.title)
            .firstOrNull { song ->
                titlesMatch(song.displayTitle, item.title) &&
                    artistsMatch(song.artist, item.artist)
            }
    }

    private fun matchBook(
        item: SoundnavExportItem,
        booksById: Map<String, se.soundnav.app.data.audiobookshelf.AbsBook>,
        booksByTitleAuthor: Map<String, List<se.soundnav.app.data.audiobookshelf.AbsBook>>,
    ): se.soundnav.app.data.audiobookshelf.AbsBook? {
        val id = item.id?.trim().orEmpty()
        if (id.isNotBlank()) {
            booksById[id]?.let { return it }
        }
        return booksByTitleAuthor[titleArtistKey(item.title, item.author)]?.firstOrNull()
            ?: booksByTitleAuthor.values.flatten()
                .firstOrNull { book ->
                    titlesMatch(book.title, item.title) &&
                        artistsMatch(book.author, item.author)
                }
    }

    private fun titleArtistKey(title: String, secondary: String?): String =
        "${normalize(title)}|${normalize(secondary.orEmpty())}"

    private fun normalize(value: String): String =
        value.trim().lowercase().replace(Regex("\\s+"), " ")

    private fun titlesMatch(left: String, right: String): Boolean =
        normalize(left) == normalize(right)

    private fun artistsMatch(left: String?, right: String?): Boolean {
        val a = normalize(left.orEmpty())
        val b = normalize(right.orEmpty())
        return a == b || a.isBlank() || b.isBlank()
    }
}

package se.soundnav.app.data.export

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import se.soundnav.app.data.audiobookshelf.AudiobookshelfRepository
import se.soundnav.app.data.local.MusicExclusions
import se.soundnav.app.data.local.PendingPlaylistTrack
import se.soundnav.app.data.local.YouTubeImportPreferences
import se.soundnav.app.data.network.YouTubePlaylistClient
import se.soundnav.app.data.network.youtubePlaylistUrl
import se.soundnav.app.data.network.model.Playlist
import se.soundnav.app.data.local.PlaylistOverlay
import se.soundnav.app.data.local.PlaylistOverlaySlot
import se.soundnav.app.data.local.PlaylistOverlayStore
import se.soundnav.app.data.network.NavidromeRepository

data class ImportResult(
    val name: String,
    val restoredCount: Int,
    val skippedCount: Int,
    val playlistId: String? = null,
    val seriesId: String? = null,
)

internal class CollectionExportImportService(
    private val navidromeRepository: NavidromeRepository,
    private val audiobookshelfRepository: AudiobookshelfRepository,
    private val playlistOverlayStore: PlaylistOverlayStore,
    private val youtubeClient: YouTubePlaylistClient,
    private val youtubePreferences: YouTubeImportPreferences,
    private val serverScope: () -> String?,
    private val musicExclusions: () -> MusicExclusions,
) {
    private val playlistChanges = Mutex()

    suspend fun importPlaylist(document: SoundnavExportDocument): ImportResult = playlistChanges.withLock {
        require(document.type == SoundnavExportType.Playlist) { "Not a playlist export" }
        val scope = requireNotNull(serverScope())
        val source = document.sourceUrl?.let(::youtubePlaylistUrl)
        val metadata = fetchYouTubeTracks(source)
        writePlaylist(document.name, document.items, source, metadata, scope)
    }

    suspend fun importYouTube(name: String, link: String, apiKey: String): ImportResult =
        playlistChanges.withLock {
            val scope = requireNotNull(serverScope())
            val source = youtubePlaylistUrl(link)
            val metadata = youtubeClient.tracks(source, apiKey)
            require(metadata.isNotEmpty()) { "No accessible YouTube items" }
            youtubePreferences.saveApiKey(apiKey)
            val items = metadata.keys.map { SoundnavExportItem(title = "", sourceKey = it) }
            writePlaylist(name, items, source, metadata, scope)
        }

    private suspend fun writePlaylist(
        name: String,
        items: List<SoundnavExportItem>,
        source: String?,
        metadata: Map<String, SoundnavExportItem>,
        scope: String,
    ): ImportResult {
        val matcher = PlaylistTrackMatcher(navidromeRepository.getLibrarySongs())
        val matches = items.map { item ->
            val toMatch = item.sourceKey?.let(metadata::get) ?: item.takeIf { it.sourceKey == null }
            toMatch?.let(matcher::match)
        }
        check(serverScope() == scope)
        val playlist = navidromeRepository.createPlaylist(name, expectedScope = scope)
        var overlay = PlaylistOverlay(
            playlistId = playlist.id,
            sourceUrl = source,
            slots = items.map { item ->
                PlaylistOverlaySlot.Missing(
                    title = item.title.takeIf { item.sourceKey == null }.orEmpty(),
                    artist = item.artist.takeIf { item.sourceKey == null }.orEmpty(),
                    album = item.album.takeIf { item.sourceKey == null },
                    sourceKey = item.sourceKey,
                )
            },
        )
        withContext(Dispatchers.IO) { playlistOverlayStore.save(overlay, scope) }
        val occurrences = mutableMapOf<String, Int>()
        val exclusions = musicExclusions()
        val pending = matches.mapIndexedNotNull { index, song ->
            if (song == null || exclusions.hides(song)) return@mapIndexedNotNull null
            val occurrence = occurrences.getOrDefault(song.id, 0) + 1
            occurrences[song.id] = occurrence
            index to PendingPlaylistTrack(song.id, occurrence)
        }
        val restored = try {
            overlay = appendMatches(playlist, overlay, pending, scope)
            overlay.slots.count { it is PlaylistOverlaySlot.Matched }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // The saved slots let the next detail refresh resume a partially imported playlist.
            withContext(Dispatchers.IO) {
                playlistOverlayStore.get(playlist.id, scope)?.slots
                    ?.count { it is PlaylistOverlaySlot.Matched } ?: 0
            }
        }
        return ImportResult(name, restored, items.size - restored, playlistId = playlist.id)
    }

    data class RefreshedPlaylist(
        val playlist: Playlist,
        val overlay: PlaylistOverlay?,
        val sourceTracks: Map<String, SoundnavExportItem> = emptyMap(),
        val retryFailed: Boolean = false,
    )

    suspend fun rematchPlaylist(playlist: Playlist): RefreshedPlaylist = playlistChanges.withLock {
        val scope = serverScope() ?: return@withLock RefreshedPlaylist(playlist, null)
        var overlay = withContext(Dispatchers.IO) { playlistOverlayStore.get(playlist.id, scope) }
        if (overlay == null || overlay.slots.none { it is PlaylistOverlaySlot.Missing }) {
            return@withLock RefreshedPlaylist(playlist, overlay)
        }
        var current = playlist
        var fetched = emptyMap<String, SoundnavExportItem>()
        var retryFailed = overlay.sourceUrl != null && youtubePreferences.apiKey().isNullOrBlank()
        try {
            val pending = overlay.slots.mapIndexedNotNull { index, slot ->
                (slot as? PlaylistOverlaySlot.Missing)?.pending?.let { index to it }
            }
            if (pending.isNotEmpty()) {
                val exclusions = musicExclusions()
                val eligible = if (exclusions.rules.isEmpty()) pending else {
                    val library = navidromeRepository.getLibrarySongs().associateBy { it.id }
                    pending.filter { (_, match) -> library[match.songId]?.let { !exclusions.hides(it) } == true }
                }
                overlay = appendMatches(current, overlay, eligible, scope)
                current = navidromeRepository.getPlaylist(current.id)
            }
            fetched = try {
                fetchYouTubeTracks(overlay.sourceUrl)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                retryFailed = true
                emptyMap()
            }
            val candidates = overlay.slots.mapIndexedNotNull { index, value ->
                val slot = value as? PlaylistOverlaySlot.Missing ?: return@mapIndexedNotNull null
                val item = if (slot.sourceKey != null) fetched[slot.sourceKey]
                    else SoundnavExportItem(title = slot.title, artist = slot.artist, album = slot.album)
                item?.let { index to it }
            }
            if (candidates.isNotEmpty()) {
                val matcher = PlaylistTrackMatcher(navidromeRepository.getLibrarySongs())
                val occurrences = current.entry.groupingBy { it.id }.eachCount().toMutableMap()
                val exclusions = musicExclusions()
                val matches = candidates.mapNotNull { (index, item) ->
                    val song = matcher.match(item)?.takeUnless(exclusions::hides) ?: return@mapNotNull null
                    val occurrence = occurrences.getOrDefault(song.id, 0) + 1
                    occurrences[song.id] = occurrence
                    index to PendingPlaylistTrack(song.id, occurrence)
                }
                if (matches.isNotEmpty()) {
                    overlay = appendMatches(current, overlay, matches, scope)
                    current = navidromeRepository.getPlaylist(current.id)
                }
            }
            check(serverScope() == scope)
            RefreshedPlaylist(current, overlay, fetched, retryFailed)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            RefreshedPlaylist(current, overlay, fetched, retryFailed = true)
        }
    }

    private suspend fun fetchYouTubeTracks(sourceUrl: String?): Map<String, SoundnavExportItem> {
        val key = youtubePreferences.apiKey()
        return if (sourceUrl != null && !key.isNullOrBlank()) {
            youtubeClient.tracks(sourceUrl, key)
        } else emptyMap()
    }

    private suspend fun appendMatches(
        playlist: Playlist,
        initial: PlaylistOverlay,
        matches: List<Pair<Int, PendingPlaylistTrack>>,
        scope: String,
    ): PlaylistOverlay {
        val knownCounts = playlist.entry.groupingBy { it.id }.eachCount().toMutableMap()
        var overlay = initial
        for (batch in matches.chunked(40)) {
            val byIndex = batch.toMap()
            overlay = overlay.copy(slots = overlay.slots.mapIndexed { index, slot ->
                val match = byIndex[index]
                if (slot is PlaylistOverlaySlot.Missing && match != null) slot.copy(pending = match) else slot
            })
            withContext(Dispatchers.IO) { playlistOverlayStore.save(overlay, scope) }
            val toAppend = tracksToAppend(batch.map { it.second }, knownCounts)
            check(serverScope() == scope)
            if (toAppend.isNotEmpty()) {
                navidromeRepository.updatePlaylist(playlistId = playlist.id, songIdsToAdd = toAppend,
                    expectedScope = scope)
                toAppend.forEach { id -> knownCounts[id] = knownCounts.getOrDefault(id, 0) + 1 }
            }
            overlay = overlay.copy(slots = overlay.slots.mapIndexed { index, slot ->
                byIndex[index]?.let { PlaylistOverlaySlot.Matched(it.songId) } ?: slot
            })
            withContext(Dispatchers.IO) { playlistOverlayStore.save(overlay, scope) }
        }
        return overlay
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

internal fun tracksToAppend(
    pending: List<PendingPlaylistTrack>,
    serverCounts: Map<String, Int>,
): List<String> = pending.mapNotNull { match ->
    match.songId.takeIf { serverCounts.getOrDefault(it, 0) < match.serverOccurrence }
}

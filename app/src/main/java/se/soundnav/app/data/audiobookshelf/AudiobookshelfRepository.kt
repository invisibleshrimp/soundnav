package se.soundnav.app.data.audiobookshelf

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import se.soundnav.app.data.local.AudiobookshelfCredentials
import se.soundnav.app.data.sync.RemoteAudiobookProgress
import se.soundnav.app.data.local.progressScope
import se.soundnav.app.data.local.AudiobookshelfCredentialsStore
import se.soundnav.app.data.network.CastServerUrlPreference
import se.soundnav.app.data.network.resolveCastBaseUrl
import se.soundnav.app.data.network.model.Song
import java.math.BigDecimal
import java.util.Base64
import java.util.concurrent.TimeUnit
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

@Serializable
data class AbsBook(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val author: String? = null,
    val narrator: String? = null,
    val coverUrl: String? = null,
    /** Series sequence when loaded as part of a series (e.g. "1", "1.5"). */
    val sequence: String? = null,
    /** Audiobookshelf series IDs attached to this book. */
    val seriesIds: Set<String> = emptySet(),
    /** Series names attached to this book (for filtering). */
    val seriesNames: Set<String> = emptySet(),
    /** Audiobookshelf author IDs attached to this book. */
    val authorIds: Set<String> = emptySet(),
    /** Playback completion from Audiobookshelf, normalized to `0f..1f`. */
    val playProgress: Float? = null,
    /** Absolute playback position from Audiobookshelf, in seconds. */
    val currentTimeSeconds: Double? = null,
    /** Whether Audiobookshelf reports this book as completed. */
    val isFinished: Boolean = false,
    /** Total playback duration in seconds, used for weighted series progress. */
    val durationSeconds: Double? = null,
    /** Total item size in bytes, when provided by Audiobookshelf. */
    val sizeBytes: Long? = null,
    /** Primary language from Audiobookshelf metadata. */
    val language: String? = null,
    /** Tags from Audiobookshelf metadata. */
    val tags: List<String> = emptyList(),
    /** Whether Audiobookshelf marks this title as explicit. */
    val explicit: Boolean? = null,
    /** Epoch millis when the item was added to Audiobookshelf. */
    val addedAtMs: Long? = null,
    /** Published / release year from Audiobookshelf metadata. */
    val publishedYear: Int? = null,
    val progressUpdatedAt: Long? = null,
)

@Serializable
data class AbsSeries(
    val id: String,
    val name: String,
    val bookCount: Int = 0,
    val coverUrl: String? = null,
    /** Library-item IDs supplied by the series endpoint, when available. */
    val bookIds: Set<String> = emptySet(),
    /** Aggregate playback completion of this series, normalized to `0f..1f`. */
    val playProgress: Float? = null,
    /** Sum of known member-book time remaining, in seconds. */
    val remainingTimeSeconds: Double? = null,
    /** Whether every book in this series is completed. */
    val isFinished: Boolean = false,
)

data class AbsCollection(
    val id: String,
    val name: String,
    val description: String? = null,
    val bookCount: Int = 0,
    val coverUrl: String? = null,
    /** Library-item IDs supplied by the collection list endpoint, when available. */
    val bookIds: Set<String> = emptySet(),
)

@Serializable
data class AbsAuthor(
    val id: String,
    val name: String,
    val bookCount: Int = 0,
    val imageUrl: String? = null,
)

data class AbsAuthorContent(
    val books: List<AbsBook>,
    val series: List<AbsSeries>,
)

data class AbsLibrary(
    val id: String,
    val name: String,
    val mediaType: String,
)

data class AbsListeningItemStat(
    val id: String,
    val title: String,
    val author: String?,
    val timeListeningSeconds: Long,
)

data class AbsListeningSessionStat(
    val id: String,
    val title: String,
    val author: String?,
    val date: String?,
    val timeListeningSeconds: Long,
    val mediaPlayer: String?,
)

data class AbsPlaybackSession(
    val id: String,
    val bookId: String,
)

data class AbsListeningStats(
    val totalTimeSeconds: Long,
    val todaySeconds: Long,
    /** Per calendar day (`YYYY-MM-DD`) listening totals in seconds. */
    val daysSeconds: Map<String, Long>,
    /** Lifetime totals keyed by English weekday name (all Mondays ever, etc.). */
    val dayOfWeekSeconds: Map<String, Long>,
    val topItems: List<AbsListeningItemStat>,
    val recentSessions: List<AbsListeningSessionStat>,
)

data class AudiobookStartPosition(
    val trackIndex: Int,
    val positionMs: Long,
)

@Serializable
data class AbsChapter(
    val title: String,
    val startSeconds: Double,
    val endSeconds: Double? = null,
)

data class AbsBookmark(
    val libraryItemId: String,
    val title: String,
    val timeSeconds: Double,
    val createdAtMs: Long? = null,
)

data class AbsBookPlayback(
    val book: AbsBook,
    val tracks: List<Song>,
)

@Serializable
data class AbsBookDetail(
    val book: AbsBook,
    val description: String? = null,
    val series: String? = null,
    val genres: List<String> = emptyList(),
    val publishedYear: String? = null,
    val chapters: List<AbsChapter> = emptyList(),
)

/**
 * Maps an ABS book-level resume position onto the individual audio files submitted to playback.
 * Completed books deliberately start over.
 */
fun AbsBook.resumeStartPosition(tracks: List<Song>): AudiobookStartPosition {
    if (isFinished || tracks.isEmpty()) return AudiobookStartPosition(0, 0L)
    val resumeSeconds = currentTimeSeconds
        ?: playProgress?.let { progress -> durationSeconds?.times(progress) }
        ?: return AudiobookStartPosition(0, 0L)
    var remainingSeconds = resumeSeconds.coerceAtLeast(0.0)
    tracks.forEachIndexed { index, track ->
        val duration = track.duration?.toDouble()?.takeIf { it > 0.0 }
        if (duration == null) {
            // Missing duration used to reset the whole book to 0:0 — that can wipe hours.
            // Prefer starting at this track rather than rewinding to the beginning.
            return AudiobookStartPosition(trackIndex = index, positionMs = 0L)
        }
        if (remainingSeconds < duration || index == tracks.lastIndex) {
            return AudiobookStartPosition(
                trackIndex = index,
                positionMs = (remainingSeconds.coerceAtMost(duration) * 1_000).toLong(),
            )
        }
        remainingSeconds -= duration
    }
    return AudiobookStartPosition(0, 0L)
}

class AudiobookshelfException(message: String, val statusCode: Int? = null) : Exception(message)

/** This install as reported to Audiobookshelf in playback sessions. */
data class AbsClientDevice(
    val deviceId: String,
    val manufacturer: String? = null,
    val model: String? = null,
    val clientVersion: String? = null,
)

/** A listening session as listed by `/api/me/listening-sessions`. */
data class AbsListeningSessionSummary(
    val id: String,
    val bookId: String,
    val title: String,
    val author: String?,
    val updatedAtMs: Long?,
    val deviceId: String?,
    val deviceLabel: String?,
)

class AudiobookshelfRepository(
    private val credentialsStore: AudiobookshelfCredentialsStore,
    private val observeProgress: (String, String, RemoteAudiobookProgress) -> Unit = { _, _, _ -> },
    private val clientDevice: () -> AbsClientDevice? = { null },
) {
    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(40, TimeUnit.SECONDS)
        .build()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun authenticatedAudioPath(path: String): String? {
        if (!path.startsWith("/") || path.startsWith("//")) return null
        val stored = credentialsStore.getCredentials() ?: return null
        // Downloads run in the background; renew an expiring ABS 3.x token first (falls back to the stored one).
        val creds = runCatching { freshCredentials(stored) }.getOrDefault(stored)
        return (creds.serverUrl.trimEnd('/') + path).toHttpUrlOrNull()?.newBuilder()
            ?.addQueryParameter("token", creds.token)?.build()?.toString()
    }

    fun hasConfiguredBackend(): Boolean = credentialsStore.hasCredentials()

    /**
     * A valid token for an audiobook stream URL on this account's server (any of its addresses), renewed
     * when it is about to expire; null for other URLs or when no token can be had. Background thread only.
     */
    fun streamToken(url: String): String? {
        val creds = credentialsStore.getCredentials() ?: return null
        val bases = listOfNotNull(creds.serverUrl, creds.internalUrl, creds.externalUrl).map { it.trimEnd('/') + "/" }
        if (bases.none { url.startsWith(it) }) return null
        return runCatching { freshCredentials(creds).token }.getOrNull()
    }

    suspend fun loginAndSave(
        serverUrl: String,
        username: String,
        password: String,
    ): AudiobookshelfCredentials = withContext(Dispatchers.IO) {
        val base = normalizeUrl(serverUrl)
        val body = json.encodeToString(
            AbsLoginRequest.serializer(),
            AbsLoginRequest(username = username.trim(), password = password),
        )
        val request = Request.Builder()
            .url("$base/login")
            .header("Content-Type", "application/json")
            // ABS 2.26+/3.x then also returns a refresh token in the body; older servers ignore the header.
            .header("x-return-tokens", "true")
            .post(body.toRequestBody(JSON_MEDIA))
            .build()
        http.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw AudiobookshelfException(
                    when (response.code) {
                        401 -> "Invalid username or password"
                        else -> "Login failed (${response.code})"
                    },
                )
            }
            val root = json.parseToJsonElement(text).jsonObject
            root["user"]?.jsonObject
                ?: throw AudiobookshelfException("Login response missing user")
            // accessToken on ABS 2.26+/3.x, the old never-expiring user token on older servers.
            val (token, refreshToken) = AbsTokens.fromLoginResponse(root)
                ?: throw AudiobookshelfException("Login response missing token")
            val libraries = fetchLibraries(base, token)
            val bookLibrary = libraries.firstOrNull { it.mediaType.equals("book", ignoreCase = true) }
                ?: libraries.firstOrNull()
                ?: throw AudiobookshelfException("No Audiobookshelf libraries found")
            val defaultId = root["userDefaultLibraryId"]?.jsonPrimitive?.contentOrNull
            val libraryId = libraries.firstOrNull { it.id == defaultId && it.mediaType.equals("book", true) }?.id
                ?: bookLibrary.id
            val credentials = AudiobookshelfCredentials(
                serverUrl = base,
                username = username.trim(),
                password = password,
                token = token,
                libraryId = libraryId,
            )
            val existing = credentialsStore.getCredentials()
            credentialsStore.saveCredentials(
                serverUrl = credentials.serverUrl,
                username = credentials.username,
                password = credentials.password,
                token = credentials.token,
                libraryId = credentials.libraryId,
                serverName = existing?.serverName,
                internalUrl = existing?.internalUrl,
                externalUrl = existing?.externalUrl,
                refreshToken = refreshToken,
            )
            credentials
        }
    }

    suspend fun getBooks(): List<AbsBook> = withContext(Dispatchers.IO) {
        val creds = requireCredentials()
        val results = collectAbsPages(keySelector = AbsBook::id) { page, limit ->
            val root = getJson(
                creds,
                "/api/libraries/${creds.libraryId}/items?limit=$limit&page=$page&sort=media.metadata.title&minified=1&include=progress",
            )
            AbsPage(
                items = root["results"]?.jsonArray.orEmpty().mapNotNull { parseBook(it, creds) },
                total = root["total"]?.jsonPrimitive?.intOrNull,
            )
        }
        withServerProgress(results, creds)
    }

    suspend fun getBooksPage(page: Int, limit: Int): List<AbsBook> = withContext(Dispatchers.IO) {
        if (limit <= 0) return@withContext emptyList()
        val creds = requireCredentials()
        val root = getJson(
            creds,
            "/api/libraries/${creds.libraryId}/items?limit=$limit&page=${page.coerceAtLeast(0)}&sort=media.metadata.title&minified=1&include=progress",
        )
        val books = root["results"]?.jsonArray.orEmpty().mapNotNull { parseBook(it, creds) }
        withServerProgress(books, creds)
    }

    /** Most recently added books in the configured library. */
    suspend fun getRecentlyAddedBooks(limit: Int = 20): List<AbsBook> = withContext(Dispatchers.IO) {
        val creds = requireCredentials()
        val books = getJson(
            creds,
            "/api/libraries/${creds.libraryId}/items?limit=$limit&page=0&sort=addedAt&desc=1&minified=1&include=progress",
        )["results"]?.jsonArray.orEmpty().mapNotNull { parseBook(it, creds) }
        withServerProgress(books, creds)
    }

    /**
     * Searches the configured library's books. Audiobookshelf's library-item endpoint is
     * consistently available across supported server versions, so filtering its results keeps
     * search compatible even when the optional server-side search endpoint is unavailable.
     */
    suspend fun searchBooks(query: String): List<AbsBook> {
        val normalizedQuery = query.trim()
        if (normalizedQuery.isBlank()) return emptyList()
        return getBooks().filter { book ->
            listOfNotNull(book.title, book.subtitle, book.author, book.narrator)
                .any { it.contains(normalizedQuery, ignoreCase = true) }
        }
    }

    suspend fun getSeries(): List<AbsSeries> = withContext(Dispatchers.IO) {
        val creds = requireCredentials()
        val results = collectAbsPages(keySelector = AbsSeries::id) { page, limit ->
            val root = getJson(
                creds,
                "/api/libraries/${creds.libraryId}/series?limit=$limit&page=$page&minified=1",
            )
            AbsPage(
                items = root["results"]?.jsonArray.orEmpty().mapNotNull { parseSeries(it, creds) },
                total = root["total"]?.jsonPrimitive?.intOrNull,
            )
        }
        val books = getBooks()
        val booksBySeriesId = books
            .flatMap { book -> book.seriesIds.map { seriesId -> seriesId to book } }
            .groupBy({ it.first }, { it.second })
        val booksById = books.associateBy { it.id }
        results.map { series ->
            series.withAggregatedProgress(
                metadataBooks = booksBySeriesId[series.id].orEmpty(),
                booksById = booksById,
            )
        }
    }

    /** Most recently added series in the configured library. */
    suspend fun getRecentlyAddedSeries(limit: Int = 20): List<AbsSeries> = withContext(Dispatchers.IO) {
        val creds = requireCredentials()
        val series = getJson(
            creds,
            "/api/libraries/${creds.libraryId}/series?limit=$limit&page=0&sort=addedAt&desc=1&minified=1",
        )["results"]?.jsonArray.orEmpty().mapNotNull { parseSeries(it, creds) }
        val books = getBooks()
        val booksBySeriesId = books
            .flatMap { book -> book.seriesIds.map { seriesId -> seriesId to book } }
            .groupBy({ it.first }, { it.second })
        val booksById = books.associateBy { it.id }
        series.map { item ->
            item.withAggregatedProgress(
                metadataBooks = booksBySeriesId[item.id].orEmpty(),
                booksById = booksById,
            )
        }
    }

    suspend fun getCollections(): List<AbsCollection> = withContext(Dispatchers.IO) {
        val creds = requireCredentials()
        collectAbsPages(keySelector = AbsCollection::id) { page, limit ->
            val root = getJson(
                creds,
                "/api/libraries/${creds.libraryId}/collections?limit=$limit&page=$page&minified=1",
            )
            AbsPage(
                items = root["results"]?.jsonArray.orEmpty().mapNotNull { parseCollection(it, creds) },
                total = root["total"]?.jsonPrimitive?.intOrNull,
            )
        }
    }

    suspend fun getAuthors(): List<AbsAuthor> = withContext(Dispatchers.IO) {
        val creds = requireCredentials()
        val root = getJson(creds, "/api/libraries/${creds.libraryId}/authors")
        root["authors"]?.jsonArray.orEmpty().mapNotNull { parseAuthor(it, creds) }
    }

    /** Authors most recently added to the configured library. */
    suspend fun getNewestAuthors(limit: Int = 20): List<AbsAuthor> = withContext(Dispatchers.IO) {
        val creds = requireCredentials()
        val root = getJson(creds, "/api/libraries/${creds.libraryId}/authors")
        root["authors"]?.jsonArray.orEmpty()
            .mapNotNull { element ->
                val author = parseAuthor(element, creds) ?: return@mapNotNull null
                val addedAt = (element as? JsonObject)
                    ?.get("addedAt")
                    ?.jsonPrimitive
                    ?.longOrNull
                    ?: 0L
                author to addedAt
            }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }

    suspend fun getLibraries(bookOnly: Boolean = true): List<AbsLibrary> = withContext(Dispatchers.IO) {
        val creds = requireCredentials()
        fetchLibraries(creds)
            .map { AbsLibrary(id = it.id, name = it.name, mediaType = it.mediaType) }
            .let { list ->
                if (bookOnly) list.filter { it.mediaType.equals("book", ignoreCase = true) }
                else list
            }
    }

    fun currentLibraryId(): String? = credentialsStore.getCredentials()?.libraryId

    suspend fun setLibraryId(libraryId: String) = withContext(Dispatchers.IO) {
        val creds = requireCredentials()
        val libraries = fetchLibraries(creds)
        val match = libraries.firstOrNull { it.id == libraryId }
            ?: throw AudiobookshelfException("Library not found")
        credentialsStore.updateLibraryId(match.id)
    }

    /**
     * Books belonging to [seriesId], ordered by series sequence when available.
     */
    suspend fun getSeriesBooks(seriesId: String): List<AbsBook> = withContext(Dispatchers.IO) {
        val creds = requireCredentials()
        val encodedId = Base64.getEncoder().encodeToString(seriesId.toByteArray(StandardCharsets.UTF_8))
        val filter = URLEncoder.encode("series.$encodedId", StandardCharsets.UTF_8.name())
        val results = collectAbsPages(keySelector = AbsBook::id) { page, limit ->
            val root = getJson(
                creds,
                "/api/libraries/${creds.libraryId}/items?limit=$limit&page=$page&filter=$filter&minified=0&include=progress",
            )
            AbsPage(
                items = root["results"]?.jsonArray.orEmpty()
                    .mapNotNull { parseBook(it, creds, targetSeriesId = seriesId) },
                total = root["total"]?.jsonPrimitive?.intOrNull,
            )
        }
        withServerProgress(results, creds)
            .sortedWith(
                compareBy<AbsBook>(
                    { sequenceSortKey(it.sequence) == null },
                    { sequenceSortKey(it.sequence) },
                    { it.title.lowercase() },
                ),
            )
    }

    /** Fetch the expanded item once; load authoritative user progress alongside it. */
    suspend fun getBookPlayback(bookId: String): AbsBookPlayback = withContext(Dispatchers.IO) {
        val creds = requireCredentials()
        coroutineScope {
            val progressRequest = async {
                runCatching { getUserProgress(creds) }.getOrNull()
            }
            val root = getJson(creds, "/api/items/$bookId?expanded=1")
            val book = parseBook(root, creds)
                ?: throw AudiobookshelfException("Book details are unavailable")
            val tracks = bookTracksFromItem(bookId, root, creds)
            val progress = progressRequest.await()
            if (progress != null) observeProgress(creds.progressScope(), bookId,
                progress[bookId]?.remote() ?: RemoteAudiobookProgress(exists = false))
            AbsBookPlayback(
                book = withServerProgress(listOf(book), progress.orEmpty()).first(),
                tracks = tracks,
            )
        }
    }

    /**
     * Resolves playable tracks for a library item. Stream URLs are placed in [Song.path];
     * cover URLs are absolute in [Song.coverArt].
     */
    suspend fun getBookTracks(bookId: String): List<Song> = withContext(Dispatchers.IO) {
        val creds = requireCredentials()
        bookTracksFromItem(bookId, getJson(creds, "/api/items/$bookId?expanded=1"), creds)
    }

    private fun bookTracksFromItem(
        bookId: String,
        root: JsonObject,
        creds: AudiobookshelfCredentials,
    ): List<Song> {
        val media = root["media"]?.jsonObject
        val metadata = media?.get("metadata")?.jsonObject
        val bookTitle = metadata?.get("title")?.jsonPrimitive?.contentOrNull
            ?: root["media"]?.jsonObject?.get("metadata")?.jsonObject
                ?.get("title")?.jsonPrimitive?.contentOrNull
            ?: "Audiobook"
        val author = metadata?.get("authors")?.let(::namesFromArray)
            ?: metadata?.get("authorName")?.jsonPrimitive?.contentOrNull
        val coverUrl = "${creds.serverUrl}/api/items/$bookId/cover?token=${creds.token}"

        val audioFiles = media?.get("audioFiles")?.jsonArray.orEmpty()
        if (audioFiles.isNotEmpty()) {
            return audioFiles.mapIndexedNotNull { index, element ->
                val obj = element as? JsonObject ?: return@mapIndexedNotNull null
                val ino = obj["ino"]?.jsonPrimitive?.contentOrNull ?: return@mapIndexedNotNull null
                val excludeFlag = obj["exclude"]?.jsonPrimitive?.booleanOrNull == true
                val indexNum = obj["index"]?.jsonPrimitive?.intOrNull
                if (excludeFlag || (indexNum != null && indexNum < 0)) return@mapIndexedNotNull null
                val meta = obj["metaTags"]?.jsonObject
                val trackTitle = meta?.get("tagTitle")?.jsonPrimitive?.contentOrNull
                    ?: obj["metadata"]?.jsonObject?.get("filename")?.jsonPrimitive?.contentOrNull
                    ?: "${bookTitle.trim()} · ${index + 1}"
                val duration = obj["duration"]?.jsonPrimitive?.doubleOrNull?.toInt()
                    ?: obj["duration"]?.jsonPrimitive?.intOrNull
                Song(
                    id = absTrackId(bookId, ino),
                    title = trackTitle,
                    artist = author,
                    album = bookTitle,
                    duration = duration,
                    coverArt = coverUrl,
                    path = "${creds.serverUrl}/api/items/$bookId/file/$ino?token=${creds.token}",
                )
            }.ifEmpty {
                throw AudiobookshelfException("No playable audio files in this book")
            }
        }

        // Fallback: open a direct-play session and use contentUrl tracks.
        val session = postJson(
            creds,
            "/api/items/$bookId/play",
            """{"forceDirectPlay":true,"mediaPlayer":"soundnav","deviceInfo":${deviceInfoJson()}}""",
        )
        val tracks = session["audioTracks"]?.jsonArray.orEmpty()
        if (tracks.isEmpty()) {
            throw AudiobookshelfException("No playable audio tracks in this book")
        }
        return tracks.mapIndexed { index, element ->
            val obj = element as? JsonObject ?: return@mapIndexed Song(
                id = absTrackId(bookId, index.toString()),
                title = "$bookTitle · ${index + 1}",
                artist = author,
                album = bookTitle,
                coverArt = coverUrl,
            )
            val contentUrl = obj["contentUrl"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val absolute = when {
                contentUrl.startsWith("http://") || contentUrl.startsWith("https://") -> contentUrl
                contentUrl.startsWith("/") -> "${creds.serverUrl}$contentUrl"
                else -> "${creds.serverUrl}/$contentUrl"
            }
            val withToken = if (absolute.contains("token=")) {
                absolute
            } else {
                absolute + (if (absolute.contains("?")) "&" else "?") + "token=${creds.token}"
            }
            val title = obj["title"]?.jsonPrimitive?.contentOrNull
                ?: "$bookTitle · ${index + 1}"
            val duration = obj["duration"]?.jsonPrimitive?.doubleOrNull?.toInt()
                ?: obj["duration"]?.jsonPrimitive?.intOrNull
            Song(
                id = absTrackId(bookId, obj["index"]?.jsonPrimitive?.contentOrNull ?: index.toString()),
                title = title,
                artist = author,
                album = bookTitle,
                duration = duration,
                coverArt = coverUrl,
                path = withToken,
            )
        }
    }

    /**
     * Loads the expanded ABS item payload used by the book details page. The standard library
     * listing is intentionally minified and does not reliably include these metadata fields.
     */
    suspend fun getBookDetail(bookId: String): AbsBookDetail = withContext(Dispatchers.IO) {
        val creds = requireCredentials()
        val root = getJson(creds, "/api/items/$bookId?expanded=1")
        val book = parseBook(root, creds)
            ?: throw AudiobookshelfException("Book details are unavailable")
        val media = root["media"]?.jsonObject
        val metadata = media?.get("metadata")?.jsonObject
        val description = metadata?.get("description")?.jsonPrimitive?.contentOrNull
            ?: metadata?.get("summary")?.jsonPrimitive?.contentOrNull
        val series = seriesFromBookMetadata(metadata)
            .joinToString(", ") { membership ->
                membership.sequence?.takeIf { it.isNotBlank() }?.let { "${membership.name} #$it" }
                    ?: membership.name
            }
            .takeIf { it.isNotBlank() }
        val chapters = media?.get("chapters")?.jsonArray.orEmpty().mapIndexedNotNull { index, item ->
            val chapter = item as? JsonObject ?: return@mapIndexedNotNull null
            val start = chapter["start"]?.jsonPrimitive?.doubleOrNull
                ?: chapter["startTime"]?.jsonPrimitive?.doubleOrNull
                ?: return@mapIndexedNotNull null
            AbsChapter(
                title = chapter["title"]?.jsonPrimitive?.contentOrNull
                    ?: "Chapter ${index + 1}",
                startSeconds = start,
                endSeconds = chapter["end"]?.jsonPrimitive?.doubleOrNull
                    ?: chapter["endTime"]?.jsonPrimitive?.doubleOrNull,
            )
        }
        AbsBookDetail(
            book = withServerProgress(listOf(book), creds).first(),
            description = description?.takeIf { it.isNotBlank() },
            series = series,
            genres = stringValuesFromArray(metadata?.get("genres")),
            publishedYear = metadata?.get("publishedYear")?.jsonPrimitive?.contentOrNull
                ?: metadata?.get("publishYear")?.jsonPrimitive?.contentOrNull,
            chapters = chapters,
        )
    }

    fun isAbsTrackId(id: String): Boolean {
        // Tracks are "abs:{bookId}:{ino}". Exclude browse ids like abs:book: / abs:series:.
        if (!id.startsWith(ABS_TRACK_PREFIX)) return false
        if (id.startsWith("abs:book:") || id.startsWith("abs:series:")) return false
        val rest = id.removePrefix(ABS_TRACK_PREFIX)
        return rest.contains(':') && !rest.startsWith("book:") && !rest.startsWith("series:")
    }

    fun bookIdFromTrackId(trackId: String): String? {
        if (!isAbsTrackId(trackId)) return null
        val rest = trackId.removePrefix(ABS_TRACK_PREFIX)
        val sep = rest.indexOf(':')
        return if (sep <= 0) null else rest.substring(0, sep)
    }

    fun coverUrlForItem(itemId: String, baseUrlOverride: String? = null): String? {
        val creds = credentialsStore.getCredentials() ?: return null
        val base = baseUrlOverride?.takeIf { it.isNotBlank() } ?: creds.serverUrl
        return "$base/api/items/$itemId/cover?token=${creds.token}"
    }

    fun castBaseUrl(preference: CastServerUrlPreference): String? {
        val creds = credentialsStore.getCredentials() ?: return null
        return resolveCastBaseUrl(
            creds.serverUrl,
            creds.internalUrl,
            creds.externalUrl,
            preference,
        )
    }

    suspend fun getBookmarksForBook(bookId: String): List<AbsBookmark> = withContext(Dispatchers.IO) {
        val creds = requireCredentials()
        runCatching {
            parseBookmarksResponse(getJson(creds, "/api/me/bookmarks/$bookId"), bookId)
        }.getOrElse {
            parseBookmarksResponse(getJson(creds, "/api/me/bookmarks"), bookId)
                .filter { it.libraryItemId == bookId }
        }
    }

    suspend fun createBookmark(
        bookId: String,
        timeSeconds: Double,
        title: String,
    ): AbsBookmark = withContext(Dispatchers.IO) {
        val creds = requireCredentials()
        val body = buildJsonObject {
            put("time", timeSeconds.toBookmarkTimeKey())
            put("title", title)
        }.toString()
        val root = postJson(creds, "/api/me/item/$bookId/bookmark", body)
        root.toAbsBookmark(bookId) ?: AbsBookmark(
            libraryItemId = bookId,
            title = title,
            timeSeconds = timeSeconds.toBookmarkTimeKey().toDouble(),
        )
    }

    suspend fun deleteBookmark(bookId: String, timeSeconds: Double) = withContext(Dispatchers.IO) {
        val creds = requireCredentials()
        deleteRequest(creds, "/api/me/item/$bookId/bookmark/${timeSeconds.toBookmarkTimeKey()}")
    }

    suspend fun getCollectionBooks(collectionId: String): List<AbsBook> = withContext(Dispatchers.IO) {
        val creds = requireCredentials()
        val root = getJson(creds, "/api/collections/$collectionId")
        val books = root["books"]?.jsonArray
            ?: root["libraryItems"]?.jsonArray
            ?: JsonArray(emptyList())
        withServerProgress(books.mapNotNull { parseBook(it, creds) }, creds)
    }

    /**
     * Returns the books and series for an author in the configured library.
     *
     * The author-list endpoint does not consistently expose its library item IDs across
     * Audiobookshelf server versions, so resolve membership from normalized book metadata.
     */
    suspend fun resolveAuthorImageUrl(authorId: String): String? = withContext(Dispatchers.IO) {
        val creds = credentialsStore.getCredentials() ?: return@withContext null
        "${creds.serverUrl}/api/authors/$authorId/image?token=${creds.token}"
    }

    suspend fun getAuthorContent(authorId: String, authorName: String): AbsAuthorContent = withContext(Dispatchers.IO) {
        val books = getBooks().filter { book ->
            authorId in book.authorIds ||
                book.author
                    ?.split(',')
                    ?.any { it.trim().equals(authorName, ignoreCase = true) } == true
        }
        val seriesIds = books.flatMapTo(mutableSetOf()) { it.seriesIds }
        AbsAuthorContent(
            books = books,
            series = getSeries().filter { it.id in seriesIds },
        )
    }

    suspend fun setBookFinished(bookId: String, finished: Boolean) = withContext(Dispatchers.IO) {
        val creds = requireCredentials()
        val body = if (finished) {
            """{"isFinished":true}"""
        } else {
            """{"isFinished":false,"progress":0,"currentTime":0}"""
        }
        patchJson(creds, "/api/me/progress/$bookId", body)
        Unit
    }

    suspend fun getRemoteProgress(bookId: String, expectedScope: String): RemoteAudiobookProgress = withContext(Dispatchers.IO) {
        val creds = requireCredentials(expectedScope)
        try {
            val root = getJson(creds, "/api/me/progress/$bookId")
            val time = root["currentTime"]?.jsonPrimitive?.doubleOrNull ?: 0.0
            val duration = root["duration"]?.jsonPrimitive?.doubleOrNull ?: 0.0
            RemoteAudiobookProgress(time,
                root["isFinished"]?.jsonPrimitive?.booleanOrNull == true || (duration > 0.0 && time / duration >= FINISHED_PROGRESS_THRESHOLD),
                root["lastUpdate"]?.jsonPrimitive?.longOrNull)
        } catch (error: AudiobookshelfException) {
            if (error.statusCode != 404) throw error
            getUserProgress(creds)[bookId]?.remote() ?: RemoteAudiobookProgress(exists = false)
        }
    }

    suspend fun reportProgress(
        bookId: String,
        currentTimeSeconds: Double,
        durationSeconds: Double,
        expectedScope: String? = null,
    ) = withContext(Dispatchers.IO) {
        val creds = requireCredentials()
        check(expectedScope == null || creds.progressScope() == expectedScope) { "Audiobook account changed" }
        val normalizedDuration = durationSeconds.coerceAtLeast(0.0)
        val currentTime = currentTimeSeconds.coerceIn(0.0, normalizedDuration)
        val progress = if (normalizedDuration > 0) {
            (currentTime / normalizedDuration).coerceIn(0.0, 1.0)
        } else {
            0.0
        }
        val isFinished = progress >= FINISHED_PROGRESS_THRESHOLD
        patchJson(
            creds,
            "/api/me/progress/$bookId",
            """{"isFinished":$isFinished,"duration":$normalizedDuration,"progress":$progress,"currentTime":$currentTime}""",
        )
        Unit
    }

    /**
     * Opens an Audiobookshelf playback session. Listening-stats (`days` / `today`) are derived from
     * sessions, not from [reportProgress], so clients must sync sessions while playing.
     */
    suspend fun openListeningSession(bookId: String, expectedScope: String? = null): AbsPlaybackSession = withContext(Dispatchers.IO) {
        val creds = requireCredentials(expectedScope)
        val session = postJson(
            creds,
            "/api/items/$bookId/play",
            """{"mediaPlayer":"soundnav","deviceInfo":${deviceInfoJson()}}""",
        )
        val id = session["id"]?.jsonPrimitive?.contentOrNull
            ?: throw AudiobookshelfException("Audiobookshelf play session id missing")
        AbsPlaybackSession(id = id, bookId = bookId)
    }

    /** Identifies this install in ABS sessions so other devices can tell where a book was played. */
    private fun deviceInfoJson(): String {
        val device = clientDevice()
        return buildJsonObject {
            put("clientName", "Soundnav")
            put("deviceId", device?.deviceId ?: LEGACY_DEVICE_ID)
            device?.manufacturer?.takeIf { it.isNotBlank() }?.let { put("manufacturer", it) }
            device?.model?.takeIf { it.isNotBlank() }?.let { put("model", it) }
            device?.clientVersion?.takeIf { it.isNotBlank() }?.let { put("clientVersion", it) }
        }.toString()
    }

    /** The user's most recently updated listening session on any device, or null. */
    suspend fun getLatestListeningSession(): AbsListeningSessionSummary? = withContext(Dispatchers.IO) {
        val creds = requireCredentials()
        val session = getJson(creds, "/api/me/listening-sessions?itemsPerPage=1&page=0")["sessions"]
            ?.let { it as? JsonArray }?.firstOrNull() as? JsonObject ?: return@withContext null
        val mediaType = session["mediaType"]?.jsonPrimitive?.contentOrNull
        if (mediaType != null && mediaType != "book") return@withContext null
        val bookId = session["libraryItemId"]?.jsonPrimitive?.contentOrNull?.ifBlank { null }
            ?: return@withContext null
        val device = session["deviceInfo"] as? JsonObject
        fun deviceField(name: String) = device?.get(name)?.let { it as? JsonPrimitive }?.contentOrNull?.trim().orEmpty()
        val manufacturer = deviceField("manufacturer")
        val model = deviceField("model")
        val label = when {
            model.isNotBlank() && manufacturer.isNotBlank() && !model.startsWith(manufacturer, ignoreCase = true) ->
                "${manufacturer.replaceFirstChar { it.uppercase() }} $model"
            model.isNotBlank() -> model
            deviceField("browserName").isNotBlank() ->
                listOf(deviceField("browserName"), deviceField("osName")).filter { it.isNotBlank() }.joinToString(" · ")
            else -> deviceField("clientName").ifBlank { deviceField("osName") }
        }
        AbsListeningSessionSummary(
            id = session["id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            bookId = bookId,
            title = session["displayTitle"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            author = session["displayAuthor"]?.jsonPrimitive?.contentOrNull?.ifBlank { null },
            updatedAtMs = session["updatedAt"]?.jsonPrimitive?.longOrNull,
            deviceId = deviceField("deviceId").ifBlank { null },
            deviceLabel = label.ifBlank { null },
        )
    }

    /**
     * Reports incremental listening time for an open session.
     * [timeListenedSeconds] should be the seconds listened since the previous sync (not the total).
     */
    suspend fun syncListeningSession(
        sessionId: String,
        currentTimeSeconds: Double,
        timeListenedSeconds: Double,
        durationSeconds: Double,
        expectedScope: String? = null,
    ) = withContext(Dispatchers.IO) {
        val creds = requireCredentials(expectedScope)
        val currentTime = currentTimeSeconds.coerceAtLeast(0.0)
        val timeListened = timeListenedSeconds.coerceAtLeast(0.0)
        val duration = durationSeconds.coerceAtLeast(0.0)
        postJson(
            creds,
            "/api/session/$sessionId/sync",
            """{"currentTime":$currentTime,"timeListened":$timeListened,"duration":$duration}""",
        )
        Unit
    }

    suspend fun closeListeningSession(sessionId: String, expectedScope: String? = null) = withContext(Dispatchers.IO) {
        val creds = requireCredentials(expectedScope)
        runCatching {
            postJson(creds, "/api/session/$sessionId/close", "{}")
        }
        Unit
    }

    suspend fun getListeningStats(): AbsListeningStats = withContext(Dispatchers.IO) {
        val creds = requireCredentials()
        val root = getJson(creds, "/api/me/listening-stats")
        val totalTime = softLongSeconds(root["totalTime"])
        val today = softLongSeconds(root["today"])
        val days = root["days"]?.jsonObject.orEmpty().mapNotNull { (date, value) ->
            date to softLongSeconds(value)
        }.toMap().toMutableMap()
        val dayOfWeek = root["dayOfWeek"]?.jsonObject.orEmpty().mapNotNull { (day, value) ->
            day to softLongSeconds(value)
        }.toMap()
        val topItems = root["items"]?.jsonObject.orEmpty().mapNotNull { (id, value) ->
            val obj = value as? JsonObject ?: return@mapNotNull null
            val metadata = obj["mediaMetadata"] as? JsonObject
            AbsListeningItemStat(
                id = obj["id"]?.jsonPrimitive?.contentOrNull ?: id,
                title = metadata?.get("title")?.jsonPrimitive?.contentOrNull
                    ?: obj["displayTitle"]?.jsonPrimitive?.contentOrNull
                    ?: "Untitled",
                author = metadata?.get("authorName")?.jsonPrimitive?.contentOrNull
                    ?: metadata?.get("author")?.jsonPrimitive?.contentOrNull
                    ?: obj["displayAuthor"]?.jsonPrimitive?.contentOrNull,
                timeListeningSeconds = softLongSeconds(obj["timeListening"]),
            )
        }.sortedByDescending { it.timeListeningSeconds }
        val recentSessions = root["recentSessions"]?.jsonArray.orEmpty().mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val metadata = obj["mediaMetadata"] as? JsonObject
            AbsListeningSessionStat(
                id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null,
                title = obj["displayTitle"]?.jsonPrimitive?.contentOrNull
                    ?: metadata?.get("title")?.jsonPrimitive?.contentOrNull
                    ?: "Untitled",
                author = obj["displayAuthor"]?.jsonPrimitive?.contentOrNull
                    ?: metadata?.get("authorName")?.jsonPrimitive?.contentOrNull
                    ?: metadata?.get("author")?.jsonPrimitive?.contentOrNull,
                date = obj["date"]?.jsonPrimitive?.contentOrNull,
                timeListeningSeconds = softLongSeconds(obj["timeListening"]),
                mediaPlayer = obj["mediaPlayer"]?.jsonPrimitive?.contentOrNull,
            )
        }
        // Open/in-progress sessions may contribute to `today` before `days` is updated.
        val todayKey = java.time.LocalDate.now().toString()
        if (today > 0L) {
            days[todayKey] = maxOf(days[todayKey] ?: 0L, today)
        }
        // Recent sessions are a useful backfill when daily buckets lag session close.
        recentSessions.groupBy { it.date }
            .forEach { (date, sessions) ->
                if (date.isNullOrBlank()) return@forEach
                val sessionTotal = sessions.sumOf { it.timeListeningSeconds }
                days[date] = maxOf(days[date] ?: 0L, sessionTotal)
            }
        AbsListeningStats(
            totalTimeSeconds = totalTime,
            todaySeconds = today,
            daysSeconds = days,
            dayOfWeekSeconds = dayOfWeek,
            topItems = topItems,
            recentSessions = recentSessions,
        )
    }

    private fun softLongSeconds(element: JsonElement?): Long {
        val primitive = element as? JsonPrimitive ?: return 0L
        primitive.longOrNull?.let { return it }
        primitive.intOrNull?.let { return it.toLong() }
        primitive.doubleOrNull?.let { return it.toLong() }
        return primitive.contentOrNull?.toDoubleOrNull()?.toLong() ?: 0L
    }

    suspend fun updateBookTitle(bookId: String, title: String) = withContext(Dispatchers.IO) {
        val creds = requireCredentials()
        val escaped = title.replace("\\", "\\\\").replace("\"", "\\\"")
        patchJson(creds, "/api/items/$bookId/media", """{"metadata":{"title":"$escaped"}}""")
        Unit
    }

    /**
     * Updates the sequence number for [bookId] within [seriesName], preserving any other series
     * memberships on the book. Audiobookshelf stores series order on each book's media metadata.
     */
    suspend fun updateBookSeriesSequence(
        bookId: String,
        seriesId: String?,
        seriesName: String,
        sequence: String,
    ) = withContext(Dispatchers.IO) {
        val normalizedName = seriesName.trim()
        require(normalizedName.isNotEmpty()) { "Series name cannot be empty" }
        val normalizedSequence = normalizeSequence(sequence)
            ?: throw AudiobookshelfException("Enter a valid series number")
        val creds = requireCredentials()
        val existingSeries = seriesFromBookMetadata(
            getJson(creds, "/api/items/$bookId?expanded=1")["media"]
                ?.jsonObject
                ?.get("metadata")
                ?.jsonObject,
        )
        var matched = false
        val seriesPayload = buildJsonArray {
            existingSeries.forEach { membership ->
                val isTarget = membership.id == seriesId ||
                    membership.name.equals(normalizedName, ignoreCase = true)
                if (isTarget) {
                    matched = true
                    add(
                        buildJsonObject {
                            membership.id?.let { put("id", it) }
                            put("name", membership.name)
                            put("sequence", normalizedSequence)
                        },
                    )
                } else {
                    add(
                        buildJsonObject {
                            membership.id?.let { put("id", it) }
                            put("name", membership.name)
                            membership.sequence?.let { put("sequence", it) }
                        },
                    )
                }
            }
            if (!matched) {
                add(
                    buildJsonObject {
                        seriesId?.takeIf { it.isNotBlank() }?.let { put("id", it) }
                        put("name", normalizedName)
                        put("sequence", normalizedSequence)
                    },
                )
            }
        }
        val body = json.encodeToString(
            JsonObject.serializer(),
            buildJsonObject {
                put(
                    "metadata",
                    buildJsonObject {
                        put("series", seriesPayload)
                    },
                )
            },
        )
        patchJson(creds, "/api/items/$bookId/media", body)
        Unit
    }

    /**
     * Creates a series by assigning it to [bookIds]. Audiobookshelf creates (or reuses) a series
     * when a book's media metadata is updated with a series name; it has no standalone
     * create-series endpoint.
     */
    suspend fun createSeries(name: String, bookIds: List<String>) = withContext(Dispatchers.IO) {
        val seriesName = name.trim()
        require(seriesName.isNotEmpty()) { "Series name cannot be empty" }
        val ids = bookIds.distinct()
        require(ids.isNotEmpty()) { "Select at least one book" }
        val creds = requireCredentials()

        ids.forEachIndexed { index, bookId ->
            val existingSeries = seriesFromBookMetadata(
                getJson(creds, "/api/items/$bookId?expanded=1")["media"]
                    ?.jsonObject
                    ?.get("metadata")
                    ?.jsonObject,
            )
            val alreadyAssigned = existingSeries.any { it.name.equals(seriesName, ignoreCase = true) }
            val seriesPayload = buildJsonArray {
                existingSeries.forEach { membership ->
                    add(
                        buildJsonObject {
                            put("name", membership.name)
                            membership.sequence?.let { put("sequence", it) }
                        },
                    )
                }
                if (!alreadyAssigned) {
                    add(
                        buildJsonObject {
                            put("name", seriesName)
                            put("sequence", (index + 1).toString())
                        },
                    )
                }
            }
            val body = json.encodeToString(
                JsonObject.serializer(),
                buildJsonObject {
                    put(
                        "metadata",
                        buildJsonObject {
                            put("series", seriesPayload)
                        },
                    )
                },
            )
            patchJson(creds, "/api/items/$bookId/media", body)
        }
    }

    /**
     * Adds [bookIds] to an existing series by updating each book's media metadata. Existing
     * series memberships are retained so a book can remain part of more than one series.
     */
    suspend fun addBooksToSeries(
        name: String,
        bookIds: List<String>,
        firstSequence: Int,
    ) = withContext(Dispatchers.IO) {
        val seriesName = name.trim()
        require(seriesName.isNotEmpty()) { "Series name cannot be empty" }
        val ids = bookIds.distinct()
        require(ids.isNotEmpty()) { "Select at least one book" }
        val creds = requireCredentials()

        ids.forEachIndexed { index, bookId ->
            val existingSeries = seriesFromBookMetadata(
                getJson(creds, "/api/items/$bookId?expanded=1")["media"]
                    ?.jsonObject
                    ?.get("metadata")
                    ?.jsonObject,
            )
            val alreadyAssigned = existingSeries.any { it.name.equals(seriesName, ignoreCase = true) }
            if (alreadyAssigned) return@forEachIndexed

            val seriesPayload = buildJsonArray {
                existingSeries.forEach { membership ->
                    add(
                        buildJsonObject {
                            put("name", membership.name)
                            membership.sequence?.let { put("sequence", it) }
                        },
                    )
                }
                add(
                    buildJsonObject {
                        put("name", seriesName)
                        put("sequence", (firstSequence + index).toString())
                    },
                )
            }
            val body = json.encodeToString(
                JsonObject.serializer(),
                buildJsonObject {
                    put(
                        "metadata",
                        buildJsonObject {
                            put("series", seriesPayload)
                        },
                    )
                },
            )
            patchJson(creds, "/api/items/$bookId/media", body)
        }
    }

    /**
     * Removes a series by clearing its membership from each of its books. Audiobookshelf does not
     * provide a standalone delete-series endpoint; once no book references it, it disappears from
     * the library's series listing.
     */
    suspend fun removeSeries(seriesId: String, seriesName: String) = withContext(Dispatchers.IO) {
        val creds = requireCredentials()
        val books = getSeriesBooks(seriesId)
        books.forEach { book ->
            val existingSeries = seriesFromBookMetadata(
                getJson(creds, "/api/items/${book.id}?expanded=1")["media"]
                    ?.jsonObject
                    ?.get("metadata")
                    ?.jsonObject,
            )
            val remainingSeries = existingSeries.filterNot { membership ->
                membership.id == seriesId ||
                    (membership.id == null && membership.name.equals(seriesName, ignoreCase = true))
            }
            if (remainingSeries.size == existingSeries.size) return@forEach

            val seriesPayload = buildJsonArray {
                remainingSeries.forEach { membership ->
                    add(
                        buildJsonObject {
                            membership.id?.let { put("id", it) }
                            put("name", membership.name)
                            membership.sequence?.let { put("sequence", it) }
                        },
                    )
                }
            }
            val body = json.encodeToString(
                JsonObject.serializer(),
                buildJsonObject {
                    put(
                        "metadata",
                        buildJsonObject {
                            put("series", seriesPayload)
                        },
                    )
                },
            )
            patchJson(creds, "/api/items/${book.id}/media", body)
        }
    }

    suspend fun deleteBook(bookId: String) = withContext(Dispatchers.IO) {
        val creds = requireCredentials()
        deleteRequest(creds, "/api/items/$bookId")
    }

    suspend fun updateCollection(
        collectionId: String,
        name: String,
        description: String?,
    ) = withContext(Dispatchers.IO) {
        val creds = requireCredentials()
        val escapedName = name.replace("\\", "\\\\").replace("\"", "\\\"")
        val descJson = description?.let {
            "\"${it.replace("\\", "\\\\").replace("\"", "\\\"")}\""
        } ?: "null"
        patchJson(
            creds,
            "/api/collections/$collectionId",
            """{"name":"$escapedName","description":$descJson}""",
        )
        Unit
    }

    /**
     * Creates an Audiobookshelf collection. ABS requires at least one book in the initial payload.
     */
    suspend fun createCollection(
        name: String,
        description: String?,
        bookIds: List<String>,
    ) = withContext(Dispatchers.IO) {
        val collectionName = name.trim()
        require(collectionName.isNotEmpty()) { "Collection name cannot be empty" }
        val ids = bookIds.distinct()
        require(ids.isNotEmpty()) { "Select at least one book" }
        val creds = requireCredentials()
        val body = json.encodeToString(
            JsonObject.serializer(),
            buildJsonObject {
                put("libraryId", creds.libraryId)
                put("name", collectionName)
                description?.trim()?.takeIf { it.isNotEmpty() }?.let { put("description", it) }
                put("books", buildJsonArray { ids.forEach { add(JsonPrimitive(it)) } })
            },
        )
        postJson(creds, "/api/collections", body)
        Unit
    }

    suspend fun addBooksToCollection(
        collectionId: String,
        bookIds: List<String>,
    ) = withContext(Dispatchers.IO) {
        val ids = bookIds.distinct()
        require(ids.isNotEmpty()) { "Select at least one book" }
        val creds = requireCredentials()
        val batchBody = json.encodeToString(
            JsonObject.serializer(),
            buildJsonObject {
                put("books", buildJsonArray { ids.forEach { add(JsonPrimitive(it)) } })
            },
        )
        try {
            postJson(creds, "/api/collections/$collectionId/batch/add", batchBody)
        } catch (_: AudiobookshelfException) {
            ids.forEach { bookId ->
                val body = json.encodeToString(
                    JsonObject.serializer(),
                    buildJsonObject { put("id", bookId) },
                )
                postJson(creds, "/api/collections/$collectionId/book", body)
            }
        }
        Unit
    }

    suspend fun removeBooksFromCollection(
        collectionId: String,
        bookIds: List<String>,
    ) = withContext(Dispatchers.IO) {
        val ids = bookIds.distinct()
        require(ids.isNotEmpty()) { "Select at least one book" }
        val creds = requireCredentials()
        val batchBody = json.encodeToString(
            JsonObject.serializer(),
            buildJsonObject {
                put("books", buildJsonArray { ids.forEach { add(JsonPrimitive(it)) } })
            },
        )
        try {
            postJson(creds, "/api/collections/$collectionId/batch/remove", batchBody)
        } catch (_: AudiobookshelfException) {
            ids.forEach { bookId ->
                deleteRequest(creds, "/api/collections/$collectionId/book/$bookId")
            }
        }
        Unit
    }

    suspend fun deleteCollection(collectionId: String) = withContext(Dispatchers.IO) {
        val creds = requireCredentials()
        deleteRequest(creds, "/api/collections/$collectionId")
    }

    private fun absTrackId(bookId: String, ino: String): String = "$ABS_TRACK_PREFIX$bookId:$ino"

    private fun sequenceSortKey(sequence: String?): BigDecimal? {
        return sequence?.toBigDecimalOrNull()
    }

    /** Serializes token renewal: one refresh at a time; callers that waited reuse its result. */
    private val authLock = Any()

    /**
     * Credentials whose token is usable now. ABS 2.26+/3.x access tokens expire after about an hour, so
     * they are renewed shortly before expiry; old servers' tokens have no expiry and are used as they are.
     */
    internal fun freshCredentials(creds: AudiobookshelfCredentials = requireCredentials()): AudiobookshelfCredentials =
        if (AbsTokens.expiresSoon(creds.token)) renewToken(creds) else creds

    /**
     * Gets a new access token: with the refresh token when the server issued one, otherwise (old servers,
     * logins from before ABS 3.0, or a refresh token the server no longer accepts) by logging in again with
     * the saved username and password. Runs on the caller's (background) thread.
     */
    internal fun renewToken(stale: AudiobookshelfCredentials): AudiobookshelfCredentials {
        synchronized(authLock) {
            val current = credentialsStore.getCredentials()
                ?: throw AudiobookshelfException("Audiobookshelf is not configured")
            // Another caller already renewed the token while this one waited.
            if (current.token != stale.token && !AbsTokens.expiresSoon(current.token)) return current
            val renewed = current.refreshToken?.let { refreshTokens(current.serverUrl, it) }
                ?: loginTokens(current.serverUrl, current.username, current.password)
                ?: throw AudiobookshelfException("Audiobookshelf session expired, sign in again", 401)
            credentialsStore.updateTokens(renewed.first, renewed.second)
            return current.copy(token = renewed.first, refreshToken = renewed.second)
        }
    }

    private fun refreshTokens(base: String, refreshToken: String): Pair<String, String?>? {
        val request = Request.Builder()
            .url("$base/auth/refresh")
            .header("x-refresh-token", refreshToken)
            .post("".toRequestBody(JSON_MEDIA))
            .build()
        return runCatching {
            http.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                AbsTokens.fromLoginResponse(json.parseToJsonElement(response.body?.string().orEmpty()).jsonObject)
            }
        }.getOrNull()
    }

    private fun loginTokens(base: String, username: String, password: String): Pair<String, String?>? {
        if (username.isBlank() || password.isEmpty()) return null
        val body = json.encodeToString(AbsLoginRequest.serializer(), AbsLoginRequest(username = username.trim(), password = password))
        val request = Request.Builder()
            .url("$base/login")
            .header("Content-Type", "application/json")
            .header("x-return-tokens", "true")
            .post(body.toRequestBody(JSON_MEDIA))
            .build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            return AbsTokens.fromLoginResponse(json.parseToJsonElement(response.body?.string().orEmpty()).jsonObject)
        }
    }

    /**
     * Runs an authorized request with a fresh token; on 401 the token is renewed once and the request
     * repeated (covers tokens from before ABS 3.0 and tokens the server revoked).
     */
    private inline fun <T> authorized(creds: AudiobookshelfCredentials, build: (AudiobookshelfCredentials) -> Request,
        handle: (okhttp3.Response) -> T): T {
        var current = freshCredentials(creds)
        repeat(2) { attempt ->
            val response = http.newCall(build(current)).execute()
            if (response.code == 401 && attempt == 0) {
                response.close()
                current = renewToken(current)
                return@repeat
            }
            return response.use(handle)
        }
        error("unreachable")
    }

    private fun fetchLibraries(base: String, token: String): List<AbsLibraryRef> {
        val request = Request.Builder()
            .url("$base/api/libraries")
            .header("Authorization", "Bearer $token")
            .get()
            .build()
        http.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw AudiobookshelfException("Could not load libraries (${response.code})")
            }
            return libraryRefs(json.parseToJsonElement(text).jsonObject)
        }
    }

    /** Libraries with a fresh token and one renewal on 401 (see [authorized]). */
    private fun fetchLibraries(creds: AudiobookshelfCredentials): List<AbsLibraryRef> =
        libraryRefs(getJson(creds, "/api/libraries"))

    private fun libraryRefs(root: JsonObject): List<AbsLibraryRef> {
        run {
            return root["libraries"]?.jsonArray.orEmpty().mapNotNull { element ->
                val obj = element as? JsonObject ?: return@mapNotNull null
                AbsLibraryRef(
                    id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null,
                    name = obj["name"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    mediaType = obj["mediaType"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                )
            }
        }
    }

    private fun getJson(creds: AudiobookshelfCredentials, path: String): JsonObject {
        return authorized(creds, { c -> Request.Builder()
            .url("${c.serverUrl}$path")
            .header("Authorization", "Bearer ${c.token}")
            .get()
            .build() }) { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw AudiobookshelfException("Request failed (${response.code})", response.code)
            }
            return json.parseToJsonElement(text).jsonObject
        }
    }

    private fun postJson(creds: AudiobookshelfCredentials, path: String, body: String): JsonObject {
        return authorized(creds, { c -> Request.Builder()
            .url("${c.serverUrl}$path")
            .header("Authorization", "Bearer ${c.token}")
            .header("Content-Type", "application/json")
            .post(body.toRequestBody(JSON_MEDIA))
            .build() }) { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw AudiobookshelfException("Request failed (${response.code})", response.code)
            }
            if (text.isBlank()) return JsonObject(emptyMap())
            return json.parseToJsonElement(text).jsonObject
        }
    }

    /**
     * Sends an ABS PATCH request whose response is not part of the operation's contract.
     *
     * ABS versions return either an updated progress object, an empty response, or (for some
     * routes/proxies) another successful non-object payload. The callers only need the successful
     * status code, so do not parse the response body here.
     */
    private fun patchJson(creds: AudiobookshelfCredentials, path: String, body: String) {
        authorized(creds, { c -> Request.Builder()
            .url("${c.serverUrl}$path")
            .header("Authorization", "Bearer ${c.token}")
            .header("Content-Type", "application/json")
            .patch(body.toRequestBody(JSON_MEDIA))
            .build() }) { response ->
            if (!response.isSuccessful) {
                throw AudiobookshelfException("Request failed (${response.code})", response.code)
            }
        }
    }

    private fun deleteRequest(creds: AudiobookshelfCredentials, path: String) {
        authorized(creds, { c -> Request.Builder()
            .url("${c.serverUrl}$path")
            .header("Authorization", "Bearer ${c.token}")
            .delete()
            .build() }) { response ->
            if (!response.isSuccessful) {
                throw AudiobookshelfException("Request failed (${response.code})", response.code)
            }
        }
    }

    private fun parseBook(
        element: JsonElement,
        creds: AudiobookshelfCredentials,
        targetSeriesId: String? = null,
    ): AbsBook? {
        val obj = element as? JsonObject ?: return null
        val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return null
        val media = obj["media"]?.jsonObject
        val metadata = media?.get("metadata")?.jsonObject
        val durationSeconds = media?.get("duration")?.jsonPrimitive?.doubleOrNull
            ?: obj["userMediaProgress"]?.jsonObject?.get("duration")?.jsonPrimitive?.doubleOrNull
        val reportedProgress = playbackProgress(obj, media)
        val currentTimeSeconds = playbackCurrentTime(obj, media)
        val overallProgress = overallBookProgress(
            currentTimeSeconds = currentTimeSeconds,
            durationSeconds = durationSeconds,
            fallbackProgress = reportedProgress,
        )
        val title = metadata?.get("title")?.jsonPrimitive?.contentOrNull
            ?: return null
        val authors = metadata?.get("authors")?.let(::namesFromArray)
            ?: metadata?.get("authorName")?.jsonPrimitive?.contentOrNull
        val narrators = metadata?.get("narrators")?.let(::stringListFromArray)
            ?: metadata?.get("narratorName")?.jsonPrimitive?.contentOrNull
        val sequence = sequenceFromMetadata(metadata, targetSeriesId)
            ?: normalizeSequence(obj["sequence"]?.jsonPrimitive?.contentOrNull)
            ?: sequenceFromNameSources(obj, media, metadata, title)
        val seriesMemberships = seriesFromBookMetadata(metadata)
        val explicit = metadata?.get("explicit")?.jsonPrimitive?.booleanOrNull
            ?: metadata?.get("explicit")?.jsonPrimitive?.contentOrNull?.toBooleanStrictOrNull()
        return AbsBook(
            id = id,
            title = title,
            subtitle = metadata?.get("subtitle")?.jsonPrimitive?.contentOrNull,
            author = authors,
            narrator = narrators,
            coverUrl = "${creds.serverUrl}/api/items/$id/cover?token=${creds.token}",
            sequence = sequence,
            seriesIds = seriesMemberships.mapNotNull { it.id }.toSet()
                .ifEmpty { seriesIdsFromMetadata(metadata) },
            seriesNames = seriesMemberships.map { it.name }.toSet(),
            authorIds = authorIdsFromMetadata(metadata),
            playProgress = overallProgress,
            currentTimeSeconds = currentTimeSeconds,
            isFinished = playbackIsFinished(obj) ||
                (overallProgress ?: 0f) >= FINISHED_PROGRESS_THRESHOLD,
            durationSeconds = durationSeconds,
            sizeBytes = obj["size"]?.jsonPrimitive?.longOrNull
                ?: obj["size"]?.jsonPrimitive?.doubleOrNull?.toLong()
                ?: media?.get("size")?.jsonPrimitive?.longOrNull
                ?: media?.get("size")?.jsonPrimitive?.doubleOrNull?.toLong(),
            language = metadata?.get("language")?.jsonPrimitive?.contentOrNull
                ?.takeIf { it.isNotBlank() },
            tags = stringValuesFromArray(metadata?.get("tags")),
            explicit = explicit,
            addedAtMs = obj["addedAt"]?.jsonPrimitive?.longOrNull
                ?: obj["addedAt"]?.jsonPrimitive?.doubleOrNull?.toLong()
                ?: obj["addedAt"]?.jsonPrimitive?.contentOrNull?.toLongOrNull(),
            publishedYear = publishedYearFromMetadata(metadata),
        )
    }

    private fun publishedYearFromMetadata(metadata: JsonObject?): Int? {
        if (metadata == null) return null
        val raw = metadata["publishedYear"] ?: metadata["publishYear"] ?: return null
        val primitive = raw.jsonPrimitive
        primitive.intOrNull?.let { return it }
        primitive.doubleOrNull?.toInt()?.let { return it }
        val text = primitive.contentOrNull?.trim().orEmpty()
        if (text.isBlank()) return null
        text.toIntOrNull()?.let { return it }
        // e.g. "2018-03-01" or "March 2018"
        Regex("""\b(1[5-9]\d{2}|20\d{2}|21\d{2})\b""").find(text)?.value?.toIntOrNull()?.let { return it }
        return null
    }

    private fun sequenceFromMetadata(
        metadata: JsonObject?,
        targetSeriesId: String?,
    ): String? {
        if (metadata == null) return null
        val series = metadata["series"]
        val memberships = when (series) {
            is JsonArray -> series.mapNotNull { it as? JsonObject }
            is JsonObject -> listOf(series)
            else -> emptyList()
        }
        val matchingMembership = targetSeriesId?.let { id ->
            memberships.firstOrNull {
                it["id"]?.jsonPrimitive?.contentOrNull == id
            }
        }
        val membershipsToCheck = if (matchingMembership != null) {
            listOf(matchingMembership)
        } else {
            memberships
        }
        return membershipsToCheck.firstNotNullOfOrNull { membership ->
            normalizeSequence(membership["sequence"]?.jsonPrimitive?.contentOrNull)
        } ?: normalizeSequence(metadata["seriesSequence"]?.jsonPrimitive?.contentOrNull)
    }

    /**
     * ABS item metadata can omit a series sequence even when naming includes one. Check the
     * filename/path before title to avoid accidentally treating a title's incidental number as
     * its series position.
     */
    private fun sequenceFromNameSources(
        item: JsonObject,
        media: JsonObject?,
        metadata: JsonObject?,
        title: String,
    ): String? {
        val audioFileMetadata = media?.get("audioFiles")
            ?.jsonArray
            .orEmpty()
            .mapNotNull { (it as? JsonObject)?.get("metadata")?.jsonObject }
        val fileOrPathCandidates = buildList {
            add(metadata?.get("filename")?.jsonPrimitive?.contentOrNull)
            add(metadata?.get("path")?.jsonPrimitive?.contentOrNull)
            add(item["path"]?.jsonPrimitive?.contentOrNull)
            add(item["relPath"]?.jsonPrimitive?.contentOrNull)
            add(item["filePath"]?.jsonPrimitive?.contentOrNull)
            audioFileMetadata.forEach { fileMetadata ->
                add(fileMetadata["filename"]?.jsonPrimitive?.contentOrNull)
                add(fileMetadata["path"]?.jsonPrimitive?.contentOrNull)
            }
        }
        return fileOrPathCandidates
            .asSequence()
            .filterNotNull()
            .map(::fileNameFromPath)
            .mapNotNull(::sequenceFromName)
            .firstOrNull()
            ?: sequenceFromName(title)
    }

    private fun fileNameFromPath(path: String): String {
        return path.substringAfterLast('/').substringAfterLast('\\')
    }

    private fun sequenceFromName(name: String): String? {
        val rawSequence = SEQUENCE_NAME_PATTERNS
            .asSequence()
            .mapNotNull { it.find(name)?.groupValues?.getOrNull(1) }
            .firstOrNull()
            ?: return null
        return normalizeSequence(rawSequence)
    }

    private fun normalizeSequence(value: String?): String? {
        val raw = value?.trim()?.replace(',', '.') ?: return null
        if (!raw.matches(NUMERIC_SEQUENCE)) return null
        return raw.toBigDecimalOrNull()
            ?.takeIf { it >= BigDecimal.ZERO }
            ?.stripTrailingZeros()
            ?.toPlainString()
    }

    private fun seriesIdsFromMetadata(metadata: JsonObject?): Set<String> {
        val series = metadata?.get("series")
        return when (series) {
            is JsonArray -> series.mapNotNull { item ->
                (item as? JsonObject)?.get("id")?.jsonPrimitive?.contentOrNull
            }
            is JsonObject -> listOfNotNull(series["id"]?.jsonPrimitive?.contentOrNull)
            else -> emptyList()
        }.toSet()
    }

    private fun authorIdsFromMetadata(metadata: JsonObject?): Set<String> {
        val authors = metadata?.get("authors") as? JsonArray ?: return emptySet()
        return authors.mapNotNull { author ->
            (author as? JsonObject)?.get("id")?.jsonPrimitive?.contentOrNull
        }.toSet()
    }

    private fun seriesFromBookMetadata(metadata: JsonObject?): List<SeriesMembership> {
        val series = metadata?.get("series")
        val entries = when (series) {
            is JsonArray -> series
            is JsonObject -> JsonArray(listOf(series))
            else -> JsonArray(emptyList())
        }
        return entries.mapNotNull { element ->
            val item = element as? JsonObject ?: return@mapNotNull null
            val name = item["name"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            SeriesMembership(
                id = item["id"]?.jsonPrimitive?.contentOrNull,
                name = name,
                sequence = item["sequence"]?.jsonPrimitive?.contentOrNull,
            )
        }
    }

    private fun playbackProgress(item: JsonObject, media: JsonObject?): Float? {
        val progress = item["userMediaProgress"]?.jsonObject
            ?: media?.get("userMediaProgress")?.jsonObject
            ?: return null
        return normalizedPlaybackProgress(progress, media)
    }

    private fun playbackCurrentTime(item: JsonObject, media: JsonObject?): Double? {
        val progress = item["userMediaProgress"]?.jsonObject
            ?: media?.get("userMediaProgress")?.jsonObject
            ?: return null
        return progress["currentTime"]?.jsonPrimitive?.doubleOrNull
            ?: normalizedPlaybackProgress(progress, media)?.let { normalizedProgress ->
                val duration = progress["duration"]?.jsonPrimitive?.doubleOrNull
                    ?: media?.get("duration")?.jsonPrimitive?.doubleOrNull
                duration?.times(normalizedProgress)
            }
    }

    private fun playbackIsFinished(item: JsonObject): Boolean {
        return item["userMediaProgress"]?.jsonObject
            ?.get("isFinished")?.jsonPrimitive?.booleanOrNull == true
    }

    private fun normalizedPlaybackProgress(progress: JsonObject, media: JsonObject?): Float? {
        if (progress["isFinished"]?.jsonPrimitive?.booleanOrNull == true) return 1f
        val value = progress["progress"]?.jsonPrimitive?.doubleOrNull
            ?: progress["percentComplete"]?.jsonPrimitive?.doubleOrNull?.let { percent ->
                if (percent > 1.0) percent / 100.0 else percent
            }
            ?: progress["currentTime"]?.jsonPrimitive?.doubleOrNull?.let { currentTime ->
                val duration = progress["duration"]?.jsonPrimitive?.doubleOrNull
                    ?: media?.get("duration")?.jsonPrimitive?.doubleOrNull
                duration?.takeIf { it > 0.0 }?.let { currentTime / it }
            }
        return value?.toFloat()?.coerceIn(0f, 1f)
    }

    /**
     * ABS media progress can retain the duration of a previously played audio file. Whenever
     * both an absolute position and the library item's full media duration are available, they
     * are the authoritative inputs for book-level progress.
     */
    private fun overallBookProgress(
        currentTimeSeconds: Double?,
        durationSeconds: Double?,
        fallbackProgress: Float?,
    ): Float? {
        val duration = durationSeconds?.takeIf { it > 0.0 }
        val currentTime = currentTimeSeconds?.takeIf { it >= 0.0 }
        if (duration != null && currentTime != null) {
            return (currentTime / duration).toFloat().coerceIn(0f, 1f)
        }
        return fallbackProgress
    }

    /**
     * `/api/me` is the authoritative user record and always includes `mediaProgress`, unlike
     * library item lists where older ABS versions can omit `userMediaProgress` even with
     * `include=progress`. Match it against the browsed library-item IDs before rendering.
     */
    private fun getUserProgress(creds: AudiobookshelfCredentials): Map<String, AbsBookProgress> {
        return getJson(creds, "/api/me")["mediaProgress"]?.jsonArray.orEmpty()
            .mapNotNull { element ->
                val progress = element as? JsonObject ?: return@mapNotNull null
                val bookId = progress["libraryItemId"]?.jsonPrimitive?.contentOrNull
                    ?: return@mapNotNull null
                val playProgress = normalizedPlaybackProgress(progress, null)
                val currentTimeSeconds = progress["currentTime"]?.jsonPrimitive?.doubleOrNull
                if (playProgress == null && currentTimeSeconds == null) return@mapNotNull null
                bookId to AbsBookProgress(
                    playProgress = playProgress,
                    currentTimeSeconds = currentTimeSeconds,
                    isFinished = progress["isFinished"]?.jsonPrimitive?.booleanOrNull == true ||
                        (playProgress ?: 0f) >= FINISHED_PROGRESS_THRESHOLD,
                    durationSeconds = progress["duration"]?.jsonPrimitive?.doubleOrNull,
                    updatedAt = progress["lastUpdate"]?.jsonPrimitive?.longOrNull,
                )
            }
            .toMap()
    }

    private fun AbsBookProgress.remote() = RemoteAudiobookProgress(currentTimeSeconds ?: 0.0, isFinished, updatedAt)

    private fun withServerProgress(
        books: List<AbsBook>,
        creds: AudiobookshelfCredentials,
    ): List<AbsBook> {
        val progressByBookId = runCatching { getUserProgress(creds) }
            .getOrElse { emptyMap() }
        if (books.size == 1 && progressByBookId.containsKey(books.first().id)) {
            observeProgress(creds.progressScope(), books.first().id, progressByBookId.getValue(books.first().id).remote())
        }
        return withServerProgress(books, progressByBookId)
    }

    private fun withServerProgress(
        books: List<AbsBook>,
        progressByBookId: Map<String, AbsBookProgress>,
    ): List<AbsBook> {
        return books.map { book ->
            progressByBookId[book.id]?.let { progress ->
                val currentTimeSeconds = progress.currentTimeSeconds ?: book.currentTimeSeconds
                val durationSeconds = book.durationSeconds ?: progress.durationSeconds
                book.copy(
                    playProgress = overallBookProgress(
                        currentTimeSeconds = currentTimeSeconds,
                        durationSeconds = durationSeconds,
                        fallbackProgress = progress.playProgress ?: book.playProgress,
                    ),
                    currentTimeSeconds = currentTimeSeconds,
                    isFinished = progress.isFinished,
                    durationSeconds = durationSeconds,
                    progressUpdatedAt = progress.updatedAt,
                )
            } ?: book
        }
    }

    private fun aggregateSeriesProgress(books: List<AbsBook>): Float? {
        if (books.isEmpty()) return null
        val effectiveProgress = books.map(::effectiveBookProgress)
        if (effectiveProgress.all { it >= FINISHED_PROGRESS_THRESHOLD }) return 1f
        if (effectiveProgress.none { it > 0f }) return null
        val totalDuration = books.sumOf { it.durationSeconds?.takeIf { duration -> duration > 0.0 } ?: 1.0 }
        return (books.indices.sumOf { index ->
            effectiveProgress[index].toDouble() *
                (books[index].durationSeconds?.takeIf { duration -> duration > 0.0 } ?: 1.0)
        } / totalDuration).toFloat().coerceIn(0f, 1f)
    }

    private fun aggregateSeriesRemainingTime(books: List<AbsBook>): Double? {
        val booksWithDuration = books.mapNotNull { book ->
            book.durationSeconds?.takeIf { it > 0.0 }?.let { duration -> book to duration }
        }
        if (booksWithDuration.isEmpty()) return null
        return booksWithDuration.sumOf { (book, duration) ->
            val elapsed = when {
                book.isFinished -> duration
                book.currentTimeSeconds != null -> book.currentTimeSeconds.coerceIn(0.0, duration)
                book.playProgress != null -> duration * book.playProgress.coerceIn(0f, 1f)
                else -> 0.0
            }
            duration - elapsed
        }
    }

    private fun effectiveBookProgress(book: AbsBook): Float {
        if (book.isFinished) return 1f
        return book.playProgress ?: 0f
    }

    /**
     * Runs only after [getBooks] has merged `/api/me` progress, so a completed book is
     * represented as both `isFinished` and 1.0 in the value exposed to every series consumer.
     */
    private suspend fun AbsSeries.withAggregatedProgress(
        metadataBooks: List<AbsBook>,
        booksById: Map<String, AbsBook>,
    ): AbsSeries {
        // Some ABS versions omit series metadata from minified library items but retain
        // `libraryItemIds` on the series response. Use both membership sources so a series
        // does not silently aggregate an empty list in that case.
        val candidateBooks = (metadataBooks + bookIds.mapNotNull(booksById::get))
            .distinctBy(AbsBook::id)
        // Do not treat a partially associated set as a complete series. Fetch this series'
        // authoritative membership when the list payload did not identify all of its books.
        val books = if (bookCount > candidateBooks.size) {
            getSeriesBooks(id)
        } else {
            candidateBooks
        }
        val progress = aggregateSeriesProgress(books)
        return copy(
            playProgress = progress,
            remainingTimeSeconds = aggregateSeriesRemainingTime(books),
            isFinished = progress != null && progress >= FINISHED_PROGRESS_THRESHOLD,
        )
    }

    private fun parseSeries(element: JsonElement, creds: AudiobookshelfCredentials): AbsSeries? {
        val obj = element as? JsonObject ?: return null
        val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return null
        val name = obj["name"]?.jsonPrimitive?.contentOrNull ?: return null
        val books = obj["books"]?.jsonArray
        val bookCount = obj["numBooks"]?.jsonPrimitive?.intOrNull
            ?: books?.size
            ?: obj["libraryItemIds"]?.jsonArray?.size
            ?: 0
        val bookIds = buildSet {
            books?.mapNotNullTo(this) { book ->
                (book as? JsonObject)?.get("id")?.jsonPrimitive?.contentOrNull
            }
            obj["libraryItemIds"]?.jsonArray?.mapNotNullTo(this) { item ->
                (item as? JsonPrimitive)?.contentOrNull
            }
        }
        val coverId = books?.firstOrNull()?.jsonObject?.get("id")?.jsonPrimitive?.contentOrNull
        return AbsSeries(
            id = id,
            name = name,
            bookCount = bookCount,
            coverUrl = coverId?.let {
                "${creds.serverUrl}/api/items/$it/cover?token=${creds.token}"
            },
            bookIds = bookIds,
        )
    }

    private fun parseCollection(element: JsonElement, creds: AudiobookshelfCredentials): AbsCollection? {
        val obj = element as? JsonObject ?: return null
        val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return null
        val name = obj["name"]?.jsonPrimitive?.contentOrNull ?: return null
        val books = obj["books"]?.jsonArray
        val coverId = books?.firstOrNull()?.jsonObject?.get("id")?.jsonPrimitive?.contentOrNull
        return AbsCollection(
            id = id,
            name = name,
            description = obj["description"]?.jsonPrimitive?.contentOrNull,
            bookCount = books?.size ?: 0,
            coverUrl = coverId?.let {
                "${creds.serverUrl}/api/items/$it/cover?token=${creds.token}"
            },
            bookIds = books
                ?.mapNotNull { book ->
                    (book as? JsonObject)?.get("id")?.jsonPrimitive?.contentOrNull
                }
                ?.toSet()
                .orEmpty(),
        )
    }

    private fun parseAuthor(element: JsonElement, creds: AudiobookshelfCredentials): AbsAuthor? {
        val obj = element as? JsonObject ?: return null
        val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return null
        val name = obj["name"]?.jsonPrimitive?.contentOrNull ?: return null
        return AbsAuthor(
            id = id,
            name = name,
            bookCount = obj["numBooks"]?.jsonPrimitive?.intOrNull ?: 0,
            imageUrl = "${creds.serverUrl}/api/authors/$id/image?token=${creds.token}",
        )
    }

    private fun namesFromArray(element: JsonElement): String? {
        val array = element as? JsonArray ?: return null
        val names = array.mapNotNull { item ->
            when (item) {
                is JsonPrimitive -> item.contentOrNull
                is JsonObject -> item["name"]?.jsonPrimitive?.contentOrNull
                else -> null
            }
        }.filter { it.isNotBlank() }
        return names.takeIf { it.isNotEmpty() }?.joinToString(", ")
    }

    private fun stringListFromArray(element: JsonElement): String? {
        val array = element as? JsonArray ?: return element.jsonPrimitive.contentOrNull
        val values = array.mapNotNull {
            when (it) {
                is JsonPrimitive -> it.contentOrNull
                is JsonObject -> it["name"]?.jsonPrimitive?.contentOrNull
                else -> null
            }
        }.filter { it.isNotBlank() }
        return values.takeIf { it.isNotEmpty() }?.joinToString(", ")
    }

    private fun stringValuesFromArray(element: JsonElement?): List<String> {
        if (element == null) return emptyList()
        return when (element) {
            is JsonArray -> element.mapNotNull { value ->
                when (value) {
                    is JsonPrimitive -> value.contentOrNull
                    is JsonObject -> value["name"]?.jsonPrimitive?.contentOrNull
                    else -> null
                }
            }
            is JsonPrimitive -> listOfNotNull(element.contentOrNull)
            else -> emptyList()
        }.filter { it.isNotBlank() }
    }

    private fun requireCredentials(expectedScope: String? = null): AudiobookshelfCredentials {
        val credentials = credentialsStore.getCredentials()
            ?: throw AudiobookshelfException("Audiobookshelf is not configured")
        check(expectedScope == null || credentials.progressScope() == expectedScope) { "Audiobook account changed" }
        return credentials
    }

    private fun normalizeUrl(url: String): String {
        var normalized = url.trim().trimEnd('/')
        if (!normalized.startsWith("http://") && !normalized.startsWith("https://")) {
            normalized = "http://$normalized"
        }
        return normalized
    }

    private fun parseBookmarksResponse(root: JsonObject, defaultBookId: String): List<AbsBookmark> {
        val array = root["bookmarks"]?.jsonArray
            ?: return if (root.containsKey("libraryItemId")) {
                listOfNotNull(root.toAbsBookmark(defaultBookId))
            } else {
                emptyList()
            }
        return array.mapNotNull { element ->
            (element as? JsonObject)?.toAbsBookmark(defaultBookId)
        }.sortedByDescending { it.timeSeconds }
    }

    private fun JsonObject.toAbsBookmark(defaultBookId: String): AbsBookmark? {
        val time = optDouble("time") ?: return null
        val title = optString("title").ifBlank { formatBookmarkTimeLabel(time) }
        return AbsBookmark(
            libraryItemId = optString("libraryItemId").ifBlank { defaultBookId },
            title = title,
            timeSeconds = time,
            createdAtMs = optLong("createdAt"),
        )
    }

    private fun JsonObject.optString(key: String): String =
        get(key)?.jsonPrimitive?.contentOrNull.orEmpty()

    private fun JsonObject.optDouble(key: String): Double? =
        get(key)?.jsonPrimitive?.doubleOrNull

    private fun JsonObject.optLong(key: String): Long? =
        get(key)?.jsonPrimitive?.longOrNull

    private fun Double.toBookmarkTimeKey(): Int = kotlin.math.round(this).toInt()

    private fun formatBookmarkTimeLabel(seconds: Double): String {
        val total = seconds.toInt().coerceAtLeast(0)
        val hours = total / 3600
        val minutes = (total % 3600) / 60
        val secs = total % 60
        return if (hours > 0) {
            "%d:%02d:%02d".format(hours, minutes, secs)
        } else {
            "%d:%02d".format(minutes, secs)
        }
    }

    private data class AbsLibraryRef(
        val id: String,
        val name: String,
        val mediaType: String,
    )

    private data class SeriesMembership(
        val id: String?,
        val name: String,
        val sequence: String?,
    )

    private data class AbsBookProgress(
        val playProgress: Float?,
        val currentTimeSeconds: Double?,
        val isFinished: Boolean,
        val durationSeconds: Double?,
        val updatedAt: Long? = null,
    )

    companion object {
        const val ABS_TRACK_PREFIX = "abs:"
        /** Shared device id used by Soundnav before per-install ids. */
        const val LEGACY_DEVICE_ID = "soundnav-android"
        private const val FINISHED_PROGRESS_THRESHOLD = 0.995
        private val NUMERIC_SEQUENCE = Regex("""\d+(?:\.\d+)?""")
        private val SEQUENCE_NAME_PATTERNS = listOf(
            Regex("""(?i)\b(?:book|volume|vol\.?|part)\s*#?\s*(\d+(?:[.,]\d+)?)\b"""),
            Regex("""#\s*(\d+(?:[.,]\d+)?)\b"""),
            Regex("""^\s*(\d+(?:[.,]\d+)?)\s*(?:[-_:]|\.(?=\s|\p{L}))"""),
        )
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    }
}

@Serializable
private data class AbsLoginRequest(
    val username: String,
    val password: String,
)

package se.soundnav.app.data.network

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.contentOrNull
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create
import se.soundnav.app.data.local.connectionScope
import se.soundnav.app.data.local.ServerCredentials
import se.soundnav.app.data.local.ServerCredentialsStore
import se.soundnav.app.data.local.MusicPreferenceStore
import se.soundnav.app.data.network.model.Album
import se.soundnav.app.data.network.model.Artist
import se.soundnav.app.data.network.model.ArtistDetail
import se.soundnav.app.data.network.model.ArtistInfo
import se.soundnav.app.data.network.model.Genre
import se.soundnav.app.data.network.model.LyricsList
import se.soundnav.app.data.network.model.Playlist
import se.soundnav.app.data.network.model.PlaylistSerializer
import se.soundnav.app.data.network.model.SearchResult3
import se.soundnav.app.data.network.model.Song
import se.soundnav.app.data.network.model.SubsonicResponse
import se.soundnav.app.data.network.model.SubsonicResponseWrapper
import se.soundnav.app.data.network.model.parseSong
import se.soundnav.app.data.network.model.softInt
import se.soundnav.app.data.network.model.softLong
import se.soundnav.app.data.network.model.softString
import java.time.Instant

class NavidromeRepository(
    private val credentialsStore: ServerCredentialsStore,
    private val musicPreferenceStore: MusicPreferenceStore,
) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val httpClient = OkHttpClient.Builder().build()

    private var cachedBaseUrl: String? = null
    private var cachedApi: SubsonicApiService? = null
    private var cachedNativeToken: String? = null
    private val coverAvailabilityCache = mutableMapOf<String, Boolean>()
    private val onlineCoverCache = mutableMapOf<String, String?>()
    /** Stable cover URLs so Coil can cache across recompositions/scroll. */
    private val coverArtUrlCache = mutableMapOf<String, String?>()

    private fun requireCredentials(): ServerCredentials {
        return credentialsStore.getCredentials()
            ?: throw IllegalStateException("Server credentials are not configured")
    }

    private fun api(credentials: ServerCredentials = requireCredentials()): SubsonicApiService {
        if (cachedApi == null || cachedBaseUrl != credentials.serverUrl) {
            val baseUrl = "${credentials.serverUrl}/rest/"
            cachedBaseUrl = credentials.serverUrl
            cachedNativeToken = null
            coverArtUrlCache.clear()
            cachedApi = Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(httpClient)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create()
        }
        return cachedApi!!
    }

    private fun authParams(): Map<String, String> {
        val credentials = requireCredentials()
        return NavidromeAuth.authParams(credentials.username, credentials.password)
    }

    private fun unwrap(response: SubsonicResponse): SubsonicResponse {
        if (response.status != "ok") {
            val message = response.error?.message ?: "Unknown Subsonic error"
            throw SubsonicApiException(message)
        }
        return response
    }

    suspend fun ping(serverUrl: String, username: String, password: String): SubsonicApiService {
        val normalized = normalizeServerUrl(serverUrl)
        val baseUrl = "$normalized/rest/"
        return withContext(Dispatchers.IO) {
            val testApi = Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(httpClient)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create<SubsonicApiService>()
            unwrap(testApi.ping(NavidromeAuth.authParams(username, password)).response)
            testApi
        }
    }

    private fun normalizeServerUrl(url: String): String {
        var normalized = url.trim().trimEnd('/')
        if (!normalized.startsWith("http://") && !normalized.startsWith("https://")) {
            normalized = "http://$normalized"
        }
        return normalized
    }

    suspend fun ping(): Boolean {
        unwrap(api().ping(authParams()).response)
        return true
    }

    suspend fun search(query: String, limit: Int? = null): List<Song> {
        if (query.isBlank()) return emptyList()
        return collectOffsetPages(
            limit = limit,
            keySelector = Song::id,
        ) { offset, size ->
            searchPage(query = query, offset = offset, size = size)
        }
    }

    suspend fun searchPage(query: String, offset: Int, size: Int): List<Song> {
        if (query.isBlank() || size <= 0) return emptyList()
        val response = unwrap(
            api().search3(
                auth = authParams(),
                query = query,
                songCount = size,
                songOffset = offset.coerceAtLeast(0),
            ).response,
        )
        return response.searchResult3?.song.orEmpty()
    }

    suspend fun getSong(id: String): Song? =
        unwrap(api().getSong(authParams(), id).response).song

    suspend fun searchMusicEntities(query: String): SearchResult3 =
        unwrap(api().search3(
            auth = authParams(), query = query, songCount = 40, albumCount = 40, artistCount = 40,
        ).response).searchResult3 ?: SearchResult3()

    suspend fun getGenres(): List<Genre> {
        val response = unwrap(api().getGenres(authParams()).response)
        return response.genres?.genre.orEmpty()
            .filter { it.value.isNotBlank() && (it.songCount > 0 || it.albumCount > 0) }
            .sortedWith(compareByDescending<Genre> { it.songCount }.thenBy { it.value.lowercase() })
    }

    /**
     * Instant mix: [seed] first, then songs similar to it (getSimilarSongs2 accepts a song,
     * album or artist id). Falls back to the artist's top songs when the server has no
     * similarity data (e.g. no Last.fm agent configured in Navidrome).
     */
    suspend fun getInstantMix(seedId: String, artistName: String?, count: Int = 50): List<Song> =
        withContext(Dispatchers.IO) {
            val similar = try {
                unwrap(api().getSimilarSongs2(authParams(), seedId, count).response)
                    .similarSongs2?.song.orEmpty()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                emptyList()
            }
            if (similar.isNotEmpty() || artistName.isNullOrBlank()) return@withContext similar
            unwrap(api().getTopSongs(authParams(), artistName, count).response).topSongs?.song.orEmpty()
        }

    /** Sets the user rating (1–5) for a song, album or artist; 0 clears it. */
    suspend fun setRating(id: String, rating: Int) = withContext(Dispatchers.IO) {
        unwrap(api().setRating(authParams(), id, rating.coerceIn(0, 5)).response)
        Unit
    }

    /** Albums tagged with [genre], used for the cover collage on genre cards. */
    suspend fun getAlbumsByGenre(genre: String, size: Int = 6): List<Album> {
        if (genre.isBlank()) return emptyList()
        val response = unwrap(
            api().getAlbumList2(auth = authParams(), type = "byGenre", size = size, genre = genre).response,
        )
        return response.albumList2?.album.orEmpty()
    }

    suspend fun getSongsByGenre(genre: String, count: Int = 500): List<Song> {
        if (genre.isBlank()) return emptyList()
        val response = unwrap(api().getSongsByGenre(authParams(), genre, count).response)
        return response.songsByGenre?.song.orEmpty().map { song ->
            if (song.genre.isNullOrBlank() && song.genres.isEmpty()) song.copy(genre = genre) else song
        }
    }

    suspend fun getPlaylists(): List<Playlist> = withContext(Dispatchers.IO) {
        val response = unwrap(api().getPlaylists(authParams()).response)
        response.playlists?.playlist.orEmpty()
    }

    suspend fun getPlaylist(id: String): Playlist {
        return withContext(Dispatchers.IO) {
            require(id.isNotBlank()) { "Playlist id is blank" }
            val raw = fetchSubsonicRaw("getPlaylist.view", mapOf("id" to id))
            val wrapper = json.decodeFromString(SubsonicResponseWrapper.serializer(), raw)
            unwrap(wrapper.response)

            var playlist = parsePlaylistFromRaw(raw)
                ?: wrapper.response.playlist
                ?: throw SubsonicApiException("Playlist not found")

            if (playlist.entry.isEmpty()) {
                val nativeTracks = runCatching { fetchPlaylistTracksNative(id) }.getOrElse { emptyList() }
                if (nativeTracks.isNotEmpty()) {
                    playlist = playlist.copy(
                        entry = nativeTracks,
                        songCount = nativeTracks.size,
                    )
                } else {
                    Log.w(
                        TAG,
                        "getPlaylist id=$id name=${playlist.name} songCount=${playlist.songCount} " +
                            "rawEntryPresent=${raw.contains("\"entry\"")} bodySample=${raw.take(500)}",
                    )
                }
            }
            playlist
        }
    }

    suspend fun updatePlaylist(
        playlistId: String,
        name: String? = null,
        songIdsToAdd: List<String> = emptyList(),
        songIndexesToRemove: List<Int> = emptyList(),
        expectedScope: String? = null,
    ) {
        withContext(Dispatchers.IO) {
            val credentials = requireCredentials()
            check(expectedScope == null || expectedScope == connectionScope(credentials.serverUrl, credentials.username))
            val base = "${credentials.serverUrl}/rest/updatePlaylist.view".toHttpUrlOrNull()
                ?: throw IllegalArgumentException("Invalid server URL")
            val builder = base.newBuilder()
            NavidromeAuth.authParams(credentials.username, credentials.password)
                .forEach { (key, value) -> builder.addQueryParameter(key, value) }
            builder.addQueryParameter("playlistId", playlistId)
            name?.let { builder.addQueryParameter("name", it) }
            songIdsToAdd.forEach { builder.addQueryParameter("songIdToAdd", it) }
            songIndexesToRemove.forEach { builder.addQueryParameter("songIndexToRemove", it.toString()) }
            val request = Request.Builder().url(builder.build()).get().build()
            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw SubsonicApiException("HTTP ${response.code} updating playlist")
                }
                val wrapper = json.decodeFromString(SubsonicResponseWrapper.serializer(), body)
                unwrap(wrapper.response)
            }
        }
    }

    suspend fun uploadPlaylistCover(playlistId: String, imageBytes: ByteArray, mimeType: String) {
        withContext(Dispatchers.IO) {
            val token = nativeLogin()
            val credentials = requireCredentials()
            val url = "${credentials.serverUrl}/api/playlist/$playlistId/image"
            val extension = when {
                mimeType.contains("png") -> "cover.png"
                mimeType.contains("webp") -> "cover.webp"
                mimeType.contains("gif") -> "cover.gif"
                else -> "cover.jpg"
            }
            val body = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart(
                    "image",
                    extension,
                    imageBytes.toRequestBody(mimeType.toMediaType()),
                )
                .build()
            val request = Request.Builder()
                .url(url)
                .header("x-nd-authorization", "Bearer $token")
                .post(body)
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val err = response.body?.string().orEmpty()
                    throw SubsonicApiException(
                        err.ifBlank { "Cover upload failed (HTTP ${response.code}). Is artwork upload enabled?" },
                    )
                }
            }
        }
    }

    private fun nativeLogin(): String {
        cachedNativeToken?.let { return it }
        val credentials = requireCredentials()
        val payload = json.encodeToString(
            NativeLoginRequest.serializer(),
            NativeLoginRequest(credentials.username, credentials.password),
        )
        val request = Request.Builder()
            .url("${credentials.serverUrl}/auth/login")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()
        httpClient.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw SubsonicApiException("Navidrome login failed (HTTP ${response.code})")
            }
            val login = json.decodeFromString(NativeLoginResponse.serializer(), body)
            val token = login.token?.takeIf { it.isNotBlank() }
                ?: throw SubsonicApiException("Navidrome login returned no token")
            cachedNativeToken = token
            return token
        }
    }

    private fun fetchPlaylistTracksNative(playlistId: String): List<Song> {
        val token = nativeLogin()
        val credentials = requireCredentials()
        val url = "${credentials.serverUrl}/api/playlist/$playlistId/tracks?_start=0&_end=2000"
        val request = Request.Builder()
            .url(url)
            .header("x-nd-authorization", "Bearer $token")
            .header("accept", "application/json")
            .get()
            .build()
        httpClient.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                Log.w(TAG, "Native tracks failed HTTP ${response.code}: ${body.take(200)}")
                return emptyList()
            }
            return parseNativeTracks(body)
        }
    }

    private fun parseNativeTracks(body: String): List<Song> {
        val root = json.parseToJsonElement(body)
        val array = when (root) {
            is JsonArray -> root
            is JsonObject -> root["data"] as? JsonArray
                ?: root["tracks"] as? JsonArray
                ?: return emptyList()
            else -> return emptyList()
        }
        return array.mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            // Prefer media file id; playlist-track row id is not streamable.
            val mediaId = softString(obj["mediaFileId"])
                .ifBlank { softString(obj["mediaFileID"]) }
                .ifBlank {
                    val nested = obj["mediaFile"] as? JsonObject
                    softString(nested?.get("id"))
                }
                .ifBlank { softString(obj["id"]) }
            if (mediaId.isBlank()) return@mapNotNull null
            val nested = obj["mediaFile"] as? JsonObject
            Song(
                id = mediaId,
                title = softString(obj["title"]).ifBlank { softString(nested?.get("title")) },
                artist = softString(obj["artist"]).ifBlank { softString(nested?.get("artist")) }
                    .ifBlank { null },
                album = softString(obj["album"]).ifBlank { softString(nested?.get("album")) }
                    .ifBlank { null },
                albumId = softString(obj["albumId"]).ifBlank { softString(nested?.get("albumId")) }.ifBlank { null },
                artistId = softString(obj["artistId"]).ifBlank { softString(nested?.get("artistId")) }.ifBlank { null },
                albumArtist = softString(obj["albumArtist"]).ifBlank { softString(nested?.get("albumArtist")) }.ifBlank { null },
                genre = softString(obj["genre"]).ifBlank { softString(nested?.get("genre")) }.ifBlank { null },
                coverArt = softString(obj["coverArt"]).ifBlank { softString(nested?.get("coverArt")) }
                    .ifBlank { mediaId },
                duration = se.soundnav.app.data.network.model.softInt(obj["duration"])
                    ?: se.soundnav.app.data.network.model.softInt(nested?.get("duration")),
            )
        }
    }

    private fun fetchSubsonicRaw(
        endpoint: String,
        extraParams: Map<String, String> = emptyMap(),
    ): String {
        val credentials = requireCredentials()
        val base = "${credentials.serverUrl}/rest/$endpoint".toHttpUrlOrNull()
            ?: throw IllegalArgumentException("Invalid server URL")
        val builder = base.newBuilder()
        (authParams() + extraParams).forEach { (key, value) ->
            builder.addQueryParameter(key, value)
        }
        val request = Request.Builder()
            .url(builder.build())
            .header("Accept", "application/json")
            .get()
            .build()
        httpClient.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw SubsonicApiException("HTTP ${response.code} from $endpoint")
            }
            return body
        }
    }

    private fun parsePlaylistFromRaw(raw: String): Playlist? {
        val root = runCatching { json.parseToJsonElement(raw) }.getOrNull() ?: return null
        val responseObj = root.jsonObject["subsonic-response"]?.jsonObject ?: return null
        val playlistElement = when (val playlistNode = responseObj["playlist"]) {
            is JsonObject -> playlistNode
            is JsonArray -> playlistNode.firstOrNull()
            else -> findPlaylistObject(root)
        } ?: return null

        val decoded = runCatching {
            json.decodeFromJsonElement(PlaylistSerializer, playlistElement)
        }.getOrNull()

        val entries = decoded?.entry?.takeIf { it.isNotEmpty() }
            ?: extractEntries(playlistElement)
            ?: findEntryArray(root)?.mapNotNull(::parseSong).orEmpty()

        if (decoded != null) {
            return decoded.copy(entry = entries, songCount = maxOf(decoded.songCount, entries.size))
        }

        val obj = playlistElement as? JsonObject ?: return null
        return Playlist(
            id = softString(obj["id"]),
            name = softString(obj["name"]),
            songCount = entries.size,
            duration = softInt(obj["duration"]) ?: 0,
            owner = softString(obj["owner"]).ifBlank { null },
            created = softString(obj["created"]).ifBlank { null },
            changed = softString(obj["changed"]).ifBlank { null },
            comment = softString(obj["comment"]).ifBlank { null },
            coverArt = softString(obj["coverArt"]).ifBlank { null },
            entry = entries,
        )
    }

    private fun extractEntries(playlistElement: JsonElement): List<Song>? {
        val obj = playlistElement as? JsonObject ?: return null
        val entryElement = obj["entry"] ?: return null
        return when (entryElement) {
            is JsonArray -> entryElement.mapNotNull(::parseSong)
            is JsonObject -> listOfNotNull(parseSong(entryElement))
            else -> emptyList()
        }
    }

    private fun findPlaylistObject(element: JsonElement): JsonObject? {
        when (element) {
            is JsonObject -> {
                if (element.containsKey("songCount") && element.containsKey("name")) {
                    return element
                }
                element.values.forEach { child ->
                    findPlaylistObject(child)?.let { return it }
                }
            }
            is JsonArray -> element.forEach { child ->
                findPlaylistObject(child)?.let { return it }
            }
            else -> Unit
        }
        return null
    }

    private fun findEntryArray(element: JsonElement): JsonArray? {
        when (element) {
            is JsonObject -> {
                when (val entry = element["entry"]) {
                    is JsonArray -> return entry
                    is JsonObject -> return JsonArray(listOf(entry))
                    else -> Unit
                }
                element.values.forEach { child ->
                    findEntryArray(child)?.let { return it }
                }
            }
            is JsonArray -> element.forEach { child ->
                findEntryArray(child)?.let { return it }
            }
            else -> Unit
        }
        return null
    }

    suspend fun createPlaylist(name: String, expectedScope: String? = null): Playlist = withContext(Dispatchers.IO) {
        val credentials = requireCredentials()
        check(expectedScope == null || expectedScope == connectionScope(credentials.serverUrl, credentials.username))
        val auth = NavidromeAuth.authParams(credentials.username, credentials.password)
        val response = unwrap(api(credentials).createPlaylist(auth, name).response)
        response.playlist ?: throw SubsonicApiException("Failed to create playlist")
    }

    suspend fun deletePlaylist(id: String) = withContext(Dispatchers.IO) {
        require(id.isNotBlank()) { "Playlist id is blank" }
        unwrap(api().deletePlaylist(authParams(), id).response)
    }

    suspend fun getStarred(): List<Song> {
        val response = unwrap(api().getStarred(authParams()).response)
        return response.starred?.song.orEmpty()
    }

    suspend fun getStarredAlbums(): List<Album> {
        val response = unwrap(api().getStarred(authParams()).response)
        return response.starred?.album.orEmpty()
    }

    suspend fun star(id: String) {
        unwrap(api().star(authParams(), id).response)
    }

    suspend fun unstar(id: String) {
        unwrap(api().unstar(authParams(), id).response)
    }

    suspend fun starAlbum(albumId: String) {
        unwrap(api().starAlbum(authParams(), albumId).response)
    }

    suspend fun unstarAlbum(albumId: String) {
        unwrap(api().unstarAlbum(authParams(), albumId).response)
    }

    suspend fun isStarred(songId: String): Boolean {
        return getStarred().any { it.id == songId }
    }

    suspend fun isAlbumStarred(albumId: String): Boolean {
        return getStarredAlbums().any { it.id == albumId }
    }

    /**
     * Notify the Subsonic server of playback.
     * [submission]=false is "now playing"; true counts as a completed listen / play-count bump.
     */
    suspend fun scrobble(songId: String, submission: Boolean) = withContext(Dispatchers.IO) {
        runCatching {
            unwrap(api().scrobble(authParams(), songId, submission).response)
        }
    }

    /**
     * The play queue saved on the server (Subsonic `getPlayQueue`), shared by every client of
     * this account. Returns null when nothing is saved.
     */
    suspend fun getPlayQueue(): ServerPlayQueue? = withContext(Dispatchers.IO) {
        val raw = fetchSubsonicRaw("getPlayQueue.view")
        val response = json.parseToJsonElement(raw).jsonObject["subsonic-response"]?.jsonObject
            ?: return@withContext null
        if (softString(response["status"]) != "ok") {
            val message = (response["error"] as? JsonObject)?.get("message")?.let(::softString)
            throw SubsonicApiException(message?.ifBlank { null } ?: "getPlayQueue failed")
        }
        val queue = response["playQueue"] as? JsonObject ?: return@withContext null
        val entries = when (val entry = queue["entry"]) {
            is JsonArray -> entry
            is JsonObject -> JsonArray(listOf(entry))
            else -> JsonArray(emptyList())
        }
        val songs = entries.mapNotNull(::parseSong)
        if (songs.isEmpty()) return@withContext null
        ServerPlayQueue(
            songs = songs,
            currentId = softString(queue["current"]).ifBlank { null },
            positionMs = softLong(queue["position"])?.coerceAtLeast(0L) ?: 0L,
            changedAtMs = parseSongCreatedInstant(softString(queue["changed"]))?.toEpochMilli(),
            changedBy = softString(queue["changedBy"]).ifBlank { null },
        )
    }

    /**
     * Saves the play queue on the server (Subsonic `savePlayQueue`). [clientName] replaces the
     * usual client id so the server records which device wrote the queue (`changedBy`).
     */
    suspend fun savePlayQueue(
        songIds: List<String>,
        currentId: String,
        positionMs: Long,
        clientName: String,
    ) = withContext(Dispatchers.IO) {
        if (songIds.isEmpty() || currentId !in songIds) return@withContext
        val credentials = requireCredentials()
        val url = "${credentials.serverUrl}/rest/savePlayQueue.view".toHttpUrlOrNull()
            ?: throw IllegalArgumentException("Invalid server URL")
        // Long queues only fit in a form body; servers without OpenSubsonic formPost get a
        // shorter window around the current song in the URL instead.
        val usePost = supportsFormPost(credentials)
        val ids = queueWindow(songIds, currentId, if (usePost) MAX_POST_QUEUE_IDS else MAX_GET_QUEUE_IDS)
        val fields = (NavidromeAuth.authParams(credentials.username, credentials.password) + ("c" to clientName))
            .toList() + ids.map { "id" to it } +
            listOf("current" to currentId, "position" to positionMs.coerceAtLeast(0L).toString())
        val builder = if (usePost) {
            val form = FormBody.Builder().apply { fields.forEach { (key, value) -> add(key, value) } }.build()
            Request.Builder().url(url).post(form)
        } else {
            val query = url.newBuilder().apply { fields.forEach { (key, value) -> addQueryParameter(key, value) } }
            Request.Builder().url(query.build()).get()
        }
        httpClient.newCall(builder.header("Accept", "application/json").build()).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw SubsonicApiException("HTTP ${response.code} from savePlayQueue")
            val status = runCatching {
                softString(json.parseToJsonElement(body).jsonObject["subsonic-response"]?.jsonObject?.get("status"))
            }.getOrNull()
            if (status != "ok") throw SubsonicApiException("savePlayQueue failed")
        }
        Unit
    }

    private var formPostSupport: Pair<String, Boolean>? = null

    private fun supportsFormPost(credentials: ServerCredentials): Boolean {
        formPostSupport?.takeIf { it.first == credentials.serverUrl }?.let { return it.second }
        val supported = runCatching {
            val raw = fetchSubsonicRaw("getOpenSubsonicExtensions.view")
            val response = json.parseToJsonElement(raw).jsonObject["subsonic-response"]?.jsonObject
            (response?.get("openSubsonicExtensions") as? JsonArray).orEmpty().any { extension ->
                softString((extension as? JsonObject)?.get("name")) == "formPost"
            }
        }.getOrDefault(false)
        formPostSupport = credentials.serverUrl to supported
        return supported
    }

    private fun queueWindow(ids: List<String>, currentId: String, max: Int): List<String> {
        if (ids.size <= max) return ids
        val index = ids.indexOf(currentId).coerceAtLeast(0)
        val start = (index - max / 5).coerceIn(0, ids.size - max)
        return ids.subList(start, start + max)
    }

    fun streamUrl(songId: String, maxBitRateKbps: Int? = null): String =
        getStreamUrl(songId, maxBitRateKbps)

    suspend fun getAlbums(size: Int? = null): List<Album> {
        return collectOffsetPages(
            limit = size,
            keySelector = Album::id,
        ) { offset, pageSize ->
            getAlbumsPage(offset = offset, size = pageSize)
        }
    }

    suspend fun getAlbumsPage(offset: Int, size: Int): List<Album> {
        if (size <= 0) return emptyList()
        val response = unwrap(
            api().getAlbumList2(
                auth = authParams(),
                type = "alphabeticalByName",
                size = size,
                offset = offset.coerceAtLeast(0),
            ).response,
        )
        return response.albumList2?.album.orEmpty()
    }

    suspend fun getArtists(): List<Artist> {
        val response = unwrap(api().getArtists(authParams()).response)
        return response.artists?.index.orEmpty().flatMap { it.artist }
    }

    /**
     * Browse songs for Library. Uses search3 with a broad query; Navidrome accepts "*".
     */
    suspend fun getLibrarySongs(size: Int? = null): List<Song> {
        return collectOffsetPages(
            limit = size,
            keySelector = Song::id,
        ) { offset, pageSize ->
            getLibrarySongsPage(offset = offset, size = pageSize)
        }
    }

    suspend fun getLibrarySongsPage(offset: Int, size: Int): List<Song> {
        if (size <= 0) return emptyList()
        val response = unwrap(
            api().search3(
                auth = authParams(),
                query = "*",
                songCount = size,
                songOffset = offset.coerceAtLeast(0),
                albumCount = 0,
                artistCount = 0,
            ).response,
        )
        return response.searchResult3?.song.orEmpty()
    }

    suspend fun getRecentlyAddedAlbums(size: Int = 20): List<Album> {
        val response = unwrap(api().getAlbumList2(authParams(), type = "newest", size = size).response)
        return response.albumList2?.album.orEmpty()
    }

    suspend fun getRecentlyAddedSongs(albumCount: Int = 20, limit: Int = 20): List<Song> {
        val albums = getRecentlyAddedAlbums(albumCount)
        if (albums.isEmpty()) return emptyList()
        val songs = coroutineScope {
            albums.map { album ->
                async {
                    runCatching { getAlbumSongs(album.id) }.getOrDefault(emptyList())
                }
            }.flatMap { it.await() }
        }
        return songs
            .sortedByDescending { song -> parseSongCreatedInstant(song.created) ?: Instant.EPOCH }
            .distinctBy { it.id }
            .take(limit)
    }

    suspend fun getRecentlyPlayedAlbums(size: Int = 20): List<Album> {
        val response = unwrap(api().getAlbumList2(authParams(), type = "recent", size = size).response)
        return response.albumList2?.album.orEmpty()
    }

    suspend fun getTopRatedAlbums(size: Int = 20): List<Album> {
        val response = unwrap(api().getAlbumList2(authParams(), type = "highest", size = size).response)
        return response.albumList2?.album.orEmpty()
    }

    suspend fun getMostPlayedAlbums(size: Int = 20): List<Album> {
        val response = unwrap(api().getAlbumList2(authParams(), type = "frequent", size = size).response)
        return response.albumList2?.album.orEmpty()
    }

    suspend fun getAlbumSongs(albumId: String): List<Song> {
        val response = unwrap(api().getAlbum(authParams(), albumId).response)
        val album = response.album ?: return emptyList()
        return album.song.map {
            it.copy(albumId = it.albumId ?: albumId, albumArtist = it.albumArtist ?: album.artist)
        }
    }

    suspend fun getAlbum(albumId: String): Album? {
        val detail = unwrap(api().getAlbum(authParams(), albumId).response).album ?: return null
        return Album(
            id = detail.id,
            name = detail.name,
            artist = detail.artist,
            coverArt = detail.coverArt,
            songCount = detail.song.size,
        )
    }

    suspend fun getArtistDetail(artistId: String): ArtistDetail? {
        val response = unwrap(api().getArtist(authParams(), artistId).response)
        return response.artist
    }

    suspend fun getArtistInfo(artistId: String): ArtistInfo? {
        val response = unwrap(api().getArtistInfo(authParams(), artistId).response)
        return response.artistInfo
    }

    /**
     * Fetches lyrics for a song, timed when the server has them. Prefers OpenSubsonic
     * [getLyricsBySongId], then falls back to classic artist/title [getLyrics].
     */
    suspend fun getSongLyrics(
        songId: String,
        artist: String?,
        title: String?,
    ): SongLyrics? = withContext(Dispatchers.IO) {
        if (songId.isNotBlank()) {
            val byId = runCatching {
                val response = unwrap(api().getLyricsBySongId(authParams(), songId).response)
                response.lyricsList?.toSongLyrics()
            }.getOrNull()
            if (byId != null) return@withContext byId
        }

        val artistQuery = artist?.trim().orEmpty()
        val titleQuery = title?.trim().orEmpty()
        if (artistQuery.isBlank() && titleQuery.isBlank()) return@withContext null

        val classic = runCatching {
            val response = unwrap(api().getLyrics(authParams(), artistQuery, titleQuery).response)
            response.lyrics?.value
        }.getOrNull()

        classic?.let(LyricsText::parse)
    }

    private fun LyricsList.toSongLyrics(): SongLyrics? {
        val candidates = structuredLyrics.filter { entry -> entry.line.any { it.value.isNotBlank() } }
        val main = candidates.filter { it.kind.equals("main", ignoreCase = true) }.ifEmpty { candidates }
        val preferred = main.firstOrNull { it.synced } ?: main.firstOrNull() ?: return null
        return if (preferred.synced && preferred.line.all { it.start != null }) {
            SongLyrics(preferred.line.map { SongLyricsLine(it.start, it.value.trim()) }.sortedBy { it.startMs })
        } else {
            LyricsText.parse(preferred.line.joinToString("\n") { it.value.trim() })
        }
    }

    suspend fun getArtistSongs(artistId: String): List<Song> {
        val artist = getArtistDetail(artistId) ?: return emptyList()
        return getArtistSongsFromAlbums(artist.album)
    }

    suspend fun getArtistWithSongs(artistId: String): Pair<ArtistDetail?, List<Song>> {
        val artist = getArtistDetail(artistId) ?: return null to emptyList()
        return artist to getArtistSongsFromAlbums(artist.album)
    }

    private suspend fun getArtistSongsFromAlbums(albums: List<Album>): List<Song> {
        if (albums.isEmpty()) return emptyList()
        val songs = mutableListOf<Song>()
        for (album in albums) {
            songs += getAlbumSongs(album.id)
        }
        return songs
    }

    fun resolveArtistImageUrl(
        artistInfo: ArtistInfo?,
        artistCoverArt: String?,
        artistId: String,
        fallbackCoverArt: String? = null,
    ): String? {
        artistInfo?.largeImageUrl?.takeIf { it.isNotBlank() }?.let { return it }
        artistInfo?.mediumImageUrl?.takeIf { it.isNotBlank() }?.let { return it }
        artistInfo?.smallImageUrl?.takeIf { it.isNotBlank() }?.let { return it }
        getCoverArtUrl(artistCoverArt ?: artistId)?.let { return it }
        return getCoverArtUrl(fallbackCoverArt)
    }

    fun getStreamUrl(
        songId: String,
        maxBitRateKbps: Int? = null,
        format: String? = null,
        baseUrlOverride: String? = null,
    ): String {
        val credentials = requireCredentials()
        val serverBase = baseUrlOverride?.takeIf { it.isNotBlank() } ?: credentials.serverUrl
        val params = NavidromeAuth.streamParams(credentials.username, credentials.password)
        val base = "$serverBase/rest/stream.view".toHttpUrlOrNull()
            ?: throw IllegalArgumentException("Invalid server URL")
        val builder = base.newBuilder().addQueryParameter("id", songId)
        params.forEach { (key, value) ->
            builder.addQueryParameter(key, value)
        }
        format?.takeIf { it.isNotBlank() }?.let { value ->
            builder.addQueryParameter("format", value)
        }
        maxBitRateKbps?.takeIf { it > 0 }?.let { kbps ->
            builder.addQueryParameter("maxBitRate", kbps.toString())
        }
        return builder.build().toString()
    }

    fun getCoverArtUrl(coverArtId: String?, baseUrlOverride: String? = null): String? {
        if (coverArtId.isNullOrBlank()) return null
        if (baseUrlOverride == null) {
            coverArtUrlCache[coverArtId]?.let { return it }
        }
        val credentials = requireCredentials()
        val serverBase = baseUrlOverride?.takeIf { it.isNotBlank() } ?: credentials.serverUrl
        val params = NavidromeAuth.streamParams(credentials.username, credentials.password)
        val base = "$serverBase/rest/getCoverArt.view".toHttpUrlOrNull()
            ?: return null
        val builder = base.newBuilder().addQueryParameter("id", coverArtId)
        params.forEach { (key, value) ->
            builder.addQueryParameter(key, value)
        }
        val url = builder.build().toString()
        if (baseUrlOverride == null) {
            coverArtUrlCache[coverArtId] = url
        }
        return url
    }

    fun preferredSongCoverUrl(song: Song): String? {
        val explicitCover = song.coverArt
        if (!explicitCover.isNullOrBlank()) {
            return when {
                explicitCover.startsWith("http://") || explicitCover.startsWith("https://") -> explicitCover
                else -> getCoverArtUrl(explicitCover)
            }
        }
        val key = onlineCoverCacheKey(song.album, song.artist)
        return onlineCoverCache[key] ?: getCoverArtUrl(song.id)
    }

    suspend fun resolveSongCoverUrl(song: Song): String? {
        val explicitCover = song.coverArt
        if (!explicitCover.isNullOrBlank()) {
            return when {
                explicitCover.startsWith("http://") || explicitCover.startsWith("https://") -> explicitCover
                else -> getCoverArtUrl(explicitCover)
            }
        }

        val serverFallback = getCoverArtUrl(song.id)
        if (!musicPreferenceStore.isOnlineCoverFallbackEnabled()) return serverFallback

        if (!song.album.isNullOrBlank() && !song.artist.isNullOrBlank()) {
            if (serverFallback != null && isCoverUrlAvailable(serverFallback)) {
                return serverFallback
            }
            return fetchOnlineCoverUrl(song.album, song.artist) ?: serverFallback
        }
        return serverFallback
    }

    suspend fun downloadUrlBytes(url: String): ByteArray? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder().url(url).build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                response.body?.bytes()?.takeIf { it.isNotEmpty() }
            }
        } catch (error: Exception) {
            Log.w(TAG, "Failed to download artwork from $url", error)
            null
        }
    }

    fun invalidateCache() {
        cachedBaseUrl = null
        cachedApi = null
        cachedNativeToken = null
        coverAvailabilityCache.clear()
        onlineCoverCache.clear()
        coverArtUrlCache.clear()
    }

    private suspend fun isCoverUrlAvailable(url: String): Boolean = withContext(Dispatchers.IO) {
        coverAvailabilityCache[url]?.let { return@withContext it }
        val available = try {
            val request = Request.Builder()
                .url(url)
                .header("Range", "bytes=0-1")
                .get()
                .build()
            httpClient.newCall(request).execute().use { response ->
                // 429 means the server is busy, not that the cover is missing: keep the
                // server cover and ask again next time instead of remembering a miss.
                if (response.code == 429) return@withContext true
                response.isSuccessful
            }
        } catch (_: Exception) {
            false
        }
        coverAvailabilityCache[url] = available
        available
    }

    private suspend fun fetchOnlineCoverUrl(album: String?, artist: String?): String? = withContext(Dispatchers.IO) {
        if (album.isNullOrBlank() || artist.isNullOrBlank()) return@withContext null
        val key = onlineCoverCacheKey(album, artist)
        if (onlineCoverCache.containsKey(key)) return@withContext onlineCoverCache[key]

        val query = "release:\"$album\" AND artist:\"$artist\""
        val searchUrl = "https://musicbrainz.org/ws/2/release/".toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("query", query)
            ?.addQueryParameter("fmt", "json")
            ?.addQueryParameter("limit", "1")
            ?.build()
            ?.toString()
            ?: return@withContext null

        val mbid = try {
            val request = Request.Builder()
                .url(searchUrl)
                .header("User-Agent", "Soundnav/1.0 (missing-cover-fallback)")
                .get()
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string().orEmpty()
                val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull() ?: return@use null
                val releases = root["releases"]?.jsonArray ?: return@use null
                releases.firstOrNull()?.jsonObject?.get("id")?.jsonPrimitive?.contentOrNull
            }
        } catch (error: Exception) {
            Log.w(TAG, "MusicBrainz lookup failed for $artist - $album", error)
            null
        }

        val resolved = mbid?.let { "https://coverartarchive.org/release/$it/front-500" }
        onlineCoverCache[key] = resolved
        resolved
    }

    private fun onlineCoverCacheKey(album: String?, artist: String?): String {
        return "${artist.orEmpty().trim().lowercase()}|${album.orEmpty().trim().lowercase()}"
    }

    private companion object {
        const val TAG = "NavidromeRepository"
        const val MAX_POST_QUEUE_IDS = 1000
        const val MAX_GET_QUEUE_IDS = 100

        fun parseSongCreatedInstant(created: String?): Instant? {
            if (created.isNullOrBlank()) return null
            return runCatching { Instant.parse(created) }.getOrNull()
                ?: runCatching { Instant.parse("${created}Z") }.getOrNull()
        }
    }
}

@Serializable
private data class NativeLoginRequest(
    val username: String,
    val password: String,
)

@Serializable
private data class NativeLoginResponse(
    val token: String? = null,
    val id: String? = null,
    val name: String? = null,
)

class SubsonicApiException(message: String) : Exception(message)

/** Play queue saved on the music server by any client of the same account. */
data class ServerPlayQueue(
    val songs: List<Song>,
    val currentId: String?,
    val positionMs: Long,
    val changedAtMs: Long?,
    val changedBy: String?,
)

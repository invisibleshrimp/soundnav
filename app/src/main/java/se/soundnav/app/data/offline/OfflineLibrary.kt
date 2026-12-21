package se.soundnav.app.data.offline

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import se.soundnav.app.data.local.DownloadPreferenceStore
import se.soundnav.app.data.local.MusicPreferenceStore
import se.soundnav.app.data.local.MusicTrackTags
import se.soundnav.app.data.network.NetworkConnectivity
import se.soundnav.app.data.network.NavidromeRepository
import se.soundnav.app.data.network.model.Song
import java.io.File
import java.util.concurrent.ConcurrentHashMap

data class OfflineSongInfo(
    val id: String,
    val title: String = "",
    val artist: String? = null,
    val album: String? = null,
    val coverArt: String? = null,
    val duration: Int? = null,
    internal val musicTagsJson: String? = null,
)

enum class OfflineDownloadKind {
    Song,
    Book,
}

data class OfflineDownloadItem(
    val id: String,
    val kind: OfflineDownloadKind,
    val title: String,
    val subtitle: String? = null,
    val coverArt: String? = null,
    val bytes: Long = 0L,
    /** Track ids to remove (one song, or all tracks of a book). */
    val trackIds: List<String>,
)

data class DownloadRetryStatus(
    val title: String,
    val attempt: Int,
    val maxAttempts: Int,
    val message: String? = null,
)

data class OfflineState(
    val songIds: Set<String> = emptySet(),
    val playlistIds: Set<String> = emptySet(),
    /** Song id → download progress in `0f..1f`. Presence means download is active. */
    val songProgress: Map<String, Float> = emptyMap(),
    /** Playlist id → download progress in `0f..1f`. Presence means download is active. */
    val playlistProgress: Map<String, Float> = emptyMap(),
    /** Track id → current retry status. Failed items remain visible until retried or downloaded. */
    val retryStatus: Map<String, DownloadRetryStatus> = emptyMap(),
    val transferredBytes: Map<String, Long> = emptyMap(),
    val expectedBytes: Map<String, Long> = emptyMap(),
    val bytesPerSecond: Map<String, Long> = emptyMap(),
) {
    fun isSongDownloading(songId: String): Boolean = songId in songProgress
    fun isPlaylistDownloading(playlistId: String): Boolean = playlistId in playlistProgress
}

@Serializable
private data class OfflineSongMeta(
    val id: String,
    val title: String = "",
    val artist: String? = null,
    val album: String? = null,
    val duration: Int? = null,
    val coverArt: String? = null,
    val fileName: String,
    val downloadedAtMillis: Long = 0L,
    val musicTagsJson: String? = null,
)

@Serializable
private data class OfflineIndex(
    val songs: List<OfflineSongMeta> = emptyList(),
    val playlistIds: List<String> = emptyList(),
)

class OfflineLibrary(
    context: Context,
    private val repository: NavidromeRepository,
    private val musicPreferenceStore: MusicPreferenceStore,
    private val downloadPreferenceStore: DownloadPreferenceStore,
    private val downloadQueueStore: DownloadQueueStore,
    private val offlineBookStore: OfflineBookStore,
    private val audiobookUrl: (String) -> String?,
) {
    private val appContext = context.applicationContext
    private val rootDir = File(appContext.filesDir, "offline").apply { mkdirs() }
    private val songsDir = File(rootDir, "songs").apply { mkdirs() }
    private val indexFile = File(rootDir, "index.json")
    private val httpClient = OkHttpClient.Builder().build()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val mutex = Mutex()
    private val quotaMutex = Mutex()
    private val activeSongIds = ConcurrentHashMap.newKeySet<String>()
    private val cancelledSongIds = ConcurrentHashMap.newKeySet<String>()
    private val concurrencyMutex = Mutex()
    private var activeDownloadCount = 0
    private var reservedDownloadBytes = 0L

    private val _state = MutableStateFlow(loadState())
    val state: StateFlow<OfflineState> = _state.asStateFlow()

    init {
        // A process death during an atomic download can leave a temporary file behind. It is
        // never indexed, so remove it before calculating storage use or accepting new work.
        songsDir.listFiles { file -> file.name.endsWith(".part") }
            ?.forEach { it.delete() }
        File(rootDir, "index.json.part").delete()
    }

    fun isSongDownloaded(songId: String): Boolean = songId in _state.value.songIds

    fun isPlaylistDownloaded(playlistId: String): Boolean = playlistId in _state.value.playlistIds

    /** True if any offline track belongs to this Audiobookshelf book id. */
    fun isAbsBookDownloaded(bookId: String): Boolean {
        val prefix = "abs:$bookId:"
        return _state.value.songIds.any { it.startsWith(prefix) }
    }

    fun downloadedAbsBookIds(): Set<String> {
        return _state.value.songIds.mapNotNull { id ->
            if (!id.startsWith("abs:")) return@mapNotNull null
            val rest = id.removePrefix("abs:")
            val sep = rest.indexOf(':')
            if (sep <= 0) null else rest.substring(0, sep)
        }.toSet()
    }

    fun downloadedSongs(): List<OfflineSongInfo> {
        return readIndex().songs.map {
            OfflineSongInfo(
                id = it.id,
                title = it.title,
                artist = it.artist,
                album = it.album,
                coverArt = it.coverArt,
                duration = it.duration,
                musicTagsJson = it.musicTagsJson,
            )
        }
    }

    fun offlineBookTracks(bookId: String): List<Song> = offlineBookStore.get(bookId)
        ?.playableTracks({ localUriForSong(it) != null }, audiobookUrl).orEmpty()

    /**
     * Music tracks and audiobooks grouped for management UI.
     * Books are collapsed to one row per Audiobookshelf item id.
     */
    fun listDownloadItems(): List<OfflineDownloadItem> {
        val songs = readIndex().songs
        val music = mutableListOf<OfflineDownloadItem>()
        val books = linkedMapOf<String, MutableList<OfflineSongMeta>>()

        for (meta in songs) {
            if (meta.id.startsWith("abs:")) {
                val rest = meta.id.removePrefix("abs:")
                val sep = rest.indexOf(':')
                if (sep <= 0) continue
                val bookId = rest.substring(0, sep)
                books.getOrPut(bookId) { mutableListOf() }.add(meta)
            } else {
                music += OfflineDownloadItem(
                    id = meta.id,
                    kind = OfflineDownloadKind.Song,
                    title = meta.title.ifBlank { meta.id },
                    subtitle = listOfNotNull(meta.artist, meta.album)
                        .filter { it.isNotBlank() }
                        .joinToString(" · ")
                        .ifBlank { null },
                    coverArt = meta.coverArt,
                    bytes = fileSize(meta.fileName),
                    trackIds = listOf(meta.id),
                )
            }
        }

        val bookItems = books.map { (bookId, tracks) ->
            val first = tracks.first()
            OfflineDownloadItem(
                id = bookId,
                kind = OfflineDownloadKind.Book,
                title = first.album?.takeIf { it.isNotBlank() } ?: first.title,
                subtitle = first.artist,
                coverArt = first.coverArt,
                bytes = tracks.sumOf { fileSize(it.fileName) },
                trackIds = tracks.map { it.id },
            )
        }

        return music.sortedBy { it.title.lowercase() } +
            bookItems.sortedBy { it.title.lowercase() }
    }

    fun totalDownloadBytes(): Long = listDownloadItems().sumOf { it.bytes }

    fun localUriForSong(songId: String): Uri? {
        val meta = readIndex().songs.firstOrNull { it.id == songId } ?: return null
        val file = File(songsDir, meta.fileName)
        return if (file.exists()) Uri.fromFile(file) else null
    }

    /** Adds work durably; WorkManager waits for configured network/charging constraints. */
    suspend fun downloadSong(song: Song) {
        if (isSongDownloaded(song.id)) return
        downloadQueueStore.enqueue(song)
        if (!downloadQueueStore.paused.value) DownloadQueueWorker.schedule(appContext)
    }

    fun cancelQueuedSong(songId: String) {
        cancelledSongIds.add(songId)
        downloadQueueStore.remove(songId)
    }

    suspend fun downloadSongNow(song: Song) = withContext(Dispatchers.IO) {
        ensureDownloadAllowed()
        if (isSongDownloaded(song.id)) return@withContext
        if (!activeSongIds.add(song.id)) return@withContext
        cancelledSongIds.remove(song.id)
        setSongProgress(song.id, 0f)
        try {
            withDownloadSlot { downloadSongWithRetries(song) }
        } finally {
            activeSongIds.remove(song.id)
            clearSongProgress(song.id)
            _state.update { it.copy(
                transferredBytes = it.transferredBytes - song.id,
                expectedBytes = it.expectedBytes - song.id,
                bytesPerSecond = it.bytesPerSecond - song.id,
            ) }
        }
    }


    suspend fun downloadPlaylist(playlistId: String, songs: List<Song>) = withContext(Dispatchers.IO) {
        if (songs.isEmpty()) return@withContext
        if (songs.all { it.id.startsWith("abs:$playlistId:") }) offlineBookStore.remember(playlistId, songs)
        if (songs.all { isSongDownloaded(it.id) }) {
            markPlaylistDownloaded(playlistId)
            return@withContext
        }
        val title = songs.first().album ?: songs.first().artist ?: playlistId
        songs.filterNot { isSongDownloaded(it.id) }.forEach {
            downloadQueueStore.enqueue(it, playlistId, title)
        }
        if (!downloadQueueStore.paused.value) DownloadQueueWorker.schedule(appContext)
    }

    suspend fun markPlaylistDownloaded(playlistId: String) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val index = readIndex()
            if (playlistId !in index.playlistIds) {
                writeIndex(index.copy(playlistIds = index.playlistIds + playlistId))
                refreshState()
            }
        }
    }

    suspend fun removeSong(songId: String) = withContext(Dispatchers.IO) {
        cancelQueuedSong(songId)
        mutex.withLock {
            val index = readIndex()
            val meta = index.songs.firstOrNull { it.id == songId }
            if (meta != null) {
                File(songsDir, meta.fileName).delete()
            }
            writeIndex(
                index.copy(
                    songs = index.songs.filterNot { it.id == songId },
                    playlistIds = index.playlistIds.filter { playlistId ->
                        playlistId != songId
                    },
                ),
            )
            refreshState()
        }
    }

    suspend fun removePlaylistDownload(playlistId: String, songIds: List<String>) =
        withContext(Dispatchers.IO) {
            songIds.forEach(::cancelQueuedSong)
            mutex.withLock {
                val index = readIndex()
                songIds.forEach { id ->
                    index.songs.firstOrNull { it.id == id }?.let { meta ->
                        File(songsDir, meta.fileName).delete()
                    }
                }
                writeIndex(
                    index.copy(
                        songs = index.songs.filterNot { it.id in songIds },
                        playlistIds = index.playlistIds.filterNot { it == playlistId },
                    ),
                )
                refreshState()
            }
        }

    suspend fun removeDownloadItem(item: OfflineDownloadItem) = withContext(Dispatchers.IO) {
        item.trackIds.forEach(::cancelQueuedSong)
        mutex.withLock {
            val index = readIndex()
            val ids = item.trackIds.toSet()
            ids.forEach { id ->
                index.songs.firstOrNull { it.id == id }?.let { meta ->
                    File(songsDir, meta.fileName).delete()
                }
            }
            writeIndex(
                index.copy(
                    songs = index.songs.filterNot { it.id in ids },
                    playlistIds = when (item.kind) {
                        OfflineDownloadKind.Book ->
                            index.playlistIds.filterNot { it == item.id }
                        OfflineDownloadKind.Song -> index.playlistIds
                    },
                ),
            )
            refreshState()
        }
    }

    suspend fun removeAllDownloads() = withContext(Dispatchers.IO) {
        downloadQueueStore.all().forEach { cancelQueuedSong(it.id) }
        mutex.withLock {
            val index = readIndex()
            index.songs.forEach { meta ->
                File(songsDir, meta.fileName).delete()
            }
            writeIndex(OfflineIndex())
            refreshState()
        }
    }

    suspend fun removeAudiobooks(bookIds: Set<String>) = withContext(Dispatchers.IO) {
        if (bookIds.isEmpty()) return@withContext
        val ids = bookIds.flatMap { bookId ->
            val prefix = "abs:$bookId:"
            (readIndex().songs.map { it.id } + downloadQueueStore.all().map { it.id })
                .filter { it.startsWith(prefix) }
        }.toSet()
        ids.forEach(::cancelQueuedSong)
        mutex.withLock {
            val index = readIndex()
            index.songs.filter { it.id in ids }.forEach { File(songsDir, it.fileName).delete() }
            writeIndex(index.copy(
                songs = index.songs.filterNot { it.id in ids },
                playlistIds = index.playlistIds.filterNot { it in bookIds },
            ))
            refreshState()
        }
    }

    suspend fun cleanOldDownloads(ageDays: Int, completedBookIds: Set<String>) = withContext(Dispatchers.IO) {
        if (ageDays <= 0) return@withContext
        val cutoff = System.currentTimeMillis() - ageDays * 86_400_000L
        mutex.withLock {
            val index = readIndex()
            val expired = index.songs.filter { meta ->
                meta.downloadedAtMillis > 0L && meta.downloadedAtMillis < cutoff &&
                    (!meta.id.startsWith("abs:") || completedBookIds.any { meta.id.startsWith("abs:$it:") })
            }
            if (expired.isEmpty()) return@withLock
            expired.forEach { File(songsDir, it.fileName).delete() }
            val ids = expired.map { it.id }.toSet()
            writeIndex(index.copy(songs = index.songs.filterNot { it.id in ids }))
            refreshState()
        }
    }

    /**
     * Keeps one chapter (or the next queued audiobook) ahead of playback. This deliberately
     * downloads a single track, not an entire book, so the setting remains storage-friendly.
     */
    suspend fun autoDownloadNextAudiobookTrack(queue: List<Song>, currentIndex: Int) {
        if (!downloadPreferenceStore.isAutoDownloadNextAudiobookEnabled()) return
        val next = queue.drop(currentIndex + 1).firstOrNull { song ->
            song.id.startsWith("abs:") && !isSongDownloaded(song.id)
        } ?: return
        runCatching { downloadSong(next) }
    }

    private suspend fun <T> withDownloadSlot(block: suspend () -> T): T {
        while (true) {
            val acquired = concurrencyMutex.withLock {
                if (activeDownloadCount < downloadPreferenceStore.getConcurrentDownloads()) {
                    activeDownloadCount++
                    true
                } else {
                    false
                }
            }
            if (acquired) break
            delay(SLOT_POLL_MILLIS)
        }
        try {
            return block()
        } finally {
            concurrencyMutex.withLock { activeDownloadCount-- }
        }
    }

    private fun fileSize(fileName: String): Long {
        val file = File(songsDir, fileName)
        return if (file.exists()) file.length() else 0L
    }

    private suspend fun downloadSongWithRetries(song: Song) {
        var lastError: Exception? = null
        repeat(MAX_DOWNLOAD_ATTEMPTS) { attemptIndex ->
            val attempt = attemptIndex + 1
            setRetryStatus(song.id, DownloadRetryStatus(song.displayTitle, attempt, MAX_DOWNLOAD_ATTEMPTS))
            try {
                downloadSongOnce(song)
                clearRetryStatus(song.id)
                return
            } catch (error: Exception) {
                if (error is CancellationException || error is DownloadItemCancelledException ||
                    error is DownloadItemPausedException) throw error
                if (error is DownloadBlockedException || error is DownloadQuotaExceededException) {
                    setRetryStatus(
                        song.id,
                        DownloadRetryStatus(song.displayTitle, attempt, MAX_DOWNLOAD_ATTEMPTS, error.message),
                    )
                    throw error
                }
                lastError = error
                if (attempt < MAX_DOWNLOAD_ATTEMPTS) {
                    setRetryStatus(
                        song.id,
                        DownloadRetryStatus(song.displayTitle, attempt, MAX_DOWNLOAD_ATTEMPTS, "Retrying"),
                    )
                    delay(RETRY_BACKOFF_MILLIS * attempt)
                }
            }
        }
        setRetryStatus(
            song.id,
            DownloadRetryStatus(
                song.displayTitle,
                MAX_DOWNLOAD_ATTEMPTS,
                MAX_DOWNLOAD_ATTEMPTS,
                "Couldn't download",
            ),
        )
        throw lastError ?: IllegalStateException("Download failed")
    }

    private suspend fun downloadSongOnce(song: Song) {
        if (isSongDownloaded(song.id)) return
        val fileName = safeFileName(song.id)
        val target = File(songsDir, fileName)
        downloadToFile(song.id, resolveStreamUrl(song), target) { progress -> setSongProgress(song.id, progress) }
        mutex.withLock {
            if (song.id in cancelledSongIds || !downloadQueueStore.contains(song.id)) {
                target.delete()
                throw DownloadItemCancelledException()
            }
            if (song.id in readIndex().songs.map { it.id }) return@withLock
            val index = readIndex()
            val meta = OfflineSongMeta(
                id = song.id,
                title = song.displayTitle,
                artist = song.artist,
                album = song.album,
                duration = song.duration,
                coverArt = song.coverArt,
                fileName = fileName,
                downloadedAtMillis = System.currentTimeMillis(),
                musicTagsJson = Json.encodeToString(MusicTrackTags(song)),
            )
            writeIndex(index.copy(songs = index.songs.filterNot { it.id == song.id } + meta))
            refreshState()
        }
    }

    private suspend fun downloadToFile(songId: String, url: String, target: File, onProgress: (Float) -> Unit) {
        val request = Request.Builder().url(url).get().build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Download failed: HTTP ${response.code}")
            }
            val body = response.body ?: throw IllegalStateException("Empty download body")
            val contentLength = body.contentLength()
            if (contentLength > 0) _state.update {
                it.copy(expectedBytes = it.expectedBytes + (songId to contentLength))
            }
            reserveStorage(contentLength)
            var reservedForRequest = contentLength.coerceAtLeast(0L)
            val temporary = File(target.parentFile, "${target.name}.part")
            temporary.delete()
            try {
                temporary.outputStream().use { output ->
                    body.byteStream().use { input ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        var totalRead = 0L
                        var lastReported = -1
                        val startedAt = android.os.SystemClock.elapsedRealtime()
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            if (songId in cancelledSongIds || !downloadQueueStore.contains(songId)) {
                                throw DownloadItemCancelledException()
                            }
                            if (downloadQueueStore.isItemPaused(songId)) throw DownloadItemPausedException()
                            if (downloadQueueStore.paused.value) throw CancellationException("Download paused")
                            val read = input.read(buffer)
                            if (read < 0) break
                            if (contentLength <= 0L) {
                                reserveUnknownStorage(read.toLong())
                                reservedForRequest += read
                            }
                            output.write(buffer, 0, read)
                            totalRead += read
                            val elapsed = (android.os.SystemClock.elapsedRealtime() - startedAt).coerceAtLeast(1L)
                            if (totalRead / 65536L != (totalRead - read) / 65536L || read < 0) {
                                _state.update { state -> state.copy(
                                    transferredBytes = state.transferredBytes + (songId to totalRead),
                                    bytesPerSecond = state.bytesPerSecond + (songId to totalRead * 1000L / elapsed),
                                ) }
                            }
                            if (contentLength > 0L) {
                                val percent = ((totalRead * 100) / contentLength)
                                    .toInt()
                                    .coerceIn(0, 100)
                                if (percent != lastReported) {
                                    lastReported = percent
                                    onProgress(percent / 100f)
                                }
                            } else if (lastReported < 0) {
                                lastReported = 0
                                onProgress(0f)
                            }
                        }
                    }
                }
                currentCoroutineContext().ensureActive()
                if (songId in cancelledSongIds || !downloadQueueStore.contains(songId)) {
                    throw DownloadItemCancelledException()
                }
                if (downloadQueueStore.isItemPaused(songId)) throw DownloadItemPausedException()
                if (target.exists()) target.delete()
                if (!temporary.renameTo(target)) throw IllegalStateException("Couldn't save download")
                onProgress(1f)
            } catch (error: Exception) {
                temporary.delete()
                throw error
            } finally {
                releaseStorage(reservedForRequest)
            }
        }
    }

    private suspend fun reserveStorage(contentLength: Long) {
        val limit = downloadPreferenceStore.getStorageLimitBytes()
        if (limit <= 0L || contentLength <= 0L) return
        quotaMutex.withLock {
            if (totalDownloadBytes() + reservedDownloadBytes + contentLength > limit) {
                throw DownloadQuotaExceededException()
            }
            reservedDownloadBytes += contentLength
        }
    }

    private suspend fun reserveUnknownStorage(additionalBytes: Long) {
        val limit = downloadPreferenceStore.getStorageLimitBytes()
        if (limit <= 0L) return
        quotaMutex.withLock {
            if (totalDownloadBytes() + reservedDownloadBytes + additionalBytes > limit) {
                throw DownloadQuotaExceededException()
            }
            reservedDownloadBytes += additionalBytes
        }
    }

    private suspend fun releaseStorage(reservedBytes: Long) {
        if (reservedBytes <= 0L) return
        quotaMutex.withLock {
            reservedDownloadBytes = (reservedDownloadBytes - reservedBytes).coerceAtLeast(0L)
        }
    }

    private fun resolveStreamUrl(song: Song): String {
        val path = song.path?.trim().orEmpty()
        if (path.startsWith("http://") || path.startsWith("https://")) return path
        val maxBitRate = musicPreferenceStore.getMaxBitRateKbps().takeIf { it > 0 }
        return repository.streamUrl(song.id, maxBitRate)
    }

    private fun ensureDownloadAllowed() {
        val wifiOnly = downloadPreferenceStore.isWifiOnly()
        val allowed = if (wifiOnly) {
            NetworkConnectivity.isUnmeteredWifi(appContext)
        } else {
            NetworkConnectivity.isNetworkConnected(appContext)
        }
        if (!allowed) {
            throw DownloadBlockedException()
        }
    }

    private fun safeFileName(songId: String): String {
        return songId.replace(Regex("[^A-Za-z0-9._-]"), "_") + ".audio"
    }

    private fun setSongProgress(songId: String, progress: Float) {
        _state.update {
            it.copy(songProgress = it.songProgress + (songId to progress.coerceIn(0f, 1f)))
        }
    }

    private fun clearSongProgress(songId: String) {
        _state.update {
            it.copy(songProgress = it.songProgress - songId)
        }
    }

    private fun setRetryStatus(songId: String, status: DownloadRetryStatus) {
        _state.update { it.copy(retryStatus = it.retryStatus + (songId to status)) }
    }

    private fun clearRetryStatus(songId: String) {
        _state.update { it.copy(retryStatus = it.retryStatus - songId) }
    }

    private fun setPlaylistProgress(playlistId: String, progress: Float) {
        _state.update {
            it.copy(
                playlistProgress = it.playlistProgress + (playlistId to progress.coerceIn(0f, 1f)),
            )
        }
    }

    private fun clearPlaylistProgress(playlistId: String) {
        _state.update {
            it.copy(playlistProgress = it.playlistProgress - playlistId)
        }
    }

    private fun loadState(): OfflineState {
        val index = readIndex()
        return OfflineState(
            songIds = index.songs.map { it.id }.toSet(),
            playlistIds = index.playlistIds.toSet(),
        )
    }

    private fun refreshState() {
        val index = readIndex()
        _state.update {
            it.copy(
                songIds = index.songs.map { song -> song.id }.toSet(),
                playlistIds = index.playlistIds.toSet(),
            )
        }
    }

    private fun readIndex(): OfflineIndex {
        if (!indexFile.exists()) return OfflineIndex()
        return runCatching {
            json.decodeFromString(OfflineIndex.serializer(), indexFile.readText())
        }.getOrDefault(OfflineIndex())
    }

    private fun writeIndex(index: OfflineIndex) {
        val temporary = File(rootDir, "index.json.part")
        temporary.writeText(json.encodeToString(OfflineIndex.serializer(), index))
        if (!temporary.renameTo(indexFile)) {
            throw IllegalStateException("Couldn't update offline download index")
        }
    }

    private companion object {
        const val MAX_DOWNLOAD_ATTEMPTS = 3
        const val RETRY_BACKOFF_MILLIS = 1_000L
        const val SLOT_POLL_MILLIS = 100L
    }
}

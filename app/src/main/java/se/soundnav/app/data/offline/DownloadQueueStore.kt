package se.soundnav.app.data.offline

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import se.soundnav.app.data.network.model.Song

@Serializable
data class QueuedDownload(
    val id: String,
    val title: String,
    val artist: String? = null,
    val album: String? = null,
    val coverArt: String? = null,
    val duration: Int? = null,
    val estimatedBytes: Long? = null,
    val path: String? = null,
    val queuedAtMillis: Long = System.currentTimeMillis(),
    val attempts: Int = 0,
    val lastError: String? = null,
    val paused: Boolean = false,
    val groupId: String? = null,
    val groupTitle: String? = null,
) {
    fun toSong(): Song = Song(
        id = id,
        title = title,
        artist = artist,
        album = album,
        coverArt = coverArt,
        duration = duration,
        path = path,
    )

    companion object {
        fun from(song: Song) = QueuedDownload(
            id = song.id,
            title = song.displayTitle,
            artist = song.artist,
            album = song.album,
            coverArt = song.coverArt?.takeUnless { it.startsWith("http://") || it.startsWith("https://") },
            duration = song.duration,
            estimatedBytes = song.duration?.takeIf { it > 0 }?.times(16_000L),
            // Re-resolve authenticated URLs in the worker; never persist access tokens here.
            path = song.path?.takeUnless { it.startsWith("http://") || it.startsWith("https://") },
        )
    }
}

@Serializable
data class QueuedDownloadGroup(
    val id: String,
    val trackIds: Set<String>,
)

class DownloadQueueStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }
    private val _queue = MutableStateFlow(read())
    private var groups = readGroups()
    val queue: StateFlow<List<QueuedDownload>> = _queue.asStateFlow()
    private val _paused = MutableStateFlow(prefs.getBoolean(KEY_PAUSED, false))
    val paused: StateFlow<Boolean> = _paused.asStateFlow()

    @Synchronized
    fun all(): List<QueuedDownload> = _queue.value

    private fun read(): List<QueuedDownload> = runCatching {
        json.decodeFromString<List<QueuedDownload>>(prefs.getString(KEY_QUEUE, "[]") ?: "[]")
    }.getOrDefault(emptyList())

    private fun readGroups(): List<QueuedDownloadGroup> = runCatching {
        json.decodeFromString<List<QueuedDownloadGroup>>(prefs.getString(KEY_GROUPS, "[]") ?: "[]")
    }.getOrDefault(emptyList())

    @Synchronized
    fun enqueue(song: Song, groupId: String? = null, groupTitle: String? = null) {
        if (all().none { it.id == song.id }) {
            val queue = all() + QueuedDownload.from(song).copy(groupId = groupId, groupTitle = groupTitle)
            write(queue)
        }
        if (groupId != null) {
            val existing = groups.firstOrNull { it.id == groupId }
            groups = groups.filterNot { it.id == groupId } +
                QueuedDownloadGroup(groupId, existing?.trackIds.orEmpty() + song.id)
            writeGroups()
        }
    }

    @Synchronized
    fun remove(songId: String) {
        write(all().filterNot { it.id == songId })
        groups = groups.map { it.copy(trackIds = it.trackIds - songId) }
            .filter { it.trackIds.isNotEmpty() }
        writeGroups()
    }

    @Synchronized
    fun complete(songId: String, isDownloaded: (String) -> Boolean): List<String> {
        write(all().filterNot { it.id == songId })
        val completed = groups.filter { group -> group.trackIds.all(isDownloaded) }.map { it.id }
        if (completed.isNotEmpty()) {
            groups = groups.filterNot { it.id in completed }
            writeGroups()
        }
        return completed
    }

    @Synchronized
    fun markFailed(songId: String, error: Throwable) {
        write(all().map { entry ->
            if (entry.id == songId) entry.copy(
                attempts = entry.attempts + 1,
                // Network errors can contain authenticated stream URLs. Never persist them.
                lastError = when (error) {
                    is DownloadQuotaExceededException -> "Storage limit reached"
                    else -> "Download failed. Tap Retry to try again."
                },
            ) else entry
        })
    }

    @Synchronized
    fun contains(songId: String): Boolean = all().any { it.id == songId }

    @Synchronized
    fun isItemPaused(songId: String): Boolean = all().firstOrNull { it.id == songId }?.paused == true

    @Synchronized
    fun setItemPaused(songId: String, paused: Boolean) {
        write(all().map { if (it.id == songId) it.copy(paused = paused) else it })
    }

    @Synchronized
    fun setPaused(paused: Boolean) {
        prefs.edit().putBoolean(KEY_PAUSED, paused).apply()
        _paused.value = paused
    }

    @Synchronized
    fun retry(songId: String) {
        write(all().map { entry ->
            if (entry.id == songId) entry.copy(lastError = null) else entry
        })
    }

    @Synchronized
    fun clear() {
        write(emptyList())
        groups = emptyList()
        writeGroups()
    }

    private fun writeGroups() {
        prefs.edit().putString(KEY_GROUPS, json.encodeToString(groups)).apply()
    }

    private fun write(queue: List<QueuedDownload>) {
        prefs.edit().putString(KEY_QUEUE, json.encodeToString(queue)).apply()
        _queue.value = queue
    }

    private companion object {
        const val PREFS_NAME = "soundnav_download_queue"
        const val KEY_QUEUE = "queue"
        const val KEY_GROUPS = "groups"
        const val KEY_PAUSED = "paused"
    }
}

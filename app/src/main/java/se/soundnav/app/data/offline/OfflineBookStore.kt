package se.soundnav.app.data.offline

import android.content.Context
import android.content.SharedPreferences
import java.net.URI
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import se.soundnav.app.data.network.model.Song

@Serializable
data class OfflineBookTrack(val id: String, val title: String, val duration: Int?, val relativePath: String?)
@Serializable
data class OfflineBookManifest(val scope: String, val bookId: String, val title: String,
    val author: String?, val tracks: List<OfflineBookTrack>) {
    fun playableTracks(available: (String) -> Boolean, url: (String) -> String?): List<Song> {
        if (tracks.isEmpty() || tracks.any { (it.duration ?: 0) <= 0 || !available(it.id) }) return emptyList()
        return tracks.map { Song(it.id, it.title, artist = author, album = title,
            duration = it.duration, path = it.relativePath?.let(url)) }
    }
}

/** Original file order and durations survive parallel downloads; no authenticated URL is stored. */
class OfflineBookStore internal constructor(private val prefs: SharedPreferences, private val scope: () -> String?) {
    constructor(context: Context, scope: () -> String?) : this(
        context.applicationContext.getSharedPreferences("soundnav_offline_books", Context.MODE_PRIVATE), scope)
    private val json = Json { ignoreUnknownKeys = true }
    private val lock = Any()
    fun remember(bookId: String, tracks: List<Song>, expectedScope: String? = scope()) = synchronized(lock) {
        val owner = scope() ?: return@synchronized
        if (owner != expectedScope) return@synchronized
        if (tracks.isEmpty() || tracks.any { !it.id.startsWith("abs:$bookId:") }) return@synchronized
        val manifest = OfflineBookManifest(owner, bookId, tracks.first().album.orEmpty(), tracks.first().artist,
            tracks.map { track -> OfflineBookTrack(track.id, track.title, track.duration,
                runCatching { URI(track.path.orEmpty()).rawPath }.getOrNull()?.takeIf { it.startsWith("/") && !it.startsWith("//") }) })
        check(prefs.edit().putString("$owner:$bookId", json.encodeToString(manifest)).commit())
    }
    fun get(bookId: String): OfflineBookManifest? = synchronized(lock) {
        val owner = scope() ?: return@synchronized null
        runCatching { prefs.getString("$owner:$bookId", null)?.let { json.decodeFromString<OfflineBookManifest>(it) } }
            .getOrNull()?.takeIf { it.scope == owner && it.bookId == bookId }
    }
}

internal fun preferLocalAudio(local: String?, remote: () -> String): String = local ?: remote()

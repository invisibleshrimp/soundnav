package se.soundnav.app.data.local

import android.content.Context
import android.content.SharedPreferences
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class SavedAudiobookSeek(
    val scope: String,
    val bookId: String,
    val trackId: String,
    val positionMs: Long,
    val id: String = UUID.randomUUID().toString(),
)

/** One undo point per book/account. Restoring never creates a new undo point. */
class AudiobookSeekUndoStore internal constructor(
    private val prefs: SharedPreferences,
    private val scopeProvider: () -> String?,
) {
    constructor(context: Context, scopeProvider: () -> String?) : this(
        context.applicationContext.getSharedPreferences("soundnav_seek_undo", Context.MODE_PRIVATE), scopeProvider,
    )
    private val lock = Any()
    private val json = Json { ignoreUnknownKeys = true }
    private val _revision = MutableStateFlow(0L)
    val revision = _revision.asStateFlow()
    fun currentScope(): String? = scopeProvider()

    fun get(bookId: String): SavedAudiobookSeek? = synchronized(lock) {
        val scope = currentScope() ?: return@synchronized null
        prefs.getString(key(scope, bookId), null)?.let {
            runCatching { json.decodeFromString<SavedAudiobookSeek>(it) }.getOrNull()
        }?.takeIf { it.scope == scope && it.bookId == bookId && it.trackId.startsWith("abs:$bookId:") && it.positionMs >= 0 }
    }

    fun remember(trackId: String, positionMs: Long): SavedAudiobookSeek? = synchronized(lock) {
        val scope = currentScope() ?: return@synchronized null
        val bookId = audiobookId(trackId) ?: return@synchronized null
        val point = SavedAudiobookSeek(scope, bookId, trackId, positionMs.coerceAtLeast(0L))
        // If the undo point cannot be stored, leave playback untouched instead of losing its origin.
        if (runCatching { prefs.edit().putString(key(scope, bookId), json.encodeToString(point)).apply() }.isFailure)
            return@synchronized null
        _revision.update { it + 1 }
        point
    }

    fun isCurrent(point: SavedAudiobookSeek): Boolean = synchronized(lock) {
        currentScope() == point.scope && get(point.bookId)?.id == point.id
    }

    fun consume(point: SavedAudiobookSeek) = synchronized(lock) {
        if (isCurrent(point)) {
            if (runCatching { prefs.edit().remove(key(point.scope, point.bookId)).apply() }.isSuccess)
                _revision.update { it + 1 }
        }
    }

    private fun key(scope: String, bookId: String) = "$scope:$bookId"
}

internal fun audiobookId(trackId: String?): String? {
    if (trackId?.startsWith("abs:") != true) return null
    val separator = trackId.indexOf(':', startIndex = 4)
    return if (separator > 4) trackId.substring(4, separator) else null
}

package se.soundnav.app.data.local

import android.content.Context
import android.content.SharedPreferences
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import se.soundnav.app.data.sync.RemoteAudiobookProgress
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class AudiobookProgressSnapshot(
    val scope: String,
    val bookId: String,
    val currentTimeSeconds: Double,
    val durationSeconds: Double,
    val revision: String,
    val pending: Boolean = true,
    val baseline: RemoteAudiobookProgress? = null,
    val conflict: RemoteAudiobookProgress? = null,
    val bookTitle: String = "",
)

/** The local position and its outbox entry are committed together, before contacting ABS. */
class AudiobookProgressStore internal constructor(
    private val prefs: SharedPreferences,
    private val scopeProvider: () -> String?,
) {
    constructor(context: Context, scopeProvider: () -> String? = { "legacy" }) : this(
        context.applicationContext.getSharedPreferences("soundnav_audiobook_progress", Context.MODE_PRIVATE),
        scopeProvider,
    )

    private val lock = Any()
    private val json = Json { ignoreUnknownKeys = true }
    private val _revision = MutableStateFlow(0L)
    val revision = _revision.asStateFlow()
    private fun changed() { _revision.update { it + 1 } }
    init {
        if (!prefs.contains("legacy_owner") && prefs.all.keys.any { it.startsWith("current_time_seconds_") }) {
            // Bind old unscoped data at app startup, before the user can switch accounts.
            check(prefs.edit().putString("legacy_owner", scopeProvider() ?: "unassigned").commit())
        }
    }

    fun currentScope(): String? = scopeProvider()

    fun getCurrentTimeSeconds(bookId: String): Double? = synchronized(lock) {
        val scope = currentScope() ?: return@synchronized null
        snapshot(scope, bookId)?.currentTimeSeconds ?: legacyPosition(scope, bookId)
    }

    /** Pending intentional rewinds take precedence over an older, higher server position. */
    fun resumeTimeSeconds(bookId: String, serverTime: Double?): Double? = synchronized(lock) {
        val local = getCurrentTimeSeconds(bookId)
        if (pendingForBook(bookId) != null) local else listOfNotNull(local, serverTime).maxOrNull()
    }

    fun pendingForBook(bookId: String): AudiobookProgressSnapshot? = synchronized(lock) {
        currentScope()?.let { snapshot(it, bookId) }?.takeIf { it.pending }
    }

    fun recordProgress(
        bookId: String,
        currentTimeSeconds: Double,
        durationSeconds: Double,
        allowRewind: Boolean = false,
        scope: String? = currentScope(),
        bookTitle: String = "",
    ): AudiobookProgressSnapshot? = synchronized(lock) {
        if (scope == null || bookId.isBlank() || !currentTimeSeconds.isFinite() ||
            !durationSeconds.isFinite() || durationSeconds <= 0) return@synchronized null
        val next = currentTimeSeconds.coerceIn(0.0, durationSeconds)
        val previous = snapshot(scope, bookId)?.currentTimeSeconds ?: legacyPosition(scope, bookId)
        if (!allowRewind && previous != null && next + 1.0 < previous) return@synchronized null
        val old = snapshot(scope, bookId)
        val value = AudiobookProgressSnapshot(scope, bookId, next, durationSeconds, UUID.randomUUID().toString(),
            baseline = if (old?.pending == true) old.baseline else baseline(scope, bookId),
            conflict = old?.conflict, bookTitle = bookTitle.ifBlank { old?.bookTitle.orEmpty() })
        check(prefs.edit().putString(key(scope, bookId), json.encodeToString(value)).commit()) {
            "Could not persist audiobook position"
        }
        changed()
        value
    }

    fun pending(): List<AudiobookProgressSnapshot> = synchronized(lock) {
        val scope = currentScope() ?: return@synchronized emptyList()
        prefs.all.keys.filter { it.startsWith("entry_$scope:") }
            .mapNotNull { read(it) }.filter { it.pending }
    }

    fun isCurrent(value: AudiobookProgressSnapshot): Boolean = synchronized(lock) {
        currentScope() == value.scope && snapshot(value.scope, value.bookId)?.revision == value.revision
    }

    fun current(value: AudiobookProgressSnapshot): AudiobookProgressSnapshot? = synchronized(lock) {
        snapshot(value.scope, value.bookId)?.takeIf { currentScope() == value.scope && it.revision == value.revision }
    }

    fun observeServer(scope: String, bookId: String, remote: RemoteAudiobookProgress) = synchronized(lock) {
        // Background metadata refresh must never hide another device's change from a local writer.
        if (snapshot(scope, bookId) == null) writeBaseline(scope, bookId, remote)
    }

    private fun writeBaseline(scope: String, bookId: String, remote: RemoteAudiobookProgress) {
        val encoded = json.encodeToString(remote)
        val key = "baseline_$scope:$bookId"
        if (prefs.getString(key, null) != encoded) check(prefs.edit().putString(key, encoded).commit())
    }

    fun acceptServerForPlayback(bookId: String, remote: RemoteAudiobookProgress) = synchronized(lock) {
        val scope = currentScope() ?: return@synchronized
        if (snapshot(scope, bookId)?.pending == true) return@synchronized
        writeBaseline(scope, bookId, remote)
        val existing = snapshot(scope, bookId)
        if (existing != null) {
            check(prefs.edit().putString(key(scope, bookId), json.encodeToString(existing.copy(
                currentTimeSeconds = remote.currentTimeSeconds, pending = false, baseline = remote, conflict = null))).commit())
            changed()
        }
    }

    private fun baseline(scope: String, bookId: String): RemoteAudiobookProgress? =
        prefs.getString("baseline_$scope:$bookId", null)?.let {
            runCatching { json.decodeFromString<RemoteAudiobookProgress>(it) }.getOrNull()
        }

    fun markConflict(value: AudiobookProgressSnapshot, remote: RemoteAudiobookProgress) = synchronized(lock) {
        if (!isCurrent(value)) return@synchronized
        check(prefs.edit().putString(key(value.scope, value.bookId),
            json.encodeToString(value.copy(conflict = remote))).commit())
        changed()
    }

    fun conflicts(): List<AudiobookProgressSnapshot> = pending().filter { it.conflict != null }

    /** Own successful sends advance the baseline of newer edits without acknowledging them. */
    fun acknowledge(value: AudiobookProgressSnapshot) = synchronized(lock) {
        val sent = RemoteAudiobookProgress(value.currentTimeSeconds,
            value.currentTimeSeconds / value.durationSeconds >= 0.995)
        writeBaseline(value.scope, value.bookId, sent)
        val latest = snapshot(value.scope, value.bookId) ?: return@synchronized
        val replacement = when {
            latest.revision == value.revision -> latest.copy(pending = false, baseline = sent, conflict = null)
            latest.baseline == value.baseline && latest.conflict == null -> latest.copy(baseline = sent)
            else -> latest
        }
        check(prefs.edit().putString(key(value.scope, value.bookId), json.encodeToString(replacement)).commit())
        changed()
    }

    /** The dialog revision protects choices from newer listening or a changed server position. */
    fun resolveConflict(value: AudiobookProgressSnapshot, useLocal: Boolean): Boolean = synchronized(lock) {
        val latest = current(value) ?: return@synchronized false
        val remote = latest.conflict ?: return@synchronized false
        writeBaseline(value.scope, value.bookId, remote)
        val resolved = latest.copy(currentTimeSeconds = if (useLocal) latest.currentTimeSeconds else remote.currentTimeSeconds,
            revision = UUID.randomUUID().toString(), pending = useLocal, baseline = remote, conflict = null)
        check(prefs.edit().putString(key(value.scope, value.bookId), json.encodeToString(resolved)).commit())
        changed()
        true
    }

    fun clearBook(bookId: String) = synchronized(lock) {
        val editor = prefs.edit().remove("current_time_seconds_$bookId")
        currentScope()?.let { editor.remove(key(it, bookId)) }
        editor.commit()
        changed()
        Unit
    }

    fun clear() = synchronized(lock) { prefs.edit().clear().commit(); changed(); Unit }
    private fun key(scope: String, bookId: String) = "entry_$scope:$bookId"
    private fun snapshot(scope: String, bookId: String) = read(key(scope, bookId))
    private fun read(key: String): AudiobookProgressSnapshot? =
        prefs.getString(key, null)?.let { runCatching { json.decodeFromString<AudiobookProgressSnapshot>(it) }.getOrNull() }

    private fun legacyPosition(scope: String, bookId: String): Double? {
        val key = "current_time_seconds_$bookId"
        if (!prefs.contains(key)) return null
        val owner = prefs.getString("legacy_owner", null)
        if (owner != null && owner != scope) return null
        if (owner == null) check(prefs.edit().putString("legacy_owner", scope).commit())
        return prefs.getFloat(key, 0f).toDouble().coerceAtLeast(0.0)
    }
}

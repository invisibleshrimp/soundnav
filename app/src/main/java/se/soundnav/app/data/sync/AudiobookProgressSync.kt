package se.soundnav.app.data.sync

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import se.soundnav.app.data.local.AudiobookProgressSnapshot
import se.soundnav.app.data.local.AudiobookProgressStore

/** Both background PATCHes and live sessions check the same server baseline before writing. */
class AudiobookProgressSync(
    private val store: AudiobookProgressStore,
    private val readRemote: (suspend (AudiobookProgressSnapshot) -> RemoteAudiobookProgress)? = null,
    /** When false, the device position wins silently instead of asking the user. */
    private val askOnConflict: () -> Boolean = { true },
    private val send: suspend (AudiobookProgressSnapshot) -> Unit,
) {
    val mutex = Mutex()
    suspend fun flush() = mutex.withLock {
        for (value in store.pending()) syncLocked(value) { current -> send(current) }
    }

    /** Caller owns mutex, including the live-session path in the service. */
    suspend fun syncLocked(original: AudiobookProgressSnapshot, write: suspend (AudiobookProgressSnapshot) -> Unit): Boolean {
        var value = store.current(original) ?: return false
        if (value.conflict != null) {
            if (askOnConflict()) return false
            // A conflict marked while asking was enabled: resolve it in favour of the device.
            val resolved = withContext(Dispatchers.IO) { store.resolveConflict(value, useLocal = true) }
            if (!resolved) return false
            value = store.pendingForBook(value.bookId)?.takeIf { it.scope == value.scope } ?: return false
        }
        val remote = if (askOnConflict()) readRemote?.invoke(value) else null
        if (!store.isCurrent(value)) return false
        if (remote != null && progressConflicts(value.baseline, remote, value.currentTimeSeconds)) {
            withContext(Dispatchers.IO) { store.markConflict(value, remote) }
            return false
        }
        write(value)
        withContext(Dispatchers.IO) { store.acknowledge(value) }
        return true
    }
}

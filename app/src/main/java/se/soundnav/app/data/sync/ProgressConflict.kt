package se.soundnav.app.data.sync

import kotlin.math.abs
import kotlinx.serialization.Serializable

@Serializable
data class RemoteAudiobookProgress(val currentTimeSeconds: Double = 0.0, val isFinished: Boolean = false,
    val updatedAt: Long? = null, val exists: Boolean = true)

/** A changed server position is a conflict, including intentional rewinds and progress deletion. */
internal fun progressConflicts(base: RemoteAudiobookProgress?, remote: RemoteAudiobookProgress, local: Double): Boolean {
    if (base == null) return remote.exists && (remote.isFinished || abs(remote.currentTimeSeconds - local) > 2.0)
    return abs(base.currentTimeSeconds - remote.currentTimeSeconds) > 2.0 || base.isFinished != remote.isFinished || base.exists != remote.exists
}

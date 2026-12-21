package se.soundnav.app.data.sync

import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import se.soundnav.app.data.audiobookshelf.AudiobookshelfRepository
import se.soundnav.app.data.local.AudiobookProgressStore
import se.soundnav.app.data.local.AudiobooksPreferenceStore
import se.soundnav.app.data.local.AudiobookshelfCredentialsStore
import se.soundnav.app.data.local.DeviceHandoffStore
import se.soundnav.app.data.local.MusicPreferenceStore
import se.soundnav.app.data.local.ServerCredentialsStore
import se.soundnav.app.data.local.progressScope
import se.soundnav.app.data.network.NavidromeRepository
import se.soundnav.app.data.network.model.Song

/** Something that was playing on another device and can be continued here. */
sealed interface HandoffOffer {
    /** Identifies this exact offer so a dismissed one is not shown again. */
    val key: String
    val deviceName: String?
    val changedAtMs: Long?
    val title: String
    val subtitle: String?
    val positionMs: Long
}

data class MusicHandoffOffer(
    override val key: String,
    override val deviceName: String?,
    override val changedAtMs: Long?,
    override val title: String,
    override val subtitle: String?,
    override val positionMs: Long,
    val songs: List<Song>,
    val startIndex: Int,
) : HandoffOffer

data class AudiobookHandoffOffer(
    override val key: String,
    override val deviceName: String?,
    override val changedAtMs: Long?,
    override val title: String,
    override val subtitle: String?,
    override val positionMs: Long,
    val bookId: String,
    val remote: RemoteAudiobookProgress,
) : HandoffOffer

/** What this device is doing right now, used to avoid offering what is already here. */
data class LocalPlaybackSnapshot(
    val isPlaying: Boolean,
    val currentTrackId: String?,
    val positionMs: Long,
)

/**
 * "Continue on this device": reads the music queue saved on Navidrome (Subsonic play queue) and
 * the latest Audiobookshelf listening session, and offers whichever was changed most recently on
 * another device. No Soundnav account or server is involved; everything comes from the user's
 * own servers.
 */
class DeviceHandoff(
    private val handoffStore: DeviceHandoffStore,
    private val credentialsStore: ServerCredentialsStore,
    private val audiobookshelfCredentialsStore: AudiobookshelfCredentialsStore,
    private val musicPreferenceStore: MusicPreferenceStore,
    private val audiobooksPreferenceStore: AudiobooksPreferenceStore,
    private val audiobookProgressStore: AudiobookProgressStore,
    private val repository: NavidromeRepository,
    private val audiobookshelfRepository: AudiobookshelfRepository,
) {

    suspend fun findOffer(
        local: LocalPlaybackSnapshot,
        nowMs: Long = System.currentTimeMillis(),
    ): HandoffOffer? {
        // Never interrupt something that is already playing here.
        if (local.isPlaying) return null
        return coroutineScope {
            val music = async { quietly { findMusicOffer(local, nowMs) } }
            val book = async { quietly { findAudiobookOffer(nowMs) } }
            listOfNotNull(music.await(), book.await()).maxByOrNull { it.changedAtMs ?: 0L }
        }
    }

    /** Hide this offer until something changes on the other device. */
    fun dismiss(offer: HandoffOffer) {
        when (offer) {
            is MusicHandoffOffer -> handoffStore.dismissedMusicOffer = offer.key
            is AudiobookHandoffOffer -> handoffStore.dismissedAudiobookOffer = offer.key
        }
    }

    private suspend fun findMusicOffer(local: LocalPlaybackSnapshot, nowMs: Long): MusicHandoffOffer? {
        if (!musicPreferenceStore.isQueueSyncEnabled()) return null
        credentialsStore.getCredentials() ?: return null
        val queue = repository.getPlayQueue() ?: return null
        if (isOwnMusicClient(queue.changedBy)) return null
        val changed = queue.changedAtMs
        if (changed != null && nowMs - changed > MAX_OFFER_AGE_MS) return null
        val index = queue.songs.indexOfFirst { it.id == queue.currentId }.coerceAtLeast(0)
        val song = queue.songs[index]
        val key = "$changed|${song.id}|${queue.positionMs}"
        if (key == handoffStore.dismissedMusicOffer) return null
        if (local.currentTrackId == song.id && abs(local.positionMs - queue.positionMs) < SAME_POSITION_MS) return null
        return MusicHandoffOffer(
            key = key,
            deviceName = DeviceHandoffStore.displayNameForClient(queue.changedBy),
            changedAtMs = changed,
            title = song.displayTitle,
            subtitle = song.artist,
            positionMs = queue.positionMs,
            songs = queue.songs,
            startIndex = index,
        )
    }

    private fun isOwnMusicClient(changedBy: String?): Boolean {
        val value = changedBy ?: return false
        // Match on the install suffix too, so renaming the phone does not make it a stranger.
        return value == handoffStore.musicClientName() ||
            (value.startsWith("Soundnav (") && value.endsWith(" #${handoffStore.installId.take(4)}"))
    }

    private suspend fun findAudiobookOffer(nowMs: Long): AudiobookHandoffOffer? {
        if (!audiobooksPreferenceStore.isContinueFromOtherDeviceEnabled()) return null
        val scope = audiobookshelfCredentialsStore.getCredentials()?.progressScope() ?: return null
        val session = audiobookshelfRepository.getLatestListeningSession() ?: return null
        if (session.deviceId == handoffStore.audiobookDeviceId()) return null
        val remote = audiobookshelfRepository.getRemoteProgress(session.bookId, scope)
        if (!remote.exists || remote.isFinished) return null
        val changed = remote.updatedAt ?: session.updatedAtMs
        if (changed != null && nowMs - changed > MAX_OFFER_AGE_MS) return null
        val key = "${session.id}|$changed"
        if (key == handoffStore.dismissedAudiobookOffer) return null
        // Already at (about) the same place here, e.g. this device wrote it before an update.
        val localSeconds = audiobookProgressStore.getCurrentTimeSeconds(session.bookId)
        if (localSeconds != null && abs(localSeconds - remote.currentTimeSeconds) * 1000 < SAME_POSITION_MS) return null
        return AudiobookHandoffOffer(
            key = key,
            deviceName = session.deviceLabel,
            changedAtMs = changed,
            title = session.title,
            subtitle = session.author,
            positionMs = (remote.currentTimeSeconds * 1000).toLong(),
            bookId = session.bookId,
            remote = remote,
        )
    }

    private inline fun <T> quietly(block: () -> T?): T? = try {
        block()
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        null
    }

    private companion object {
        const val MAX_OFFER_AGE_MS = 7L * 24 * 60 * 60 * 1000
        const val SAME_POSITION_MS = 15_000L
    }
}

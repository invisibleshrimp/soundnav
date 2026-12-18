package se.soundnav.app.playback

import android.content.Context
import android.util.Log
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Music-only DJ-style crossfade using a short-lived secondary [ExoPlayer].
 * Disabled for Cast, audiobooks, sleep fade, and when duration is 0.
 */
class CrossfadeController(
    private val context: Context,
    private val primary: ExoPlayer,
    private val scope: CoroutineScope,
    private val crossfadeDurationMs: () -> Long,
    private val isAbsTrackId: (String) -> Boolean,
    private val isCasting: () -> Boolean,
    private val isSleepFading: () -> Boolean,
    /** Linear ReplayGain factor for a media id, so the incoming track matches after handoff. */
    private val replayGainFor: (String) -> Float = { 1f },
) {
    @Volatile
    var isCrossfading: Boolean = false
        private set

    private var monitorJob: Job? = null
    private var fadeJob: Job? = null
    private var secondary: ExoPlayer? = null
    private var armedForMediaId: String? = null

    fun start() {
        monitorJob?.cancel()
        monitorJob = scope.launch {
            while (isActive) {
                tick()
                delay(POLL_MS)
            }
        }
    }

    fun stop() {
        monitorJob?.cancel()
        monitorJob = null
        cancelActiveCrossfade(restorePrimaryVolume = true)
    }

    fun onUserSkipOrSeek() {
        cancelActiveCrossfade(restorePrimaryVolume = true)
        armedForMediaId = null
    }

    fun onQueueReplaced() {
        cancelActiveCrossfade(restorePrimaryVolume = true)
        armedForMediaId = null
    }

    private suspend fun tick() {
        if (isCrossfading) return
        if (isCasting() || isSleepFading()) return
        val durationMs = crossfadeDurationMs()
        if (durationMs <= 0L) return
        if (!primary.isPlaying) return
        if (primary.playbackState != Player.STATE_READY) return
        if (primary.repeatMode == Player.REPEAT_MODE_ONE) return

        val mediaId = primary.currentMediaItem?.mediaId.orEmpty()
        if (mediaId.isBlank() || isAbsTrackId(mediaId)) return

        val trackDuration = primary.duration
        if (trackDuration <= 0L || trackDuration == C.TIME_UNSET) return
        if (trackDuration <= durationMs + MIN_TRACK_MS) return

        val remaining = trackDuration - primary.currentPosition
        if (remaining > durationMs) {
            if (armedForMediaId == mediaId) {
                armedForMediaId = null
            }
            return
        }
        if (armedForMediaId == mediaId) return

        val nextIndex = nextWindowIndex() ?: return
        val nextItem = primary.getMediaItemAt(nextIndex)
        if (isAbsTrackId(nextItem.mediaId)) return

        armedForMediaId = mediaId
        beginCrossfade(nextIndex, nextItem, durationMs)
    }

    private fun nextWindowIndex(): Int? {
        val next = primary.nextMediaItemIndex
        return next.takeIf { it != C.INDEX_UNSET }
    }

    private fun beginCrossfade(nextIndex: Int, nextItem: MediaItem, durationMs: Long) {
        fadeJob?.cancel()
        fadeJob = scope.launch {
            isCrossfading = true
            val secondaryGain = GainAudioProcessor().apply {
                targetGain = replayGainFor(nextItem.mediaId)
            }
            val secondaryPlayer = ExoPlayer.Builder(context, gainRenderersFactory(context, secondaryGain))
                .setAudioAttributes(AudioAttributes.DEFAULT, /* handleAudioFocus= */ false)
                .setHandleAudioBecomingNoisy(false)
                .build()
            secondary = secondaryPlayer
            try {
                secondaryPlayer.volume = 0f
                secondaryPlayer.setMediaItem(nextItem)
                secondaryPlayer.prepare()
                secondaryPlayer.playWhenReady = true

                val readyDeadline = System.currentTimeMillis() + PREPARE_TIMEOUT_MS
                while (
                    isActive &&
                    secondaryPlayer.playbackState != Player.STATE_READY &&
                    secondaryPlayer.playerError == null &&
                    System.currentTimeMillis() < readyDeadline
                ) {
                    delay(50)
                }
                if (secondaryPlayer.playerError != null ||
                    secondaryPlayer.playbackState == Player.STATE_IDLE
                ) {
                    Log.w(TAG, "Crossfade secondary failed to prepare")
                    return@launch
                }

                val steps = (durationMs / STEP_MS).toInt().coerceIn(8, 48)
                val stepDelay = durationMs / steps
                repeat(steps) { step ->
                    if (!isActive || isSleepFading() || isCasting()) return@launch
                    val fraction = (step + 1).toFloat() / steps
                    primary.volume = (1f - fraction).coerceIn(0f, 1f)
                    secondaryPlayer.volume = fraction.coerceIn(0f, 1f)
                    delay(stepDelay)
                }

                val handoffPosition = secondaryPlayer.currentPosition.coerceAtLeast(0L)
                primary.volume = 0f
                primary.seekTo(nextIndex, handoffPosition)
                if (!primary.isPlaying) {
                    primary.play()
                }
                primary.volume = 1f
            } catch (error: Exception) {
                Log.w(TAG, "Crossfade failed", error)
                primary.volume = 1f
            } finally {
                releaseSecondary()
                isCrossfading = false
                armedForMediaId = primary.currentMediaItem?.mediaId
            }
        }
    }

    private fun cancelActiveCrossfade(restorePrimaryVolume: Boolean) {
        fadeJob?.cancel()
        fadeJob = null
        releaseSecondary()
        isCrossfading = false
        if (restorePrimaryVolume && !isSleepFading()) {
            primary.volume = 1f
        }
    }

    private fun releaseSecondary() {
        runCatching {
            secondary?.stop()
            secondary?.release()
        }
        secondary = null
    }

    private companion object {
        const val TAG = "CrossfadeController"
        const val POLL_MS = 250L
        const val STEP_MS = 250L
        const val PREPARE_TIMEOUT_MS = 4_000L
        const val MIN_TRACK_MS = 8_000L
    }
}

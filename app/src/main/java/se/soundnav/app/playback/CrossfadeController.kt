package se.soundnav.app.playback

import android.content.Context
import android.os.SystemClock
import android.util.Log
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CancellationException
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
        val startingIndex = primary.currentMediaItemIndex
        val startingItem = primary.currentMediaItem
        fadeJob = scope.launch {
            isCrossfading = true
            var player: ExoPlayer? = null
            try {
                val secondaryGain = GainAudioProcessor().apply {
                    targetGain = replayGainFor(nextItem.mediaId)
                }
                val secondaryPlayer = ExoPlayer.Builder(context, gainRenderersFactory(context, secondaryGain))
                    .setAudioAttributes(AudioAttributes.DEFAULT, /* handleAudioFocus= */ false)
                    .setHandleAudioBecomingNoisy(false)
                    .build()
                player = secondaryPlayer
                secondary = secondaryPlayer

                fun canContinue(): Boolean = isActive && !isSleepFading() && !isCasting() &&
                    primary.isPlaying && primary.currentMediaItemIndex == startingIndex &&
                    primary.currentMediaItem == startingItem &&
                    primary.nextMediaItemIndex == nextIndex && nextIndex < primary.mediaItemCount &&
                    primary.getMediaItemAt(nextIndex) == nextItem

                secondaryPlayer.volume = 0f
                secondaryPlayer.setMediaItem(nextItem)
                secondaryPlayer.prepare()
                secondaryPlayer.playWhenReady = true

                val readyDeadline = SystemClock.elapsedRealtime() + PREPARE_TIMEOUT_MS
                while (canContinue() &&
                    secondaryPlayer.playbackState != Player.STATE_READY &&
                    secondaryPlayer.playerError == null &&
                    SystemClock.elapsedRealtime() < readyDeadline
                ) {
                    delay(50)
                }
                if (!canContinue() || secondaryPlayer.playbackState != Player.STATE_READY ||
                    secondaryPlayer.playerError != null
                ) return@launch

                // Preparing the next stream uses some of the original fade interval.
                val remainingMs = primary.duration - primary.currentPosition
                val fadeMs = (remainingMs - HANDOFF_MARGIN_MS).coerceAtMost(durationMs)
                if (fadeMs <= 0L) return@launch
                val steps = (fadeMs / STEP_MS).toInt().coerceIn(8, 48)
                val stepDelay = (fadeMs / steps).coerceAtLeast(1L)
                repeat(steps) { step ->
                    if (!canContinue() || !secondaryPlayer.isPlaying) return@launch
                    val fraction = step.toFloat() / steps
                    primary.volume = 1f - fraction
                    secondaryPlayer.volume = fraction
                    delay(stepDelay)
                }

                if (canContinue() && secondaryPlayer.isPlaying) {
                    primary.seekTo(nextIndex, secondaryPlayer.currentPosition.coerceAtLeast(0L))
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.w(TAG, "Crossfade failed", error)
            } finally {
                // A cancelled fade may finish after a replacement was already started.
                if (isActive || (player != null && secondary === player)) {
                    if (!isSleepFading()) primary.volume = 1f
                    releaseSecondary()
                    isCrossfading = false
                    armedForMediaId = primary.currentMediaItem?.mediaId
                }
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
        val player = secondary
        secondary = null
        runCatching { player?.release() }
    }

    private companion object {
        const val TAG = "CrossfadeController"
        const val POLL_MS = 250L
        const val STEP_MS = 250L
        const val PREPARE_TIMEOUT_MS = 4_000L
        const val HANDOFF_MARGIN_MS = 150L
        const val MIN_TRACK_MS = 8_000L
    }
}

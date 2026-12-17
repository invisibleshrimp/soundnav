package se.soundnav.app.playback

import kotlinx.coroutines.delay

/** Leave enough warning to cancel an audiobook sleep cycle before pause and rewind. */
internal suspend fun fadeSleepTimerVolume(
    isAudiobook: Boolean,
    setVolume: (Float) -> Unit,
) {
    val durationMs = if (isAudiobook) 60_000L else 15_000L
    val stepMs = 500L
    val steps = (durationMs / stepMs).toInt()
    for (step in 1..steps) {
        delay(stepMs)
        setVolume(1f - step.toFloat() / steps)
    }
}

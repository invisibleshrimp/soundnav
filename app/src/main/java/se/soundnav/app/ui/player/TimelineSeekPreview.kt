package se.soundnav.app.ui.player

/** Gesture-local only: polling playback positions never change the preview or seek the player. */
internal data class TimelineSeekPreview(val trackId: String, val durationMs: Long, val positionMs: Long) {
    fun release(currentTrackId: String?, currentDurationMs: Long): Long? =
        if (currentTrackId == trackId && durationMs > 0 && currentDurationMs == durationMs)
            positionMs.coerceIn(0L, durationMs) else null

    companion object {
        fun at(trackId: String?, durationMs: Long, fraction: Float): TimelineSeekPreview? =
            if (trackId != null && durationMs > 0 && fraction.isFinite())
                TimelineSeekPreview(trackId, durationMs, (fraction.coerceIn(0f, 1f).toDouble() * durationMs).toLong())
            else null
    }
}

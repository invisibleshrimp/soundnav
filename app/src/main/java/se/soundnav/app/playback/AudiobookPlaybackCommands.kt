package se.soundnav.app.playback

import androidx.media3.common.Player

/** Keep the live book position and queue, including while playback is buffering. */
internal fun Player.toggleAudiobookIfCurrent(bookId: String): Boolean {
    val trackId = currentMediaItem?.mediaId ?: return false
    if (!trackId.startsWith("abs:$bookId:")) return false
    // A stopped, failed or completed queue needs the normal load/resume path.
    if (playbackState != Player.STATE_READY && playbackState != Player.STATE_BUFFERING) return false
    if (playWhenReady) pause() else play()
    return true
}

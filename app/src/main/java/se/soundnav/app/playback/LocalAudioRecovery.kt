package se.soundnav.app.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer

/** Reopen the native audio stream on the existing player and keep its MediaSession and queue. */
@OptIn(UnstableApi::class)
internal fun reopenLocalAudioOutput(player: ExoPlayer, audioSessionId: Int) {
    val index = player.currentMediaItemIndex
    if (index !in 0 until player.mediaItemCount) return
    val positionMs = player.currentPosition.coerceAtLeast(0L)
    val shouldPlay = player.playWhenReady

    player.pause()
    player.stop()
    player.setAudioSessionId(audioSessionId.takeIf { it > 0 } ?: C.AUDIO_SESSION_ID_UNSET)
    player.volume = 1f
    player.seekTo(index, positionMs)
    player.prepare()
    player.playWhenReady = shouldPlay
}

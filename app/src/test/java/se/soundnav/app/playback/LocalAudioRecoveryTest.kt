package se.soundnav.app.playback

import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import org.junit.Test
import org.mockito.Mockito.inOrder
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoMoreInteractions
import org.mockito.Mockito.`when`

class LocalAudioRecoveryTest {
    @Test
    fun reopensTheAudioSessionAtTheCurrentQueuePositionAndResumes() {
        val player = mock(ExoPlayer::class.java)
        `when`(player.currentMediaItemIndex).thenReturn(2)
        `when`(player.mediaItemCount).thenReturn(4)
        `when`(player.currentPosition).thenReturn(31_250L)
        `when`(player.playWhenReady).thenReturn(true)

        reopenLocalAudioOutput(player, 42)

        inOrder(player).apply {
            verify(player).pause()
            verify(player).stop()
            verify(player).setAudioSessionId(42)
            verify(player).volume = 1f
            verify(player).seekTo(2, 31_250L)
            verify(player).prepare()
            verify(player).playWhenReady = true
            verifyNoMoreInteractions()
        }
    }

    @Test
    fun keepsPausedPlaybackPausedAndLetsAndroidGenerateAnAudioId() {
        val player = mock(ExoPlayer::class.java)
        `when`(player.mediaItemCount).thenReturn(1)
        `when`(player.currentPosition).thenReturn(900L)

        reopenLocalAudioOutput(player, -1)

        verify(player).setAudioSessionId(C.AUDIO_SESSION_ID_UNSET)
        verify(player).seekTo(0, 900L)
        verify(player).playWhenReady = false
    }

    @Test
    fun leavesAnEmptyPlayerAlone() {
        val player = mock(ExoPlayer::class.java)

        reopenLocalAudioOutput(player, 42)

        verify(player).currentMediaItemIndex
        verify(player).mediaItemCount
        verifyNoMoreInteractions(player)
    }
}

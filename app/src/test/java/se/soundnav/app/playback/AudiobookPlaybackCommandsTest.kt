package se.soundnav.app.playback

import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito

class AudiobookPlaybackCommandsTest {
    @Test
    fun pausedBookResumesWithoutReplacingOrSeekingQueue() {
        val player = player("abs:book-1:track-2", playWhenReady = false)
        assertTrue(player.toggleAudiobookIfCurrent("book-1"))
        Mockito.verify(player).play()
        verifyOnlyToggle(player)
    }

    @Test
    fun playingOrBufferingBookPausesInsteadOfReloading() {
        // playWhenReady remains true during buffering, unlike isPlaying.
        val player = player("abs:book-1:track-2", playWhenReady = true, state = Player.STATE_BUFFERING)
        assertTrue(player.toggleAudiobookIfCurrent("book-1"))
        Mockito.verify(player).pause()
        verifyOnlyToggle(player)
    }

    @Test
    fun anotherBookWithSimilarIdDoesNotToggleCurrentPlayer() {
        val player = player("abs:book-10:track-2", playWhenReady = true)
        assertFalse(player.toggleAudiobookIfCurrent("book-1"))
        Mockito.verify(player, Mockito.never()).pause()
        Mockito.verify(player, Mockito.never()).play()
    }

    @Test
    fun emptyPlayerNeedsBookLoading() {
        val player = Mockito.mock(Player::class.java)
        assertFalse(player.toggleAudiobookIfCurrent("book-1"))
        Mockito.verify(player, Mockito.never()).play()
    }

    @Test
    fun stoppedOrCompletedBookUsesNormalLoadingPath() {
        for (state in listOf(Player.STATE_IDLE, Player.STATE_ENDED)) {
            val player = player("abs:book-1:track-2", playWhenReady = false, state = state)
            assertFalse(player.toggleAudiobookIfCurrent("book-1"))
            Mockito.verify(player, Mockito.never()).play()
        }
    }

    private fun player(trackId: String, playWhenReady: Boolean, state: Int = Player.STATE_READY): Player {
        val player = Mockito.mock(Player::class.java)
        Mockito.`when`(player.currentMediaItem).thenReturn(MediaItem.Builder().setMediaId(trackId).build())
        Mockito.`when`(player.playWhenReady).thenReturn(playWhenReady)
        Mockito.`when`(player.playbackState).thenReturn(state)
        return player
    }

    private fun verifyOnlyToggle(player: Player) {
        Mockito.verify(player).getCurrentMediaItem()
        Mockito.verify(player).getPlayWhenReady()
        Mockito.verify(player, Mockito.atLeastOnce()).getPlaybackState()
        Mockito.verifyNoMoreInteractions(player)
    }
}

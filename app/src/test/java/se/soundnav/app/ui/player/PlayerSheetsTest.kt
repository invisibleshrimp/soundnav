package se.soundnav.app.ui.player

import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerSheetsTest {
    private fun track(id: String) = QueueTrack(id, id, "")

    @Test fun repeatedSongsGetTheirOwnQueueKeys() {
        val rows = queueRows(listOf(track("a"), track("b"), track("a")))
        assertEquals(listOf("a#1", "b#1", "a#2"), rows.map { it.key })
    }

    @Test fun movingOtherSongsKeepsQueueKeys() {
        val before = queueRows(listOf(track("a"), track("b"), track("c"))).map { it.key }.toSet()
        val after = queueRows(listOf(track("c"), track("a"), track("b"))).map { it.key }.toSet()
        assertEquals(before, after)
    }

    @Test fun speedSnapsToStepsWithinLimits() {
        assertEquals(1f, snapPlaybackSpeed(1.02f), 0f)
        assertEquals(1.35f, snapPlaybackSpeed(1.34f), 0.0001f)
        assertEquals(MIN_PLAYBACK_SPEED, snapPlaybackSpeed(0.1f), 0f)
        assertEquals(MAX_PLAYBACK_SPEED, snapPlaybackSpeed(9f), 0f)
        assertEquals("1x", formatPlaybackSpeed(1f))
    }
}

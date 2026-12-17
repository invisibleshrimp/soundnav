package se.soundnav.app.playback

import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import org.junit.Assert.*
import org.junit.Test
import org.mockito.Mockito
import se.soundnav.app.data.local.AudiobookSeekUndoStore
import se.soundnav.app.testing.MemoryPreferences

class AudiobookTimelineSeekTest {
    @Test fun timelineCapturesLiveOriginThenUndoReturnsAcrossChapterWithoutChangingPlayState() {
        for (playing in listOf(false, true)) {
            val store = AudiobookSeekUndoStore(MemoryPreferences()) { "a" }
            val player = player("abs:book:chapter-1", 12_345L)
            Mockito.`when`(player.playWhenReady).thenReturn(playing)
            val point = player.seekFromTimeline("abs:book:chapter-1", 50_000L, store)!!
            assertEquals(12_345L, point.positionMs)
            Mockito.verify(player).seekTo(50_000L)
            val original = item("abs:book:chapter-1")
            val next = item("abs:book:chapter-2")
            Mockito.`when`(player.currentMediaItem).thenReturn(next)
            Mockito.`when`(player.mediaItemCount).thenReturn(2)
            Mockito.`when`(player.getMediaItemAt(0)).thenReturn(original)
            Mockito.`when`(player.getMediaItemAt(1)).thenReturn(next)
            assertTrue(player.restoreSeek(point, store))
            Mockito.verify(player).seekTo(0, 12_345L)
            Mockito.verify(player, Mockito.never()).play()
            Mockito.verify(player, Mockito.never()).pause()
            Mockito.verify(player, Mockito.never()).setPlayWhenReady(Mockito.anyBoolean())
            assertEquals(playing, player.playWhenReady)
            assertNull(store.get("book"))
        }
    }

    @Test fun changedTrackRejectsStaleSliderReleaseWithoutOverwritingHistory() {
        val store = AudiobookSeekUndoStore(MemoryPreferences()) { "a" }
        val previous = store.remember("abs:book:chapter-1", 4_000L)
        val player = player("abs:book:chapter-2", 1_000L)
        assertNull(player.seekFromTimeline("abs:book:chapter-1", 50_000L, store))
        Mockito.verify(player, Mockito.never()).seekTo(Mockito.anyLong())
        assertEquals(previous, store.get("book"))
    }

    @Test fun negligibleSliderChangesDoNotReplaceUndoHistory() {
        val store = AudiobookSeekUndoStore(MemoryPreferences()) { "a" }
        val previous = store.remember("abs:book:chapter", 4_000L)
        val player = player("abs:book:chapter", 30_000L)
        assertNull(player.seekFromTimeline("abs:book:chapter", 30_200L, store))
        Mockito.verify(player, Mockito.never()).seekTo(Mockito.anyLong())
        assertEquals(previous, store.get("book"))
    }

    @Test fun anotherBookAndRemovedOriginalTrackCannotBeRestored() {
        val store = AudiobookSeekUndoStore(MemoryPreferences()) { "a" }
        val point = store.remember("abs:book:chapter-1", 12_345L)!!
        val player = player("abs:book-other:chapter-1", 1_000L)
        assertFalse(player.restoreSeek(point, store))
        Mockito.`when`(player.currentMediaItem).thenReturn(item("abs:book:chapter-2"))
        Mockito.`when`(player.mediaItemCount).thenReturn(1)
        Mockito.`when`(player.getMediaItemAt(0)).thenReturn(item("abs:book:chapter-2"))
        assertFalse(player.restoreSeek(point, store))
        Mockito.verify(player, Mockito.never()).seekTo(Mockito.anyInt(), Mockito.anyLong())
        assertEquals(point, store.get("book"))
    }

    @Test fun musicKeepsNormalSeekingWithoutCreatingBookHistory() {
        val store = AudiobookSeekUndoStore(MemoryPreferences()) { "a" }
        val player = player("music", 12_345L)
        assertNull(player.seekFromTimeline("music", 20_000L, store))
        Mockito.verify(player).seekTo(20_000L)
        assertEquals(0L, store.revision.value)
    }

    @Test fun unavailableUndoStorageLeavesPlaybackUntouched() {
        val prefs = Mockito.mock(android.content.SharedPreferences::class.java)
        Mockito.`when`(prefs.edit()).thenThrow(IllegalStateException("storage unavailable"))
        val store = AudiobookSeekUndoStore(prefs) { "a" }
        val player = player("abs:book:chapter", 12_345L)
        assertNull(player.seekFromTimeline("abs:book:chapter", 50_000L, store))
        Mockito.verify(player, Mockito.never()).seekTo(Mockito.anyLong())
    }

    @Test fun olderUndoActionCannotOverrideMoreRecentTimelineJump() {
        val store = AudiobookSeekUndoStore(MemoryPreferences()) { "a" }
        val player = player("abs:book:chapter", 12_345L)
        val old = player.seekFromTimeline("abs:book:chapter", 50_000L, store)!!
        Mockito.`when`(player.currentPosition).thenReturn(50_000L)
        val newer = player.seekFromTimeline("abs:book:chapter", 30_000L, store)!!
        assertFalse(player.restoreSeek(old, store))
        Mockito.verify(player, Mockito.never()).seekTo(Mockito.anyInt(), Mockito.anyLong())
        assertEquals(newer, store.get("book"))
    }

    @Test fun unknownDurationPreventsAccidentalSeek() {
        val store = AudiobookSeekUndoStore(MemoryPreferences()) { "a" }
        val player = player("abs:book:chapter", 12_345L)
        Mockito.`when`(player.duration).thenReturn(-1L)
        assertNull(player.seekFromTimeline("abs:book:chapter", 20_000L, store))
        Mockito.verify(player, Mockito.never()).seekTo(Mockito.anyLong())
    }

    private fun item(id: String) = MediaItem.Builder().setMediaId(id).build()
    private fun player(id: String, position: Long): Player {
        val player = Mockito.mock(Player::class.java)
        Mockito.`when`(player.currentMediaItem).thenReturn(item(id))
        Mockito.`when`(player.currentPosition).thenReturn(position)
        Mockito.`when`(player.duration).thenReturn(60_000L)
        return player
    }
}

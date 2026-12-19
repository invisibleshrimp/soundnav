package se.soundnav.app.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import se.soundnav.app.data.audiobookshelf.AbsChapter
import se.soundnav.app.data.local.PlayerTimeDisplay
import se.soundnav.app.data.network.model.Song

class PlayerTimeLabelsTest {
    @Test
    fun elapsedAndTotalForMusicUseTheTrack() {
        assertEquals(PlayerTimeLabels("0:40", "3:00"),
            playerTimeLabels(PlayerTimeDisplay.ELAPSED_AND_TOTAL, 40_000, 180_000))
    }

    @Test
    fun remainingBookTimeIncludesLaterFiles() {
        val tracks = listOf(Song(id = "a", duration = 300), Song(id = "b", duration = 240), Song(id = "c", duration = 60))
        val timing = bookTrackTiming(tracks, "b", 240_000, null)
        assertEquals(BookTrackTiming(300_000, 600_000), timing)
        assertEquals(PlayerTimeLabels("6:00", "-4:00"),
            playerTimeLabels(PlayerTimeDisplay.BOOK_REMAINING, 60_000, 240_000, timing))
        assertEquals(PlayerTimeLabels("6:00", "10:00"),
            playerTimeLabels(PlayerTimeDisplay.ELAPSED_AND_TOTAL, 60_000, 240_000, timing))
        assertNull(bookTrackTiming(tracks, "different-book", 240_000, null))
    }

    @Test
    fun chapterTimeUsesPreviewPositionAndInfersTheEndFromTheNextChapter() {
        val timing = BookTrackTiming(300_000, 600_000)
        val chapters = listOf(AbsChapter("Chapter one", 200.0), AbsChapter("Chapter two", 380.0, 480.0))
        assertEquals(PlayerTimeLabels("2:00", "-1:00"),
            playerTimeLabels(PlayerTimeDisplay.CHAPTER_REMAINING, 20_000, 240_000, timing, chapters))
        assertEquals(PlayerTimeLabels("0:20", "-1:20"),
            playerTimeLabels(PlayerTimeDisplay.CHAPTER_REMAINING, 100_000, 240_000, timing, chapters))
    }

    @Test
    fun missingChapterOrUnknownPriorFileDurationFallsBackToTrackTime() {
        val timing = bookTrackTiming(listOf(Song(id = "a"), Song(id = "b", duration = 240)), "b", 240_000, 600.0)
        assertNull(timing)
        listOf(PlayerTimeDisplay.CHAPTER_REMAINING, PlayerTimeDisplay.BOOK_REMAINING).forEach { mode ->
            assertEquals(PlayerTimeLabels("1:00", "-3:00"), playerTimeLabels(mode, 60_000, 240_000, timing))
        }
    }
}

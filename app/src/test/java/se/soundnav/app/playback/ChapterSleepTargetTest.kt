package se.soundnav.app.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import se.soundnav.app.data.audiobookshelf.AbsChapter
import se.soundnav.app.data.network.model.Song

class ChapterSleepTargetTest {
    private val tracks = listOf(Song("file-a", duration = 300), Song("file-b", duration = 400))

    @Test
    fun mapsChaptersThatSpanSeveralFilesToTheCorrectBoundary() {
        val target = chapterSleepTarget(
            tracks, "file-a", 250_000, 300_000,
            listOf(AbsChapter("Chapter", 200.0, 420.0)), 700.0,
        )
        assertEquals(ChapterSleepTarget(listOf("file-a", "file-b"), 200_000, 120_000), target)
        checkNotNull(target)
        assertTrue(target.contains("file-a", 250_000))
        assertTrue(target.contains("file-b", 119_999))
        assertFalse(target.contains("file-a", 199_999))
        assertFalse(target.contains("file-b", 120_000))
        assertFalse(target.contains("other-book", 10_000))
    }

    @Test
    fun usesTheNextChapterStartWhenTheEndIsMissing() {
        val target = chapterSleepTarget(
            tracks, "file-a", 120_000, 300_000,
            listOf(AbsChapter("One", 0.0), AbsChapter("Two", 300.0)), 700.0,
        )
        assertEquals(ChapterSleepTarget(listOf("file-a"), 0, 300_000), target)
    }

    @Test
    fun skipsTimersWithoutKnownChapterOrCurrentFile() {
        assertNull(chapterSleepTarget(tracks, "file-a", 0, 300_000, emptyList(), 700.0))
        assertNull(chapterSleepTarget(tracks, "other-book", 0, 300_000, listOf(AbsChapter("Chapter", 0.0)), 700.0))
    }
}

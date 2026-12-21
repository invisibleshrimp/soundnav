package se.soundnav.app.data.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsTextTest {
    @Test fun timedLyricsAreSortedAndFollowPlayback() {
        val lyrics = LyricsText.parse(
            """
            [ar:Someone]
            [00:10.50]First
            [01:02.123]Third
            [00:20.00][02:00.00]Chorus
            """.trimIndent(),
        )!!
        assertTrue(lyrics.isSynced)
        assertEquals(listOf(10_500L, 20_000L, 62_123L, 120_000L), lyrics.lines.map { it.startMs })
        assertEquals(-1, lyrics.lineIndexAt(10_499))
        assertEquals("First", lyrics.lines[lyrics.lineIndexAt(10_500)].text)
        assertEquals("Chorus", lyrics.lines[lyrics.lineIndexAt(500_000)].text)
    }

    @Test fun plainLyricsKeepBlankLinesAndAreNotSynced() {
        val lyrics = LyricsText.parse("One\n\nTwo\n")!!
        assertFalse(lyrics.isSynced)
        assertEquals(listOf("One", "", "Two"), lyrics.lines.map { it.text })
        assertEquals(-1, lyrics.lineIndexAt(5_000))
    }

    @Test fun emptyLyricsAreMissing() {
        assertNull(LyricsText.parse("  \n"))
        assertNull(LyricsText.parse("[00:01.00]\n[00:02.00]"))
    }
}

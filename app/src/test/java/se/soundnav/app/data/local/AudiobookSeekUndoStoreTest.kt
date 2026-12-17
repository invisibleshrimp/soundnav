package se.soundnav.app.data.local

import org.junit.Assert.*
import org.junit.Test
import se.soundnav.app.testing.MemoryPreferences

class AudiobookSeekUndoStoreTest {
    @Test fun previousPositionSurvivesRecreationAndRemainsSeparatePerBook() {
        val prefs = MemoryPreferences()
        val store = AudiobookSeekUndoStore(prefs) { "a" }
        val first = store.remember("abs:book-a:chapter-2", 123_456L)!!
        store.remember("abs:book-b:chapter-1", 20_000L)
        val restored = AudiobookSeekUndoStore(prefs) { "a" }
        assertEquals(first, restored.get("book-a"))
        assertEquals(20_000L, restored.get("book-b")!!.positionMs)
    }

    @Test fun accountSwitchCannotExposeOrConsumeAnotherAccountsPoint() {
        var scope = "a"
        val store = AudiobookSeekUndoStore(MemoryPreferences()) { scope }
        val point = store.remember("abs:book:chapter", 123_456L)!!
        scope = "b"
        assertNull(store.get("book"))
        assertFalse(store.isCurrent(point))
        store.consume(point)
        scope = "a"
        assertTrue(store.isCurrent(point))
    }

    @Test fun staleUndoCannotDeleteNewerUndoPoint() {
        val store = AudiobookSeekUndoStore(MemoryPreferences()) { "a" }
        val old = store.remember("abs:book:chapter", 10_000L)!!
        val newer = store.remember("abs:book:chapter", 30_000L)!!
        store.consume(old)
        assertEquals(newer, store.get("book"))
        store.consume(newer)
        assertNull(store.get("book"))
    }

    @Test fun musicAndMalformedIdsNeverCreateUndoPoints() {
        val store = AudiobookSeekUndoStore(MemoryPreferences()) { "a" }
        assertNull(store.remember("music-id", 5_000L))
        assertNull(store.remember("abs:book-without-track", 5_000L))
    }
}

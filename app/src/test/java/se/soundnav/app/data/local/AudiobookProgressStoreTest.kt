package se.soundnav.app.data.local

import org.junit.Assert.*
import org.junit.Test
import se.soundnav.app.testing.MemoryPreferences

class AudiobookProgressStoreTest {
    @Test fun positionAndPendingSyncSurviveStoreRecreationBeforeAnyServerCall() {
        val prefs = MemoryPreferences()
        val first = AudiobookProgressStore(prefs) { "account-a" }
        first.recordProgress("book", 135.125, 300.0)
        val restored = AudiobookProgressStore(prefs) { "account-a" }
        assertEquals(135.125, restored.getCurrentTimeSeconds("book")!!, 0.0)
        assertEquals(135.125, restored.pending().single().currentTimeSeconds, 0.0)
        assertTrue(prefs.commits > 0)
    }

    @Test fun staleAcknowledgementCannotDeleteNewerPositionOrRewind() {
        val store = AudiobookProgressStore(MemoryPreferences()) { "account-a" }
        val old = store.recordProgress("book", 200.0, 300.0)!!
        val rewind = store.recordProgress("book", 40.0, 300.0, allowRewind = true)!!
        store.acknowledge(old)
        assertEquals(rewind.revision, store.pending().single().revision)
        assertEquals(40.0, store.resumeTimeSeconds("book", 200.0)!!, 0.0)
        store.acknowledge(rewind)
        assertTrue(store.pending().isEmpty())
    }

    @Test fun accidentalRegressionRejectedButExplicitRestartAtZeroIsKept() {
        val store = AudiobookProgressStore(MemoryPreferences()) { "account-a" }
        store.recordProgress("book", 150.0, 300.0)
        assertNull(store.recordProgress("book", 20.0, 300.0))
        store.recordProgress("book", 0.0, 300.0, allowRewind = true)
        assertEquals(0.0, store.resumeTimeSeconds("book", 200.0)!!, 0.0)
    }

    @Test fun accountSwitchNeverReadsOrSendsOtherAccountsEntries() {
        var account: String? = "a"
        val store = AudiobookProgressStore(MemoryPreferences()) { account }
        val old = store.recordProgress("same-book-id", 120.0, 300.0)!!
        account = "b"
        assertNull(store.getCurrentTimeSeconds("same-book-id"))
        assertTrue(store.pending().isEmpty())
        assertFalse(store.isCurrent(old))
        store.recordProgress("same-book-id", 20.0, 300.0)
        account = "a"
        assertEquals(120.0, store.pending().single().currentTimeSeconds, 0.0)
        account = null
        assertTrue(store.pending().isEmpty())
    }

    @Test fun legacyPositionMigratesToOnlyOneAccount() {
        val prefs = MemoryPreferences()
        prefs.edit().putFloat("current_time_seconds_book", 42f).commit()
        assertEquals(42.0, AudiobookProgressStore(prefs) { "a" }.getCurrentTimeSeconds("book")!!, 0.0)
        assertNull(AudiobookProgressStore(prefs) { "b" }.getCurrentTimeSeconds("book"))
    }

    @Test fun clearingBookRemovesBothLocalPositionAndPendingSync() {
        val store = AudiobookProgressStore(MemoryPreferences()) { "a" }
        store.recordProgress("book", 120.0, 300.0)
        store.clearBook("book")
        assertNull(store.getCurrentTimeSeconds("book"))
        assertTrue(store.pending().isEmpty())
    }
}

package se.soundnav.app.data.sync

import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import se.soundnav.app.data.local.AudiobookProgressStore
import se.soundnav.app.testing.MemoryPreferences

class AudiobookProgressSyncTest {
    @Test fun networkFailurePreservesPositionUntilLaterSuccessfulRetry() = runTest {
        val prefs = MemoryPreferences()
        val store = AudiobookProgressStore(prefs) { "a" }
        store.recordProgress("book", 135.0, 300.0)
        val failing = AudiobookProgressSync(store) { throw IOException("offline") }
        try { failing.flush(); fail("Expected offline failure") } catch (_: IOException) { }
        val restored = AudiobookProgressStore(prefs) { "a" }
        val sent = mutableListOf<Double>()
        AudiobookProgressSync(restored) { sent += it.currentTimeSeconds }.flush()
        assertEquals(listOf(135.0), sent)
        assertTrue(restored.pending().isEmpty())
        assertEquals(135.0, restored.getCurrentTimeSeconds("book")!!, 0.0)
    }

    @Test fun newerSeekDuringInFlightSyncRemainsPending() = runTest {
        val store = AudiobookProgressStore(MemoryPreferences()) { "a" }
        store.recordProgress("book", 200.0, 300.0)
        AudiobookProgressSync(store) { store.recordProgress("book", 30.0, 300.0, allowRewind = true) }.flush()
        assertEquals(30.0, store.pending().single().currentTimeSeconds, 0.0)
    }

    @Test fun cancellationNeverAcknowledgesUnsentProgress() = runTest {
        val store = AudiobookProgressStore(MemoryPreferences()) { "a" }
        store.recordProgress("book", 120.0, 300.0)
        try { AudiobookProgressSync(store) { throw CancellationException() }.flush() }
        catch (_: CancellationException) { }
        assertEquals(1, store.pending().size)
    }
}

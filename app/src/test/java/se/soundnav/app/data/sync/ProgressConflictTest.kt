package se.soundnav.app.data.sync

import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import se.soundnav.app.data.local.AudiobookProgressStore
import se.soundnav.app.testing.MemoryPreferences

class ProgressConflictTest {
    @Test fun anotherDevicesForwardSeekOrRewindCannotBeOverwritten() = runTest {
        for (remoteTime in listOf(500.0, 20.0)) {
            val store = AudiobookProgressStore(MemoryPreferences()) { "a" }
            store.observeServer("a", "book", RemoteAudiobookProgress(100.0, updatedAt = 1))
            store.recordProgress("book", 150.0, 1000.0)
            var sent = false
            AudiobookProgressSync(store, { RemoteAudiobookProgress(remoteTime, updatedAt = 2) }) { sent = true }.flush()
            assertFalse(sent)
            assertEquals(remoteTime, store.conflicts().single().conflict!!.currentTimeSeconds, 0.0)
            assertEquals(150.0, store.getCurrentTimeSeconds("book")!!, 0.0)
        }
    }
    @Test fun keepLocalRequiresChoiceThenRechecksServerBeforeSending() = runTest {
        val store = AudiobookProgressStore(MemoryPreferences()) { "a" }
        store.observeServer("a", "book", RemoteAudiobookProgress(100.0))
        store.recordProgress("book", 150.0, 1000.0)
        var server = RemoteAudiobookProgress(500.0)
        val sent = mutableListOf<Double>()
        val sync = AudiobookProgressSync(store, { server }) { sent += it.currentTimeSeconds }
        sync.flush()
        assertTrue(store.resolveConflict(store.conflicts().single(), true))
        sync.flush()
        assertEquals(listOf(150.0), sent)
        assertTrue(store.pending().isEmpty())
    }
    @Test fun keepServerAdoptsEvenLowerPositionWithoutSendingLocalPatch() = runTest {
        val store = AudiobookProgressStore(MemoryPreferences()) { "a" }
        store.observeServer("a", "book", RemoteAudiobookProgress(100.0))
        store.recordProgress("book", 150.0, 1000.0)
        AudiobookProgressSync(store, { RemoteAudiobookProgress(20.0) }) { fail("No write") }.flush()
        assertTrue(store.resolveConflict(store.conflicts().single(), false))
        assertTrue(store.pending().isEmpty())
        assertEquals(20.0, store.resumeTimeSeconds("book", 20.0)!!, 0.0)
    }
    @Test fun unchangedBaselineAllowsOfflineProgressAndOwnAcksRebaseNewerEdits() = runTest {
        val store = AudiobookProgressStore(MemoryPreferences()) { "a" }
        store.observeServer("a", "book", RemoteAudiobookProgress(100.0))
        val first = store.recordProgress("book", 150.0, 1000.0)!!
        store.recordProgress("book", 170.0, 1000.0)
        store.acknowledge(first)
        var sent = false
        AudiobookProgressSync(store, { RemoteAudiobookProgress(150.0, updatedAt = 3) }) { sent = true }.flush()
        assertTrue(sent)
        assertTrue(store.conflicts().isEmpty())
    }
    @Test fun metadataRefreshCannotHideAnExternalChangeOrRebasePendingProgress() = runTest {
        val store = AudiobookProgressStore(MemoryPreferences()) { "a" }
        store.observeServer("a", "book", RemoteAudiobookProgress(100.0))
        val value = store.recordProgress("book", 120.0, 1000.0)!!
        store.acknowledge(value)
        store.observeServer("a", "book", RemoteAudiobookProgress(500.0))
        store.recordProgress("book", 140.0, 1000.0)
        AudiobookProgressSync(store, { RemoteAudiobookProgress(500.0) }) { fail("No overwrite") }.flush()
        assertEquals(1, store.conflicts().size)
    }
    @Test fun failedRemoteReadAndLegacyUnknownBaselineNeverSilentlyOverwrite() = runTest {
        val store = AudiobookProgressStore(MemoryPreferences()) { "a" }
        store.recordProgress("book", 120.0, 1000.0)
        try { AudiobookProgressSync(store, { throw IOException() }) { fail("No write") }.flush() }
        catch (_: IOException) { }
        assertEquals(1, store.pending().size)
        AudiobookProgressSync(store, { RemoteAudiobookProgress(500.0) }) { fail("No write") }.flush()
        assertEquals(1, store.conflicts().size)
    }
    @Test fun existingZeroPositionIsDifferentFromNoServerProgressForLegacyQueue() {
        assertTrue(progressConflicts(null, RemoteAudiobookProgress(0.0), 120.0))
        assertFalse(progressConflicts(null, RemoteAudiobookProgress(exists = false), 120.0))
    }
    @Test fun startingFromFreshServerCanAdoptARewindButCannotDiscardOfflineEdits() {
        val store = AudiobookProgressStore(MemoryPreferences()) { "a" }
        val first = store.recordProgress("book", 150.0, 1000.0)!!
        store.acknowledge(first)
        store.acceptServerForPlayback("book", RemoteAudiobookProgress(20.0, updatedAt = 2))
        assertEquals(20.0, store.resumeTimeSeconds("book", 20.0)!!, 0.0)
        store.recordProgress("book", 40.0, 1000.0)
        store.acceptServerForPlayback("book", RemoteAudiobookProgress(500.0, updatedAt = 3))
        assertEquals(40.0, store.pending().single().currentTimeSeconds, 0.0)
    }
    @Test fun withoutAskingDeviceWinsAndWaitingConflictsAreResolvedLocally() = runTest {
        val store = AudiobookProgressStore(MemoryPreferences()) { "a" }
        store.observeServer("a", "book", RemoteAudiobookProgress(100.0))
        store.recordProgress("book", 150.0, 1000.0)
        var ask = true
        val sent = mutableListOf<Double>()
        val sync = AudiobookProgressSync(store, { RemoteAudiobookProgress(500.0) }, { ask }) { sent += it.currentTimeSeconds }
        sync.flush()
        assertEquals(1, store.conflicts().size)
        ask = false
        sync.flush()
        assertEquals(listOf(150.0), sent)
        assertTrue(store.conflicts().isEmpty())
        assertTrue(store.pending().isEmpty())
        store.recordProgress("book", 170.0, 1000.0)
        sync.flush()
        assertEquals(listOf(150.0, 170.0), sent)
    }
    @Test fun liveSessionWriteUsesTheSameConflictGate() = runTest {
        val store = AudiobookProgressStore(MemoryPreferences()) { "a" }
        store.observeServer("a", "book", RemoteAudiobookProgress(100.0))
        val value = store.recordProgress("book", 120.0, 1000.0)!!
        val sync = AudiobookProgressSync(store, { RemoteAudiobookProgress(500.0) }) { }
        assertFalse(sync.syncLocked(value) { fail("Session must not overwrite") })
    }
}

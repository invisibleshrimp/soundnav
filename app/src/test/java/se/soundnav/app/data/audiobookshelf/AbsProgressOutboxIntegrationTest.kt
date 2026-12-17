package se.soundnav.app.data.audiobookshelf

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Test
import org.mockito.Mockito
import se.soundnav.app.data.local.AudiobookProgressStore
import se.soundnav.app.data.local.AudiobookshelfCredentials
import se.soundnav.app.data.local.AudiobookshelfCredentialsStore
import se.soundnav.app.data.local.progressScope
import se.soundnav.app.data.sync.AudiobookProgressSync
import se.soundnav.app.testing.MemoryPreferences

class AbsProgressOutboxIntegrationTest {
    @Test fun failedHttpPatchRetriesAfterRecreationWithLatestIntentionalRewind() = runBlocking {
        MockWebServer().use { server ->
            val credentials = credentials(server)
            val repository = repository(credentials)
            val prefs = MemoryPreferences()
            val store = AudiobookProgressStore(prefs) { credentials.progressScope() }
            store.recordProgress("book", 200.0, 300.0)
            fun sync(progress: AudiobookProgressStore) = AudiobookProgressSync(progress) {
                repository.reportProgress(it.bookId, it.currentTimeSeconds, it.durationSeconds, it.scope)
            }
            server.enqueue(MockResponse().setResponseCode(503))
            try { sync(store).flush(); fail("Expected server failure") } catch (_: AudiobookshelfException) { }
            assertEquals(1, store.pending().size)
            store.recordProgress("book", 40.0, 300.0, allowRewind = true)
            val restored = AudiobookProgressStore(prefs) { credentials.progressScope() }
            server.enqueue(MockResponse().setResponseCode(204))
            sync(restored).flush()
            server.takeRequest()
            val request = server.takeRequest()
            assertEquals("PATCH", request.method)
            assertEquals("/api/me/progress/book", request.path)
            assertEquals("Bearer test-token", request.getHeader("Authorization"))
            assertTrue(request.body.readUtf8().contains("\"currentTime\":40.0"))
            assertTrue(restored.pending().isEmpty())
            assertEquals(40.0, restored.getCurrentTimeSeconds("book")!!, 0.0)
        }
    }

    @Test fun changedAccountRejectsOldQueuedRequestBeforeHttpCall() = runBlocking {
        MockWebServer().use { server ->
            val repository = repository(credentials(server))
            try {
                repository.reportProgress("book", 40.0, 300.0, "another-account")
                fail("Expected account guard")
            } catch (_: IllegalStateException) { }
            assertEquals(0, server.requestCount)
        }
    }

    private fun credentials(server: MockWebServer) = AudiobookshelfCredentials(
        server.url("/").toString().trimEnd('/'), "test-user", "test-password", "test-token", "library",
    )
    private fun repository(credentials: AudiobookshelfCredentials): AudiobookshelfRepository {
        val store = Mockito.mock(AudiobookshelfCredentialsStore::class.java)
        Mockito.`when`(store.getCredentials()).thenReturn(credentials)
        return AudiobookshelfRepository(store)
    }
}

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
import se.soundnav.app.data.sync.RemoteAudiobookProgress
import se.soundnav.app.testing.MemoryPreferences

class AbsProgressConflictHttpTest {
    @Test fun changedServerProgressIsReadBeforeAnyPatchAndExplicitChoiceIsRechecked() = runBlocking {
        MockWebServer().use { server ->
            val creds = AudiobookshelfCredentials(server.url("/").toString().trimEnd('/'), "user", "test-password", "test-token", "library")
            val credentials = Mockito.mock(AudiobookshelfCredentialsStore::class.java)
            Mockito.`when`(credentials.getCredentials()).thenReturn(creds)
            val repo = AudiobookshelfRepository(credentials)
            val store = AudiobookProgressStore(MemoryPreferences()) { creds.progressScope() }
            store.observeServer(creds.progressScope(), "book", RemoteAudiobookProgress(100.0))
            store.recordProgress("book", 150.0, 1000.0)
            val sync = AudiobookProgressSync(store, { repo.getRemoteProgress(it.bookId, it.scope) }) {
                repo.reportProgress(it.bookId, it.currentTimeSeconds, it.durationSeconds, it.scope)
            }
            server.enqueue(MockResponse().setBody("""{"currentTime":500,"duration":1000,"lastUpdate":2}"""))
            sync.flush()
            assertEquals(1, server.requestCount)
            val request = server.takeRequest()
            assertEquals("GET", request.method)
            assertEquals("/api/me/progress/book", request.path)
            assertEquals("Bearer test-token", request.getHeader("Authorization"))
            assertEquals(500.0, store.conflicts().single().conflict!!.currentTimeSeconds, 0.0)
            assertTrue(store.resolveConflict(store.conflicts().single(), true))
            server.enqueue(MockResponse().setBody("""{"currentTime":600,"duration":1000,"lastUpdate":3}"""))
            sync.flush()
            assertEquals(2, server.requestCount)
            assertEquals(600.0, store.conflicts().single().conflict!!.currentTimeSeconds, 0.0)
        }
    }
}

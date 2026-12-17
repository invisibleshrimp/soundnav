package se.soundnav.app.data.audiobookshelf

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito
import se.soundnav.app.data.local.AudiobookshelfCredentials
import se.soundnav.app.data.local.AudiobookshelfCredentialsStore

class AbsBookPlaybackTest {
    @Test
    fun loadsItemOnceAndFetchesProgressConcurrentlyBeforeResumingCorrectTrack() = runBlocking {
        MockWebServer().use { server ->
            val bothRequests = CountDownLatch(2)
            server.dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    bothRequests.countDown()
                    if (!bothRequests.await(3, TimeUnit.SECONDS)) return MockResponse().setResponseCode(504)
                    return when (request.path) {
                        "/api/items/book-1?expanded=1" -> jsonResponse(ITEM)
                        "/api/me" -> jsonResponse(PROGRESS)
                        else -> MockResponse().setResponseCode(404)
                    }
                }
            }
            val playback = repository(server).getBookPlayback("book-1")
            assertEquals(2, server.requestCount)
            assertEquals(listOf("abs:book-1:one", "abs:book-1:two"), playback.tracks.map { it.id })
            assertEquals(135.0, playback.book.currentTimeSeconds!!, 0.0)
            val start = playback.book.resumeStartPosition(playback.tracks)
            assertEquals(1, start.trackIndex)
            assertEquals(35_000L, start.positionMs)
            assertTrue(playback.tracks.first().path!!.contains("/api/items/book-1/file/one?token=test-token"))
            repeat(2) {
                assertEquals("Bearer test-token", server.takeRequest().getHeader("Authorization"))
            }
        }
    }

    @Test
    fun progressFailureKeepsItemResumePositionAndPlayableTracks() = runBlocking {
        MockWebServer().use { server ->
            server.dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest) = when (request.path) {
                    "/api/me" -> MockResponse().setResponseCode(503)
                    else -> jsonResponse(ITEM)
                }
            }
            val playback = repository(server).getBookPlayback("book-1")
            assertEquals(80.0, playback.book.currentTimeSeconds!!, 0.0)
            assertEquals(80_000L, playback.book.resumeStartPosition(playback.tracks).positionMs)
            assertEquals(2, server.requestCount)
        }
    }

    @Test
    fun missingAudioFileListStillUsesDirectPlayFallback() = runBlocking {
        MockWebServer().use { server ->
            server.dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest) = when (request.path) {
                    "/api/me" -> jsonResponse(PROGRESS)
                    "/api/items/book-1/play" -> jsonResponse(
                        """{"audioTracks":[{"index":0,"duration":300,"contentUrl":"/audio/book.m4b"}]}""",
                    )
                    else -> jsonResponse(
                        """{"id":"book-1","media":{"duration":300,"metadata":{"title":"Book"}}}""",
                    )
                }
            }
            val playback = repository(server).getBookPlayback("book-1")
            assertEquals(3, server.requestCount)
            assertEquals(1, playback.tracks.size)
            assertTrue(playback.tracks.single().path!!.endsWith("/audio/book.m4b?token=test-token"))
            assertEquals(135_000L, playback.book.resumeStartPosition(playback.tracks).positionMs)
        }
    }

    private fun repository(server: MockWebServer): AudiobookshelfRepository {
        val store = Mockito.mock(AudiobookshelfCredentialsStore::class.java)
        Mockito.`when`(store.getCredentials()).thenReturn(
            AudiobookshelfCredentials(
                serverUrl = server.url("/").toString().trimEnd('/'),
                username = "test-user",
                password = "test-password",
                token = "test-token",
                libraryId = "library-1",
            ),
        )
        return AudiobookshelfRepository(store)
    }

    private fun jsonResponse(body: String) = MockResponse()
        .setHeader("Content-Type", "application/json")
        .setBody(body)

    private companion object {
        const val ITEM = """{
            "id":"book-1",
            "userMediaProgress":{"currentTime":80,"duration":300},
            "media":{
                "duration":300,"metadata":{"title":"Book","authorName":"Author"},
                "audioFiles":[{"ino":"one","duration":100},{"ino":"two","duration":200}]
            }
        }"""
        const val PROGRESS = """{
            "mediaProgress":[{"libraryItemId":"book-1","currentTime":135,"duration":300,"progress":0.45}]
        }"""
    }
}

package se.soundnav.app.data.offline

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import se.soundnav.app.data.audiobookshelf.AbsBook
import se.soundnav.app.data.network.model.Song

class DownloadPolicyTest {
    @Test
    fun queuedDownloadSurvivesSerializationWithoutAuthenticatedUrl() {
        val queued = QueuedDownload.from(
            Song(
                id = "abs:book:1",
                title = "Chapter 1",
                path = "https://server/audio?token=secret",
                coverArt = "https://server/cover?token=secret",
            ),
        )
        val restored = Json.decodeFromString<QueuedDownload>(Json.encodeToString(queued.copy(paused = true)))

        assertEquals(queued.id, restored.id)
        assertNull(restored.path)
        assertNull(restored.coverArt)
        assertEquals(true, restored.paused)
        assertFalse(Json.encodeToString(queued).contains("secret"))
    }

    @Test
    fun seriesKeepsOnlyNextUnreadBook() {
        val books = listOf(
            AbsBook(id = "one", title = "One", isFinished = true),
            AbsBook(id = "two", title = "Two", playProgress = 0.25f),
            AbsBook(id = "three", title = "Three"),
        )
        assertEquals("two", nextUnreadBook(books)?.id)
        assertNull(nextUnreadBook(books.map { it.copy(isFinished = true) }))
    }
}

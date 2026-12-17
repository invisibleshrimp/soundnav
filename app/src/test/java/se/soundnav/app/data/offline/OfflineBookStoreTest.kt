package se.soundnav.app.data.offline

import org.junit.Assert.*
import org.junit.Test
import se.soundnav.app.data.audiobookshelf.AbsBook
import se.soundnav.app.data.audiobookshelf.resumeStartPosition
import se.soundnav.app.data.network.model.Song
import se.soundnav.app.testing.MemoryPreferences

class OfflineBookStoreTest {
    private val tracks = listOf(
        Song("abs:book:200", "First", album = "Book", duration = 100, path = "https://user:secret@server/api/items/book/file/200?token=secret-token"),
        Song("abs:book:10", "Second", album = "Book", duration = 200, path = "https://server/api/items/book/file/10?token=secret-token"))
    @Test fun originalOrderAndDurationsSurviveRestartAndResumeCorrectly() {
        val prefs = MemoryPreferences()
        OfflineBookStore(prefs) { "a" }.remember("book", tracks)
        val restored = OfflineBookStore(prefs) { "a" }.get("book")!!
        val playable = restored.playableTracks({ true }, { null })
        assertEquals(tracks.map { it.id }, playable.map { it.id })
        assertEquals(listOf(100, 200), playable.map { it.duration })
        val start = AbsBook("book", "Book", currentTimeSeconds = 135.0).resumeStartPosition(playable)
        assertEquals(1, start.trackIndex)
        assertEquals(35_000L, start.positionMs)
        assertFalse(prefs.all.values.toString().contains("secret"))
        assertEquals("/api/items/book/file/200", restored.tracks.first().relativePath)
    }
    @Test fun missingFileOrDurationCannotPretendToBeACompleteOfflineBook() {
        val store = OfflineBookStore(MemoryPreferences()) { "a" }
        store.remember("book", tracks)
        assertTrue(store.get("book")!!.playableTracks({ it.endsWith("200") }, { null }).isEmpty())
        store.remember("book", tracks.map { it.copy(duration = null) })
        assertTrue(store.get("book")!!.playableTracks({ true }, { null }).isEmpty())
    }
    @Test fun accountSwitchDoesNotReuseAnothersManifest() {
        var account = "a"
        val store = OfflineBookStore(MemoryPreferences()) { account }
        store.remember("book", tracks)
        account = "b"
        assertNull(store.get("book"))
    }
    @Test fun localAudioNeverRequiresRemoteUrlOrNetwork() {
        assertEquals("file:///offline/book", preferLocalAudio("file:///offline/book") { error("Must not call network URL builder") })
        assertEquals("https://server/audio", preferLocalAudio(null) { "https://server/audio" })
    }
}

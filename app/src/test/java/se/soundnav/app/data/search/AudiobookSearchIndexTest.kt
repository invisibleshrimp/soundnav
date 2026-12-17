package se.soundnav.app.data.search

import java.io.IOException
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import se.soundnav.app.data.audiobookshelf.AbsBook
import se.soundnav.app.testing.MemoryPreferences

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class AudiobookSearchIndexTest {
    @Test fun queriesReuseOneFetchAndMatchAuthorNarratorAndTitle() = runTest {
        var calls = 0
        val index = AudiobookSearchIndex(MemoryPreferences(), { "a" }, {
            calls++; listOf(AbsBook("book", "The title", author = "Writer", narrator = "Reader"))
        }, workScope = backgroundScope, ioDispatcher = StandardTestDispatcher(testScheduler), computeDispatcher = StandardTestDispatcher(testScheduler))
        for (query in listOf("TITLE", "writer", "reader")) {
            assertEquals("book", index.search(query).toList().last().books.single().id)
        }
        assertEquals(1, calls)
    }
    @Test fun cancelledTypedQueryDoesNotRestartSharedDownload() = runTest {
        var calls = 0
        val index = AudiobookSearchIndex(MemoryPreferences(), { "a" }, {
            calls++; delay(1000); listOf(AbsBook("book", "Title"))
        }, workScope = backgroundScope, ioDispatcher = StandardTestDispatcher(testScheduler), computeDispatcher = StandardTestDispatcher(testScheduler))
        val old = launch { index.search("ti").toList() }
        runCurrent(); old.cancel()
        val next = async { index.search("title").toList() }
        next.await()
        assertEquals(1, calls)
    }
    @Test fun staleSavedResultsSurviveFailedRefreshAfterRestart() = runTest {
        val prefs = MemoryPreferences()
        var now = 0L
        val first = AudiobookSearchIndex(prefs, { "a" }, { listOf(AbsBook("book", "Title")) }, { now }, backgroundScope, StandardTestDispatcher(testScheduler), StandardTestDispatcher(testScheduler))
        first.search("title").toList()
        now = 600_000L
        val restored = AudiobookSearchIndex(prefs, { "a" }, { throw IOException("offline") }, { now }, backgroundScope, StandardTestDispatcher(testScheduler), StandardTestDispatcher(testScheduler))
        val results = restored.search("title").toList()
        assertTrue(results.first().refreshing)
        assertTrue(results.last().failed)
        assertTrue(results.last().saved)
        assertEquals("book", results.last().books.single().id)
    }
    @Test fun accountChangesNeverPublishOrCacheAnotherAccountsLibrary() = runTest {
        var account = "a"
        val prefs = MemoryPreferences()
        val index = AudiobookSearchIndex(prefs, { account }, { delay(1000); listOf(AbsBook(account, "Title")) }, workScope = backgroundScope, ioDispatcher = StandardTestDispatcher(testScheduler), computeDispatcher = StandardTestDispatcher(testScheduler))
        val old = async { index.search("title").toList() }
        runCurrent(); account = "b"
        assertTrue(old.await().isEmpty())
        assertEquals("b", index.search("title").toList().last().books.single().id)
    }
    @Test fun indexCanBeClearedAndNoEncryptionFallbackStillWorksInMemory() = runTest {
        var calls = 0
        val index = AudiobookSearchIndex(null, { "a" }, { calls++; listOf(AbsBook("book", "Title")) }, workScope = backgroundScope, ioDispatcher = StandardTestDispatcher(testScheduler), computeDispatcher = StandardTestDispatcher(testScheduler))
        index.search("title").toList()
        index.clear()
        index.search("title").toList()
        assertEquals(2, calls)
    }
}

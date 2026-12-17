package se.soundnav.app.ui.home

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import se.soundnav.app.data.audiobookshelf.AbsAuthor
import se.soundnav.app.data.home.HomeFeed
import se.soundnav.app.data.local.HomeSectionId

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class HomeFeedLoadingTest {
    @Test fun fastSectionAppearsBeforeSlowSourceCompletes() = runTest {
        val completed = mutableListOf<HomeSectionId>()
        val requests: Map<HomeSectionId, suspend () -> HomeFeedUpdate> = mapOf(
            HomeSectionId.Liked to { delay(10_000); { it } },
            HomeSectionId.NewestAuthors to { delay(100); { it.copy(newestAuthors = listOf(AbsAuthor("author", "Author"))) } },
        )
        val job = launch { refreshHomeSections(requests, { id, _ -> completed += id }, { fail("No errors expected") }) }
        advanceTimeBy(101)
        runCurrent()
        assertEquals(listOf(HomeSectionId.NewestAuthors), completed)
        assertTrue(job.isActive)
        job.join()
        assertEquals(2, completed.size)
    }

    @Test fun failedSectionKeepsCachedContentWhileAnotherSectionUpdates() = runTest {
        var feed = HomeFeed(newestAuthors = listOf(AbsAuthor("cached", "Cached author")))
        val failures = mutableListOf<HomeSectionId>()
        val requests: Map<HomeSectionId, suspend () -> HomeFeedUpdate> = mapOf(
            HomeSectionId.NewestAuthors to { throw IllegalStateException("offline") },
            HomeSectionId.Liked to { { it.copy(recentlyAddedSeries = emptyList()) } },
        )
        refreshHomeSections(requests, { _, update -> feed = update(feed) }, { failures += it })
        assertEquals("Cached author", feed.newestAuthors.single().name)
        assertEquals(listOf(HomeSectionId.NewestAuthors), failures)
    }

    @Test fun cancellationIsNotReportedAsServerFailure() = runTest {
        var failures = 0
        val job = launch {
            refreshHomeSections(mapOf(HomeSectionId.Liked to { throw CancellationException() }),
                { _, _ -> fail("No results expected") }, { failures++ })
        }
        job.join()
        assertEquals(0, failures)
    }
}

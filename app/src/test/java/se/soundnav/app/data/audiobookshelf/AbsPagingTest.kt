package se.soundnav.app.data.audiobookshelf

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class AbsPagingTest {
    @Test
    fun followsReportedTotalPastFormerPageLimit() = runBlocking {
        val source = (0 until 2_075).map(Int::toString)
        var requests = 0

        val result = collectAbsPages(
            pageSize = 50,
            keySelector = { it },
        ) { page, limit ->
            requests++
            AbsPage(
                items = source.drop(page * limit).take(limit),
                total = source.size,
            )
        }

        assertEquals(source, result)
        assertEquals(42, requests)
    }

    @Test
    fun missingTotalContinuesUntilShortPage() = runBlocking {
        val source = (0 until 125).map(Int::toString)

        val result = collectAbsPages(
            pageSize = 50,
            keySelector = { it },
        ) { page, limit ->
            AbsPage(
                items = source.drop(page * limit).take(limit),
                total = null,
            )
        }

        assertEquals(source, result)
    }

    @Test
    fun repeatedPageStopsWithoutDuplicatingItems() = runBlocking {
        var requests = 0
        val firstPage = (0 until 50).map(Int::toString)

        val result = collectAbsPages(
            pageSize = 50,
            keySelector = { it },
        ) { _, _ ->
            requests++
            AbsPage(items = firstPage, total = 1_000)
        }

        assertEquals(firstPage, result)
        assertEquals(2, requests)
    }
}

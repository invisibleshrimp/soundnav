package se.soundnav.app.data.network

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class OffsetPagingTest {
    @Test
    fun collectsEveryPageUsingReturnedBatchSizeAsOffset() = runBlocking {
        val source = (0 until 1_205).map(Int::toString)
        val offsets = mutableListOf<Int>()

        val result = collectOffsetPages(
            pageSize = 500,
            keySelector = { it },
        ) { offset, size ->
            offsets += offset
            source.drop(offset).take(size)
        }

        assertEquals(source, result)
        assertEquals(listOf(0, 500, 1_000), offsets)
    }

    @Test
    fun explicitLimitPreservesIntentionalSamples() = runBlocking {
        val source = (0 until 1_000).map(Int::toString)

        val result = collectOffsetPages(
            limit = 300,
            pageSize = 500,
            keySelector = { it },
        ) { offset, size ->
            source.drop(offset).take(size)
        }

        assertEquals(source.take(300), result)
    }

    @Test
    fun uncappedCollectionIncludesItemsBeyondFormerImportLimit() = runBlocking {
        val source = (0 until 5_501).map(Int::toString)

        val result = collectOffsetPages(
            pageSize = 500,
            keySelector = { it },
        ) { offset, size ->
            source.drop(offset).take(size)
        }

        assertEquals("5500", result.last())
        assertEquals(source.size, result.size)
    }

    @Test
    fun repeatedPageStopsServersThatIgnoreOffset() = runBlocking {
        var requests = 0
        val firstPage = (0 until 500).map(Int::toString)

        val result = collectOffsetPages(
            pageSize = 500,
            keySelector = { it },
        ) { _, _ ->
            requests++
            firstPage
        }

        assertEquals(firstPage, result)
        assertEquals(2, requests)
    }
}

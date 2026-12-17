package se.soundnav.app.data.home

import org.junit.Assert.*
import org.junit.Test
import se.soundnav.app.data.audiobookshelf.AbsBook
import se.soundnav.app.data.audiobookshelf.AbsBookDetail
import se.soundnav.app.testing.MemoryPreferences

class HomeFeedCacheStoreTest {
    @Test fun savedContentSurvivesRecreationButNeverLeaksAcrossAccounts() {
        val prefs = MemoryPreferences()
        val feed = HomeFeed(continueListening = AbsBookDetail(AbsBook("book", "Saved book")))
        HomeFeedCacheStore(prefs) { 10_000L }.save("account-a", feed)
        val restored = HomeFeedCacheStore(prefs) { 11_000L }
        assertEquals(feed, restored.load("account-a"))
        assertNull(restored.load("account-b"))
    }

    @Test fun previewsAreBoundedWithoutChangingLiveFeedAndRetainTrackMetadata() {
        val prefs = MemoryPreferences()
        val songs = (1..45).map { se.soundnav.app.data.network.model.Song(it.toString(), "Song $it", duration = 180) }
        val live = HomeFeed(liked = songs)
        val cache = HomeFeedCacheStore(prefs)
        cache.save("a", live)
        assertEquals(45, live.liked.size)
        val preview = cache.load("a")!!
        assertEquals(20, preview.liked.size)
        assertEquals(180, preview.liked.first().duration)
        assertTrue(preview.retainSections(emptySet()).isEmpty)
    }

    @Test fun pendingLocalRewindIsShownEvenWhenServerCannotRefresh() {
        val store = se.soundnav.app.data.local.AudiobookProgressStore(MemoryPreferences()) { "a" }
        store.recordProgress("book", 0.0, 300.0, allowRewind = true)
        val cached = HomeFeed(continueListening = AbsBookDetail(AbsBook("book", "Book",
            currentTimeSeconds = 200.0, isFinished = true, durationSeconds = 300.0)))
        val local = cached.withLocalProgress(store).continueListening!!.book
        assertEquals(0.0, local.currentTimeSeconds!!, 0.0)
        assertFalse(local.isFinished)
    }

    @Test fun cacheClearingRemovesPersistedHomePreview() {
        val cache = HomeFeedCacheStore(MemoryPreferences())
        cache.save("a", HomeFeed(continueListening = AbsBookDetail(AbsBook("book", "Book"))))
        cache.clear()
        assertNull(cache.load("a"))
    }

    @Test fun expiredOrCorruptCacheDoesNotPreventFreshLoading() {
        val prefs = MemoryPreferences()
        HomeFeedCacheStore(prefs) { 0L }.save("a", HomeFeed())
        assertNull(HomeFeedCacheStore(prefs) { 8 * 24 * 60 * 60 * 1000L }.load("a"))
        prefs.edit().putString("feed", "broken-json").commit()
        assertNull(HomeFeedCacheStore(prefs).load("a"))
    }

    @Test fun unavailableEncryptionHasNoPlaintextFallbackAndDoesNotBreakLoading() {
        val cache = HomeFeedCacheStore(null)
        cache.save("a", HomeFeed())
        assertNull(cache.load("a"))
    }
}

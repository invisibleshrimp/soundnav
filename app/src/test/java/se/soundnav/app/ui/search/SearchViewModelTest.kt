package se.soundnav.app.ui.search

import android.content.Context
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import org.junit.Assert.*
import org.junit.Test
import org.mockito.Mockito
import se.soundnav.app.R
import se.soundnav.app.data.audiobookshelf.AbsBook
import se.soundnav.app.data.audiobookshelf.AudiobookshelfRepository
import se.soundnav.app.data.local.MusicExclusion
import se.soundnav.app.data.local.MusicExclusionKind
import se.soundnav.app.data.local.MusicExclusions
import se.soundnav.app.data.local.MusicPreferenceStore
import se.soundnav.app.data.local.SearchHistoryStore
import se.soundnav.app.data.local.ServerCredentialsStore
import se.soundnav.app.data.network.NavidromeRepository
import se.soundnav.app.data.network.model.Album
import se.soundnav.app.data.network.model.Artist
import se.soundnav.app.data.network.model.Playlist
import se.soundnav.app.data.network.model.SearchResult3
import se.soundnav.app.data.network.model.Song
import se.soundnav.app.data.search.AudiobookSearchIndex
import se.soundnav.app.testing.MemoryPreferences

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
    @Test fun musicAppearsWhileBookIndexIsStillLoading() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val gate = CompletableDeferred<List<AbsBook>>()
            val repo = Mockito.mock(NavidromeRepository::class.java)
            Mockito.`when`(repo.search("term")).thenReturn(listOf(Song("song", "Song")))
            val vm = model(repo, AudiobookSearchIndex(MemoryPreferences(), { "a" }, { gate.await() }, workScope = backgroundScope, ioDispatcher = StandardTestDispatcher(testScheduler), computeDispatcher = StandardTestDispatcher(testScheduler)))
            vm.updateQuery("term")
            advanceTimeBy(351); runCurrent()
            assertEquals("song", vm.uiState.value.musicResults.single().id)
            assertFalse(vm.uiState.value.musicLoading)
            assertTrue(vm.uiState.value.booksLoading)
            gate.complete(listOf(AbsBook("book", "Term book")))
            // Wait for the query's Default-dispatcher filtering via a state-flow predicate.
            kotlinx.coroutines.withTimeout(5_000) {
                vm.uiState.first { !it.booksLoading }
            }
            assertEquals("book", vm.uiState.value.audiobookResults.single().id)
        } finally { Dispatchers.resetMain() }
    }

    @Test fun oneFailedSourceDoesNotHideOtherResultsAndRetryIsIndependent() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repo = Mockito.mock(NavidromeRepository::class.java)
            Mockito.`when`(repo.search("term")).thenAnswer { throw IOException("music offline") }
            var bookFetches = 0
            val index = AudiobookSearchIndex(MemoryPreferences(), { "a" }, {
                bookFetches++; listOf(AbsBook("book", "Term book"))
            }, workScope = backgroundScope, ioDispatcher = StandardTestDispatcher(testScheduler), computeDispatcher = StandardTestDispatcher(testScheduler))
            val vm = model(repo, index)
            vm.updateQuery("term")
            advanceTimeBy(351); runCurrent()
            kotlinx.coroutines.withTimeout(5_000) { vm.uiState.first { !it.isLoading } }
            assertNotNull(vm.uiState.value.musicError)
            assertNull(vm.uiState.value.booksError)
            assertEquals("book", vm.uiState.value.audiobookResults.single().id)
            Mockito.doReturn(listOf(Song("song", "Song"))).`when`(repo).search("term")
            vm.retryMusic(); runCurrent()
            assertEquals("song", vm.uiState.value.musicResults.single().id)
            assertEquals(1, bookFetches)
            assertEquals("book", vm.uiState.value.audiobookResults.single().id)
        } finally { Dispatchers.resetMain() }
    }

    @Test fun historyOnlyStoresCommittedQueries() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repo = Mockito.mock(NavidromeRepository::class.java)
            Mockito.`when`(repo.search("ter")).thenReturn(emptyList())
            Mockito.`when`(repo.search("term")).thenReturn(emptyList())
            val history = defaultHistory()
            val dispatcher = StandardTestDispatcher(testScheduler)
            val index = AudiobookSearchIndex(MemoryPreferences(), { "a" }, { emptyList() },
                workScope = backgroundScope, ioDispatcher = dispatcher, computeDispatcher = dispatcher)
            val vm = model(repo, index, history)
            vm.updateQuery("ter")
            advanceTimeBy(1_000); runCurrent()
            vm.updateQuery("term")
            advanceTimeBy(1_000); runCurrent()
            Mockito.verify(history, Mockito.never()).add("ter")
            Mockito.verify(history, Mockito.never()).add("term")
            vm.commitQuery()
            Mockito.verify(history).add("term")
            assertEquals(listOf("term"), vm.uiState.value.recentQueries)
        } finally { Dispatchers.resetMain() }
    }

    @Test fun searchFindsCollectionsAndClearingTheQueryResetsThem() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repo = Mockito.mock(NavidromeRepository::class.java)
            Mockito.`when`(repo.search("term")).thenReturn(emptyList())
            Mockito.`when`(repo.searchMusicEntities("term")).thenReturn(
                SearchResult3(album = listOf(Album("album", "Term album")), artist = listOf(Artist("artist", "Term artist"))),
            )
            val dispatcher = StandardTestDispatcher(testScheduler)
            val index = AudiobookSearchIndex(MemoryPreferences(), { "a" }, { emptyList() },
                workScope = backgroundScope, ioDispatcher = dispatcher, computeDispatcher = dispatcher)
            val vm = model(repo, index)
            Mockito.`when`(repo.getPlaylists()).thenReturn(listOf(Playlist("match", "My TERMS"), Playlist("other", "Other")))
            vm.updateQuery("term")
            advanceTimeBy(351); runCurrent()
            val found = vm.uiState.value
            assertEquals("album", found.albumResults.single().id)
            assertEquals("artist", found.artistResults.single().id)
            assertEquals("match", found.playlistResults.single().id)
            vm.selectResultFilter(SearchResultFilter.Songs)
            assertFalse(vm.uiState.value.hasResults)
            vm.updateQuery("")
            assertNull(vm.uiState.value.resultFilter)
            assertTrue(vm.uiState.value.albumResults.isEmpty())
            assertFalse(vm.uiState.value.isLoading)
        } finally { Dispatchers.resetMain() }
    }

    @Test fun disablingHistoryHidesRecentQueriesAndBlocksWrites() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repo = Mockito.mock(NavidromeRepository::class.java)
            Mockito.`when`(repo.search("term")).thenReturn(listOf(Song("song", "Song")))
            val enabled = MutableStateFlow(true)
            val history = Mockito.mock(SearchHistoryStore::class.java)
            Mockito.`when`(history.enabled).thenReturn(enabled)
            Mockito.`when`(history.recentQueries()).thenAnswer { if (enabled.value) listOf("earlier") else emptyList<String>() }
            val index = AudiobookSearchIndex(
                MemoryPreferences(), { "a" }, { emptyList() }, workScope = backgroundScope,
                ioDispatcher = StandardTestDispatcher(testScheduler),
                computeDispatcher = StandardTestDispatcher(testScheduler),
            )
            val vm = model(repo, index, history)
            vm.updateQuery("term")
            runCurrent()
            assertEquals(listOf("earlier"), vm.uiState.value.recentQueries)
            enabled.value = false
            advanceTimeBy(351)
            runCurrent()
            assertTrue(vm.uiState.value.recentQueries.isEmpty())
            assertEquals("song", vm.uiState.value.musicResults.single().id)
            vm.commitQuery()
            Mockito.verify(history, Mockito.never()).add("term")
        } finally { Dispatchers.resetMain() }
    }

    @Test fun exactExcludedGenreCanBeSearchedAndPlayedManually() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repo = Mockito.mock(NavidromeRepository::class.java)
            val song = Song("song", "Song", genre = "Jazz")
            Mockito.`when`(repo.search("Jazz")).thenReturn(emptyList())
            Mockito.`when`(repo.getSongsByGenre("Jazz")).thenReturn(listOf(song))
            val dispatcher = StandardTestDispatcher(testScheduler)
            val index = AudiobookSearchIndex(
                MemoryPreferences(), { "a" }, { emptyList() }, workScope = backgroundScope,
                ioDispatcher = dispatcher, computeDispatcher = dispatcher,
            )
            val exclusions = MusicExclusions(listOf(MusicExclusion(MusicExclusionKind.Genre, "jazz", "Jazz")))
            val vm = model(repo, index, exclusions = exclusions)
            vm.updateQuery("Jazz")
            advanceTimeBy(351)
            runCurrent()
            assertEquals(listOf(song), vm.uiState.value.musicResults)
        } finally { Dispatchers.resetMain() }
    }

    private suspend fun model(
        repo: NavidromeRepository,
        index: AudiobookSearchIndex,
        history: SearchHistoryStore = defaultHistory(),
        exclusions: MusicExclusions = MusicExclusions(),
    ): SearchViewModel {
        Mockito.`when`(repo.getGenres()).thenReturn(emptyList())
        Mockito.`when`(repo.getAlbums(300)).thenReturn(emptyList())
        Mockito.`when`(repo.getArtists()).thenReturn(emptyList())
        Mockito.`when`(repo.getLibrarySongs(300)).thenReturn(emptyList())
        Mockito.`when`(repo.getPlaylists()).thenReturn(emptyList())
        val abs = Mockito.mock(AudiobookshelfRepository::class.java)
        Mockito.`when`(abs.hasConfiguredBackend()).thenReturn(true)
        Mockito.`when`(abs.getAuthors()).thenReturn(emptyList())
        Mockito.`when`(abs.getSeries()).thenReturn(emptyList())
        val prefs = Mockito.mock(MusicPreferenceStore::class.java)
        Mockito.`when`(prefs.getHiddenGenres()).thenReturn(emptySet())
        val credentials = Mockito.mock(ServerCredentialsStore::class.java)
        Mockito.`when`(credentials.hasCredentials()).thenReturn(true)
        val context = Mockito.mock(Context::class.java)
        Mockito.`when`(context.getString(R.string.search_failed)).thenReturn("Search failed")
        return SearchViewModel(repo, abs, index, prefs, { exclusions }, history, credentials, context)
    }
    private fun defaultHistory(): SearchHistoryStore {
        val history = Mockito.mock(SearchHistoryStore::class.java)
        Mockito.`when`(history.enabled).thenReturn(MutableStateFlow(true))
        Mockito.`when`(history.recentQueries()).thenReturn(emptyList())
        Mockito.`when`(history.add("term")).thenReturn(listOf("term"))
        return history
    }

}

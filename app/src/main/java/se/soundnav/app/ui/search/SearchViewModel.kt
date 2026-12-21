package se.soundnav.app.ui.search

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.joinAll
import se.soundnav.app.data.search.AudiobookSearchIndex
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import se.soundnav.app.data.audiobookshelf.AbsBook
import se.soundnav.app.data.audiobookshelf.AudiobookshelfRepository
import se.soundnav.app.data.local.MusicExclusionKind
import se.soundnav.app.data.local.MusicExclusions
import se.soundnav.app.data.local.MusicPreferenceStore
import se.soundnav.app.data.local.SearchHistoryStore
import se.soundnav.app.data.local.ServerCredentialsStore
import se.soundnav.app.data.network.NavidromeRepository
import se.soundnav.app.data.network.model.Genre
import se.soundnav.app.data.network.model.Song
import se.soundnav.app.R

data class SearchUiState(
    val query: String = "",
    val musicResults: List<Song> = emptyList(),
    val audiobookResults: List<AbsBook> = emptyList(),
    val recentQueries: List<String> = emptyList(),
    val genres: List<Genre> = emptyList(),
    val exploreLibraryItems: List<ExploreLibraryItem> = emptyList(),
    val selectedSongIds: Set<String> = emptySet(),
    val selectedBookIds: Set<String> = emptySet(),
    val isLoading: Boolean = false,
    val musicEnabled: Boolean = false,
    val booksEnabled: Boolean = false,
    val musicLoading: Boolean = false,
    val booksLoading: Boolean = false,
    val musicError: String? = null,
    val booksError: String? = null,
    val savedBooks: Boolean = false,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
) {
    val hasResults: Boolean get() = musicResults.isNotEmpty() || audiobookResults.isNotEmpty()
    val isSelectionMode: Boolean get() = selectedSongIds.isNotEmpty() || selectedBookIds.isNotEmpty()
    val selectedCount: Int get() = selectedSongIds.size + selectedBookIds.size
}

class SearchViewModel(
    private val repository: NavidromeRepository,
    private val audiobookshelfRepository: AudiobookshelfRepository,
    private val audiobookSearchIndex: AudiobookSearchIndex,
    private val musicPreferenceStore: MusicPreferenceStore,
    private val musicExclusions: () -> MusicExclusions,
    private val searchHistoryStore: SearchHistoryStore,
    private val credentialsStore: ServerCredentialsStore,
    private val appContext: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SearchUiState(recentQueries = searchHistoryStore.recentQueries()),
    )
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private fun connectionIdentity(): String {
        val music = credentialsStore.getCredentials()
        return "${music?.serverUrl}:${music?.username}:${audiobookSearchIndex.identity()}"
    }
    private var searchIdentity = connectionIdentity()

    fun connectionChanged() {
        if (connectionIdentity() == searchIdentity) return
        _uiState.update { it.copy(genres = emptyList(), exploreLibraryItems = emptyList()) }
        startSearch(_uiState.value.query, false, false)
        viewModelScope.launch { refreshBrowseContent() }
    }

    private var musicJob: Job? = null
    private var booksJob: Job? = null
    private var generation = 0L
    private var historyJob: Job? = null

    init {
        viewModelScope.launch { refreshBrowseContent() }
        viewModelScope.launch {
            searchHistoryStore.enabled.collect { enabled ->
                if (!enabled) historyJob?.cancel()
                _uiState.update { it.copy(recentQueries = searchHistoryStore.recentQueries()) }
            }
        }
    }

    private suspend fun refreshBrowseContent() {
        val identity = connectionIdentity()
        val genres = runCatching { repository.getGenres() }
            .getOrDefault(emptyList())
            .filterVisibleGenres()
        val exploreLibraryItems = loadExploreLibraryItems()
        if (identity != connectionIdentity()) return
        _uiState.update {
            it.copy(
                genres = genres,
                exploreLibraryItems = exploreLibraryItems,
                recentQueries = searchHistoryStore.recentQueries(),
            )
        }
    }

    fun refresh() {
        val query = _uiState.value.query
        _uiState.update { it.copy(isRefreshing = true) }
        if (query.isBlank()) {
            viewModelScope.launch { try { refreshBrowseContent() } finally { _uiState.update { it.copy(isRefreshing = false) } } }
        } else {
            startSearch(query, force = true, debounce = false)
            _uiState.update { it.copy(isRefreshing = true) }
            val current = generation
            val jobs = listOfNotNull(musicJob, booksJob)
            viewModelScope.launch { jobs.joinAll(); if (generation == current) _uiState.update { it.copy(isRefreshing = false) } }
        }
    }

    private fun publish(query: String, token: Long, update: (SearchUiState) -> SearchUiState) {
        if (generation != token || _uiState.value.query != query) return
        _uiState.update { state -> update(state).let { it.copy(isLoading = it.musicLoading || it.booksLoading) } }
    }

    private fun startMusic(query: String, token: Long, debounce: Boolean) {
        musicJob?.cancel()
        if (!credentialsStore.hasCredentials()) return
        publish(query, token) { it.copy(musicLoading = true, musicError = null) }
        musicJob = viewModelScope.launch {
            if (debounce) delay(350)
            try {
                val songs = repository.search(query)
                val matchingRules = musicExclusions().rules.filter {
                    it.kind != MusicExclusionKind.Song && it.title.equals(query.trim(), ignoreCase = true)
                }
                val matchingExcludedSongs = matchingRules.flatMap { rule ->
                    try {
                        when (rule.kind) {
                            MusicExclusionKind.Genre -> repository.getSongsByGenre(rule.title)
                            MusicExclusionKind.Album -> repository.getAlbumSongs(rule.id)
                            MusicExclusionKind.Artist -> repository.getArtistSongs(rule.id)
                            MusicExclusionKind.Song -> emptyList()
                        }
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        emptyList()
                    }
                }
                publish(query, token) { it.copy(musicResults = (matchingExcludedSongs + songs).distinctBy(Song::id), musicLoading = false) }
            } catch (error: CancellationException) { throw error }
            catch (_: Exception) { publish(query, token) { it.copy(musicLoading = false, musicError = appContext.getString(R.string.search_failed)) } }
        }
    }
    private fun startBooks(query: String, token: Long, force: Boolean, debounce: Boolean) {
        booksJob?.cancel()
        if (!audiobookshelfRepository.hasConfiguredBackend()) return
        publish(query, token) { it.copy(booksLoading = true, booksError = null) }
        booksJob = viewModelScope.launch {
            if (debounce) delay(350)
            audiobookSearchIndex.search(query, force).collect { result ->
                publish(query, token) { it.copy(audiobookResults = result.books, booksLoading = result.refreshing,
                    savedBooks = result.saved, booksError = if (result.failed) appContext.getString(R.string.search_failed) else null) }
            }
            publish(query, token) { it.copy(booksLoading = false) }
        }
    }
    fun retryMusic() = startMusic(_uiState.value.query, generation, false)
    fun retryAudiobooks() = startBooks(_uiState.value.query, generation, true, false)

    private fun startSearch(value: String, force: Boolean, debounce: Boolean) {
        musicJob?.cancel(); booksJob?.cancel(); historyJob?.cancel()
        val token = ++generation
        val identity = connectionIdentity()
        val sameConnection = identity == searchIdentity
        searchIdentity = identity
        val music = credentialsStore.hasCredentials()
        val books = audiobookshelfRepository.hasConfiguredBackend()
        _uiState.update { it.copy(query = value, selectedSongIds = emptySet(), selectedBookIds = emptySet(),
            musicEnabled = music, booksEnabled = books, musicLoading = music && value.isNotBlank(),
            booksLoading = books && value.isNotBlank(), isLoading = value.isNotBlank() && (music || books),
            musicError = null, booksError = null, errorMessage = null, savedBooks = false, isRefreshing = false,
            musicResults = if (value == it.query && sameConnection) it.musicResults else emptyList(),
            audiobookResults = if (value == it.query && sameConnection) it.audiobookResults else emptyList()) }
        if (value.isBlank()) return
        if (searchHistoryStore.enabled.value) {
            historyJob = viewModelScope.launch {
                delay(350)
                publish(value, token) { it.copy(recentQueries = searchHistoryStore.add(value)) }
            }
        }
        startMusic(value, token, debounce)
        startBooks(value, token, force, debounce)
    }
    fun updateQuery(value: String) = startSearch(value, false, true)

    fun removeRecentQuery(query: String) {
        _uiState.update { it.copy(recentQueries = searchHistoryStore.remove(query)) }
    }

    fun clearRecentQueries() {
        searchHistoryStore.clear()
        _uiState.update { it.copy(recentQueries = emptyList()) }
    }

    fun startSongSelection(songId: String) {
        _uiState.update { it.copy(selectedSongIds = setOf(songId), selectedBookIds = emptySet()) }
    }

    fun toggleSongSelection(songId: String) {
        _uiState.update { state ->
            val ids = if (songId in state.selectedSongIds) {
                state.selectedSongIds - songId
            } else {
                state.selectedSongIds + songId
            }
            state.copy(selectedSongIds = ids)
        }
    }

    fun startBookSelection(bookId: String) {
        _uiState.update { it.copy(selectedSongIds = emptySet(), selectedBookIds = setOf(bookId)) }
    }

    fun toggleBookSelection(bookId: String) {
        _uiState.update { state ->
            val ids = if (bookId in state.selectedBookIds) {
                state.selectedBookIds - bookId
            } else {
                state.selectedBookIds + bookId
            }
            state.copy(selectedBookIds = ids)
        }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedSongIds = emptySet(), selectedBookIds = emptySet()) }
    }

    private suspend fun loadExploreLibraryItems(): List<ExploreLibraryItem> = coroutineScope {
        val candidates = mutableListOf<ExploreLibraryItem>()
        if (credentialsStore.hasCredentials()) {
            val albumsDeferred = async {
                runCatching { repository.getAlbums(300) }.getOrDefault(emptyList())
            }
            val artistsDeferred = async {
                runCatching { repository.getArtists() }.getOrDefault(emptyList())
            }
            val songsDeferred = async {
                runCatching { repository.getLibrarySongs(300) }.getOrDefault(emptyList())
            }
            val playlistsDeferred = async {
                runCatching { repository.getPlaylists() }.getOrDefault(emptyList())
            }
            albumsDeferred.await().forEach { album ->
                candidates += ExploreLibraryItem.AlbumItem(
                    album = album,
                    imageUrl = repository.getCoverArtUrl(album.coverArt ?: album.id),
                )
            }
            artistsDeferred.await().forEach { artist ->
                candidates += ExploreLibraryItem.ArtistItem(
                    artist = artist,
                    imageUrl = repository.getCoverArtUrl(artist.coverArt ?: artist.id),
                )
            }
            songsDeferred.await().forEach { song ->
                candidates += ExploreLibraryItem.SongItem(
                    song = song,
                    imageUrl = repository.resolveSongCoverUrl(song),
                )
            }
            playlistsDeferred.await().forEach { playlist ->
                candidates += ExploreLibraryItem.PlaylistItem(
                    playlist = playlist,
                    imageUrl = repository.getCoverArtUrl(playlist.coverArt ?: playlist.id),
                )
            }
        }
        if (audiobookshelfRepository.hasConfiguredBackend()) {
            val booksDeferred = async {
                runCatching { audiobookSearchIndex.booksForBrowse() }.getOrDefault(emptyList())
            }
            val authorsDeferred = async {
                runCatching { audiobookshelfRepository.getAuthors() }.getOrDefault(emptyList())
            }
            val seriesDeferred = async {
                runCatching { audiobookshelfRepository.getSeries() }.getOrDefault(emptyList())
            }
            booksDeferred.await().forEach { book ->
                candidates += ExploreLibraryItem.AudiobookItem(
                    book = book,
                    imageUrl = book.coverUrl,
                )
            }
            authorsDeferred.await().forEach { author ->
                candidates += ExploreLibraryItem.AuthorItem(
                    author = author,
                    imageUrl = author.imageUrl,
                )
            }
            seriesDeferred.await().forEach { series ->
                candidates += ExploreLibraryItem.SeriesItem(
                    series = series,
                    imageUrl = series.coverUrl,
                )
            }
        }
        candidates.shuffled().take(ExploreLibraryItemCount)
    }

    private companion object {
        const val ExploreLibraryItemCount = 5
    }

    private fun List<Genre>.filterVisibleGenres(): List<Genre> {
        val hiddenGenres = musicPreferenceStore.getHiddenGenres()
        if (hiddenGenres.isEmpty()) return this
        return filter { genre ->
            genre.value.trim().lowercase() !in hiddenGenres
        }
    }
}

package se.soundnav.app.ui.audiobooks

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import se.soundnav.app.AppContainer
import se.soundnav.app.data.audiobookshelf.AbsAuthor
import se.soundnav.app.data.audiobookshelf.AbsBook
import se.soundnav.app.data.audiobookshelf.AbsCollection
import se.soundnav.app.data.audiobookshelf.AbsLibrary
import se.soundnav.app.data.audiobookshelf.AbsSeries
import se.soundnav.app.data.audiobookshelf.AudiobookshelfException
import se.soundnav.app.data.audiobookshelf.AudiobookshelfRepository
import se.soundnav.app.data.network.model.Song
import se.soundnav.app.data.local.AudiobooksPreferenceStore
import se.soundnav.app.data.local.LibrarySecondaryFilterType
import se.soundnav.app.data.local.LibrarySortOrder
import se.soundnav.app.data.local.LibraryViewMode
import se.soundnav.app.data.offline.OfflineLibrary
import se.soundnav.app.R
import se.soundnav.app.ui.common.userFacingError
import se.soundnav.app.ui.library.LibrarySourceMode

enum class AudiobooksFilter {
    Books,
    Series,
    Collections,
    Authors,
    ;

    val storageValue: String
        get() = when (this) {
            Books -> "books"
            Series -> "series"
            Collections -> "collections"
            Authors -> "authors"
        }

    companion object {
        fun fromStorage(value: String?): AudiobooksFilter? {
            if (value.isNullOrBlank()) return null
            return entries.firstOrNull { it.storageValue == value }
        }
    }
}

data class AudiobooksUiState(
    val filter: AudiobooksFilter? = null,
    val showOnlyNotCompleted: Boolean = false,
    val sourceMode: LibrarySourceMode = LibrarySourceMode.All,
    val books: List<AbsBook> = emptyList(),
    val series: List<AbsSeries> = emptyList(),
    val collections: List<AbsCollection> = emptyList(),
    val authors: List<AbsAuthor> = emptyList(),
    val libraries: List<AbsLibrary> = emptyList(),
    val selectedLibraryId: String? = null,
    val hideLibraryPills: Boolean = false,
    val searchQuery: String = "",
    val downloadedBookIds: Set<String> = emptySet(),
    /** Resolved collection membership, used to keep Downloaded results scoped to local books. */
    val collectionBookIds: Map<String, Set<String>> = emptyMap(),
    val selectedBookIds: Set<String> = emptySet(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val backendConfigured: Boolean = false,
    val viewMode: LibraryViewMode = LibraryViewMode.LIST,
    val sortOrder: LibrarySortOrder = LibrarySortOrder.NAME,
    val secondaryFilterType: LibrarySecondaryFilterType? = null,
    val secondaryFilterValue: String? = null,
) {
    val isSelectionMode: Boolean get() = selectedBookIds.isNotEmpty()
    val selectedCount: Int get() = selectedBookIds.size

    val selectedLibraryName: String?
        get() = libraries.firstOrNull { it.id == selectedLibraryId }?.name

    private val booksForMode: List<AbsBook>
        get() = when (sourceMode) {
            LibrarySourceMode.All -> books
            LibrarySourceMode.Downloaded -> books.filter { it.id in downloadedBookIds }
        }

    private val seriesForMode: List<AbsSeries>
        get() = when (sourceMode) {
            LibrarySourceMode.All -> series
            LibrarySourceMode.Downloaded -> series.filter { series ->
                series.bookIds.any { it in downloadedBookIds } ||
                    booksForMode.any { series.id in it.seriesIds }
            }
        }

    private val collectionsForMode: List<AbsCollection>
        get() = when (sourceMode) {
            LibrarySourceMode.All -> collections
            LibrarySourceMode.Downloaded -> collections.filter { collection ->
                collectionBookIds[collection.id].orEmpty().any { it in downloadedBookIds }
            }
        }

    private val authorsForMode: List<AbsAuthor>
        get() = when (sourceMode) {
            LibrarySourceMode.All -> authors
            LibrarySourceMode.Downloaded -> {
                val downloadedAuthorIds = booksForMode.flatMapTo(mutableSetOf()) { it.authorIds }
                authors.filter { it.id in downloadedAuthorIds }
            }
        }

    val displayedBooks: List<AbsBook>
        get() = booksForMode
            .filterBooksNotCompleted(showOnlyNotCompleted)
            .filterByQuery(searchQuery) {
                listOfNotNull(it.title, it.author, it.narrator).joinToString(" ")
            }

    val displayedSeries: List<AbsSeries>
        get() = seriesForMode
            .filterSeriesNotCompleted(showOnlyNotCompleted)
            .filterByQuery(searchQuery) { it.name }

    val displayedCollections: List<AbsCollection>
        get() = collectionsForMode.filterByQuery(searchQuery) {
            listOfNotNull(it.name, it.description).joinToString(" ")
        }

    val displayedAuthors: List<AbsAuthor>
        get() = authorsForMode.filterByQuery(searchQuery) { it.name }

    val hasLoadedContent: Boolean
        get() = when (filter) {
            null -> booksForMode.isNotEmpty() || seriesForMode.isNotEmpty() ||
                collectionsForMode.isNotEmpty() || authorsForMode.isNotEmpty()
            AudiobooksFilter.Books -> booksForMode.isNotEmpty()
            AudiobooksFilter.Series -> seriesForMode.isNotEmpty()
            AudiobooksFilter.Collections -> collectionsForMode.isNotEmpty()
            AudiobooksFilter.Authors -> authorsForMode.isNotEmpty()
        }

    val displayedIsEmpty: Boolean
        get() = when (filter) {
            null -> displayedBooks.isEmpty() && displayedSeries.isEmpty() &&
                displayedCollections.isEmpty() && displayedAuthors.isEmpty()
            AudiobooksFilter.Books -> displayedBooks.isEmpty()
            AudiobooksFilter.Series -> displayedSeries.isEmpty()
            AudiobooksFilter.Collections -> displayedCollections.isEmpty()
            AudiobooksFilter.Authors -> displayedAuthors.isEmpty()
        }
}

class AudiobooksViewModel(
    private val repository: AudiobookshelfRepository,
    private val offlineLibrary: OfflineLibrary,
    private val audiobooksPrefs: AudiobooksPreferenceStore,
    private val appContext: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AudiobooksUiState(
            filter = audiobooksPrefs.getDefaultAudiobooksFilter(),
            showOnlyNotCompleted = defaultShowOnlyNotCompleted(audiobooksPrefs),
            hideLibraryPills = audiobooksPrefs.hideLibraryPills(),
            backendConfigured = repository.hasConfiguredBackend(),
            selectedLibraryId = repository.currentLibraryId(),
            downloadedBookIds = offlineLibrary.downloadedAbsBookIds(),
            viewMode = audiobooksPrefs.getLibraryViewMode(audiobooksPrefs.getDefaultAudiobooksFilter()),
            sortOrder = audiobooksPrefs.getLibrarySortOrder(audiobooksPrefs.getDefaultAudiobooksFilter()),
            secondaryFilterType = audiobooksPrefs.getSecondaryFilterType(),
            secondaryFilterValue = audiobooksPrefs.getSecondaryFilterValue(),
        ),
    )
    val uiState: StateFlow<AudiobooksUiState> = _uiState.asStateFlow()
    private val refreshMutex = Mutex()

    init {
        viewModelScope.launch {
            offlineLibrary.state.collect {
                _uiState.update {
                    it.copy(downloadedBookIds = offlineLibrary.downloadedAbsBookIds())
                }
                if (_uiState.value.sourceMode == LibrarySourceMode.Downloaded) {
                    resolveDownloadedCollectionMembership()
                }
            }
        }
        refresh()
    }

    fun selectFilter(filter: AudiobooksFilter) {
        if (_uiState.value.filter == filter) {
            clearFilter()
            return
        }
        _uiState.update {
            it.copy(
                filter = filter,
                viewMode = audiobooksPrefs.getLibraryViewMode(filter),
                sortOrder = audiobooksPrefs.getLibrarySortOrder(filter),
                showOnlyNotCompleted = it.showOnlyNotCompleted && filter.supportsNotCompletedFilter,
                selectedBookIds = emptySet(),
                errorMessage = null,
            )
        }
        refresh()
    }

    fun clearFilter() {
        if (_uiState.value.filter == null) return
        _uiState.update {
            it.copy(
                filter = null,
                viewMode = audiobooksPrefs.getLibraryViewMode(null),
                sortOrder = audiobooksPrefs.getLibrarySortOrder(null),
                showOnlyNotCompleted = false,
                selectedBookIds = emptySet(),
                errorMessage = null,
            )
        }
        refresh()
    }

    fun showOnlyNotCompleted() {
        val filter = _uiState.value.filter
        if ((filter != null && !filter.supportsNotCompletedFilter) ||
            _uiState.value.showOnlyNotCompleted
        ) return
        _uiState.update { it.copy(showOnlyNotCompleted = true) }
    }

    fun clearNotCompletedFilter() {
        if (!_uiState.value.showOnlyNotCompleted) return
        _uiState.update { it.copy(showOnlyNotCompleted = false) }
    }

    fun applyDefaultView() {
        val filter = audiobooksPrefs.getDefaultAudiobooksFilter()
        val showOnlyNotCompleted = defaultShowOnlyNotCompleted(audiobooksPrefs)
        if (
            _uiState.value.filter == filter &&
            _uiState.value.showOnlyNotCompleted == showOnlyNotCompleted
        ) {
            return
        }
        _uiState.update {
            it.copy(
                filter = filter,
                viewMode = audiobooksPrefs.getLibraryViewMode(filter),
                sortOrder = audiobooksPrefs.getLibrarySortOrder(filter),
                showOnlyNotCompleted = showOnlyNotCompleted,
                selectedBookIds = emptySet(),
                errorMessage = null,
            )
        }
        refresh()
    }

    fun applyLibraryPillsVisibility() {
        val hideLibraryPills = audiobooksPrefs.hideLibraryPills()
        if (_uiState.value.hideLibraryPills == hideLibraryPills) return
        _uiState.update { it.copy(hideLibraryPills = hideLibraryPills) }
    }

    private var sourceBeforeAutomaticOffline: LibrarySourceMode? = null

    fun applyAutomaticOfflineView(offline: Boolean) {
        if (offline && sourceBeforeAutomaticOffline == null) {
            sourceBeforeAutomaticOffline = _uiState.value.sourceMode
            setSourceMode(LibrarySourceMode.Downloaded)
        } else if (!offline) {
            val previous = sourceBeforeAutomaticOffline ?: return
            sourceBeforeAutomaticOffline = null
            setSourceMode(previous)
            if (previous == LibrarySourceMode.All) refresh()
        }
    }

    fun setSourceMode(mode: LibrarySourceMode) {
        if (_uiState.value.sourceMode == mode) return
        _uiState.update {
            it.copy(
                sourceMode = mode,
                selectedBookIds = emptySet(),
                downloadedBookIds = offlineLibrary.downloadedAbsBookIds(),
            )
        }
        if (mode == LibrarySourceMode.Downloaded) {
            viewModelScope.launch { resolveDownloadedCollectionMembership() }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun clearSearchQuery() {
        if (_uiState.value.searchQuery.isEmpty()) return
        _uiState.update { it.copy(searchQuery = "") }
    }

    fun applyLibraryPresentationPreference() {
        _uiState.update {
            it.copy(
                viewMode = audiobooksPrefs.getLibraryViewMode(it.filter),
                sortOrder = audiobooksPrefs.getLibrarySortOrder(it.filter),
            )
        }
    }

    fun setViewMode(mode: LibraryViewMode) {
        if (_uiState.value.viewMode == mode) return
        audiobooksPrefs.setLibraryViewMode(_uiState.value.filter, mode)
        _uiState.update { it.copy(viewMode = mode) }
    }

    fun setSortOrder(order: LibrarySortOrder) {
        if (_uiState.value.sortOrder == order) return
        audiobooksPrefs.setLibrarySortOrder(_uiState.value.filter, order)
        _uiState.update { it.copy(sortOrder = order) }
    }

    fun setSecondaryFilter(type: LibrarySecondaryFilterType?, value: String?) {
        audiobooksPrefs.setSecondaryFilter(type, value)
        _uiState.update {
            it.copy(
                secondaryFilterType = type,
                secondaryFilterValue = value?.takeIf { v -> v.isNotBlank() },
            )
        }
    }

    fun startBookSelection(bookId: String) {
        if (_uiState.value.filter !in setOf(null, AudiobooksFilter.Books)) return
        _uiState.update { it.copy(selectedBookIds = setOf(bookId)) }
    }

    fun toggleBookSelection(bookId: String) {
        if (_uiState.value.filter !in setOf(null, AudiobooksFilter.Books)) return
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
        _uiState.update { it.copy(selectedBookIds = emptySet()) }
    }

    fun selectLibrary(libraryId: String) {
        if (_uiState.value.selectedLibraryId == libraryId) return
        viewModelScope.launch {
            try {
                repository.setLibraryId(libraryId)
                _uiState.update {
                    it.copy(
                        selectedLibraryId = libraryId,
                        books = emptyList(),
                        series = emptyList(),
                        collections = emptyList(),
                        authors = emptyList(),
                        collectionBookIds = emptyMap(),
                    )
                }
                refreshInternal()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(errorMessage = appContext.userFacingError(R.string.error_switch_library))
                }
            }
        }
    }

    fun refresh() {
        viewModelScope.launch { refreshInternal() }
    }

    /**
     * Refreshes Audiobookshelf from a caller that needs to await completion, such as Home.
     */
    suspend fun refreshForHome() {
        if (repository.hasConfiguredBackend()) {
            refreshInternal()
        }
    }

    fun refreshSeries() {
        viewModelScope.launch {
            try {
                val series = repository.getSeries()
                _uiState.update { it.copy(series = series, errorMessage = null) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(errorMessage = appContext.userFacingError(R.string.error_load_series))
                }
            }
        }
    }

    suspend fun loadBookTracks(bookId: String): List<Song> = repository.getBookTracks(bookId)

    suspend fun downloadBook(book: AbsBook) {
        val tracks = repository.getBookTracks(book.id)
        offlineLibrary.downloadPlaylist(book.id, tracks)
    }

    suspend fun removeBookDownload(book: AbsBook) {
        val prefix = "abs:${book.id}:"
        val trackIds = offlineLibrary.downloadedSongs()
            .map { it.id }
            .filter { it.startsWith(prefix) }
        offlineLibrary.removePlaylistDownload(book.id, trackIds)
    }

    private suspend fun refreshInternal() {
        refreshMutex.withLock {
            val configured = repository.hasConfiguredBackend()
            if (!configured) {
                _uiState.update {
                    it.copy(
                        backendConfigured = false,
                        isLoading = false,
                        books = emptyList(),
                        series = emptyList(),
                        collections = emptyList(),
                        authors = emptyList(),
                        libraries = emptyList(),
                        selectedLibraryId = null,
                        errorMessage = null,
                    )
                }
                return
            }
            val filter = _uiState.value.filter
            val hadContent = when (filter) {
                null -> _uiState.value.hasLoadedContent
                AudiobooksFilter.Books -> _uiState.value.books.isNotEmpty()
                AudiobooksFilter.Series -> _uiState.value.series.isNotEmpty()
                AudiobooksFilter.Collections -> _uiState.value.collections.isNotEmpty()
                AudiobooksFilter.Authors -> _uiState.value.authors.isNotEmpty()
            }
            _uiState.update {
                it.copy(
                    backendConfigured = true,
                    isLoading = !hadContent,
                    errorMessage = null,
                    selectedLibraryId = repository.currentLibraryId(),
                    downloadedBookIds = offlineLibrary.downloadedAbsBookIds(),
                )
            }
            try {
                val libraries = repository.getLibraries(bookOnly = true)
                val selectedLibraryId = when {
                    libraries.size == 1 -> {
                        val onlyId = libraries.first().id
                        if (repository.currentLibraryId() != onlyId) {
                            repository.setLibraryId(onlyId)
                        }
                        onlyId
                    }
                    else -> repository.currentLibraryId()
                }
                _uiState.update {
                    it.copy(
                        libraries = libraries,
                        selectedLibraryId = selectedLibraryId,
                    )
                }
                when (filter) {
                    null -> {
                        val books = repository.getBooks()
                        val series = repository.getSeries()
                        val collections = repository.getCollections()
                        val authors = repository.getAuthors()
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                books = books,
                                series = series,
                                collections = collections,
                                authors = authors,
                                errorMessage = null,
                            )
                        }
                    }
                    AudiobooksFilter.Books -> {
                        val books = repository.getBooks()
                        // A book completion changes its parent series' aggregate progress too.
                        // Refresh series in the same transaction so a previously displayed series
                        // list cannot retain stale completion state after a book is marked done.
                        val series = repository.getSeries()
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                books = books,
                                series = series,
                                errorMessage = null,
                            )
                        }
                    }
                    AudiobooksFilter.Series -> {
                        val series = repository.getSeries()
                        _uiState.update {
                            it.copy(isLoading = false, series = series, errorMessage = null)
                        }
                    }
                    AudiobooksFilter.Collections -> {
                        val collections = repository.getCollections()
                        _uiState.update {
                            it.copy(isLoading = false, collections = collections, errorMessage = null)
                        }
                    }
                    AudiobooksFilter.Authors -> {
                        val authors = repository.getAuthors()
                        _uiState.update {
                            it.copy(isLoading = false, authors = authors, errorMessage = null)
                        }
                    }
                }
                if (_uiState.value.sourceMode == LibrarySourceMode.Downloaded) {
                    resolveDownloadedCollectionMembership()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: AudiobookshelfException) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = appContext.userFacingError(R.string.error_load_audiobooks),
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = appContext.userFacingError(R.string.error_load_audiobooks),
                    )
                }
            }
        }
    }

    /**
     * Collection list responses do not consistently include their books across ABS versions.
     * Resolve missing memberships before exposing a collection in Downloaded mode; an unresolved
     * collection is intentionally hidden rather than leaking a library-only collection.
     */
    private suspend fun resolveDownloadedCollectionMembership() {
        val state = _uiState.value
        if (state.sourceMode != LibrarySourceMode.Downloaded) return

        val directMembership = state.collections
            .filter { it.bookIds.isNotEmpty() && it.id !in state.collectionBookIds }
            .associate { it.id to it.bookIds }
        if (directMembership.isNotEmpty()) {
            _uiState.update { it.copy(collectionBookIds = it.collectionBookIds + directMembership) }
        }

        val unresolved = _uiState.value.collections.filter {
            it.id !in _uiState.value.collectionBookIds
        }
        if (unresolved.isEmpty()) return

        val resolvedMembership = buildMap {
            for (collection in unresolved) {
                try {
                    put(
                        collection.id,
                        repository.getCollectionBooks(collection.id).mapTo(mutableSetOf()) { it.id },
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Keep the collection hidden until its membership can be resolved.
                }
            }
        }
        if (
            resolvedMembership.isNotEmpty() &&
            _uiState.value.sourceMode == LibrarySourceMode.Downloaded
        ) {
            _uiState.update {
                it.copy(collectionBookIds = it.collectionBookIds + resolvedMembership)
            }
        }
    }
}

class AudiobooksViewModelFactory(
    private val container: AppContainer,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return AudiobooksViewModel(
            container.audiobookshelfRepository,
            container.offlineLibrary,
            container.audiobooksPreferenceStore,
            container.applicationContext,
        ) as T
    }
}

private fun <T> List<T>.filterByQuery(query: String, text: (T) -> String): List<T> {
    val needle = query.trim()
    if (needle.isEmpty()) return this
    return filter { text(it).contains(needle, ignoreCase = true) }
}

private fun defaultShowOnlyNotCompleted(prefs: AudiobooksPreferenceStore): Boolean {
    if (!prefs.isDefaultShowOnlyNotCompleted()) return false
    val filter = prefs.getDefaultAudiobooksFilter()
    return filter == null || filter.supportsNotCompletedFilter
}

private val AudiobooksFilter.supportsNotCompletedFilter: Boolean
    get() = this == AudiobooksFilter.Books || this == AudiobooksFilter.Series

private fun List<AbsBook>.filterBooksNotCompleted(enabled: Boolean): List<AbsBook> {
    if (!enabled) return this
    return filter { book -> !book.isFinished && (book.playProgress ?: 0f) < COMPLETED_PROGRESS }
}

private fun List<AbsSeries>.filterSeriesNotCompleted(enabled: Boolean): List<AbsSeries> {
    if (!enabled) return this
    return filter { series ->
        !series.isFinished && (series.playProgress ?: 0f) < COMPLETED_PROGRESS
    }
}

private const val COMPLETED_PROGRESS = 0.995f

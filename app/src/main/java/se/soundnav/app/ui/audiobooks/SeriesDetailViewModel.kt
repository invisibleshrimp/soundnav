package se.soundnav.app.ui.audiobooks

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import se.soundnav.app.AppContainer
import se.soundnav.app.R
import se.soundnav.app.data.audiobookshelf.AbsBook
import se.soundnav.app.data.audiobookshelf.AudiobookshelfException
import se.soundnav.app.data.audiobookshelf.AudiobookshelfRepository
import se.soundnav.app.data.local.AudiobooksPreferenceStore
import se.soundnav.app.data.local.MissingSeriesBooksStore
import se.soundnav.app.data.metadata.RemoteSeriesBook
import se.soundnav.app.data.metadata.SeriesLookupResult
import se.soundnav.app.data.metadata.SeriesMissingBooksLookup
import se.soundnav.app.data.network.model.Song
import se.soundnav.app.data.offline.OfflineLibrary
import se.soundnav.app.ui.common.userFacingError

enum class SeriesMissingLookupToastKind {
    Success,
    Info,
    Warning,
}

data class SeriesMissingLookupToast(
    val kind: SeriesMissingLookupToastKind,
    val messageRes: Int,
    val formatArgs: List<Any> = emptyList(),
)

data class SeriesDetailUiState(
    val name: String = "",
    val books: List<AbsBook> = emptyList(),
    val listEntries: List<SeriesBookListEntry> = emptyList(),
    val missingBookCount: Int = 0,
    val downloadedBookIds: Set<String> = emptySet(),
    val isLoading: Boolean = true,
    val isLoadingMissingBooks: Boolean = false,
    val availableBooks: List<AbsBook> = emptyList(),
    val showAddBooksDialog: Boolean = false,
    val isLoadingAvailableBooks: Boolean = false,
    val isAddingBooks: Boolean = false,
    val showDeleteConfirmation: Boolean = false,
    val isDeleting: Boolean = false,
    val deleteErrorMessage: String? = null,
    val errorMessage: String? = null,
)

class SeriesDetailViewModel(
    private val repository: AudiobookshelfRepository,
    private val offlineLibrary: OfflineLibrary,
    private val audiobooksPrefs: AudiobooksPreferenceStore,
    private val seriesLookup: SeriesMissingBooksLookup,
    private val missingSeriesBooksStore: MissingSeriesBooksStore,
    private val appContext: Context,
    private val seriesId: String,
    initialName: String,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SeriesDetailUiState(
            name = initialName,
            downloadedBookIds = offlineLibrary.downloadedAbsBookIds(),
        ),
    )
    val uiState: StateFlow<SeriesDetailUiState> = _uiState.asStateFlow()

    private val _missingLookupToasts = Channel<SeriesMissingLookupToast>(Channel.BUFFERED)
    val missingLookupToasts = _missingLookupToasts.receiveAsFlow()

    private var missingBooksJob: Job? = null
    private var missingLookupGeneration = 0

    init {
        viewModelScope.launch {
            offlineLibrary.state.collect {
                _uiState.update {
                    it.copy(downloadedBookIds = offlineLibrary.downloadedAbsBookIds())
                }
            }
        }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = it.books.isEmpty(), errorMessage = null) }
            try {
                val books = repository.getSeriesBooks(seriesId)
                val seriesName = _uiState.value.name.ifBlank {
                    books.firstOrNull()?.seriesNames?.firstOrNull().orEmpty()
                }.ifBlank { books.firstOrNull()?.title.orEmpty() }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        books = books,
                        listEntries = books.map { book -> SeriesBookListEntry.Owned(book) },
                        missingBookCount = 0,
                        name = seriesName.ifBlank { it.name },
                        errorMessage = null,
                    )
                }
                loadMissingBooksIfEnabled(books, seriesName.ifBlank { _uiState.value.name })
            } catch (e: CancellationException) {
                throw e
            } catch (e: AudiobookshelfException) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = appContext.userFacingError(R.string.error_load_series),
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = appContext.userFacingError(R.string.error_load_series),
                    )
                }
            }
        }
    }

    fun searchMissingBooksForSeries(seriesNameQuery: String) {
        val books = _uiState.value.books
        val query = seriesNameQuery.trim()
        if (!audiobooksPrefs.showMissingSeriesBooks() || books.isEmpty() || query.isBlank()) return
        refreshMissingBooksFromNetwork(
            books = books,
            seriesName = query,
            reportResult = true,
            bypassLookupCache = true,
        )
    }

    private fun loadMissingBooksIfEnabled(books: List<AbsBook>, seriesName: String) {
        missingBooksJob?.cancel()
        if (!audiobooksPrefs.showMissingSeriesBooks() || books.isEmpty() || seriesName.isBlank()) {
            _uiState.update {
                it.copy(
                    isLoadingMissingBooks = false,
                    listEntries = books.map { book -> SeriesBookListEntry.Owned(book) },
                    missingBookCount = 0,
                )
            }
            return
        }
        val cached = missingSeriesBooksStore.get(seriesId)
        if (cached != null) {
            applyRemoteBooks(
                books = books,
                seriesName = cached.seriesNameQuery.ifBlank { seriesName },
                remoteBooks = cached.books,
            )
            return
        }
        // First open for this series: look up once and persist for later visits.
        refreshMissingBooksFromNetwork(
            books = books,
            seriesName = seriesName,
            reportResult = false,
            bypassLookupCache = false,
        )
    }

    private fun refreshMissingBooksFromNetwork(
        books: List<AbsBook>,
        seriesName: String,
        reportResult: Boolean,
        bypassLookupCache: Boolean,
    ) {
        missingBooksJob?.cancel()
        val generation = ++missingLookupGeneration
        val ownedIds = books.map { it.id }.toSet()
        val authorHint = books
            .mapNotNull { it.author?.trim()?.takeIf(String::isNotBlank) }
            .groupingBy { it }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key
        missingBooksJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMissingBooks = true) }
            try {
                val lookup = seriesLookup.findSeriesBooks(
                    seriesName = seriesName,
                    authorHint = authorHint,
                    enabledSources = audiobooksPrefs.enabledMissingSeriesSources(),
                    bypassCache = bypassLookupCache,
                )
                if (generation != missingLookupGeneration) return@launch
                val remoteBooks = when (lookup) {
                    is SeriesLookupResult.Found -> lookup.books
                    else -> emptyList()
                }
                // Persist Found/Empty so reopen stays offline until a manual rescan.
                if (lookup is SeriesLookupResult.Found || lookup is SeriesLookupResult.Empty) {
                    missingSeriesBooksStore.save(
                        seriesId = seriesId,
                        seriesNameQuery = seriesName,
                        books = remoteBooks,
                    )
                }
                val currentBooks = _uiState.value.books
                val booksForMerge = if (currentBooks.map { it.id }.toSet() == ownedIds) {
                    currentBooks
                } else {
                    books
                }
                val missingCount = applyRemoteBooks(booksForMerge, seriesName, remoteBooks)
                if (reportResult) {
                    _missingLookupToasts.send(toastForLookup(lookup, seriesName, missingCount))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (error: Exception) {
                android.util.Log.w("SeriesDetailVM", "Missing-series lookup failed", error)
                if (generation != missingLookupGeneration) return@launch
                _uiState.update { it.copy(isLoadingMissingBooks = false) }
                if (reportResult) {
                    _missingLookupToasts.send(
                        SeriesMissingLookupToast(
                            kind = SeriesMissingLookupToastKind.Warning,
                            messageRes = R.string.series_search_missing_books_toast_network,
                        ),
                    )
                }
            }
        }
    }

    private fun applyRemoteBooks(
        books: List<AbsBook>,
        seriesName: String,
        remoteBooks: List<RemoteSeriesBook>,
    ): Int {
        val entries = mergeOwnedAndMissingSeriesBooks(books, remoteBooks, seriesName)
        val missingCount = entries.count { it is SeriesBookListEntry.Missing }
        _uiState.update {
            it.copy(
                isLoadingMissingBooks = false,
                listEntries = entries,
                missingBookCount = missingCount,
            )
        }
        return missingCount
    }

    private fun toastForLookup(
        lookup: SeriesLookupResult,
        seriesName: String,
        missingCount: Int,
    ): SeriesMissingLookupToast = when (lookup) {
        is SeriesLookupResult.Found -> {
            if (missingCount > 0) {
                SeriesMissingLookupToast(
                    kind = SeriesMissingLookupToastKind.Success,
                    messageRes = R.string.series_search_missing_books_toast_found,
                    formatArgs = listOf(missingCount, seriesName),
                )
            } else {
                SeriesMissingLookupToast(
                    kind = SeriesMissingLookupToastKind.Info,
                    messageRes = R.string.series_search_missing_books_toast_none_missing,
                    formatArgs = listOf(seriesName),
                )
            }
        }
        SeriesLookupResult.Empty -> SeriesMissingLookupToast(
            kind = SeriesMissingLookupToastKind.Warning,
            messageRes = R.string.series_search_missing_books_toast_empty,
            formatArgs = listOf(seriesName),
        )
        SeriesLookupResult.NetworkUnavailable -> SeriesMissingLookupToast(
            kind = SeriesMissingLookupToastKind.Warning,
            messageRes = R.string.series_search_missing_books_toast_network,
        )
        is SeriesLookupResult.ProviderError -> SeriesMissingLookupToast(
            kind = SeriesMissingLookupToastKind.Warning,
            messageRes = R.string.series_search_missing_books_toast_provider,
            formatArgs = listOf(lookup.detail?.takeIf { it.isNotBlank() } ?: "unavailable"),
        )
    }

    fun openAddBooksDialog() {
        _uiState.update {
            it.copy(
                showAddBooksDialog = true,
                isLoadingAvailableBooks = true,
                errorMessage = null,
            )
        }
        viewModelScope.launch {
            try {
                val books = repository.getBooks()
                val seriesBookIds = _uiState.value.books.mapTo(mutableSetOf()) { it.id }
                _uiState.update {
                    it.copy(
                        availableBooks = books.filterNot { book ->
                            seriesId in book.seriesIds || book.id in seriesBookIds
                        },
                        isLoadingAvailableBooks = false,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingAvailableBooks = false,
                        errorMessage = appContext.userFacingError(R.string.error_load_books),
                    )
                }
            }
        }
    }

    fun dismissAddBooksDialog() {
        if (_uiState.value.isAddingBooks) return
        _uiState.update { it.copy(showAddBooksDialog = false) }
    }

    fun addBooksToSeries(bookIds: List<String>) {
        val state = _uiState.value
        if (state.isAddingBooks) return
        val nextSequence = (state.books.mapNotNull { it.sequence?.toDoubleOrNull() }.maxOrNull()
            ?.toInt() ?: 0) + 1
        _uiState.update { it.copy(isAddingBooks = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                repository.addBooksToSeries(state.name, bookIds, nextSequence)
                _uiState.update { it.copy(showAddBooksDialog = false, isAddingBooks = false) }
                refresh()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isAddingBooks = false,
                        errorMessage = appContext.userFacingError(R.string.error_add_books_to_series),
                    )
                }
            }
        }
    }

    fun showDeleteConfirmation() {
        _uiState.update { it.copy(showDeleteConfirmation = true, deleteErrorMessage = null) }
    }

    fun dismissDeleteConfirmation() {
        if (_uiState.value.isDeleting) return
        _uiState.update { it.copy(showDeleteConfirmation = false) }
    }

    fun deleteSeries(onDeleted: () -> Unit) {
        val state = _uiState.value
        if (state.isDeleting) return
        _uiState.update { it.copy(isDeleting = true, deleteErrorMessage = null) }
        viewModelScope.launch {
            try {
                repository.removeSeries(seriesId, state.name)
                _uiState.update {
                    it.copy(
                        showDeleteConfirmation = false,
                        isDeleting = false,
                    )
                }
                onDeleted()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isDeleting = false,
                        deleteErrorMessage = appContext.userFacingError(R.string.error_delete_series),
                    )
                }
            }
        }
    }

    fun consumeDeleteError() {
        _uiState.update { it.copy(deleteErrorMessage = null) }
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
}

class SeriesDetailViewModelFactory(
    private val container: AppContainer,
    private val seriesId: String,
    private val initialName: String,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return SeriesDetailViewModel(
            container.audiobookshelfRepository,
            container.offlineLibrary,
            container.audiobooksPreferenceStore,
            container.seriesMissingBooksLookup,
            container.missingSeriesBooksStore,
            container.applicationContext,
            seriesId,
            initialName,
        ) as T
    }
}

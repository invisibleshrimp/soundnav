package se.soundnav.app.ui.audiobooks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import androidx.lifecycle.viewModelScope
import android.content.Context
import kotlinx.coroutines.withContext
import se.soundnav.app.AppContainer
import se.soundnav.app.R
import se.soundnav.app.data.audiobookshelf.AbsBook
import se.soundnav.app.data.audiobookshelf.AbsSeries
import se.soundnav.app.data.audiobookshelf.AudiobookshelfRepository
import se.soundnav.app.data.offline.OfflineLibrary
import se.soundnav.app.notifications.FollowedAuthorReleaseWorker
import se.soundnav.app.ui.common.CollapsingCollectionHeroScaffold
import se.soundnav.app.ui.common.CoverArtKind
import se.soundnav.app.ui.common.ErrorStateContent
import se.soundnav.app.ui.common.HeroGlassIconButton
import se.soundnav.app.ui.common.OverflowTarget
import se.soundnav.app.ui.common.ReportScrollToTop
import se.soundnav.app.ui.common.SoundnavListRowDensity
import se.soundnav.app.ui.common.SoundnavMediaListRow
import se.soundnav.app.ui.common.isAudiobookTrackForBook
import se.soundnav.app.ui.common.userFacingError
import se.soundnav.app.ui.create.AddBooksToCollectionDialog
import se.soundnav.app.ui.player.LocalMiniPlayerOverlap
import se.soundnav.app.ui.theme.PitchBlack
import se.soundnav.app.ui.theme.SoundnavIconSize
import se.soundnav.app.ui.theme.SoundnavPurpleLight

data class AudiobookBooksDetailUiState(
    val name: String,
    val books: List<AbsBook> = emptyList(),
    val downloadedBookIds: Set<String> = emptySet(),
    val availableBooks: List<AbsBook> = emptyList(),
    val isLoading: Boolean = true,
    val isLoadingAvailableBooks: Boolean = false,
    val isAddingBooks: Boolean = false,
    val showAddBooksDialog: Boolean = false,
    val errorMessage: String? = null,
)

class CollectionDetailViewModel(
    private val repository: AudiobookshelfRepository,
    private val offlineLibrary: OfflineLibrary,
    private val appContext: Context,
    private val collectionId: String,
    initialName: String,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AudiobookBooksDetailUiState(name = initialName))
    val uiState: StateFlow<AudiobookBooksDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            offlineLibrary.state.collect {
                _uiState.update { it.copy(downloadedBookIds = offlineLibrary.downloadedAbsBookIds()) }
            }
        }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = it.books.isEmpty(), errorMessage = null) }
            try {
                _uiState.update {
                    it.copy(
                        books = repository.getCollectionBooks(collectionId),
                        isLoading = false,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = appContext.userFacingError(R.string.error_load),
                    )
                }
            }
        }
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
                val memberIds = _uiState.value.books.mapTo(mutableSetOf()) { it.id }
                _uiState.update {
                    it.copy(
                        availableBooks = books.filterNot { book -> book.id in memberIds },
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

    fun addBooksToCollection(bookIds: List<String>) {
        if (_uiState.value.isAddingBooks) return
        _uiState.update { it.copy(isAddingBooks = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                repository.addBooksToCollection(collectionId, bookIds)
                _uiState.update { it.copy(showAddBooksDialog = false, isAddingBooks = false) }
                refresh()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isAddingBooks = false,
                        errorMessage = appContext.userFacingError(R.string.error_add_books_to_collection),
                    )
                }
            }
        }
    }

    fun removeBookFromCollection(bookId: String, onRemoved: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                repository.removeBooksFromCollection(collectionId, listOf(bookId))
                refresh()
                onRemoved()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(errorMessage = appContext.userFacingError(R.string.error_remove_book_from_collection))
                }
            }
        }
    }
}

class CollectionDetailViewModelFactory(
    private val container: AppContainer,
    private val collectionId: String,
    private val initialName: String,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        CollectionDetailViewModel(
            container.audiobookshelfRepository,
            container.offlineLibrary,
            container.applicationContext,
            collectionId,
            initialName,
        ) as T
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudiobookCollectionDetailScreen(
    container: AppContainer,
    collectionId: String,
    initialName: String,
    membershipEpoch: Int = 0,
    onBack: () -> Unit,
    onPlayBook: (AbsBook) -> Unit,
    onBookSelected: (AbsBook) -> Unit,
    onOverflow: (OverflowTarget) -> Unit,
    currentTrackId: String? = null,
    isPlaying: Boolean = false,
    viewModel: CollectionDetailViewModel = viewModel(
        factory = CollectionDetailViewModelFactory(container, collectionId, initialName),
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val offlineState by container.offlineLibrary.state.collectAsStateWithLifecycle()
    val miniPlayerOverlap = LocalMiniPlayerOverlap.current
    val listState = rememberLazyListState()
    var menuExpanded by remember { mutableStateOf(false) }
    ReportScrollToTop(listState = listState)
    LaunchedEffect(membershipEpoch) {
        if (membershipEpoch > 0) viewModel.refresh()
    }
    Scaffold(
        containerColor = PitchBlack,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        uiState.name.ifBlank { stringResource(R.string.audiobooks_filter_collections) },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.settings_back))
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = stringResource(R.string.collection_menu),
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.collection_add_books)) },
                                onClick = {
                                    menuExpanded = false
                                    viewModel.openAddBooksDialog()
                                },
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PitchBlack),
                expandedHeight = 48.dp,
            )
        },
    ) { padding ->
        when {
            uiState.isLoading && uiState.books.isEmpty() -> DetailLoading(padding)
            uiState.errorMessage != null && uiState.books.isEmpty() && !uiState.showAddBooksDialog -> DetailError(
                padding,
                uiState.errorMessage.orEmpty(),
                viewModel::refresh,
            )
            else -> LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 16.dp + miniPlayerOverlap),
            ) {
                if (uiState.books.isNotEmpty()) {
                    item {
                        Button(
                            onClick = { onPlayBook(uiState.books.first()) },
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.size(8.dp))
                            Text(stringResource(R.string.common_play))
                        }
                    }
                } else {
                    item { DetailEmpty(R.string.audiobooks_empty_collection_books) }
                }
                itemsIndexed(uiState.books, key = { _, book -> book.id }) { index, book ->
                    AbsBookListRow(
                        book,
                        book.id in uiState.downloadedBookIds,
                        offlineState.playlistProgress[book.id],
                        isAudiobookTrackForBook(currentTrackId, book.id),
                        isPlaying,
                        onClick = { onBookSelected(book) },
                        onOverflow = {
                            onOverflow(
                                OverflowTarget.AbsBookItem(
                                    book = book,
                                    collectionId = collectionId,
                                    collectionName = uiState.name,
                                ),
                            )
                        },
                    )
                    if (index < uiState.books.lastIndex) DetailDivider()
                }
            }
        }
    }

    if (uiState.showAddBooksDialog) {
        AddBooksToCollectionDialog(
            books = uiState.availableBooks,
            isLoading = uiState.isLoadingAvailableBooks,
            isSaving = uiState.isAddingBooks,
            errorMessage = uiState.errorMessage,
            onDismiss = viewModel::dismissAddBooksDialog,
            onAdd = viewModel::addBooksToCollection,
        )
    }
}

data class AuthorDetailUiState(
    val name: String,
    val coverImageUrl: String? = null,
    val books: List<AbsBook> = emptyList(),
    val series: List<AbsSeries> = emptyList(),
    val downloadedBookIds: Set<String> = emptySet(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)

class AuthorDetailViewModel(
    private val repository: AudiobookshelfRepository,
    private val offlineLibrary: OfflineLibrary,
    private val appContext: Context,
    private val authorId: String,
    initialName: String,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AuthorDetailUiState(name = initialName))
    val uiState: StateFlow<AuthorDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            offlineLibrary.state.collect {
                _uiState.update { it.copy(downloadedBookIds = offlineLibrary.downloadedAbsBookIds()) }
            }
        }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = it.books.isEmpty() && it.series.isEmpty(), errorMessage = null) }
            try {
                val content = repository.getAuthorContent(authorId, _uiState.value.name)
                val coverImageUrl = repository.resolveAuthorImageUrl(authorId)
                _uiState.update {
                    it.copy(
                        books = content.books,
                        series = content.series,
                        coverImageUrl = coverImageUrl,
                        isLoading = false,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = appContext.userFacingError(R.string.error_load),
                    )
                }
            }
        }
    }
}

class AuthorDetailViewModelFactory(
    private val container: AppContainer,
    private val authorId: String,
    private val initialName: String,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        AuthorDetailViewModel(
            container.audiobookshelfRepository,
            container.offlineLibrary,
            container.applicationContext,
            authorId,
            initialName,
        ) as T
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudiobookAuthorDetailScreen(
    container: AppContainer,
    authorId: String,
    initialName: String,
    onBack: () -> Unit,
    onPlayBook: (AbsBook) -> Unit,
    onBookSelected: (AbsBook) -> Unit,
    onSeriesSelected: (AbsSeries) -> Unit,
    onOverflow: (OverflowTarget) -> Unit,
    currentTrackId: String? = null,
    isPlaying: Boolean = false,
    viewModel: AuthorDetailViewModel = viewModel(
        key = authorId,
        factory = AuthorDetailViewModelFactory(container, authorId, initialName),
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val offlineState by container.offlineLibrary.state.collectAsStateWithLifecycle()
    val miniPlayerOverlap = LocalMiniPlayerOverlap.current
    val scope = rememberCoroutineScope()
    var isFollowing by remember(authorId) {
        mutableStateOf(container.followedAuthorsStore.isFollowed(authorId))
    }
    Scaffold(
        containerColor = PitchBlack,
    ) { padding ->
        when {
            uiState.isLoading && uiState.books.isEmpty() && uiState.series.isEmpty() -> DetailLoading(padding)
            uiState.errorMessage != null && uiState.books.isEmpty() && uiState.series.isEmpty() -> DetailError(
                padding,
                uiState.errorMessage.orEmpty(),
                viewModel::refresh,
            )
            else -> {
                val displayName = uiState.name.ifBlank {
                    stringResource(R.string.audiobooks_filter_authors)
                }
                CollapsingCollectionHeroScaffold(
                title = displayName,
                coverImageUrl = uiState.coverImageUrl,
                subtitle = if (uiState.books.isNotEmpty()) {
                    stringResource(R.string.audiobooks_books_count, uiState.books.size)
                } else {
                    null
                },
                showPlay = uiState.books.isNotEmpty(),
                showShuffle = uiState.books.isNotEmpty(),
                coverKind = CoverArtKind.Book,
                onBack = onBack,
                onPlay = { onPlayBook(uiState.books.first()) },
                onShuffle = { onPlayBook(uiState.books.shuffled().first()) },
                topActions = {
                    HeroGlassIconButton(
                        onClick = {
                            scope.launch {
                                if (isFollowing) {
                                    container.followedAuthorsStore.unfollow(authorId)
                                    isFollowing = false
                                } else {
                                    val olMatch = withContext(Dispatchers.IO) {
                                        runCatching {
                                            container.openLibraryAuthorClient.findAuthor(displayName)
                                        }.getOrNull()
                                    }
                                    container.followedAuthorsStore.follow(
                                        authorId = authorId,
                                        name = displayName,
                                        openLibraryKey = olMatch?.openLibraryKey,
                                    )
                                    val seedIds = withContext(Dispatchers.IO) {
                                        val key = olMatch?.openLibraryKey
                                            ?: return@withContext emptySet()
                                        runCatching {
                                            container.openLibraryAuthorClient
                                                .recentWorks(key)
                                                .map { it.id }
                                                .toSet()
                                        }.getOrDefault(emptySet())
                                    }
                                    container.followedAuthorsStore.setKnownWorkIds(authorId, seedIds)
                                    isFollowing = true
                                }
                                FollowedAuthorReleaseWorker.rescheduleIfNeeded(
                                    container.applicationContext,
                                )
                            }
                        },
                        contentDescription = stringResource(
                            if (isFollowing) R.string.author_unfollow else R.string.author_follow,
                        ),
                    ) {
                        Icon(
                            imageVector = if (isFollowing) {
                                Icons.Default.PersonRemove
                            } else {
                                Icons.Default.PersonAdd
                            },
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(SoundnavIconSize.Md),
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = padding.calculateBottomPadding()),
            ) {
                if (uiState.books.isEmpty() && uiState.series.isEmpty()) {
                    item {
                        DetailEmpty(
                            textRes = R.string.audiobooks_empty_author_content,
                            horizontalPadding = 16.dp,
                        )
                    }
                }
                if (uiState.books.isNotEmpty()) {
                    item { DetailSectionTitle(R.string.audiobooks_author_books) }
                    itemsIndexed(uiState.books, key = { _, book -> book.id }) { index, book ->
                        AbsBookListRow(
                            book,
                            book.id in uiState.downloadedBookIds,
                            offlineState.playlistProgress[book.id],
                            isAudiobookTrackForBook(currentTrackId, book.id),
                            isPlaying,
                            onClick = { onBookSelected(book) },
                            onOverflow = { onOverflow(OverflowTarget.AbsBookItem(book)) },
                            density = SoundnavListRowDensity.Compact,
                        )
                        if (index < uiState.books.lastIndex) DetailDivider()
                    }
                }
                if (uiState.series.isNotEmpty()) {
                    item { DetailSectionTitle(R.string.audiobooks_author_series) }
                    itemsIndexed(uiState.series, key = { _, series -> series.id }) { index, series ->
                        SoundnavMediaListRow(
                            title = series.name,
                            subtitle = if (series.bookCount > 0) {
                                stringResource(R.string.audiobooks_books_count, series.bookCount)
                            } else {
                                null
                            },
                            coverUrl = series.coverUrl,
                            coverPlaceholder = Icons.Default.Headset,
                            density = SoundnavListRowDensity.Compact,
                            onClick = { onSeriesSelected(series) },
                        )
                        if (index < uiState.series.lastIndex) DetailDivider()
                    }
                }
                item { Spacer(modifier = Modifier.height(24.dp + miniPlayerOverlap)) }
            }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailTopBar(name: String, fallback: Int, onBack: () -> Unit) {
    TopAppBar(
        title = { Text(name.ifBlank { stringResource(fallback) }, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.settings_back))
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = PitchBlack),
        expandedHeight = 48.dp,
    )
}

@Composable
private fun DetailLoading(padding: PaddingValues) {
    Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = SoundnavPurpleLight)
    }
}

@Composable
private fun DetailError(padding: PaddingValues, message: String, onRetry: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentAlignment = Alignment.Center,
    ) {
        ErrorStateContent(message = message, onRetry = onRetry)
    }
}

@Composable
private fun DetailSectionTitle(textRes: Int) {
    Text(
        stringResource(textRes),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
    )
}

@Composable
private fun DetailEmpty(textRes: Int, horizontalPadding: androidx.compose.ui.unit.Dp = 0.dp) {
    Text(
        stringResource(textRes),
        modifier = Modifier.fillMaxWidth().padding(horizontal = horizontalPadding, vertical = 24.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun DetailDivider() {
    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
}

package se.soundnav.app.ui.audiobooks

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import se.soundnav.app.AppContainer
import se.soundnav.app.R
import se.soundnav.app.data.audiobookshelf.AbsAuthor
import se.soundnav.app.data.audiobookshelf.AbsBook
import se.soundnav.app.data.audiobookshelf.AbsCollection
import se.soundnav.app.data.audiobookshelf.AbsLibrary
import se.soundnav.app.data.audiobookshelf.AbsSeries
import se.soundnav.app.data.local.LibrarySecondaryFilterType
import se.soundnav.app.data.local.LibrarySortOrder
import se.soundnav.app.data.local.LibraryViewMode
import se.soundnav.app.ui.common.BottomMenuSheet
import se.soundnav.app.ui.common.BottomMenuSheetContentHorizontalPadding
import se.soundnav.app.ui.common.BottomMenuSheetContentVerticalPadding
import se.soundnav.app.ui.common.ErrorStateContent
import se.soundnav.app.ui.common.FilterClearPill
import se.soundnav.app.ui.common.FilterSelectionPill
import se.soundnav.app.ui.common.FilterSelectionPillSurface
import se.soundnav.app.ui.common.ItemActionRow
import se.soundnav.app.ui.common.filterPillSelectedContentColor
import se.soundnav.app.ui.common.AlphabetScrollbar
import se.soundnav.app.ui.common.LibraryBannerRow
import se.soundnav.app.ui.common.LibraryCoverGrid
import se.soundnav.app.ui.common.CoverArtKind
import se.soundnav.app.ui.common.LibraryCoverItem
import se.soundnav.app.ui.common.LibrarySkeletonListPlaceholder
import se.soundnav.app.ui.common.LibraryToolbarRow
import se.soundnav.app.ui.common.LocalSoundnavHaptics
import se.soundnav.app.ui.common.audiobooksSecondaryFiltersForFilter
import se.soundnav.app.ui.common.audiobooksSortOrdersForFilter
import se.soundnav.app.ui.common.buildScrollSections
import se.soundnav.app.ui.common.filterBooksBySecondary
import se.soundnav.app.ui.common.secondaryFilterValuesForBooks
import se.soundnav.app.ui.common.sortAbsAuthors
import se.soundnav.app.ui.common.sortBooks
import se.soundnav.app.ui.common.sortCollections
import se.soundnav.app.ui.common.sortSeries
import se.soundnav.app.ui.common.SoundnavListRowDivider
import se.soundnav.app.ui.common.SoundnavMediaListRow
import se.soundnav.app.ui.common.SoundnavSearchField
import se.soundnav.app.ui.common.soundnavSearchFieldHeight
import se.soundnav.app.ui.common.PullSearchHintOverlay
import se.soundnav.app.ui.common.ReportActiveScrollToTop
import se.soundnav.app.ui.common.rememberDismissKeyboard
import se.soundnav.app.ui.common.OverflowTarget
import se.soundnav.app.ui.common.isAudiobookTrackForBook
import se.soundnav.app.ui.library.LibrarySourceMode
import se.soundnav.app.ui.player.LocalMiniPlayerOverlap
import se.soundnav.app.ui.theme.DarkGray
import se.soundnav.app.ui.theme.SoundnavPurple
import se.soundnav.app.ui.theme.SoundnavPurpleLight
import java.text.Collator
import java.util.Locale

private sealed interface AudiobooksListItem {
    val key: String
    val sortName: String
}

private data class BookListItem(val book: AbsBook) : AudiobooksListItem {
    override val key = "book:${book.id}"
    override val sortName = book.title
}

private data class SeriesListItem(val series: AbsSeries) : AudiobooksListItem {
    override val key = "series:${series.id}"
    override val sortName = series.name
}

private data class CollectionListItem(val collection: AbsCollection) : AudiobooksListItem {
    override val key = "collection:${collection.id}"
    override val sortName = collection.name
}

private data class AuthorListItem(val author: AbsAuthor) : AudiobooksListItem {
    override val key = "author:${author.id}"
    override val sortName = author.name
}

@Composable
fun AudiobooksScreen(
    container: AppContainer,
    onOpenSettings: () -> Unit,
    onBookSelected: (AbsBook) -> Unit = {},
    onSeriesSelected: (AbsSeries) -> Unit = {},
    onCollectionSelected: (AbsCollection) -> Unit = {},
    onAuthorSelected: (AbsAuthor) -> Unit = {},
    onOverflow: (OverflowTarget) -> Unit = {},
    currentTrackId: String? = null,
    isPlaying: Boolean = false,
    viewModel: AudiobooksViewModel = viewModel(factory = AudiobooksViewModelFactory(container)),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val offlineState by container.offlineLibrary.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val dismissKeyboard = rememberDismissKeyboard()
    val searchFocusRequester = remember { FocusRequester() }
    var searchReveal by remember { mutableFloatStateOf(0f) }
    var searchFocused by remember { mutableStateOf(false) }
    var searchRevealArmed by remember { mutableStateOf(false) }
    val searchPinned = uiState.searchQuery.isNotBlank() || searchFocused
    val searchBarHeightPx = with(density) { soundnavSearchFieldHeight().toPx() }
    val contentAtTop by remember(uiState.viewMode, listState, gridState) {
        derivedStateOf {
            when (uiState.viewMode) {
                LibraryViewMode.COVERS -> !gridState.canScrollBackward
                else -> !listState.canScrollBackward
            }
        }
    }
    val contentScrollInProgress by remember(uiState.viewMode, listState, gridState) {
        derivedStateOf {
            when (uiState.viewMode) {
                LibraryViewMode.COVERS -> gridState.isScrollInProgress
                else -> listState.isScrollInProgress
            }
        }
    }

    ReportActiveScrollToTop(
        useGrid = uiState.viewMode == LibraryViewMode.COVERS,
        listState = listState,
        gridState = gridState,
    )

    BackHandler(enabled = uiState.isSelectionMode) {
        viewModel.clearSelection()
    }

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    LaunchedEffect(searchPinned) {
        if (searchPinned) searchReveal = 1f
    }

    LaunchedEffect(contentAtTop, contentScrollInProgress) {
        when {
            !contentAtTop -> searchRevealArmed = false
            !contentScrollInProgress -> searchRevealArmed = true
        }
    }

    val appPrefs = container.appPreferenceStore
    var showPullSearchHint by remember {
        mutableStateOf(!appPrefs.isAudiobooksPullSearchHintShown())
    }
    fun dismissPullSearchHint() {
        if (showPullSearchHint) {
            showPullSearchHint = false
            appPrefs.setAudiobooksPullSearchHintShown(true)
        }
    }
    var showLibraryPicker by remember { mutableStateOf(false) }
    LaunchedEffect(searchReveal, searchPinned) {
        if (searchReveal >= 0.5f || searchPinned) {
            dismissPullSearchHint()
        }
    }
    val pullSearchHintVisible = showPullSearchHint &&
        !searchPinned &&
        searchReveal < 0.05f &&
        contentAtTop

    val nestedScrollConnection = remember(searchPinned, searchBarHeightPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (searchPinned) return Offset.Zero
                val delta = available.y
                // Collapse the search bar before scrolling content down.
                if (delta < 0f && searchReveal > 0f) {
                    val old = searchReveal
                    val next = (old + delta / searchBarHeightPx).coerceIn(0f, 1f)
                    searchReveal = next
                    if (next == 0f) focusManager.clearFocus()
                    return Offset(0f, (next - old) * searchBarHeightPx)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (searchPinned) return Offset.Zero
                val delta = available.y
                // Reveal only after the list has settled at the top and the user pulls again.
                if (delta > 0f && searchReveal < 1f && searchRevealArmed) {
                    val old = searchReveal
                    val next = (old + delta / searchBarHeightPx).coerceIn(0f, 1f)
                    searchReveal = next
                    return Offset(0f, (next - old) * searchBarHeightPx)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (searchPinned) return Velocity.Zero
                searchReveal = if (searchReveal >= 0.5f) 1f else 0f
                if (searchReveal == 0f) focusManager.clearFocus()
                return Velocity.Zero
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection),
    ) {
        PullSearchBar(
            query = uiState.searchQuery,
            reveal = searchReveal,
            activeFilter = uiState.filter,
            focusRequester = searchFocusRequester,
            onQueryChange = viewModel::updateSearchQuery,
            onClear = {
                viewModel.clearSearchQuery()
                if (!searchFocused) searchReveal = 0f
            },
            onFocusChanged = { focused ->
                searchFocused = focused
                if (focused) searchReveal = 1f
            },
        )

        FilterPills(
            libraries = if (uiState.libraries.size > 1 && !uiState.hideLibraryPills) {
                uiState.libraries
            } else {
                emptyList()
            },
            selectedLibraryId = uiState.selectedLibraryId,
            onLibraryPickerClick = if (uiState.libraries.size > 1 && !uiState.hideLibraryPills) {
                { showLibraryPicker = true }
            } else {
                null
            },
            selected = uiState.filter,
            showOnlyNotCompleted = uiState.showOnlyNotCompleted,
            onSelect = viewModel::selectFilter,
            onClear = viewModel::clearFilter,
            onShowOnlyNotCompleted = viewModel::showOnlyNotCompleted,
            onClearNotCompleted = viewModel::clearNotCompletedFilter,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )

        if (showLibraryPicker) {
            AudiobookLibraryPickerSheet(
                libraries = uiState.libraries,
                selectedLibraryId = uiState.selectedLibraryId,
                onDismiss = { showLibraryPicker = false },
                onSelect = { libraryId ->
                    showLibraryPicker = false
                    viewModel.selectLibrary(libraryId)
                },
            )
        }

        LibraryToolbarRow(
            viewMode = uiState.viewMode,
            sortOrder = uiState.sortOrder,
            availableSortOrders = audiobooksSortOrdersForFilter(uiState.filter),
            secondaryFilterType = uiState.secondaryFilterType,
            secondaryFilterValue = uiState.secondaryFilterValue,
            availableSecondaryFilters = audiobooksSecondaryFiltersForFilter(uiState.filter),
            secondaryFilterValuesFor = { type ->
                secondaryFilterValuesForBooks(uiState.displayedBooks, type)
            },
            onViewModeChange = viewModel::setViewMode,
            onSortOrderChange = viewModel::setSortOrder,
            onSecondaryFilterChange = viewModel::setSecondaryFilter,
            modifier = Modifier.fillMaxWidth(),
        )

        Box(modifier = Modifier.fillMaxSize()) {
            when {
                !uiState.backendConfigured -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(R.string.audiobooks_setup_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.audiobooks_setup_hint),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.audiobooks_open_settings),
                            color = SoundnavPurpleLight,
                            modifier = Modifier.clickable(onClick = onOpenSettings),
                        )
                    }
                }
                uiState.isLoading && !uiState.hasLoadedContent -> {
                    LibrarySkeletonListPlaceholder(modifier = Modifier.align(Alignment.Center))
                }
                uiState.errorMessage != null && !uiState.hasLoadedContent -> {
                    ErrorStateContent(
                        message = uiState.errorMessage.orEmpty(),
                        onRetry = viewModel::refresh,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                else -> {
                    val miniPlayerOverlap = LocalMiniPlayerOverlap.current
                    val alphabeticalCollator = remember {
                        Collator.getInstance(Locale.getDefault()).apply {
                            strength = Collator.PRIMARY
                        }
                    }
                    val books = filterBooksBySecondary(
                        uiState.displayedBooks,
                        uiState.secondaryFilterType,
                        uiState.secondaryFilterValue,
                    ).let { sortBooks(it, uiState.sortOrder, alphabeticalCollator) }
                    val series = sortSeries(uiState.displayedSeries, uiState.sortOrder, alphabeticalCollator)
                    val collections = sortCollections(
                        uiState.displayedCollections,
                        uiState.sortOrder,
                        alphabeticalCollator,
                    )
                    val authors = sortAbsAuthors(uiState.displayedAuthors, uiState.sortOrder, alphabeticalCollator)
                    val allItems = remember(
                        books,
                        series,
                        collections,
                        authors,
                        uiState.sortOrder,
                        uiState.secondaryFilterType,
                    ) {
                        val mixed = if (uiState.secondaryFilterType != null) {
                            books.map(::BookListItem)
                        } else {
                            books.map(::BookListItem) +
                                series.map(::SeriesListItem) +
                                collections.map(::CollectionListItem) +
                                authors.map(::AuthorListItem)
                        }
                        when (uiState.sortOrder) {
                            LibrarySortOrder.NAME ->
                                mixed.sortedWith(compareBy(alphabeticalCollator) { it.sortName })
                            LibrarySortOrder.ADDED ->
                                mixed.sortedWith(
                                    compareByDescending<AudiobooksListItem> { item ->
                                        when (item) {
                                            is BookListItem -> item.book.addedAtMs ?: 0L
                                            else -> 0L
                                        }
                                    }.thenBy(alphabeticalCollator) { it.sortName },
                                )
                            LibrarySortOrder.YEAR ->
                                mixed.sortedWith(
                                    compareByDescending<AudiobooksListItem> { item ->
                                        when (item) {
                                            is BookListItem -> item.book.publishedYear ?: Int.MIN_VALUE
                                            else -> Int.MIN_VALUE
                                        }
                                    }.thenBy(alphabeticalCollator) { it.sortName },
                                )
                            LibrarySortOrder.AUTHOR ->
                                mixed.sortedWith(
                                    compareBy(alphabeticalCollator) { item: AudiobooksListItem ->
                                        when (item) {
                                            is BookListItem -> item.book.author.orEmpty()
                                            else -> item.sortName
                                        }
                                    }.thenBy(alphabeticalCollator) { it.sortName },
                                )
                            LibrarySortOrder.SIZE ->
                                mixed.sortedWith(
                                    compareByDescending<AudiobooksListItem> { item ->
                                        when (item) {
                                            is BookListItem -> item.book.sizeBytes ?: Long.MIN_VALUE
                                            else -> Long.MIN_VALUE
                                        }
                                    }.thenBy(alphabeticalCollator) { it.sortName },
                                )
                            LibrarySortOrder.DURATION ->
                                mixed.sortedWith(
                                    compareByDescending<AudiobooksListItem> { item ->
                                        when (item) {
                                            is BookListItem ->
                                                item.book.durationSeconds ?: Double.NEGATIVE_INFINITY
                                            else -> Double.NEGATIVE_INFINITY
                                        }
                                    }.thenBy(alphabeticalCollator) { it.sortName },
                                )
                            LibrarySortOrder.PROGRESS ->
                                mixed.sortedWith(
                                    compareByDescending<AudiobooksListItem> { item ->
                                        when (item) {
                                            is BookListItem -> item.book.playProgress ?: 0f
                                            is SeriesListItem -> item.series.playProgress ?: 0f
                                            else -> 0f
                                        }
                                    }.thenBy(alphabeticalCollator) { it.sortName },
                                )
                        }
                    }
                    val isEmpty = when (uiState.filter) {
                        null -> allItems.isEmpty()
                        AudiobooksFilter.Books -> books.isEmpty()
                        AudiobooksFilter.Series -> series.isEmpty()
                        AudiobooksFilter.Collections -> collections.isEmpty()
                        AudiobooksFilter.Authors -> authors.isEmpty()
                    }
                    val searching = uiState.searchQuery.isNotBlank()
                    AnimatedContent(
                        targetState = Pair(uiState.filter, uiState.showOnlyNotCompleted),
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "audiobooksContentTransition",
                    ) {
                    val useListLayout = uiState.viewMode == LibraryViewMode.LIST
                    val scrollbarSections = remember(
                        uiState.filter,
                        uiState.sortOrder,
                        allItems,
                        books,
                        series,
                        collections,
                        authors,
                    ) {
                        when (uiState.filter) {
                            null -> buildScrollSections(
                                sortOrder = uiState.sortOrder,
                                itemLabels = allItems.map { it.sortName },
                                addedTimestamps = allItems.map { item ->
                                    when (item) {
                                        is BookListItem -> item.book.addedAtMs
                                        else -> null
                                    }
                                },
                                years = allItems.map { item ->
                                    when (item) {
                                        is BookListItem -> item.book.publishedYear
                                        else -> null
                                    }
                                },
                                progressValues = allItems.map { item ->
                                    when (item) {
                                        is BookListItem -> item.book.playProgress
                                        is SeriesListItem -> item.series.playProgress
                                        else -> null
                                    }
                                },
                            )
                            AudiobooksFilter.Books -> buildScrollSections(
                                sortOrder = uiState.sortOrder,
                                itemLabels = books.map { it.title },
                                addedTimestamps = books.map { it.addedAtMs },
                                years = books.map { it.publishedYear },
                                progressValues = books.map { it.playProgress },
                            )
                            AudiobooksFilter.Series -> buildScrollSections(
                                sortOrder = uiState.sortOrder,
                                itemLabels = series.map { it.name },
                                progressValues = series.map { it.playProgress },
                            )
                            AudiobooksFilter.Collections -> buildScrollSections(
                                sortOrder = uiState.sortOrder,
                                itemLabels = collections.map { it.name },
                            )
                            AudiobooksFilter.Authors -> buildScrollSections(
                                sortOrder = uiState.sortOrder,
                                itemLabels = authors.map { it.name },
                            )
                        }
                    }
                    Box(modifier = Modifier.fillMaxSize()) {
                    val coverItems = remember(
                        uiState.filter,
                        uiState.viewMode,
                        allItems,
                        books,
                        series,
                        collections,
                        authors,
                    ) {
                        if (uiState.viewMode != LibraryViewMode.COVERS) {
                            emptyList()
                        } else {
                            when (uiState.filter) {
                                null -> allItems.map { item ->
                                    when (item) {
                                        is BookListItem -> LibraryCoverItem(
                                            key = item.key,
                                            title = item.book.title,
                                            subtitle = item.book.author,
                                            coverUrl = item.book.coverUrl,
                                            coverKind = CoverArtKind.Book,
                                            playProgress = item.book.playProgress,
                                            isFinished = item.book.isFinished,
                                            onClick = {
                                                dismissKeyboard()
                                                onBookSelected(item.book)
                                            },
                                            onLongClick = {
                                                viewModel.startBookSelection(item.book.id)
                                            },
                                        )
                                        is SeriesListItem -> LibraryCoverItem(
                                            key = item.key,
                                            title = item.series.name,
                                            coverUrl = item.series.coverUrl,
                                            coverKind = CoverArtKind.Book,
                                            playProgress = item.series.playProgress,
                                            isFinished = item.series.isFinished,
                                            onClick = { onSeriesSelected(item.series) },
                                        )
                                        is CollectionListItem -> LibraryCoverItem(
                                            key = item.key,
                                            title = item.collection.name,
                                            coverUrl = item.collection.coverUrl,
                                            coverKind = CoverArtKind.Book,
                                            onClick = { onCollectionSelected(item.collection) },
                                        )
                                        is AuthorListItem -> LibraryCoverItem(
                                            key = item.key,
                                            title = item.author.name,
                                            coverUrl = item.author.imageUrl,
                                            coverKind = CoverArtKind.Person,
                                            onClick = { onAuthorSelected(item.author) },
                                        )
                                    }
                                }
                                AudiobooksFilter.Books -> books.map { book ->
                                    LibraryCoverItem(
                                        key = book.id,
                                        title = book.title,
                                        subtitle = book.author,
                                        coverUrl = book.coverUrl,
                                            coverKind = CoverArtKind.Book,
                                        playProgress = book.playProgress,
                                        isFinished = book.isFinished,
                                        onClick = {
                                            dismissKeyboard()
                                            onBookSelected(book)
                                        },
                                        onLongClick = { viewModel.startBookSelection(book.id) },
                                    )
                                }
                                AudiobooksFilter.Series -> series.map { item ->
                                    LibraryCoverItem(
                                        key = item.id,
                                        title = item.name,
                                        coverUrl = item.coverUrl,
                                            coverKind = CoverArtKind.Book,
                                        playProgress = item.playProgress,
                                        isFinished = item.isFinished,
                                        onClick = { onSeriesSelected(item) },
                                    )
                                }
                                AudiobooksFilter.Collections -> collections.map { item ->
                                    LibraryCoverItem(
                                        key = item.id,
                                        title = item.name,
                                        coverUrl = item.coverUrl,
                                            coverKind = CoverArtKind.Book,
                                        onClick = { onCollectionSelected(item) },
                                    )
                                }
                                AudiobooksFilter.Authors -> authors.map { item ->
                                    LibraryCoverItem(
                                        key = item.id,
                                        title = item.name,
                                        coverUrl = item.imageUrl,
                                            coverKind = CoverArtKind.Person,
                                        onClick = { onAuthorSelected(item) },
                                    )
                                }
                            }
                        }
                    }
                    when {
                        !useListLayout && !isEmpty && uiState.viewMode == LibraryViewMode.COVERS -> {
                            LibraryCoverGrid(
                                state = gridState,
                                items = coverItems,
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 8.dp,
                                    bottom = 16.dp + miniPlayerOverlap,
                                ),
                                modifier = Modifier.fillMaxSize(),
                            )
                            AlphabetScrollbar(
                                gridState = gridState,
                                sections = scrollbarSections,
                                modifier = Modifier.align(Alignment.CenterEnd),
                            )
                        }
                        !useListLayout && !isEmpty && uiState.viewMode == LibraryViewMode.BANNERS -> {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 8.dp,
                                    bottom = 16.dp + miniPlayerOverlap,
                                ),
                            ) {
                                when (uiState.filter) {
                                    null -> itemsIndexed(allItems, key = { _, item -> item.key }) { _, item ->
                                        when (item) {
                                            is BookListItem -> LibraryBannerRow(
                                                item = LibraryCoverItem(
                                                    key = item.key,
                                                    title = item.book.title,
                                                    subtitle = listOfNotNull(
                                                        item.book.author,
                                                        item.book.narrator,
                                                    ).joinToString(" · "),
                                                    coverUrl = item.book.coverUrl,
                                                    coverKind = CoverArtKind.Book,
                                                    onClick = {
                                                        dismissKeyboard()
                                                        onBookSelected(item.book)
                                                    },
                                                    onLongClick = {
                                                        viewModel.startBookSelection(item.book.id)
                                                    },
                                                ),
                                            )
                                            is SeriesListItem -> LibraryBannerRow(
                                                item = LibraryCoverItem(
                                                    key = item.key,
                                                    title = item.series.name,
                                                    coverUrl = item.series.coverUrl,
                                                    coverKind = CoverArtKind.Book,
                                                    onClick = { onSeriesSelected(item.series) },
                                                ),
                                            )
                                            is CollectionListItem -> LibraryBannerRow(
                                                item = LibraryCoverItem(
                                                    key = item.key,
                                                    title = item.collection.name,
                                                    subtitle = item.collection.description,
                                                    coverUrl = item.collection.coverUrl,
                                                    coverKind = CoverArtKind.Book,
                                                    onClick = {
                                                        onCollectionSelected(item.collection)
                                                    },
                                                ),
                                            )
                                            is AuthorListItem -> LibraryBannerRow(
                                                item = LibraryCoverItem(
                                                    key = item.key,
                                                    title = item.author.name,
                                                    coverUrl = item.author.imageUrl,
                                            coverKind = CoverArtKind.Person,
                                                    onClick = { onAuthorSelected(item.author) },
                                                ),
                                            )
                                        }
                                    }
                                    AudiobooksFilter.Books ->
                                        itemsIndexed(books, key = { _, it -> it.id }) { _, book ->
                                            LibraryBannerRow(
                                                item = LibraryCoverItem(
                                                    key = book.id,
                                                    title = book.title,
                                                    subtitle = listOfNotNull(
                                                        book.author,
                                                        book.narrator,
                                                    ).joinToString(" · "),
                                                    coverUrl = book.coverUrl,
                                                    coverKind = CoverArtKind.Book,
                                                    onClick = {
                                                        dismissKeyboard()
                                                        onBookSelected(book)
                                                    },
                                                    onLongClick = {
                                                        viewModel.startBookSelection(book.id)
                                                    },
                                                ),
                                            )
                                        }
                                    AudiobooksFilter.Series ->
                                        itemsIndexed(series, key = { _, it -> it.id }) { _, item ->
                                            LibraryBannerRow(
                                                item = LibraryCoverItem(
                                                    key = item.id,
                                                    title = item.name,
                                                    coverUrl = item.coverUrl,
                                                    coverKind = CoverArtKind.Book,
                                                    onClick = { onSeriesSelected(item) },
                                                ),
                                            )
                                        }
                                    AudiobooksFilter.Collections ->
                                        itemsIndexed(collections, key = { _, it -> it.id }) { _, item ->
                                            LibraryBannerRow(
                                                item = LibraryCoverItem(
                                                    key = item.id,
                                                    title = item.name,
                                                    subtitle = item.description,
                                                    coverUrl = item.coverUrl,
                                                    coverKind = CoverArtKind.Book,
                                                    onClick = { onCollectionSelected(item) },
                                                ),
                                            )
                                        }
                                    AudiobooksFilter.Authors ->
                                        itemsIndexed(authors, key = { _, it -> it.id }) { _, item ->
                                            LibraryBannerRow(
                                                item = LibraryCoverItem(
                                                    key = item.id,
                                                    title = item.name,
                                                    coverUrl = item.imageUrl,
                                            coverKind = CoverArtKind.Person,
                                                    onClick = { onAuthorSelected(item) },
                                                ),
                                            )
                                        }
                                }
                            }
                        }
                        else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 16.dp + miniPlayerOverlap,
                        ),
                    ) {
                        if (isEmpty) {
                            item(key = "empty") {
                                Box(
                                    modifier = Modifier
                                        .fillParentMaxSize()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = stringResource(
                                            when {
                                                searching -> R.string.library_search_no_results
                                                uiState.sourceMode == LibrarySourceMode.Downloaded ->
                                                    R.string.library_empty_downloads
                                                uiState.filter == AudiobooksFilter.Books ->
                                                    R.string.audiobooks_empty_books
                                                uiState.filter == AudiobooksFilter.Series ->
                                                    R.string.audiobooks_empty_series
                                                uiState.filter == AudiobooksFilter.Collections ->
                                                    R.string.audiobooks_empty_collections
                                                uiState.filter == AudiobooksFilter.Authors ->
                                                    R.string.audiobooks_empty_authors
                                                else -> R.string.audiobooks_empty_books
                                            },
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        } else if (uiState.filter == null) {
                            itemsIndexed(allItems, key = { _, item -> item.key }) { index, item ->
                                when (item) {
                                    is BookListItem -> {
                                        val book = item.book
                                        AbsBookListRow(
                                            book = book,
                                            downloaded = book.id in uiState.downloadedBookIds,
                                            offlineProgress = offlineState.playlistProgress[book.id],
                                            isCurrent = isAudiobookTrackForBook(currentTrackId, book.id),
                                            isPlaying = isPlaying,
                                            selected = book.id in uiState.selectedBookIds,
                                            selectionMode = uiState.isSelectionMode,
                                            onClick = {
                                                if (uiState.isSelectionMode) {
                                                    viewModel.toggleBookSelection(book.id)
                                                } else {
                                                    dismissKeyboard()
                                                    onBookSelected(book)
                                                }
                                            },
                                            onLongClick = {
                                                if (uiState.isSelectionMode) {
                                                    viewModel.toggleBookSelection(book.id)
                                                } else {
                                                    viewModel.startBookSelection(book.id)
                                                }
                                            },
                                            onOverflow = {
                                                onOverflow(OverflowTarget.AbsBookItem(book))
                                            },
                                        )
                                    }
                                    is SeriesListItem -> {
                                        val seriesItem = item.series
                                        SeriesRow(
                                            series = seriesItem,
                                            onClick = { onSeriesSelected(seriesItem) },
                                            onOverflow = {
                                                onOverflow(OverflowTarget.AbsSeriesItem(seriesItem))
                                            },
                                        )
                                    }
                                    is CollectionListItem -> {
                                        val collection = item.collection
                                        CollectionRow(
                                            collection = collection,
                                            onClick = { onCollectionSelected(collection) },
                                            onOverflow = {
                                                onOverflow(OverflowTarget.AbsCollectionItem(collection))
                                            },
                                        )
                                    }
                                    is AuthorListItem -> {
                                        val author = item.author
                                        AuthorRow(author, onClick = { onAuthorSelected(author) })
                                    }
                                }
                                if (index < allItems.lastIndex) RowDivider()
                            }
                        } else {
                            if (uiState.filter == AudiobooksFilter.Books) {
                                    itemsIndexed(books, key = { _, it -> it.id }) { index, book ->
                                        AbsBookListRow(
                                            book = book,
                                            downloaded = book.id in uiState.downloadedBookIds,
                                            offlineProgress = offlineState.playlistProgress[book.id],
                                            isCurrent = isAudiobookTrackForBook(currentTrackId, book.id),
                                            isPlaying = isPlaying,
                                            selected = book.id in uiState.selectedBookIds,
                                            selectionMode = uiState.isSelectionMode,
                                            onClick = {
                                                if (uiState.isSelectionMode) {
                                                    viewModel.toggleBookSelection(book.id)
                                                } else {
                                                    dismissKeyboard()
                                                    onBookSelected(book)
                                                }
                                            },
                                            onLongClick = {
                                                if (uiState.isSelectionMode) {
                                                    viewModel.toggleBookSelection(book.id)
                                                } else {
                                                    viewModel.startBookSelection(book.id)
                                                }
                                            },
                                            onOverflow = {
                                                onOverflow(OverflowTarget.AbsBookItem(book))
                                            },
                                        )
                                        if (index < books.lastIndex) RowDivider()
                                    }
                            }
                            if (uiState.filter == AudiobooksFilter.Series) {
                                    itemsIndexed(series, key = { _, it -> it.id }) { index, item ->
                                        SeriesRow(
                                            series = item,
                                            onClick = { onSeriesSelected(item) },
                                            onOverflow = {
                                                onOverflow(OverflowTarget.AbsSeriesItem(item))
                                            },
                                        )
                                        if (index < series.lastIndex) RowDivider()
                                    }
                            }
                            if (uiState.filter == AudiobooksFilter.Collections) {
                                    itemsIndexed(collections, key = { _, it -> it.id }) { index, item ->
                                        CollectionRow(
                                            collection = item,
                                            onClick = { onCollectionSelected(item) },
                                            onOverflow = {
                                                onOverflow(OverflowTarget.AbsCollectionItem(item))
                                            },
                                        )
                                        if (index < collections.lastIndex) RowDivider()
                                    }
                            }
                            if (uiState.filter == AudiobooksFilter.Authors) {
                                    itemsIndexed(authors, key = { _, it -> it.id }) { index, item ->
                                        AuthorRow(item, onClick = { onAuthorSelected(item) })
                                        if (index < authors.lastIndex) RowDivider()
                                    }
                            }
                        }
                    }
                        }
                    }
                    if (useListLayout || uiState.viewMode == LibraryViewMode.BANNERS) {
                    AlphabetScrollbar(
                        listState = listState,
                        sections = scrollbarSections,
                        modifier = Modifier.align(Alignment.CenterEnd),
                    )
                    }
                    }
                    }
                }
            }

            PullSearchHintOverlay(
                visible = pullSearchHintVisible &&
                    uiState.backendConfigured &&
                    !uiState.isLoading &&
                    uiState.errorMessage == null &&
                    uiState.hasLoadedContent,
                text = stringResource(R.string.pull_search_hint),
                onDismiss = { dismissPullSearchHint() },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
                    .zIndex(10f),
            )
        }
    }
}

@Composable
private fun PullSearchBar(
    query: String,
    reveal: Float,
    activeFilter: AudiobooksFilter?,
    focusRequester: FocusRequester,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    onFocusChanged: (Boolean) -> Unit,
) {
    val height = soundnavSearchFieldHeight() * reveal.coerceIn(0f, 1f)
    if (height < 0.5.dp) return
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RectangleShape),
    ) {
        SoundnavSearchField(
            query = query,
            onQueryChange = onQueryChange,
            placeholder = stringResource(
                when (activeFilter) {
                    null -> R.string.audiobooks_search_all
                    AudiobooksFilter.Books -> R.string.audiobooks_search_books
                    AudiobooksFilter.Series -> R.string.audiobooks_search_series
                    AudiobooksFilter.Collections -> R.string.audiobooks_search_collections
                    AudiobooksFilter.Authors -> R.string.audiobooks_search_authors
                },
            ),
            focusRequester = focusRequester,
            onFocusChanged = onFocusChanged,
            onClear = onClear,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )
    }
}

@Composable
private fun AudiobookLibraryPickerSheet(
    libraries: List<AbsLibrary>,
    selectedLibraryId: String?,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    BottomMenuSheet(
        onDismiss = onDismiss,
        bottomBarVisible = true,
        title = stringResource(R.string.audiobooks_library_menu),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = BottomMenuSheetContentHorizontalPadding,
                    vertical = BottomMenuSheetContentVerticalPadding,
                ),
        ) {
            libraries.forEach { library ->
                ItemActionRow(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    label = library.name,
                    highlighted = library.id == selectedLibraryId,
                    onClick = { onSelect(library.id) },
                )
            }
        }
    }
}

@Composable
private fun FilterPills(
    selected: AudiobooksFilter?,
    showOnlyNotCompleted: Boolean,
    onSelect: (AudiobooksFilter) -> Unit,
    onClear: () -> Unit,
    onShowOnlyNotCompleted: () -> Unit,
    onClearNotCompleted: () -> Unit,
    modifier: Modifier = Modifier,
    libraries: List<AbsLibrary> = emptyList(),
    selectedLibraryId: String? = null,
    onLibraryPickerClick: (() -> Unit)? = null,
) {
    val haptics = LocalSoundnavHaptics.current
    val selectedSupportsNotCompleted = selected == null ||
        selected == AudiobooksFilter.Books ||
        selected == AudiobooksFilter.Series
    val isMergedNotCompletedFilter = selectedSupportsNotCompleted && showOnlyNotCompleted
    val selectedLibraryName = libraries.firstOrNull { it.id == selectedLibraryId }?.name
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .animateContentSize(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onLibraryPickerClick != null && selectedLibraryName != null) {
            FilterSelectionPill(
                label = selectedLibraryName,
                selected = true,
                showDropdownIndicator = true,
                onClick = {
                    haptics.perform(HapticFeedbackType.TextHandleMove)
                    onLibraryPickerClick()
                },
            )
        }
        AnimatedVisibility(
            visible = selected != null,
            enter = fadeIn() + expandHorizontally(expandFrom = Alignment.Start),
            exit = fadeOut() + shrinkHorizontally(shrinkTowards = Alignment.Start),
        ) {
            FilterClearPill(
                onClick = {
                    haptics.perform(HapticFeedbackType.TextHandleMove)
                    onClear()
                },
            )
        }
        AudiobooksFilter.entries.forEach { filter ->
            val isSelected = selected == filter
            AnimatedVisibility(
                visible = selected == null || isSelected,
                enter = fadeIn() + expandHorizontally(expandFrom = Alignment.Start),
                exit = fadeOut() + shrinkHorizontally(shrinkTowards = Alignment.Start),
            ) {
                if (isSelected && isMergedNotCompletedFilter) {
                    MergedNotCompletedFilterPill(filter = filter)
                } else {
                    FilterSelectionPill(
                        label = stringResource(
                            when (filter) {
                                AudiobooksFilter.Books -> R.string.audiobooks_filter_books
                                AudiobooksFilter.Series -> R.string.audiobooks_filter_series
                                AudiobooksFilter.Collections -> R.string.audiobooks_filter_collections
                                AudiobooksFilter.Authors -> R.string.audiobooks_filter_authors
                            },
                        ),
                        selected = isSelected,
                        onClick = {
                            haptics.perform(HapticFeedbackType.TextHandleMove)
                            onSelect(filter)
                        },
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = selectedSupportsNotCompleted && (selected == null || !showOnlyNotCompleted),
            enter = fadeIn() + expandHorizontally(expandFrom = Alignment.Start),
            exit = fadeOut() + shrinkHorizontally(shrinkTowards = Alignment.Start),
        ) {
            FilterSelectionPill(
                label = stringResource(R.string.audiobooks_filter_not_completed),
                selected = showOnlyNotCompleted,
                onClick = {
                    haptics.perform(HapticFeedbackType.TextHandleMove)
                    if (showOnlyNotCompleted) {
                        onClearNotCompleted()
                    } else {
                        onShowOnlyNotCompleted()
                    }
                },
            )
        }
    }
}

@Composable
private fun MergedNotCompletedFilterPill(
    filter: AudiobooksFilter,
) {
    val contentColor = filterPillSelectedContentColor()
    FilterSelectionPillSurface {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(
                    when (filter) {
                        AudiobooksFilter.Books -> R.string.audiobooks_filter_books
                        AudiobooksFilter.Series -> R.string.audiobooks_filter_series
                        AudiobooksFilter.Collections -> R.string.audiobooks_filter_collections
                        AudiobooksFilter.Authors -> R.string.audiobooks_filter_authors
                    },
                ),
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(16.dp)
                    .background(contentColor.copy(alpha = 0.45f)),
            )
            Text(
                text = stringResource(R.string.audiobooks_filter_not_completed),
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
            )
        }
    }
}

@Composable
private fun RowDivider() {
    SoundnavListRowDivider()
}

@Composable
private fun SeriesRow(
    series: AbsSeries,
    onClick: () -> Unit,
    onOverflow: () -> Unit,
) {
    SoundnavMediaListRow(
        title = series.name,
        subtitle = if (series.bookCount > 0) {
            stringResource(R.string.audiobooks_books_count, series.bookCount)
        } else {
            null
        },
        coverUrl = series.coverUrl,
        coverPlaceholder = Icons.Default.Headset,
        showFinishedBadge = series.isFinished || (series.playProgress ?: 0f) >= 0.995f,
        belowSubtitle = {
            AudiobookProgress(
                progress = series.playProgress,
                isFinished = series.isFinished,
                remainingTimeSeconds = series.remainingTimeSeconds,
                modifier = Modifier.padding(top = 4.dp),
            )
        },
        onOverflow = onOverflow,
        onClick = onClick,
    )
}

@Composable
private fun CollectionRow(
    collection: AbsCollection,
    onClick: () -> Unit,
    onOverflow: () -> Unit,
) {
    SoundnavMediaListRow(
        title = collection.name,
        subtitle = collection.description?.takeIf { it.isNotBlank() }
            ?: stringResource(R.string.audiobooks_books_count, collection.bookCount),
        subtitleMaxLines = 2,
        coverUrl = collection.coverUrl,
        coverPlaceholder = Icons.Default.Headset,
        onOverflow = onOverflow,
        onClick = onClick,
        marqueeSubtitle = false,
    )
}

@Composable
private fun AuthorRow(author: AbsAuthor, onClick: () -> Unit) {
    SoundnavMediaListRow(
        title = author.name,
        subtitle = if (author.bookCount > 0) {
            stringResource(R.string.audiobooks_books_count, author.bookCount)
        } else {
            null
        },
        coverUrl = author.imageUrl,
        circularCover = true,
        onClick = onClick,
    )
}

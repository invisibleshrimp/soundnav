package se.soundnav.app.ui.search

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.offset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import se.soundnav.app.data.network.NavidromeRepository
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import se.soundnav.app.AppContainer
import se.soundnav.app.R
import se.soundnav.app.data.audiobookshelf.AbsAuthor
import se.soundnav.app.data.audiobookshelf.AbsBook
import se.soundnav.app.data.audiobookshelf.AbsSeries
import se.soundnav.app.ui.common.rememberMusicExclusions
import se.soundnav.app.ui.audiobooks.AbsBookListRow
import se.soundnav.app.data.network.model.Album
import se.soundnav.app.data.network.model.Artist
import se.soundnav.app.data.network.model.Song
import se.soundnav.app.data.network.model.Genre
import se.soundnav.app.data.network.model.Playlist
import se.soundnav.app.ui.common.CoverArtKind
import se.soundnav.app.ui.common.FilterSelectionPill
import se.soundnav.app.ui.common.OverflowTarget
import se.soundnav.app.ui.common.albumsCountLabel
import se.soundnav.app.ui.common.booksCountLabel
import se.soundnav.app.ui.common.songsCountLabel
import se.soundnav.app.ui.common.ErrorStateContent
import se.soundnav.app.ui.common.LibrarySkeletonListPlaceholder
import se.soundnav.app.ui.common.ReportScrollToTop
import se.soundnav.app.ui.common.SoundnavListRowDensity
import se.soundnav.app.ui.common.SoundnavMediaListRow
import se.soundnav.app.ui.common.CarouselLayout
import se.soundnav.app.ui.common.CarouselWidthScope
import se.soundnav.app.ui.common.genreGradient
import se.soundnav.app.ui.common.genreIcon
import se.soundnav.app.ui.common.LocalCarouselCardWidth
import se.soundnav.app.ui.common.isAudiobookTrackForBook
import se.soundnav.app.ui.common.SoundnavSearchField
import se.soundnav.app.ui.common.rememberDismissKeyboard
import se.soundnav.app.ui.player.LocalMiniPlayerOverlap
import se.soundnav.app.ui.theme.DarkGray
import se.soundnav.app.ui.theme.OnSoundnavPurple
import se.soundnav.app.ui.theme.SoundnavRadii
import se.soundnav.app.ui.theme.SoundnavSpacing
import se.soundnav.app.ui.theme.SoundnavPurple
import se.soundnav.app.ui.theme.SoundnavPurpleLight

private const val RECENT_SEARCHES_DEFAULT_COUNT = 3
private val ExploreLibraryCardAspectRatio = 176f / 132f
private val ExploreLibraryTypePillShape = RoundedCornerShape(SoundnavRadii.Sm)
private val ExploreLibraryTypePillHeight = 22.dp

private val SearchBrowseSectionHeaderTopPadding = SoundnavSpacing.Sm
private val SearchBrowseSectionHeaderBottomPadding = SoundnavSpacing.Sm
private val SearchRecentSearchesHeaderTopPadding = SoundnavSpacing.Md
private val SearchRecentSearchesHeaderBottomPadding = SoundnavSpacing.Sm
private val SearchRecentSearchRowVerticalPadding = SoundnavSpacing.Sm
private val SearchBrowseLazyColumnItemSpacing = 0.dp
private val ExploreLibrariesRowBottomPadding = SoundnavSpacing.Sm

private val GenreCardHeight = 112.dp
private val GenreCardCornerRadius = SoundnavRadii.Md
private val GenreCardLabelPadding = SoundnavSpacing.Md
private val GenreCardIconSize = 68.dp
private val GenreCardIconAlpha = 0.28f
private val GenreCardRowHorizontalPadding = SoundnavSpacing.Md
private val GenreCardRowVerticalPadding = SoundnavSpacing.Sm
private val GenreCardRowHorizontalGap = SoundnavSpacing.Md

private val CompactGenreGridCornerRadius = SoundnavRadii.Md
private val CompactGenreCellHeight = 56.dp
private val CompactGenreCellHorizontalPadding = SoundnavSpacing.Md
private val CompactGenreIconSize = 24.dp
private val CompactGenreGridHorizontalPadding = SoundnavSpacing.Md
private val CompactGenreGridVerticalPadding = SoundnavSpacing.Sm
private val CompactGenreDividerThickness = 2.dp

@OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    ExperimentalMaterial3Api::class,
)
@Composable
fun SearchScreen(
    container: AppContainer,
    useCompactGenreGrid: Boolean = false,
    showGenreCovers: Boolean = false,
    onSongSelected: (List<Song>, Int) -> Unit,
    onExcludedSongSelected: (Song) -> Unit,
    onSongOverflow: (Song) -> Unit,
    onGenreSelected: (Genre) -> Unit,
    onAlbumSelected: (Album) -> Unit = {},
    onArtistSelected: (Artist) -> Unit = {},
    onPlaylistSelected: (Playlist) -> Unit = {},
    onAudiobookAuthorSelected: (AbsAuthor) -> Unit = {},
    onAudiobookSeriesSelected: (AbsSeries) -> Unit = {},
    onAudiobookSelected: (AbsBook) -> Unit,
    onAudiobookOverflow: (AbsBook) -> Unit = {},
    onCollectionOverflow: (OverflowTarget) -> Unit = {},
    currentTrackId: String? = null,
    isPlaying: Boolean = false,
    viewModel: SearchViewModel = viewModel(factory = SearchViewModelFactory(container)),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val offlineState by container.offlineLibrary.state.collectAsStateWithLifecycle()
    val exclusions = rememberMusicExclusions(container)
    val browseGenres = remember(uiState.genres, exclusions) {
        uiState.genres.filterNot { exclusions.hidesGenre(it.value) }
    }
    val browseItems = remember(uiState.exploreLibraryItems, exclusions) {
        uiState.exploreLibraryItems.filterNot { item ->
            when (item) {
                is ExploreLibraryItem.AlbumItem -> exclusions.hides(item.album)
                is ExploreLibraryItem.ArtistItem -> exclusions.hides(item.artist)
                is ExploreLibraryItem.SongItem -> exclusions.hides(item.song)
                else -> false
            }
        }
    }
    val repository = container.repository
    val dismissKeyboard = rememberDismissKeyboard()
    var recentSearchesExpanded by remember { mutableStateOf(false) }
    val pullToRefreshState = rememberPullToRefreshState()
    val listState = rememberLazyListState()
    ReportScrollToTop(listState = listState)

    LaunchedEffect(uiState.resultFilter) { listState.scrollToItem(0) }
    fun openResult(open: () -> Unit) {
        dismissKeyboard()
        viewModel.commitQuery()
        open()
    }

    BackHandler(enabled = uiState.isSelectionMode || uiState.resultFilter != null) {
        if (uiState.isSelectionMode) viewModel.clearSelection() else viewModel.selectResultFilter(null)
    }

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = { viewModel.refresh() },
        modifier = Modifier.fillMaxSize(),
        state = pullToRefreshState,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullToRefreshState,
                isRefreshing = uiState.isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter),
                containerColor = SoundnavPurple,
                color = OnSoundnavPurple,
            )
        },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                uiState.query.isBlank() && uiState.isLoading -> {
                    LibrarySkeletonListPlaceholder(modifier = Modifier.align(Alignment.TopCenter))
                }
                uiState.query.isBlank() && uiState.errorMessage != null -> {
                    ErrorStateContent(
                        message = uiState.errorMessage.orEmpty(),
                        onRetry = viewModel::refresh,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                else -> {
                    val miniPlayerOverlap = LocalMiniPlayerOverlap.current
                    AnimatedContent(
                        targetState = uiState.query.isBlank(),
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "searchSectionTransition",
                    ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = miniPlayerOverlap),
                        verticalArrangement = Arrangement.spacedBy(SearchBrowseLazyColumnItemSpacing),
                    ) {
                    if (uiState.query.isBlank() && uiState.recentQueries.isNotEmpty()) {
                        val hasMoreRecentQueries =
                            uiState.recentQueries.size > RECENT_SEARCHES_DEFAULT_COUNT
                        val visibleRecentQueries = if (recentSearchesExpanded) {
                            uiState.recentQueries
                        } else {
                            uiState.recentQueries.take(RECENT_SEARCHES_DEFAULT_COUNT)
                        }
                        item(key = "recent-searches-header") {
                            RecentSearchesHeader(
                                onClearAll = {
                                    recentSearchesExpanded = false
                                    viewModel.clearRecentQueries()
                                },
                            )
                        }
                        items(visibleRecentQueries, key = { query -> "recent-$query" }) { query ->
                            RecentSearchRow(
                                query = query,
                                onClick = {
                                    viewModel.updateQuery(query)
                                    viewModel.commitQuery()
                                },
                                onRemove = { viewModel.removeRecentQuery(query) },
                            )
                        }
                        if (hasMoreRecentQueries) {
                            item(key = "recent-searches-toggle") {
                                RecentSearchesExpandToggle(
                                    expanded = recentSearchesExpanded,
                                    onToggle = { recentSearchesExpanded = !recentSearchesExpanded },
                                )
                            }
                        }
                    }
                    if (uiState.query.isBlank() && browseItems.isNotEmpty()) {
                        item(key = "explore-libraries-header") {
                            SearchSectionHeader(
                                title = stringResource(R.string.search_explore_libraries),
                                browseSection = true,
                            )
                        }
                        item(key = "explore-libraries-row") {
                            ExploreLibrariesRow(
                                items = browseItems,
                                onItemClick = { item ->
                                    dismissKeyboard()
                                    when (item) {
                                        is ExploreLibraryItem.AlbumItem -> onAlbumSelected(item.album)
                                        is ExploreLibraryItem.ArtistItem -> onArtistSelected(item.artist)
                                        is ExploreLibraryItem.SongItem -> {
                                            onSongSelected(listOf(item.song), 0)
                                        }
                                        is ExploreLibraryItem.PlaylistItem -> onPlaylistSelected(item.playlist)
                                        is ExploreLibraryItem.AudiobookItem -> onAudiobookSelected(item.book)
                                        is ExploreLibraryItem.AuthorItem -> onAudiobookAuthorSelected(item.author)
                                        is ExploreLibraryItem.SeriesItem -> onAudiobookSeriesSelected(item.series)
                                    }
                                },
                            )
                        }
                    }
                    if (uiState.query.isBlank() && browseGenres.isNotEmpty()) {
                        item(key = "explore-genres-header") {
                            SearchSectionHeader(
                                title = stringResource(R.string.search_explore_genres),
                                browseSection = true,
                            )
                        }
                        if (useCompactGenreGrid) {
                            item(key = "explore-genres-compact-grid") {
                                androidx.compose.runtime.CompositionLocalProvider(
                                    LocalGenreCoverSource provides repository.takeIf { showGenreCovers },
                                ) {
                                    CompactGenreGrid(
                                        genres = browseGenres,
                                        onGenreSelected = onGenreSelected,
                                    )
                                }
                            }
                        } else {
                            items(browseGenres.chunked(2), key = { genres ->
                                genres.joinToString(separator = "-") { it.value }
                            }) { genres ->
                                androidx.compose.runtime.CompositionLocalProvider(
                                    LocalGenreCoverSource provides repository.takeIf { showGenreCovers },
                                ) {
                                    GenreCardRow(genres = genres, onGenreSelected = onGenreSelected)
                                }
                            }
                        }
                    }
                    if (uiState.query.isNotBlank()) {
                    val activeFilter = uiState.resultFilter
                    val shownAlbums = uiState.albumResults.filterNot(exclusions::hides)
                    val shownArtists = uiState.artistResults.filterNot(exclusions::hides)
                    fun <T> LazyListScope.section(
                        filter: SearchResultFilter,
                        results: List<T>,
                        id: (T) -> String,
                        row: @Composable (Int, T) -> Unit,
                    ) = searchResultSection(
                        filter = filter,
                        activeFilter = activeFilter,
                        results = results,
                        id = id,
                        onShowAll = { viewModel.selectResultFilter(filter) },
                        row = row,
                    )
                    item(key = "result-filters") {
                        SearchResultFilterPills(
                            filters = SearchResultFilter.entries.filter {
                                if (it.isMusic) uiState.musicEnabled else uiState.booksEnabled
                            },
                            selected = activeFilter,
                            onSelected = viewModel::selectResultFilter,
                        )
                    }
                    if (uiState.musicEnabled && activeFilter?.isMusic != false &&
                        (uiState.musicLoading || uiState.musicError != null)
                    ) {
                        item(key = "music-status") {
                            SearchSourceStatus(stringResource(R.string.search_section_music), uiState.musicLoading,
                                uiState.musicError, false, viewModel::retryMusic)
                        }
                    }
                    section(SearchResultFilter.Artists, shownArtists, Artist::id) { _, artist ->
                        SoundnavMediaListRow(
                            title = artist.name,
                            subtitle = artist.albumCount.takeIf { it > 0 }?.let { albumsCountLabel(it) },
                            coverUrl = repository.getCoverArtUrl(artist.coverArt ?: artist.id),
                            circularCover = true,
                            density = SoundnavListRowDensity.Search,
                            onOverflow = { onCollectionOverflow(OverflowTarget.ArtistItem(artist)) },
                            onClick = { openResult { onArtistSelected(artist) } },
                        )
                    }
                    section(SearchResultFilter.Albums, shownAlbums, Album::id) { _, album ->
                        SoundnavMediaListRow(
                            title = album.displayTitle,
                            subtitle = album.artist,
                            coverUrl = repository.getCoverArtUrl(album.coverArt ?: album.id),
                            density = SoundnavListRowDensity.Search,
                            onOverflow = { onCollectionOverflow(OverflowTarget.AlbumItem(album)) },
                            onClick = { openResult { onAlbumSelected(album) } },
                        )
                    }
                    section(SearchResultFilter.Playlists, uiState.playlistResults, Playlist::id) { _, playlist ->
                        SoundnavMediaListRow(
                            title = playlist.name,
                            subtitle = songsCountLabel(playlist.songCount),
                            coverUrl = repository.getCoverArtUrl(playlist.coverArt ?: playlist.id),
                            density = SoundnavListRowDensity.Search,
                            onOverflow = { onCollectionOverflow(OverflowTarget.PlaylistItem(playlist)) },
                            onClick = { openResult { onPlaylistSelected(playlist) } },
                        )
                    }
                    section(SearchResultFilter.Songs, uiState.musicResults, Song::id) { index, song ->
                        val coverUrl = remember(song.coverArt, song.id) {
                            runCatching {
                                repository.getCoverArtUrl(song.coverArt ?: song.id)
                            }.getOrNull()
                        }
                        SearchSongRow(
                            song = song,
                            coverArtUrl = coverUrl,
                            isCurrent = song.id == currentTrackId,
                            isPlaying = isPlaying,
                            selected = song.id in uiState.selectedSongIds,
                            selectionMode = uiState.isSelectionMode,
                            downloaded = song.id in offlineState.songIds,
                            downloadProgress = offlineState.songProgress[song.id],
                            onClick = {
                                if (uiState.isSelectionMode) {
                                    viewModel.toggleSongSelection(song.id)
                                } else {
                                    openResult {
                                        if (exclusions.hides(song)) onExcludedSongSelected(song)
                                        else onSongSelected(uiState.musicResults, index)
                                    }
                                }
                            },
                            onLongClick = {
                                if (uiState.isSelectionMode) {
                                    viewModel.toggleSongSelection(song.id)
                                } else {
                                    viewModel.startSongSelection(song.id)
                                }
                            },
                            onOverflow = { onSongOverflow(song) },
                        )
                    }
                    if (uiState.booksEnabled && activeFilter?.isMusic != true &&
                        (uiState.booksLoading || uiState.booksError != null || uiState.savedBooks)
                    ) {
                        item(key = "audiobooks-status") {
                            SearchSourceStatus(stringResource(R.string.search_section_audiobooks), uiState.booksLoading,
                                uiState.booksError, uiState.savedBooks, viewModel::retryAudiobooks)
                        }
                    }
                    section(SearchResultFilter.Books, uiState.audiobookResults, AbsBook::id) { _, book ->
                        AbsBookListRow(
                            book = book,
                            downloaded = container.offlineLibrary.isAbsBookDownloaded(book.id),
                            offlineProgress = offlineState.playlistProgress[book.id],
                            isCurrent = isAudiobookTrackForBook(currentTrackId, book.id),
                            isPlaying = isPlaying,
                            selected = book.id in uiState.selectedBookIds,
                            selectionMode = uiState.isSelectionMode,
                            density = SoundnavListRowDensity.Search,
                            onClick = {
                                if (uiState.isSelectionMode) {
                                    viewModel.toggleBookSelection(book.id)
                                } else {
                                    openResult { onAudiobookSelected(book) }
                                }
                            },
                            onLongClick = {
                                if (uiState.isSelectionMode) {
                                    viewModel.toggleBookSelection(book.id)
                                } else {
                                    viewModel.startBookSelection(book.id)
                                }
                            },
                            onOverflow = { onAudiobookOverflow(book) },
                        )
                    }
                    section(SearchResultFilter.Series, uiState.seriesResults, AbsSeries::id) { _, series ->
                        SoundnavMediaListRow(
                            title = series.name,
                            subtitle = series.bookCount.takeIf { it > 0 }?.let { booksCountLabel(it) },
                            coverUrl = series.coverUrl,
                            coverKind = CoverArtKind.Book,
                            density = SoundnavListRowDensity.Search,
                            onOverflow = { onCollectionOverflow(OverflowTarget.AbsSeriesItem(series)) },
                            onClick = { openResult { onAudiobookSeriesSelected(series) } },
                        )
                    }
                    section(SearchResultFilter.Authors, uiState.authorResults, AbsAuthor::id) { _, author ->
                        SoundnavMediaListRow(
                            title = author.name,
                            subtitle = author.bookCount.takeIf { it > 0 }?.let { booksCountLabel(it) },
                            coverUrl = author.imageUrl,
                            circularCover = true,
                            density = SoundnavListRowDensity.Search,
                            onClick = { openResult { onAudiobookAuthorSelected(author) } },
                        )
                    }
                    if (!uiState.isLoading && !uiState.hasResults && uiState.musicError == null && uiState.booksError == null) {
                        item(key = "empty-search") {
                            Text(stringResource(R.string.search_no_results), modifier = Modifier.padding(16.dp))
                        }
                    }
                    }
                    }
                    }
                }
            }
        }
    }
}

private const val COLLECTION_PREVIEW_COUNT = 3
private const val ITEM_PREVIEW_COUNT = 6

/** One result type: a short preview while all types are shown, everything once it is chosen. */
private fun <T> LazyListScope.searchResultSection(
    filter: SearchResultFilter,
    activeFilter: SearchResultFilter?,
    results: List<T>,
    id: (T) -> String,
    onShowAll: () -> Unit,
    row: @Composable (Int, T) -> Unit,
) {
    if (results.isEmpty() || (activeFilter != null && activeFilter != filter)) return
    val previewCount = when (filter) {
        SearchResultFilter.Songs, SearchResultFilter.Books -> ITEM_PREVIEW_COUNT
        else -> COLLECTION_PREVIEW_COUNT
    }
    val shown = if (activeFilter == null) results.take(previewCount) else results
    if (activeFilter == null) {
        item(key = "header-${filter.name}") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(start = 16.dp, end = SoundnavSpacing.Sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(filter.labelRes),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                if (results.size > shown.size) {
                    TextButton(onClick = onShowAll) {
                        Text("${stringResource(R.string.common_show_all)} (${results.size})")
                    }
                }
            }
        }
    }
    itemsIndexed(shown, key = { _, item -> "${filter.name}-${id(item)}" }) { index, item -> row(index, item) }
}

@Composable
private fun SearchResultFilterPills(
    filters: List<SearchResultFilter>,
    selected: SearchResultFilter?,
    onSelected: (SearchResultFilter?) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "all") {
            FilterSelectionPill(
                label = stringResource(R.string.library_source_all),
                selected = selected == null,
                onClick = { onSelected(null) },
            )
        }
        items(filters, key = { it.name }) { filter ->
            FilterSelectionPill(
                label = stringResource(filter.labelRes),
                selected = selected == filter,
                onClick = { onSelected(filter) },
            )
        }
    }
}

@Composable
private fun ExploreLibrariesRow(
    items: List<ExploreLibraryItem>,
    onItemClick: (ExploreLibraryItem) -> Unit,
) {
    CarouselWidthScope(modifier = Modifier.fillMaxWidth()) {
        LazyRow(
            contentPadding = PaddingValues(
                start = CarouselLayout.HorizontalContentPadding,
                end = CarouselLayout.HorizontalContentPadding,
                bottom = ExploreLibrariesRowBottomPadding,
            ),
            horizontalArrangement = Arrangement.spacedBy(CarouselLayout.ItemSpacing),
        ) {
            items(
                items = items,
                key = { item -> "explore-${item::class.simpleName}-${item.id}" },
            ) { item ->
                ExploreLibraryCard(
                    item = item,
                    onClick = { onItemClick(item) },
                )
            }
        }
    }
}

@Composable
private fun ExploreLibraryCard(
    item: ExploreLibraryItem,
    onClick: () -> Unit,
) {
    val (gradientStart, gradientEnd) = genreGradient(item.title)
    val cardWidth = LocalCarouselCardWidth.current
    val cardHeight = cardWidth * ExploreLibraryCardAspectRatio
    Box(
        modifier = Modifier
            .width(cardWidth)
            .height(cardHeight)
            .clip(RoundedCornerShape(SoundnavRadii.Md))
            .background(Brush.linearGradient(listOf(gradientStart, gradientEnd)))
            .clickable(onClick = onClick),
    ) {
        if (item.imageUrl != null) {
            AsyncImage(
                model = item.imageUrl,
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.5f)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)),
                    ),
                ),
        )
        ExploreLibraryTypePill(
            label = stringResource(item.typeLabelRes()),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(SoundnavSpacing.Sm),
        )
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(SoundnavSpacing.Md),
        )
    }
}

@Composable
private fun ExploreLibraryTypePill(
    label: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(ExploreLibraryTypePillHeight)
            .clip(ExploreLibraryTypePillShape)
            .background(Color.Black.copy(alpha = 0.72f))
            .padding(horizontal = SoundnavSpacing.Sm),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CompactGenreGrid(
    genres: List<Genre>,
    onGenreSelected: (Genre) -> Unit,
) {
    // Match page background so divider gaps visually separate the cells.
    val dividerColor = MaterialTheme.colorScheme.background
    val cardBackground = DarkGray
    val rows = genres.chunked(2)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = CompactGenreGridHorizontalPadding,
                vertical = CompactGenreGridVerticalPadding,
            )
            .clip(RoundedCornerShape(CompactGenreGridCornerRadius))
            .background(cardBackground),
    ) {
        rows.forEachIndexed { rowIndex, rowGenres ->
            Row(modifier = Modifier.fillMaxWidth()) {
                rowGenres.forEachIndexed { columnIndex, genre ->
                    if (columnIndex > 0) {
                        Box(
                            modifier = Modifier
                                .width(CompactGenreDividerThickness)
                                .height(CompactGenreCellHeight)
                                .background(dividerColor),
                        )
                    }
                    CompactGenreCell(
                        genre = genre,
                        onClick = { onGenreSelected(genre) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowGenres.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
            if (rowIndex < rows.lastIndex) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(CompactGenreDividerThickness)
                        .background(dividerColor),
                )
            }
        }
    }
}

@Composable
private fun CompactGenreCell(
    genre: Genre,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (genreColor, _) = genreGradient(genre.value)
    Row(
        modifier = modifier
            .height(CompactGenreCellHeight)
            .clickable(onClick = onClick)
            .padding(horizontal = CompactGenreCellHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = genre.value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        val cover = rememberGenreCovers(genre.value).firstOrNull()
        if (cover != null) {
            AsyncImage(
                model = cover,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(CompactGenreIconSize + 8.dp)
                    .graphicsLayer { rotationZ = 12f }
                    .clip(RoundedCornerShape(4.dp)),
            )
        } else {
            Icon(
                imageVector = genreIcon(genre.value),
                contentDescription = null,
                tint = genreColor,
                modifier = Modifier.size(CompactGenreIconSize),
            )
        }
    }
}

@Composable
private fun GenreCardRow(
    genres: List<Genre>,
    onGenreSelected: (Genre) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = GenreCardRowHorizontalPadding,
                vertical = GenreCardRowVerticalPadding,
            ),
        horizontalArrangement = Arrangement.spacedBy(GenreCardRowHorizontalGap),
    ) {
        genres.forEach { genre ->
            GenreCard(
                genre = genre,
                onClick = { onGenreSelected(genre) },
                modifier = Modifier.weight(1f),
            )
        }
        if (genres.size == 1) Spacer(modifier = Modifier.weight(1f))
    }
}

@Composable
private fun GenreCard(
    genre: Genre,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (start, end) = genreGradient(genre.value)
    val covers = rememberGenreCovers(genre.value)
    Box(
        modifier = modifier
            .height(GenreCardHeight)
            .clip(RoundedCornerShape(GenreCardCornerRadius))
            .background(Brush.linearGradient(listOf(start, end)))
            .clickable(onClick = onClick),
    ) {
        if (covers.isNotEmpty()) {
            // Tilted album covers peeking out of the bottom-right corner.
            covers.take(2).reversed().forEachIndexed { index, url ->
                val isFront = index == covers.take(2).lastIndex
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(
                            x = if (isFront) 14.dp else (-6).dp,
                            y = if (isFront) 12.dp else 4.dp,
                        )
                        .size(GenreCardCoverSize)
                        .graphicsLayer {
                            rotationZ = if (isFront) 25f else 12f
                            alpha = if (isFront) 1f else 0.7f
                        }
                        .shadow(6.dp, RoundedCornerShape(6.dp))
                        .clip(RoundedCornerShape(6.dp)),
                )
            }
        } else {
            Icon(
                imageVector = genreIcon(genre.value),
                contentDescription = null,
                tint = Color.White.copy(alpha = GenreCardIconAlpha),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = SoundnavSpacing.Sm, bottom = SoundnavSpacing.Xs)
                    .size(GenreCardIconSize),
            )
        }
        Text(
            text = genre.value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(GenreCardLabelPadding),
        )
    }
}

private val GenreCardCoverSize = 72.dp

/** Whether genre tiles show album covers; provided by [SearchScreen]. */
private val LocalGenreCoverSource = androidx.compose.runtime.staticCompositionLocalOf<NavidromeRepository?> { null }

/** Album cover URLs per genre, kept for the app session so scrolling does not refetch. */
private object GenreCoverCache {
    val covers = java.util.concurrent.ConcurrentHashMap<String, List<String>>()
}

@Composable
private fun rememberGenreCovers(genre: String): List<String> {
    val repository = LocalGenreCoverSource.current ?: return emptyList()
    var covers by remember(genre) { mutableStateOf(GenreCoverCache.covers[genre].orEmpty()) }
    LaunchedEffect(genre) {
        if (GenreCoverCache.covers.containsKey(genre)) return@LaunchedEffect
        val urls = runCatching {
            withContext(Dispatchers.IO) {
                repository.getAlbumsByGenre(genre)
                    .mapNotNull { album -> repository.getCoverArtUrl(album.coverArt ?: album.id) }
                    .distinct()
                    .take(2)
            }
        }.getOrNull() ?: return@LaunchedEffect
        GenreCoverCache.covers[genre] = urls
        covers = urls
    }
    return covers
}

@Composable
private fun RecentSearchesHeader(onClearAll: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = 16.dp,
                end = SoundnavSpacing.Md,
                top = SearchRecentSearchesHeaderTopPadding,
                bottom = SearchRecentSearchesHeaderBottomPadding,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.search_recent_searches),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = stringResource(R.string.search_clear_all),
            style = MaterialTheme.typography.labelLarge,
            color = SoundnavPurpleLight,
            modifier = Modifier
                .clickable(onClick = onClearAll)
                .padding(SoundnavSpacing.Sm),
        )
    }
}

@Composable
private fun RecentSearchesExpandToggle(
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    Text(
        text = stringResource(
            if (expanded) R.string.audiobook_detail_show_less
            else R.string.audiobook_detail_show_more,
        ),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = SoundnavPurpleLight,
        modifier = Modifier
            .clickable(onClick = onToggle)
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
    )
}

@Composable
private fun RecentSearchRow(
    query: String,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(
                start = SoundnavSpacing.Md,
                end = SoundnavSpacing.Sm,
                top = SearchRecentSearchRowVerticalPadding,
                bottom = SearchRecentSearchRowVerticalPadding,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Default.History,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = SoundnavSpacing.Md),
        )
        Text(
            text = query,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
        IconButton(onClick = onRemove, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(R.string.search_remove_recent),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
)
@Composable
private fun SearchSongRow(
    song: Song,
    coverArtUrl: String?,
    isCurrent: Boolean,
    isPlaying: Boolean,
    selected: Boolean,
    selectionMode: Boolean,
    downloaded: Boolean,
    downloadProgress: Float? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onOverflow: () -> Unit,
) {
    SoundnavMediaListRow(
        title = song.displayTitle,
        subtitle = listOfNotNull(song.artist, song.album).joinToString(" · "),
        coverUrl = coverArtUrl,
        coverContentDescription = song.displayTitle,
        density = SoundnavListRowDensity.Search,
        isCurrent = isCurrent,
        isPlaying = isPlaying,
        selected = selected,
        selectionMode = selectionMode,
        showOfflineIndicator = true,
        downloaded = downloaded,
        downloadProgress = downloadProgress,
        onOverflow = onOverflow,
        onClick = onClick,
        onLongClick = onLongClick,
    )
}

@Composable
private fun SearchSectionHeader(
    title: String,
    browseSection: Boolean = false,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(
            start = 16.dp,
            end = SoundnavSpacing.Md,
            top = if (browseSection) SearchBrowseSectionHeaderTopPadding else SoundnavSpacing.Md,
            bottom = if (browseSection) SearchBrowseSectionHeaderBottomPadding else SoundnavSpacing.Sm,
        ),
    )
}

@Composable
fun SearchTopBarField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    autoFocus: Boolean = false,
    onAutoFocusConsumed: () -> Unit = {},
    style: se.soundnav.app.data.local.SearchFieldStyle? = null,
    onSearch: () -> Unit = {},
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(autoFocus) {
        if (autoFocus) {
            // Consume immediately so recompositions / sheet overlays don't refocus.
            onAutoFocusConsumed()
            delay(50)
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    SoundnavSearchField(
        query = query,
        onQueryChange = onQueryChange,
        placeholder = stringResource(R.string.search_placeholder),
        focusRequester = focusRequester,
        modifier = modifier.fillMaxHeight(),
        style = style,
        onSearch = {
            keyboardController?.hide()
            onSearch()
        },
    )
}

@Composable
private fun SearchSourceStatus(title: String, loading: Boolean, error: String?, saved: Boolean, onRetry: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SearchSectionHeader(title)
        if (loading || error != null || saved) Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (loading) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            if (saved) Text(stringResource(R.string.search_saved_results), style = MaterialTheme.typography.bodySmall)
            if (error != null) {
                Text(error, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = onRetry) { Text(stringResource(R.string.common_retry)) }
            }
        }
    }
}

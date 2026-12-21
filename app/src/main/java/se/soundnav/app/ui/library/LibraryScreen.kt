package se.soundnav.app.ui.library

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import se.soundnav.app.AppContainer
import se.soundnav.app.R
import se.soundnav.app.data.network.model.Album
import se.soundnav.app.data.network.model.Artist
import se.soundnav.app.data.network.model.Playlist
import se.soundnav.app.data.network.model.Song
import se.soundnav.app.ui.common.rememberMusicExclusions
import se.soundnav.app.ui.common.ErrorStateContent
import se.soundnav.app.ui.common.FilterClearPill
import se.soundnav.app.ui.common.FilterSelectionPill
import se.soundnav.app.ui.common.LibrarySkeletonListPlaceholder
import se.soundnav.app.ui.common.AlphabetScrollbar
import se.soundnav.app.ui.common.LibraryBannerRow
import se.soundnav.app.ui.common.LibraryCoverGrid
import se.soundnav.app.ui.common.LibraryCoverItem
import se.soundnav.app.ui.common.LibraryToolbarRow
import se.soundnav.app.ui.common.LocalSoundnavHaptics
import se.soundnav.app.ui.common.buildScrollSections
import se.soundnav.app.ui.common.filterAlbumsBySecondary
import se.soundnav.app.ui.common.filterSongsBySecondary
import se.soundnav.app.ui.common.musicSecondaryFiltersForFilter
import se.soundnav.app.ui.common.musicSortOrdersForFilter
import se.soundnav.app.ui.common.parseAddedTimestamp
import se.soundnav.app.ui.common.secondaryFilterValuesForAlbums
import se.soundnav.app.ui.common.secondaryFilterValuesForSongs
import se.soundnav.app.ui.common.sortAlbums
import se.soundnav.app.ui.common.sortArtists
import se.soundnav.app.ui.common.sortPlaylists
import se.soundnav.app.ui.common.sortSongs
import se.soundnav.app.data.local.LibrarySecondaryFilterType
import se.soundnav.app.data.local.LibrarySortOrder
import se.soundnav.app.data.local.LibraryViewMode
import se.soundnav.app.ui.common.SoundnavSearchField
import se.soundnav.app.ui.common.soundnavSearchFieldHeight
import se.soundnav.app.ui.common.PullSearchHintOverlay
import se.soundnav.app.ui.common.ReportActiveScrollToTop
import se.soundnav.app.ui.common.rememberDismissKeyboard
import se.soundnav.app.data.offline.OfflineSongInfo
import se.soundnav.app.ui.common.OverflowTarget
import se.soundnav.app.ui.common.SoundnavListRowDivider
import se.soundnav.app.ui.common.SoundnavMediaListRow
import se.soundnav.app.ui.common.albumsCountLabel
import se.soundnav.app.ui.common.songsCountLabel
import se.soundnav.app.ui.player.LocalMiniPlayerOverlap
import se.soundnav.app.ui.theme.DarkGray
import se.soundnav.app.ui.theme.SoundnavPurple
import se.soundnav.app.ui.theme.SoundnavPurpleLight
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.text.Collator
import java.util.Locale

private sealed interface LibraryListItem {
    val key: String
    val sortName: String
}

private data class PlaylistListItem(val playlist: Playlist) : LibraryListItem {
    override val key = "playlist:${playlist.id}"
    override val sortName = playlist.name
}

private data class SongListItem(val song: Song) : LibraryListItem {
    override val key = "song:${song.id}"
    override val sortName = song.displayTitle
}

private data class AlbumListItem(val album: Album) : LibraryListItem {
    override val key = "album:${album.id}"
    override val sortName = album.displayTitle
}

private data class ArtistListItem(val artist: Artist) : LibraryListItem {
    override val key = "artist:${artist.id}"
    override val sortName = artist.name
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(
    container: AppContainer,
    onPlaylistSelected: (Playlist) -> Unit,
    onSongSelected: (List<Song>, Int, String) -> Unit,
    onAlbumSelected: (Album) -> Unit,
    onArtistSelected: (Artist) -> Unit,
    onOverflow: (OverflowTarget) -> Unit,
    currentTrackId: String? = null,
    isPlaying: Boolean = false,
    viewModel: LibraryViewModel = viewModel(factory = LibraryViewModelFactory(container)),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val exclusions = rememberMusicExclusions(container)
    val visibleSongs = remember(uiState.displayedSongs, exclusions) { uiState.displayedSongs.filterNot(exclusions::hides) }
    val visibleAlbums = remember(uiState.displayedAlbums, exclusions) { uiState.displayedAlbums.filterNot(exclusions::hides) }
    val visibleArtists = remember(uiState.displayedArtists, exclusions) { uiState.displayedArtists.filterNot(exclusions::hides) }
    val offlineState by container.offlineLibrary.state.collectAsStateWithLifecycle()
    val repository = container.repository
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

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    LaunchedEffect(searchPinned) {
        if (searchPinned) {
            searchReveal = 1f
        }
    }

    LaunchedEffect(contentAtTop, contentScrollInProgress) {
        when {
            !contentAtTop -> searchRevealArmed = false
            !contentScrollInProgress -> searchRevealArmed = true
        }
    }

    val appPrefs = container.appPreferenceStore
    var showPullSearchHint by remember {
        mutableStateOf(!appPrefs.isMusicPullSearchHintShown())
    }
    fun dismissPullSearchHint() {
        if (showPullSearchHint) {
            showPullSearchHint = false
            appPrefs.setMusicPullSearchHintShown(true)
        }
    }
    LaunchedEffect(searchReveal, searchPinned) {
        if (searchReveal >= 0.5f || searchPinned) {
            dismissPullSearchHint()
        }
    }
    val pullSearchHintVisible = showPullSearchHint &&
        !searchPinned &&
        searchReveal < 0.05f &&
        contentAtTop

    BackHandler(enabled = uiState.isSelectionMode) {
        viewModel.clearSelection()
    }

    BackHandler(enabled = searchPinned && !uiState.isSelectionMode) {
        viewModel.clearSearchQuery()
        searchFocused = false
        focusManager.clearFocus()
        searchReveal = 0f
    }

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
                    if (next == 0f) {
                        focusManager.clearFocus()
                    }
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
                if (searchReveal == 0f) {
                    focusManager.clearFocus()
                }
                return Velocity.Zero
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection),
    ) {
        LibraryPullSearchBar(
            query = uiState.searchQuery,
            reveal = searchReveal,
            activeFilter = uiState.filter,
            focusRequester = searchFocusRequester,
            onQueryChange = viewModel::updateSearchQuery,
            onClear = {
                viewModel.clearSearchQuery()
                if (!searchFocused) {
                    searchReveal = 0f
                }
            },
            onFocusChanged = { focused ->
                searchFocused = focused
                if (focused) {
                    searchReveal = 1f
                }
            },
        )

        LibraryFilterPills(
            selected = uiState.filter,
            onSelect = viewModel::selectFilter,
            onClear = viewModel::clearFilter,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )

        LibraryToolbarRow(
            viewMode = uiState.viewMode,
            sortOrder = uiState.sortOrder,
            availableSortOrders = musicSortOrdersForFilter(uiState.filter),
            secondaryFilterType = uiState.secondaryFilterType,
            secondaryFilterValue = uiState.secondaryFilterValue,
            availableSecondaryFilters = musicSecondaryFiltersForFilter(uiState.filter),
            secondaryFilterValuesFor = { type ->
                val hiddenGenres = container.musicPreferenceStore.getHiddenGenres()
                when (uiState.filter) {
                    null, LibraryFilter.Songs -> {
                        val values = secondaryFilterValuesForSongs(visibleSongs, type)
                        if (
                            hiddenGenres.isNotEmpty() &&
                            (type == LibrarySecondaryFilterType.GENRE || type == LibrarySecondaryFilterType.TAG)
                        ) {
                            values.filter { it.trim().lowercase() !in hiddenGenres && !exclusions.hidesGenre(it) }
                        } else {
                            values
                        }
                    }
                    LibraryFilter.Albums ->
                        secondaryFilterValuesForAlbums(visibleAlbums, type)
                    else -> emptyList()
                }
            },
            onViewModeChange = viewModel::setViewMode,
            onSortOrderChange = viewModel::setSortOrder,
            onSecondaryFilterChange = viewModel::setSecondaryFilter,
            modifier = Modifier.fillMaxWidth(),
        )

        Box(modifier = Modifier.fillMaxSize()) {
            when {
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
                    val playingFromSongs = stringResource(R.string.library_playing_songs)
                    val downloadedOnly = uiState.sourceMode == LibrarySourceMode.Downloaded
                    val alphabeticalCollator = remember {
                        Collator.getInstance(Locale.getDefault()).apply {
                            strength = Collator.PRIMARY
                        }
                    }
                    val downloadedMetas = remember(offlineState.songIds) {
                        container.offlineLibrary.downloadedSongs()
                    }
                    val playlists = (if (downloadedOnly) {
                        uiState.displayedPlaylists.filter { it.id in uiState.playlistsWithDownloads }
                    } else {
                        uiState.displayedPlaylists
                    }).let { sortPlaylists(it, uiState.sortOrder, alphabeticalCollator) }
                    val songs = filterSongsBySecondary(
                        if (downloadedOnly) {
                            visibleSongs.filter { it.id in offlineState.songIds }
                        } else {
                            visibleSongs
                        },
                        uiState.secondaryFilterType,
                        uiState.secondaryFilterValue,
                    ).let { sortSongs(it, uiState.sortOrder, alphabeticalCollator) }
                    val albums = filterAlbumsBySecondary(
                        if (downloadedOnly) {
                            visibleAlbums.filter { album ->
                                downloadedMetas.any { meta ->
                                    metaMatchesAlbum(meta, album)
                                }
                            }
                        } else {
                            visibleAlbums
                        },
                        uiState.secondaryFilterType,
                        uiState.secondaryFilterValue,
                    ).let { sortAlbums(it, uiState.sortOrder, alphabeticalCollator) }
                    val artists = (if (downloadedOnly) {
                        visibleArtists.filter { artist ->
                            downloadedMetas.any { meta ->
                                !meta.artist.isNullOrBlank() &&
                                    meta.artist.equals(artist.name, ignoreCase = true)
                            }
                        }
                    } else {
                        visibleArtists
                    }).let { list ->
                        val type = uiState.secondaryFilterType
                        val value = uiState.secondaryFilterValue
                        if (type == LibrarySecondaryFilterType.ARTIST && !value.isNullOrBlank()) {
                            list.filter { it.name.equals(value, ignoreCase = true) }
                        } else {
                            list
                        }
                    }.let { sortArtists(it, uiState.sortOrder, alphabeticalCollator) }
                    val allItems = remember(
                        playlists,
                        songs,
                        albums,
                        artists,
                        uiState.sortOrder,
                        uiState.secondaryFilterType,
                    ) {
                        val mixed = when (uiState.secondaryFilterType) {
                            null -> playlists.map(::PlaylistListItem) +
                                songs.map(::SongListItem) +
                                albums.map(::AlbumListItem) +
                                artists.map(::ArtistListItem)
                            LibrarySecondaryFilterType.ARTIST ->
                                songs.map(::SongListItem) +
                                    albums.map(::AlbumListItem) +
                                    artists.map(::ArtistListItem)
                            LibrarySecondaryFilterType.ALBUM ->
                                songs.map(::SongListItem) + albums.map(::AlbumListItem)
                            LibrarySecondaryFilterType.GENRE,
                            LibrarySecondaryFilterType.TAG,
                            -> songs.map(::SongListItem)
                            else -> songs.map(::SongListItem) +
                                albums.map(::AlbumListItem) +
                                artists.map(::ArtistListItem)
                        }
                        when (uiState.sortOrder) {
                            LibrarySortOrder.NAME ->
                                mixed.sortedWith(compareBy(alphabeticalCollator) { it.sortName })
                            LibrarySortOrder.AUTHOR ->
                                mixed.sortedWith(
                                    compareBy(alphabeticalCollator) { item: LibraryListItem ->
                                        when (item) {
                                            is SongListItem -> item.song.artist.orEmpty()
                                            is AlbumListItem -> item.album.artist.orEmpty()
                                            is ArtistListItem -> item.artist.name
                                            else -> item.sortName
                                        }
                                    }.thenBy(alphabeticalCollator) { it.sortName },
                                )
                            LibrarySortOrder.ADDED ->
                                mixed.sortedWith(
                                    compareByDescending<LibraryListItem> { item ->
                                        when (item) {
                                            is PlaylistListItem ->
                                                parseAddedTimestamp(item.playlist.created) ?: 0L
                                            is SongListItem ->
                                                parseAddedTimestamp(item.song.created) ?: 0L
                                            is AlbumListItem ->
                                                parseAddedTimestamp(item.album.created) ?: 0L
                                            else -> 0L
                                        }
                                    }.thenBy(alphabeticalCollator) { it.sortName },
                                )
                            LibrarySortOrder.YEAR ->
                                mixed.sortedWith(
                                    compareByDescending<LibraryListItem> { item ->
                                        when (item) {
                                            is SongListItem -> item.song.year ?: Int.MIN_VALUE
                                            is AlbumListItem -> item.album.year ?: Int.MIN_VALUE
                                            else -> Int.MIN_VALUE
                                        }
                                    }.thenBy(alphabeticalCollator) { it.sortName },
                                )
                            LibrarySortOrder.SIZE ->
                                mixed.sortedWith(
                                    compareByDescending<LibraryListItem> { item ->
                                        when (item) {
                                            is SongListItem -> item.song.size ?: Long.MIN_VALUE
                                            else -> Long.MIN_VALUE
                                        }
                                    }.thenBy(alphabeticalCollator) { it.sortName },
                                )
                            LibrarySortOrder.DURATION ->
                                mixed.sortedWith(
                                    compareByDescending<LibraryListItem> { item ->
                                        when (item) {
                                            is SongListItem -> item.song.duration ?: Int.MIN_VALUE
                                            else -> Int.MIN_VALUE
                                        }
                                    }.thenBy(alphabeticalCollator) { it.sortName },
                                )
                            LibrarySortOrder.PROGRESS ->
                                mixed.sortedWith(compareBy(alphabeticalCollator) { it.sortName })
                        }
                    }
                    val isEmpty = when (uiState.filter) {
                        null -> allItems.isEmpty()
                        LibraryFilter.Playlists -> playlists.isEmpty()
                        LibraryFilter.Songs -> songs.isEmpty()
                        LibraryFilter.Albums -> albums.isEmpty()
                        LibraryFilter.Artists -> artists.isEmpty()
                    }
                    val searching = uiState.searchQuery.isNotBlank()
                    AnimatedContent(
                        targetState = Triple(uiState.filter, uiState.searchQuery, uiState.sourceMode),
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "libraryContentTransition",
                    ) {
                        if (downloadedOnly && uiState.isResolvingDownloads &&
                            uiState.filter == LibraryFilter.Playlists &&
                            playlists.isEmpty() &&
                            !uiState.hasLoadedContent
                        ) {
                            LibrarySkeletonListPlaceholder(modifier = Modifier.fillMaxWidth())
                        } else {
                    val scrollbarSections = remember(
                        uiState.filter,
                        uiState.sortOrder,
                        allItems,
                        playlists,
                        songs,
                        albums,
                        artists,
                    ) {
                        when (uiState.filter) {
                            null -> buildScrollSections(
                                sortOrder = uiState.sortOrder,
                                itemLabels = allItems.map { it.sortName },
                                addedTimestamps = allItems.map { item ->
                                    when (item) {
                                        is PlaylistListItem -> parseAddedTimestamp(item.playlist.created)
                                        is SongListItem -> parseAddedTimestamp(item.song.created)
                                        is AlbumListItem -> parseAddedTimestamp(item.album.created)
                                        else -> null
                                    }
                                },
                                years = allItems.map { item ->
                                    when (item) {
                                        is SongListItem -> item.song.year
                                        is AlbumListItem -> item.album.year
                                        else -> null
                                    }
                                },
                            )
                            LibraryFilter.Playlists -> buildScrollSections(
                                sortOrder = uiState.sortOrder,
                                itemLabels = playlists.map { it.name },
                                addedTimestamps = playlists.map { parseAddedTimestamp(it.created) },
                            )
                            LibraryFilter.Songs -> buildScrollSections(
                                sortOrder = uiState.sortOrder,
                                itemLabels = songs.map { it.displayTitle },
                                addedTimestamps = songs.map { parseAddedTimestamp(it.created) },
                                years = songs.map { it.year },
                            )
                            LibraryFilter.Albums -> buildScrollSections(
                                sortOrder = uiState.sortOrder,
                                itemLabels = albums.map { it.displayTitle },
                                addedTimestamps = albums.map { parseAddedTimestamp(it.created) },
                                years = albums.map { it.year },
                            )
                            LibraryFilter.Artists -> buildScrollSections(
                                sortOrder = uiState.sortOrder,
                                itemLabels = artists.map { it.name },
                            )
                        }
                    }
                    val useListLayout = uiState.viewMode == LibraryViewMode.LIST
                    val coverItems = remember(
                        uiState.filter,
                        uiState.viewMode,
                        allItems,
                        playlists,
                        songs,
                        albums,
                        artists,
                    ) {
                        if (uiState.viewMode != LibraryViewMode.COVERS) {
                            emptyList()
                        } else {
                            when (uiState.filter) {
                                null -> allItems.map { item ->
                                    when (item) {
                                        is PlaylistListItem -> LibraryCoverItem(
                                            key = item.key,
                                            title = item.playlist.name,
                                            coverUrl = runCatching {
                                                repository.getCoverArtUrl(
                                                    item.playlist.coverArt ?: item.playlist.id,
                                                )
                                            }.getOrNull(),
                                            onClick = { onPlaylistSelected(item.playlist) },
                                        )
                                        is SongListItem -> LibraryCoverItem(
                                            key = item.key,
                                            title = item.song.displayTitle,
                                            subtitle = item.song.artist,
                                            coverUrl = runCatching {
                                                repository.preferredSongCoverUrl(item.song)
                                            }.getOrNull(),
                                            onClick = {
                                                dismissKeyboard()
                                                onSongSelected(
                                                    songs,
                                                    songs.indexOf(item.song),
                                                    playingFromSongs,
                                                )
                                            },
                                        )
                                        is AlbumListItem -> LibraryCoverItem(
                                            key = item.key,
                                            title = item.album.displayTitle,
                                            subtitle = item.album.artist,
                                            coverUrl = runCatching {
                                                repository.getCoverArtUrl(
                                                    item.album.coverArt ?: item.album.id,
                                                )
                                            }.getOrNull(),
                                            onClick = { onAlbumSelected(item.album) },
                                        )
                                        is ArtistListItem -> LibraryCoverItem(
                                            key = item.key,
                                            title = item.artist.name,
                                            coverUrl = runCatching {
                                                repository.getCoverArtUrl(
                                                    item.artist.coverArt ?: item.artist.id,
                                                )
                                            }.getOrNull(),
                                            onClick = { onArtistSelected(item.artist) },
                                        )
                                    }
                                }
                                LibraryFilter.Songs -> songs.map { song ->
                                    LibraryCoverItem(
                                        key = song.id,
                                        title = song.displayTitle,
                                        subtitle = song.artist,
                                        coverUrl = runCatching {
                                            repository.preferredSongCoverUrl(song)
                                        }.getOrNull(),
                                        onClick = {
                                            dismissKeyboard()
                                            onSongSelected(songs, songs.indexOf(song), playingFromSongs)
                                        },
                                    )
                                }
                                LibraryFilter.Albums -> albums.map { album ->
                                    LibraryCoverItem(
                                        key = album.id,
                                        title = album.displayTitle,
                                        subtitle = album.artist,
                                        coverUrl = runCatching {
                                            repository.getCoverArtUrl(album.coverArt ?: album.id)
                                        }.getOrNull(),
                                        onClick = { onAlbumSelected(album) },
                                    )
                                }
                                LibraryFilter.Artists -> artists.map { artist ->
                                    LibraryCoverItem(
                                        key = artist.id,
                                        title = artist.name,
                                        coverUrl = runCatching {
                                            repository.getCoverArtUrl(artist.coverArt ?: artist.id)
                                        }.getOrNull(),
                                        onClick = { onArtistSelected(artist) },
                                    )
                                }
                                LibraryFilter.Playlists -> playlists.map { playlist ->
                                    LibraryCoverItem(
                                        key = playlist.id,
                                        title = playlist.name,
                                        coverUrl = runCatching {
                                            repository.getCoverArtUrl(playlist.coverArt ?: playlist.id)
                                        }.getOrNull(),
                                        onClick = { onPlaylistSelected(playlist) },
                                    )
                                }
                            }
                        }
                    }
                    Box(modifier = Modifier.fillMaxSize()) {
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
                                            is PlaylistListItem -> LibraryBannerRow(
                                                item = LibraryCoverItem(
                                                    key = item.key,
                                                    title = item.playlist.name,
                                                    coverUrl = runCatching {
                                                        repository.getCoverArtUrl(
                                                            item.playlist.coverArt ?: item.playlist.id,
                                                        )
                                                    }.getOrNull(),
                                                    onClick = { onPlaylistSelected(item.playlist) },
                                                ),
                                            )
                                            is SongListItem -> LibraryBannerRow(
                                                item = LibraryCoverItem(
                                                    key = item.key,
                                                    title = item.song.displayTitle,
                                                    subtitle = listOfNotNull(
                                                        item.song.artist,
                                                        item.song.album,
                                                    ).joinToString(" · "),
                                                    coverUrl = runCatching {
                                                        repository.preferredSongCoverUrl(item.song)
                                                    }.getOrNull(),
                                                    onClick = {
                                                        dismissKeyboard()
                                                        onSongSelected(
                                                            songs,
                                                            songs.indexOf(item.song),
                                                            playingFromSongs,
                                                        )
                                                    },
                                                ),
                                            )
                                            is AlbumListItem -> LibraryBannerRow(
                                                item = LibraryCoverItem(
                                                    key = item.key,
                                                    title = item.album.displayTitle,
                                                    subtitle = item.album.artist,
                                                    coverUrl = runCatching {
                                                        repository.getCoverArtUrl(
                                                            item.album.coverArt ?: item.album.id,
                                                        )
                                                    }.getOrNull(),
                                                    onClick = { onAlbumSelected(item.album) },
                                                ),
                                            )
                                            is ArtistListItem -> LibraryBannerRow(
                                                item = LibraryCoverItem(
                                                    key = item.key,
                                                    title = item.artist.name,
                                                    coverUrl = runCatching {
                                                        repository.getCoverArtUrl(
                                                            item.artist.coverArt ?: item.artist.id,
                                                        )
                                                    }.getOrNull(),
                                                    onClick = { onArtistSelected(item.artist) },
                                                ),
                                            )
                                        }
                                    }
                                    LibraryFilter.Songs -> itemsIndexed(songs, key = { _, it -> it.id }) { _, song ->
                                        LibraryBannerRow(
                                            item = LibraryCoverItem(
                                                key = song.id,
                                                title = song.displayTitle,
                                                subtitle = listOfNotNull(song.artist, song.album).joinToString(" · "),
                                                coverUrl = runCatching {
                                                    repository.preferredSongCoverUrl(song)
                                                }.getOrNull(),
                                                onClick = {
                                                    dismissKeyboard()
                                                    onSongSelected(songs, songs.indexOf(song), playingFromSongs)
                                                },
                                            ),
                                        )
                                    }
                                    LibraryFilter.Albums -> itemsIndexed(albums, key = { _, it -> it.id }) { _, album ->
                                        LibraryBannerRow(
                                            item = LibraryCoverItem(
                                                key = album.id,
                                                title = album.displayTitle,
                                                subtitle = album.artist,
                                                coverUrl = runCatching {
                                                    repository.getCoverArtUrl(album.coverArt ?: album.id)
                                                }.getOrNull(),
                                                onClick = { onAlbumSelected(album) },
                                            ),
                                        )
                                    }
                                    LibraryFilter.Artists -> itemsIndexed(artists, key = { _, it -> it.id }) { _, artist ->
                                        LibraryBannerRow(
                                            item = LibraryCoverItem(
                                                key = artist.id,
                                                title = artist.name,
                                                coverUrl = runCatching {
                                                    repository.getCoverArtUrl(artist.coverArt ?: artist.id)
                                                }.getOrNull(),
                                                onClick = { onArtistSelected(artist) },
                                            ),
                                        )
                                    }
                                    LibraryFilter.Playlists -> itemsIndexed(playlists, key = { _, it -> it.id }) { _, playlist ->
                                        LibraryBannerRow(
                                            item = LibraryCoverItem(
                                                key = playlist.id,
                                                title = playlist.name,
                                                coverUrl = runCatching {
                                                    repository.getCoverArtUrl(playlist.coverArt ?: playlist.id)
                                                }.getOrNull(),
                                                onClick = { onPlaylistSelected(playlist) },
                                            ),
                                        )
                                    }
                                }
                            }
                            AlphabetScrollbar(
                                listState = listState,
                                sections = scrollbarSections,
                                modifier = Modifier.align(Alignment.CenterEnd),
                            )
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
                            item(key = "library-empty") {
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
                                                downloadedOnly -> R.string.library_empty_downloads
                                                uiState.filter == LibraryFilter.Playlists ->
                                                    R.string.library_empty
                                                uiState.filter == LibraryFilter.Songs ->
                                                    R.string.library_empty_songs
                                                uiState.filter == LibraryFilter.Albums ->
                                                    R.string.library_empty_albums
                                                uiState.filter == LibraryFilter.Artists ->
                                                    R.string.library_empty_artists
                                                else -> R.string.library_empty
                                            },
                                        ),
                                        modifier = if (!searching && !downloadedOnly) {
                                            Modifier.clickable { viewModel.refresh() }
                                        } else {
                                            Modifier
                                        },
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        } else if (uiState.filter == null) {
                            itemsIndexed(allItems, key = { _, item -> item.key }) { index, item ->
                                when (item) {
                                    is PlaylistListItem -> {
                                        val playlist = item.playlist
                                        val selected = playlist.id in uiState.selectedIds
                                        val coverUrl = remember(playlist.coverArt, playlist.id) {
                                            runCatching {
                                                repository.getCoverArtUrl(playlist.coverArt ?: playlist.id)
                                            }.getOrNull()
                                        }
                                        PlaylistCard(
                                            playlist = playlist,
                                            coverArtUrl = coverUrl,
                                            selected = selected,
                                            selectionMode =
                                                uiState.selectionFilter == LibraryFilter.Playlists,
                                            downloaded = playlist.id in offlineState.playlistIds,
                                            downloadProgress = offlineState.playlistProgress[playlist.id],
                                            onClick = {
                                                if (uiState.isSelectionMode) {
                                                    viewModel.toggleSelection(
                                                        playlist.id,
                                                        LibraryFilter.Playlists,
                                                    )
                                                } else {
                                                    onPlaylistSelected(playlist)
                                                }
                                            },
                                            onLongClick = {
                                                if (uiState.isSelectionMode) {
                                                    viewModel.toggleSelection(
                                                        playlist.id,
                                                        LibraryFilter.Playlists,
                                                    )
                                                } else {
                                                    viewModel.startSelection(
                                                        playlist.id,
                                                        LibraryFilter.Playlists,
                                                    )
                                                }
                                            },
                                            onOverflow = {
                                                onOverflow(OverflowTarget.PlaylistItem(playlist))
                                            },
                                        )
                                    }
                                    is SongListItem -> {
                                        val song = item.song
                                        val coverUrl by produceState(
                                            initialValue = runCatching {
                                                repository.preferredSongCoverUrl(song)
                                            }.getOrNull(),
                                            key1 = song.id,
                                            key2 = song.coverArt,
                                        ) {
                                            value = runCatching { repository.resolveSongCoverUrl(song) }.getOrNull()
                                        }
                                        LibrarySongRow(
                                            song = song,
                                            coverArtUrl = coverUrl,
                                            isCurrent = song.id == currentTrackId,
                                            isPlaying = isPlaying,
                                            selected = song.id in uiState.selectedIds,
                                            selectionMode =
                                                uiState.selectionFilter == LibraryFilter.Songs,
                                            downloaded = song.id in offlineState.songIds,
                                            downloadProgress = offlineState.songProgress[song.id],
                                            onClick = {
                                                if (uiState.isSelectionMode) {
                                                    viewModel.toggleSelection(
                                                        song.id,
                                                        LibraryFilter.Songs,
                                                    )
                                                } else {
                                                    dismissKeyboard()
                                                    onSongSelected(
                                                        songs,
                                                        songs.indexOf(song),
                                                        playingFromSongs,
                                                    )
                                                }
                                            },
                                            onLongClick = {
                                                if (uiState.isSelectionMode) {
                                                    viewModel.toggleSelection(
                                                        song.id,
                                                        LibraryFilter.Songs,
                                                    )
                                                } else {
                                                    viewModel.startSelection(
                                                        song.id,
                                                        LibraryFilter.Songs,
                                                    )
                                                }
                                            },
                                            onOverflow = {
                                                onOverflow(OverflowTarget.SongItem(song))
                                            },
                                        )
                                    }
                                    is AlbumListItem -> {
                                        val album = item.album
                                        val coverUrl = remember(album.coverArt, album.id) {
                                            runCatching {
                                                repository.getCoverArtUrl(album.coverArt ?: album.id)
                                            }.getOrNull()
                                        }
                                        LibraryAlbumRow(
                                            album = album,
                                            coverArtUrl = coverUrl,
                                            onClick = { onAlbumSelected(album) },
                                            onOverflow = {
                                                onOverflow(OverflowTarget.AlbumItem(album))
                                            },
                                        )
                                    }
                                    is ArtistListItem -> {
                                        val artist = item.artist
                                        val coverUrl = remember(artist.coverArt, artist.id) {
                                            runCatching {
                                                repository.getCoverArtUrl(artist.coverArt ?: artist.id)
                                            }.getOrNull()
                                        }
                                        LibraryArtistRow(
                                            artist = artist,
                                            coverArtUrl = coverUrl,
                                            onClick = { onArtistSelected(artist) },
                                            onOverflow = {
                                                onOverflow(OverflowTarget.ArtistItem(artist))
                                            },
                                        )
                                    }
                                }
                                if (index < allItems.lastIndex) {
                                    LibraryRowDivider()
                                }
                            }
                        } else {
                            if (uiState.filter == LibraryFilter.Playlists) {
                                    itemsIndexed(playlists, key = { _, it -> it.id }) { index, playlist ->
                                        val selected = playlist.id in uiState.selectedIds
                                        val coverUrl = remember(playlist.coverArt, playlist.id) {
                                            runCatching {
                                                repository.getCoverArtUrl(playlist.coverArt ?: playlist.id)
                                            }.getOrNull()
                                        }
                                        PlaylistCard(
                                            playlist = playlist,
                                            coverArtUrl = coverUrl,
                                            selected = selected,
                                            selectionMode =
                                                uiState.selectionFilter == LibraryFilter.Playlists,
                                        downloaded = playlist.id in offlineState.playlistIds,
                                        downloadProgress = offlineState.playlistProgress[playlist.id],
                                        onClick = {
                                                if (uiState.isSelectionMode) {
                                                    viewModel.toggleSelection(
                                                        playlist.id,
                                                        LibraryFilter.Playlists,
                                                    )
                                                } else {
                                                    onPlaylistSelected(playlist)
                                                }
                                            },
                                            onLongClick = {
                                                if (uiState.isSelectionMode) {
                                                    viewModel.toggleSelection(
                                                        playlist.id,
                                                        LibraryFilter.Playlists,
                                                    )
                                                } else {
                                                    viewModel.startSelection(
                                                        playlist.id,
                                                        LibraryFilter.Playlists,
                                                    )
                                                }
                                            },
                                            onOverflow = {
                                                onOverflow(OverflowTarget.PlaylistItem(playlist))
                                            },
                                        )
                                        if (index < playlists.lastIndex) {
                                            LibraryRowDivider()
                                        }
                                    }
                            }
                            if (uiState.filter == LibraryFilter.Songs) {
                                    itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                                        val coverUrl by produceState(
                                            initialValue = runCatching {
                                                repository.preferredSongCoverUrl(song)
                                            }.getOrNull(),
                                            key1 = song.id,
                                            key2 = song.coverArt,
                                        ) {
                                            value = runCatching { repository.resolveSongCoverUrl(song) }.getOrNull()
                                        }
                                        LibrarySongRow(
                                            song = song,
                                            coverArtUrl = coverUrl,
                                            isCurrent = song.id == currentTrackId,
                                            isPlaying = isPlaying,
                                            selected = song.id in uiState.selectedIds,
                                            selectionMode =
                                                uiState.selectionFilter == LibraryFilter.Songs,
                                            downloaded = song.id in offlineState.songIds,
                                            downloadProgress = offlineState.songProgress[song.id],
                                            onClick = {
                                                if (uiState.isSelectionMode) {
                                                    viewModel.toggleSelection(
                                                        song.id,
                                                        LibraryFilter.Songs,
                                                    )
                                                } else {
                                                    dismissKeyboard()
                                                    onSongSelected(songs, index, playingFromSongs)
                                                }
                                            },
                                            onLongClick = {
                                                if (uiState.isSelectionMode) {
                                                    viewModel.toggleSelection(
                                                        song.id,
                                                        LibraryFilter.Songs,
                                                    )
                                                } else {
                                                    viewModel.startSelection(
                                                        song.id,
                                                        LibraryFilter.Songs,
                                                    )
                                                }
                                            },
                                            onOverflow = {
                                                onOverflow(OverflowTarget.SongItem(song))
                                            },
                                        )
                                        if (index < songs.lastIndex) {
                                            LibraryRowDivider()
                                        }
                                    }
                            }
                            if (uiState.filter == LibraryFilter.Albums) {
                                    itemsIndexed(albums, key = { _, it -> it.id }) { index, album ->
                                        val coverUrl = remember(album.coverArt, album.id) {
                                            runCatching {
                                                repository.getCoverArtUrl(album.coverArt ?: album.id)
                                            }.getOrNull()
                                        }
                                        LibraryAlbumRow(
                                            album = album,
                                            coverArtUrl = coverUrl,
                                            onClick = { onAlbumSelected(album) },
                                            onOverflow = {
                                                onOverflow(OverflowTarget.AlbumItem(album))
                                            },
                                        )
                                        if (index < albums.lastIndex) {
                                            LibraryRowDivider()
                                        }
                                    }
                            }
                            if (uiState.filter == LibraryFilter.Artists) {
                                    itemsIndexed(artists, key = { _, it -> it.id }) { index, artist ->
                                        val coverUrl = remember(artist.coverArt, artist.id) {
                                            runCatching {
                                                repository.getCoverArtUrl(artist.coverArt ?: artist.id)
                                            }.getOrNull()
                                        }
                                        LibraryArtistRow(
                                            artist = artist,
                                            coverArtUrl = coverUrl,
                                            onClick = { onArtistSelected(artist) },
                                            onOverflow = {
                                                onOverflow(OverflowTarget.ArtistItem(artist))
                                            },
                                        )
                                        if (index < artists.lastIndex) {
                                            LibraryRowDivider()
                                        }
                                    }
                            }
                        }
                    }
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
                }
            }

            if (uiState.isDeleting) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = SoundnavPurpleLight,
                )
            }

            PullSearchHintOverlay(
                visible = pullSearchHintVisible &&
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
private fun LibraryPullSearchBar(
    query: String,
    reveal: Float,
    activeFilter: LibraryFilter?,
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
                    null -> R.string.library_search_all
                    LibraryFilter.Playlists -> R.string.library_search_playlists
                    LibraryFilter.Songs -> R.string.library_search_songs
                    LibraryFilter.Albums -> R.string.library_search_albums
                    LibraryFilter.Artists -> R.string.library_search_artists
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
private fun LibraryFilterPills(
    selected: LibraryFilter?,
    onSelect: (LibraryFilter) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalSoundnavHaptics.current
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .animateContentSize(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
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
        LibraryFilter.entries.forEach { filter ->
            AnimatedVisibility(
                visible = selected == null || selected == filter,
                enter = fadeIn() + expandHorizontally(expandFrom = Alignment.Start),
                exit = fadeOut() + shrinkHorizontally(shrinkTowards = Alignment.Start),
            ) {
                FilterSelectionPill(
                    label = stringResource(
                        when (filter) {
                            LibraryFilter.Playlists -> R.string.library_filter_playlists
                            LibraryFilter.Songs -> R.string.library_filter_songs
                            LibraryFilter.Albums -> R.string.library_filter_albums
                            LibraryFilter.Artists -> R.string.library_filter_artists
                        },
                    ),
                    selected = selected == filter,
                    onClick = {
                        haptics.perform(HapticFeedbackType.TextHandleMove)
                        onSelect(filter)
                    },
                )
            }
        }
    }
}

@Composable
private fun LibraryRowDivider() {
    SoundnavListRowDivider()
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlaylistCard(
    playlist: Playlist,
    coverArtUrl: String?,
    selected: Boolean,
    selectionMode: Boolean,
    downloaded: Boolean,
    downloadProgress: Float? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onOverflow: () -> Unit,
) {
    val meta = buildPlaylistMeta(playlist)

    SoundnavMediaListRow(
        title = playlist.name,
        subtitle = meta,
        titleStyle = MaterialTheme.typography.titleMedium,
        subtitleStyle = MaterialTheme.typography.bodyMedium,
        subtitleMaxLines = 2,
        coverUrl = coverArtUrl,
        coverContentDescription = playlist.name,
        extraLines = playlist.comment?.takeIf { it.isNotBlank() }?.let { comment ->
            {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = comment,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibrarySongRow(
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
private fun LibraryAlbumRow(
    album: Album,
    coverArtUrl: String?,
    onClick: () -> Unit,
    onOverflow: () -> Unit,
) {
    SoundnavMediaListRow(
        title = album.displayTitle,
        subtitle = buildString {
            album.artist?.takeIf { it.isNotBlank() }?.let { append(it) }
            if (album.songCount > 0) {
                if (isNotEmpty()) append(" · ")
                append(songsCountLabel(album.songCount))
            }
        },
        titleStyle = MaterialTheme.typography.titleMedium,
        subtitleStyle = MaterialTheme.typography.bodyMedium,
        coverUrl = coverArtUrl,
        coverContentDescription = album.displayTitle,
        onOverflow = onOverflow,
        onClick = onClick,
    )
}

@Composable
private fun LibraryArtistRow(
    artist: Artist,
    coverArtUrl: String?,
    onClick: () -> Unit,
    onOverflow: () -> Unit,
) {
    SoundnavMediaListRow(
        title = artist.name,
        subtitle = if (artist.albumCount > 0) {
            albumsCountLabel(artist.albumCount)
        } else {
            null
        },
        titleStyle = MaterialTheme.typography.titleMedium,
        subtitleStyle = MaterialTheme.typography.bodyMedium,
        coverUrl = coverArtUrl,
        coverContentDescription = artist.name,
        circularCover = true,
        onOverflow = onOverflow,
        onClick = onClick,
    )
}

@Composable
private fun buildPlaylistMeta(playlist: Playlist): String {
    val parts = mutableListOf<String>()
    parts += songsCountLabel(playlist.songCount)
    formatDuration(playlist.duration)?.let { parts += it }
    playlist.owner?.takeIf { it.isNotBlank() }?.let {
        parts += stringResource(R.string.library_owner, it)
    }
    formatPlaylistDate(playlist.changed ?: playlist.created)?.let {
        parts += stringResource(R.string.library_updated, it)
    }
    return parts.joinToString(" · ")
}

private fun formatDuration(totalSeconds: Int): String? {
    if (totalSeconds <= 0) return null
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    return when {
        hours > 0 -> "${hours}h ${minutes}m"
        minutes > 0 -> "${minutes} min"
        else -> "<1 min"
    }
}

private fun formatPlaylistDate(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    return runCatching {
        val instant = Instant.parse(raw)
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
            .withZone(ZoneId.systemDefault())
            .format(instant)
    }.getOrElse {
        // Navidrome sometimes returns "2024-01-15T12:00:00" without Z — take date part.
        raw.take(10).takeIf { it.length == 10 && it[4] == '-' }
    }
}

private fun metaMatchesAlbum(meta: OfflineSongInfo, album: Album): Boolean {
    if (!meta.album.isNullOrBlank() && meta.album.equals(album.name, ignoreCase = true)) {
        return true
    }
    if (meta.coverArt == album.id) return true
    val albumCover = album.coverArt
    return !albumCover.isNullOrBlank() && meta.coverArt == albumCover
}

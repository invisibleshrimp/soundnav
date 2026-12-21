package se.soundnav.app.ui.home

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.draw.shadow
import androidx.core.text.HtmlCompat
import se.soundnav.app.ui.common.rememberMusicExclusions
import se.soundnav.app.ui.theme.extractCoverAccentColor
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import se.soundnav.app.data.home.HomeFeed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.TextButton
import kotlinx.coroutines.launch
import se.soundnav.app.AppContainer
import se.soundnav.app.data.local.HomeContentFilter
import se.soundnav.app.data.local.HomeSectionId
import se.soundnav.app.data.local.HomeSectionEntry
import se.soundnav.app.data.local.HomeSectionLayout
import se.soundnav.app.R
import androidx.compose.foundation.lazy.LazyListScope
import se.soundnav.app.data.audiobookshelf.AbsBook
import se.soundnav.app.data.audiobookshelf.AbsBookDetail
import se.soundnav.app.data.audiobookshelf.AbsAuthor
import se.soundnav.app.data.audiobookshelf.AbsSeries
import se.soundnav.app.data.network.NavidromeRepository
import se.soundnav.app.data.network.model.Album
import se.soundnav.app.data.network.model.Song
import se.soundnav.app.ui.audiobooks.AudiobookProgress
import se.soundnav.app.ui.audiobooks.currentChapterAt
import se.soundnav.app.ui.audiobooks.currentPlaybackSeconds
import se.soundnav.app.ui.audiobooks.remainingTimeSeconds
import se.soundnav.app.ui.audiobooks.toRemainingDurationParts
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import se.soundnav.app.ui.common.CoverArtKind
import se.soundnav.app.ui.common.LocalSoundnavHaptics
import se.soundnav.app.ui.common.OverflowTarget
import se.soundnav.app.ui.common.booksCountLabel
import se.soundnav.app.ui.common.ErrorStateContent
import se.soundnav.app.ui.common.HomeSkeletonPlaceholder
import se.soundnav.app.ui.common.ReportScrollToTop
import se.soundnav.app.ui.common.SoundnavCoverImage
import se.soundnav.app.ui.common.SoundnavMediaListRow
import se.soundnav.app.ui.common.SoundnavListRowDensity
import se.soundnav.app.ui.common.rememberDismissKeyboard
import se.soundnav.app.ui.common.FinishedAudiobookBadge
import se.soundnav.app.ui.common.NowPlayingIndicator
import se.soundnav.app.ui.common.nowPlayingCoverBorder
import se.soundnav.app.ui.common.CarouselLayout
import se.soundnav.app.ui.common.CarouselWidthScope
import se.soundnav.app.ui.common.LocalCarouselCardWidth
import se.soundnav.app.ui.common.isAudiobookTrackForBook
import se.soundnav.app.ui.player.LocalMiniPlayerOverlap
import se.soundnav.app.ui.theme.LocalLibraryDensity
import se.soundnav.app.ui.theme.LocalSoundnavColors
import se.soundnav.app.ui.theme.OnSoundnavPurple
import se.soundnav.app.ui.theme.SoundnavRadii
import se.soundnav.app.ui.theme.SoundnavSpacing
import se.soundnav.app.ui.theme.SoundnavPurple
import se.soundnav.app.ui.theme.SoundnavPurpleLight
import se.soundnav.app.ui.theme.TextSecondary
import se.soundnav.app.ui.theme.continueCoverHeight
import se.soundnav.app.ui.theme.continueCoverWidth
import se.soundnav.app.ui.theme.resolvedCoverCornerRadius
import se.soundnav.app.ui.theme.resolvedHomeMediaCorner
import kotlin.math.roundToInt

private const val CompletedProgressThreshold = 0.995f

private fun HomeContentFilter.includes(id: HomeSectionId): Boolean = when (this) {
    HomeContentFilter.All -> true
    HomeContentFilter.Music -> !id.isAudiobookSection
    HomeContentFilter.Audiobooks -> id.isAudiobookSection
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    container: AppContainer,
    onSongSelected: (List<Song>, Int, String) -> Unit,
    contentFilter: HomeContentFilter,
    onAlbumSelected: (Album) -> Unit = {},
    onOpenPinnedSection: (HomeSectionEntry) -> Unit = {},
    onAudiobookSelected: (AbsBook) -> Unit = {},
    onPlayAudiobook: (AbsBook) -> Unit = {},
    onAudiobookSeriesSelected: (AbsSeries) -> Unit = {},
    onAudiobookAuthorSelected: (AbsAuthor) -> Unit = {},
    onOverflow: (OverflowTarget) -> Unit = {},
    onShowAll: (HomeSectionId) -> Unit = {},
    onMessage: (String) -> Unit = {},
    refreshToken: Int = 0,
    onRefreshAudiobooks: suspend () -> Unit = {},
    currentTrackId: String? = null,
    isPlaying: Boolean = false,
    isEditMode: Boolean = false,
) {
    val cacheScope = container.homeConnectionScope()
    var feed by remember(cacheScope) { mutableStateOf(container.homeFeedCacheStore.load(cacheScope) ?: HomeFeed()) }
    val exclusions = rememberMusicExclusions(container)
    val visibleFeed = remember(feed, exclusions) { feed.withMusicExclusions(exclusions) }
    var isLoading by remember(cacheScope) { mutableStateOf(feed.isEmpty) }
    var loadingSections by remember(cacheScope) { mutableStateOf(emptySet<HomeSectionId>()) }
    var failedSections by remember(cacheScope) { mutableStateOf(emptySet<HomeSectionId>()) }
    var showingSaved by remember(cacheScope) { mutableStateOf(!feed.isEmpty) }
    val loadMutex = remember(cacheScope) { Mutex() }
    val publishMutex = remember(cacheScope) { Mutex() }
    var isRefreshing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var sectionConfig by remember {
        mutableStateOf(container.homeSectionConfigStore.getConfig())
    }
    var pendingSections by remember { mutableStateOf(sectionConfig) }
    var pinRefresh by remember { mutableStateOf(0) }
    val playlistScope = container.homePlaylistScope()
    val seriesScope = container.homeSeriesScope()
    val sectionsForConnection = sectionConfig.filter { entry ->
        when (entry.id) {
            HomeSectionId.PinnedPlaylist -> playlistScope != null && entry.pin?.serverScope == playlistScope
            HomeSectionId.PinnedSeries -> seriesScope != null && entry.pin?.serverScope == seriesScope
            else -> true
        }
    }
    val hasVisiblePins = sectionsForConnection.any { it.visible && it.pin != null }
    var draggingSectionId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var sectionHeightsPx by remember { mutableStateOf<Map<String, Float>>(emptyMap()) }
    val density = LocalDensity.current
    val defaultSectionHeightPx = with(density) { HomeSectionEditHeaderHeight.toPx() }
    val scope = rememberCoroutineScope()
    val repository = container.repository
    val audiobooksRepository = container.audiobookshelfRepository
    val context = LocalContext.current
    val dismissKeyboard = rememberDismissKeyboard()
    val pullToRefreshState = rememberPullToRefreshState()
    val listState = rememberLazyListState()
    ReportScrollToTop(listState = listState)

    // The pull indicator only shows for a pull gesture; opening Home or other reloads refresh quietly.
    suspend fun loadHome(fullScreenSpinner: Boolean, only: HomeSectionId? = null, fromPull: Boolean = false) {
        // Refresh gestures and settings changes share one load; stale results cannot overwrite it.
        loadMutex.withLock {
            val visible = sectionConfig.filter { it.visible }.map { it.id }.toSet()
            val allRequests = homeSectionRequests(container, visible)
            feed = feed.retainSections(allRequests.keys).withLocalProgress(container.audiobookProgressStore)
            val requests = if (only == null) allRequests else allRequests.filterKeys { it == only }
            if (requests.isEmpty()) {
                isLoading = false
                errorMessage = if (!container.credentialsStore.hasCredentials() &&
                    !audiobooksRepository.hasConfiguredBackend()) context.getString(R.string.home_connect_server)
                    else if (feed.isEmpty) context.getString(R.string.home_empty) else null
                return@withLock
            }
            isLoading = fullScreenSpinner && feed.isEmpty
            isRefreshing = fromPull
            loadingSections = requests.keys
            failedSections = failedSections - requests.keys
            errorMessage = null
            try {
                refreshHomeSections(requests,
                    onSuccess = { id, update ->
                        publishMutex.withLock {
                            feed = update(feed)
                            loadingSections = loadingSections - id
                            isLoading = false
                            val snapshot = feed
                            withContext(Dispatchers.IO) { container.homeFeedCacheStore.save(cacheScope, snapshot) }
                        }
                    },
                    onFailure = { id ->
                        failedSections = failedSections + id
                        loadingSections = loadingSections - id
                        isLoading = false
                    },
                )
                showingSaved = failedSections.isNotEmpty()
                if (feed.isEmpty) errorMessage = context.getString(
                    if (failedSections.isNotEmpty()) R.string.error_load_home else R.string.home_empty)
            } catch (error: CancellationException) {
                throw error
            } finally {
                loadingSections = emptySet()
                isLoading = false
                isRefreshing = false
            }
        }
    }

    LaunchedEffect(cacheScope, refreshToken, exclusions) {
        sectionConfig = container.homeSectionConfigStore.getConfig()
        loadHome(fullScreenSpinner = feed.isEmpty)
    }
    fun moveSection(fromIndex: Int, toIndex: Int) {
        if (fromIndex == toIndex || fromIndex !in pendingSections.indices || toIndex !in pendingSections.indices) {
            return
        }
        val updated = pendingSections.toMutableList()
        val item = updated.removeAt(fromIndex)
        updated.add(toIndex, item)
        pendingSections = updated
    }

    fun sectionHeightPx(sectionId: String): Float {
        return sectionHeightsPx[sectionId] ?: defaultSectionHeightPx
    }

    fun handleSectionDrag(deltaY: Float) {
        val dragId = draggingSectionId ?: return
        dragOffsetY += deltaY
        var currentIndex = pendingSections.indexOfFirst { it.key == dragId }
        if (currentIndex < 0) return

        while (currentIndex < pendingSections.lastIndex) {
            val height = sectionHeightPx(dragId)
            if (dragOffsetY <= height / 2f) break
            moveSection(currentIndex, currentIndex + 1)
            dragOffsetY -= height
            currentIndex++
        }
        while (currentIndex > 0) {
            val heightAbove = sectionHeightPx(pendingSections[currentIndex - 1].key)
            if (dragOffsetY >= -heightAbove / 2f) break
            moveSection(currentIndex, currentIndex - 1)
            dragOffsetY += heightAbove
            currentIndex--
        }
    }

    var wasEditMode by remember { mutableStateOf(false) }
    LaunchedEffect(isEditMode) {
        if (isEditMode && !wasEditMode) {
            pendingSections = sectionConfig
        } else if (wasEditMode && !isEditMode) {
            container.homeSectionConfigStore.saveConfig(pendingSections)
            sectionConfig = pendingSections
            draggingSectionId = null
            dragOffsetY = 0f
            loadHome(fullScreenSpinner = false)
        } else if (!isEditMode) {
            draggingSectionId = null
            dragOffsetY = 0f
        }
        wasEditMode = isEditMode
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            if (!isEditMode) {
                pinRefresh++
                scope.launch { loadHome(fullScreenSpinner = false, fromPull = true) }
            }
        },
        modifier = Modifier.fillMaxSize(),
        state = pullToRefreshState,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullToRefreshState,
                isRefreshing = isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter),
                containerColor = SoundnavPurple,
                color = OnSoundnavPurple,
            )
        },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                isLoading && !hasVisiblePins && !isEditMode -> {
                    HomeSkeletonPlaceholder(modifier = Modifier.align(Alignment.TopCenter))
                }
                errorMessage != null && feed.isEmpty && !hasVisiblePins && !isEditMode -> {
                    ErrorStateContent(
                        message = errorMessage.orEmpty(),
                        onRetry = { scope.launch { loadHome(fullScreenSpinner = true) } },
                        modifier = Modifier.align(Alignment.Center),
                        useErrorColor = false,
                    )
                }
                else -> {
                    val miniPlayerOverlap = LocalMiniPlayerOverlap.current
                    val displaySections = if (isEditMode) {
                        pendingSections
                    } else {
                        sectionsForConnection.filter { it.visible && contentFilter.includes(it.id) }
                    }
                    val editCallbacks = if (isEditMode) {
                        HomeSectionEditCallbacks(
                            draggingSectionId = draggingSectionId,
                            dragOffsetY = dragOffsetY,
                            onDragStart = { sectionId ->
                                draggingSectionId = sectionId
                                dragOffsetY = 0f
                            },
                            onDrag = ::handleSectionDrag,
                            onDragEnd = {
                                draggingSectionId = null
                                dragOffsetY = 0f
                            },
                            onVisibilityToggle = { sectionId ->
                                pendingSections = pendingSections.map { entry ->
                                    if (entry.key == sectionId) entry.copy(visible = !entry.visible) else entry
                                }
                            },
                            onLayoutChanged = { sectionKey, layout ->
                                pendingSections = pendingSections.map {
                                    if (it.key == sectionKey) it.copy(layout = layout) else it
                                }
                            },
                            onSectionHeightMeasured = { sectionId, heightPx ->
                                if (sectionHeightsPx[sectionId] != heightPx) {
                                    sectionHeightsPx = sectionHeightsPx + (sectionId to heightPx)
                                }
                            },
                        )
                    } else {
                        null
                    }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            top = 8.dp,
                            bottom = 24.dp + miniPlayerOverlap,
                        ),
                    ) {
                        if (showingSaved && !feed.isEmpty) {
                            item(key = "saved-home") {
                                Text(stringResource(R.string.home_saved_content),
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                            }
                        }
                        homeFeedSections(
                            sections = displaySections,
                            loadingSections = loadingSections,
                            failedSections = failedSections,
                            onRetrySection = { id -> scope.launch { loadHome(false, id) } },
                            isEditMode = isEditMode,
                            editCallbacks = editCallbacks,
                            feed = visibleFeed,
                            repository = repository,
                            context = context,
                            currentTrackId = currentTrackId,
                            isPlaying = isPlaying,
                            dismissKeyboard = dismissKeyboard,
                            onSongSelected = onSongSelected,
                            onAudiobookSelected = onAudiobookSelected,
                            onPlayAudiobook = onPlayAudiobook,
                            onAudiobookSeriesSelected = onAudiobookSeriesSelected,
                            onAudiobookAuthorSelected = onAudiobookAuthorSelected,
                            onAlbumSelected = onAlbumSelected,
                            onOverflow = onOverflow,
                            onShowAll = onShowAll,
                            pinnedSection = { entry ->
                                PinnedHomeSection(
                                    entry = entry,
                                    container = container,
                                    refreshToken = refreshToken to pinRefresh,
                                    currentTrackId = currentTrackId,
                                    isPlaying = isPlaying,
                                    onOpen = { onOpenPinnedSection(entry) },
                                    onOverflow = onOverflow,
                                    onPlaySongs = { songs, index ->
                                        dismissKeyboard()
                                        onSongSelected(songs, index, entry.pin?.title.orEmpty())
                                    },
                                    onOpenBook = { book ->
                                        dismissKeyboard()
                                        onAudiobookSelected(book)
                                    },
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

private val HomeSectionEditHeaderHeight = 48.dp

@Composable
internal fun HomeContentFilterPills(
    selected: HomeContentFilter,
    onSelected: (HomeContentFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = HomeContentFilter.entries
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(options.size) { index ->
            val filter = options[index]
            se.soundnav.app.ui.common.FilterSelectionPill(
                label = stringResource(filter.labelRes),
                selected = filter == selected,
                onClick = { onSelected(filter) },
            )
        }
    }
}

private data class HomeSectionEditCallbacks(
    val draggingSectionId: String?,
    val dragOffsetY: Float,
    val onDragStart: (String) -> Unit,
    val onDrag: (Float) -> Unit,
    val onDragEnd: () -> Unit,
    val onVisibilityToggle: (String) -> Unit,
    val onLayoutChanged: (String, HomeSectionLayout) -> Unit,
    val onSectionHeightMeasured: (String, Float) -> Unit,
)

private fun LazyListScope.homeFeedSections(
    sections: List<HomeSectionEntry>,
    loadingSections: Set<HomeSectionId>,
    failedSections: Set<HomeSectionId>,
    onRetrySection: (HomeSectionId) -> Unit,
    isEditMode: Boolean,
    editCallbacks: HomeSectionEditCallbacks?,
    feed: HomeFeed,
    repository: NavidromeRepository,
    context: Context,
    currentTrackId: String?,
    isPlaying: Boolean,
    dismissKeyboard: () -> Unit,
    onSongSelected: (List<Song>, Int, String) -> Unit,
    onAudiobookSelected: (AbsBook) -> Unit,
    onPlayAudiobook: (AbsBook) -> Unit,
    onAudiobookSeriesSelected: (AbsSeries) -> Unit,
    onAudiobookAuthorSelected: (AbsAuthor) -> Unit,
    onAlbumSelected: (Album) -> Unit,
    onOverflow: (OverflowTarget) -> Unit,
    onShowAll: (HomeSectionId) -> Unit,
    pinnedSection: @Composable (HomeSectionEntry) -> Unit,
) {
    sections.forEach { entry ->
        if (!isEditMode && (entry.id in loadingSections || entry.id in failedSections)) {
            item(key = "status-${entry.id.id}") {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(entry.id.titleRes), modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelMedium)
                    if (entry.id in loadingSections) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text(stringResource(R.string.settings_server_failed), style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = { onRetrySection(entry.id) }) { Text(stringResource(R.string.common_retry)) }
                    }
                }
            }
        }
        when (entry.id) {
            HomeSectionId.ForgottenFavorites, HomeSectionId.GenreDiscovery -> {
                val songs = if (entry.id == HomeSectionId.ForgottenFavorites) {
                    feed.forgottenFavorites
                } else {
                    feed.genreDiscovery
                }
                if (isEditMode || songs.isNotEmpty()) {
                    homeSectionItem(
                        entry = entry,
                        isEditMode = isEditMode,
                        editCallbacks = editCallbacks,
                        showContent = !isEditMode || entry.visible,
                    ) {
                        val title = stringResource(entry.id.titleRes)
                        HomeSection(
                            title = title,
                            layout = entry.layout,
                            items = songs,
                            itemLimit = entry.displayedItemLimit,
                            itemKey = { _, song -> "${entry.id.id}-${song.id}" },
                        ) { index, song ->
                            MediaCard(
                                title = song.displayTitle,
                                subtitle = song.artist.orEmpty(),
                                imageUrl = repository.getCoverArtUrl(song.coverArt ?: song.id),
                                isCurrent = song.id == currentTrackId,
                                isPlaying = isPlaying,
                                enabled = !isEditMode,
                                onClick = {
                                    dismissKeyboard()
                                    onSongSelected(songs, index, title)
                                },
                                onLongClick = { onOverflow(OverflowTarget.SongItem(song)) },
                            )
                        }
                    }
                }
            }

            HomeSectionId.Liked -> {
                val hasContent = feed.liked.isNotEmpty()
                if (isEditMode || hasContent) {
                    homeSectionItem(
                        entry = entry,
                        isEditMode = isEditMode,
                        editCallbacks = editCallbacks,
                        showContent = !isEditMode || entry.visible,
                    ) {
                        HomeSection(
                            title = stringResource(R.string.home_liked),
                            layout = entry.layout,
                            items = feed.liked,
                            itemLimit = entry.displayedItemLimit,
                            itemKey = { _, song -> "liked-${song.id}" },
                            onShowAll = { onShowAll(entry.id) },
                        ) { index, song ->
                            MediaCard(
                                title = song.displayTitle,
                                subtitle = song.artist.orEmpty(),
                                imageUrl = repository.getCoverArtUrl(song.coverArt ?: song.id),
                                isCurrent = song.id == currentTrackId,
                                isPlaying = isPlaying,
                                enabled = !isEditMode,
                                onClick = {
                                    dismissKeyboard()
                                    onSongSelected(
                                        feed.liked,
                                        index,
                                        context.getString(R.string.home_playing_liked),
                                    )
                                },
                                onLongClick = { onOverflow(OverflowTarget.SongItem(song)) },
                            )
                        }
                    }
                }
            }

            HomeSectionId.RecentlyAddedSongs -> {
                val hasContent = feed.recentlyAddedSongs.isNotEmpty()
                if (isEditMode || hasContent) {
                    homeSectionItem(
                        entry = entry,
                        isEditMode = isEditMode,
                        editCallbacks = editCallbacks,
                        showContent = !isEditMode || entry.visible,
                    ) {
                        HomeSection(
                            title = stringResource(R.string.home_recently_added_songs),
                            layout = entry.layout,
                            items = feed.recentlyAddedSongs,
                            itemLimit = entry.displayedItemLimit,
                            itemKey = { _, song -> "added-song-${song.id}" },
                            onShowAll = { onShowAll(entry.id) },
                        ) { index, song ->
                            MediaCard(
                                title = song.displayTitle,
                                subtitle = song.artist.orEmpty(),
                                imageUrl = repository.getCoverArtUrl(song.coverArt ?: song.id),
                                isCurrent = song.id == currentTrackId,
                                isPlaying = isPlaying,
                                enabled = !isEditMode,
                                onClick = {
                                    dismissKeyboard()
                                    onSongSelected(
                                        feed.recentlyAddedSongs,
                                        index,
                                        context.getString(R.string.home_playing_added_songs),
                                    )
                                },
                                onLongClick = { onOverflow(OverflowTarget.SongItem(song)) },
                            )
                        }
                    }
                }
            }

            HomeSectionId.RecentlyPlayedSongs -> {
                val hasContent = feed.recentlyPlayedSongs.isNotEmpty()
                if (isEditMode || hasContent) {
                    homeSectionItem(
                        entry = entry,
                        isEditMode = isEditMode,
                        editCallbacks = editCallbacks,
                        showContent = !isEditMode || entry.visible,
                    ) {
                        HomeSection(
                            title = stringResource(R.string.home_recently_played_songs),
                            layout = entry.layout,
                            items = feed.recentlyPlayedSongs,
                            itemLimit = entry.displayedItemLimit,
                            itemKey = { _, song -> "played-song-${song.id}" },
                            onShowAll = { onShowAll(entry.id) },
                        ) { index, song ->
                            MediaCard(
                                title = song.displayTitle,
                                subtitle = song.artist.orEmpty(),
                                imageUrl = repository.getCoverArtUrl(song.coverArt ?: song.id),
                                isCurrent = song.id == currentTrackId,
                                isPlaying = isPlaying,
                                enabled = !isEditMode,
                                onClick = {
                                    dismissKeyboard()
                                    onSongSelected(
                                        feed.recentlyPlayedSongs,
                                        index,
                                        context.getString(R.string.home_playing_played_songs),
                                    )
                                },
                                onLongClick = { onOverflow(OverflowTarget.SongItem(song)) },
                            )
                        }
                    }
                }
            }

            HomeSectionId.Favorites -> {
                val hasContent = feed.favorites.isNotEmpty()
                if (isEditMode || hasContent) {
                    homeSectionItem(
                        entry = entry,
                        isEditMode = isEditMode,
                        editCallbacks = editCallbacks,
                        showContent = !isEditMode || entry.visible,
                    ) {
                        HomeSection(
                            title = stringResource(R.string.home_favorites),
                            layout = entry.layout,
                            items = feed.favorites,
                            itemLimit = entry.displayedItemLimit,
                            itemKey = { _, item -> "fav-${item.id}" },
                            onShowAll = { onShowAll(entry.id) },
                        ) { _, album ->
                            MediaCard(
                                title = album.displayTitle,
                                subtitle = album.artist.orEmpty(),
                                imageUrl = repository.getCoverArtUrl(album.coverArt ?: album.id),
                                enabled = !isEditMode,
                                onClick = { onAlbumSelected(album) },
                                onLongClick = { onOverflow(OverflowTarget.AlbumItem(album)) },
                            )
                        }
                    }
                }
            }

            HomeSectionId.TopRated -> {
                val hasContent = feed.topRated.isNotEmpty()
                if (isEditMode || hasContent) {
                    homeSectionItem(
                        entry = entry,
                        isEditMode = isEditMode,
                        editCallbacks = editCallbacks,
                        showContent = !isEditMode || entry.visible,
                    ) {
                        HomeSection(
                            title = stringResource(R.string.home_top_rated),
                            layout = entry.layout,
                            items = feed.topRated,
                            itemLimit = entry.displayedItemLimit,
                            itemKey = { _, item -> "top-${item.id}" },
                            onShowAll = { onShowAll(entry.id) },
                        ) { _, album ->
                            MediaCard(
                                title = album.displayTitle,
                                subtitle = album.artist.orEmpty(),
                                imageUrl = repository.getCoverArtUrl(album.coverArt ?: album.id),
                                enabled = !isEditMode,
                                onClick = { onAlbumSelected(album) },
                                onLongClick = { onOverflow(OverflowTarget.AlbumItem(album)) },
                            )
                        }
                    }
                }
            }

            HomeSectionId.RecentlyAddedAlbums -> {
                val hasContent = feed.recentlyAdded.isNotEmpty()
                if (isEditMode || hasContent) {
                    homeSectionItem(
                        entry = entry,
                        isEditMode = isEditMode,
                        editCallbacks = editCallbacks,
                        showContent = !isEditMode || entry.visible,
                    ) {
                        HomeSection(
                            title = stringResource(R.string.home_recently_added),
                            layout = entry.layout,
                            items = feed.recentlyAdded,
                            itemLimit = entry.displayedItemLimit,
                            itemKey = { _, item -> "added-${item.id}" },
                            onShowAll = { onShowAll(entry.id) },
                        ) { _, album ->
                            MediaCard(
                                title = album.displayTitle,
                                subtitle = album.artist.orEmpty(),
                                imageUrl = repository.getCoverArtUrl(album.coverArt ?: album.id),
                                enabled = !isEditMode,
                                onClick = { onAlbumSelected(album) },
                                onLongClick = { onOverflow(OverflowTarget.AlbumItem(album)) },
                            )
                        }
                    }
                }
            }

            HomeSectionId.RecentlyPlayedAlbums -> {
                val hasContent = feed.recentlyPlayed.isNotEmpty()
                if (isEditMode || hasContent) {
                    homeSectionItem(
                        entry = entry,
                        isEditMode = isEditMode,
                        editCallbacks = editCallbacks,
                        showContent = !isEditMode || entry.visible,
                    ) {
                        HomeSection(
                            title = stringResource(R.string.home_recently_played),
                            layout = entry.layout,
                            items = feed.recentlyPlayed,
                            itemLimit = entry.displayedItemLimit,
                            itemKey = { _, item -> "played-${item.id}" },
                            onShowAll = { onShowAll(entry.id) },
                        ) { _, album ->
                            MediaCard(
                                title = album.displayTitle,
                                subtitle = album.artist.orEmpty(),
                                imageUrl = repository.getCoverArtUrl(album.coverArt ?: album.id),
                                enabled = !isEditMode,
                                onClick = { onAlbumSelected(album) },
                                onLongClick = { onOverflow(OverflowTarget.AlbumItem(album)) },
                            )
                        }
                    }
                }
            }

            HomeSectionId.ContinueListening -> {
                val detail = feed.continueListening
                val book = detail?.book
                val hasContent = book != null
                if (isEditMode || hasContent) {
                    homeSectionItem(
                        entry = entry,
                        isEditMode = isEditMode,
                        editCallbacks = editCallbacks,
                        showContent = !isEditMode || entry.visible,
                    ) {
                        if (detail != null && book != null) {
                            if (entry.layout == HomeSectionLayout.Carousel) {
                                LastPlayedAudiobookSection(
                                    detail = detail,
                                    isCurrent = isAudiobookTrackForBook(currentTrackId, book.id),
                                    isPlaying = isPlaying,
                                    showTitle = !isEditMode,
                                    enabled = !isEditMode,
                                    onPlay = {
                                        dismissKeyboard()
                                        onPlayAudiobook(book)
                                    },
                                    onDetails = {
                                        dismissKeyboard()
                                        onAudiobookSelected(book)
                                    },
                                    onLongClick = { onOverflow(OverflowTarget.AbsBookItem(book)) },
                                )
                            } else {
                                HomeSection(
                                    title = stringResource(R.string.home_continue_listening),
                                    layout = entry.layout,
                                    items = listOf(book),
                                    itemKey = { _, item -> item.id },
                                ) { _, item ->
                                    MediaCard(
                                        title = item.title,
                                        subtitle = buildContinueSecondaryInfoLine(item.narrator, detail.series).orEmpty(),
                                        imageUrl = item.coverUrl,
                                        progress = item.playProgress,
                                        isFinished = item.isFinished,
                                        remainingTimeSeconds = item.remainingTimeSeconds(),
                                        isCurrent = isAudiobookTrackForBook(currentTrackId, item.id),
                                        isPlaying = isPlaying,
                                        coverKind = CoverArtKind.Book,
                                        onClick = {
                                            dismissKeyboard()
                                            onPlayAudiobook(item)
                                        },
                                        onLongClick = { onOverflow(OverflowTarget.AbsBookItem(item)) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HomeSectionId.RecentlyAddedAudiobooks -> {
                val hasContent = feed.recentlyAddedAudiobooks.isNotEmpty()
                if (isEditMode || hasContent) {
                    homeSectionItem(
                        entry = entry,
                        isEditMode = isEditMode,
                        editCallbacks = editCallbacks,
                        showContent = !isEditMode || entry.visible,
                    ) {
                        HomeSection(
                            title = stringResource(R.string.home_recently_added_audiobooks),
                            layout = entry.layout,
                            items = feed.recentlyAddedAudiobooks,
                            itemLimit = entry.displayedItemLimit,
                            itemKey = { _, item -> "audiobook-${item.id}" },
                            onShowAll = { onShowAll(entry.id) },
                        ) { _, book ->
                            MediaCard(
                                title = book.title,
                                subtitle = listOfNotNull(book.author, book.narrator)
                                    .joinToString(" · "),
                                imageUrl = book.coverUrl,
                                progress = book.playProgress,
                                isFinished = book.isFinished,
                                remainingTimeSeconds = book.remainingTimeSeconds(),
                                isCurrent = isAudiobookTrackForBook(currentTrackId, book.id),
                                isPlaying = isPlaying,
                                enabled = !isEditMode,
                                coverKind = CoverArtKind.Book,
                                onClick = {
                                    dismissKeyboard()
                                    onAudiobookSelected(book)
                                },
                                onLongClick = { onOverflow(OverflowTarget.AbsBookItem(book)) },
                            )
                        }
                    }
                }
            }

            HomeSectionId.RecentlyAddedSeries -> {
                val hasContent = feed.recentlyAddedSeries.isNotEmpty()
                if (isEditMode || hasContent) {
                    homeSectionItem(
                        entry = entry,
                        isEditMode = isEditMode,
                        editCallbacks = editCallbacks,
                        showContent = !isEditMode || entry.visible,
                    ) {
                        HomeSection(
                            title = stringResource(R.string.home_recently_added_series),
                            layout = entry.layout,
                            items = feed.recentlyAddedSeries,
                            itemLimit = entry.displayedItemLimit,
                            itemKey = { _, item -> "series-${item.id}" },
                            onShowAll = { onShowAll(entry.id) },
                        ) { _, series ->
                            MediaCard(
                                title = series.name,
                                subtitle = booksCountLabel(series.bookCount),
                                imageUrl = series.coverUrl,
                                progress = series.playProgress,
                                isFinished = series.isFinished,
                                enabled = !isEditMode,
                                coverKind = CoverArtKind.Book,
                                onClick = { onAudiobookSeriesSelected(series) },
                                onLongClick = { onOverflow(OverflowTarget.AbsSeriesItem(series)) },
                            )
                        }
                    }
                }
            }

            HomeSectionId.NewestAuthors -> {
                val hasContent = feed.newestAuthors.isNotEmpty()
                if (isEditMode || hasContent) {
                    homeSectionItem(
                        entry = entry,
                        isEditMode = isEditMode,
                        editCallbacks = editCallbacks,
                        showContent = !isEditMode || entry.visible,
                    ) {
                        HomeSection(
                            title = stringResource(R.string.home_newest_authors),
                            layout = entry.layout,
                            items = feed.newestAuthors,
                            itemLimit = entry.displayedItemLimit,
                            itemKey = { _, item -> "author-${item.id}" },
                            onShowAll = { onShowAll(entry.id) },
                        ) { _, author ->
                            MediaCard(
                                title = author.name,
                                subtitle = booksCountLabel(author.bookCount),
                                imageUrl = author.imageUrl,
                                enabled = !isEditMode,
                                coverKind = CoverArtKind.Person,
                                onClick = {
                                    dismissKeyboard()
                                    onAudiobookAuthorSelected(author)
                                },
                            )
                        }
                    }
                }
            }
            HomeSectionId.PinnedPlaylist, HomeSectionId.PinnedSeries -> {
                homeSectionItem(entry, isEditMode, editCallbacks, showContent = entry.visible) {
                    pinnedSection(entry)
                }
            }
        }
    }
}

private fun LazyListScope.homeSectionItem(
    entry: HomeSectionEntry,
    isEditMode: Boolean,
    editCallbacks: HomeSectionEditCallbacks?,
    showContent: Boolean,
    content: @Composable () -> Unit,
) {
    item(key = entry.key) {
        val isDragging = isEditMode && editCallbacks?.draggingSectionId == entry.key
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isEditMode) Modifier.animateItem() else Modifier)
                .zIndex(if (isDragging) 1f else 0f)
                .alpha(if (isEditMode && !entry.visible) 0.45f else 1f)
                .onGloballyPositioned { coordinates ->
                    if (isEditMode) {
                        editCallbacks?.onSectionHeightMeasured(
                            entry.key,
                            coordinates.size.height.toFloat(),
                        )
                    }
                },
        ) {
            if (isEditMode && editCallbacks != null) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (isDragging) {
                        HomeSectionDropPlaceholder(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(HomeSectionEditHeaderHeight),
                        )
                    }
                    HomeSectionEditHeader(
                        section = entry,
                        onVisibilityToggle = { editCallbacks.onVisibilityToggle(entry.key) },
                        onDragStart = { editCallbacks.onDragStart(entry.key) },
                        onLayoutChanged = { editCallbacks.onLayoutChanged(entry.key, it) },
                        onDrag = editCallbacks.onDrag,
                        onDragEnd = editCallbacks.onDragEnd,
                        modifier = Modifier.graphicsLayer {
                            if (isDragging) {
                                translationY = editCallbacks.dragOffsetY
                                shadowElevation = 8.dp.toPx()
                            }
                        },
                    )
                }
            }
            if (!isEditMode && showContent) {
                content()
            }
        }
    }
}

@Composable
private fun HomeSectionDropPlaceholder(
    modifier: Modifier = Modifier,
) {
    val borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    Box(
        modifier = modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cornerRadius = 8.dp.toPx()
            val stroke = Stroke(
                width = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f),
            )
            drawRoundRect(
                color = borderColor,
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(cornerRadius),
                style = stroke,
            )
        }
    }
}

@Composable
private fun HomeSectionEditHeader(
    section: HomeSectionEntry,
    onVisibilityToggle: () -> Unit,
    onLayoutChanged: (HomeSectionLayout) -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(HomeSectionEditHeaderHeight)
            .padding(end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = Icons.Default.DragHandle,
            contentDescription = stringResource(R.string.home_edit_drag_handle),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .size(40.dp)
                .pointerInput(section.key) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { onDragStart() },
                        onDragEnd = { onDragEnd() },
                        onDragCancel = { onDragEnd() },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            onDrag(dragAmount.y)
                        },
                    )
                }
                .padding(8.dp),
        )
        Text(
            text = section.pin?.title ?: stringResource(section.id.titleRes),
            style = MaterialTheme.typography.titleLarge,
            color = if (section.visible) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 8.dp),
        )
        var layoutMenu by remember { mutableStateOf(false) }
        Box {
            TextButton(onClick = { layoutMenu = true }) { Text(stringResource(section.layout.labelRes)) }
            DropdownMenu(expanded = layoutMenu, onDismissRequest = { layoutMenu = false }) {
                HomeSectionLayout.entries.forEach { layout ->
                    DropdownMenuItem(text = { Text(stringResource(layout.labelRes)) }, onClick = {
                        layoutMenu = false
                        onLayoutChanged(layout)
                    })
                }
            }
        }
        IconButton(onClick = onVisibilityToggle) {
            Icon(
                imageVector = if (section.visible) {
                    Icons.Default.Visibility
                } else {
                    Icons.Default.VisibilityOff
                },
                contentDescription = stringResource(
                    if (section.visible) {
                        R.string.home_edit_hide_section
                    } else {
                        R.string.home_edit_show_section
                    },
                ),
                tint = if (section.visible) SoundnavPurpleLight else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private val LocalHomeSectionLayout = staticCompositionLocalOf { HomeSectionLayout.Carousel }

@Composable
internal fun <T> HomeSection(
    title: String,
    layout: HomeSectionLayout,
    items: List<T>,
    itemKey: (Int, T) -> String,
    itemLimit: Int? = null,
    onOpen: (() -> Unit)? = null,
    onShowAll: (() -> Unit)? = null,
    content: @Composable (Int, T) -> Unit,
) {
    val displayedItems = if (itemLimit == null) items else items.take(itemLimit)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = SoundnavSpacing.Md, vertical = SoundnavSpacing.Sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            if (onOpen != null) {
                TextButton(onClick = onOpen) { Text(stringResource(R.string.home_section_open_pin)) }
            } else if (onShowAll != null) {
                TextButton(onClick = onShowAll) { Text(stringResource(R.string.common_show_all)) }
            }
        }
        CompositionLocalProvider(LocalHomeSectionLayout provides layout) {
            when (layout) {
                HomeSectionLayout.Carousel -> CarouselWidthScope(modifier = Modifier.fillMaxWidth()) {
                    LazyRow(
                        contentPadding = CarouselLayout.lazyRowContentPadding,
                        horizontalArrangement = Arrangement.spacedBy(CarouselLayout.ItemSpacing),
                    ) {
                        itemsIndexed(displayedItems, key = itemKey) { index, item -> content(index, item) }
                    }
                }
                HomeSectionLayout.Grid -> BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = SoundnavSpacing.Md),
                ) {
                    val spacing = CarouselLayout.ItemSpacing
                    val columns = (maxWidth.value / 140f).toInt().coerceIn(2, 6)
                    val cardWidth = ((maxWidth - spacing * (columns - 1)) / columns).coerceAtLeast(1.dp)
                    CompositionLocalProvider(LocalCarouselCardWidth provides cardWidth) {
                        Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
                            displayedItems.indices.chunked(columns).forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
                                    row.forEach { index ->
                                        val item = displayedItems[index]
                                        key(itemKey(index, item)) { content(index, item) }
                                    }
                                }
                            }
                        }
                    }
                }
                HomeSectionLayout.CompactList -> displayedItems.forEachIndexed { index, item ->
                    key(itemKey(index, item)) { content(index, item) }
                }
            }
        }
        Spacer(modifier = Modifier.height(SoundnavSpacing.Md))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LastPlayedAudiobookSection(
    detail: AbsBookDetail,
    isCurrent: Boolean,
    isPlaying: Boolean,
    showTitle: Boolean = true,
    enabled: Boolean = true,
    onPlay: () -> Unit,
    onDetails: () -> Unit,
    onLongClick: () -> Unit = {},
) {
    val haptics = LocalSoundnavHaptics.current
    val book = detail.book
    val displayProgress = book.playProgress?.coerceIn(0f, 1f)?.takeIf { value ->
        !book.isFinished &&
            value > 0f &&
            value < CompletedProgressThreshold
    }
    val showProgress = displayProgress != null
    val playbackSeconds = book.currentPlaybackSeconds()
    val currentChapter = currentChapterAt(detail.chapters, playbackSeconds)
    val remainingSeconds = book.remainingTimeSeconds()
    val secondaryInfo = buildContinueSecondaryInfoLine(
        narrator = book.narrator,
        series = detail.series,
    )
    val context = LocalContext.current
    // A neutral grey card with only a hint of the cover colour, so it stands out from the page.
    var coverTint by remember(book.coverUrl) { mutableStateOf<Color?>(null) }
    LaunchedEffect(book.coverUrl) {
        coverTint = extractCoverAccentColor(context, book.coverUrl)
    }
    val cardBackground by animateColorAsState(
        targetValue = coverTint?.let { lerp(it, ContinueCardFallback, 0.8f) } ?: ContinueCardFallback,
        label = "continueCardBackground",
    )
    val onCard = Color.White
    val onCardMuted = Color.White.copy(alpha = 0.68f)
    val description = remember(detail.description) {
        detail.description
            ?.let { HtmlCompat.fromHtml(it, HtmlCompat.FROM_HTML_MODE_COMPACT).toString() }
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            ?.takeIf { it.isNotBlank() }
    }
    val chapterLine = currentChapter?.let { (index, chapter) -> continueChapterLabel(index, chapter.title) }
    val remainingLine = remainingSeconds?.let { continueRemainingLabel(it).lowercase() }
    // One muted line under the title: "Author • 47 min left".
    val metaLine = listOfNotNull(book.author?.takeIf(String::isNotBlank), remainingLine)
        .joinToString(" • ")
        .takeIf { it.isNotBlank() }
    // Under the cover: the description, else series and chapter; nothing when neither exists.
    val bodyLine = description ?: listOfNotNull(detail.series?.takeIf(String::isNotBlank), chapterLine)
        .joinToString(" • ")
        .takeIf { it.isNotBlank() }
    // Below 1 % the bar and percentage add nothing, so the card shows "Details" instead.
    val visibleProgress = displayProgress?.takeIf { it >= 0.01f }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (showTitle) {
            Text(
                text = stringResource(R.string.home_continue_listening),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        Column(
            modifier = Modifier
                .padding(horizontal = SoundnavSpacing.Md)
                .fillMaxWidth()
                .clip(RoundedCornerShape(SoundnavRadii.Md))
                .background(cardBackground)
                .then(
                    if (enabled) {
                        Modifier.combinedClickable(
                            onClick = onDetails,
                            onLongClick = {
                                haptics.perform(HapticFeedbackType.LongPress)
                                onLongClick()
                            },
                        )
                    } else {
                        Modifier
                    },
                )
                .padding(SoundnavSpacing.Md),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ContinueBookCover(
                    coverUrl = book.coverUrl,
                    title = book.title,
                    progress = displayProgress,
                    showProgress = false,
                    isFinished = book.isFinished,
                    isCurrent = isCurrent,
                    isPlaying = isPlaying,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = book.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = onCard,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    metaLine?.let { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodyMedium,
                            color = onCardMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            (bodyLine ?: secondaryInfo)?.let { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = onCardMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            visibleProgress?.let { progress ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.22f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress)
                            .background(Color.White),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.32f))
                        .then(
                            if (enabled) Modifier.clickable(onClick = onDetails) else Modifier,
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isCurrent) {
                        NowPlayingIndicator(isPlaying = isPlaying, color = onCard)
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.List,
                            contentDescription = null,
                            tint = onCardMuted,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Text(
                        text = visibleProgress?.let {
                            stringResource(
                                R.string.home_continue_percent_completed,
                                (it * 100).roundToInt(),
                            )
                        } ?: stringResource(R.string.home_continue_details),
                        style = MaterialTheme.typography.labelLarge,
                        color = onCardMuted,
                        maxLines = 1,
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .then(
                            if (enabled) Modifier.clickable(onClick = onPlay) else Modifier,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    val playing = isCurrent && isPlaying
                    Icon(
                        imageVector = if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (playing) {
                            stringResource(R.string.common_pause)
                        } else {
                            stringResource(R.string.common_play)
                        },
                        tint = Color.Black,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

private val ContinueCardFallback = Color(0xFF2C2A28)
private val ContinueCoverSize = 88.dp

@Composable
private fun ContinueBookCover(
    coverUrl: String?,
    title: String,
    progress: Float?,
    showProgress: Boolean,
    isFinished: Boolean,
    isCurrent: Boolean,
    isPlaying: Boolean,
) {
    // Square cover with a small fixed radius and soft shadow, so it reads as real artwork
    // regardless of the library corner-style setting.
    val coverShape = RoundedCornerShape(6.dp)
    Box(
        modifier = Modifier
            .size(ContinueCoverSize)
            .shadow(6.dp, coverShape)
            .nowPlayingCoverBorder(
                isCurrent = isCurrent,
                isPlaying = isPlaying,
                shape = coverShape,
            )
            .clip(coverShape),
    ) {
        SoundnavCoverImage(
            coverUrl = coverUrl,
            contentDescription = title,
            kind = CoverArtKind.Book,
            modifier = Modifier.fillMaxSize(),
        )
        if (showProgress) {
            progress?.let { safeProgress ->
                Text(
                    text = stringResource(
                        R.string.home_continue_percent_completed,
                        (safeProgress * 100).roundToInt(),
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(SoundnavRadii.Sm))
                        .background(Color.Black.copy(alpha = 0.68f))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                )
            }
        }
        if (isFinished || bookFinishedOrComplete(progress)) {
            FinishedAudiobookBadge(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp),
            )
        }
        if (isCurrent) {
            NowPlayingIndicator(
                isPlaying = isPlaying,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp),
            )
        }
    }
}

@Composable
private fun continueChapterLabel(index: Int, title: String): String {
    val chapterNumber = index + 1
    return if (title.startsWith("Chapter ", ignoreCase = true)) {
        title
    } else {
        stringResource(R.string.home_continue_chapter_number_title, chapterNumber, title)
    }
}

@Composable
private fun continueRemainingLabel(remainingSeconds: Double): String {
    val (hours, minutes) = remainingSeconds.toRemainingDurationParts()
    return if (hours > 0) {
        stringResource(R.string.home_continue_remaining_hours, hours, minutes)
    } else {
        stringResource(R.string.home_continue_remaining_minutes, minutes)
    }.uppercase()
}

private fun bookFinishedOrComplete(progress: Float?): Boolean =
    progress != null && progress >= CompletedProgressThreshold

@Composable
private fun buildContinueSecondaryInfoLine(
    narrator: String?,
    series: String?,
): String? {
    val narratorLabel = narrator?.takeIf { it.isNotBlank() }?.let {
        stringResource(R.string.home_continue_narrated_by, it)
    }
    val seriesLabel = series?.takeIf { it.isNotBlank() }
    return listOfNotNull(narratorLabel, seriesLabel).joinToString(" · ").takeIf { it.isNotBlank() }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MediaCard(
    title: String,
    subtitle: String,
    imageUrl: String?,
    progress: Float? = null,
    isFinished: Boolean = false,
    remainingTimeSeconds: Double? = null,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
    enabled: Boolean = true,
    coverKind: CoverArtKind = CoverArtKind.Music,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val haptics = LocalSoundnavHaptics.current
    val longClick: (() -> Unit)? = onLongClick?.let { open ->
        {
            haptics.perform(HapticFeedbackType.LongPress)
            open()
        }
    }
    if (LocalHomeSectionLayout.current == HomeSectionLayout.CompactList) {
        SoundnavMediaListRow(
            title = title,
            subtitle = subtitle,
            coverUrl = imageUrl,
            coverKind = coverKind,
            showFinishedBadge = isFinished || (progress ?: 0f) >= CompletedProgressThreshold,
            belowSubtitle = {
                AudiobookProgress(progress, isFinished, remainingTimeSeconds)
            },
            density = SoundnavListRowDensity.Compact,
            isCurrent = isCurrent,
            isPlaying = isPlaying,
            enabled = enabled,
            onClick = onClick,
            onLongClick = longClick,
        )
        return
    }
    val cardWidth = LocalCarouselCardWidth.current
    val mediaCorner = resolvedHomeMediaCorner
    Column(
        modifier = Modifier
            .width(cardWidth)
            .then(
                if (enabled) {
                    Modifier.combinedClickable(onClick = onClick, onLongClick = longClick)
                } else {
                    Modifier
                },
            ),
    ) {
        Box(
            modifier = Modifier
                .size(cardWidth)
                .nowPlayingCoverBorder(
                    isCurrent = isCurrent,
                    isPlaying = isPlaying,
                    shape = RoundedCornerShape(mediaCorner),
                )
                .clip(RoundedCornerShape(mediaCorner)),
        ) {
            SoundnavCoverImage(
                coverUrl = imageUrl,
                contentDescription = title,
                kind = coverKind,
                modifier = Modifier.fillMaxSize(),
            )
            if (isFinished || (progress ?: 0f) >= 0.995f) {
                FinishedAudiobookBadge(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp),
                )
            }
            if (isCurrent) {
                NowPlayingIndicator(
                    isPlaying = isPlaying,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isCurrent) SoundnavPurpleLight else Color.Unspecified,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelMedium,
            color = if (isCurrent) SoundnavPurpleLight.copy(alpha = 0.75f) else
                MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        AudiobookProgress(
            progress = progress,
            isFinished = isFinished,
            remainingTimeSeconds = remainingTimeSeconds,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

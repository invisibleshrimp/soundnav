package se.soundnav.app.ui.home

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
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
import se.soundnav.app.data.local.HomeSectionId
import se.soundnav.app.data.local.HomeSectionEntry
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
import se.soundnav.app.ui.common.CoverArtKind
import se.soundnav.app.ui.common.ErrorStateContent
import se.soundnav.app.ui.common.HomeSkeletonPlaceholder
import se.soundnav.app.ui.common.ReportScrollToTop
import se.soundnav.app.ui.common.SoundnavCoverImage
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

/** Content filter shown as pills at the top of the home screen. */
private enum class HomeContentFilter { All, Music, Audiobooks }

private val HomeSectionId.isAudiobookSection: Boolean
    get() = when (this) {
        HomeSectionId.ContinueListening,
        HomeSectionId.RecentlyAddedAudiobooks,
        HomeSectionId.RecentlyAddedSeries,
        HomeSectionId.NewestAuthors,
        -> true
        else -> false
    }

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
    onAlbumSelected: (Album) -> Unit = {},
    onAudiobookSelected: (AbsBook) -> Unit = {},
    onPlayAudiobook: (AbsBook) -> Unit = {},
    onAudiobookSeriesSelected: (AbsSeries) -> Unit = {},
    onAudiobookAuthorSelected: (AbsAuthor) -> Unit = {},
    onMessage: (String) -> Unit = {},
    refreshToken: Int = 0,
    onRefreshAudiobooks: suspend () -> Unit = {},
    currentTrackId: String? = null,
    isPlaying: Boolean = false,
    isEditMode: Boolean = false,
) {
    val cacheScope = container.homeConnectionScope()
    var feed by remember(cacheScope) { mutableStateOf(container.homeFeedCacheStore.load(cacheScope) ?: HomeFeed()) }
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
    var contentFilter by rememberSaveable { mutableStateOf(HomeContentFilter.All) }
    // Pills only make sense when both music and audiobooks are connected.
    val showContentFilter = container.credentialsStore.hasCredentials() &&
        container.audiobookshelfRepository.hasConfiguredBackend()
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

    suspend fun loadHome(fullScreenSpinner: Boolean, only: HomeSectionId? = null) {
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
            isRefreshing = true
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

    LaunchedEffect(cacheScope, refreshToken) {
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
        var currentIndex = pendingSections.indexOfFirst { it.id.id == dragId }
        if (currentIndex < 0) return

        while (currentIndex < pendingSections.lastIndex) {
            val height = sectionHeightPx(dragId)
            if (dragOffsetY <= height / 2f) break
            moveSection(currentIndex, currentIndex + 1)
            dragOffsetY -= height
            currentIndex++
        }
        while (currentIndex > 0) {
            val heightAbove = sectionHeightPx(pendingSections[currentIndex - 1].id.id)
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
                scope.launch { loadHome(fullScreenSpinner = false) }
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
                isLoading -> {
                    HomeSkeletonPlaceholder(modifier = Modifier.align(Alignment.TopCenter))
                }
                errorMessage != null && feed.isEmpty -> {
                    ErrorStateContent(
                        message = errorMessage.orEmpty(),
                        onRetry = { scope.launch { loadHome(fullScreenSpinner = true) } },
                        modifier = Modifier.align(Alignment.Center),
                        useErrorColor = false,
                    )
                }
                else -> {
                    val miniPlayerOverlap = LocalMiniPlayerOverlap.current
                    val activeFilter = if (showContentFilter) contentFilter else HomeContentFilter.All
                    val displaySections = if (isEditMode) {
                        pendingSections
                    } else {
                        sectionConfig.filter { it.visible && activeFilter.includes(it.id) }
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
                                    if (entry.id == sectionId) entry.copy(visible = !entry.visible) else entry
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
                        if (showContentFilter && !isEditMode) {
                            item(key = "home-content-filter") {
                                HomeContentFilterPills(
                                    selected = contentFilter,
                                    onSelected = { contentFilter = it },
                                )
                            }
                        }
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
                            feed = feed,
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
                        )
                    }
                }
            }
        }
    }
}

private val HomeSectionEditHeaderHeight = 48.dp

@Composable
private fun HomeContentFilterPills(
    selected: HomeContentFilter,
    onSelected: (HomeContentFilter) -> Unit,
) {
    val options = listOf(
        HomeContentFilter.All to stringResource(R.string.library_source_all),
        HomeContentFilter.Music to stringResource(R.string.settings_title_music),
        HomeContentFilter.Audiobooks to stringResource(R.string.settings_title_audiobooks),
    )
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(options.size) { index ->
            val (filter, label) = options[index]
            se.soundnav.app.ui.common.FilterSelectionPill(
                label = label,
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
    val onVisibilityToggle: (HomeSectionId) -> Unit,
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
                            showTitle = !isEditMode,
                        ) {
                            itemsIndexed(
                                feed.liked,
                                key = { _, song -> "liked-${song.id}" },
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
                                )
                            }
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
                            showTitle = !isEditMode,
                        ) {
                            itemsIndexed(
                                feed.recentlyAddedSongs,
                                key = { _, song -> "added-song-${song.id}" },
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
                                )
                            }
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
                            showTitle = !isEditMode,
                        ) {
                            itemsIndexed(
                                feed.recentlyPlayedSongs,
                                key = { _, song -> "played-song-${song.id}" },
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
                                )
                            }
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
                            showTitle = !isEditMode,
                        ) {
                            items(
                                feed.favorites,
                                key = { "fav-${it.id}" },
                            ) { album ->
                                MediaCard(
                                    title = album.displayTitle,
                                    subtitle = album.artist.orEmpty(),
                                    imageUrl = repository.getCoverArtUrl(album.coverArt ?: album.id),
                                    enabled = !isEditMode,
                                    onClick = { onAlbumSelected(album) },
                                )
                            }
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
                            showTitle = !isEditMode,
                        ) {
                            items(
                                feed.topRated,
                                key = { "top-${it.id}" },
                            ) { album ->
                                MediaCard(
                                    title = album.displayTitle,
                                    subtitle = album.artist.orEmpty(),
                                    imageUrl = repository.getCoverArtUrl(album.coverArt ?: album.id),
                                    enabled = !isEditMode,
                                    onClick = { onAlbumSelected(album) },
                                )
                            }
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
                            showTitle = !isEditMode,
                        ) {
                            items(
                                feed.recentlyAdded,
                                key = { "added-${it.id}" },
                            ) { album ->
                                MediaCard(
                                    title = album.displayTitle,
                                    subtitle = album.artist.orEmpty(),
                                    imageUrl = repository.getCoverArtUrl(album.coverArt ?: album.id),
                                    enabled = !isEditMode,
                                    onClick = { onAlbumSelected(album) },
                                )
                            }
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
                            showTitle = !isEditMode,
                        ) {
                            items(
                                feed.recentlyPlayed,
                                key = { "played-${it.id}" },
                            ) { album ->
                                MediaCard(
                                    title = album.displayTitle,
                                    subtitle = album.artist.orEmpty(),
                                    imageUrl = repository.getCoverArtUrl(album.coverArt ?: album.id),
                                    enabled = !isEditMode,
                                    onClick = { onAlbumSelected(album) },
                                )
                            }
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
                            )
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
                            showTitle = !isEditMode,
                        ) {
                            items(
                                feed.recentlyAddedAudiobooks,
                                key = { "audiobook-${it.id}" },
                            ) { book ->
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
                                )
                            }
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
                            showTitle = !isEditMode,
                        ) {
                            items(
                                feed.recentlyAddedSeries,
                                key = { "series-${it.id}" },
                            ) { series ->
                                MediaCard(
                                    title = series.name,
                                    subtitle = stringResource(
                                        R.string.audiobooks_books_count,
                                        series.bookCount,
                                    ),
                                    imageUrl = series.coverUrl,
                                    progress = series.playProgress,
                                    isFinished = series.isFinished,
                                    enabled = !isEditMode,
                                    coverKind = CoverArtKind.Book,
                                    onClick = { onAudiobookSeriesSelected(series) },
                                )
                            }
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
                            showTitle = !isEditMode,
                        ) {
                            items(
                                feed.newestAuthors,
                                key = { "author-${it.id}" },
                            ) { author ->
                                MediaCard(
                                    title = author.name,
                                    subtitle = stringResource(
                                        R.string.audiobooks_books_count,
                                        author.bookCount,
                                    ),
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
    item(key = entry.id.id) {
        val isDragging = isEditMode && editCallbacks?.draggingSectionId == entry.id.id
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isEditMode) Modifier.animateItem() else Modifier)
                .zIndex(if (isDragging) 1f else 0f)
                .alpha(if (isEditMode && !entry.visible) 0.45f else 1f)
                .onGloballyPositioned { coordinates ->
                    if (isEditMode) {
                        editCallbacks?.onSectionHeightMeasured(
                            entry.id.id,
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
                        onVisibilityToggle = { editCallbacks.onVisibilityToggle(entry.id) },
                        onDragStart = { editCallbacks.onDragStart(entry.id.id) },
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
                .pointerInput(section.id) {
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
            text = stringResource(section.id.titleRes),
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

@Composable
private fun HomeSection(
    title: String,
    showTitle: Boolean = true,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (showTitle) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = SoundnavSpacing.Md, vertical = SoundnavSpacing.Sm),
            )
        }
        CarouselWidthScope(modifier = Modifier.fillMaxWidth()) {
            LazyRow(
                contentPadding = CarouselLayout.lazyRowContentPadding,
                horizontalArrangement = Arrangement.spacedBy(CarouselLayout.ItemSpacing),
                content = content,
            )
        }
        Spacer(modifier = Modifier.height(SoundnavSpacing.Md))
    }
}

@Composable
private fun LastPlayedAudiobookSection(
    detail: AbsBookDetail,
    isCurrent: Boolean,
    isPlaying: Boolean,
    showTitle: Boolean = true,
    enabled: Boolean = true,
    onPlay: () -> Unit,
    onDetails: () -> Unit,
) {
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
    val isDarkTheme = LocalSoundnavColors.current.isDark
    val cardBackground = if (isDarkTheme) {
        Color(0xFF1D1B1F)
    } else {
        Color(0xFFFFFFFF)
    }
    val cardBorderColor = if (isCurrent) {
        SoundnavPurple.copy(alpha = 0.45f)
    } else if (isDarkTheme) {
        Color(0xFF403942)
    } else {
        Color(0xFFE2E0E8)
    }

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
                .border(
                    width = 1.dp,
                    color = cardBorderColor,
                    shape = RoundedCornerShape(SoundnavRadii.Md),
                )
                .then(
                    if (enabled) {
                        Modifier.clickable(onClick = onDetails)
                    } else {
                        Modifier
                    },
                )
                .padding(SoundnavSpacing.Md),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(SoundnavSpacing.Md),
            ) {
                ContinueBookCover(
                    coverUrl = book.coverUrl,
                    title = book.title,
                    progress = displayProgress,
                    showProgress = showProgress,
                    isFinished = book.isFinished,
                    isCurrent = isCurrent,
                    isPlaying = isPlaying,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ContinueSessionBadge(
                            isCurrent = isCurrent,
                            isPlaying = isPlaying,
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        ContinuePlayButton(
                            isPlaying = isCurrent && isPlaying,
                            enabled = enabled,
                            onClick = onPlay,
                        )
                    }
                    Text(
                        text = book.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isCurrent) SoundnavPurpleLight else Color.Unspecified,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    book.author?.takeIf(String::isNotBlank)?.let { author ->
                        Text(
                            text = author,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isCurrent) {
                                SoundnavPurpleLight.copy(alpha = 0.85f)
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    secondaryInfo?.let { info ->
                        Text(
                            text = info,
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (currentChapter != null || remainingSeconds != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(SoundnavRadii.Sm))
                        .background(
                            if (isDarkTheme) {
                                Color.White.copy(alpha = 0.045f)
                            } else {
                                Color.Black.copy(alpha = 0.035f)
                            },
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(SoundnavSpacing.Sm),
                ) {
                    currentChapter?.let { (index, chapter) ->
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(SoundnavSpacing.Sm),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.List,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = continueChapterLabel(index, chapter.title),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } ?: Spacer(modifier = Modifier.weight(1f))
                    remainingSeconds?.let { remaining ->
                        Text(
                            text = continueRemainingLabel(remaining),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = SoundnavPurpleLight,
                            maxLines = 1,
                            modifier = Modifier
                                .clip(RoundedCornerShape(SoundnavRadii.Sm))
                                .background(SoundnavPurple.copy(alpha = 0.12f))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            if (displayProgress != null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(
                                R.string.home_continue_percent_completed,
                                (displayProgress * 100).roundToInt(),
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSecondary,
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        if (enabled) {
                            Text(
                                text = stringResource(R.string.home_continue_details) + " ›",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = SoundnavPurpleLight,
                                modifier = Modifier.clickable(onClick = onDetails),
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.home_continue_details) + " ›",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = SoundnavPurpleLight.copy(alpha = 0.6f),
                            )
                        }
                    }
                    ContinueProgressBar(progress = displayProgress)
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ContinueSessionBadge(
    isCurrent: Boolean,
    isPlaying: Boolean,
) {
    val label = if (isCurrent && isPlaying) {
        stringResource(R.string.home_continue_badge_session)
    } else {
        stringResource(R.string.home_continue_badge_listening)
    }
    Text(
        text = label.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = SoundnavPurpleLight,
        modifier = Modifier
            .clip(RoundedCornerShape(SoundnavRadii.Sm))
            .background(SoundnavPurple.copy(alpha = 0.14f))
            .padding(horizontal = SoundnavSpacing.Sm, vertical = SoundnavSpacing.Xs),
    )
}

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
    val density = LocalLibraryDensity.current
    val coverShape = RoundedCornerShape(resolvedCoverCornerRadius)
    Box(
        modifier = Modifier
            .size(width = density.continueCoverWidth, height = density.continueCoverHeight)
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
private fun ContinuePlayButton(
    isPlaying: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(SoundnavPurple.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(SoundnavPurple)
                .then(
                    if (enabled) {
                        Modifier.clickable(onClick = onClick)
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) {
                    stringResource(R.string.common_pause)
                } else {
                    stringResource(R.string.common_play)
                },
                tint = OnSoundnavPurple,
                modifier = Modifier.size(25.dp),
            )
        }
    }
}

@Composable
private fun ContinueProgressBar(progress: Float) {
    val trackColor = if (LocalSoundnavColors.current.isDark) {
        Color(0xFF2A262C)
    } else {
        Color(0xFFE8E6EE)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(5.dp)
            .clip(RoundedCornerShape(SoundnavRadii.Sm))
            .background(trackColor),
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .background(SoundnavPurple),
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(progress.coerceIn(0f, 1f)),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(Color.White),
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

@Composable
private fun MediaCard(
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
) {
    val cardWidth = LocalCarouselCardWidth.current
    val mediaCorner = resolvedHomeMediaCorner
    Column(
        modifier = Modifier
            .width(cardWidth)
            .then(
                if (enabled) {
                    Modifier.clickable(onClick = onClick)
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

package se.soundnav.app.ui.main

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import okio.buffer
import okio.source
import androidx.activity.result.contract.ActivityResultContracts
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.DownloadDone
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import se.soundnav.app.ui.theme.BottomNavColors
import se.soundnav.app.ui.theme.bottomNavColors
import se.soundnav.app.ui.theme.isBottomNavBlurSupported
import se.soundnav.app.ui.theme.LocalSoundnavColors
import se.soundnav.app.ui.theme.DarkGray
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import se.soundnav.app.AppContainer
import se.soundnav.app.BuildConfig
import se.soundnav.app.R
import se.soundnav.app.data.local.BottomNavIconPreferences
import se.soundnav.app.data.local.BottomNavLabelMode
import se.soundnav.app.data.local.BottomNavOpacityLevel
import se.soundnav.app.data.local.BottomNavSelectionStyle
import se.soundnav.app.data.local.ArtworkTreatment
import se.soundnav.app.data.local.BottomNavTabId
import se.soundnav.app.data.local.CoverCornerStyle
import se.soundnav.app.data.local.FullPlayerLookPreset
import se.soundnav.app.data.local.HomeContentFilter
import se.soundnav.app.data.local.HomeSectionId
import se.soundnav.app.data.local.LibraryDensityLevel
import se.soundnav.app.data.local.LyricsSource
import se.soundnav.app.data.local.isDeviceMusicTrack
import se.soundnav.app.data.local.MiniPlayerPlayButtonStyle
import se.soundnav.app.data.local.MiniPlayerStyle
import se.soundnav.app.data.local.MotionIntensityLevel
import se.soundnav.app.data.local.NowPlayingIndicatorStyle
import se.soundnav.app.data.local.PlayerColorMode
import se.soundnav.app.data.local.StatsChartTheme
import se.soundnav.app.data.local.ScheduledAppearance
import se.soundnav.app.data.local.SongTapAction
import se.soundnav.app.ui.theme.LocalAppearanceOptions
import se.soundnav.app.ui.theme.LocalLibraryDensity
import se.soundnav.app.ui.theme.extractCoverAccentColor
import se.soundnav.app.data.audiobookshelf.AbsBook
import se.soundnav.app.data.audiobookshelf.AbsBookmark
import se.soundnav.app.data.audiobookshelf.AbsChapter
import se.soundnav.app.data.audiobookshelf.resumeStartPosition
import se.soundnav.app.ui.audiobooks.currentChapterAt
import se.soundnav.app.data.export.SoundnavExportType
import se.soundnav.app.data.offline.DownloadBlockedException
import se.soundnav.app.data.offline.DownloadQuotaExceededException
import se.soundnav.app.data.export.buildPlaylistExport
import se.soundnav.app.data.export.buildSeriesExport
import se.soundnav.app.data.export.decodeSoundnavExport
import se.soundnav.app.data.export.encodeSoundnavExport
import se.soundnav.app.data.export.suggestedExportFilename
import se.soundnav.app.data.export.ImportResult
import se.soundnav.app.data.export.SoundnavExportDocument
import se.soundnav.app.data.export.decodePlaylistFile
import se.soundnav.app.data.network.NetworkConnectivity
import se.soundnav.app.data.network.model.Playlist
import se.soundnav.app.data.network.model.Song
import se.soundnav.app.playback.chapterSleepTarget
import se.soundnav.app.playback.PlaybackCommands
import se.soundnav.app.playback.CastState
import se.soundnav.app.ui.common.rememberMusicExclusions
import se.soundnav.app.ui.common.BottomMenuBarHeight
import se.soundnav.app.ui.common.DoneOverlay
import se.soundnav.app.ui.common.LocalSoundnavToastHostState
import se.soundnav.app.ui.common.SoundnavToastHost
import se.soundnav.app.ui.common.SoundnavToastHostState
import se.soundnav.app.ui.common.showMessage
import se.soundnav.app.ui.common.ItemAction
import se.soundnav.app.ui.common.ItemActionIcons
import se.soundnav.app.ui.common.ItemActionsSheet
import se.soundnav.app.ui.common.OverflowTarget
import se.soundnav.app.ui.common.PlaylistPickerSheet
import se.soundnav.app.ui.common.ProvideScrollToTopHandler
import se.soundnav.app.ui.common.ScrollToTopFab
import se.soundnav.app.ui.common.SongInfoSheet
import se.soundnav.app.ui.audiobooks.AudiobooksScreen
import se.soundnav.app.ui.audiobooks.AudiobooksViewModel
import se.soundnav.app.ui.audiobooks.AudiobooksViewModelFactory
import se.soundnav.app.ui.audiobooks.AudiobookAuthorDetailScreen
import se.soundnav.app.ui.audiobooks.AudiobookBookDetailScreen
import se.soundnav.app.ui.audiobooks.AudiobookCollectionDetailScreen
import se.soundnav.app.ui.audiobooks.SeriesDetailScreen
import se.soundnav.app.ui.collection.CollectionDetailScreen
import se.soundnav.app.ui.collection.CollectionKind
import se.soundnav.app.ui.create.CreateCollectionDialog
import se.soundnav.app.ui.create.CreateOptionsContext
import se.soundnav.app.ui.create.ChooseImportedPlaylistDialog
import se.soundnav.app.ui.create.ExternalPlaylistImportDialog
import se.soundnav.app.ui.create.CreateOptionsSheet
import se.soundnav.app.ui.create.RadioBuilderDialog
import se.soundnav.app.ui.create.CreateSeriesDialog
import se.soundnav.app.ui.home.homeColorBackdrop
import se.soundnav.app.ui.home.HomeContentFilterPills
import se.soundnav.app.ui.home.HomeScreen
import se.soundnav.app.ui.home.HomeSectionScreen
import se.soundnav.app.ui.library.DeviceMusicScreen
import se.soundnav.app.ui.library.LibraryScreen
import se.soundnav.app.ui.library.LibrarySourceMode
import se.soundnav.app.ui.library.LibraryViewModel
import se.soundnav.app.ui.library.LibraryViewModelFactory
import se.soundnav.app.ui.library.nextDefaultPlaylistName
import se.soundnav.app.ui.navigation.BottomNavTabContent
import se.soundnav.app.ui.navigation.SoundnavDestination
import se.soundnav.app.ui.navigation.bottomNavBackdropBlur
import se.soundnav.app.ui.navigation.bottomNavBarHeight
import se.soundnav.app.ui.navigation.iconPairFor
import se.soundnav.app.ui.navigation.isBottomTabRoute
import se.soundnav.app.ui.navigation.isNestedDetailRoute
import se.soundnav.app.ui.navigation.selectedBottomTabRoute
import se.soundnav.app.ui.navigation.soundnavBottomTabs
import se.soundnav.app.ui.common.HintCalloutOverlay
import se.soundnav.app.ui.common.HintCalloutPointerDirection
import se.soundnav.app.ui.player.LocalMiniPlayerOverlap
import se.soundnav.app.ui.player.MiniPlayerFloatingMargin
import se.soundnav.app.ui.player.miniPlayerBarHeight
import se.soundnav.app.ui.common.soundnavSearchFieldHeight
import se.soundnav.app.ui.player.SoundnavCastButton
import se.soundnav.app.ui.player.SoundnavFullScreenPlayer
import se.soundnav.app.ui.player.bookTrackTiming
import se.soundnav.app.ui.player.SoundnavMiniPlayer
import se.soundnav.app.data.local.SavedAudiobookSeek
import se.soundnav.app.ui.player.ProgressConflictNotice
import se.soundnav.app.ui.player.SeekUndoBanner
import androidx.compose.ui.platform.LocalAccessibilityManager
import se.soundnav.app.ui.player.PlaybackStatusBanner
import se.soundnav.app.ui.player.SoundnavPlaybackViewModel
import se.soundnav.app.ui.player.SoundnavPlaybackViewModelFactory
import se.soundnav.app.ui.playlist.PlaylistDetailScreen
import se.soundnav.app.ui.playlist.buildPlaylistRows
import se.soundnav.app.ui.search.SearchScreen
import se.soundnav.app.ui.search.GenreDetailScreen
import se.soundnav.app.ui.search.SearchTopBarField
import se.soundnav.app.ui.search.SearchViewModel
import se.soundnav.app.ui.search.SearchViewModelFactory
import se.soundnav.app.ui.stats.StatsScreen
import se.soundnav.app.ui.stats.StatsSourceFilter
import se.soundnav.app.ui.stats.StatsSourcePills
import se.soundnav.app.ui.stats.StatsViewModel
import se.soundnav.app.ui.stats.StatsViewModelFactory
import se.soundnav.app.ui.settings.SettingsCategory
import se.soundnav.app.ui.settings.SettingsHubFooterRow
import se.soundnav.app.ui.settings.SettingsHubGroup
import se.soundnav.app.ui.settings.SettingsHubRow
import se.soundnav.app.ui.settings.SettingsHubSection
import se.soundnav.app.ui.notifications.NotificationInboxActions
import se.soundnav.app.ui.notifications.NotificationInboxButton
import se.soundnav.app.ui.notifications.NotificationInboxScreen
import se.soundnav.app.ui.settings.SettingsScreen
import se.soundnav.app.ui.settings.SettingsSearchField
import se.soundnav.app.ui.settings.SettingsSearchResults
import se.soundnav.app.ui.settings.SettingsTileColors
import se.soundnav.app.ui.settings.parent
import se.soundnav.app.ui.theme.DownloadedGreen
import se.soundnav.app.ui.theme.PitchBlack
import se.soundnav.app.ui.theme.OnSoundnavPurple
import se.soundnav.app.data.local.SoundnavAccentColor
import se.soundnav.app.data.local.SoundnavThemeMode
import se.soundnav.app.ui.theme.SoundnavPurple
import se.soundnav.app.ui.theme.SoundnavPurpleLight
import se.soundnav.app.ui.theme.LocalBottomNavSelectionStyle
import se.soundnav.app.ui.theme.motionAllowsBounce
import se.soundnav.app.ui.theme.motionSpring
import se.soundnav.app.ui.theme.motionTween
import androidx.navigation.NavType

private val TopBarHeight = 48.dp
private val SearchTopBarBottomPadding = 8.dp
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MainScreen(
    container: AppContainer,
    context: Context,
    scheduledAppearance: ScheduledAppearance? = null,
    scheduledProfileName: String? = null,
    onAppearanceRandomized: () -> Unit = {},
    onAccentColorChanged: (SoundnavAccentColor) -> Unit = {},
    onOnAccentColorChanged: (se.soundnav.app.data.local.SoundnavOnAccentColor) -> Unit = {},
    onThemeModeChanged: (SoundnavThemeMode) -> Unit = {},
    onHapticLevelChanged: (se.soundnav.app.data.local.HapticFeedbackLevel) -> Unit = {},
    onBottomNavOpacityChanged: (BottomNavOpacityLevel) -> Unit = {},
    onBottomNavSelectionStyleChanged: (BottomNavSelectionStyle) -> Unit = {},
    onArtworkTreatmentChanged: (ArtworkTreatment) -> Unit = {},
    onNowPlayingIndicatorStyleChanged: (NowPlayingIndicatorStyle) -> Unit = {},
    onLibraryDensityChanged: (LibraryDensityLevel) -> Unit = {},
    onMotionIntensityChanged: (MotionIntensityLevel) -> Unit = {},
    onCoverCornerStyleChanged: (CoverCornerStyle) -> Unit = {},
    onFullPlayerLookChanged: (FullPlayerLookPreset) -> Unit = {},
    onMiniPlayerColorModeChanged: (PlayerColorMode) -> Unit = {},
    onMiniPlayerSolidColorChanged: (SoundnavAccentColor) -> Unit = {},
    onMiniPlayerPlayButtonStyleChanged: (MiniPlayerPlayButtonStyle) -> Unit = {},
    onFullPlayerColorModeChanged: (PlayerColorMode) -> Unit = {},
    onFullPlayerSolidColorChanged: (SoundnavAccentColor) -> Unit = {},
    onStatsChartThemeChanged: (StatsChartTheme) -> Unit = {},
    onMatchAccentToCoverChanged: (Boolean) -> Unit = {},
    onCoverAccentOverrideChanged: (androidx.compose.ui.graphics.Color?) -> Unit = {},
    onOrientationLockChanged: () -> Unit = {},
    onHomeStatusBackdropChanged: (Boolean) -> Unit = {},
) {
    val navController = rememberNavController()
    val toastHostState = remember { SoundnavToastHostState() }
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var drawerSettingsCategory by remember { mutableStateOf<SettingsCategory?>(null) }
    var settingsDrawerBackInterceptor by remember { mutableStateOf<(() -> Boolean)?>(null) }
    val libraryViewModel: LibraryViewModel = viewModel(factory = LibraryViewModelFactory(container))
    val libraryState by libraryViewModel.uiState.collectAsStateWithLifecycle()
    val audiobooksViewModel: AudiobooksViewModel = viewModel(
        factory = AudiobooksViewModelFactory(container),
    )
    val audiobooksState by audiobooksViewModel.uiState.collectAsStateWithLifecycle()
    val autoOffline by container.downloadPreferenceStore.autoOfflineLibrary.collectAsStateWithLifecycle()
    if (autoOffline.music || autoOffline.audiobooks) {
        val connectivity = remember(container) { NetworkConnectivity.changes(container.applicationContext) }
        val connected by connectivity.collectAsStateWithLifecycle(
            initialValue = remember(container) { NetworkConnectivity.isNetworkConnected(container.applicationContext) },
        )
        LaunchedEffect(connected, autoOffline) {
            libraryViewModel.applyAutomaticOfflineView(autoOffline.music && !connected)
            audiobooksViewModel.applyAutomaticOfflineView(autoOffline.audiobooks && !connected)
        }
    } else {
        LaunchedEffect(Unit) {
            libraryViewModel.applyAutomaticOfflineView(false)
            audiobooksViewModel.applyAutomaticOfflineView(false)
        }
    }

    val searchViewModel: SearchViewModel = viewModel(factory = SearchViewModelFactory(container))
    val searchState by searchViewModel.uiState.collectAsStateWithLifecycle()
    val statsViewModel: StatsViewModel = viewModel(factory = StatsViewModelFactory(container))
    val statsState by statsViewModel.uiState.collectAsStateWithLifecycle()
    var statsSourceFilter by rememberSaveable { mutableStateOf(StatsSourceFilter.ALL) }
    val playbackViewModel: SoundnavPlaybackViewModel = viewModel(
        factory = SoundnavPlaybackViewModelFactory(context, container.audiobookSeekUndoStore),
    )
    val playbackState by playbackViewModel.uiState.collectAsStateWithLifecycle()
    val undoRevision by container.audiobookSeekUndoStore.revision.collectAsStateWithLifecycle()
    val undoBookId = container.audiobookshelfRepository.bookIdFromTrackId(playbackState.currentTrackId.orEmpty())
    val undoScope = container.audiobookSeekUndoStore.currentScope()
    val previousSeek = remember(undoRevision, undoBookId, undoScope) {
        undoBookId?.let { container.audiobookSeekUndoStore.get(it) }
    }
    val progressRevision by container.audiobookProgressStore.revision.collectAsStateWithLifecycle()
    val progressConflict = remember(progressRevision, undoScope) {
        // Off by default: the device position wins silently (Settings → Audiobooks).
        if (!container.audiobooksPreferenceStore.isAskOnProgressConflictEnabled()) null
        else container.audiobookProgressStore.conflicts().firstOrNull()
    }
    var showProgressConflict by remember(progressConflict?.bookId) { mutableStateOf(true) }
    var seekUndoNotice by remember { mutableStateOf<SavedAudiobookSeek?>(null) }
    val accessibilityManager = LocalAccessibilityManager.current
    val undoNoticeDuration = accessibilityManager?.calculateRecommendedTimeoutMillis(
        15_000L, containsIcons = true, containsText = true, containsControls = true,
    ) ?: 15_000L
    LaunchedEffect(seekUndoNotice?.id, undoBookId, undoScope) {
        val point = seekUndoNotice ?: return@LaunchedEffect
        if (point.bookId != undoBookId || point.scope != undoScope) {
            seekUndoNotice = null
        } else {
            delay(undoNoticeDuration)
            if (seekUndoNotice?.id == point.id) seekUndoNotice = null
        }
    }
    fun undoTimelineSeek(point: SavedAudiobookSeek) {
        if (playbackViewModel.undoSeek(point)) seekUndoNotice = null
        else scope.launch { toastHostState.showMessage(context.getString(R.string.player_seek_restore_failed)) }
    }
    // "Continue here" offer for music or an audiobook last played on another device.
    var handoffOffer by remember { mutableStateOf<se.soundnav.app.data.sync.HandoffOffer?>(null) }
    var handoffCheckedAtMs by remember { mutableStateOf(0L) }
    fun checkHandoffOffer() {
        val now = android.os.SystemClock.elapsedRealtime()
        if (handoffCheckedAtMs != 0L && now - handoffCheckedAtMs < HANDOFF_RECHECK_MS) return
        handoffCheckedAtMs = now
        scope.launch {
            val state = playbackViewModel.uiState.value
            val offer = container.deviceHandoff.findOffer(
                se.soundnav.app.data.sync.LocalPlaybackSnapshot(state.isPlaying, state.currentTrackId, state.positionMs),
            )
            if (!playbackViewModel.uiState.value.isPlaying) handoffOffer = offer
        }
    }
    LaunchedEffect(playbackState.isPlaying) {
        if (playbackState.isPlaying) handoffOffer = null
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        // The service can outlive this Activity and its ViewModels. Rebind so its existing
        // player queue immediately repopulates the mini player after returning to the app.
        playbackViewModel.reconnectToSession()
        checkHandoffOffer()
    }

    var showFullScreenPlayer by remember { mutableStateOf(false) }
    var versionTapCount by remember { mutableIntStateOf(0) }
    var settingsSearchQuery by remember { mutableStateOf("") }
    val settingsQueuedDownloads by container.downloadQueueStore.queue.collectAsStateWithLifecycle()
    var miniPlayerGestureHintShown by remember {
        mutableStateOf(container.appPreferenceStore.isMiniPlayerGestureHintShown())
    }
    var dockedMiniPlayer by remember { mutableStateOf(false) }
    var miniPlayerStyle by remember { mutableStateOf(container.appPreferenceStore.getMiniPlayerStyle()) }
    var miniPlayerCompact by remember { mutableStateOf(container.appPreferenceStore.isMiniPlayerCompact()) }
    val effectiveMiniPlayerCompact = scheduledAppearance?.miniPlayerCompact ?: miniPlayerCompact
    val effectiveMiniPlayerStyle = scheduledAppearance?.miniPlayerStyle ?: miniPlayerStyle
    val miniBarHeight = miniPlayerBarHeight(effectiveMiniPlayerStyle, effectiveMiniPlayerCompact)
    val miniPlayerCanDock = effectiveMiniPlayerStyle != MiniPlayerStyle.JOINED
    val miniPlayerDocked = dockedMiniPlayer && miniPlayerCanDock
    LaunchedEffect(miniPlayerCanDock) {
        if (!miniPlayerCanDock) dockedMiniPlayer = false
    }
    var bottomNavIcons by remember {
        mutableStateOf(container.appPreferenceStore.getBottomNavIconPreferences())
    }
    var bottomNavTabOrder by remember {
        mutableStateOf(container.appPreferenceStore.getBottomNavTabOrder())
    }
    var compactGenreGridEnabled by remember {
        mutableStateOf(container.appPreferenceStore.isCompactGenreGridEnabled())
    }
    var genreCoversEnabled by remember {
        mutableStateOf(container.appPreferenceStore.isGenreCoversEnabled())
    }
    var searchFieldStyle by remember {
        mutableStateOf(container.appPreferenceStore.getSearchFieldStyle())
    }
    var filterPillStyle by remember {
        mutableStateOf(container.appPreferenceStore.getFilterPillStyle())
    }
    var bottomNavOpacityLevel by remember {
        mutableStateOf(container.appPreferenceStore.getBottomNavOpacityLevel())
    }
    var bottomNavSelectionStyle by remember {
        mutableStateOf(container.appPreferenceStore.getBottomNavSelectionStyle())
    }
    var artworkTreatment by remember {
        mutableStateOf(container.appPreferenceStore.getArtworkTreatment())
    }
    var nowPlayingIndicatorStyle by remember {
        mutableStateOf(container.appPreferenceStore.getNowPlayingIndicatorStyle())
    }
    var libraryDensityLevel by remember {
        mutableStateOf(container.appPreferenceStore.getLibraryDensityLevel())
    }
    var motionIntensityLevel by remember {
        mutableStateOf(container.appPreferenceStore.getMotionIntensityLevel())
    }
    var matchAccentToCover by remember {
        mutableStateOf(container.appPreferenceStore.isMatchAccentToCoverEnabled())
    }
    var fullPlayerLook by remember {
        mutableStateOf(container.appPreferenceStore.getFullPlayerLookPreset())
    }
    var coverCornerStyle by remember {
        mutableStateOf(container.appPreferenceStore.getCoverCornerStyle())
    }
    var bottomNavLabelMode by remember {
        mutableStateOf(container.appPreferenceStore.getBottomNavLabelMode())
    }
    var statsChartTheme by remember {
        mutableStateOf(container.appPreferenceStore.getStatsChartTheme())
    }
    val effectiveCompactGenreGrid = scheduledAppearance?.compactGenreGridEnabled ?: compactGenreGridEnabled
    val effectiveBottomNavOpacity = scheduledAppearance?.bottomNavOpacity ?: bottomNavOpacityLevel
    val bottomNavBlurEnabled = isBottomNavBlurSupported && LocalAppearanceOptions.current.bottomNavBlur
    val bottomNavPalette = bottomNavColors(
        colors = LocalSoundnavColors.current,
        preference = LocalAppearanceOptions.current.bottomNavColor,
        opacity = effectiveBottomNavOpacity.alpha,
        accent = SoundnavPurple,
        blurEnabled = bottomNavBlurEnabled,
    )
    val effectiveBottomNavIcons = scheduledAppearance?.bottomNavIcons ?: bottomNavIcons
    val effectiveBottomNavTabOrder = scheduledAppearance?.bottomNavTabOrder ?: bottomNavTabOrder
    val effectiveMatchAccentToCover = scheduledAppearance?.matchAccentToCover ?: matchAccentToCover
    val effectiveBottomNavLabelMode = scheduledAppearance?.bottomNavLabelMode ?: bottomNavLabelMode
    val effectiveBottomNavSelectionStyle = LocalBottomNavSelectionStyle.current
    val bottomBarHeight = bottomNavBarHeight(
        preferredHeight = LocalAppearanceOptions.current.bottomNavHeight.heightDp.dp,
        showLabels = effectiveBottomNavLabelMode.showLabels,
        selectionStyle = effectiveBottomNavSelectionStyle,
    )

    LaunchedEffect(effectiveMatchAccentToCover, playbackState.artworkUri, playbackState.hasActiveTrack) {
        if (!effectiveMatchAccentToCover || !playbackState.hasActiveTrack) {
            onCoverAccentOverrideChanged(null)
            return@LaunchedEffect
        }
        onCoverAccentOverrideChanged(
            extractCoverAccentColor(context, playbackState.artworkUri),
        )
    }

    LaunchedEffect(Unit) {
        CastState.failures.collect { message ->
            toastHostState.showWarning(message)
        }
    }

    var availableUpdate by remember { mutableStateOf<se.soundnav.app.data.update.AvailableUpdate?>(null) }
    LaunchedEffect(Unit) {
        // Debug builds are installed next to releases and should not nag about them.
        if (BuildConfig.DEBUG) return@LaunchedEffect
        val updatePrefs = container.updatePreferenceStore
        val now = System.currentTimeMillis()
        if (!updatePrefs.isAutoCheckDue(now)) return@LaunchedEffect
        runCatching { container.updateChecker.check() }.onSuccess { update ->
            updatePrefs.markChecked(now)
            if (update != null && update.version != updatePrefs.skippedVersion()) {
                availableUpdate = update
            }
        }
    }
    fun checkForUpdatesNow() {
        scope.launch {
            runCatching { container.updateChecker.check() }
                .onSuccess { update ->
                    container.updatePreferenceStore.markChecked(System.currentTimeMillis())
                    if (update != null) {
                        availableUpdate = update
                    } else {
                        toastHostState.showSuccess(context.getString(R.string.update_up_to_date))
                    }
                }
                .onFailure { error ->
                    if (error is CancellationException) throw error
                    toastHostState.showWarning(context.getString(R.string.update_check_failed))
                }
        }
    }
    availableUpdate?.let { update ->
        se.soundnav.app.ui.update.UpdateAvailableDialog(
            update = update,
            onDownload = {
                availableUpdate = null
                runCatching {
                    context.startActivity(
                        android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(update.downloadUrl))
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }.onFailure {
                    scope.launch { toastHostState.showWarning(context.getString(R.string.update_open_failed)) }
                }
            },
            onSkipVersion = {
                container.updatePreferenceStore.skipVersion(update.version)
                availableUpdate = null
            },
            onDismiss = { availableUpdate = null },
        )
    }

    var showRadioBuilder by rememberSaveable { mutableStateOf(false) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var showCreateSeries by remember { mutableStateOf(false) }
    var createSeriesBooks by remember {
        mutableStateOf<List<se.soundnav.app.data.audiobookshelf.AbsBook>>(emptyList())
    }
    var createSeriesPreselectedBookIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var createSeriesLoading by remember { mutableStateOf(false) }
    var createSeriesSaving by remember { mutableStateOf(false) }
    var showCreateCollection by remember { mutableStateOf(false) }
    var createCollectionBooks by remember {
        mutableStateOf<List<se.soundnav.app.data.audiobookshelf.AbsBook>>(emptyList())
    }
    var createCollectionPreselectedBookIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var createCollectionLoading by remember { mutableStateOf(false) }
    var createCollectionSaving by remember { mutableStateOf(false) }
    var collectionMembershipEpoch by remember { mutableStateOf(0) }
    var showDeletePlaylistsConfirm by remember { mutableStateOf(false) }
    var showDeleteBooksConfirm by remember { mutableStateOf(false) }
    var playlistToDelete by remember { mutableStateOf<Playlist?>(null) }
    var playlistDeleteReturnsToLibrary by remember { mutableStateOf(false) }
    var seriesToDelete by remember {
        mutableStateOf<se.soundnav.app.data.audiobookshelf.AbsSeries?>(null)
    }
    var homeRefreshToken by remember { mutableIntStateOf(0) }
    val defaultHomeFilter = remember(homeRefreshToken) { container.appPreferenceStore.getDefaultHomeFilter() }
    var homeContentFilter by rememberSaveable(defaultHomeFilter) { mutableStateOf(defaultHomeFilter) }
    var seriesDetailRefreshToken by remember { mutableIntStateOf(0) }
    var overflowTarget by remember { mutableStateOf<OverflowTarget?>(null) }
    var absEditBook by remember {
        mutableStateOf<se.soundnav.app.data.audiobookshelf.AbsBook?>(null)
    }
    var absEditSeriesOrder by remember {
        mutableStateOf<OverflowTarget.AbsBookItem?>(null)
    }
    var absDeleteBook by remember {
        mutableStateOf<se.soundnav.app.data.audiobookshelf.AbsBook?>(null)
    }
    var absBookInfo by remember {
        mutableStateOf<se.soundnav.app.data.audiobookshelf.AbsBook?>(null)
    }
    var absEditCollection by remember {
        mutableStateOf<se.soundnav.app.data.audiobookshelf.AbsCollection?>(null)
    }
    var absDeleteCollection by remember {
        mutableStateOf<se.soundnav.app.data.audiobookshelf.AbsCollection?>(null)
    }
    var playlistPickerSongs by remember { mutableStateOf<List<Song>?>(null) }
    var playlistPickerFromSelection by remember { mutableStateOf(false) }
    var pickerPlaylists by remember { mutableStateOf<List<Playlist>>(emptyList()) }
    var pickerLoading by remember { mutableStateOf(false) }
    var songInfoTarget by remember { mutableStateOf<Song?>(null) }
    var ratingTarget by remember { mutableStateOf<Song?>(null) }
    /** Ratings set in this session, so reopening the dialog shows the new value. */
    var localRatings by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var songLiked by remember { mutableStateOf(false) }
    var albumLiked by remember { mutableStateOf(false) }
    var playerLiked by remember { mutableStateOf(false) }
    var playerAbsChapters by remember {
        mutableStateOf<List<AbsChapter>>(emptyList())
    }
    var audiobookPlayJob by remember { mutableStateOf<Job?>(null) }
    var retryPlaybackRequest by remember { mutableStateOf<(() -> Unit)?>(null) }
    var playerAbsTracks by remember { mutableStateOf<List<Song>>(emptyList()) }
    var playerBookDurationSeconds by remember { mutableStateOf<Double?>(null) }
    var playerAbsBookId by remember { mutableStateOf<String?>(null) }
    var playerAbsBookmarks by remember { mutableStateOf<List<AbsBookmark>>(emptyList()) }
    var playerBookmarkNotes by remember { mutableStateOf<Map<Long, String>>(emptyMap()) }
    var searchFocusToken by remember { mutableIntStateOf(0) }
    var searchFocusConsumed by remember { mutableIntStateOf(0) }
    var doneOverlayToken by remember { mutableIntStateOf(0) }
    var isDoneOverlayVisible by remember { mutableStateOf(false) }
    var showScrollToTop by remember { mutableStateOf(false) }
    var onScrollToTop by remember { mutableStateOf<(() -> Unit)?>(null) }
    val offlineState by container.offlineLibrary.state.collectAsStateWithLifecycle()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isNotificationInbox = currentRoute == SoundnavDestination.NOTIFICATION_INBOX
    // Keep the backdrop and its insets stable while Home and the inbox slide.
    val showHomeColorBackdrop = (isBottomTabRoute(currentRoute) || isNotificationInbox) &&
        LocalAppearanceOptions.current.homeColorBackdrop
    val isHomeBackdropExposed = showHomeColorBackdrop && !showFullScreenPlayer &&
        drawerState.currentValue == DrawerValue.Closed && drawerState.targetValue == DrawerValue.Closed
    LaunchedEffect(isHomeBackdropExposed) { onHomeStatusBackdropChanged(isHomeBackdropExposed) }
    val selectedBottomTab = remember(navBackStackEntry) {
        selectedBottomTabRoute(
            backStackRoutes = navController.currentBackStack.value.map { it.destination.route },
            currentRoute = currentRoute,
        )
    }
    // Tablets and landscape phones get the tabs at the side instead of along the bottom.
    val useSideNavigation = LocalConfiguration.current.screenWidthDp >= SIDE_NAVIGATION_MIN_WIDTH_DP
    val showTabs = isBottomTabRoute(currentRoute) || isNestedDetailRoute(currentRoute)
    val showBottomBar = showTabs && !useSideNavigation
    val openTab: (SoundnavDestination) -> Unit = { destination ->
        showCreateSheet = false
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }
    fun openNotificationSettings() {
        drawerSettingsCategory = SettingsCategory.Notifications
        scope.launch { drawerState.open() }
    }

    var audiobooksTabVisible by remember {
        mutableStateOf(container.isAudiobooksTabVisible())
    }
    var musicTabVisible by remember {
        mutableStateOf(container.isMusicTabVisible())
    }
    var statsTabVisible by remember {
        mutableStateOf(container.isStatsTabVisible())
    }
    var startupTabOpened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(currentRoute) {
        val tab = BottomNavTabId.fromStorage(currentRoute)
        if (!startupTabOpened && currentRoute != null) {
            startupTabOpened = true
            if (tab == BottomNavTabId.Home) {
                val prefs = container.appPreferenceStore
                val initialTab = prefs.getStartupTab().resolve(
                    lastTab = prefs.getLastBottomTab(),
                    musicVisible = musicTabVisible,
                    audiobooksVisible = audiobooksTabVisible,
                    statsVisible = statsTabVisible,
                )
                if (initialTab != BottomNavTabId.Home) {
                    navController.navigate(initialTab.storageValue) { launchSingleTop = true }
                    return@LaunchedEffect
                }
            }
        }
        if (tab != null) container.appPreferenceStore.setLastBottomTab(tab)
    }
    val showTopBar = currentRoute != SoundnavDestination.DEVICE_MUSIC &&
        currentRoute?.startsWith("playlist/") != true &&
        currentRoute?.startsWith("album/") != true &&
        currentRoute?.startsWith("artist/") != true &&
        currentRoute?.startsWith("genre/") != true &&
        currentRoute?.startsWith("home-section/") != true &&
        currentRoute?.startsWith("series/") != true &&
        currentRoute?.startsWith("audiobook-collection/") != true &&
        currentRoute?.startsWith("audiobook-author/") != true &&
        currentRoute?.startsWith("audiobook/") != true
    val librarySelecting =
        currentRoute == SoundnavDestination.Music.route && libraryState.isSelectionMode
    val audiobooksSelecting =
        currentRoute == SoundnavDestination.Audiobooks.route && audiobooksState.isSelectionMode
    val createOptionsContext = when (currentRoute) {
        SoundnavDestination.Music.route -> CreateOptionsContext.Music
        SoundnavDestination.Audiobooks.route ->
            if (audiobooksState.backendConfigured) CreateOptionsContext.Audiobooks else null
        else -> null
    }
    val canShowCreateFab = createOptionsContext != null
    val searchSelecting =
        currentRoute == SoundnavDestination.Search.route && searchState.isSelectionMode
    val selectedLibrarySongs = libraryState.songs.filter { it.id in libraryState.selectedIds }
    val selectedSearchSongs = searchState.musicResults.filter { it.id in searchState.selectedSongIds }
    val selectedAudiobookBooks = audiobooksState.books.filter { it.id in audiobooksState.selectedBookIds }
    val selectedSearchBooks = searchState.audiobookResults.filter { it.id in searchState.selectedBookIds }
    val selectedBooks = if (audiobooksSelecting) selectedAudiobookBooks else selectedSearchBooks

    LaunchedEffect(drawerState) {
        var wasOpen = drawerState.currentValue == DrawerValue.Open
        snapshotFlow { drawerState.currentValue }
            .distinctUntilChanged()
            .collect { value ->
                if (wasOpen && value == DrawerValue.Closed) {
                    drawerSettingsCategory = null
                    settingsDrawerBackInterceptor = null
                }
                wasOpen = value == DrawerValue.Open
            }
    }

    LaunchedEffect(audiobooksTabVisible, musicTabVisible, currentRoute) {
        if (!audiobooksTabVisible && currentRoute == SoundnavDestination.Audiobooks.route) {
            val destination = if (musicTabVisible) {
                SoundnavDestination.Music.route
            } else {
                SoundnavDestination.Home.route
            }
            navController.navigate(destination) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    LaunchedEffect(musicTabVisible, audiobooksTabVisible, currentRoute) {
        if (!musicTabVisible && currentRoute == SoundnavDestination.Music.route) {
            val destination = if (audiobooksTabVisible) {
                SoundnavDestination.Audiobooks.route
            } else {
                SoundnavDestination.Home.route
            }
            navController.navigate(destination) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    LaunchedEffect(statsTabVisible, currentRoute) {
        if (!statsTabVisible && currentRoute == SoundnavDestination.Stats.route) {
            navController.navigate(SoundnavDestination.Home.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    LaunchedEffect(currentRoute) {
        if (currentRoute != SoundnavDestination.Music.route &&
            currentRoute != SoundnavDestination.Audiobooks.route
        ) {
            showCreateSheet = false
        }
        if (currentRoute != SoundnavDestination.Music.route) {
            libraryViewModel.clearSelection()
            showDeletePlaylistsConfirm = false
        }
        if (currentRoute != SoundnavDestination.Audiobooks.route) {
            audiobooksViewModel.clearSelection()
        }
        if (currentRoute != SoundnavDestination.Search.route) {
            searchViewModel.clearSelection()
        }
        if (currentRoute == SoundnavDestination.Search.route) {
            // Allow autofocus once per visit to Search, not on every recomposition.
            searchFocusToken++
        }
        if (currentRoute == SoundnavDestination.Audiobooks.route) {
            audiobooksViewModel.refresh()
        }
    }

    LaunchedEffect(overflowTarget) {
        when (val target = overflowTarget) {
            is OverflowTarget.SongItem -> {
                songLiked = target.song.starred ||
                    runCatching { container.repository.isStarred(target.song.id) }.getOrDefault(false)
            }
            is OverflowTarget.AlbumItem -> {
                albumLiked = runCatching {
                    container.repository.isAlbumStarred(target.album.id)
                }.getOrDefault(false)
            }
            else -> Unit
        }
    }

    LaunchedEffect(playbackState.currentTrackId) {
        val trackId = playbackState.currentTrackId
        if (trackId.isNullOrBlank()) {
            playerLiked = false
            dockedMiniPlayer = false
            playerAbsChapters = emptyList()
            playerAbsTracks = emptyList()
            playerAbsBookId = null
            playerBookDurationSeconds = null
            playerAbsBookmarks = emptyList()
            playerBookmarkNotes = emptyMap()
            return@LaunchedEffect
        }
        val bookId = container.audiobookshelfRepository.bookIdFromTrackId(trackId)
        playerLiked = bookId == null && !isDeviceMusicTrack(trackId) &&
            runCatching { container.repository.isStarred(trackId) }.getOrDefault(false)
        if (bookId == null) {
            playerAbsChapters = emptyList()
            playerAbsTracks = emptyList()
            playerAbsBookId = null
            playerBookDurationSeconds = null
            playerAbsBookmarks = emptyList()
            playerBookmarkNotes = emptyMap()
        } else {
            if (playerAbsBookId != bookId) {
                playerAbsChapters = emptyList()
                playerBookDurationSeconds = null
            }
            playerAbsBookId = bookId
            playerAbsTracks = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                container.offlineLibrary.offlineBookTracks(bookId)
            }.ifEmpty { runCatching { container.audiobookshelfRepository.getBookTracks(bookId) }.getOrDefault(emptyList()) }
            if (!se.soundnav.app.data.network.NetworkConnectivity.isNetworkConnected(context)) {
                playerAbsBookmarks = emptyList()
                playerBookmarkNotes = emptyMap()
                return@LaunchedEffect
            }
            val detail = runCatching {
                container.audiobookshelfRepository.getBookDetail(bookId)
            }.getOrNull()
            currentCoroutineContext().ensureActive()
            playerAbsChapters = detail?.chapters.orEmpty()
            playerBookDurationSeconds = detail?.book?.durationSeconds
            playerAbsBookmarks = runCatching {
                container.audiobookshelfRepository.getBookmarksForBook(bookId)
            }.getOrDefault(emptyList())
            playerBookmarkNotes = playerAbsBookmarks.associate { bookmark ->
                kotlin.math.round(bookmark.timeSeconds).toLong() to
                    container.bookmarkNotesStore.get(bookId, bookmark.timeSeconds)
            }
        }
    }

    LaunchedEffect(doneOverlayToken) {
        if (doneOverlayToken > 0) {
            isDoneOverlayVisible = true
            delay(1_250)
            isDoneOverlayVisible = false
        }
    }

    fun showDoneOverlay() {
        doneOverlayToken++
    }

    fun showDownloadError(e: Exception) {
        val messageRes = downloadErrorMessageRes(e, R.string.item_action_download_failed)
        scope.launch {
            toastHostState.showMessage(context.getString(messageRes))
        }
    }

    val exportImportService = container.collectionImport
    var showPlaylistImport by rememberSaveable { mutableStateOf(false) }
    var playlistChoices by remember { mutableStateOf(emptyList<SoundnavExportDocument>()) }
    var pendingImportType by rememberSaveable { mutableStateOf<SoundnavExportType?>(null) }

    fun finishImport(type: SoundnavExportType, result: ImportResult) {
        showCreateSheet = false
        showDoneOverlay()
        scope.launch {
            toastHostState.showMessage(context.getString(
                if (type == SoundnavExportType.Playlist) R.string.playlist_import_result
                else R.string.export_import_result,
                result.name, result.restoredCount, result.skippedCount,
            ))
        }
        when (type) {
            SoundnavExportType.Playlist -> {
                libraryViewModel.refresh()
                result.playlistId?.let { playlistId ->
                    navController.navigate(SoundnavDestination.playlistDetail(playlistId, result.name))
                }
            }
            SoundnavExportType.Series -> {
                audiobooksViewModel.refreshSeries()
                result.seriesId?.let { seriesId ->
                    navController.navigate(SoundnavDestination.seriesDetail(seriesId, result.name))
                }
            }
        }
    }

    suspend fun importDocument(document: SoundnavExportDocument, expectedType: SoundnavExportType) {
        if (document.type != expectedType) {
            val label = when (expectedType) {
                SoundnavExportType.Playlist -> R.string.export_import_type_playlist
                SoundnavExportType.Series -> R.string.export_import_type_series
            }
            toastHostState.showMessage(context.getString(R.string.export_import_wrong_type, context.getString(label)))
            return
        }
        val result = when (expectedType) {
            SoundnavExportType.Playlist -> exportImportService.importPlaylist(document)
            SoundnavExportType.Series -> exportImportService.importSeries(document)
        }
        finishImport(expectedType, result)
    }

    val importCollection = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        val expectedType = pendingImportType
        pendingImportType = null
        if (uri == null || expectedType == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val documents = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val json = context.contentResolver.openInputStream(uri)?.use { input ->
                        input.source().buffer().use { source ->
                            require(!source.request(16L * 1024 * 1024 + 1)) { "Playlist file too large" }
                            source.readUtf8()
                        }
                    } ?: throw IllegalArgumentException("Invalid import file")
                    if (expectedType == SoundnavExportType.Playlist) decodePlaylistFile(json)
                    else listOf(decodeSoundnavExport(json))
                }
                if (documents.size > 1) playlistChoices = documents
                else importDocument(documents.single(), expectedType)
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                toastHostState.showMessage(context.getString(R.string.export_import_failed))
            }
        }
    }
    fun launchImport(type: SoundnavExportType) {
        pendingImportType = type
        importCollection.launch(arrayOf("application/json", "text/plain", "*/*"))
    }

    if (showPlaylistImport) {
        ExternalPlaylistImportDialog(
            savedApiKey = container.youtubeImportPreferences.apiKey(),
            onSelectFile = {
                showPlaylistImport = false
                launchImport(SoundnavExportType.Playlist)
            },
            onSaveApiKey = { key ->
                container.youtubeImportPreferences.saveApiKey(key)
                showPlaylistImport = false
            },
            onImportYouTube = exportImportService::importYouTube,
            onImported = { result ->
                showPlaylistImport = false
                finishImport(SoundnavExportType.Playlist, result)
            },
            onDismiss = { showPlaylistImport = false },
        )
    }

    if (playlistChoices.isNotEmpty()) {
        ChooseImportedPlaylistDialog(
            playlists = playlistChoices,
            onPick = { document ->
                playlistChoices = emptyList()
                scope.launch {
                    try {
                        importDocument(document, SoundnavExportType.Playlist)
                    } catch (cancelled: kotlinx.coroutines.CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        toastHostState.showMessage(context.getString(R.string.export_import_failed))
                    }
                }
            },
            onDismiss = { playlistChoices = emptyList() },
        )
    }

    var pendingExportJson by remember { mutableStateOf<String?>(null) }
    var pendingExportSavedRes by remember { mutableIntStateOf(R.string.playlist_export_saved) }
    var pendingExportFailedRes by remember { mutableIntStateOf(R.string.playlist_export_failed) }
    val exportCollection = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        val json = pendingExportJson
        pendingExportJson = null
        if (uri == null || json == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(json.toByteArray(Charsets.UTF_8))
            } ?: error("Could not open output stream")
            scope.launch {
                toastHostState.showMessage(context.getString(pendingExportSavedRes))
            }
        }.onFailure {
            scope.launch {
                toastHostState.showMessage(context.getString(pendingExportFailedRes))
            }
        }
    }

    fun launchPlaylistExport(playlistId: String, displayName: String) {
        scope.launch {
            try {
                val playlist = container.repository.getPlaylist(playlistId)
                val name = playlist.name.ifBlank { displayName }
                val overlay = container.playlistOverlayStore.get(playlistId)
                val exclusions = container.musicExclusionStore.current()
                val rows = buildPlaylistRows(playlist.entry, overlay)
                    .filterNot { it is se.soundnav.app.ui.playlist.PlaylistRow.Local && exclusions.hides(it.song) }
                pendingExportJson = encodeSoundnavExport(buildPlaylistExport(name, rows, overlay?.sourceUrl))
                pendingExportSavedRes = R.string.playlist_export_saved
                pendingExportFailedRes = R.string.playlist_export_failed
                exportCollection.launch(suggestedExportFilename(name, SoundnavExportType.Playlist))
            } catch (_: Exception) {
                toastHostState.showMessage(context.getString(R.string.playlist_export_failed))
            }
        }
    }

    fun launchSeriesExport(seriesId: String, displayName: String) {
        scope.launch {
            try {
                val books = container.audiobookshelfRepository.getSeriesBooks(seriesId)
                pendingExportJson = encodeSoundnavExport(buildSeriesExport(displayName, books))
                pendingExportSavedRes = R.string.series_export_saved
                pendingExportFailedRes = R.string.series_export_failed
                exportCollection.launch(suggestedExportFilename(displayName, SoundnavExportType.Series))
            } catch (_: Exception) {
                toastHostState.showMessage(context.getString(R.string.series_export_failed))
            }
        }
    }

    fun clearActiveSelection() {
        when {
            librarySelecting -> libraryViewModel.clearSelection()
            audiobooksSelecting -> audiobooksViewModel.clearSelection()
            searchSelecting -> searchViewModel.clearSelection()
        }
    }

    var pendingAfterNotificationPermission by remember { mutableStateOf<(() -> Unit)?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        container.appPreferenceStore.setNotificationsPermissionPrompted(true)
        val action = pendingAfterNotificationPermission
        pendingAfterNotificationPermission = null
        action?.invoke()
    }

    fun withNotificationPermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT < 33) {
            action()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            action()
            return
        }
        // Ask once before first play; never block playback if the user already dismissed it.
        if (container.appPreferenceStore.isNotificationsPermissionPrompted()) {
            action()
            return
        }
        pendingAfterNotificationPermission = action
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    fun startPlaybackService(intent: android.content.Intent) {
        withNotificationPermission {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
                else context.startService(intent)
                playbackViewModel.requestStarted()
            } catch (error: Exception) {
                playbackViewModel.requestFailed(error)
            }
        }
    }

    fun playMusic(songs: List<Song>, startIndex: Int, playingFrom: String, searchSelection: Boolean = false) {
        val (playable, index) = container.musicExclusionStore.current().playbackSelection(songs, startIndex, searchSelection)
        if (playable.isEmpty()) {
            scope.launch { toastHostState.showMessage(context.getString(R.string.item_action_queue_empty)) }
            return
        }
        audiobookPlayJob?.cancel()
        val intent = PlaybackCommands.playSongsIntent(context, playable, index, searchSelection = searchSelection)
        retryPlaybackRequest = { startPlaybackService(intent) }
        playbackViewModel.beginLoading(playingFrom)
        playbackViewModel.ensureConnected()
        playbackViewModel.setPlayingFrom(playingFrom)
        startPlaybackService(intent)
    }

    val startPlayback: (List<Song>, Int, String) -> Unit = { songs, index, from -> playMusic(songs, index, from) }

    fun playAudiobook(
        book: AbsBook,
        suppliedTracks: List<Song>? = null,
        startAtSeconds: Double? = null,
        toggleCurrent: Boolean = false,
    ) {
        audiobookPlayJob?.cancel()
        if (toggleCurrent && startAtSeconds == null && playbackViewModel.toggleAudiobookIfCurrent(book.id)) {
            playbackViewModel.requestStarted()
            return
        }
        retryPlaybackRequest = { playAudiobook(book, null, startAtSeconds) }
        playbackViewModel.beginLoading(book.title)
        val playbackScope = container.audiobookProgressStore.currentScope()
        audiobookPlayJob = scope.launch {
            try {
                val localTracks = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    container.offlineLibrary.offlineBookTracks(book.id)
                }
                if (localTracks.isEmpty() && container.offlineLibrary.isAbsBookDownloaded(book.id) &&
                    container.offlineBookStore.get(book.id) == null &&
                    !se.soundnav.app.data.network.NetworkConnectivity.isNetworkConnected(context)) {
                    throw se.soundnav.app.data.offline.OfflineBookMetadataException()
                }
                val playback = if (localTracks.isEmpty() && (suppliedTracks == null || startAtSeconds == null)) {
                    container.audiobookshelfRepository.getBookPlayback(book.id).also { loaded ->
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            container.offlineBookStore.remember(book.id, loaded.tracks, playbackScope)
                        }
                    }
                } else null
                if (container.audiobookProgressStore.currentScope() != playbackScope) {
                    playbackViewModel.requestStarted()
                    return@launch
                }
                val tracks = localTracks.ifEmpty { suppliedTracks ?: playback?.tracks.orEmpty() }
                if (tracks.isEmpty()) {
                    playbackViewModel.requestFailed()
                    return@launch
                }
                val resumeBook = if (startAtSeconds != null) {
                    book.copy(currentTimeSeconds = startAtSeconds, isFinished = false)
                } else {
                    // The single playback fetch includes fresh server progress and audio files.
                    val fresh = playback?.book ?: book
                    if (playback != null && fresh.progressUpdatedAt != null) container.audiobookProgressStore.acceptServerForPlayback(
                        book.id, se.soundnav.app.data.sync.RemoteAudiobookProgress(fresh.currentTimeSeconds ?: 0.0,
                            fresh.isFinished, fresh.progressUpdatedAt))
                    val bestTime = container.audiobookProgressStore
                        .resumeTimeSeconds(book.id, fresh.currentTimeSeconds)
                    fresh.copy(
                        currentTimeSeconds = bestTime ?: fresh.currentTimeSeconds,
                        isFinished = if (container.audiobookProgressStore.pendingForBook(book.id) != null ||
                            (bestTime ?: 0.0) > 0.0) false else fresh.isFinished,
                    )
                }
                val startPosition = resumeBook.resumeStartPosition(tracks)
                container.lastPlayedAudiobookStore.setLastPlayedBookId(book.id)
                playbackViewModel.ensureConnected()
                playbackViewModel.setPlayingFrom(book.title)
                startPlaybackService(
                    PlaybackCommands.playSongsIntent(
                        context = context,
                        songs = tracks,
                        startIndex = startPosition.trackIndex,
                        startPositionMs = startPosition.positionMs,
                    ),
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                playbackViewModel.requestFailed(error)
            }
        }
    }

    fun continueHandoff(offer: se.soundnav.app.data.sync.HandoffOffer) {
        container.deviceHandoff.dismiss(offer)
        handoffOffer = null
        when (offer) {
            is se.soundnav.app.data.sync.MusicHandoffOffer -> {
                audiobookPlayJob?.cancel()
                val intent = PlaybackCommands.playSongsIntent(context, offer.songs, offer.startIndex, offer.positionMs)
                retryPlaybackRequest = { startPlaybackService(intent) }
                playbackViewModel.beginLoading(offer.title)
                playbackViewModel.ensureConnected()
                playbackViewModel.setPlayingFrom(offer.deviceName ?: offer.title)
                startPlaybackService(intent)
            }
            is se.soundnav.app.data.sync.AudiobookHandoffOffer -> {
                // The other device's position wins, even if it is behind this device's.
                container.audiobookProgressStore.acceptServerForPlayback(offer.bookId, offer.remote)
                playAudiobook(
                    AbsBook(id = offer.bookId, title = offer.title, author = offer.subtitle),
                    startAtSeconds = offer.remote.currentTimeSeconds,
                )
            }
        }
    }

    fun startServiceIntent(intent: android.content.Intent) {
        startPlaybackService(intent)
    }

    fun enqueueSongs(requested: List<Song>) {
        val songs = requested.filterNot(container.musicExclusionStore.current()::hides)
        if (songs.isEmpty()) {
            throw IllegalStateException(context.getString(R.string.item_action_queue_empty))
        }
        playbackViewModel.ensureConnected()
        startPlaybackService(PlaybackCommands.addToQueueIntent(context, songs))
    }

    val onSongTapped: (List<Song>, Int, String) -> Unit = songTapped@{ songs, index, playingFrom ->
        val song = songs.getOrNull(index) ?: return@songTapped
        when (container.musicPreferenceStore.getSongTapAction()) {
            SongTapAction.PlayFromHere -> startPlayback(songs, index, playingFrom)
            SongTapAction.PlayOnlySong -> startPlayback(listOf(song), 0, playingFrom)
            SongTapAction.AddToQueue -> {
                if (playbackState.queue.isEmpty()) {
                    startPlayback(listOf(song), 0, playingFrom)
                } else {
                    enqueueSongs(listOf(song))
                    scope.launch { toastHostState.showMessage(context.getString(R.string.item_action_added_to_queue)) }
                }
            }
        }
    }

    /** Plays [seed] (when given) followed by songs similar to [seedId] from the server. */
    suspend fun startInstantMix(seed: Song?, seedId: String, artistName: String?) {
        val exclusions = container.musicExclusionStore.current()
        val similar = container.repository.getInstantMix(seedId, artistName)
            .filterNot { it.id == seed?.id || exclusions.hides(it) }
        if (similar.isEmpty()) {
            throw IllegalStateException(context.getString(R.string.instant_mix_empty))
        }
        val songs = (listOfNotNull(seed) + similar).filterNot(exclusions::hides).distinctBy { it.id }
        playbackViewModel.ensureConnected()
        startPlaybackService(PlaybackCommands.playSongsIntent(context, songs, 0))
    }

    fun playNextSongs(requested: List<Song>) {
        val songs = requested.filterNot(container.musicExclusionStore.current()::hides)
        if (songs.isEmpty()) {
            throw IllegalStateException(context.getString(R.string.item_action_queue_empty))
        }
        playbackViewModel.ensureConnected()
        startPlaybackService(PlaybackCommands.playNextIntent(context, songs))
    }

    suspend fun resolveOverflowSongs(target: OverflowTarget): List<Song> {
        return when (target) {
            is OverflowTarget.SongItem -> listOf(target.song)
            is OverflowTarget.PlaylistItem ->
                container.repository.getPlaylist(target.playlist.id).entry
            is OverflowTarget.AlbumItem ->
                container.repository.getAlbumSongs(target.album.id)
            is OverflowTarget.ArtistItem ->
                container.repository.getArtistSongs(target.artist.id)
            is OverflowTarget.AbsBookItem ->
                container.audiobookshelfRepository.getBookTracks(target.book.id)
            is OverflowTarget.AbsSeriesItem -> {
                val books = container.audiobookshelfRepository.getSeriesBooks(target.series.id)
                books.flatMap { container.audiobookshelfRepository.getBookTracks(it.id) }
            }
            is OverflowTarget.AbsCollectionItem -> {
                val books = container.audiobookshelfRepository
                    .getCollectionBooks(target.collection.id)
                books.flatMap { container.audiobookshelfRepository.getBookTracks(it.id) }
            }
        }
    }

    suspend fun downloadAbsBooks(books: List<se.soundnav.app.data.audiobookshelf.AbsBook>) {
        for (book in books) {
            val tracks = container.audiobookshelfRepository.getBookTracks(book.id)
            container.offlineLibrary.downloadPlaylist(book.id, tracks)
        }
    }

    suspend fun removeAbsBookDownloads(books: List<se.soundnav.app.data.audiobookshelf.AbsBook>) {
        for (book in books) {
            val prefix = "abs:${book.id}:"
            val trackIds = container.offlineLibrary.downloadedSongs()
                .map { it.id }
                .filter { it.startsWith(prefix) }
            if (trackIds.isNotEmpty()) {
                container.offlineLibrary.removePlaylistDownload(book.id, trackIds)
            }
        }
    }

    fun openPlaylistPicker(songs: List<Song>, fromSelection: Boolean = false) {
        val allowed = songs.filterNot(container.musicExclusionStore.current()::hides)
        if (allowed.isEmpty()) {
            scope.launch { toastHostState.showMessage(context.getString(R.string.item_action_queue_empty)) }
            return
        }
        playlistPickerSongs = allowed
        playlistPickerFromSelection = fromSelection
        pickerLoading = true
        pickerPlaylists = emptyList()
        scope.launch {
            try {
                pickerPlaylists = container.repository.getPlaylists()
            } catch (e: Exception) {
                toastHostState.showMessage(context.getString(R.string.item_action_no_playlists))
                playlistPickerSongs = null
                playlistPickerFromSelection = false
            } finally {
                pickerLoading = false
            }
        }
    }

    fun createPlaylistForSongs(songs: List<Song>, fromSelection: Boolean) {
        scope.launch {
            try {
                val allowed = songs.filterNot(container.musicExclusionStore.current()::hides)
                if (allowed.isEmpty()) {
                    toastHostState.showMessage(context.getString(R.string.item_action_queue_empty))
                    return@launch
                }
                val playlists = container.repository.getPlaylists()
                val name = nextDefaultPlaylistName(
                    context.getString(R.string.create_default_playlist_name),
                    playlists.map { it.name },
                )
                val playlist = container.repository.createPlaylist(name)
                container.repository.updatePlaylist(
                    playlistId = playlist.id,
                    songIdsToAdd = allowed.map { it.id },
                )
                showDoneOverlay()
                if (fromSelection) {
                    clearActiveSelection()
                }
                libraryViewModel.refresh()
            } catch (e: Exception) {
                toastHostState.showMessage(
                    context.getString(R.string.item_action_no_playlists),
                )
            }
        }
    }

    val onPlaylistSelected: (Playlist) -> Unit = { playlist ->
        navController.navigate(
            SoundnavDestination.playlistDetail(playlist.id, playlist.name),
        )
    }

    val overflowSheet: (@Composable () -> Unit)? = overflowTarget?.let { target ->
        fun showOverflowActionError(e: Exception, fallbackRes: Int) {
            scope.launch {
                toastHostState.showMessage(
                    context.getString(
                        downloadErrorMessageRes(e, fallbackRes),
                    ),
                )
            }
        }
        val actions: List<ItemAction> = buildList {
            when (target) {
                is OverflowTarget.AbsBookItem,
                is OverflowTarget.AbsSeriesItem,
                is OverflowTarget.AbsCollectionItem,
                -> Unit
                else -> add(
                    ItemAction(
                        label = context.getString(R.string.item_action_play_next),
                        subtitle = context.getString(R.string.item_action_play_next_hint),
                        icon = ItemActionIcons.AddToQueue,
                        animateSuccess = true,
                        onClickAsync = {
                            playNextSongs(resolveOverflowSongs(target))
                        },
                        onError = { e ->
                            showOverflowActionError(e, R.string.item_action_queue_empty)
                        },
                    ),
                )
            }
            add(
                ItemAction(
                    label = context.getString(R.string.item_action_add_to_queue),
                    subtitle = context.getString(R.string.item_action_add_to_queue_hint),
                    icon = ItemActionIcons.AddToQueue,
                    animateSuccess = true,
                    onClickAsync = {
                        enqueueSongs(resolveOverflowSongs(target))
                    },
                    onError = { e ->
                        showOverflowActionError(e, R.string.item_action_queue_empty)
                    },
                ),
            )
            when (target) {
                is OverflowTarget.SongItem -> {
                    val song = target.song
                    add(
                        ItemAction(
                            label = context.getString(
                                if (songLiked) R.string.item_action_unlike else R.string.item_action_like,
                            ),
                            subtitle = context.getString(
                                if (songLiked) {
                                    R.string.item_action_unlike_hint
                                } else {
                                    R.string.item_action_like_hint
                                },
                            ),
                            icon = if (songLiked) ItemActionIcons.Unlike else ItemActionIcons.Like,
                            successIcon = if (songLiked) ItemActionIcons.Like else ItemActionIcons.Unlike,
                            successTint = SoundnavPurpleLight,
                            animateSuccess = true,
                            onClickAsync = {
                                if (songLiked) {
                                    container.repository.unstar(song.id)
                                    songLiked = false
                                } else {
                                    container.repository.star(song.id)
                                    songLiked = true
                                }
                            },
                            onError = { e ->
                                showOverflowActionError(e, R.string.item_action_download_failed)
                            },
                        ),
                    )
                    add(
                        ItemAction(
                            label = context.getString(R.string.item_action_instant_mix),
                            subtitle = context.getString(R.string.item_action_instant_mix_hint),
                            icon = ItemActionIcons.InstantMix,
                            animateSuccess = true,
                            onClickAsync = { startInstantMix(song, song.id, song.artist) },
                            onError = { e ->
                                showOverflowActionError(e, R.string.instant_mix_empty)
                            },
                        ),
                    )
                    add(
                        ItemAction(
                            label = context.getString(R.string.item_action_rate),
                            subtitle = context.getString(R.string.item_action_rate_hint),
                            icon = ItemActionIcons.Rate,
                            onClick = { ratingTarget = song },
                        ),
                    )
                    add(
                        ItemAction(
                            label = context.getString(R.string.item_action_add_to_playlist),
                            subtitle = context.getString(R.string.item_action_add_to_playlist_hint),
                            icon = ItemActionIcons.AddToPlaylist,
                            onClick = { openPlaylistPicker(listOf(song)) },
                        ),
                    )
                    val downloaded = offlineState.songIds.contains(song.id)
                    add(
                        ItemAction(
                            label = context.getString(
                                if (downloaded) {
                                    R.string.item_action_remove_download
                                } else {
                                    R.string.item_action_download
                                },
                            ),
                            subtitle = context.getString(
                                if (downloaded) {
                                    R.string.item_action_remove_download_hint
                                } else {
                                    R.string.item_action_download_hint
                                },
                            ),
                            icon = if (downloaded) {
                                ItemActionIcons.RemoveDownload
                            } else {
                                ItemActionIcons.Download
                            },
                            successIcon = if (downloaded) {
                                ItemActionIcons.MarkFinished
                            } else {
                                ItemActionIcons.RemoveDownload
                            },
                            animateSuccess = true,
                            onClickAsync = {
                                if (downloaded) {
                                    container.offlineLibrary.removeSong(song.id)
                                } else {
                                    container.offlineLibrary.downloadSong(song)
                                }
                            },
                            onError = { e ->
                                showOverflowActionError(e, R.string.item_action_download_failed)
                            },
                        ),
                    )
                    song.albumId?.takeIf { it.isNotBlank() }?.let { albumId ->
                        add(
                            ItemAction(
                                label = context.getString(R.string.item_action_open_album),
                                subtitle = song.album,
                                icon = Icons.Default.Album,
                                onClick = {
                                    navController.navigate(
                                        SoundnavDestination.albumDetail(albumId, song.album.orEmpty()),
                                    )
                                },
                            ),
                        )
                    }
                    song.artistId?.takeIf { it.isNotBlank() }?.let { artistId ->
                        add(
                            ItemAction(
                                label = context.getString(R.string.player_open_artist),
                                subtitle = song.artist,
                                icon = Icons.Default.Person,
                                onClick = {
                                    navController.navigate(
                                        SoundnavDestination.artistDetail(artistId, song.artist.orEmpty()),
                                    )
                                },
                            ),
                        )
                    }
                    add(
                        ItemAction(
                            label = context.getString(R.string.item_action_get_info),
                            subtitle = context.getString(R.string.item_action_get_info_hint),
                            icon = ItemActionIcons.Info,
                            onClick = { songInfoTarget = song },
                        ),
                    )
                    target.onRemoveFromPlaylist?.let { remove ->
                        add(
                            ItemAction(
                                label = context.getString(R.string.item_action_remove_from_playlist),
                                subtitle = context.getString(R.string.item_action_remove_from_playlist_hint),
                                icon = ItemActionIcons.RemoveFromPlaylist,
                                destructive = true,
                                onClick = remove,
                            ),
                        )
                    }
                }
                is OverflowTarget.PlaylistItem -> {
                    val playlist = target.playlist
                    val downloaded = offlineState.playlistIds.contains(playlist.id)
                    add(
                        ItemAction(
                            label = context.getString(
                                if (downloaded) {
                                    R.string.item_action_remove_download
                                } else {
                                    R.string.item_action_download
                                },
                            ),
                            subtitle = context.getString(
                                if (downloaded) {
                                    R.string.item_action_remove_download_hint
                                } else {
                                    R.string.item_action_download_hint
                                },
                            ),
                            icon = if (downloaded) {
                                ItemActionIcons.RemoveDownload
                            } else {
                                ItemActionIcons.Download
                            },
                            successIcon = if (downloaded) {
                                ItemActionIcons.MarkFinished
                            } else {
                                ItemActionIcons.RemoveDownload
                            },
                            animateSuccess = true,
                            onClickAsync = {
                                val songs = container.repository.getPlaylist(playlist.id).entry
                                if (downloaded) {
                                    container.offlineLibrary.removePlaylistDownload(
                                        playlist.id,
                                        songs.map { it.id },
                                    )
                                } else {
                                    container.offlineLibrary.downloadPlaylist(playlist.id, songs)
                                }
                            },
                            onError = { e ->
                                showOverflowActionError(e, R.string.item_action_download_failed)
                            },
                        ),
                    )
                    add(
                        ItemAction(
                            label = context.getString(R.string.playlist_export),
                            subtitle = context.getString(R.string.playlist_export_hint),
                            icon = ItemActionIcons.Export,
                            onClick = {
                                launchPlaylistExport(playlist.id, playlist.name)
                            },
                        ),
                    )
                    add(
                        ItemAction(
                            label = context.getString(R.string.library_delete),
                            subtitle = context.getString(R.string.library_delete_hint),
                            icon = ItemActionIcons.Delete,
                            destructive = true,
                            onClick = {
                                playlistDeleteReturnsToLibrary = false
                                playlistToDelete = playlist
                            },
                        ),
                    )
                }
                is OverflowTarget.AlbumItem -> {
                    val album = target.album
                    add(
                        ItemAction(
                            label = context.getString(
                                if (albumLiked) R.string.item_action_unlike else R.string.item_action_like,
                            ),
                            subtitle = context.getString(
                                if (albumLiked) {
                                    R.string.item_action_unlike_hint
                                } else {
                                    R.string.item_action_like_hint
                                },
                            ),
                            icon = if (albumLiked) ItemActionIcons.Unlike else ItemActionIcons.Like,
                            successIcon = if (albumLiked) ItemActionIcons.Like else ItemActionIcons.Unlike,
                            successTint = SoundnavPurpleLight,
                            animateSuccess = true,
                            onClickAsync = {
                                if (albumLiked) {
                                    container.repository.unstarAlbum(album.id)
                                    albumLiked = false
                                } else {
                                    container.repository.starAlbum(album.id)
                                    albumLiked = true
                                }
                            },
                            onError = { e ->
                                showOverflowActionError(e, R.string.item_action_download_failed)
                            },
                        ),
                    )
                    add(
                        ItemAction(
                            label = context.getString(R.string.item_action_add_to_playlist),
                            subtitle = context.getString(R.string.item_action_add_to_playlist_hint),
                            icon = ItemActionIcons.AddToPlaylist,
                            onClick = {
                                scope.launch {
                                    try {
                                        val songs = container.repository.getAlbumSongs(album.id)
                                        if (songs.isEmpty()) {
                                            toastHostState.showMessage(
                                                context.getString(R.string.item_action_queue_empty),
                                            )
                                        } else {
                                            openPlaylistPicker(songs)
                                        }
                                    } catch (e: Exception) {
                                        showOverflowActionError(e, R.string.item_action_queue_empty)
                                    }
                                }
                            },
                        ),
                    )
                    val downloaded = offlineState.playlistIds.contains(album.id)
                    add(
                        ItemAction(
                            label = context.getString(
                                if (downloaded) {
                                    R.string.item_action_remove_download
                                } else {
                                    R.string.item_action_download
                                },
                            ),
                            subtitle = context.getString(
                                if (downloaded) {
                                    R.string.item_action_remove_download_hint
                                } else {
                                    R.string.item_action_download_hint
                                },
                            ),
                            icon = if (downloaded) {
                                ItemActionIcons.RemoveDownload
                            } else {
                                ItemActionIcons.Download
                            },
                            successIcon = if (downloaded) {
                                ItemActionIcons.MarkFinished
                            } else {
                                ItemActionIcons.RemoveDownload
                            },
                            animateSuccess = true,
                            onClickAsync = {
                                val songs = container.repository.getAlbumSongs(album.id)
                                if (songs.isEmpty()) {
                                    throw IllegalStateException(
                                        context.getString(R.string.item_action_queue_empty),
                                    )
                                }
                                if (downloaded) {
                                    container.offlineLibrary.removePlaylistDownload(
                                        album.id,
                                        songs.map { it.id },
                                    )
                                } else {
                                    container.offlineLibrary.downloadPlaylist(album.id, songs)
                                }
                            },
                            onError = { e ->
                                showOverflowActionError(e, R.string.item_action_download_failed)
                            },
                        ),
                    )
                }
                is OverflowTarget.ArtistItem -> {
                    val artist = target.artist
                    add(
                        ItemAction(
                            label = context.getString(R.string.item_action_artist_mix),
                            subtitle = context.getString(R.string.item_action_instant_mix_hint),
                            icon = ItemActionIcons.InstantMix,
                            animateSuccess = true,
                            onClickAsync = { startInstantMix(null, artist.id, artist.name) },
                            onError = { e ->
                                showOverflowActionError(e, R.string.instant_mix_empty)
                            },
                        ),
                    )
                    add(
                        ItemAction(
                            label = context.getString(R.string.item_action_add_to_playlist),
                            subtitle = context.getString(R.string.item_action_add_to_playlist_hint),
                            icon = ItemActionIcons.AddToPlaylist,
                            onClick = {
                                scope.launch {
                                    try {
                                        val songs = container.repository.getArtistSongs(artist.id)
                                        if (songs.isEmpty()) {
                                            toastHostState.showMessage(
                                                context.getString(R.string.item_action_queue_empty),
                                            )
                                        } else {
                                            openPlaylistPicker(songs)
                                        }
                                    } catch (e: Exception) {
                                        showOverflowActionError(e, R.string.item_action_queue_empty)
                                    }
                                }
                            },
                        ),
                    )
                    val downloaded = offlineState.playlistIds.contains(artist.id)
                    add(
                        ItemAction(
                            label = context.getString(
                                if (downloaded) {
                                    R.string.item_action_remove_download
                                } else {
                                    R.string.item_action_download
                                },
                            ),
                            subtitle = context.getString(
                                if (downloaded) {
                                    R.string.item_action_remove_download_hint
                                } else {
                                    R.string.item_action_download_hint
                                },
                            ),
                            icon = if (downloaded) {
                                ItemActionIcons.RemoveDownload
                            } else {
                                ItemActionIcons.Download
                            },
                            successIcon = if (downloaded) {
                                ItemActionIcons.MarkFinished
                            } else {
                                ItemActionIcons.RemoveDownload
                            },
                            animateSuccess = true,
                            onClickAsync = {
                                val songs = container.repository.getArtistSongs(artist.id)
                                if (songs.isEmpty()) {
                                    throw IllegalStateException(
                                        context.getString(R.string.item_action_queue_empty),
                                    )
                                }
                                if (downloaded) {
                                    container.offlineLibrary.removePlaylistDownload(
                                        artist.id,
                                        songs.map { it.id },
                                    )
                                } else {
                                    container.offlineLibrary.downloadPlaylist(artist.id, songs)
                                }
                            },
                            onError = { e ->
                                showOverflowActionError(e, R.string.item_action_download_failed)
                            },
                        ),
                    )
                }
                is OverflowTarget.AbsBookItem -> {
                    val book = target.book
                    val downloaded = offlineState.songIds.any { it.startsWith("abs:${book.id}:") }
                    val seriesName = target.seriesName?.trim().orEmpty()
                    val collectionId = target.collectionId?.trim().orEmpty()
                    if (seriesName.isNotEmpty()) {
                        add(
                            ItemAction(
                                label = context.getString(R.string.abs_action_edit_series_order),
                                subtitle = context.getString(R.string.abs_action_edit_series_order_hint),
                                icon = ItemActionIcons.Edit,
                                onClick = { absEditSeriesOrder = target },
                            ),
                        )
                    }
                    if (collectionId.isNotEmpty()) {
                        add(
                            ItemAction(
                                label = context.getString(R.string.collection_remove_book),
                                subtitle = context.getString(R.string.collection_remove_book_hint),
                                icon = ItemActionIcons.Delete,
                                animateSuccess = true,
                                onClickAsync = {
                                    container.audiobookshelfRepository.removeBooksFromCollection(
                                        collectionId,
                                        listOf(book.id),
                                    )
                                    collectionMembershipEpoch += 1
                                    audiobooksViewModel.refresh()
                                },
                                onError = { e ->
                                    showOverflowActionError(e, R.string.error_remove_book_from_collection)
                                },
                            ),
                        )
                    }
                    add(
                        ItemAction(
                            label = context.getString(
                                if (downloaded) {
                                    R.string.item_action_remove_download
                                } else {
                                    R.string.item_action_download
                                },
                            ),
                            subtitle = context.getString(
                                if (downloaded) {
                                    R.string.item_action_remove_download_hint
                                } else {
                                    R.string.item_action_download_hint
                                },
                            ),
                            icon = if (downloaded) {
                                ItemActionIcons.RemoveDownload
                            } else {
                                ItemActionIcons.Download
                            },
                            successIcon = if (downloaded) {
                                ItemActionIcons.MarkFinished
                            } else {
                                ItemActionIcons.RemoveDownload
                            },
                            animateSuccess = true,
                            onClickAsync = {
                                if (downloaded) {
                                    removeAbsBookDownloads(listOf(book))
                                } else {
                                    downloadAbsBooks(listOf(book))
                                }
                            },
                            onError = { e ->
                                showOverflowActionError(e, R.string.item_action_download_failed)
                            },
                        ),
                    )
                    add(
                        ItemAction(
                            label = context.getString(R.string.abs_action_mark_finished),
                            subtitle = context.getString(R.string.abs_action_mark_finished_hint),
                            icon = ItemActionIcons.MarkFinished,
                            animateSuccess = true,
                            onClickAsync = {
                                container.audiobookshelfRepository.setBookFinished(
                                    book.id,
                                    finished = true,
                                )
                                container.audiobookProgressStore.clearBook(book.id)
                                audiobooksViewModel.refresh()
                            },
                            onError = { e ->
                                showOverflowActionError(e, R.string.settings_server_failed)
                            },
                        ),
                    )
                    add(
                        ItemAction(
                            label = context.getString(R.string.abs_action_mark_unfinished),
                            subtitle = context.getString(R.string.abs_action_mark_unfinished_hint),
                            icon = ItemActionIcons.MarkUnfinished,
                            successIcon = ItemActionIcons.MarkFinished,
                            animateSuccess = true,
                            onClickAsync = {
                                container.audiobookshelfRepository.setBookFinished(
                                    book.id,
                                    finished = false,
                                )
                                container.audiobookProgressStore.clearBook(book.id)
                                audiobooksViewModel.refresh()
                            },
                            onError = { e ->
                                showOverflowActionError(e, R.string.settings_server_failed)
                            },
                        ),
                    )
                    add(
                        ItemAction(
                            label = context.getString(R.string.abs_action_edit_title),
                            subtitle = context.getString(R.string.abs_action_edit_title_hint),
                            icon = ItemActionIcons.Edit,
                            onClick = { absEditBook = book },
                        ),
                    )
                    add(
                        ItemAction(
                            label = context.getString(R.string.item_action_get_info),
                            subtitle = context.getString(R.string.item_action_get_info_hint),
                            icon = ItemActionIcons.Info,
                            onClick = { absBookInfo = book },
                        ),
                    )
                    add(
                        ItemAction(
                            label = context.getString(R.string.abs_action_delete_book),
                            subtitle = context.getString(R.string.abs_action_delete_book_hint),
                            icon = ItemActionIcons.Delete,
                            destructive = true,
                            onClick = { absDeleteBook = book },
                        ),
                    )
                }
                is OverflowTarget.AbsSeriesItem -> {
                    val series = target.series
                    add(
                        ItemAction(
                            label = context.getString(R.string.abs_action_download_all),
                            subtitle = context.getString(R.string.abs_action_download_all_hint),
                            icon = ItemActionIcons.Download,
                            successIcon = ItemActionIcons.RemoveDownload,
                            animateSuccess = true,
                            onClickAsync = {
                                val books = container.audiobookshelfRepository
                                    .getSeriesBooks(series.id)
                                downloadAbsBooks(books)
                            },
                            onError = { e ->
                                showOverflowActionError(e, R.string.item_action_download_failed)
                            },
                        ),
                    )
                    add(
                        ItemAction(
                            label = context.getString(R.string.abs_action_remove_downloads),
                            subtitle = context.getString(R.string.abs_action_remove_downloads_hint),
                            icon = ItemActionIcons.RemoveDownload,
                            animateSuccess = true,
                            onClickAsync = {
                                val books = container.audiobookshelfRepository
                                    .getSeriesBooks(series.id)
                                removeAbsBookDownloads(books)
                            },
                            onError = { e ->
                                showOverflowActionError(e, R.string.item_action_download_failed)
                            },
                        ),
                    )
                    add(
                        ItemAction(
                            label = context.getString(R.string.series_export),
                            subtitle = context.getString(R.string.series_export_hint),
                            icon = ItemActionIcons.Export,
                            onClick = {
                                launchSeriesExport(series.id, series.name)
                            },
                        ),
                    )
                    add(
                        ItemAction(
                            label = context.getString(R.string.series_delete),
                            subtitle = context.getString(R.string.series_delete_hint),
                            icon = ItemActionIcons.Delete,
                            destructive = true,
                            onClick = { seriesToDelete = series },
                        ),
                    )
                }
                is OverflowTarget.AbsCollectionItem -> {
                    val collection = target.collection
                    add(
                        ItemAction(
                            label = context.getString(R.string.abs_action_download_all),
                            subtitle = context.getString(R.string.abs_action_download_all_hint),
                            icon = ItemActionIcons.Download,
                            successIcon = ItemActionIcons.RemoveDownload,
                            animateSuccess = true,
                            onClickAsync = {
                                val books = container.audiobookshelfRepository
                                    .getCollectionBooks(collection.id)
                                downloadAbsBooks(books)
                            },
                            onError = { e ->
                                showOverflowActionError(e, R.string.item_action_download_failed)
                            },
                        ),
                    )
                    add(
                        ItemAction(
                            label = context.getString(R.string.abs_action_remove_downloads),
                            subtitle = context.getString(R.string.abs_action_remove_downloads_hint),
                            icon = ItemActionIcons.RemoveDownload,
                            animateSuccess = true,
                            onClickAsync = {
                                val books = container.audiobookshelfRepository
                                    .getCollectionBooks(collection.id)
                                removeAbsBookDownloads(books)
                            },
                            onError = { e ->
                                showOverflowActionError(e, R.string.item_action_download_failed)
                            },
                        ),
                    )
                    add(
                        ItemAction(
                            label = context.getString(R.string.abs_action_edit_collection),
                            subtitle = context.getString(R.string.abs_action_edit_collection_hint),
                            icon = ItemActionIcons.Edit,
                            onClick = { absEditCollection = collection },
                        ),
                    )
                    add(
                        ItemAction(
                            label = context.getString(R.string.abs_action_delete_collection),
                            subtitle = context.getString(R.string.abs_action_delete_collection_hint),
                            icon = ItemActionIcons.Delete,
                            destructive = true,
                            onClick = { absDeleteCollection = collection },
                        ),
                    )
                }
            }
        }
        val content: @Composable () -> Unit = {
            ItemActionsSheet(
                title = target.title,
                actions = actions,
                bottomBarVisible = showBottomBar,
                onDismiss = { overflowTarget = null },
            )
        }
        content
    }

    val songInfoSheet: (@Composable () -> Unit)? = songInfoTarget?.let { song ->
        @Composable {
            SongInfoSheet(
                song = song,
                bottomBarVisible = showBottomBar,
                onDismiss = { songInfoTarget = null },
            )
        }
    }

    ratingTarget?.let { song ->
        val current = localRatings[song.id] ?: song.userRating ?: 0
        fun submitRating(rating: Int) {
            ratingTarget = null
            scope.launch {
                try {
                    container.repository.setRating(song.id, rating)
                    localRatings = localRatings + (song.id to rating)
                    toastHostState.showSuccess(
                        context.getString(
                            if (rating == 0) R.string.rating_cleared else R.string.rating_saved,
                        ),
                    )
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    toastHostState.showWarning(context.getString(R.string.rating_failed))
                }
            }
        }
        AlertDialog(
            onDismissRequest = { ratingTarget = null },
            title = { Text(song.displayTitle, maxLines = 2) },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    (1..5).forEach { star ->
                        IconButton(onClick = { submitRating(star) }) {
                            Icon(
                                imageVector = if (star <= current) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = context.getString(R.string.rating_stars, star),
                                tint = if (star <= current) SoundnavPurpleLight else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { ratingTarget = null }) {
                    Text(stringResource(R.string.common_close))
                }
            },
            dismissButton = if (current > 0) {
                {
                    TextButton(onClick = { submitRating(0) }) {
                        Text(stringResource(R.string.rating_clear))
                    }
                }
            } else {
                null
            },
        )
    }

    absBookInfo?.let { book ->
        AlertDialog(
            onDismissRequest = { absBookInfo = null },
            title = { Text(book.title) },
            text = {
                Column {
                    book.subtitle?.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    book.author?.takeIf { it.isNotBlank() }?.let {
                        Text(
                            stringResource(R.string.abs_info_author, it),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    book.narrator?.takeIf { it.isNotBlank() }?.let {
                        Text(
                            stringResource(R.string.abs_info_narrator, it),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { absBookInfo = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    absEditBook?.let { book ->
        var titleDraft by remember(book.id) { mutableStateOf(book.title) }
        AlertDialog(
            onDismissRequest = { absEditBook = null },
            title = { Text(stringResource(R.string.abs_action_edit_title)) },
            text = {
                androidx.compose.material3.OutlinedTextField(
                    value = titleDraft,
                    onValueChange = { titleDraft = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val newTitle = titleDraft.trim()
                        if (newTitle.isBlank()) return@TextButton
                        scope.launch {
                            try {
                                container.audiobookshelfRepository.updateBookTitle(book.id, newTitle)
                                absEditBook = null
                                audiobooksViewModel.refresh()
                                seriesDetailRefreshToken++
                                toastHostState.showMessage(
                                    context.getString(R.string.abs_action_saved),
                                )
                            } catch (e: Exception) {
                                toastHostState.showMessage(
                                    context.getString(R.string.settings_server_failed),
                                )
                            }
                        }
                    },
                ) {
                    Text(stringResource(R.string.common_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { absEditBook = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    absEditSeriesOrder?.let { target ->
        val book = target.book
        val seriesName = target.seriesName.orEmpty()
        var sequenceDraft by remember(book.id, book.sequence) {
            mutableStateOf(book.sequence.orEmpty())
        }
        var sequenceError by remember(book.id) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { absEditSeriesOrder = null },
            title = { Text(stringResource(R.string.abs_action_edit_series_order)) },
            text = {
                Column {
                    Text(
                        text = book.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    androidx.compose.material3.OutlinedTextField(
                        value = sequenceDraft,
                        onValueChange = {
                            sequenceDraft = it
                            sequenceError = false
                        },
                        label = {
                            Text(stringResource(R.string.abs_action_edit_series_order_label))
                        },
                        singleLine = true,
                        isError = sequenceError,
                        supportingText = if (sequenceError) {
                            {
                                Text(stringResource(R.string.abs_action_edit_series_order_invalid))
                            }
                        } else {
                            null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val sequence = sequenceDraft.trim()
                        if (sequence.isBlank() || sequence.toBigDecimalOrNull() == null) {
                            sequenceError = true
                            return@TextButton
                        }
                        scope.launch {
                            try {
                                container.audiobookshelfRepository.updateBookSeriesSequence(
                                    bookId = book.id,
                                    seriesId = target.seriesId,
                                    seriesName = seriesName,
                                    sequence = sequence,
                                )
                                absEditSeriesOrder = null
                                audiobooksViewModel.refresh()
                                seriesDetailRefreshToken++
                                toastHostState.showMessage(
                                    context.getString(R.string.abs_action_saved),
                                )
                            } catch (e: Exception) {
                                toastHostState.showMessage(
                                    context.getString(R.string.settings_server_failed),
                                )
                            }
                        }
                    },
                ) {
                    Text(stringResource(R.string.common_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { absEditSeriesOrder = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    absDeleteBook?.let { book ->
        AlertDialog(
            onDismissRequest = { absDeleteBook = null },
            title = { Text(stringResource(R.string.abs_action_delete_book)) },
            text = {
                Text(stringResource(R.string.abs_action_delete_book_message, book.title))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            try {
                                container.audiobookshelfRepository.deleteBook(book.id)
                                removeAbsBookDownloads(listOf(book))
                                absDeleteBook = null
                                audiobooksViewModel.refresh()
                                toastHostState.showMessage(
                                    context.getString(R.string.abs_action_deleted),
                                )
                            } catch (e: Exception) {
                                toastHostState.showMessage(
                                    context.getString(R.string.settings_server_failed),
                                )
                            }
                        }
                    },
                ) {
                    Text(stringResource(R.string.settings_downloaded_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { absDeleteBook = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    absEditCollection?.let { collection ->
        var nameDraft by remember(collection.id) { mutableStateOf(collection.name) }
        var descDraft by remember(collection.id) {
            mutableStateOf(collection.description.orEmpty())
        }
        AlertDialog(
            onDismissRequest = { absEditCollection = null },
            title = { Text(stringResource(R.string.abs_action_edit_collection)) },
            text = {
                Column {
                    androidx.compose.material3.OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { nameDraft = it },
                        label = { Text(stringResource(R.string.abs_collection_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    androidx.compose.material3.OutlinedTextField(
                        value = descDraft,
                        onValueChange = { descDraft = it },
                        label = { Text(stringResource(R.string.abs_collection_description)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val name = nameDraft.trim()
                        if (name.isBlank()) return@TextButton
                        scope.launch {
                            try {
                                container.audiobookshelfRepository.updateCollection(
                                    collection.id,
                                    name,
                                    descDraft.trim().ifBlank { null },
                                )
                                absEditCollection = null
                                audiobooksViewModel.refresh()
                                toastHostState.showMessage(
                                    context.getString(R.string.abs_action_saved),
                                )
                            } catch (e: Exception) {
                                toastHostState.showMessage(
                                    context.getString(R.string.settings_server_failed),
                                )
                            }
                        }
                    },
                ) {
                    Text(stringResource(R.string.common_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { absEditCollection = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    absDeleteCollection?.let { collection ->
        AlertDialog(
            onDismissRequest = { absDeleteCollection = null },
            title = { Text(stringResource(R.string.abs_action_delete_collection)) },
            text = {
                Text(
                    stringResource(
                        R.string.abs_action_delete_collection_message,
                        collection.name,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            try {
                                container.audiobookshelfRepository.deleteCollection(collection.id)
                                absDeleteCollection = null
                                audiobooksViewModel.refresh()
                                toastHostState.showMessage(
                                    context.getString(R.string.abs_action_deleted),
                                )
                            } catch (e: Exception) {
                                toastHostState.showMessage(
                                    context.getString(R.string.settings_server_failed),
                                )
                            }
                        }
                    },
                ) {
                    Text(stringResource(R.string.settings_downloaded_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { absDeleteCollection = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    if (showCreateSeries) {
        CreateSeriesDialog(
            books = createSeriesBooks,
            initiallySelectedBookIds = createSeriesPreselectedBookIds,
            isLoading = createSeriesLoading,
            isSaving = createSeriesSaving,
            onDismiss = { showCreateSeries = false },
            onCreate = { name, bookIds ->
                createSeriesSaving = true
                scope.launch {
                    try {
                        container.audiobookshelfRepository.createSeries(name, bookIds)
                        showCreateSeries = false
                        audiobooksViewModel.refreshSeries()
                        audiobooksViewModel.refresh()
                        showDoneOverlay()
                        clearActiveSelection()
                        createSeriesPreselectedBookIds = emptySet()
                    } catch (e: Exception) {
                        toastHostState.showMessage(
                            context.getString(R.string.create_series_failed),
                        )
                    } finally {
                        createSeriesSaving = false
                    }
                }
            },
        )
    }

    if (showCreateCollection) {
        CreateCollectionDialog(
            books = createCollectionBooks,
            initiallySelectedBookIds = createCollectionPreselectedBookIds,
            isLoading = createCollectionLoading,
            isSaving = createCollectionSaving,
            onDismiss = { showCreateCollection = false },
            onCreate = { name, description, bookIds ->
                createCollectionSaving = true
                scope.launch {
                    try {
                        container.audiobookshelfRepository.createCollection(
                            name = name,
                            description = description,
                            bookIds = bookIds,
                        )
                        showCreateCollection = false
                        audiobooksViewModel.refresh()
                        showDoneOverlay()
                        clearActiveSelection()
                        createCollectionPreselectedBookIds = emptySet()
                    } catch (e: Exception) {
                        toastHostState.showMessage(
                            context.getString(R.string.create_collection_failed),
                        )
                    } finally {
                        createCollectionSaving = false
                    }
                }
            },
        )
    }

    val playlistPickerSheet: (@Composable () -> Unit)? = playlistPickerSongs?.let { songsToAdd ->
        val pickerOpenedFromSelection = playlistPickerFromSelection
        @Composable {
            PlaylistPickerSheet(
                playlists = pickerPlaylists,
                isLoading = pickerLoading,
                bottomBarVisible = showBottomBar,
                onDismiss = {
                    playlistPickerSongs = null
                    playlistPickerFromSelection = false
                },
                onPlaylistChosen = { playlist ->
                    scope.launch {
                        try {
                            val allowed = songsToAdd.filterNot(container.musicExclusionStore.current()::hides)
                            if (allowed.isEmpty()) {
                                toastHostState.showMessage(context.getString(R.string.item_action_queue_empty))
                                return@launch
                            }
                            container.repository.updatePlaylist(
                                playlistId = playlist.id,
                                songIdsToAdd = allowed.map { it.id },
                            )
                            showDoneOverlay()
                            if (pickerOpenedFromSelection) {
                                clearActiveSelection()
                            }
                            libraryViewModel.refresh()
                        } catch (e: Exception) {
                            toastHostState.showMessage(
                                context.getString(R.string.item_action_no_playlists),
                            )
                        } finally {
                            playlistPickerSongs = null
                            playlistPickerFromSelection = false
                        }
                    }
                },
                onCreatePlaylist = if (pickerOpenedFromSelection) {
                    {
                        createPlaylistForSongs(
                            songs = songsToAdd,
                            fromSelection = true,
                        )
                    }
                } else {
                    null
                },
            )
        }
    }

    if (showDeletePlaylistsConfirm) {
        AlertDialog(
            onDismissRequest = { showDeletePlaylistsConfirm = false },
            title = { Text(stringResource(R.string.library_delete_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.library_delete_message,
                        libraryState.selectedCount,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeletePlaylistsConfirm = false
                        libraryViewModel.deleteSelected(
                            onSuccess = {},
                            onError = { message ->
                                scope.launch { toastHostState.showMessage(message) }
                            },
                        )
                    },
                ) {
                    Text(stringResource(R.string.library_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeletePlaylistsConfirm = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    playlistToDelete?.let { playlist ->
        AlertDialog(
            onDismissRequest = {
                playlistToDelete = null
                playlistDeleteReturnsToLibrary = false
            },
            title = { Text(stringResource(R.string.library_delete_title)) },
            text = { Text(stringResource(R.string.library_delete_message, 1)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val returnToLibrary = playlistDeleteReturnsToLibrary
                        scope.launch {
                            try {
                                container.repository.deletePlaylist(playlist.id)
                                container.playlistOverlayStore.remove(playlist.id)
                                playlistToDelete = null
                                playlistDeleteReturnsToLibrary = false
                                libraryViewModel.refresh()
                                if (returnToLibrary) {
                                    navController.popBackStack()
                                }
                            } catch (e: Exception) {
                                toastHostState.showMessage(
                                    context.getString(R.string.settings_server_failed),
                                )
                            }
                        }
                    },
                ) {
                    Text(stringResource(R.string.library_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        playlistToDelete = null
                        playlistDeleteReturnsToLibrary = false
                    },
                ) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    seriesToDelete?.let { series ->
        AlertDialog(
            onDismissRequest = { seriesToDelete = null },
            title = { Text(stringResource(R.string.series_delete)) },
            text = { Text(stringResource(R.string.series_delete_message, series.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            try {
                                container.audiobookshelfRepository.removeSeries(series.id, series.name)
                                seriesToDelete = null
                                audiobooksViewModel.refreshSeries()
                                audiobooksViewModel.refresh()
                            } catch (e: Exception) {
                                toastHostState.showMessage(
                                    context.getString(R.string.settings_server_failed),
                                )
                            }
                        }
                    },
                ) {
                    Text(stringResource(R.string.series_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { seriesToDelete = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    if (showDeleteBooksConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteBooksConfirm = false },
            title = { Text(stringResource(R.string.abs_action_delete_books)) },
            text = {
                Text(
                    stringResource(
                        R.string.abs_action_delete_books_message,
                        selectedBooks.size,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteBooksConfirm = false
                        scope.launch {
                            try {
                                selectedBooks.forEach { book ->
                                    container.audiobookshelfRepository.deleteBook(book.id)
                                    removeAbsBookDownloads(listOf(book))
                                }
                                audiobooksViewModel.clearSelection()
                                searchViewModel.clearSelection()
                                audiobooksViewModel.refresh()
                                toastHostState.showMessage(
                                    context.getString(R.string.abs_action_deleted),
                                )
                            } catch (e: Exception) {
                                toastHostState.showMessage(
                                    context.getString(R.string.settings_server_failed),
                                )
                            }
                        }
                    },
                ) {
                    Text(stringResource(R.string.settings_downloaded_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteBooksConfirm = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    fun currentChapterSleepTarget() = chapterSleepTarget(
        tracks = playerAbsTracks,
        currentTrackId = playbackState.currentTrackId,
        currentPositionMs = playbackState.positionMs,
        currentDurationMs = playbackState.durationMs,
        chapters = playerAbsChapters,
        bookDurationSeconds = playerBookDurationSeconds,
    )

    fun armChapterSleepTimer() {
        val target = currentChapterSleepTarget() ?: return
        container.sleepTimerPreferenceStore.setChapterTimer(target)
        context.startService(PlaybackCommands.refreshSleepTimerIntent(context))
    }

    val fullScreenPlayer: @Composable () -> Unit = {
        val trackId = playbackState.currentTrackId
        val sleepTimerPrefs = container.sleepTimerPreferenceStore
        var sleepTimerMinutes by remember { mutableStateOf(sleepTimerPrefs.activeDurationMinutes()) }
        val chapterSleepTarget by sleepTimerPrefs.chapterTarget.collectAsStateWithLifecycle()
        var sleepRemainingMillis by remember { mutableStateOf(sleepTimerPrefs.displayRemainingMillis()) }
        fun refreshSleepTimer() {
            sleepTimerMinutes = sleepTimerPrefs.activeDurationMinutes()
            sleepRemainingMillis = sleepTimerPrefs.displayRemainingMillis()
        }
        LaunchedEffect(showFullScreenPlayer) {
            while (showFullScreenPlayer) {
                refreshSleepTimer()
                delay(1_000)
            }
        }
        val bookTiming = remember(playerAbsTracks, trackId, playbackState.durationMs, playerBookDurationSeconds) {
            bookTrackTiming(playerAbsTracks, trackId, playbackState.durationMs, playerBookDurationSeconds)
        }
        val bookPositionSeconds = remember(
            playerAbsTracks,
            playbackState.currentQueueIndex,
            playbackState.positionMs,
        ) {
            val tracks = playerAbsTracks
            val index = playbackState.currentQueueIndex
            if (tracks.isEmpty() || index < 0) return@remember null
            var seconds = 0.0
            for (i in 0 until index.coerceAtMost(tracks.size)) {
                seconds += tracks.getOrNull(i)?.duration?.toDouble() ?: 0.0
            }
            seconds + (playbackState.positionMs.coerceAtLeast(0L) / 1000.0)
        }
        SoundnavFullScreenPlayer(
            uiState = playbackState,
            isLiked = playerLiked,
            isDownloaded = trackId != null && trackId in offlineState.songIds,
            downloadProgress = trackId?.let { offlineState.songProgress[it] },
            sleepTimerMinutes = sleepTimerMinutes,
            sleepRemainingMillis = sleepRemainingMillis,
            onSleepTimerExtend = {
                sleepTimerPrefs.extendTimer(se.soundnav.app.ui.player.SLEEP_TIMER_EXTEND_MINUTES)
                refreshSleepTimer()
                context.startService(PlaybackCommands.refreshSleepTimerIntent(context))
            },
            chapterSleepActive = chapterSleepTarget != null,
            onSleepAtChapterEnd = if (currentChapterSleepTarget() != null) {
                {
                    armChapterSleepTimer()
                    refreshSleepTimer()
                }
            } else null,
            chapters = playerAbsChapters,
            bookPositionSeconds = bookPositionSeconds,
            bookTiming = bookTiming,
            bookmarks = playerAbsBookmarks,
            bookmarkNotes = playerBookmarkNotes,
            skipBackSeconds = container.audiobooksPreferenceStore.getSkipIntervalSeconds(forward = false).seconds,
            skipForwardSeconds = container.audiobooksPreferenceStore.getSkipIntervalSeconds(forward = true).seconds,
            lyricsEnabled = !isDeviceMusicTrack(trackId) && container.musicPreferenceStore.isLyricsEnabled(),
            onFetchLyrics = { songId, artist, title, durationSeconds ->
                when (container.musicPreferenceStore.getLyricsSource()) {
                    LyricsSource.SERVER -> {
                        container.repository.getSongLyrics(songId, artist, title)
                    }
                    LyricsSource.LRCLIB -> {
                        container.lrcLibClient.getLyrics(artist, title, durationSeconds)
                    }
                }
            },
            onDismiss = { showFullScreenPlayer = false },
            onPlayPause = playbackViewModel::playPause,
            onSeek = { id, position ->
                playbackViewModel.seekTimeline(id, position)?.let { seekUndoNotice = it }
            },
            canUndoSeek = previousSeek?.let(playbackViewModel::canUndoSeek) == true,
            onUndoSeek = { previousSeek?.let(::undoTimelineSeek) },
            onSeekRelative = playbackViewModel::seekRelative,
            onSkipPrevious = playbackViewModel::skipPrevious,
            onSkipNext = playbackViewModel::skipNext,
            onToggleShuffle = playbackViewModel::toggleShuffle,
            onCycleRepeat = playbackViewModel::cycleRepeat,
            onPlaybackSpeedChange = { speed ->
                playerAbsBookId?.let { container.audiobooksPreferenceStore.setPlaybackSpeedForBook(it, speed) }
                playbackViewModel.setPlaybackSpeed(speed)
            },
            onPlayQueueIndex = playbackViewModel::playQueueIndex,
            onRemoveQueueItem = playbackViewModel::removeQueueItem,
            onRestoreQueueItem = { track, index ->
                context.startService(PlaybackCommands.restoreQueueItemIntent(context, track.id, index))
            },
            onMoveQueueItem = playbackViewModel::moveQueueItem,
            onClearUpcomingQueue = playbackViewModel::clearUpcomingQueue,
            onClearAllQueue = playbackViewModel::clearAllQueue,
            onToggleLike = {
                val id = playbackState.currentTrackId ?: return@SoundnavFullScreenPlayer
                scope.launch {
                    try {
                        if (playerLiked) {
                            container.repository.unstar(id)
                            playerLiked = false
                        } else {
                            container.repository.star(id)
                            playerLiked = true
                        }
                    } catch (e: Exception) {
                        toastHostState.showWarning(context.getString(R.string.error_generic))
                    }
                }
            },
            onToggleDownload = {
                val id = playbackState.currentTrackId ?: return@SoundnavFullScreenPlayer
                if (offlineState.songProgress.containsKey(id)) return@SoundnavFullScreenPlayer
                scope.launch {
                    try {
                        if (id in offlineState.songIds) {
                            container.offlineLibrary.removeSong(id)
                        } else {
                            val song = Song(
                                id = id,
                                title = playbackState.title,
                                artist = playbackState.artist.ifBlank { null },
                                coverArt = id,
                            )
                            container.offlineLibrary.downloadSong(song)
                        }
                    } catch (e: Exception) {
                        showDownloadError(e)
                    }
                }
            },
            onRestartAudioOutput = {
                context.startService(PlaybackCommands.restartAudioOutputIntent(context))
            },
            onRestartBook = {
                val bookId = playerAbsBookId ?: return@SoundnavFullScreenPlayer
                scope.launch {
                    runCatching {
                        container.audiobookshelfRepository.setBookFinished(bookId, false)
                        container.audiobookProgressStore.clearBook(bookId)
                    }.onSuccess {
                        val first = playerAbsTracks.firstOrNull() ?: return@onSuccess
                        val index = playbackState.queue.indexOfFirst { it.id == first.id }
                        if (index >= 0) playbackViewModel.seekToQueueItem(index, 0L)
                        audiobooksViewModel.refresh()
                    }.onFailure {
                        toastHostState.showMessage(context.getString(R.string.settings_server_failed))
                    }
                }
            },
            onMarkBookUnfinished = {
                val bookId = playerAbsBookId ?: return@SoundnavFullScreenPlayer
                scope.launch {
                    runCatching {
                        container.audiobookshelfRepository.setBookFinished(bookId, false)
                        container.audiobookProgressStore.clearBook(bookId)
                    }.onSuccess { audiobooksViewModel.refresh() }
                        .onFailure { toastHostState.showMessage(context.getString(R.string.settings_server_failed)) }
                }
            },
            onSleepTimerSelect = { minutes ->
                if (minutes == null) {
                    sleepTimerPrefs.clearTimer()
                } else {
                    sleepTimerPrefs.setTimer(minutes)
                }
                refreshSleepTimer()
                context.startService(PlaybackCommands.refreshSleepTimerIntent(context))
            },
            onChapterSelected = { chapter ->
                val tracks = playerAbsTracks
                if (tracks.isEmpty()) return@SoundnavFullScreenPlayer
                val start = AbsBook(
                    id = "",
                    title = "",
                    currentTimeSeconds = chapter.startSeconds,
                    isFinished = false,
                ).resumeStartPosition(tracks)
                bookTrackQueueIndex(playbackState.queue, tracks, start.trackIndex)
                    ?.let { playbackViewModel.seekToQueueItem(it, start.positionMs) }
            },
            onSkipPreviousChapter = {
                val index = currentChapterAt(playerAbsChapters, bookPositionSeconds)?.first ?: -1
                if (index > 0) {
                    val chapter = playerAbsChapters[index - 1]
                    val tracks = playerAbsTracks
                    if (tracks.isEmpty()) return@SoundnavFullScreenPlayer
                    val start = AbsBook(
                        id = "",
                        title = "",
                        currentTimeSeconds = chapter.startSeconds,
                        isFinished = false,
                    ).resumeStartPosition(tracks)
                    bookTrackQueueIndex(playbackState.queue, tracks, start.trackIndex)
                        ?.let { playbackViewModel.seekToQueueItem(it, start.positionMs) }
                }
            },
            onSkipNextChapter = {
                val index = currentChapterAt(playerAbsChapters, bookPositionSeconds)?.first ?: -1
                if (index in 0 until playerAbsChapters.lastIndex) {
                    val chapter = playerAbsChapters[index + 1]
                    val tracks = playerAbsTracks
                    if (tracks.isEmpty()) return@SoundnavFullScreenPlayer
                    val start = AbsBook(
                        id = "",
                        title = "",
                        currentTimeSeconds = chapter.startSeconds,
                        isFinished = false,
                    ).resumeStartPosition(tracks)
                    bookTrackQueueIndex(playbackState.queue, tracks, start.trackIndex)
                        ?.let { playbackViewModel.seekToQueueItem(it, start.positionMs) }
                }
            },
            onAddBookmark = { enteredTitle, note ->
                val bookId = playerAbsBookId ?: return@SoundnavFullScreenPlayer
                val position = bookPositionSeconds ?: return@SoundnavFullScreenPlayer
                val title = enteredTitle.trim().ifBlank { formatBookmarkTitle(position) }
                scope.launch {
                    runCatching {
                        container.audiobookshelfRepository.createBookmark(bookId, position, title)
                    }.onSuccess {
                        container.bookmarkNotesStore.put(bookId, position, note)
                        playerAbsBookmarks = runCatching {
                            container.audiobookshelfRepository.getBookmarksForBook(bookId)
                        }.getOrDefault(playerAbsBookmarks)
                        playerBookmarkNotes = playerAbsBookmarks.associate { bookmark ->
                            kotlin.math.round(bookmark.timeSeconds).toLong() to
                                container.bookmarkNotesStore.get(bookId, bookmark.timeSeconds)
                        }
                        toastHostState.showMessage(context.getString(R.string.player_bookmark_saved))
                    }.onFailure {
                        toastHostState.showMessage(context.getString(R.string.player_bookmark_failed))
                    }
                }
            },
            onSaveBookmarkNote = { bookmark, note ->
                val bookId = playerAbsBookId ?: return@SoundnavFullScreenPlayer
                container.bookmarkNotesStore.put(bookId, bookmark.timeSeconds, note)
                playerBookmarkNotes = playerBookmarkNotes +
                    (kotlin.math.round(bookmark.timeSeconds).toLong() to note.trim())
            },
            onDeleteBookmark = { bookmark ->
                val bookId = playerAbsBookId ?: return@SoundnavFullScreenPlayer
                scope.launch {
                    runCatching {
                        container.audiobookshelfRepository.deleteBookmark(bookId, bookmark.timeSeconds)
                    }.onSuccess {
                        container.bookmarkNotesStore.remove(bookId, bookmark.timeSeconds)
                        playerAbsBookmarks = playerAbsBookmarks.filterNot {
                            it.timeSeconds == bookmark.timeSeconds
                        }
                        playerBookmarkNotes = playerBookmarkNotes -
                            kotlin.math.round(bookmark.timeSeconds).toLong()
                    }.onFailure {
                        toastHostState.showMessage(context.getString(R.string.player_bookmark_failed))
                    }
                }
            },
            onJumpToBookmark = { bookmark ->
                val tracks = playerAbsTracks
                if (tracks.isEmpty()) return@SoundnavFullScreenPlayer
                val start = AbsBook(
                    id = "",
                    title = "",
                    currentTimeSeconds = bookmark.timeSeconds,
                    isFinished = false,
                ).resumeStartPosition(tracks)
                bookTrackQueueIndex(playbackState.queue, tracks, start.trackIndex)
                    ?.let { playbackViewModel.seekToQueueItem(it, start.positionMs) }
            },
            onArtistClick = {
                val artistId = playbackState.artistId ?: return@SoundnavFullScreenPlayer
                val artistName = playbackState.artist.ifBlank { return@SoundnavFullScreenPlayer }
                showFullScreenPlayer = false
                navController.navigate(
                    SoundnavDestination.artistDetail(artistId, artistName),
                )
            },
        )
    }

        CompositionLocalProvider(
            LocalLayoutDirection provides LayoutDirection.Rtl,
            LocalSoundnavToastHostState provides toastHostState,
            se.soundnav.app.ui.common.LocalSideNavigation provides useSideNavigation,
            se.soundnav.app.ui.common.LocalFilterPillStyle provides (scheduledAppearance?.filterPillStyle ?: filterPillStyle),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val screenWidth = LocalConfiguration.current.screenWidthDp.dp
                ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        ModalDrawerSheet(
                            modifier = Modifier
                                .requiredWidth(screenWidth)
                                .fillMaxHeight(),
                            drawerContainerColor = PitchBlack,
                        ) {
                            AnimatedContent(
                                targetState = drawerSettingsCategory,
                                transitionSpec = { settingsPageTransition(opening = targetState != null) },
                                label = "drawerSettings",
                                modifier = Modifier.fillMaxSize(),
                            ) { category ->
                                if (category == null) {
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .windowInsetsPadding(TopAppBarDefaults.windowInsets)
                                                .height(TopBarHeight)
                                                .padding(horizontal = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = stringResource(R.string.drawer_settings),
                                                style = MaterialTheme.typography.titleLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(start = 8.dp),
                                            )
                                            IconButton(
                                                onClick = { scope.launch { drawerState.close() } },
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(CircleShape)
                                                    .background(DarkGray),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = stringResource(
                                                        R.string.drawer_close,
                                                    ),
                                                    tint = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.size(22.dp),
                                                )
                                            }
                                        }
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth()
                                                .verticalScroll(rememberScrollState())
                                                .windowInsetsPadding(WindowInsets.navigationBars)
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(20.dp),
                                        ) {
                                            val openExternalPage: (Int, Int) -> Unit = { urlRes, failedRes ->
                                                val url = context.getString(urlRes)
                                                val opened = runCatching {
                                                    context.startActivity(
                                                        android.content.Intent(
                                                            android.content.Intent.ACTION_VIEW,
                                                            android.net.Uri.parse(url),
                                                        ),
                                                    )
                                                }.isSuccess
                                                if (!opened) {
                                                    scope.launch {
                                                        toastHostState.showWarning(context.getString(failedRes))
                                                    }
                                                }
                                            }
                                            SettingsSearchField(
                                                query = settingsSearchQuery,
                                                onQueryChange = { settingsSearchQuery = it },
                                                style = scheduledAppearance?.searchFieldStyle ?: searchFieldStyle,
                                            )
                                            if (settingsSearchQuery.isNotBlank()) {
                                                SettingsSearchResults(
                                                    query = settingsSearchQuery,
                                                    onOpenCategory = { drawerSettingsCategory = it },
                                                )
                                            } else {
                                            SettingsHubSection(
                                                title = stringResource(R.string.settings_hub_section_accounts),
                                            ) {
                                                SettingsHubRow(
                                                    icon = Icons.Outlined.Dns,
                                                    tileColor = SettingsTileColors.Blue,
                                                    title = stringResource(R.string.settings_title_servers),
                                                    subtitle = stringResource(R.string.settings_hub_servers_subtitle),
                                                    onClick = {
                                                        drawerSettingsCategory = SettingsCategory.Servers
                                                    },
                                                )
                                            }
                                            SettingsHubSection(
                                                title = stringResource(R.string.settings_hub_section_listening),
                                            ) {
                                                SettingsHubRow(
                                                    icon = Icons.Outlined.LibraryMusic,
                                                    tileColor = SettingsTileColors.Pink,
                                                    title = stringResource(R.string.settings_title_music),
                                                    subtitle = stringResource(R.string.settings_hub_music_subtitle),
                                                    onClick = {
                                                        drawerSettingsCategory = SettingsCategory.Music
                                                    },
                                                    showDivider = true,
                                                )
                                                SettingsHubRow(
                                                    icon = Icons.AutoMirrored.Outlined.MenuBook,
                                                    tileColor = SettingsTileColors.Orange,
                                                    title = stringResource(R.string.settings_title_audiobooks),
                                                    subtitle = stringResource(R.string.settings_hub_audiobooks_subtitle),
                                                    onClick = {
                                                        drawerSettingsCategory = SettingsCategory.Audiobooks
                                                    },
                                                    showDivider = true,
                                                )
                                                SettingsHubRow(
                                                    icon = Icons.Outlined.Bedtime,
                                                    tileColor = SettingsTileColors.Indigo,
                                                    title = stringResource(R.string.settings_section_sleep),
                                                    subtitle = stringResource(R.string.settings_hub_sleep_subtitle),
                                                    onClick = {
                                                        drawerSettingsCategory = SettingsCategory.SleepTimer
                                                    },
                                                    showDivider = true,
                                                )
                                                SettingsHubRow(
                                                    icon = Icons.Outlined.DownloadDone,
                                                    tileColor = SettingsTileColors.Teal,
                                                    badge = settingsQueuedDownloads.size
                                                        .takeIf { it > 0 }
                                                        ?.let { stringResource(R.string.settings_badge_queue, it) },
                                                    title = stringResource(R.string.settings_section_downloads),
                                                    subtitle = stringResource(R.string.settings_hub_downloaded_subtitle),
                                                    onClick = {
                                                        drawerSettingsCategory = SettingsCategory.Downloaded
                                                    },
                                                )
                                            }
                                            SettingsHubSection(
                                                title = stringResource(R.string.settings_section_customization),
                                            ) {
                                                SettingsHubRow(
                                                    icon = Icons.Outlined.Palette,
                                                    tileColor = SettingsTileColors.Purple,
                                                    title = stringResource(R.string.settings_title_theme_colors),
                                                    subtitle = stringResource(R.string.settings_hub_theme_subtitle),
                                                    onClick = {
                                                        drawerSettingsCategory = SettingsCategory.Appearance
                                                    },
                                                    showDivider = true,
                                                )
                                                SettingsHubRow(
                                                    icon = Icons.Outlined.SmartDisplay,
                                                    tileColor = SettingsTileColors.Pink,
                                                    title = stringResource(R.string.settings_section_players),
                                                    subtitle = stringResource(R.string.settings_hub_players_subtitle),
                                                    onClick = {
                                                        drawerSettingsCategory = SettingsCategory.Players
                                                    },
                                                    showDivider = true,
                                                )
                                                SettingsHubRow(
                                                    icon = Icons.Outlined.Dashboard,
                                                    tileColor = SettingsTileColors.Amber,
                                                    title = stringResource(R.string.settings_title_layout),
                                                    subtitle = stringResource(R.string.settings_hub_layout_subtitle),
                                                    onClick = {
                                                        drawerSettingsCategory = SettingsCategory.Layout
                                                    },
                                                )
                                            }
                                            SettingsHubSection(
                                                title = stringResource(R.string.settings_hub_section_general),
                                            ) {
                                                SettingsHubRow(
                                                    icon = Icons.Outlined.Settings,
                                                    tileColor = SettingsTileColors.Slate,
                                                    badge = if (availableUpdate != null) {
                                                        stringResource(R.string.settings_badge_update)
                                                    } else {
                                                        null
                                                    },
                                                    title = stringResource(R.string.settings_hub_title_app),
                                                    subtitle = stringResource(R.string.settings_hub_app_details_subtitle),
                                                    onClick = {
                                                        drawerSettingsCategory = SettingsCategory.App
                                                    },
                                                    showDivider = true,
                                                )
                                                SettingsHubRow(
                                                    icon = Icons.Outlined.Notifications,
                                                    tileColor = SettingsTileColors.Red,
                                                    title = stringResource(R.string.settings_title_notifications),
                                                    subtitle = stringResource(R.string.settings_hub_notifications_short_subtitle),
                                                    onClick = {
                                                        drawerSettingsCategory = SettingsCategory.Notifications
                                                    },
                                                    showDivider = true,
                                                )
                                                SettingsHubRow(
                                                    icon = Icons.Outlined.Insights,
                                                    tileColor = SettingsTileColors.Green,
                                                    title = stringResource(R.string.settings_title_stats),
                                                    subtitle = stringResource(R.string.settings_hub_stats_sources_subtitle),
                                                    onClick = {
                                                        drawerSettingsCategory = SettingsCategory.Stats
                                                    },
                                                    showDivider = true,
                                                )
                                                SettingsHubRow(
                                                    icon = Icons.Outlined.Storage,
                                                    tileColor = SettingsTileColors.Blue,
                                                    title = stringResource(R.string.settings_title_data_backup),
                                                    subtitle = stringResource(R.string.settings_hub_data_backup_subtitle),
                                                    onClick = {
                                                        drawerSettingsCategory = SettingsCategory.Data
                                                    },
                                                )
                                            }
                                            SettingsHubSection(
                                                title = stringResource(R.string.settings_section_about),
                                            ) {
                                                SettingsHubFooterRow(
                                                    icon = Icons.Outlined.NewReleases,
                                                    title = stringResource(R.string.settings_title_changelog),
                                                    onClick = {
                                                        drawerSettingsCategory = SettingsCategory.Changelog
                                                    },
                                                    showDivider = true,
                                                )
                                                SettingsHubFooterRow(
                                                    icon = Icons.Outlined.Policy,
                                                    trailingIcon = Icons.AutoMirrored.Outlined.OpenInNew,
                                                    title = stringResource(R.string.settings_privacy_policy),
                                                    onClick = {
                                                        openExternalPage(
                                                            R.string.privacy_policy_url,
                                                            R.string.settings_privacy_policy_open_failed,
                                                        )
                                                    },
                                                    showDivider = true,
                                                )
                                                SettingsHubFooterRow(
                                                    icon = Icons.Outlined.PrivacyTip,
                                                    trailingIcon = Icons.AutoMirrored.Outlined.OpenInNew,
                                                    title = stringResource(R.string.settings_data_safety),
                                                    onClick = {
                                                        openExternalPage(
                                                            R.string.data_safety_url,
                                                            R.string.settings_data_safety_open_failed,
                                                        )
                                                    },
                                                )
                                            }
                                            }
                                            Text(
                                                text = stringResource(
                                                    R.string.settings_hub_version_label,
                                                    BuildConfig.VERSION_NAME,
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        versionTapCount += 1
                                                        if (versionTapCount >= 5) {
                                                            versionTapCount = 0
                                                            scope.launch {
                                                                toastHostState.showSuccess(
                                                                    context.getString(
                                                                        R.string.settings_changelog_unlocked,
                                                                    ),
                                                                )
                                                            }
                                                            drawerSettingsCategory =
                                                                SettingsCategory.Changelog
                                                        }
                                                    }
                                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                        }
                                    }
                                } else {
                                    SettingsScreen(
                                        container = container,
                                        category = category,
                                        scheduledProfileName = scheduledProfileName,
                                        onBack = { drawerSettingsCategory = category.parent },
                                        onOpenCategory = { drawerSettingsCategory = it },
                                        onOpenNotificationInbox = {
                                            scope.launch {
                                                drawerState.close()
                                                navController.navigate(SoundnavDestination.NOTIFICATION_INBOX) {
                                                    launchSingleTop = true
                                                }
                                            }
                                        },
                                        onRegisterDrawerBackIntercept = { settingsDrawerBackInterceptor = it },
                                        onServerChanged = { libraryViewModel.refresh(); searchViewModel.connectionChanged() },
                                        onMusicChanged = {
                                            musicTabVisible =
                                                container.isMusicTabVisible()
                                            searchViewModel.connectionChanged()
                                        },
                                        onAudiobooksChanged = {
                                            audiobooksTabVisible =
                                                container.isAudiobooksTabVisible()
                                            searchViewModel.connectionChanged()
                                        },
                                        onStatsChanged = {
                                            statsTabVisible = container.isStatsTabVisible()
                                            statsViewModel.reloadPreferences()
                                        },
                                        onSleepAtChapterEnd =
                                            if (category == SettingsCategory.SleepTimer && currentChapterSleepTarget() != null) {
                                                ::armChapterSleepTimer
                                            } else null,
                                        onSleepTimerChanged = {
                                            context.startService(
                                                PlaybackCommands.refreshSleepTimerIntent(context),
                                            )
                                        },
                                        onAudioEffectsChanged = {
                                            runCatching {
                                                context.startService(
                                                    PlaybackCommands.refreshAudioEffectsIntent(context),
                                                )
                                            }
                                        },
                                        onHomeLayoutChanged = { homeRefreshToken++ },
                                        onAppearanceRandomized = onAppearanceRandomized,
                                        onImportPlaylist = {
                                            drawerSettingsCategory = null
                                            scope.launch { drawerState.close() }
                                            showPlaylistImport = true
                                        },
                                        onImportSeries = {
                                            drawerSettingsCategory = null
                                            scope.launch { drawerState.close() }
                                            launchImport(SoundnavExportType.Series)
                                        },
                                        onLibraryCacheCleared = { libraryViewModel.refresh(); homeRefreshToken++ },
                                        onAudiobooksLibraryChanged = { audiobooksViewModel.refresh(); searchViewModel.connectionChanged() },
                                        onMusicDefaultViewChanged = { libraryViewModel.applyDefaultView() },
                                        onMusicLibraryPresentationChanged = libraryViewModel::applyLibraryPresentationPreference,
                                        onAudiobookLibraryPresentationChanged = audiobooksViewModel::applyLibraryPresentationPreference,
                                        onAudiobooksDefaultViewChanged = { audiobooksViewModel.applyDefaultView() },
                                        onAudiobooksLibraryPillsVisibilityChanged = {
                                            audiobooksViewModel.applyLibraryPillsVisibility()
                                        },
                                        onAccentColorChanged = { color ->
                                            container.appPreferenceStore.setAccentColor(color)
                                            onAccentColorChanged(color)
                                        },
                                        onOnAccentColorChanged = { color ->
                                            container.appPreferenceStore.setOnAccentColor(color)
                                            onOnAccentColorChanged(color)
                                        },
                                        onThemeModeChanged = { mode ->
                                            container.appPreferenceStore.setThemeMode(mode)
                                            onThemeModeChanged(mode)
                                        },
                                        onMiniPlayerStyleChanged = { style ->
                                            miniPlayerStyle = style
                                        },
                                        onMiniPlayerCompactChanged = { compact ->
                                            miniPlayerCompact = compact
                                        },
                                        onBottomNavIconsChanged = { icons ->
                                            bottomNavIcons = icons
                                        },
                                        onBottomNavTabOrderChanged = { order ->
                                            bottomNavTabOrder = order
                                        },
                                        onCompactGenreGridChanged = { enabled ->
                                            compactGenreGridEnabled = enabled
                                        },
                                        onGenreCoversChanged = { enabled ->
                                            genreCoversEnabled = enabled
                                        },
                                        onSearchFieldStyleChanged = { style ->
                                            searchFieldStyle = style
                                        },
                                        onFilterPillStyleChanged = { style ->
                                            filterPillStyle = style
                                        },
                                        onBottomNavOpacityChanged = { level ->
                                            bottomNavOpacityLevel = level
                                            onBottomNavOpacityChanged(level)
                                        },
                                        onBottomNavSelectionStyleChanged = { style ->
                                            bottomNavSelectionStyle = style
                                            onBottomNavSelectionStyleChanged(style)
                                        },
                                        onArtworkTreatmentChanged = { treatment ->
                                            artworkTreatment = treatment
                                            onArtworkTreatmentChanged(treatment)
                                        },
                                        onNowPlayingIndicatorStyleChanged = { style ->
                                            nowPlayingIndicatorStyle = style
                                            onNowPlayingIndicatorStyleChanged(style)
                                        },
                                        onLibraryDensityChanged = { level ->
                                            libraryDensityLevel = level
                                            onLibraryDensityChanged(level)
                                        },
                                        onMotionIntensityChanged = { level ->
                                            motionIntensityLevel = level
                                            onMotionIntensityChanged(level)
                                        },
                                        onMatchAccentToCoverChanged = { enabled ->
                                            matchAccentToCover = enabled
                                            onMatchAccentToCoverChanged(enabled)
                                        },
                                        onFullPlayerLookChanged = { preset ->
                                            fullPlayerLook = preset
                                            onFullPlayerLookChanged(preset)
                                        },
                                        onMiniPlayerColorModeChanged = onMiniPlayerColorModeChanged,
                                        onMiniPlayerSolidColorChanged = onMiniPlayerSolidColorChanged,
                                        onMiniPlayerPlayButtonStyleChanged = onMiniPlayerPlayButtonStyleChanged,
                                        onFullPlayerColorModeChanged = onFullPlayerColorModeChanged,
                                        onFullPlayerSolidColorChanged = onFullPlayerSolidColorChanged,
                                        onCoverCornerStyleChanged = { style ->
                                            coverCornerStyle = style
                                            onCoverCornerStyleChanged(style)
                                        },
                                        onBottomNavLabelModeChanged = { mode ->
                                            bottomNavLabelMode = mode
                                        },
                                        onStatsChartThemeChanged = { theme ->
                                            statsChartTheme = theme
                                            onStatsChartThemeChanged(theme)
                                        },
                                        onHapticLevelChanged = onHapticLevelChanged,
                                        onOrientationLockChanged = onOrientationLockChanged,
                                        onCheckForUpdates = ::checkForUpdatesNow,
                                    )
                                }
                            }
                        }
                    }
                },
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    val homeBackdropModifier = if (showHomeColorBackdrop) {
                        val colors = LocalSoundnavColors.current
                        val accent = SoundnavPurple
                        val style = LocalAppearanceOptions.current.homeBackdropStyle
                        remember(colors, accent, style) {
                            Modifier.homeColorBackdrop(colors.background, colors.isDark, style, accent)
                        }
                    } else Modifier
                    val showHomeFilter = container.credentialsStore.hasCredentials() &&
                        container.audiobookshelfRepository.hasConfiguredBackend()
                    val enabledStatsSources = buildList {
                        if (statsState.showSoundnavStats) add(StatsSourceFilter.SOUNDNAV)
                        if (statsState.showAudiobookStats) add(StatsSourceFilter.AUDIOBOOKS)
                        if (statsState.showMusicStats) add(StatsSourceFilter.MUSIC)
                    }
                    val activeStatsFilter = if (statsSourceFilter in enabledStatsSources) {
                        statsSourceFilter
                    } else {
                        StatsSourceFilter.ALL
                    }
                    Row(modifier = Modifier.fillMaxSize().background(PitchBlack)) {
                    if (showTabs && useSideNavigation) {
                        SoundnavSideBar(
                            selectedTabRoute = selectedBottomTab,
                            includeMusic = musicTabVisible,
                            includeAudiobooks = audiobooksTabVisible,
                            includeStats = statsTabVisible,
                            iconPreferences = effectiveBottomNavIcons,
                            tabOrder = effectiveBottomNavTabOrder,
                            colors = bottomNavPalette,
                            showLabels = effectiveBottomNavLabelMode.showLabels,
                            tabHeight = bottomBarHeight,
                            selectionStyle = effectiveBottomNavSelectionStyle,
                            onDestinationClick = openTab,
                        )
                    }
                    Scaffold(
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (showTabs && useSideNavigation) {
                                    // The side bar already keeps clear of a cutout or system bar on this edge.
                                    Modifier.consumeWindowInsets(
                                        WindowInsets.safeDrawing.only(WindowInsetsSides.Left),
                                    )
                                } else {
                                    Modifier
                                },
                            )
                            .then(homeBackdropModifier),
                        containerColor = if (showHomeColorBackdrop) Color.Transparent else PitchBlack,
                        // A transparent container has no matching content colour, so Compose would
                        // fall back to black text; keep the theme's text colour instead.
                        contentColor = MaterialTheme.colorScheme.onBackground,
                        topBar = {
                            val topBarBackground = if (showHomeColorBackdrop) Color.Transparent else PitchBlack
                            val topBarColors = TopAppBarDefaults.topAppBarColors(
                                containerColor = topBarBackground,
                                scrolledContainerColor = topBarBackground,
                                // Match icon tint to theme (default onSurfaceVariant is muted).
                                actionIconContentColor = MaterialTheme.colorScheme.onSurface,
                            )
                            val topBarInsets = if (showHomeColorBackdrop) {
                                TopAppBarDefaults.windowInsets.union(
                                    WindowInsets.displayCutout.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                                )
                            } else TopAppBarDefaults.windowInsets
                            val topBarRoute = if (isNotificationInbox) {
                                navController.previousBackStackEntry?.destination?.route
                            } else {
                                currentRoute
                            }
                            val regularTopBar: @Composable () -> Unit = {
                                if (librarySelecting || audiobooksSelecting || searchSelecting) {
                                    val selectedCount = when {
                                        librarySelecting -> libraryState.selectedCount
                                        audiobooksSelecting -> audiobooksState.selectedCount
                                        else -> searchState.selectedCount
                                    }
                                    val clearSelection = when {
                                        librarySelecting -> libraryViewModel::clearSelection
                                        audiobooksSelecting -> audiobooksViewModel::clearSelection
                                        else -> searchViewModel::clearSelection
                                    }
                                    val selectedSongs = when {
                                        librarySelecting &&
                                            libraryState.selectionFilter ==
                                                se.soundnav.app.ui.library.LibraryFilter.Songs ->
                                            selectedLibrarySongs
                                        searchSelecting -> selectedSearchSongs
                                        else -> emptyList()
                                    }
                                    TopAppBar(
                                        title = {
                                            Text(
                                                stringResource(
                                                    R.string.library_selected_count,
                                                    selectedCount,
                                                ),
                                            )
                                        },
                                        navigationIcon = {
                                            IconButton(onClick = clearSelection) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = stringResource(R.string.library_clear_selection),
                                                )
                                            }
                                        },
                                        actions = {
                                            if (selectedSongs.isNotEmpty()) {
                                                IconButton(
                                                    onClick = {
                                                        openPlaylistPicker(
                                                            selectedSongs,
                                                            fromSelection = true,
                                                        )
                                                    },
                                                ) {
                                                    Icon(
                                                        imageVector = ItemActionIcons.AddToPlaylist,
                                                        contentDescription = stringResource(
                                                            R.string.item_action_add_to_playlist,
                                                        ),
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        scope.launch {
                                                            try {
                                                                selectedSongs.forEach {
                                                                    container.offlineLibrary.downloadSong(it)
                                                                }
                                                                clearSelection()
                                                            } catch (e: Exception) {
                                                                toastHostState.showMessage(
                                                                    context.getString(
                                                                        downloadErrorMessageRes(
                                                                            e,
                                                                            R.string.item_action_download_failed,
                                                                        ),
                                                                    ),
                                                                )
                                                            }
                                                        }
                                                    },
                                                ) {
                                                    Icon(
                                                        imageVector = ItemActionIcons.Download,
                                                        contentDescription = stringResource(
                                                            R.string.item_action_download,
                                                        ),
                                                    )
                                                }
                                            }
                                            if (selectedBooks.isNotEmpty()) {
                                                IconButton(
                                                    onClick = {
                                                        showCreateSeries = true
                                                        createSeriesBooks = selectedBooks
                                                        createSeriesPreselectedBookIds =
                                                            selectedBooks.mapTo(mutableSetOf()) { it.id }
                                                        createSeriesLoading = false
                                                    },
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Add,
                                                        contentDescription = stringResource(
                                                            R.string.create_option_series,
                                                        ),
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        scope.launch {
                                                            try {
                                                                selectedBooks.forEach {
                                                                    container.audiobookshelfRepository.setBookFinished(
                                                                        it.id,
                                                                        finished = true,
                                                                    )
                                                                    container.audiobookProgressStore.clearBook(it.id)
                                                                }
                                                                clearSelection()
                                                                audiobooksViewModel.refresh()
                                                            } catch (e: Exception) {
                                                                toastHostState.showMessage(
                                                                    context.getString(
                                                                        R.string.settings_server_failed,
                                                                    ),
                                                                )
                                                            }
                                                        }
                                                    },
                                                ) {
                                                    Icon(
                                                        imageVector = ItemActionIcons.MarkFinished,
                                                        contentDescription = stringResource(
                                                            R.string.abs_action_mark_finished,
                                                        ),
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        scope.launch {
                                                            try {
                                                                selectedBooks.forEach {
                                                                    container.audiobookshelfRepository.setBookFinished(
                                                                        it.id,
                                                                        finished = false,
                                                                    )
                                                                    container.audiobookProgressStore.clearBook(it.id)
                                                                }
                                                                clearSelection()
                                                                audiobooksViewModel.refresh()
                                                            } catch (e: Exception) {
                                                                toastHostState.showMessage(
                                                                    context.getString(
                                                                        R.string.settings_server_failed,
                                                                    ),
                                                                )
                                                            }
                                                        }
                                                    },
                                                ) {
                                                    Icon(
                                                        imageVector = ItemActionIcons.MarkUnfinished,
                                                        contentDescription = stringResource(
                                                            R.string.abs_action_mark_unfinished,
                                                        ),
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { showDeleteBooksConfirm = true },
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Delete,
                                                        contentDescription = stringResource(
                                                            R.string.abs_action_delete_book,
                                                        ),
                                                    )
                                                }
                                            }
                                            if (librarySelecting &&
                                                libraryState.selectionFilter ==
                                                    se.soundnav.app.ui.library.LibraryFilter.Playlists
                                            ) {
                                                IconButton(
                                                    onClick = { showDeletePlaylistsConfirm = true },
                                                    enabled = !libraryState.isDeleting,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Delete,
                                                        contentDescription = stringResource(R.string.library_delete),
                                                    )
                                                }
                                            }
                                        },
                                        colors = topBarColors,
                                        expandedHeight = TopBarHeight,
                                    )
                                } else if (topBarRoute == SoundnavDestination.Search.route) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .windowInsetsPadding(TopAppBarDefaults.windowInsets)
                                            .height(soundnavSearchFieldHeight() + SearchTopBarBottomPadding)
                                            .padding(
                                                start = 16.dp,
                                                end = 16.dp,
                                                bottom = SearchTopBarBottomPadding,
                                            ),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    ) {
                                        SearchTopBarField(
                                            query = searchState.query,
                                            onQueryChange = searchViewModel::updateQuery,
                                            onSearch = searchViewModel::commitQuery,
                                            autoFocus = searchFocusConsumed != searchFocusToken,
                                            onAutoFocusConsumed = {
                                                searchFocusConsumed = searchFocusToken
                                            },
                                            modifier = Modifier.weight(1f),
                                            style = scheduledAppearance?.searchFieldStyle ?: searchFieldStyle,
                                        )
                                        IconButton(
                                            onClick = { scope.launch { drawerState.open() } },
                                            modifier = Modifier.size(48.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Menu,
                                                contentDescription = stringResource(R.string.nav_menu),
                                            )
                                        }
                                    }
                                } else {
                                    var sourceMenuExpanded by remember {
                                        mutableStateOf(false)
                                    }
                                    val pageTitleRes = when (topBarRoute) {
                                        SoundnavDestination.Home.route -> R.string.nav_home
                                        SoundnavDestination.Music.route -> R.string.nav_music
                                        SoundnavDestination.Audiobooks.route -> R.string.nav_audiobooks
                                        SoundnavDestination.Stats.route -> R.string.stats_page_title
                                        else -> R.string.app_name
                                    }
                                    val showSourceMenu =
                                        topBarRoute == SoundnavDestination.Music.route ||
                                            topBarRoute == SoundnavDestination.Audiobooks.route
                                    val sourceMode = if (
                                        topBarRoute == SoundnavDestination.Audiobooks.route
                                    ) {
                                        audiobooksState.sourceMode
                                    } else {
                                        libraryState.sourceMode
                                    }
                                    TopAppBar(
                                        title = {
                                            if (showSourceMenu) {
                                                Box {
                                                    Row(
                                                        modifier = Modifier.clickable {
                                                            sourceMenuExpanded = true
                                                        },
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Text(
                                                            text = if (
                                                                sourceMode ==
                                                                LibrarySourceMode.Downloaded
                                                            ) {
                                                                stringResource(
                                                                    R.string.library_source_downloaded,
                                                                )
                                                            } else {
                                                                stringResource(pageTitleRes)
                                                            },
                                                            color = if (
                                                                sourceMode ==
                                                                LibrarySourceMode.Downloaded
                                                            ) {
                                                                DownloadedGreen
                                                            } else {
                                                                Color.Unspecified
                                                            },
                                                        )
                                                        Icon(
                                                            imageVector = Icons.Default.KeyboardArrowDown,
                                                            contentDescription = stringResource(
                                                                R.string.library_source_menu,
                                                            ),
                                                            modifier = Modifier.size(22.dp),
                                                        )
                                                    }
                                                    DropdownMenu(
                                                        expanded = sourceMenuExpanded,
                                                        onDismissRequest = {
                                                            sourceMenuExpanded = false
                                                        },
                                                    ) {
                                                        DropdownMenuItem(
                                                            text = {
                                                                Text(
                                                                    stringResource(
                                                                        R.string.library_source_all,
                                                                    ),
                                                                )
                                                            },
                                                            onClick = {
                                                                sourceMenuExpanded = false
                                                                if (topBarRoute ==
                                                                    SoundnavDestination.Audiobooks.route
                                                                ) {
                                                                    audiobooksViewModel.setSourceMode(
                                                                        LibrarySourceMode.All,
                                                                    )
                                                                } else {
                                                                    libraryViewModel.setSourceMode(
                                                                        LibrarySourceMode.All,
                                                                    )
                                                                }
                                                            },
                                                            trailingIcon = {
                                                                if (sourceMode ==
                                                                    LibrarySourceMode.All
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Default.Check,
                                                                        contentDescription = null,
                                                                        tint = SoundnavPurpleLight,
                                                                    )
                                                                }
                                                            },
                                                        )
                                                        DropdownMenuItem(
                                                            text = {
                                                                Text(
                                                                    stringResource(
                                                                        R.string.library_source_downloaded,
                                                                    ),
                                                                )
                                                            },
                                                            onClick = {
                                                                sourceMenuExpanded = false
                                                                if (topBarRoute ==
                                                                    SoundnavDestination.Audiobooks.route
                                                                ) {
                                                                    audiobooksViewModel.setSourceMode(
                                                                        LibrarySourceMode.Downloaded,
                                                                    )
                                                                } else {
                                                                    libraryViewModel.setSourceMode(
                                                                        LibrarySourceMode.Downloaded,
                                                                    )
                                                                }
                                                            },
                                                            trailingIcon = {
                                                                if (sourceMode ==
                                                                    LibrarySourceMode.Downloaded
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Default.Check,
                                                                        contentDescription = null,
                                                                        tint = SoundnavPurpleLight,
                                                                    )
                                                                }
                                                            },
                                                        )
                                                    }
                                                }
                                            } else {
                                                Text(stringResource(pageTitleRes))
                                            }
                                        },
                                        actions = {
                                            if (playbackState.hasActiveTrack && !isDeviceMusicTrack(playbackState.currentTrackId)) {
                                                SoundnavCastButton(
                                                    modifier = Modifier.padding(end = 4.dp),
                                                    size = 40.dp,
                                                )
                                            }
                                            if (topBarRoute == SoundnavDestination.Music.route ||
                                                topBarRoute == SoundnavDestination.Home.route && !musicTabVisible
                                            ) {
                                                IconButton(onClick = { navController.navigate(SoundnavDestination.DEVICE_MUSIC) }) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.LibraryMusic,
                                                        contentDescription = stringResource(R.string.device_music_title),
                                                    )
                                                }
                                            }
                                            if (topBarRoute == SoundnavDestination.Home.route) {
                                                val notifications by container.savedNotificationsStore.items.collectAsStateWithLifecycle()
                                                NotificationInboxButton(
                                                    hasUnread = notifications.any { it.isUnread },
                                                    onClick = {
                                                        navController.navigate(SoundnavDestination.NOTIFICATION_INBOX) {
                                                            launchSingleTop = true
                                                        }
                                                    },
                                                )
                                            }
                                            IconButton(
                                                onClick = { scope.launch { drawerState.open() } },
                                                // Match Search: 40.dp + ~16.dp trailing (TopAppBar adds 4.dp).
                                                modifier = Modifier
                                                    .padding(end = 12.dp)
                                                    .size(48.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Menu,
                                                    contentDescription = stringResource(
                                                        R.string.nav_menu,
                                                    ),
                                                )
                                            }
                                        },
                                        colors = topBarColors,
                                        expandedHeight = TopBarHeight,
                                        windowInsets = topBarInsets,
                                    )
                                }
                            }
                            if (showTopBar) {
                                AnimatedContent(
                                    targetState = isNotificationInbox,
                                    transitionSpec = { settingsPageTransition(opening = targetState) },
                                    label = "notificationInboxTopBar",
                                ) { showInboxBar ->
                                    if (showInboxBar) {
                                        TopAppBar(
                                            title = { Text(stringResource(R.string.settings_title_notifications)) },
                                            navigationIcon = {
                                                IconButton(onClick = { navController.popBackStack() }) {
                                                    Icon(
                                                        Icons.AutoMirrored.Filled.ArrowBack,
                                                        stringResource(R.string.settings_back),
                                                    )
                                                }
                                            },
                                            actions = {
                                                NotificationInboxActions(
                                                    store = container.savedNotificationsStore,
                                                    onOpenSettings = ::openNotificationSettings,
                                                )
                                            },
                                            colors = topBarColors,
                                            expandedHeight = TopBarHeight,
                                            windowInsets = topBarInsets,
                                        )
                                    } else {
                                        Column {
                                            regularTopBar()
                                            val filterRowModifier = Modifier.windowInsetsPadding(
                                                topBarInsets.only(WindowInsetsSides.Horizontal),
                                            )
                                            if (topBarRoute == SoundnavDestination.Home.route && showHomeFilter) {
                                                HomeContentFilterPills(
                                                    selected = homeContentFilter,
                                                    onSelected = { homeContentFilter = it },
                                                    modifier = filterRowModifier,
                                                )
                                            }
                                            if (topBarRoute == SoundnavDestination.Stats.route &&
                                                !statsState.isLoading && enabledStatsSources.size > 1
                                            ) {
                                                StatsSourcePills(
                                                    sources = enabledStatsSources,
                                                    selected = activeStatsFilter,
                                                    onSelected = { statsSourceFilter = it },
                                                    modifier = filterRowModifier,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        bottomBar = {},
                    ) { innerPadding ->
                        val showMiniPlayer = playbackState.hasActiveTrack
                        val joinedMiniPlayer = showMiniPlayer && showBottomBar && effectiveMiniPlayerStyle == MiniPlayerStyle.JOINED
                        val floatingMiniPlayer = effectiveMiniPlayerStyle == MiniPlayerStyle.FLOATING
                        val pillMiniPlayer = effectiveMiniPlayerStyle == MiniPlayerStyle.PILL
                        val showScrollToTopFab = showScrollToTop && onScrollToTop != null
                        val miniPlayerFabPresent =
                            (canShowCreateFab && !showCreateSheet) || showScrollToTopFab
                        val navigationBarsPadding =
                            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                        val bottomChrome = if (showBottomBar) {
                            bottomBarHeight + navigationBarsPadding
                        } else {
                            0.dp
                        }
                        val miniOverlap = if (showMiniPlayer && !miniPlayerDocked) {
                            if (floatingMiniPlayer || pillMiniPlayer) {
                                miniBarHeight + MiniPlayerFloatingMargin
                            } else {
                                miniBarHeight
                            }
                        } else {
                            0.dp
                        }
                        val miniBottomPadding = when {
                            pillMiniPlayer && miniPlayerFabPresent && showBottomBar ->
                                bottomChrome + 16.dp
                            pillMiniPlayer && miniPlayerFabPresent ->
                                16.dp
                            pillMiniPlayer && showBottomBar ->
                                bottomChrome + 16.dp
                            pillMiniPlayer ->
                                16.dp
                            (floatingMiniPlayer || pillMiniPlayer) && showBottomBar ->
                                bottomChrome + MiniPlayerFloatingMargin
                            floatingMiniPlayer || pillMiniPlayer -> MiniPlayerFloatingMargin
                            showBottomBar -> bottomChrome
                            else -> 0.dp
                        }
                        CompositionLocalProvider(
                            LocalMiniPlayerOverlap provides (miniOverlap + bottomChrome),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(top = if (showTopBar) innerPadding.calculateTopPadding() else 0.dp)
                                    .then(
                                        if (showHomeColorBackdrop) {
                                            Modifier.windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                                        } else Modifier,
                                    )
                                    .padding(
                                        bottom = if (showBottomBar) {
                                            0.dp
                                        } else {
                                            navigationBarsPadding
                                        },
                                    ),
                            ) {
                                ProvideScrollToTopHandler(
                                    onScrollToTopChanged = { visible, scrollToTop ->
                                        showScrollToTop = visible
                                        onScrollToTop = scrollToTop
                                    },
                                ) {
                                NavHost(
                                    navController = navController,
                                    startDestination = SoundnavDestination.Home.route,
                                    modifier = if (showBottomBar && bottomNavBlurEnabled) {
                                        Modifier.fillMaxSize().bottomNavBackdropBlur(
                                            bottomChrome + if (joinedMiniPlayer) miniBarHeight else 0.dp,
                                        )
                                    } else Modifier,
                                ) {
                                    composable(
                                        route = SoundnavDestination.NOTIFICATION_INBOX,
                                        enterTransition = { settingsPageTransition(opening = true).targetContentEnter },
                                        exitTransition = { settingsPageTransition(opening = false).initialContentExit },
                                    ) {
                                        NotificationInboxScreen(
                                            store = container.savedNotificationsStore,
                                            onOpenSettings = ::openNotificationSettings,
                                        )
                                    }
                                    composable(
                                        route = SoundnavDestination.Home.route,
                                        popEnterTransition = {
                                            if (initialState.destination.route == SoundnavDestination.NOTIFICATION_INBOX) {
                                                settingsPageTransition(opening = false).targetContentEnter
                                            } else null
                                        },
                                        exitTransition = {
                                            if (targetState.destination.route == SoundnavDestination.NOTIFICATION_INBOX) {
                                                settingsPageTransition(opening = true).initialContentExit
                                            } else null
                                        },
                                    ) {
                                        HomeScreen(
                                            container = container,
                                            onSongSelected = onSongTapped,
                                            contentFilter = if (showHomeFilter) homeContentFilter else HomeContentFilter.All,
                                            onAlbumSelected = { album ->
                                                navController.navigate(
                                                    SoundnavDestination.albumDetail(
                                                        album.id,
                                                        album.displayTitle,
                                                    ),
                                                )
                                            },
                                            onOpenPinnedSection = { entry ->
                                                entry.pin?.let { pin ->
                                                    val route = if (entry.id == HomeSectionId.PinnedPlaylist) {
                                                        SoundnavDestination.playlistDetail(pin.mediaId, pin.title)
                                                    } else {
                                                        SoundnavDestination.seriesDetail(pin.mediaId, pin.title)
                                                    }
                                                    navController.navigate(route)
                                                }
                                            },
                                            onAudiobookSelected = { book ->
                                                navController.navigate(
                                                    SoundnavDestination.audiobookDetail(book.id, book.title),
                                                )
                                            },
                                            onPlayAudiobook = { book ->
                                                playAudiobook(book, toggleCurrent = true)
                                            },
                                            onAudiobookSeriesSelected = { series ->
                                                navController.navigate(
                                                    SoundnavDestination.seriesDetail(
                                                        series.id,
                                                        series.name,
                                                    ),
                                                )
                                            },
                                            onAudiobookAuthorSelected = { author ->
                                                navController.navigate(
                                                    SoundnavDestination.authorDetail(
                                                        author.id,
                                                        author.name,
                                                    ),
                                                )
                                            },
                                            onOverflow = { overflowTarget = it },
                                            onShowAll = { section ->
                                                navController.navigate(SoundnavDestination.homeSection(section.id))
                                            },
                                            onMessage = { message ->
                                                scope.launch { toastHostState.showMessage(message) }
                                            },
                                            refreshToken = homeRefreshToken,
                                            onRefreshAudiobooks = {
                                                audiobooksViewModel.refreshForHome()
                                            },
                                            currentTrackId = playbackState.currentTrackId,
                                            isPlaying = playbackState.isPlaying,
                                            isEditMode = false,
                                        )
                                    }
                                    composable(
                                        route = SoundnavDestination.HOME_SECTION,
                                        arguments = listOf(
                                            navArgument("section") { type = NavType.StringType },
                                        ),
                                    ) { entry ->
                                        HomeSectionId.fromId(entry.arguments?.getString("section").orEmpty())?.let { section ->
                                            HomeSectionScreen(
                                                container = container,
                                                section = section,
                                                onBack = { navController.popBackStack() },
                                                onSongSelected = onSongTapped,
                                                onAlbumSelected = { album ->
                                                    navController.navigate(
                                                        SoundnavDestination.albumDetail(album.id, album.displayTitle),
                                                    )
                                                },
                                                onAudiobookSelected = { book ->
                                                    navController.navigate(
                                                        SoundnavDestination.audiobookDetail(book.id, book.title),
                                                    )
                                                },
                                                onSeriesSelected = { series ->
                                                    navController.navigate(
                                                        SoundnavDestination.seriesDetail(series.id, series.name),
                                                    )
                                                },
                                                onAuthorSelected = { author ->
                                                    navController.navigate(
                                                        SoundnavDestination.authorDetail(author.id, author.name),
                                                    )
                                                },
                                                onOverflow = { overflowTarget = it },
                                                currentTrackId = playbackState.currentTrackId,
                                                isPlaying = playbackState.isPlaying,
                                            )
                                        }
                                    }
                                    composable(SoundnavDestination.Search.route) {
                                        SearchScreen(
                                            container = container,
                                            useCompactGenreGrid = effectiveCompactGenreGrid,
                                            showGenreCovers = scheduledAppearance?.genreCoversEnabled ?: genreCoversEnabled,
                                            onSongSelected = { songs, index ->
                                                onSongTapped(
                                                    songs,
                                                    index,
                                                    context.getString(R.string.search_playing_from),
                                                )
                                            },
                                            onExcludedSongSelected = { song ->
                                                playMusic(listOf(song), 0, context.getString(R.string.search_playing_from), searchSelection = true)
                                            },
                                            onSongOverflow = { song ->
                                                overflowTarget = OverflowTarget.SongItem(song)
                                            },
                                            onGenreSelected = { genre ->
                                                navController.navigate(
                                                    SoundnavDestination.genreDetail(genre.value),
                                                )
                                            },
                                            onAlbumSelected = { album ->
                                                navController.navigate(
                                                    SoundnavDestination.albumDetail(
                                                        album.id,
                                                        album.displayTitle,
                                                    ),
                                                )
                                            },
                                            onArtistSelected = { artist ->
                                                navController.navigate(
                                                    SoundnavDestination.artistDetail(
                                                        artist.id,
                                                        artist.name,
                                                    ),
                                                )
                                            },
                                            onPlaylistSelected = onPlaylistSelected,
                                            onAudiobookAuthorSelected = { author ->
                                                navController.navigate(
                                                    SoundnavDestination.authorDetail(author.id, author.name),
                                                )
                                            },
                                            onAudiobookSeriesSelected = { series ->
                                                navController.navigate(
                                                    SoundnavDestination.seriesDetail(series.id, series.name),
                                                )
                                            },
                                            onAudiobookSelected = { book ->
                                                navController.navigate(
                                                    SoundnavDestination.audiobookDetail(book.id, book.title),
                                                )
                                            },
                                            onAudiobookOverflow = { book ->
                                                overflowTarget = OverflowTarget.AbsBookItem(book)
                                            },
                                            onCollectionOverflow = { overflowTarget = it },
                                            currentTrackId = playbackState.currentTrackId,
                                            isPlaying = playbackState.isPlaying,
                                            viewModel = searchViewModel,
                                        )
                                    }
                                    composable(
                                        route = SoundnavDestination.GENRE_DETAIL,
                                        arguments = listOf(
                                            navArgument("genre") { type = NavType.StringType },
                                        ),
                                    ) { entry ->
                                        val genre = Uri.decode(
                                            entry.arguments?.getString("genre").orEmpty(),
                                        )
                                        GenreDetailScreen(
                                            container = container,
                                            genre = genre,
                                            onBack = { navController.popBackStack() },
                                            onPlaySongs = startPlayback,
                                            onSongSelected = onSongTapped,
                                            onSongOverflow = { song ->
                                                overflowTarget = OverflowTarget.SongItem(song)
                                            },
                                        )
                                    }
                                    composable(SoundnavDestination.DEVICE_MUSIC) {
                                        DeviceMusicScreen(
                                            library = container.deviceMusicLibrary,
                                            onBack = { navController.popBackStack() },
                                            onPlaySongs = startPlayback,
                                            currentTrackId = playbackState.currentTrackId,
                                            isPlaying = playbackState.isPlaying,
                                        )
                                    }
                                    composable(SoundnavDestination.Music.route) {
                                        val density = LocalAppearanceOptions.current.musicDensity
                                            ?: LocalLibraryDensity.current
                                        CompositionLocalProvider(LocalLibraryDensity provides density) {
                                            LibraryScreen(
                                                container = container,
                                                onPlaylistSelected = onPlaylistSelected,
                                                onSongSelected = onSongTapped,
                                                onAlbumSelected = { album ->
                                                    navController.navigate(
                                                        SoundnavDestination.albumDetail(
                                                            album.id,
                                                            album.displayTitle,
                                                        ),
                                                    )
                                                },
                                                onArtistSelected = { artist ->
                                                    navController.navigate(
                                                        SoundnavDestination.artistDetail(
                                                            artist.id,
                                                            artist.name,
                                                        ),
                                                    )
                                                },
                                                onOverflow = { overflowTarget = it },
                                                currentTrackId = playbackState.currentTrackId,
                                                isPlaying = playbackState.isPlaying,
                                                viewModel = libraryViewModel,
                                            )
                                        }
                                    }
                                    composable(SoundnavDestination.Audiobooks.route) {
                                        val density = LocalAppearanceOptions.current.audiobookDensity
                                            ?: LocalLibraryDensity.current
                                        CompositionLocalProvider(LocalLibraryDensity provides density) {
                                            AudiobooksScreen(
                                                container = container,
                                                onOpenSettings = {
                                                    drawerSettingsCategory = SettingsCategory.Servers
                                                    scope.launch { drawerState.open() }
                                                },
                                                onBookSelected = { book ->
                                                    navController.navigate(
                                                        SoundnavDestination.audiobookDetail(book.id, book.title),
                                                    )
                                                },
                                                onSeriesSelected = { series ->
                                                    navController.navigate(
                                                        SoundnavDestination.seriesDetail(
                                                            series.id,
                                                            series.name,
                                                        ),
                                                    )
                                                },
                                                onCollectionSelected = { collection ->
                                                    navController.navigate(
                                                        SoundnavDestination.collectionDetail(
                                                            collection.id,
                                                            collection.name,
                                                        ),
                                                    )
                                                },
                                                onAuthorSelected = { author ->
                                                    navController.navigate(
                                                        SoundnavDestination.authorDetail(author.id, author.name),
                                                    )
                                                },
                                                viewModel = audiobooksViewModel,
                                                onOverflow = { overflowTarget = it },
                                                currentTrackId = playbackState.currentTrackId,
                                                isPlaying = playbackState.isPlaying,
                                            )
                                        }
                                    }
                                    composable(SoundnavDestination.Stats.route) {
                                        StatsScreen(
                                            uiState = statsState,
                                            activeFilter = activeStatsFilter,
                                            onRefresh = { statsViewModel.refresh() },
                                        )
                                    }
                                    composable(
                                        route = SoundnavDestination.AUDIOBOOK_DETAIL,
                                        arguments = listOf(
                                            navArgument("bookId") { type = NavType.StringType },
                                            navArgument("name") {
                                                type = NavType.StringType
                                                defaultValue = ""
                                            },
                                        ),
                                    ) { entry ->
                                        val bookId = entry.arguments?.getString("bookId").orEmpty()
                                        val name = Uri.decode(entry.arguments?.getString("name").orEmpty())
                                        AudiobookBookDetailScreen(
                                            container = container,
                                            bookId = bookId,
                                            initialName = name,
                                            onBack = { navController.popBackStack() },
                                            onPlay = { book, tracks, startAtSeconds ->
                                                playAudiobook(book, tracks, startAtSeconds)
                                            },
                                            onOverflow = { overflowTarget = it },
                                            currentTrackId = playbackState.currentTrackId,
                                            isPlaying = playbackState.isPlaying,
                                        )
                                    }
                                    composable(
                                        route = SoundnavDestination.PLAYLIST_DETAIL,
                                        arguments = listOf(
                                            navArgument("playlistId") { type = NavType.StringType },
                                            navArgument("name") {
                                                type = NavType.StringType
                                                defaultValue = ""
                                            },
                                        ),
                                    ) { entry ->
                                        val playlistId = entry.arguments?.getString("playlistId").orEmpty()
                                        val name = Uri.decode(entry.arguments?.getString("name").orEmpty())
                                        PlaylistDetailScreen(
                                            container = container,
                                            playlistId = playlistId,
                                            initialName = name,
                                            onBack = { navController.popBackStack() },
                                            onPlaySongs = startPlayback,
                                            onSongSelected = onSongTapped,
                                            onOverflow = { overflowTarget = it },
                                            onDelete = { playlist ->
                                                playlistDeleteReturnsToLibrary = true
                                                playlistToDelete = playlist
                                            },
                                            onMessage = { message ->
                                                scope.launch { toastHostState.showMessage(message) }
                                            },
                                            currentTrackId = playbackState.currentTrackId,
                                            isPlaying = playbackState.isPlaying,
                                            offlineOnly = libraryState.sourceMode ==
                                                LibrarySourceMode.Downloaded,
                                        )
                                    }
                                    composable(
                                        route = SoundnavDestination.ALBUM_DETAIL,
                                        arguments = listOf(
                                            navArgument("albumId") { type = NavType.StringType },
                                            navArgument("name") {
                                                type = NavType.StringType
                                                defaultValue = ""
                                            },
                                        ),
                                    ) { entry ->
                                        val albumId = entry.arguments?.getString("albumId").orEmpty()
                                        val name = Uri.decode(entry.arguments?.getString("name").orEmpty())
                                        CollectionDetailScreen(
                                            container = container,
                                            kind = CollectionKind.Album,
                                            collectionId = albumId,
                                            initialName = name,
                                            onBack = { navController.popBackStack() },
                                            onPlaySongs = startPlayback,
                                            onSongSelected = onSongTapped,
                                            onOverflow = { overflowTarget = it },
                                            currentTrackId = playbackState.currentTrackId,
                                            isPlaying = playbackState.isPlaying,
                                            offlineOnly = libraryState.sourceMode ==
                                                LibrarySourceMode.Downloaded,
                                        )
                                    }
                                    composable(
                                        route = SoundnavDestination.ARTIST_DETAIL,
                                        arguments = listOf(
                                            navArgument("artistId") { type = NavType.StringType },
                                            navArgument("name") {
                                                type = NavType.StringType
                                                defaultValue = ""
                                            },
                                        ),
                                    ) { entry ->
                                        val artistId = entry.arguments?.getString("artistId").orEmpty()
                                        val name = Uri.decode(entry.arguments?.getString("name").orEmpty())
                                        CollectionDetailScreen(
                                            container = container,
                                            kind = CollectionKind.Artist,
                                            collectionId = artistId,
                                            initialName = name,
                                            onBack = { navController.popBackStack() },
                                            onPlaySongs = startPlayback,
                                            onSongSelected = onSongTapped,
                                            onOverflow = { overflowTarget = it },
                                            currentTrackId = playbackState.currentTrackId,
                                            isPlaying = playbackState.isPlaying,
                                            offlineOnly = libraryState.sourceMode ==
                                                LibrarySourceMode.Downloaded,
                                        )
                                    }
                                    composable(
                                        route = SoundnavDestination.SERIES_DETAIL,
                                        arguments = listOf(
                                            navArgument("seriesId") { type = NavType.StringType },
                                            navArgument("name") {
                                                type = NavType.StringType
                                                defaultValue = ""
                                            },
                                        ),
                                    ) { entry ->
                                        val seriesId = entry.arguments?.getString("seriesId").orEmpty()
                                        val name = Uri.decode(entry.arguments?.getString("name").orEmpty())
                                        SeriesDetailScreen(
                                            container = container,
                                            seriesId = seriesId,
                                            initialName = name,
                                            onBack = { navController.popBackStack() },
                                            onDeleted = {
                                                audiobooksViewModel.refreshSeries()
                                                navController.popBackStack()
                                            },
                                            onPlayBook = { book -> playAudiobook(book) },
                                            onBookSelected = { book ->
                                                navController.navigate(
                                                    SoundnavDestination.audiobookDetail(book.id, book.title),
                                                )
                                            },
                                            onOverflow = { overflowTarget = it },
                                            currentTrackId = playbackState.currentTrackId,
                                            isPlaying = playbackState.isPlaying,
                                            refreshToken = seriesDetailRefreshToken,
                                        )
                                    }
                                    composable(
                                        route = SoundnavDestination.COLLECTION_DETAIL,
                                        arguments = listOf(
                                            navArgument("collectionId") { type = NavType.StringType },
                                            navArgument("name") {
                                                type = NavType.StringType
                                                defaultValue = ""
                                            },
                                        ),
                                    ) { entry ->
                                        val collectionId =
                                            entry.arguments?.getString("collectionId").orEmpty()
                                        val name = Uri.decode(entry.arguments?.getString("name").orEmpty())
                                        AudiobookCollectionDetailScreen(
                                            container = container,
                                            collectionId = collectionId,
                                            initialName = name,
                                            membershipEpoch = collectionMembershipEpoch,
                                            onBack = { navController.popBackStack() },
                                            onPlayBook = { book ->
                                                playAudiobook(book)
                                            },
                                            onBookSelected = { book ->
                                                navController.navigate(
                                                    SoundnavDestination.audiobookDetail(book.id, book.title),
                                                )
                                            },
                                            onOverflow = { overflowTarget = it },
                                            currentTrackId = playbackState.currentTrackId,
                                            isPlaying = playbackState.isPlaying,
                                        )
                                    }
                                    composable(
                                        route = SoundnavDestination.AUTHOR_DETAIL,
                                        arguments = listOf(
                                            navArgument("authorId") { type = NavType.StringType },
                                            navArgument("name") {
                                                type = NavType.StringType
                                                defaultValue = ""
                                            },
                                        ),
                                    ) { entry ->
                                        val authorId = entry.arguments?.getString("authorId").orEmpty()
                                        val name = Uri.decode(entry.arguments?.getString("name").orEmpty())
                                        AudiobookAuthorDetailScreen(
                                            container = container,
                                            authorId = authorId,
                                            initialName = name,
                                            onBack = { navController.popBackStack() },
                                            onPlayBook = { book ->
                                                playAudiobook(book)
                                            },
                                            onBookSelected = { book ->
                                                navController.navigate(
                                                    SoundnavDestination.audiobookDetail(book.id, book.title),
                                                )
                                            },
                                            onSeriesSelected = { series ->
                                                navController.navigate(
                                                    SoundnavDestination.seriesDetail(series.id, series.name),
                                                )
                                            },
                                            onOverflow = { overflowTarget = it },
                                            currentTrackId = playbackState.currentTrackId,
                                            isPlaying = playbackState.isPlaying,
                                        )
                                    }
                                }
                                }

                                if (joinedMiniPlayer) {
                                    Box(
                                        modifier = Modifier.align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .height(bottomChrome + miniBarHeight)
                                            .background(bottomNavPalette.container),
                                    )
                                }
                                if (showMiniPlayer) {
                                    SoundnavMiniPlayer(
                                        uiState = playbackState,
                                        onOpenFullScreen = { showFullScreenPlayer = true },
                                        onPlayPause = playbackViewModel::playPause,
                                        onSkipPrevious = playbackViewModel::skipPrevious,
                                        onSkipNext = playbackViewModel::skipNext,
                                        skipBackSeconds = container.audiobooksPreferenceStore
                                            .getSkipIntervalSeconds(forward = false).seconds,
                                        skipForwardSeconds = container.audiobooksPreferenceStore
                                            .getSkipIntervalSeconds(forward = true).seconds,
                                        onSeekRelative = playbackViewModel::seekRelative,
                                        docked = miniPlayerDocked,
                                        onDockedChange = { dockedMiniPlayer = it },
                                        style = effectiveMiniPlayerStyle,
                                        compact = effectiveMiniPlayerCompact,
                                        barHeight = miniBarHeight,
                                        joinedContentColor = bottomNavPalette.content.takeIf { joinedMiniPlayer },
                                        hasFab = miniPlayerFabPresent,
                                        onGestureHintDismissed = {
                                            if (!miniPlayerGestureHintShown) {
                                                miniPlayerGestureHintShown = true
                                                container.appPreferenceStore.setMiniPlayerGestureHintShown(true)
                                            }
                                        },
                                        modifier = Modifier
                                            .align(
                                                if (miniPlayerDocked) {
                                                    Alignment.BottomStart
                                                } else {
                                                    Alignment.BottomCenter
                                                },
                                            )
                                            .then(
                                                if (miniPlayerDocked) {
                                                    Modifier.padding(
                                                        start = 16.dp,
                                                        bottom = bottomChrome + 16.dp,
                                                    )
                                                } else if (floatingMiniPlayer) {
                                                    Modifier
                                                        .padding(horizontal = 16.dp)
                                                        .padding(bottom = miniBottomPadding)
                                                } else if (pillMiniPlayer) {
                                                    if (miniPlayerFabPresent) {
                                                        Modifier
                                                            .fillMaxWidth()
                                                            .padding(start = 16.dp, end = 84.dp)
                                                            .padding(bottom = miniBottomPadding)
                                                    } else {
                                                        Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 16.dp)
                                                            .padding(bottom = miniBottomPadding)
                                                    }
                                                } else {
                                                    Modifier
                                                        .fillMaxWidth()
                                                        .padding(bottom = miniBottomPadding)
                                                },
                                            ),
                                    )
                                }

                                HintCalloutOverlay(
                                    visible = showMiniPlayer &&
                                        miniPlayerCanDock &&
                                        !miniPlayerDocked &&
                                        !miniPlayerGestureHintShown,
                                    text = stringResource(R.string.player_mini_gesture_hint),
                                    onDismiss = {
                                        if (!miniPlayerGestureHintShown) {
                                            miniPlayerGestureHintShown = true
                                            container.appPreferenceStore.setMiniPlayerGestureHintShown(true)
                                        }
                                    },
                                    pointerDirection = HintCalloutPointerDirection.Down,
                                    modifier = Modifier
                                        .align(
                                            if (pillMiniPlayer) {
                                                Alignment.BottomStart
                                            } else {
                                                Alignment.BottomCenter
                                            },
                                        )
                                        .padding(
                                            start = if (pillMiniPlayer) 16.dp else 0.dp,
                                            bottom = miniBottomPadding + miniBarHeight + 12.dp,
                                        )
                                        .zIndex(40f),
                                )

                                if ((canShowCreateFab && !showCreateSheet) || showScrollToTopFab) {
                                    val fabBottomPadding = if (
                                        showMiniPlayer && !miniPlayerDocked && pillMiniPlayer
                                    ) {
                                        bottomChrome + 16.dp
                                    } else {
                                        bottomChrome + miniOverlap + 16.dp
                                    }
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(
                                                end = 16.dp,
                                                bottom = fabBottomPadding,
                                            ),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        AnimatedVisibility(
                                            visible = showScrollToTopFab,
                                            enter = fadeIn() + scaleIn(),
                                            exit = fadeOut() + scaleOut(),
                                        ) {
                                            ScrollToTopFab(
                                                onClick = { onScrollToTop?.invoke() },
                                                modifier = Modifier.size(48.dp),
                                            )
                                        }
                                        if (canShowCreateFab && !showCreateSheet) {
                                            FloatingActionButton(
                                                onClick = { showCreateSheet = true },
                                                shape = CircleShape,
                                                containerColor = SoundnavPurple,
                                                contentColor = OnSoundnavPurple,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Add,
                                                    contentDescription = stringResource(
                                                        if (createOptionsContext == CreateOptionsContext.Music) {
                                                            R.string.fab_create_music
                                                        } else {
                                                            R.string.fab_create_audiobooks
                                                        },
                                                    ),
                                                )
                                            }
                                        }
                                    }
                                }

                                if (showRadioBuilder) {
                                    val radioTitle = stringResource(R.string.radio_builder_title)
                                    RadioBuilderDialog(
                                        repository = container.repository,
                                        exclusions = rememberMusicExclusions(container),
                                        onDismiss = { showRadioBuilder = false },
                                        onStart = { songs ->
                                            showRadioBuilder = false
                                            startPlayback(songs, 0, radioTitle)
                                        },
                                    )
                                }

                                if (showCreateSheet && createOptionsContext != null) {
                                    CreateOptionsSheet(
                                        title = stringResource(
                                            when (createOptionsContext) {
                                                CreateOptionsContext.Music -> R.string.create_music_title
                                                CreateOptionsContext.Audiobooks -> R.string.create_audiobooks_title
                                            },
                                        ),
                                        context = createOptionsContext,
                                        bottomBarVisible = showBottomBar,
                                        onDismiss = { showCreateSheet = false },
                                        onCreatePlaylist = {
                                            showCreateSheet = false
                                            libraryViewModel.createDefaultPlaylist(
                                                nameFormat = context.getString(
                                                    R.string.create_default_playlist_name,
                                                ),
                                                onSuccess = { playlistId, name ->
                                                    showDoneOverlay()
                                                    navController.navigate(
                                                        SoundnavDestination.playlistDetail(
                                                            playlistId,
                                                            name,
                                                        ),
                                                    )
                                                },
                                                onError = { message ->
                                                    scope.launch {
                                                        toastHostState.showMessage(message)
                                                    }
                                                },
                                            )
                                        },
                                        onImportPlaylist = {
                                            showCreateSheet = false
                                            showPlaylistImport = true
                                        },
                                        showCreateSeries = audiobooksState.backendConfigured,
                                        onCreateSeries = {
                                            showCreateSheet = false
                                            showCreateSeries = true
                                            createSeriesBooks = emptyList()
                                            createSeriesPreselectedBookIds = emptySet()
                                            createSeriesLoading = true
                                            scope.launch {
                                                try {
                                                    createSeriesBooks =
                                                        container.audiobookshelfRepository.getBooks()
                                                } catch (e: Exception) {
                                                    toastHostState.showMessage(
                                                        context.getString(
                                                            R.string.create_series_failed,
                                                        ),
                                                    )
                                                } finally {
                                                    createSeriesLoading = false
                                                }
                                            }
                                        },
                                        onImportSeries = {
                                            showCreateSheet = false
                                            launchImport(SoundnavExportType.Series)
                                        },
                                        showCreateCollection = audiobooksState.backendConfigured,
                                        onCreateCollection = {
                                            showCreateSheet = false
                                            showCreateCollection = true
                                            createCollectionBooks = emptyList()
                                            createCollectionPreselectedBookIds = emptySet()
                                            createCollectionLoading = true
                                            scope.launch {
                                                try {
                                                    createCollectionBooks =
                                                        container.audiobookshelfRepository.getBooks()
                                                } catch (e: Exception) {
                                                    toastHostState.showMessage(
                                                        context.getString(
                                                            R.string.create_collection_failed,
                                                        ),
                                                    )
                                                } finally {
                                                    createCollectionLoading = false
                                                }
                                            }
                                        },
                                        onBuildRadio = {
                                            showCreateSheet = false
                                            showRadioBuilder = true
                                        },
                                        onShufflePlay = {
                                            scope.launch {
                                                try {
                                                    val songs = libraryViewModel.loadShuffleSongs().shuffled()
                                                    if (songs.isEmpty()) {
                                                        toastHostState.showMessage(
                                                            context.getString(R.string.create_shuffle_empty),
                                                        )
                                                    } else {
                                                        startPlayback(
                                                            songs,
                                                            0,
                                                            context.getString(
                                                                R.string.create_option_shuffle_play,
                                                            ),
                                                        )
                                                        showCreateSheet = false
                                                    }
                                                } catch (e: Exception) {
                                                    toastHostState.showMessage(
                                                        context.getString(
                                                            R.string.create_shuffle_empty,
                                                        ),
                                                    )
                                                }
                                            }
                                        },
                                    )
                                }

                                overflowSheet?.let { it() }
                                songInfoSheet?.let { it() }
                                playlistPickerSheet?.let { it() }
                                DoneOverlay(
                                    visible = isDoneOverlayVisible,
                                    modifier = Modifier.align(Alignment.Center),
                                )

                                if (showBottomBar) {
                                    SoundnavBottomBar(
                                        selectedTabRoute = selectedBottomTab,
                                        includeMusic = musicTabVisible,
                                        includeAudiobooks = audiobooksTabVisible,
                                        includeStats = statsTabVisible,
                                        iconPreferences = effectiveBottomNavIcons,
                                        tabOrder = effectiveBottomNavTabOrder,
                                        colors = bottomNavPalette,
                                        drawBackground = !joinedMiniPlayer,
                                        showLabels = effectiveBottomNavLabelMode.showLabels,
                                        barHeight = bottomBarHeight,
                                        selectionStyle = effectiveBottomNavSelectionStyle,
                                        onDestinationClick = openTab,
                                        modifier = Modifier.align(Alignment.BottomCenter),
                                    )
                                }
                            }
                        }
                    }
                    }
                }
            }
            val navigationBarsPadding =
                WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val toastBottomChrome = if (showBottomBar) {
                bottomBarHeight + navigationBarsPadding
            } else {
                navigationBarsPadding
            }
            val toastMiniOverlap = if (playbackState.hasActiveTrack && !miniPlayerDocked) {
                when (effectiveMiniPlayerStyle) {
                    MiniPlayerStyle.FLOATING, MiniPlayerStyle.PILL ->
                        miniBarHeight + MiniPlayerFloatingMargin
                    MiniPlayerStyle.ATTACHED, MiniPlayerStyle.JOINED -> miniBarHeight
                }
            } else {
                0.dp
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                SoundnavToastHost(
                    hostState = toastHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .zIndex(24f)
                        .padding(bottom = toastBottomChrome + toastMiniOverlap + 12.dp),
                )
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                AnimatedVisibility(
                    visible = showFullScreenPlayer,
                    enter = slideInVertically(
                        animationSpec = motionTween(durationMillis = 320),
                        initialOffsetY = { it },
                    ) + fadeIn(animationSpec = motionTween(durationMillis = 180)),
                    exit = slideOutVertically(
                        animationSpec = motionTween(durationMillis = 260),
                        targetOffsetY = { it },
                    ) + fadeOut(animationSpec = motionTween(durationMillis = 160)),
                ) {
                    fullScreenPlayer()
                }
            }
            Column(
                modifier = Modifier.align(Alignment.BottomCenter).zIndex(30f)
                    .padding(horizontal = 12.dp)
                    .padding(bottom = if (showFullScreenPlayer) navigationBarsPadding + 12.dp
                        else toastBottomChrome + toastMiniOverlap + 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PlaybackStatusBanner(
                    state = playbackState,
                    onRetry = {
                        if (playbackState.requestError != null ||
                            playbackState.playerError == se.soundnav.app.ui.player.PlaybackFailure.Authorization ||
                            !playbackViewModel.retryPlayer()) {
                            retryPlaybackRequest?.invoke() ?: playbackViewModel.reconnectToSession()
                        }
                    },
                    onDismiss = playbackViewModel::dismissError,
                    modifier = Modifier.fillMaxWidth(),
                )
                progressConflict?.let { conflict ->
                    ProgressConflictNotice(conflict, showProgressConflict,
                        onReview = { showProgressConflict = true }, onDismiss = { showProgressConflict = false },
                        onChoose = { useLocal ->
                            val active = undoBookId == conflict.bookId
                            val start = if (!useLocal && active) AbsBook(id = conflict.bookId, title = conflict.bookTitle,
                                currentTimeSeconds = conflict.conflict?.currentTimeSeconds).resumeStartPosition(playerAbsTracks) else null
                            val queueIndex = start?.let { bookTrackQueueIndex(playbackState.queue, playerAbsTracks, it.trackIndex) }
                            if (!useLocal && active && (playerAbsTracks.isEmpty() || queueIndex == null)) {
                                playbackViewModel.requestFailed()
                            } else if (container.audiobookProgressStore.resolveConflict(conflict, useLocal)) {
                                if (start != null && queueIndex != null) playbackViewModel.seekKeepingState(queueIndex, start.positionMs, conflict.bookId)
                                se.soundnav.app.data.sync.AudiobookProgressSyncWorker.schedule(context)
                                homeRefreshToken++
                            }
                        })
                }
                handoffOffer?.let { offer ->
                    se.soundnav.app.ui.player.HandoffBanner(
                        offer = offer,
                        onContinue = { continueHandoff(offer) },
                        onDismiss = {
                            container.deviceHandoff.dismiss(offer)
                            handoffOffer = null
                        },
                    )
                }
                seekUndoNotice?.takeIf { playbackViewModel.canUndoSeek(it) }?.let { point ->
                    SeekUndoBanner(onUndo = { undoTimelineSeek(point) }, onDismiss = { seekUndoNotice = null })
                }
            }
            val drawerOpen = drawerState.currentValue == DrawerValue.Open ||
                drawerState.targetValue == DrawerValue.Open
            BackHandler(enabled = drawerOpen && !showFullScreenPlayer) {
                if (settingsDrawerBackInterceptor?.invoke() == true) return@BackHandler
                val openCategory = drawerSettingsCategory
                if (openCategory != null) {
                    drawerSettingsCategory = openCategory.parent
                } else if (settingsSearchQuery.isNotEmpty()) {
                    settingsSearchQuery = ""
                } else {
                    scope.launch { drawerState.close() }
                }
            }
            }
        }
}

/** Minimum time between "continue from another device" checks when returning to the app. */
private const val HANDOFF_RECHECK_MS = 15_000L

private fun settingsPageTransition(opening: Boolean) = if (opening) {
    (slideInHorizontally { it } + fadeIn()) togetherWith
        (slideOutHorizontally { -it / 4 } + fadeOut())
} else {
    (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith
        (slideOutHorizontally { it } + fadeOut())
}

/** From this width (Material's "medium" class) the tabs move to the side. */
private const val SIDE_NAVIGATION_MIN_WIDTH_DP = 600

/** The bottom menu's tabs as a column, for landscape phones and tablets. */
@Composable
private fun SoundnavSideBar(
    selectedTabRoute: String?,
    includeMusic: Boolean,
    includeAudiobooks: Boolean,
    includeStats: Boolean,
    iconPreferences: BottomNavIconPreferences,
    tabOrder: List<BottomNavTabId>,
    colors: BottomNavColors,
    showLabels: Boolean,
    tabHeight: Dp,
    selectionStyle: BottomNavSelectionStyle,
    onDestinationClick: (SoundnavDestination) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .background(colors.container)
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Left + WindowInsetsSides.Vertical),
            )
            .width(96.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        soundnavBottomTabs(
            includeMusic = includeMusic,
            includeAudiobooks = includeAudiobooks,
            includeStats = includeStats,
            order = tabOrder,
        ).forEach { destination ->
            val selected = destination.route == selectedTabRoute
            val icons = iconPreferences.iconPairFor(destination)
            BottomBarTab(
                icon = if (selected) icons.filled else icons.outlined,
                label = stringResource(destination.labelRes),
                tint = if (selected) colors.selected else colors.unselected,
                selected = selected,
                selectionStyle = selectionStyle,
                showLabel = showLabels,
                onClick = { onDestinationClick(destination) },
                modifier = Modifier.fillMaxWidth().height(tabHeight),
            )
        }
    }
}

@Composable
private fun SoundnavBottomBar(
    selectedTabRoute: String?,
    includeMusic: Boolean = true,
    includeAudiobooks: Boolean,
    includeStats: Boolean = true,
    iconPreferences: BottomNavIconPreferences,
    tabOrder: List<se.soundnav.app.data.local.BottomNavTabId>,
    colors: BottomNavColors,
    drawBackground: Boolean,
    showLabels: Boolean = true,
    barHeight: Dp,
    selectionStyle: BottomNavSelectionStyle,
    onDestinationClick: (SoundnavDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (drawBackground) Modifier.background(colors.container) else Modifier)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            soundnavBottomTabs(
                includeMusic = includeMusic,
                includeAudiobooks = includeAudiobooks,
                includeStats = includeStats,
                order = tabOrder,
            ).forEach { destination ->
                val selected = destination.route == selectedTabRoute
                val tint = if (selected) colors.selected else colors.unselected
                val icons = iconPreferences.iconPairFor(destination)
                BottomBarTab(
                    icon = if (selected) icons.filled else icons.outlined,
                    label = stringResource(destination.labelRes),
                    tint = tint,
                    selected = selected,
                    selectionStyle = selectionStyle,
                    showLabel = showLabels,
                    onClick = { onDestinationClick(destination) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun BottomBarTab(
    icon: ImageVector,
    label: String,
    tint: Color,
    selected: Boolean,
    selectionStyle: BottomNavSelectionStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val scope = rememberCoroutineScope()
    val iconScale = remember { Animatable(1f) }
    val iconOffsetY = remember { Animatable(0f) }
    val allowsBounce = motionAllowsBounce()
    val bounceSpring = motionSpring(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessHigh,
    )
    val settleSpring = motionSpring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium,
    )
    BottomNavTabContent(
        icon = icon,
        label = label,
        tint = tint,
        selected = selected,
        selectionStyle = selectionStyle,
        showLabel = showLabel,
        modifier = modifier.clickable(
            interactionSource = interaction,
            indication = null,
            onClick = {
                scope.launch {
                    if (allowsBounce) {
                        iconScale.snapTo(0.86f)
                        iconOffsetY.snapTo(3f)
                        iconScale.animateTo(targetValue = 1.06f, animationSpec = bounceSpring)
                        iconOffsetY.animateTo(targetValue = -2f, animationSpec = bounceSpring)
                        iconScale.animateTo(targetValue = 1f, animationSpec = settleSpring)
                        iconOffsetY.animateTo(targetValue = 0f, animationSpec = settleSpring)
                    }
                }
                onClick()
            },
        ),
        iconModifier = Modifier.graphicsLayer {
            scaleX = iconScale.value
            scaleY = iconScale.value
            translationY = iconOffsetY.value
        },
    )
}

private fun formatBookmarkTitle(seconds: Double): String {
    val total = seconds.toInt().coerceAtLeast(0)
    val hours = total / 3600
    val minutes = (total % 3600) / 60
    val secs = total % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, secs)
    } else {
        "%d:%02d".format(minutes, secs)
    }
}

private fun bookTrackQueueIndex(
    queue: List<se.soundnav.app.ui.player.QueueTrack>,
    tracks: List<Song>,
    trackIndex: Int,
): Int? {
    val trackId = tracks.getOrNull(trackIndex)?.id ?: return null
    return queue.indexOfFirst { it.id == trackId }.takeIf { it >= 0 }
}

private fun downloadErrorMessageRes(error: Exception, fallbackRes: Int): Int = when (error) {
    is DownloadBlockedException -> R.string.settings_wifi_only_downloads_blocked
    is DownloadQuotaExceededException -> R.string.settings_download_storage_limit_reached
    else -> fallbackRes
}

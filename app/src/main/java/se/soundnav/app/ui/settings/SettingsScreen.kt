package se.soundnav.app.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import se.soundnav.app.ui.theme.DarkGray
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Cached
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import se.soundnav.app.AppContainer
import androidx.compose.ui.graphics.luminance
import se.soundnav.app.R
import se.soundnav.app.ui.theme.isBottomNavBlurSupported
import se.soundnav.app.ui.theme.palette
import se.soundnav.app.data.audiobookshelf.AbsLibrary
import se.soundnav.app.data.local.BottomNavOpacityLevel
import se.soundnav.app.data.local.BottomNavSelectionStyle
import se.soundnav.app.data.local.ArtworkTreatment
import se.soundnav.app.data.local.BottomNavLabelMode
import se.soundnav.app.data.offline.DownloadQueueWorker
import se.soundnav.app.data.local.CoverCornerStyle
import se.soundnav.app.data.local.FullPlayerLookPreset
import se.soundnav.app.data.local.HapticFeedbackLevel
import se.soundnav.app.data.local.LibraryDensityLevel
import se.soundnav.app.data.local.LyricsSource
import se.soundnav.app.data.local.MiniPlayerPlayButtonStyle
import se.soundnav.app.data.local.MiniPlayerStyle
import se.soundnav.app.data.local.MotionIntensityLevel
import se.soundnav.app.data.local.NowPlayingIndicatorStyle
import se.soundnav.app.data.local.PlayerColorMode
import se.soundnav.app.data.local.AccentSource
import se.soundnav.app.data.local.RandomNavigation
import se.soundnav.app.data.local.randomHomeSections
import se.soundnav.app.data.local.ScreenOrientationLock
import se.soundnav.app.data.local.AppLanguage
import se.soundnav.app.data.local.AudiobookSkipIntervalSeconds
import se.soundnav.app.data.local.BottomNavIconPreferences
import se.soundnav.app.data.local.BottomNavTabId
import se.soundnav.app.data.local.ServerCredentials
import se.soundnav.app.data.network.model.Genre
import se.soundnav.app.data.network.CastServerUrlPreference
import se.soundnav.app.data.network.resolvePrimaryServerUrl
import se.soundnav.app.data.local.SleepTimerMode
import se.soundnav.app.data.local.SoundnavAccentColor
import se.soundnav.app.data.local.SoundnavOnAccentColor
import se.soundnav.app.data.local.SoundnavThemeMode
import se.soundnav.app.data.local.HomeContentFilter
import se.soundnav.app.data.local.StartupTab
import se.soundnav.app.data.local.SongTapAction
import se.soundnav.app.data.local.StatsChartTheme
import se.soundnav.app.data.metadata.SeriesLookupSource
import se.soundnav.app.ui.common.LocalSoundnavToastHostState
import se.soundnav.app.ui.player.SleepTimerDialog
import se.soundnav.app.ui.theme.LocalAppearanceOptions
import se.soundnav.app.ui.theme.PitchBlack
import se.soundnav.app.ui.theme.SoundnavSpacing
import se.soundnav.app.ui.audiobooks.AudiobooksFilter
import se.soundnav.app.ui.library.LibraryFilter
import se.soundnav.app.ui.theme.SoundnavPurple
import se.soundnav.app.ui.theme.SoundnavPurpleLight
import kotlin.math.roundToInt

enum class SettingsCategory {
    Servers,
    Music,
    Audiobooks,
    SleepTimer,
    Downloaded,
    DownloadManager,
    Appearance,
    Players,
    Layout,
    LayoutCommon,
    HomeLayout,
    BottomNavLayout,
    LibraryLayout,
    MusicLayout,
    AudiobookLayout,
    MenuLayout,
    App,
    Notifications,
    Stats,
    Data,
    Changelog,
}

/** Title shown in the top bar of a settings page and in search results. */
val SettingsCategory.titleRes: Int
    get() = when (this) {
        SettingsCategory.Servers -> R.string.settings_title_servers
        SettingsCategory.Music -> R.string.settings_title_music
        SettingsCategory.Audiobooks -> R.string.settings_title_audiobooks
        SettingsCategory.SleepTimer -> R.string.settings_section_sleep
        SettingsCategory.Downloaded -> R.string.settings_section_downloads
        SettingsCategory.DownloadManager -> R.string.settings_title_downloaded
        SettingsCategory.Appearance -> R.string.settings_title_theme_colors
        SettingsCategory.Players -> R.string.settings_section_players
        SettingsCategory.Layout -> R.string.settings_title_layout
        SettingsCategory.LayoutCommon -> R.string.settings_layout_common
        SettingsCategory.HomeLayout -> R.string.settings_home_layout
        SettingsCategory.BottomNavLayout -> R.string.settings_layout_bottom_nav
        SettingsCategory.LibraryLayout -> R.string.settings_layout_library
        SettingsCategory.MusicLayout -> R.string.settings_layout_music
        SettingsCategory.AudiobookLayout -> R.string.settings_layout_audiobooks
        SettingsCategory.MenuLayout -> R.string.settings_layout_menus
        SettingsCategory.App -> R.string.settings_title_app
        SettingsCategory.Notifications -> R.string.settings_title_notifications
        SettingsCategory.Stats -> R.string.settings_title_stats
        SettingsCategory.Data -> R.string.settings_title_data_backup
        SettingsCategory.Changelog -> R.string.settings_title_changelog
    }

/** Page that back navigation returns to; null means the settings hub. */
val SettingsCategory.parent: SettingsCategory?
    get() = when (this) {
        SettingsCategory.DownloadManager -> SettingsCategory.Downloaded
        SettingsCategory.LayoutCommon,
        SettingsCategory.HomeLayout,
        SettingsCategory.BottomNavLayout,
        SettingsCategory.LibraryLayout,
        SettingsCategory.MusicLayout,
        SettingsCategory.AudiobookLayout,
        SettingsCategory.MenuLayout,
        -> SettingsCategory.Layout
        else -> null
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    container: AppContainer,
    category: SettingsCategory,
    onBack: () -> Unit,
    scheduledProfileName: String? = null,
    onOpenCategory: (SettingsCategory) -> Unit = {},
    onOpenNotificationInbox: () -> Unit = {},
    onServerChanged: () -> Unit = {},
    onMusicChanged: () -> Unit = {},
    onAudiobooksChanged: () -> Unit = {},
    onStatsChanged: () -> Unit = {},
    onSleepTimerChanged: () -> Unit = {},
    onSleepAtChapterEnd: (() -> Unit)? = null,
    onAudioEffectsChanged: () -> Unit = {},
    onHomeLayoutChanged: () -> Unit = {},
    onAppearanceRandomized: () -> Unit = {},
    onImportPlaylist: () -> Unit = {},
    onImportSeries: () -> Unit = {},
    onLibraryCacheCleared: () -> Unit = {},
    onAudiobooksLibraryChanged: () -> Unit = {},
    onMusicDefaultViewChanged: () -> Unit = {},
    onMusicLibraryPresentationChanged: () -> Unit = {},
    onAudiobookLibraryPresentationChanged: () -> Unit = {},
    onAudiobooksDefaultViewChanged: () -> Unit = {},
    onAudiobooksLibraryPillsVisibilityChanged: () -> Unit = {},
    onAccentColorChanged: (SoundnavAccentColor) -> Unit = {},
    onOnAccentColorChanged: (SoundnavOnAccentColor) -> Unit = {},
    onThemeModeChanged: (SoundnavThemeMode) -> Unit = {},
    onMiniPlayerStyleChanged: (MiniPlayerStyle) -> Unit = {},
    onMiniPlayerCompactChanged: (Boolean) -> Unit = {},
    onMiniPlayerPlayButtonStyleChanged: (MiniPlayerPlayButtonStyle) -> Unit = {},
    onMiniPlayerColorModeChanged: (PlayerColorMode) -> Unit = {},
    onMiniPlayerSolidColorChanged: (SoundnavAccentColor) -> Unit = {},
    onFullPlayerColorModeChanged: (PlayerColorMode) -> Unit = {},
    onFullPlayerSolidColorChanged: (SoundnavAccentColor) -> Unit = {},
    onBottomNavIconsChanged: (BottomNavIconPreferences) -> Unit = {},
    onBottomNavTabOrderChanged: (List<BottomNavTabId>) -> Unit = {},
    onCompactGenreGridChanged: (Boolean) -> Unit = {},
    onGenreCoversChanged: (Boolean) -> Unit = {},
    onSearchFieldStyleChanged: (se.soundnav.app.data.local.SearchFieldStyle) -> Unit = {},
    onFilterPillStyleChanged: (se.soundnav.app.data.local.FilterPillStyle) -> Unit = {},
    onBottomNavOpacityChanged: (BottomNavOpacityLevel) -> Unit = {},
    onBottomNavSelectionStyleChanged: (BottomNavSelectionStyle) -> Unit = {},
    onArtworkTreatmentChanged: (ArtworkTreatment) -> Unit = {},
    onNowPlayingIndicatorStyleChanged: (NowPlayingIndicatorStyle) -> Unit = {},
    onLibraryDensityChanged: (LibraryDensityLevel) -> Unit = {},
    onMotionIntensityChanged: (MotionIntensityLevel) -> Unit = {},
    onMatchAccentToCoverChanged: (Boolean) -> Unit = {},
    onFullPlayerLookChanged: (FullPlayerLookPreset) -> Unit = {},
    onCoverCornerStyleChanged: (CoverCornerStyle) -> Unit = {},
    onBottomNavLabelModeChanged: (BottomNavLabelMode) -> Unit = {},
    onStatsChartThemeChanged: (StatsChartTheme) -> Unit = {},
    onHapticLevelChanged: (HapticFeedbackLevel) -> Unit = {},
    onOrientationLockChanged: () -> Unit = {},
    onRegisterDrawerBackIntercept: ((() -> Boolean)?) -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
) {
    val context = LocalContext.current
    val toastHostState = LocalSoundnavToastHostState.current
    val toastScope = rememberCoroutineScope()
    val localeStore = container.localePreferenceStore
    val appPrefs = container.appPreferenceStore
    val appearance by appPrefs.appearanceOptions.collectAsState()
    val activeAppearance = LocalAppearanceOptions.current
    val credentialsStore = container.credentialsStore
    val absCredentialsStore = container.audiobookshelfCredentialsStore
    val audiobooksPrefs = container.audiobooksPreferenceStore
    val musicPrefs = container.musicPreferenceStore
    val statsPrefs = container.statsPreferenceStore
    val sleepTimerPrefs = container.sleepTimerPreferenceStore
    val downloadPrefs = container.downloadPreferenceStore
    val absRepository = container.audiobookshelfRepository
    val repository = container.repository
    val scope = rememberCoroutineScope()

    var selected by remember { mutableStateOf(localeStore.getLanguage()) }
    var accentColor by remember { mutableStateOf(appPrefs.getAccentColor()) }
    var onAccentColor by remember { mutableStateOf(appPrefs.getOnAccentColor()) }
    var themeMode by remember { mutableStateOf(appPrefs.getThemeMode()) }
    var miniPlayerStyle by remember { mutableStateOf(appPrefs.getMiniPlayerStyle()) }
    var miniPlayerCompact by remember { mutableStateOf(appPrefs.isMiniPlayerCompact()) }
    var miniPlayerPlayButtonStyle by remember {
        mutableStateOf(appPrefs.getMiniPlayerPlayButtonStyle())
    }
    var miniPlayerColorMode by remember { mutableStateOf(appPrefs.getMiniPlayerColorMode()) }
    var miniPlayerSolidColor by remember { mutableStateOf(appPrefs.getMiniPlayerSolidColor()) }
    var fullPlayerColorMode by remember { mutableStateOf(appPrefs.getFullPlayerColorMode()) }
    var fullPlayerSolidColor by remember { mutableStateOf(appPrefs.getFullPlayerSolidColor()) }
    var bottomNavIcons by remember { mutableStateOf(appPrefs.getBottomNavIconPreferences()) }
    var bottomNavTabOrder by remember { mutableStateOf(appPrefs.getBottomNavTabOrder()) }
    var compactGenreGridEnabled by remember { mutableStateOf(appPrefs.isCompactGenreGridEnabled()) }
    var genreCoversEnabled by remember { mutableStateOf(appPrefs.isGenreCoversEnabled()) }
    var searchFieldStyle by remember { mutableStateOf(appPrefs.getSearchFieldStyle()) }
    var filterPillStyle by remember { mutableStateOf(appPrefs.getFilterPillStyle()) }
    var bottomNavOpacityLevel by remember {
        mutableStateOf(appPrefs.getBottomNavOpacityLevel())
    }
    var bottomNavSelectionStyle by remember {
        mutableStateOf(appPrefs.getBottomNavSelectionStyle())
    }
    var artworkTreatment by remember {
        mutableStateOf(appPrefs.getArtworkTreatment())
    }
    var nowPlayingIndicatorStyle by remember {
        mutableStateOf(appPrefs.getNowPlayingIndicatorStyle())
    }
    var libraryDensityLevel by remember {
        mutableStateOf(appPrefs.getLibraryDensityLevel())
    }
    var motionIntensityLevel by remember {
        mutableStateOf(appPrefs.getMotionIntensityLevel())
    }
    var matchAccentToCover by remember {
        mutableStateOf(appPrefs.isMatchAccentToCoverEnabled())
    }
    var fullPlayerLook by remember {
        mutableStateOf(appPrefs.getFullPlayerLookPreset())
    }
    var coverCornerStyle by remember {
        mutableStateOf(appPrefs.getCoverCornerStyle())
    }
    var bottomNavLabelMode by remember {
        mutableStateOf(appPrefs.getBottomNavLabelMode())
    }
    var statsChartTheme by remember {
        mutableStateOf(appPrefs.getStatsChartTheme())
    }
    var credentials by remember { mutableStateOf(credentialsStore.getCredentials()) }
    var absCredentials by remember { mutableStateOf(absCredentialsStore.getCredentials()) }
    var audiobooksTabEnabled by remember { mutableStateOf(audiobooksPrefs.isTabEnabled()) }
    var musicTabEnabled by remember { mutableStateOf(musicPrefs.isTabEnabled()) }
    var statsTabEnabled by remember { mutableStateOf(statsPrefs.isTabEnabled()) }
    var statsAudiobookEnabled by remember { mutableStateOf(statsPrefs.isAudiobookStatsEnabled()) }
    var statsMusicEnabled by remember { mutableStateOf(statsPrefs.isMusicStatsEnabled()) }
    var statsSoundnavEnabled by remember { mutableStateOf(statsPrefs.isSoundnavStatsEnabled()) }
    var statsRecentSessionsEnabled by remember { mutableStateOf(statsPrefs.isRecentSessionsEnabled()) }
    var maxBitRateKbps by remember { mutableStateOf(musicPrefs.getMaxBitRateKbps()) }
    var onlineCoverFallbackEnabled by remember { mutableStateOf(musicPrefs.isOnlineCoverFallbackEnabled()) }
    var lyricsEnabled by remember { mutableStateOf(musicPrefs.isLyricsEnabled()) }
    var lyricsSource by remember { mutableStateOf(musicPrefs.getLyricsSource()) }
    var showMusicExclusions by remember { mutableStateOf(false) }
    var autoplayEnabled by remember { mutableStateOf(musicPrefs.isAutoplayEnabled()) }
    var queueSyncEnabled by remember { mutableStateOf(musicPrefs.isQueueSyncEnabled()) }
    var crossfadeSeconds by remember { mutableStateOf(musicPrefs.getCrossfadeDurationSeconds()) }
    var followedArtistNotificationsEnabled by remember {
        mutableStateOf(musicPrefs.isFollowedArtistNotificationsEnabled())
    }
    var followedAuthorNotificationsEnabled by remember {
        mutableStateOf(audiobooksPrefs.isFollowedAuthorNotificationsEnabled())
    }
    val savedNotifications by container.savedNotificationsStore.items.collectAsStateWithLifecycle()
    var defaultPlaybackSpeed by remember { mutableStateOf(audiobooksPrefs.getDefaultPlaybackSpeed()) }
    var audiobookSkipBack by remember { mutableStateOf(audiobooksPrefs.getSkipIntervalSeconds(forward = false)) }
    var audiobookSkipForward by remember { mutableStateOf(audiobooksPrefs.getSkipIntervalSeconds(forward = true)) }
    var defaultMusicFilter by remember { mutableStateOf(musicPrefs.getDefaultLibraryFilter()) }
    var defaultAudiobooksFilter by remember { mutableStateOf(audiobooksPrefs.getDefaultAudiobooksFilter()) }
    var defaultAudiobooksNotCompleted by remember {
        mutableStateOf(audiobooksPrefs.isDefaultShowOnlyNotCompleted())
    }
    var hideLibraryPills by remember {
        mutableStateOf(audiobooksPrefs.hideLibraryPills())
    }
    var askOnProgressConflict by remember {
        mutableStateOf(audiobooksPrefs.isAskOnProgressConflictEnabled())
    }
    var continueFromOtherDevice by remember {
        mutableStateOf(audiobooksPrefs.isContinueFromOtherDeviceEnabled())
    }
    var showMissingSeriesBooks by remember {
        mutableStateOf(audiobooksPrefs.showMissingSeriesBooks())
    }
    var missingSeriesSourceHardcover by remember {
        mutableStateOf(audiobooksPrefs.isMissingSeriesSourceEnabled(SeriesLookupSource.Hardcover))
    }
    var missingSeriesSourceGoodreads by remember {
        mutableStateOf(audiobooksPrefs.isMissingSeriesSourceEnabled(SeriesLookupSource.Goodreads))
    }
    var missingSeriesSourceOpenLibrary by remember {
        mutableStateOf(audiobooksPrefs.isMissingSeriesSourceEnabled(SeriesLookupSource.OpenLibrary))
    }
    var missingSeriesSourceGoogleBooks by remember {
        mutableStateOf(audiobooksPrefs.isMissingSeriesSourceEnabled(SeriesLookupSource.GoogleBooks))
    }
    var sleepRewindMinutes by remember { mutableStateOf(sleepTimerPrefs.getAudiobookSleepRewindMinutes()) }
    var downloadStorageLimitBytes by remember { mutableStateOf(downloadPrefs.getStorageLimitBytes()) }
    var concurrentDownloads by remember { mutableStateOf(downloadPrefs.getConcurrentDownloads()) }
    var autoDownloadNextAudiobook by remember {
        mutableStateOf(downloadPrefs.isAutoDownloadNextAudiobookEnabled())
    }
    var wifiOnlyDownloads by remember { mutableStateOf(downloadPrefs.isWifiOnly()) }
    var requireChargingDownloads by remember { mutableStateOf(downloadPrefs.isRequireCharging()) }
    var absLibraries by remember { mutableStateOf<List<AbsLibrary>>(emptyList()) }
    var selectedLibraryId by remember { mutableStateOf(absRepository.currentLibraryId()) }
    var isLoadingLibraries by remember { mutableStateOf(false) }
    var dataActionMessage by remember { mutableStateOf<String?>(null) }
    var showServerEditor by remember { mutableStateOf(false) }
    var showAbsEditor by remember { mutableStateOf(false) }
    var showRemoveConfirm by remember { mutableStateOf(false) }
    var showAbsRemoveConfirm by remember { mutableStateOf(false) }
    var showAppearanceResetConfirm by remember { mutableStateOf(false) }
    var pendingDataClear by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var isAbsSaving by remember { mutableStateOf(false) }
    var serverError by remember { mutableStateOf<String?>(null) }
    var absError by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var absStatusMessage by remember { mutableStateOf<String?>(null) }
    var sleepTimerMinutes by remember { mutableStateOf(sleepTimerPrefs.activeDurationMinutes()) }
    val chapterSleepTarget by sleepTimerPrefs.chapterTarget.collectAsState()
    var sleepTimerMode by remember { mutableStateOf(sleepTimerPrefs.getMode()) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var orientationLock by remember { mutableStateOf(appPrefs.getScreenOrientationLock()) }
    var hapticLevel by remember { mutableStateOf(appPrefs.getHapticFeedbackLevel()) }
    var autoUpdateCheckEnabled by remember {
        mutableStateOf(container.updatePreferenceStore.isAutoCheckEnabled())
    }
    var sleepFadeOutEnabled by remember { mutableStateOf(sleepTimerPrefs.isSleepFadeOutEnabled()) }
    var autoSleepTimerEnabled by remember { mutableStateOf(sleepTimerPrefs.isAutoSleepTimerEnabled()) }
    var autoSleepStartMinutes by remember { mutableStateOf(sleepTimerPrefs.getAutoSleepTimerStartMinutes()) }
    var autoSleepEndMinutes by remember { mutableStateOf(sleepTimerPrefs.getAutoSleepTimerEndMinutes()) }
    var autoSleepDurationMinutes by remember { mutableStateOf(sleepTimerPrefs.getAutoSleepTimerDurationMinutes()) }
    var sleepRewindEnabled by remember { mutableStateOf(sleepTimerPrefs.isAudiobookSleepRewindEnabled()) }
    var castServerUrlPreference by remember {
        mutableStateOf(appPrefs.getCastServerUrlPreference())
    }
    var showHiddenGenresEditor by remember { mutableStateOf(false) }
    var availableGenres by remember { mutableStateOf<List<Genre>>(emptyList()) }
    var isLoadingGenres by remember { mutableStateOf(false) }
    var hiddenGenres by remember { mutableStateOf(musicPrefs.getHiddenGenres()) }

    fun readAppearancePreferences() {
        themeMode = appPrefs.getThemeMode()
        accentColor = appPrefs.getAccentColor()
        onAccentColor = appPrefs.getOnAccentColor()
        miniPlayerStyle = appPrefs.getMiniPlayerStyle()
        miniPlayerCompact = appPrefs.isMiniPlayerCompact()
        miniPlayerPlayButtonStyle = appPrefs.getMiniPlayerPlayButtonStyle()
        miniPlayerColorMode = appPrefs.getMiniPlayerColorMode()
        miniPlayerSolidColor = appPrefs.getMiniPlayerSolidColor()
        fullPlayerColorMode = appPrefs.getFullPlayerColorMode()
        fullPlayerSolidColor = appPrefs.getFullPlayerSolidColor()
        bottomNavIcons = appPrefs.getBottomNavIconPreferences()
        bottomNavTabOrder = appPrefs.getBottomNavTabOrder()
        compactGenreGridEnabled = appPrefs.isCompactGenreGridEnabled()
        genreCoversEnabled = appPrefs.isGenreCoversEnabled()
        searchFieldStyle = appPrefs.getSearchFieldStyle()
        filterPillStyle = appPrefs.getFilterPillStyle()
        bottomNavOpacityLevel = appPrefs.getBottomNavOpacityLevel()
        bottomNavSelectionStyle = appPrefs.getBottomNavSelectionStyle()
        artworkTreatment = appPrefs.getArtworkTreatment()
        nowPlayingIndicatorStyle = appPrefs.getNowPlayingIndicatorStyle()
        libraryDensityLevel = appPrefs.getLibraryDensityLevel()
        motionIntensityLevel = appPrefs.getMotionIntensityLevel()
        matchAccentToCover = appPrefs.isMatchAccentToCoverEnabled()
        fullPlayerLook = appPrefs.getFullPlayerLookPreset()
        coverCornerStyle = appPrefs.getCoverCornerStyle()
        bottomNavLabelMode = appPrefs.getBottomNavLabelMode()
        statsChartTheme = appPrefs.getStatsChartTheme()
    }

    fun applyAppearancePreferences() {
        readAppearancePreferences()
        onThemeModeChanged(themeMode)
        onAccentColorChanged(accentColor)
        onOnAccentColorChanged(onAccentColor)
        onMiniPlayerStyleChanged(miniPlayerStyle)
        onMiniPlayerCompactChanged(miniPlayerCompact)
        onMiniPlayerPlayButtonStyleChanged(miniPlayerPlayButtonStyle)
        onMiniPlayerColorModeChanged(miniPlayerColorMode)
        onMiniPlayerSolidColorChanged(miniPlayerSolidColor)
        onFullPlayerColorModeChanged(fullPlayerColorMode)
        onFullPlayerSolidColorChanged(fullPlayerSolidColor)
        onBottomNavIconsChanged(bottomNavIcons)
        onBottomNavTabOrderChanged(bottomNavTabOrder)
        onCompactGenreGridChanged(compactGenreGridEnabled)
        onGenreCoversChanged(genreCoversEnabled)
        onSearchFieldStyleChanged(searchFieldStyle)
        onFilterPillStyleChanged(filterPillStyle)
        onBottomNavOpacityChanged(bottomNavOpacityLevel)
        onBottomNavSelectionStyleChanged(bottomNavSelectionStyle)
        onArtworkTreatmentChanged(artworkTreatment)
        onNowPlayingIndicatorStyleChanged(nowPlayingIndicatorStyle)
        onLibraryDensityChanged(libraryDensityLevel)
        onMotionIntensityChanged(motionIntensityLevel)
        onMatchAccentToCoverChanged(matchAccentToCover)
        onFullPlayerLookChanged(fullPlayerLook)
        onCoverCornerStyleChanged(coverCornerStyle)
        onBottomNavLabelModeChanged(bottomNavLabelMode)
        onStatsChartThemeChanged(statsChartTheme)
    }

    fun randomizeAppearance() {
        val random = kotlin.random.Random.Default
        val navigation = RandomNavigation.create(
            hasBothLibraries = credentialsStore.hasCredentials() && absCredentialsStore.hasCredentials(),
            musicTabVisible = container.isMusicTabVisible(),
            audiobooksTabVisible = container.isAudiobooksTabVisible(),
            random = random,
        )
        appPrefs.randomizeAppearance(
            navigation = navigation,
            supportsAndroidAccent = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S,
            onAccentOptions = { accent ->
                val background = accent.palette().accent.luminance()
                SoundnavOnAccentColor.entries.filter { option ->
                    val foreground = accent.palette(option).onAccent.luminance()
                    (maxOf(background, foreground) + 0.05f) / (minOf(background, foreground) + 0.05f) >= 4.5f
                }.ifEmpty { listOf(SoundnavOnAccentColor.AUTO) }
            },
            random = random,
            currentOptions = activeAppearance,
        )
        val sections = container.homeSectionConfigStore
        sections.saveConfig(randomHomeSections(sections.getConfig(), random))
        applyAppearancePreferences()
        onAppearanceRandomized()
        onHomeLayoutChanged()
    }

    LaunchedEffect(category) {
        when (category) {
            SettingsCategory.Servers -> {
                credentials = credentialsStore.getCredentials()
                absCredentials = absCredentialsStore.getCredentials()
                castServerUrlPreference = appPrefs.getCastServerUrlPreference()
                selectedLibraryId = absRepository.currentLibraryId()
                if (absCredentialsStore.hasCredentials()) {
                    isLoadingLibraries = true
                    absLibraries = runCatching {
                        withContext(Dispatchers.IO) {
                            absRepository.getLibraries(bookOnly = true)
                        }
                    }.getOrDefault(emptyList())
                    isLoadingLibraries = false
                } else {
                    absLibraries = emptyList()
                }
            }
            SettingsCategory.SleepTimer -> {
                sleepTimerMinutes = sleepTimerPrefs.activeDurationMinutes()
                sleepTimerMode = sleepTimerPrefs.getMode()
                sleepRewindMinutes = sleepTimerPrefs.getAudiobookSleepRewindMinutes()
                sleepRewindEnabled = sleepTimerPrefs.isAudiobookSleepRewindEnabled()
                sleepFadeOutEnabled = sleepTimerPrefs.isSleepFadeOutEnabled()
                autoSleepTimerEnabled = sleepTimerPrefs.isAutoSleepTimerEnabled()
                autoSleepStartMinutes = sleepTimerPrefs.getAutoSleepTimerStartMinutes()
                autoSleepEndMinutes = sleepTimerPrefs.getAutoSleepTimerEndMinutes()
                autoSleepDurationMinutes = sleepTimerPrefs.getAutoSleepTimerDurationMinutes()
            }
            SettingsCategory.App -> {
                orientationLock = appPrefs.getScreenOrientationLock()
                hapticLevel = appPrefs.getHapticFeedbackLevel()
            }
            SettingsCategory.Appearance,
            SettingsCategory.Players,
            -> readAppearancePreferences()
            SettingsCategory.Layout,
            SettingsCategory.LayoutCommon,
            SettingsCategory.BottomNavLayout,
            SettingsCategory.LibraryLayout,
            SettingsCategory.MusicLayout,
            SettingsCategory.AudiobookLayout,
            SettingsCategory.MenuLayout,
            -> {
                readAppearancePreferences()
                credentials = credentialsStore.getCredentials()
                absCredentials = absCredentialsStore.getCredentials()
                musicTabEnabled = musicPrefs.isTabEnabled()
                audiobooksTabEnabled = audiobooksPrefs.isTabEnabled()
                statsTabEnabled = statsPrefs.isTabEnabled()
            }
            SettingsCategory.Data -> {
                credentials = credentialsStore.getCredentials()
                dataActionMessage = null
            }
            SettingsCategory.Music -> {
                maxBitRateKbps = musicPrefs.getMaxBitRateKbps()
                onlineCoverFallbackEnabled = musicPrefs.isOnlineCoverFallbackEnabled()
                lyricsEnabled = musicPrefs.isLyricsEnabled()
                lyricsSource = musicPrefs.getLyricsSource()
                autoplayEnabled = musicPrefs.isAutoplayEnabled()
                queueSyncEnabled = musicPrefs.isQueueSyncEnabled()
                crossfadeSeconds = musicPrefs.getCrossfadeDurationSeconds()
                defaultMusicFilter = musicPrefs.getDefaultLibraryFilter()
                hiddenGenres = musicPrefs.getHiddenGenres()
                if (credentialsStore.hasCredentials()) {
                    isLoadingGenres = true
                    availableGenres = runCatching {
                        withContext(Dispatchers.IO) {
                            repository.getGenres()
                        }
                    }.getOrDefault(emptyList())
                    isLoadingGenres = false
                } else {
                    availableGenres = emptyList()
                    isLoadingGenres = false
                }
            }
            SettingsCategory.Audiobooks -> {
                defaultPlaybackSpeed = audiobooksPrefs.getDefaultPlaybackSpeed()
                audiobookSkipBack = audiobooksPrefs.getSkipIntervalSeconds(forward = false)
                audiobookSkipForward = audiobooksPrefs.getSkipIntervalSeconds(forward = true)
                defaultAudiobooksFilter = audiobooksPrefs.getDefaultAudiobooksFilter()
                defaultAudiobooksNotCompleted = audiobooksPrefs.isDefaultShowOnlyNotCompleted()
                hideLibraryPills = audiobooksPrefs.hideLibraryPills()
                askOnProgressConflict = audiobooksPrefs.isAskOnProgressConflictEnabled()
                continueFromOtherDevice = audiobooksPrefs.isContinueFromOtherDeviceEnabled()
                showMissingSeriesBooks = audiobooksPrefs.showMissingSeriesBooks()
                missingSeriesSourceHardcover =
                    audiobooksPrefs.isMissingSeriesSourceEnabled(SeriesLookupSource.Hardcover)
                missingSeriesSourceGoodreads =
                    audiobooksPrefs.isMissingSeriesSourceEnabled(SeriesLookupSource.Goodreads)
                missingSeriesSourceOpenLibrary =
                    audiobooksPrefs.isMissingSeriesSourceEnabled(SeriesLookupSource.OpenLibrary)
                missingSeriesSourceGoogleBooks =
                    audiobooksPrefs.isMissingSeriesSourceEnabled(SeriesLookupSource.GoogleBooks)
            }
            SettingsCategory.Downloaded,
            SettingsCategory.DownloadManager,
            -> {
                downloadStorageLimitBytes = downloadPrefs.getStorageLimitBytes()
                concurrentDownloads = downloadPrefs.getConcurrentDownloads()
                autoDownloadNextAudiobook = downloadPrefs.isAutoDownloadNextAudiobookEnabled()
                wifiOnlyDownloads = downloadPrefs.isWifiOnly()
                requireChargingDownloads = downloadPrefs.isRequireCharging()
            }
            SettingsCategory.Stats -> {
                statsAudiobookEnabled = statsPrefs.isAudiobookStatsEnabled()
                statsMusicEnabled = statsPrefs.isMusicStatsEnabled()
                statsSoundnavEnabled = statsPrefs.isSoundnavStatsEnabled()
                statsRecentSessionsEnabled = statsPrefs.isRecentSessionsEnabled()
                statsChartTheme = appPrefs.getStatsChartTheme()
            }
            SettingsCategory.Notifications -> {
                followedArtistNotificationsEnabled = musicPrefs.isFollowedArtistNotificationsEnabled()
                followedAuthorNotificationsEnabled =
                    audiobooksPrefs.isFollowedAuthorNotificationsEnabled()
            }
            SettingsCategory.HomeLayout, SettingsCategory.Changelog -> Unit
        }
    }

    val titleRes = category.titleRes

    val hasSettingsOverlay = showSleepTimerDialog || showServerEditor || showAbsEditor ||
        showRemoveConfirm || showAbsRemoveConfirm
    SideEffect {
        if (category == SettingsCategory.Downloaded ||
            category == SettingsCategory.DownloadManager
        ) {
            return@SideEffect
        }
        onRegisterDrawerBackIntercept(
            if (hasSettingsOverlay) {
                {
                    when {
                        showSleepTimerDialog -> {
                            showSleepTimerDialog = false
                            true
                        }
                        showServerEditor && !isSaving -> {
                            showServerEditor = false
                            serverError = null
                            true
                        }
                        showAbsEditor && !isAbsSaving -> {
                            showAbsEditor = false
                            absError = null
                            true
                        }
                        showRemoveConfirm -> {
                            showRemoveConfirm = false
                            true
                        }
                        showAbsRemoveConfirm -> {
                            showAbsRemoveConfirm = false
                            true
                        }
                        else -> false
                    }
                }
            } else {
                null
            },
        )
    }
    DisposableEffect(Unit) {
        onDispose { onRegisterDrawerBackIntercept(null) }
    }

    val topBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(topBarScrollBehavior.nestedScrollConnection),
        containerColor = PitchBlack,
        topBar = {
            LargeTopAppBar(
                title = {
                    Text(
                        text = stringResource(titleRes),
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(DarkGray),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.settings_back),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = PitchBlack,
                    scrolledContainerColor = PitchBlack,
                ),
                scrollBehavior = topBarScrollBehavior,
            )
        },
    ) { padding ->
        if (category == SettingsCategory.Downloaded || category == SettingsCategory.DownloadManager) {
            DownloadedSettingsContent(
                container = container,
                contentPadding = padding,
                manageContent = category == SettingsCategory.DownloadManager,
                onOpenManager = { onOpenCategory(SettingsCategory.DownloadManager) },
                downloadStorageLimitBytes = downloadStorageLimitBytes,
                onDownloadStorageLimitChanged = { bytes ->
                    downloadStorageLimitBytes = bytes
                    downloadPrefs.setStorageLimitBytes(bytes)
                },
                concurrentDownloads = concurrentDownloads,
                onConcurrentDownloadsChanged = { count ->
                    concurrentDownloads = count
                    downloadPrefs.setConcurrentDownloads(count)
                },
                autoDownloadNextAudiobook = autoDownloadNextAudiobook,
                onAutoDownloadNextAudiobookChanged = { enabled ->
                    autoDownloadNextAudiobook = enabled
                    downloadPrefs.setAutoDownloadNextAudiobookEnabled(enabled)
                },
                wifiOnlyDownloads = wifiOnlyDownloads,
                onWifiOnlyDownloadsChanged = { enabled ->
                    wifiOnlyDownloads = enabled
                    downloadPrefs.setWifiOnly(enabled)
                    DownloadQueueWorker.schedule(container.applicationContext)
                },
                requireChargingDownloads = requireChargingDownloads,
                onRequireChargingDownloadsChanged = { enabled ->
                    requireChargingDownloads = enabled
                    downloadPrefs.setRequireCharging(enabled)
                    DownloadQueueWorker.schedule(container.applicationContext)
                },
                onRegisterDrawerBackIntercept = onRegisterDrawerBackIntercept,
            )
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(SoundnavSpacing.Lg),
        ) {
            when (category) {
                SettingsCategory.App -> {
                    SettingsHubSection(title = stringResource(R.string.settings_hub_section_general)) {
                        SettingsFieldBlock(
                            title = stringResource(R.string.settings_language),
                            subtitle = stringResource(R.string.settings_language_hint),
                            icon = Icons.Default.Language,
                            showDivider = true,
                        ) {
                            LanguageDropdown(
                                selected = selected,
                                onLanguageSelected = { language ->
                                    selected = language
                                    localeStore.setLanguage(language)
                                },
                            )
                        }
                        SettingsFieldBlock(
                            title = stringResource(R.string.settings_orientation_lock),
                            subtitle = stringResource(R.string.settings_orientation_lock_hint),
                            icon = Icons.Default.ScreenRotation,
                            showDivider = true,
                        ) {
                            OrientationLockDropdown(
                                selected = orientationLock,
                                onSelected = { lock ->
                                    orientationLock = lock
                                    appPrefs.setScreenOrientationLock(lock)
                                    onOrientationLockChanged()
                                },
                            )
                        }
                        SettingsFieldBlock(
                            title = stringResource(R.string.settings_haptics),
                            subtitle = stringResource(R.string.settings_haptics_hint),
                            icon = Icons.Default.Vibration,
                        ) {
                            HapticLevelDropdown(
                                selected = hapticLevel,
                                onSelected = { level ->
                                    hapticLevel = level
                                    appPrefs.setHapticFeedbackLevel(level)
                                    onHapticLevelChanged(level)
                                },
                            )
                        }
                    }
                    SettingsHubSection(title = stringResource(R.string.settings_section_updates)) {
                        SettingsToggleRow(
                            title = stringResource(R.string.settings_update_auto_check),
                            subtitle = stringResource(R.string.settings_update_auto_check_hint),
                            checked = autoUpdateCheckEnabled,
                            onCheckedChange = { enabled ->
                                autoUpdateCheckEnabled = enabled
                                container.updatePreferenceStore.setAutoCheckEnabled(enabled)
                            },
                            icon = Icons.Default.NotificationsActive,
                            showDivider = true,
                        )
                        SettingsClickRow(
                            title = stringResource(R.string.settings_update_check_now),
                            subtitle = stringResource(
                                R.string.settings_update_installed_version,
                                se.soundnav.app.BuildConfig.VERSION_NAME,
                            ),
                            icon = Icons.Default.Schedule,
                            onClick = onCheckForUpdates,
                        )
                    }
                }

                SettingsCategory.SleepTimer -> {
                    SettingsHubSection(title = stringResource(R.string.settings_section_sleep)) {
                        SettingsClickRow(
                            title = stringResource(R.string.settings_sleep_timer),
                            subtitle = when {
                                chapterSleepTarget != null -> stringResource(R.string.settings_sleep_timer_chapter_end)
                                sleepTimerMinutes != null -> stringResource(R.string.settings_sleep_timer_active, sleepTimerMinutes ?: 0)
                                else -> stringResource(R.string.settings_sleep_timer_off)
                            },
                            icon = Icons.Default.Schedule,
                            onClick = { showSleepTimerDialog = true },
                            showDivider = true,
                        )
                        SettingsFieldBlock(
                            title = stringResource(R.string.settings_sleep_timer_mode),
                            subtitle = stringResource(R.string.settings_sleep_timer_mode_hint),
                            showDivider = true,
                        ) {
                            SleepTimerModeOption(
                                label = stringResource(R.string.settings_sleep_timer_mode_strict),
                                description = stringResource(R.string.settings_sleep_timer_mode_strict_hint),
                                selected = sleepTimerMode == SleepTimerMode.STRICT,
                                onClick = {
                                    sleepTimerMode = SleepTimerMode.STRICT
                                    sleepTimerPrefs.setMode(SleepTimerMode.STRICT)
                                    onSleepTimerChanged()
                                },
                            )
                            SleepTimerModeOption(
                                label = stringResource(R.string.settings_sleep_timer_mode_idle),
                                description = stringResource(R.string.settings_sleep_timer_mode_idle_hint),
                                selected = sleepTimerMode == SleepTimerMode.IDLE_AWARE,
                                onClick = {
                                    sleepTimerMode = SleepTimerMode.IDLE_AWARE
                                    sleepTimerPrefs.setMode(SleepTimerMode.IDLE_AWARE)
                                    onSleepTimerChanged()
                                },
                            )
                        }
                        SettingsToggleRow(
                            title = stringResource(R.string.settings_sleep_fadeout),
                            subtitle = stringResource(R.string.settings_sleep_fadeout_hint),
                            checked = sleepFadeOutEnabled,
                            onCheckedChange = { enabled ->
                                sleepFadeOutEnabled = enabled
                                sleepTimerPrefs.setSleepFadeOutEnabled(enabled)
                            },
                            showDivider = true,
                        )
                        SettingsToggleRow(
                            title = stringResource(R.string.settings_auto_sleep_timer),
                            subtitle = stringResource(R.string.settings_auto_sleep_timer_hint),
                            checked = autoSleepTimerEnabled,
                            onCheckedChange = { enabled ->
                                autoSleepTimerEnabled = enabled
                                sleepTimerPrefs.setAutoSleepTimerEnabled(enabled)
                                sleepTimerPrefs.applyAutoSleepSchedule()
                                onSleepTimerChanged()
                            },
                            showDivider = true,
                        )
                        if (autoSleepTimerEnabled) {
                            SettingsFieldBlock(
                                title = stringResource(R.string.settings_auto_sleep_timer_start),
                                showDivider = true,
                            ) {
                                TimeOfDayDropdown(
                                    selectedMinutes = autoSleepStartMinutes,
                                    onSelected = { minutes ->
                                        autoSleepStartMinutes = minutes
                                        sleepTimerPrefs.setAutoSleepTimerStartMinutes(minutes)
                                        sleepTimerPrefs.applyAutoSleepSchedule()
                                        onSleepTimerChanged()
                                    },
                                )
                            }
                            SettingsFieldBlock(
                                title = stringResource(R.string.settings_auto_sleep_timer_end),
                                showDivider = true,
                            ) {
                                TimeOfDayDropdown(
                                    selectedMinutes = autoSleepEndMinutes,
                                    onSelected = { minutes ->
                                        autoSleepEndMinutes = minutes
                                        sleepTimerPrefs.setAutoSleepTimerEndMinutes(minutes)
                                        sleepTimerPrefs.applyAutoSleepSchedule()
                                        onSleepTimerChanged()
                                    },
                                )
                            }
                            SettingsFieldBlock(
                                title = stringResource(R.string.settings_auto_sleep_timer_duration),
                                showDivider = true,
                            ) {
                                SleepTimerDurationDropdown(
                                    selectedMinutes = autoSleepDurationMinutes,
                                    onSelected = { minutes ->
                                        autoSleepDurationMinutes = minutes
                                        sleepTimerPrefs.setAutoSleepTimerDurationMinutes(minutes)
                                        sleepTimerPrefs.applyAutoSleepSchedule()
                                        onSleepTimerChanged()
                                    },
                                )
                            }
                        }
                        SettingsToggleRow(
                            title = stringResource(R.string.settings_sleep_rewind),
                            subtitle = stringResource(R.string.settings_sleep_rewind_hint),
                            checked = sleepRewindEnabled,
                            onCheckedChange = { enabled ->
                                sleepRewindEnabled = enabled
                                sleepTimerPrefs.setAudiobookSleepRewindEnabled(enabled)
                            },
                            showDivider = sleepRewindEnabled,
                        )
                        if (sleepRewindEnabled) {
                            SettingsFieldBlock(
                                title = stringResource(R.string.settings_sleep_rewind_enabled),
                            ) {
                                SleepRewindDropdown(
                                    selectedMinutes = sleepRewindMinutes,
                                    onSelected = { minutes ->
                                        sleepRewindMinutes = minutes
                                        sleepTimerPrefs.setAudiobookSleepRewindMinutes(minutes)
                                    },
                                )
                            }
                        }
                    }
                }

                SettingsCategory.Appearance -> {
                    SettingsThemePreviewCard()
                    SettingsHubGroup {
                        SettingsClickRow(
                            title = stringResource(R.string.settings_appearance_randomize),
                            icon = Icons.Default.Shuffle,
                            onClick = ::randomizeAppearance,
                            showChevron = false,
                        )
                    }
                    SettingsHubSection(title = stringResource(R.string.settings_section_theme_accent)) {
                        SettingsFieldBlock(
                            title = stringResource(R.string.settings_theme),
                            subtitle = stringResource(R.string.settings_theme_hint),
                            icon = Icons.Default.DarkMode,
                            showDivider = true,
                        ) {
                            ThemeModeDropdown(
                                selected = themeMode,
                                onSelected = { mode ->
                                    themeMode = mode
                                    appPrefs.setThemeMode(mode)
                                    onThemeModeChanged(mode)
                                },
                            )
                        }
                        AccentSourceSettings(
                            appearance = appearance,
                            matchCover = matchAccentToCover,
                            onSourceSelected = { source, matchCover ->
                                appPrefs.setAppearanceOptions(appearance.copy(accentSource = source))
                                matchAccentToCover = matchCover
                                appPrefs.setMatchAccentToCoverEnabled(matchCover)
                                onMatchAccentToCoverChanged(matchCover)
                            },
                            onCustomColorSaved = { color ->
                                appPrefs.setAppearanceOptions(appearance.copy(
                                    accentSource = AccentSource.CUSTOM,
                                    customAccent = color,
                                ))
                                matchAccentToCover = false
                                appPrefs.setMatchAccentToCoverEnabled(false)
                                onMatchAccentToCoverChanged(false)
                            },
                        )
                        if (!matchAccentToCover && (appearance.accentSource == AccentSource.PALETTE ||
                                appearance.accentSource == AccentSource.ANDROID &&
                                android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S)
                        ) {
                            SettingsFieldBlock(
                                title = stringResource(R.string.settings_accent_color),
                                subtitle = stringResource(R.string.settings_accent_color_hint),
                                icon = Icons.Default.Palette,
                                showDivider = true,
                            ) {
                                AccentColorPicker(
                                    selectedAccent = accentColor,
                                    onAccentOverride = onAccentColor,
                                    onSelected = { color ->
                                        accentColor = color
                                        appPrefs.setAccentColor(color)
                                        onAccentColorChanged(color)
                                    },
                                )
                            }
                        }
                        SettingsFieldBlock(
                            title = stringResource(R.string.settings_on_accent_color),
                            subtitle = stringResource(R.string.settings_on_accent_color_hint),
                        ) {
                            OnAccentColorPicker(
                                selectedAccent = accentColor,
                                selectedOnAccent = onAccentColor,
                                onSelected = { color ->
                                    onAccentColor = color
                                    appPrefs.setOnAccentColor(color)
                                    onOnAccentColorChanged(color)
                                },
                            )
                        }
                    }
                    SettingsHubSection(title = stringResource(R.string.appearance_readability)) {
                        ReadingAppearanceSettings(appearance, appPrefs::setAppearanceOptions)
                        SettingsFieldBlock(
                            title = stringResource(R.string.settings_motion_intensity),
                            subtitle = stringResource(R.string.settings_motion_intensity_hint),
                        ) {
                            MotionIntensityDropdown(motionIntensityLevel) { level ->
                                motionIntensityLevel = level
                                appPrefs.setMotionIntensityLevel(level)
                                onMotionIntensityChanged(level)
                            }
                        }
                    }
                    SettingsHubSection(title = stringResource(R.string.appearance_profiles)) {
                        AppearanceProfilesSettings(appPrefs, ::applyAppearancePreferences)
                    }
                    AppearanceScheduleSettings(appPrefs, scheduledProfileName)
                    SettingsHubSection(title = stringResource(R.string.settings_section_appearance_reset)) {
                        SettingsClickRow(
                            title = stringResource(R.string.settings_appearance_reset_defaults),
                            subtitle = stringResource(R.string.settings_appearance_reset_defaults_hint),
                            icon = Icons.Default.RestartAlt,
                            showChevron = false,
                            destructive = true,
                            onClick = { showAppearanceResetConfirm = true },
                        )
                    }
                }

                SettingsCategory.Players -> {
                    SettingsHubSection(title = stringResource(R.string.settings_mini_player)) {
                        SettingsFieldBlock(
                            title = stringResource(R.string.settings_player_style),
                            subtitle = stringResource(R.string.settings_mini_player_hint),
                            icon = Icons.Default.MusicNote,
                            showDivider = true,
                        ) {
                            MiniPlayerStylePicker(
                                selected = miniPlayerStyle,
                                bottomNavColor = appearance.bottomNavColor,
                                bottomNavOpacity = bottomNavOpacityLevel.alpha,
                                onSelected = { style ->
                                    miniPlayerStyle = style
                                    appPrefs.setMiniPlayerStyle(style)
                                    onMiniPlayerStyleChanged(style)
                                },
                            )
                            if (miniPlayerStyle != MiniPlayerStyle.JOINED) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = stringResource(R.string.settings_mini_player_swipe_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                SettingsOutlineButton(
                                    onClick = { appPrefs.setMiniPlayerGestureHintShown(false) },
                                ) {
                                    Text(stringResource(R.string.settings_mini_player_reset_hint))
                                }
                            }
                        }
                        SettingsToggleRow(
                            title = stringResource(R.string.settings_mini_player_compact),
                            subtitle = stringResource(R.string.settings_mini_player_compact_hint),
                            checked = miniPlayerCompact,
                            enabled = miniPlayerStyle != MiniPlayerStyle.PILL,
                            onCheckedChange = { compact ->
                                miniPlayerCompact = compact
                                appPrefs.setMiniPlayerCompact(compact)
                                onMiniPlayerCompactChanged(compact)
                            },
                            showDivider = true,
                        )
                        SettingsFieldBlock(
                            title = stringResource(R.string.settings_mini_player_play_button),
                            subtitle = stringResource(R.string.settings_mini_player_play_button_hint),
                            icon = Icons.Default.PlayArrow,
                            showDivider = miniPlayerStyle != MiniPlayerStyle.JOINED,
                        ) {
                            MiniPlayerPlayButtonStylePicker(
                                selected = miniPlayerPlayButtonStyle,
                                onSelected = { style ->
                                    miniPlayerPlayButtonStyle = style
                                    appPrefs.setMiniPlayerPlayButtonStyle(style)
                                    onMiniPlayerPlayButtonStyleChanged(style)
                                },
                            )
                        }
                        if (miniPlayerStyle != MiniPlayerStyle.JOINED) {
                            SettingsFieldBlock(
                                title = stringResource(R.string.settings_mini_player_color),
                                subtitle = stringResource(R.string.settings_player_color_hint),
                                icon = Icons.Default.Palette,
                            ) {
                                PlayerColorModePicker(
                                    selected = miniPlayerColorMode,
                                    onSelected = { mode ->
                                        miniPlayerColorMode = mode
                                        appPrefs.setMiniPlayerColorMode(mode)
                                        onMiniPlayerColorModeChanged(mode)
                                    },
                                )
                                if (miniPlayerColorMode == PlayerColorMode.SOLID) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = stringResource(R.string.settings_player_solid_color),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    AccentColorPicker(
                                        selectedAccent = miniPlayerSolidColor,
                                        onAccentOverride = onAccentColor,
                                        onSelected = { color ->
                                            miniPlayerSolidColor = color
                                            appPrefs.setMiniPlayerSolidColor(color)
                                            onMiniPlayerSolidColorChanged(color)
                                        },
                                    )
                                }
                            }
                        }
                    }
                    SettingsHubSection(title = stringResource(R.string.settings_section_full_player)) {
                        SettingsFieldBlock(
                            title = stringResource(R.string.settings_full_player_look),
                            subtitle = stringResource(R.string.settings_full_player_look_hint),
                            icon = Icons.Default.Image,
                            showDivider = true,
                        ) {
                            FullPlayerPreview(
                                look = fullPlayerLook,
                                colorMode = fullPlayerColorMode,
                                solidColor = fullPlayerSolidColor,
                                appearance = appearance,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FullPlayerLookPicker(
                                selected = fullPlayerLook,
                                onSelected = { preset ->
                                    fullPlayerLook = preset
                                    appPrefs.setFullPlayerLookPreset(preset)
                                    onFullPlayerLookChanged(preset)
                                },
                            )
                        }
                        PlayerShortcutsSettings(appearance, appPrefs::setAppearanceOptions)
                        FullPlayerAppearanceSettings(appearance, appPrefs::setAppearanceOptions)
                        SettingsFieldBlock(
                            title = stringResource(R.string.settings_full_player_color),
                            subtitle = stringResource(R.string.settings_player_color_hint),
                            icon = Icons.Default.Palette,
                        ) {
                            PlayerColorModePicker(
                                selected = fullPlayerColorMode,
                                onSelected = { mode ->
                                    fullPlayerColorMode = mode
                                    appPrefs.setFullPlayerColorMode(mode)
                                    onFullPlayerColorModeChanged(mode)
                                },
                            )
                            if (fullPlayerColorMode == PlayerColorMode.SOLID) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = stringResource(R.string.settings_player_solid_color),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                AccentColorPicker(
                                    selectedAccent = fullPlayerSolidColor,
                                    onAccentOverride = onAccentColor,
                                    onSelected = { color ->
                                        fullPlayerSolidColor = color
                                        appPrefs.setFullPlayerSolidColor(color)
                                        onFullPlayerSolidColorChanged(color)
                                    },
                                )
                            }
                        }
                    }
                    SettingsHubSection(title = stringResource(R.string.settings_now_playing_indicator_style)) {
                        SettingsFieldBlock(
                            title = stringResource(R.string.settings_player_style),
                            subtitle = stringResource(R.string.settings_now_playing_indicator_style_hint),
                            icon = Icons.Default.GraphicEq,
                            showDivider = nowPlayingIndicatorStyle != NowPlayingIndicatorStyle.COVER_BORDER,
                        ) {
                            NowPlayingIndicatorPreview()
                            NowPlayingIndicatorStylePicker(
                                selected = nowPlayingIndicatorStyle,
                                onSelected = { style ->
                                    nowPlayingIndicatorStyle = style
                                    appPrefs.setNowPlayingIndicatorStyle(style)
                                    onNowPlayingIndicatorStyleChanged(style)
                                },
                            )
                        }
                        if (nowPlayingIndicatorStyle != NowPlayingIndicatorStyle.COVER_BORDER) {
                            SettingsToggleRow(
                                title = stringResource(R.string.settings_now_playing_indicator_background),
                                subtitle = stringResource(R.string.settings_now_playing_indicator_background_hint),
                                checked = appearance.nowPlayingIndicatorBackground,
                                onCheckedChange = { enabled ->
                                    appPrefs.setAppearanceOptions(
                                        appearance.copy(nowPlayingIndicatorBackground = enabled),
                                    )
                                },
                            )
                        }
                    }
                }

                SettingsCategory.Layout -> {
                    SettingsCard {
                        SettingsClickRow(
                            title = stringResource(R.string.settings_layout_common),
                            subtitle = stringResource(R.string.settings_layout_common_hint),
                            onClick = { onOpenCategory(SettingsCategory.LayoutCommon) },
                            showDivider = true,
                        )
                        SettingsClickRow(
                            title = stringResource(R.string.settings_home_layout),
                            subtitle = stringResource(R.string.settings_home_layout_hint),
                            onClick = { onOpenCategory(SettingsCategory.HomeLayout) },
                            showDivider = true,
                        )
                        SettingsClickRow(
                            title = stringResource(R.string.settings_layout_bottom_nav),
                            subtitle = stringResource(R.string.settings_layout_bottom_nav_hint),
                            onClick = { onOpenCategory(SettingsCategory.BottomNavLayout) },
                            showDivider = true,
                        )
                        SettingsClickRow(
                            title = stringResource(R.string.settings_layout_menus),
                            subtitle = stringResource(R.string.settings_layout_menus_hint),
                            onClick = { onOpenCategory(SettingsCategory.MenuLayout) },
                            showDivider = true,
                        )
                        SettingsClickRow(
                            title = stringResource(R.string.settings_layout_library),
                            subtitle = stringResource(R.string.settings_layout_library_hint),
                            onClick = { onOpenCategory(SettingsCategory.LibraryLayout) },
                            showDivider = true,
                        )
                        SettingsClickRow(
                            title = stringResource(R.string.settings_layout_music),
                            subtitle = stringResource(R.string.settings_layout_music_hint),
                            onClick = { onOpenCategory(SettingsCategory.MusicLayout) },
                            showDivider = true,
                        )
                        SettingsClickRow(
                            title = stringResource(R.string.settings_layout_audiobooks),
                            subtitle = stringResource(R.string.settings_layout_audiobooks_hint),
                            onClick = { onOpenCategory(SettingsCategory.AudiobookLayout) },
                        )
                    }
                }

                SettingsCategory.LayoutCommon -> {
                    val musicTabVisible = musicTabEnabled && credentials != null
                    val audiobooksTabVisible = audiobooksTabEnabled && absCredentials != null
                    val canDisableMusicTab = !musicTabVisible || audiobooksTabVisible
                    val canDisableAudiobooksTab = !audiobooksTabVisible || musicTabVisible
                    SettingsHubSection(title = stringResource(R.string.settings_section_tabs)) {
                        SettingsToggleRow(
                            title = stringResource(R.string.settings_music_show),
                            subtitle = stringResource(
                                if (canDisableMusicTab || credentials == null) {
                                    R.string.settings_music_show_hint
                                } else {
                                    R.string.settings_library_tab_required
                                },
                            ),
                            checked = musicTabVisible,
                            enabled = credentials != null && canDisableMusicTab,
                            onCheckedChange = { enabled ->
                                if (!enabled && !audiobooksTabVisible) return@SettingsToggleRow
                                musicTabEnabled = enabled
                                musicPrefs.setTabEnabled(enabled)
                                onMusicChanged()
                            },
                            showDivider = true,
                        )
                        SettingsToggleRow(
                            title = stringResource(R.string.settings_audiobooks_show),
                            subtitle = stringResource(
                                if (canDisableAudiobooksTab || absCredentials == null) {
                                    R.string.settings_audiobooks_show_hint
                                } else {
                                    R.string.settings_library_tab_required
                                },
                            ),
                            checked = audiobooksTabVisible,
                            enabled = absCredentials != null && canDisableAudiobooksTab,
                            onCheckedChange = { enabled ->
                                if (!enabled && !musicTabVisible) return@SettingsToggleRow
                                audiobooksTabEnabled = enabled
                                audiobooksPrefs.setTabEnabled(enabled)
                                onAudiobooksChanged()
                            },
                            showDivider = true,
                        )
                        SettingsToggleRow(
                            title = stringResource(R.string.settings_stats_show),
                            subtitle = stringResource(R.string.settings_stats_show_hint),
                            checked = statsTabEnabled,
                            onCheckedChange = { enabled ->
                                statsTabEnabled = enabled
                                statsPrefs.setTabEnabled(enabled)
                                onStatsChanged()
                            },
                        )
                    }
                    SettingsHubSection(title = stringResource(R.string.settings_section_navigation)) {
                        var startupTab by remember { mutableStateOf(appPrefs.getStartupTab()) }
                        SettingsFieldBlock(
                            title = stringResource(R.string.settings_startup_tab),
                        ) {
                            SettingsDropdown(
                                selectedLabel = stringResource(startupTab.labelRes),
                                options = StartupTab.entries.map { it.name to stringResource(it.labelRes) },
                                onOptionSelected = {
                                    startupTab = StartupTab.valueOf(it)
                                    appPrefs.setStartupTab(startupTab)
                                },
                            )
                        }
                    }
                    ColorBackdropSettings(container = container)
                    SettingsHubSection(title = stringResource(R.string.settings_section_filter_pills)) {
                        FilterPillStyleSettings(
                            style = filterPillStyle,
                            onChange = { style ->
                                filterPillStyle = style
                                appPrefs.setFilterPillStyle(style)
                                onFilterPillStyleChanged(style)
                            },
                        )
                    }
                    SettingsHubSection(title = stringResource(R.string.settings_section_search_field)) {
                        SearchFieldStyleSettings(
                            style = searchFieldStyle,
                            onChange = { style ->
                                searchFieldStyle = style
                                appPrefs.setSearchFieldStyle(style)
                                onSearchFieldStyleChanged(style)
                            },
                        )
                    }
                }

                SettingsCategory.HomeLayout -> {
                    SettingsCard {
                        var homeFilter by remember { mutableStateOf(appPrefs.getDefaultHomeFilter()) }
                        SettingsFieldBlock(
                            title = stringResource(R.string.settings_default_home_filter),
                        ) {
                            SettingsDropdown(
                                selectedLabel = stringResource(homeFilter.labelRes),
                                options = HomeContentFilter.entries.map { it.name to stringResource(it.labelRes) },
                                onOptionSelected = {
                                    homeFilter = HomeContentFilter.valueOf(it)
                                    appPrefs.setDefaultHomeFilter(homeFilter)
                                    onHomeLayoutChanged()
                                },
                            )
                        }
                    }
                    HomeLayoutSettingsCard(
                        container = container,
                        onLayoutChanged = onHomeLayoutChanged,
                    )
                }

                SettingsCategory.BottomNavLayout -> {
                    SettingsHubSection(title = stringResource(R.string.settings_layout_bottom_nav)) {
                        BottomNavHeightSetting(appearance, appPrefs::setAppearanceOptions)
                        SettingsFieldBlock(
                            title = stringResource(R.string.settings_bottom_nav_color),
                            showDivider = true,
                        ) {
                            BottomNavColorPicker(
                                selectedColor = appearance.bottomNavColor,
                                onSelected = { color ->
                                    appPrefs.setAppearanceOptions(appearance.copy(bottomNavColor = color))
                                },
                            )
                        }
                        SettingsFieldBlock(
                            title = stringResource(R.string.settings_bottom_nav_icons),
                            subtitle = stringResource(R.string.settings_bottom_nav_icons_hint),
                            icon = Icons.Default.Apps,
                            showDivider = true,
                        ) {
                            BottomNavIconSettings(
                                bottomNavColor = appearance.bottomNavColor,
                                showJoinedPlayer = miniPlayerStyle == MiniPlayerStyle.JOINED,
                                preferences = bottomNavIcons,
                                tabOrder = bottomNavTabOrder,
                                bottomNavOpacity = bottomNavOpacityLevel.alpha,
                                showLabels = bottomNavLabelMode.showLabels,
                                barHeight = appearance.bottomNavHeight.heightDp.dp,
                                selectionStyle = bottomNavSelectionStyle,
                                onHomeSelected = { icon ->
                                    val updated = bottomNavIcons.copy(home = icon)
                                    bottomNavIcons = updated
                                    appPrefs.setHomeBottomNavIcon(icon)
                                    onBottomNavIconsChanged(updated)
                                },
                                onSearchSelected = { icon ->
                                    val updated = bottomNavIcons.copy(search = icon)
                                    bottomNavIcons = updated
                                    appPrefs.setSearchBottomNavIcon(icon)
                                    onBottomNavIconsChanged(updated)
                                },
                                onMusicSelected = { icon ->
                                    val updated = bottomNavIcons.copy(music = icon)
                                    bottomNavIcons = updated
                                    appPrefs.setMusicBottomNavIcon(icon)
                                    onBottomNavIconsChanged(updated)
                                },
                                onAudiobooksSelected = { icon ->
                                    val updated = bottomNavIcons.copy(audiobooks = icon)
                                    bottomNavIcons = updated
                                    appPrefs.setAudiobooksBottomNavIcon(icon)
                                    onBottomNavIconsChanged(updated)
                                },
                                onStatsSelected = { icon ->
                                    val updated = bottomNavIcons.copy(stats = icon)
                                    bottomNavIcons = updated
                                    appPrefs.setStatsBottomNavIcon(icon)
                                    onBottomNavIconsChanged(updated)
                                },
                                onTabOrderChanged = { order ->
                                    bottomNavTabOrder = order
                                    appPrefs.setBottomNavTabOrder(order)
                                    onBottomNavTabOrderChanged(order)
                                },
                            )
                        }
                        SettingsFieldBlock(
                            title = stringResource(R.string.settings_bottom_nav_labels),
                            subtitle = stringResource(R.string.settings_bottom_nav_labels_hint),
                            icon = Icons.Default.ViewModule,
                            showDivider = true,
                        ) {
                            BottomNavLabelModePicker(
                                selected = bottomNavLabelMode,
                                onSelected = { mode ->
                                    bottomNavLabelMode = mode
                                    appPrefs.setBottomNavLabelMode(mode)
                                    onBottomNavLabelModeChanged(mode)
                                },
                            )
                        }
                        SettingsFieldBlock(
                            title = stringResource(R.string.settings_bottom_nav_opacity),
                            subtitle = stringResource(R.string.settings_bottom_nav_opacity_hint),
                            icon = Icons.Default.Opacity,
                            showDivider = true,
                        ) {
                            BottomNavOpacitySlider(
                                selected = bottomNavOpacityLevel,
                                onSelected = { level ->
                                    bottomNavOpacityLevel = level
                                    appPrefs.setBottomNavOpacityLevel(level)
                                    onBottomNavOpacityChanged(level)
                                },
                            )
                        }
                        SettingsToggleRow(
                            title = stringResource(R.string.settings_bottom_nav_blur),
                            subtitle = if (isBottomNavBlurSupported) {
                                null
                            } else {
                                stringResource(R.string.settings_bottom_nav_blur_requires_android_12)
                            },
                            checked = isBottomNavBlurSupported && appearance.bottomNavBlur,
                            onCheckedChange = { enabled ->
                                appPrefs.setAppearanceOptions(
                                    appPrefs.appearanceOptions.value.copy(bottomNavBlur = enabled),
                                )
                            },
                            enabled = isBottomNavBlurSupported,
                            showDivider = true,
                        )
                        SettingsFieldBlock(
                            title = stringResource(R.string.settings_bottom_nav_selection_style),
                            subtitle = stringResource(R.string.settings_bottom_nav_selection_style_hint),
                            icon = Icons.Default.Palette,
                        ) {
                            BottomNavSelectionStylePicker(
                                selected = bottomNavSelectionStyle,
                                onSelected = { style ->
                                    bottomNavSelectionStyle = style
                                    appPrefs.setBottomNavSelectionStyle(style)
                                    onBottomNavSelectionStyleChanged(style)
                                },
                            )
                        }
                    }
                }

                SettingsCategory.LibraryLayout -> {
                    SettingsHubSection(title = stringResource(R.string.settings_section_library_look)) {
                        // Shared preview for density, cover corners and artwork treatment below.
                        SettingsGroupContent(showDivider = true) {
                            LibraryLookPreview(density = libraryDensityLevel)
                        }
                        SettingsFieldBlock(
                            title = stringResource(R.string.settings_library_density),
                            subtitle = stringResource(R.string.settings_library_density_hint),
                            icon = Icons.Default.ViewModule,
                            showDivider = true,
                        ) {
                            LibraryDensitySlider(
                                selected = libraryDensityLevel,
                                onSelected = { level ->
                                    libraryDensityLevel = level
                                    appPrefs.setLibraryDensityLevel(level)
                                    onLibraryDensityChanged(level)
                                },
                            )
                        }
                        SettingsFieldBlock(
                            title = stringResource(R.string.settings_cover_corner_style),
                            subtitle = stringResource(R.string.settings_cover_corner_style_hint),
                            icon = Icons.Default.Category,
                            showDivider = true,
                        ) {
                            CoverCornerStyleSlider(
                                selected = coverCornerStyle,
                                onSelected = { style ->
                                    coverCornerStyle = style
                                    appPrefs.setCoverCornerStyle(style)
                                    onCoverCornerStyleChanged(style)
                                },
                            )
                        }
                        SettingsFieldBlock(
                            title = stringResource(R.string.settings_artwork_treatment),
                            subtitle = stringResource(R.string.settings_artwork_treatment_hint),
                            icon = Icons.Default.Image,
                        ) {
                            ArtworkTreatmentPicker(
                                selected = artworkTreatment,
                                onSelected = { treatment ->
                                    artworkTreatment = treatment
                                    appPrefs.setArtworkTreatment(treatment)
                                    onArtworkTreatmentChanged(treatment)
                                },
                            )
                        }
                    }
                }

                SettingsCategory.MusicLayout -> {
                    SettingsHubSection(title = stringResource(R.string.settings_layout_music)) {
                        CoverDensitySetting(
                            title = stringResource(R.string.appearance_music_density),
                            selected = appearance.musicDensity,
                            onSelected = { appPrefs.setAppearanceOptions(appearance.copy(musicDensity = it)) },
                        )
                        SettingsFieldBlock(
                            title = stringResource(R.string.settings_genre_layout),
                            subtitle = stringResource(R.string.settings_genre_layout_hint),
                            icon = Icons.Default.ViewModule,
                            showDivider = true,
                        ) {
                            GenreLayoutPicker(
                                compactGridEnabled = compactGenreGridEnabled,
                                showCovers = genreCoversEnabled,
                                onSelected = { enabled ->
                                    compactGenreGridEnabled = enabled
                                    appPrefs.setCompactGenreGridEnabled(enabled)
                                    onCompactGenreGridChanged(enabled)
                                },
                            )
                        }
                        SettingsToggleRow(
                            title = stringResource(R.string.settings_genre_covers),
                            subtitle = stringResource(R.string.settings_genre_covers_hint),
                            checked = genreCoversEnabled,
                            onCheckedChange = { enabled ->
                                genreCoversEnabled = enabled
                                appPrefs.setGenreCoversEnabled(enabled)
                                onGenreCoversChanged(enabled)
                            },
                            showDivider = true,
                        )
                    }
                }

                SettingsCategory.AudiobookLayout -> {
                    SettingsHubSection(title = stringResource(R.string.settings_layout_audiobooks)) {
                        CoverDensitySetting(
                            title = stringResource(R.string.appearance_audiobook_density),
                            selected = appearance.audiobookDensity,
                            onSelected = { appPrefs.setAppearanceOptions(appearance.copy(audiobookDensity = it)) },
                        )
                        AudiobookProgressSettings(appearance, appPrefs::setAppearanceOptions)
                    }
                }

                SettingsCategory.MenuLayout -> MenuSheetSettings(appearance, appPrefs::setAppearanceOptions)

                SettingsCategory.Data -> {
                    BackupSettingsSection(backupService = container.backupService)
                    val saveSearchHistory by container.searchHistoryStore.enabled.collectAsState()
                    SettingsCard {
                        SettingsToggleRow(
                            title = stringResource(R.string.settings_save_search_history),
                            subtitle = stringResource(R.string.settings_save_search_history_hint),
                            checked = saveSearchHistory,
                            onCheckedChange = container.searchHistoryStore::setEnabled,
                        )
                    }
                    SettingsHubSection(title = stringResource(R.string.settings_section_import)) {
                        SettingsClickRow(
                            title = stringResource(R.string.settings_import_playlist),
                            subtitle = stringResource(R.string.settings_import_hint),
                            icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                            onClick = onImportPlaylist,
                            showDivider = true,
                        )
                        SettingsClickRow(
                            title = stringResource(R.string.settings_import_series),
                            icon = Icons.AutoMirrored.Filled.LibraryBooks,
                            onClick = onImportSeries,
                        )
                    }
                    SettingsHubSection(title = stringResource(R.string.settings_section_clear_data)) {
                        val clearSearchLabel = stringResource(R.string.settings_data_clear_search)
                        val clearRecentLabel = stringResource(R.string.settings_data_clear_recent_songs)
                        val clearStatsLabel = stringResource(R.string.settings_data_clear_listening_stats)
                        val clearCacheLabel = stringResource(R.string.settings_data_clear_cache)
                        SettingsClickRow(
                            title = clearSearchLabel,
                            icon = Icons.Default.History,
                            showChevron = false,
                            destructive = true,
                            showDivider = true,
                            onClick = {
                                pendingDataClear = Pair<String, () -> Unit>(clearSearchLabel) {
                                    container.searchHistoryStore.clear()
                                    toastScope.launch { toastHostState.showSuccess(context.getString(R.string.settings_data_search_cleared)) }
                                    dataActionMessage = null
                                }
                            },
                        )
                        SettingsClickRow(
                            title = clearRecentLabel,
                            icon = Icons.Default.MusicNote,
                            showChevron = false,
                            destructive = true,
                            showDivider = true,
                            onClick = {
                                pendingDataClear = Pair<String, () -> Unit>(clearRecentLabel) {
                                    container.lastPlayedSongsStore.clear()
                                    toastScope.launch { toastHostState.showSuccess(context.getString(R.string.settings_data_recent_songs_cleared)) }
                                    dataActionMessage = null
                                }
                            },
                        )
                        SettingsClickRow(
                            title = clearStatsLabel,
                            icon = Icons.Default.QueryStats,
                            showChevron = false,
                            destructive = true,
                            showDivider = true,
                            onClick = {
                                pendingDataClear = Pair<String, () -> Unit>(clearStatsLabel) {
                                    container.localListeningStatsStore.clear()
                                    onStatsChanged()
                                    toastScope.launch { toastHostState.showSuccess(context.getString(R.string.settings_data_listening_stats_cleared)) }
                                    dataActionMessage = null
                                }
                            },
                        )
                        SettingsClickRow(
                            title = clearCacheLabel,
                            icon = Icons.Default.Cached,
                            showChevron = false,
                            destructive = true,
                            enabled = credentials != null || absCredentials != null,
                            onClick = {
                                pendingDataClear = Pair<String, () -> Unit>(clearCacheLabel) {
                                    repository.invalidateCache()
                                    container.homeFeedCacheStore.clear()
                                    container.audiobookSearchIndex.clear()
                                    onLibraryCacheCleared()
                                    toastScope.launch { toastHostState.showSuccess(context.getString(R.string.settings_data_cache_cleared)) }
                                    dataActionMessage = null
                                }
                            },
                        )
                    }
                    dataActionMessage?.let { message ->
                        Text(text = message, color = SoundnavPurpleLight)
                    }
                }

                SettingsCategory.Servers -> {
                    ServerSettingsCard(
                        title = stringResource(R.string.settings_server_navidrome_title),
                        hint = stringResource(R.string.settings_server_hint),
                        serverUrl = credentials?.displayLabel(),
                        signedInAs = credentials?.username,
                        emptyMessage = stringResource(R.string.settings_server_none),
                        primaryAction = {
                            serverError = null
                            statusMessage = null
                            showServerEditor = true
                        },
                        primaryLabel = stringResource(
                            if (credentials != null) R.string.settings_server_change
                            else R.string.settings_server_add,
                        ),
                        removeAction = if (credentials != null) ({ showRemoveConfirm = true }) else null,
                        removeLabel = stringResource(R.string.settings_server_remove),
                        statusMessage = statusMessage,
                        icon = Icons.Default.LibraryMusic,
                    )
                    ServerSettingsCard(
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        title = stringResource(R.string.settings_server_abs_title),
                        hint = stringResource(R.string.settings_audiobooks_hint),
                        serverUrl = absCredentials?.displayLabel(),
                        signedInAs = absCredentials?.username,
                        emptyMessage = stringResource(R.string.settings_abs_none),
                        primaryAction = {
                            absError = null
                            absStatusMessage = null
                            showAbsEditor = true
                        },
                        primaryLabel = stringResource(
                            if (absCredentials != null) R.string.settings_abs_change
                            else R.string.settings_abs_add,
                        ),
                        removeAction = if (absCredentials != null) ({ showAbsRemoveConfirm = true }) else null,
                        removeLabel = stringResource(R.string.settings_abs_remove),
                        statusMessage = absStatusMessage,
                        extraContent = {
                            if (absCredentials != null) {
                            SettingsFieldBlock(
                                title = stringResource(R.string.settings_abs_library),
                                subtitle = stringResource(R.string.settings_abs_library_hint),
                                icon = Icons.Default.ViewModule,
                                showDivider = true,
                            ) {
                                if (isLoadingLibraries) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.align(Alignment.CenterHorizontally),
                                        color = SoundnavPurpleLight,
                                    )
                                } else if (absLibraries.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.settings_abs_library_empty),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    AbsLibraryDropdown(
                                        libraries = absLibraries,
                                        selectedLibraryId = selectedLibraryId,
                                        onSelected = { libraryId ->
                                            if (libraryId == selectedLibraryId) return@AbsLibraryDropdown
                                            scope.launch {
                                                try {
                                                    withContext(Dispatchers.IO) {
                                                        absRepository.setLibraryId(libraryId)
                                                    }
                                                    selectedLibraryId = libraryId
                                                    onAudiobooksLibraryChanged()
                                                } catch (_: Exception) {
                                                    toastScope.launch { toastHostState.showWarning(context.getString(R.string.error_switch_library)) }
                                                    absStatusMessage = null
                                                }
                                            }
                                        },
                                    )
                                }
                            }
                            }
                        },
                    )
                    SettingsHubSection(title = stringResource(R.string.settings_section_cast)) {
                        SettingsFieldBlock(
                            title = stringResource(R.string.settings_cast_server_url),
                            subtitle = stringResource(R.string.settings_cast_server_url_hint),
                            icon = Icons.Default.Link,
                        ) {
                            CastServerUrlPreferenceDropdown(
                                selected = castServerUrlPreference,
                                onSelected = { preference ->
                                    castServerUrlPreference = preference
                                    appPrefs.setCastServerUrlPreference(preference)
                                },
                            )
                        }
                    }
                }

                SettingsCategory.Music -> {
                    if (credentials == null) {
                        SettingsEmptyState(
                            icon = Icons.Default.Dns,
                            title = stringResource(R.string.settings_server_none),
                            message = stringResource(R.string.settings_server_hint),
                            actionLabel = stringResource(R.string.settings_server_add),
                            onAction = { onOpenCategory(SettingsCategory.Servers) },
                        )
                    }
                    SettingsHubSection(title = stringResource(R.string.settings_section_playback)) {
                        SettingsFieldBlock(
                            title = stringResource(R.string.settings_stream_bitrate),
                            subtitle = stringResource(R.string.settings_stream_bitrate_hint),
                            icon = Icons.Default.Speed,
                            showDivider = true,
                        ) {
                            StreamBitrateDropdown(
                                selectedKbps = maxBitRateKbps,
                                onSelected = { kbps ->
                                    maxBitRateKbps = kbps
                                    musicPrefs.setMaxBitRateKbps(kbps)
                                },
                            )
                        }
                        SettingsToggleRow(
                            title = stringResource(R.string.settings_music_autoplay),
                            subtitle = stringResource(R.string.settings_music_autoplay_hint),
                            icon = Icons.Default.GraphicEq,
                            checked = autoplayEnabled,
                            onCheckedChange = { enabled ->
                                autoplayEnabled = enabled
                                musicPrefs.setAutoplayEnabled(enabled)
                            },
                            showDivider = true,
                        )
                        SettingsToggleRow(
                            title = stringResource(R.string.settings_music_queue_sync),
                            subtitle = stringResource(R.string.settings_music_queue_sync_hint),
                            icon = Icons.Default.Devices,
                            checked = queueSyncEnabled,
                            onCheckedChange = { enabled ->
                                queueSyncEnabled = enabled
                                musicPrefs.setQueueSyncEnabled(enabled)
                            },
                            showDivider = true,
                        )
                        SettingsClickRow(
                            title = stringResource(R.string.settings_music_exclusions),
                            subtitle = stringResource(R.string.settings_music_exclusions_hint),
                            icon = Icons.Default.FilterList,
                            enabled = credentials != null,
                            showDivider = true,
                            onClick = { showMusicExclusions = true },
                        )
                        SettingsFieldBlock(
                            title = stringResource(R.string.settings_crossfade),
                            subtitle = stringResource(R.string.settings_crossfade_hint),
                            icon = Icons.Default.GraphicEq,
                            showDivider = true,
                        ) {
                            CrossfadeDurationDropdown(
                                selectedSeconds = crossfadeSeconds,
                                onSelected = { seconds ->
                                    crossfadeSeconds = seconds
                                    musicPrefs.setCrossfadeDurationSeconds(seconds)
                                },
                            )
                        }
                        SettingsToggleRow(
                            title = stringResource(R.string.settings_music_lyrics),
                            subtitle = stringResource(R.string.settings_music_lyrics_hint),
                            icon = Icons.Default.Lyrics,
                            checked = lyricsEnabled,
                            onCheckedChange = { enabled ->
                                lyricsEnabled = enabled
                                musicPrefs.setLyricsEnabled(enabled)
                            },
                            showDivider = lyricsEnabled,
                        )
                        if (lyricsEnabled) {
                            SettingsFieldBlock(
                                title = stringResource(R.string.settings_music_lyrics_source),
                                subtitle = stringResource(R.string.settings_music_lyrics_source_hint),
                                icon = Icons.Default.Language,
                            ) {
                                LyricsSourceDropdown(
                                    selected = lyricsSource,
                                    onSelected = { source ->
                                        lyricsSource = source
                                        musicPrefs.setLyricsSource(source)
                                    },
                                )
                            }
                        }
                    }
                    AudioEffectsSettings(
                        preferences = musicPrefs,
                        onChanged = onAudioEffectsChanged,
                    )
                    SettingsHubSection(title = stringResource(R.string.settings_section_library)) {
                        var songTapAction by remember { mutableStateOf(musicPrefs.getSongTapAction()) }
                        SettingsFieldBlock(title = stringResource(R.string.settings_song_tap_action), showDivider = true) {
                            SettingsDropdown(
                                selectedLabel = stringResource(songTapAction.labelRes),
                                options = SongTapAction.entries.map { it.name to stringResource(it.labelRes) },
                                onOptionSelected = {
                                    songTapAction = SongTapAction.valueOf(it)
                                    musicPrefs.setSongTapAction(songTapAction)
                                },
                            )
                        }
                        var perType by remember { mutableStateOf(musicPrefs.remembersLibraryPresentationPerType()) }
                        SettingsToggleRow(
                            title = stringResource(R.string.settings_library_presentation_per_type),
                            checked = perType,
                            onCheckedChange = {
                                perType = it
                                musicPrefs.setRememberLibraryPresentationPerType(it)
                                onMusicLibraryPresentationChanged()
                            },
                            showDivider = true,
                        )
                        SettingsFieldBlock(
                            title = stringResource(R.string.settings_music_default_view),
                            subtitle = stringResource(R.string.settings_music_default_view_hint),
                            icon = Icons.Default.FilterList,
                            showDivider = true,
                        ) {
                            LibraryFilterDropdown(
                                selected = defaultMusicFilter,
                                onSelected = { filter ->
                                    defaultMusicFilter = filter
                                    musicPrefs.setDefaultLibraryFilter(filter)
                                    onMusicDefaultViewChanged()
                                },
                            )
                        }
                        SettingsClickRow(
                            title = stringResource(R.string.settings_music_hidden_genres),
                            subtitle = stringResource(
                                R.string.settings_music_hidden_genres_count,
                                hiddenGenres.size,
                            ),
                            icon = Icons.Default.Category,
                            enabled = credentials != null && !isLoadingGenres && availableGenres.isNotEmpty(),
                            onClick = { showHiddenGenresEditor = true },
                            showDivider = true,
                        )
                        SettingsToggleRow(
                            title = stringResource(R.string.settings_cover_fallback_toggle),
                            subtitle = stringResource(R.string.settings_cover_fallback_toggle_hint),
                            icon = Icons.Default.Image,
                            checked = onlineCoverFallbackEnabled,
                            onCheckedChange = { enabled ->
                                onlineCoverFallbackEnabled = enabled
                                musicPrefs.setOnlineCoverFallbackEnabled(enabled)
                            },
                        )
                    }
                }

                SettingsCategory.Audiobooks -> {
                    if (absCredentials == null) {
                        SettingsEmptyState(
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            title = stringResource(R.string.settings_abs_none),
                            message = stringResource(R.string.settings_audiobooks_hint),
                            actionLabel = stringResource(R.string.settings_abs_add),
                            onAction = { onOpenCategory(SettingsCategory.Servers) },
                        )
                    }
                    if (absCredentials != null) {
                        SettingsHubSection(title = stringResource(R.string.settings_section_library)) {
                            SettingsToggleRow(
                                title = stringResource(R.string.settings_audiobooks_hide_library_pills),
                                subtitle = stringResource(R.string.settings_audiobooks_hide_library_pills_hint),
                                checked = hideLibraryPills,
                                onCheckedChange = { enabled ->
                                    hideLibraryPills = enabled
                                    audiobooksPrefs.setHideLibraryPills(enabled)
                                    onAudiobooksLibraryPillsVisibilityChanged()
                                },
                                showDivider = true,
                            )
                            SettingsToggleRow(
                                title = stringResource(R.string.settings_audiobooks_show_missing_series_books),
                                subtitle = stringResource(R.string.settings_audiobooks_show_missing_series_books_hint),
                                checked = showMissingSeriesBooks,
                                onCheckedChange = { enabled ->
                                    showMissingSeriesBooks = enabled
                                    audiobooksPrefs.setShowMissingSeriesBooks(enabled)
                                },
                                showDivider = true,
                            )
                            if (showMissingSeriesBooks) {
                                SettingsToggleRow(
                                    title = stringResource(R.string.settings_audiobooks_missing_series_source_hardcover),
                                    subtitle = stringResource(R.string.settings_audiobooks_missing_series_source_hardcover_hint),
                                    checked = missingSeriesSourceHardcover,
                                    onCheckedChange = { enabled ->
                                        missingSeriesSourceHardcover = enabled
                                        audiobooksPrefs.setMissingSeriesSourceEnabled(
                                            SeriesLookupSource.Hardcover,
                                            enabled,
                                        )
                                    },
                                    showDivider = true,
                                )
                                SettingsToggleRow(
                                    title = stringResource(R.string.settings_audiobooks_missing_series_source_goodreads),
                                    subtitle = stringResource(R.string.settings_audiobooks_missing_series_source_goodreads_hint),
                                    checked = missingSeriesSourceGoodreads,
                                    onCheckedChange = { enabled ->
                                        missingSeriesSourceGoodreads = enabled
                                        audiobooksPrefs.setMissingSeriesSourceEnabled(
                                            SeriesLookupSource.Goodreads,
                                            enabled,
                                        )
                                    },
                                    showDivider = true,
                                )
                                SettingsToggleRow(
                                    title = stringResource(R.string.settings_audiobooks_missing_series_source_open_library),
                                    subtitle = stringResource(R.string.settings_audiobooks_missing_series_source_open_library_hint),
                                    checked = missingSeriesSourceOpenLibrary,
                                    onCheckedChange = { enabled ->
                                        missingSeriesSourceOpenLibrary = enabled
                                        audiobooksPrefs.setMissingSeriesSourceEnabled(
                                            SeriesLookupSource.OpenLibrary,
                                            enabled,
                                        )
                                    },
                                    showDivider = true,
                                )
                                SettingsToggleRow(
                                    title = stringResource(R.string.settings_audiobooks_missing_series_source_google_books),
                                    subtitle = stringResource(R.string.settings_audiobooks_missing_series_source_google_books_hint),
                                    checked = missingSeriesSourceGoogleBooks,
                                    onCheckedChange = { enabled ->
                                        missingSeriesSourceGoogleBooks = enabled
                                        audiobooksPrefs.setMissingSeriesSourceEnabled(
                                            SeriesLookupSource.GoogleBooks,
                                            enabled,
                                        )
                                    },
                                    showDivider = true,
                                )
                            }
                            var perType by remember { mutableStateOf(audiobooksPrefs.remembersLibraryPresentationPerType()) }
                            SettingsToggleRow(
                                title = stringResource(R.string.settings_library_presentation_per_type),
                                checked = perType,
                                onCheckedChange = {
                                    perType = it
                                    audiobooksPrefs.setRememberLibraryPresentationPerType(it)
                                    onAudiobookLibraryPresentationChanged()
                                },
                                showDivider = true,
                            )
                            val supportsNotCompleted = defaultAudiobooksFilter == null ||
                                defaultAudiobooksFilter == AudiobooksFilter.Books ||
                                defaultAudiobooksFilter == AudiobooksFilter.Series
                            SettingsFieldBlock(
                                title = stringResource(R.string.settings_audiobooks_default_view),
                                subtitle = stringResource(R.string.settings_audiobooks_default_view_hint),
                                icon = Icons.Default.FilterList,
                                showDivider = supportsNotCompleted,
                            ) {
                                AudiobooksFilterDropdown(
                                    selected = defaultAudiobooksFilter,
                                    onSelected = { filter ->
                                        defaultAudiobooksFilter = filter
                                        audiobooksPrefs.setDefaultAudiobooksFilter(filter)
                                        if (
                                            filter != null &&
                                            filter != AudiobooksFilter.Books &&
                                            filter != AudiobooksFilter.Series
                                        ) {
                                            defaultAudiobooksNotCompleted = false
                                            audiobooksPrefs.setDefaultShowOnlyNotCompleted(false)
                                        }
                                        onAudiobooksDefaultViewChanged()
                                    },
                                )
                            }
                            if (supportsNotCompleted) {
                                SettingsToggleRow(
                                    title = stringResource(R.string.settings_audiobooks_default_not_completed),
                                    subtitle = stringResource(R.string.settings_audiobooks_default_not_completed_hint),
                                    checked = defaultAudiobooksNotCompleted,
                                    onCheckedChange = { enabled ->
                                        defaultAudiobooksNotCompleted = enabled
                                        audiobooksPrefs.setDefaultShowOnlyNotCompleted(enabled)
                                        onAudiobooksDefaultViewChanged()
                                    },
                                )
                            }
                        }
                        SettingsHubSection(title = stringResource(R.string.settings_section_playback)) {
                            SettingsFieldBlock(
                                title = stringResource(R.string.settings_audiobook_speed),
                                subtitle = stringResource(R.string.settings_audiobook_speed_hint),
                                icon = Icons.Default.Speed,
                                showDivider = true,
                            ) {
                                PlaybackSpeedDropdown(
                                    selectedSpeed = defaultPlaybackSpeed,
                                    onSelected = { speed ->
                                        defaultPlaybackSpeed = speed
                                        audiobooksPrefs.setDefaultPlaybackSpeed(speed)
                                    },
                                )
                            }
                            SettingsFieldBlock(
                                title = stringResource(R.string.settings_audiobooks_skip_back),
                                showDivider = true,
                            ) {
                                AudiobookSkipIntervalDropdown(selected = audiobookSkipBack, onSelected = { interval ->
                                    audiobookSkipBack = interval
                                    audiobooksPrefs.setSkipIntervalSeconds(forward = false, interval)
                                })
                            }
                            SettingsFieldBlock(
                                title = stringResource(R.string.settings_audiobooks_skip_forward),
                                showDivider = true,
                            ) {
                                AudiobookSkipIntervalDropdown(selected = audiobookSkipForward, onSelected = { interval ->
                                    audiobookSkipForward = interval
                                    audiobooksPrefs.setSkipIntervalSeconds(forward = true, interval)
                                })
                            }
                            SettingsToggleRow(
                                title = stringResource(R.string.settings_audiobooks_ask_progress_conflict),
                                subtitle = stringResource(R.string.settings_audiobooks_ask_progress_conflict_hint),
                                checked = askOnProgressConflict,
                                showDivider = true,
                                onCheckedChange = { enabled ->
                                    askOnProgressConflict = enabled
                                    audiobooksPrefs.setAskOnProgressConflictEnabled(enabled)
                                    // Turning it off resolves any waiting conflicts in favour of the device.
                                    if (!enabled) se.soundnav.app.data.sync.AudiobookProgressSyncWorker.schedule(context)
                                },
                            )
                            SettingsToggleRow(
                                title = stringResource(R.string.settings_audiobooks_continue_other_device),
                                subtitle = stringResource(R.string.settings_audiobooks_continue_other_device_hint),
                                checked = continueFromOtherDevice,
                                onCheckedChange = { enabled ->
                                    continueFromOtherDevice = enabled
                                    audiobooksPrefs.setContinueFromOtherDeviceEnabled(enabled)
                                },
                            )
                        }
                    }
                }
                SettingsCategory.Stats -> {
                    SettingsHubSection(title = stringResource(R.string.settings_section_stats_sources)) {
                        SettingsToggleRow(
                            title = stringResource(R.string.settings_stats_soundnav),
                            subtitle = stringResource(R.string.settings_stats_soundnav_hint),
                            checked = statsSoundnavEnabled,
                            showDivider = true,
                            onCheckedChange = { enabled ->
                                statsSoundnavEnabled = enabled
                                statsPrefs.setSoundnavStatsEnabled(enabled)
                                onStatsChanged()
                            },
                        )
                        SettingsToggleRow(
                            title = stringResource(R.string.settings_stats_audiobooks),
                            subtitle = stringResource(R.string.settings_stats_audiobooks_hint),
                            checked = statsAudiobookEnabled,
                            showDivider = true,
                            onCheckedChange = { enabled ->
                                statsAudiobookEnabled = enabled
                                statsPrefs.setAudiobookStatsEnabled(enabled)
                                onStatsChanged()
                            },
                        )
                        SettingsToggleRow(
                            title = stringResource(R.string.settings_stats_music),
                            subtitle = stringResource(R.string.settings_stats_music_hint),
                            checked = statsMusicEnabled,
                            showDivider = true,
                            onCheckedChange = { enabled ->
                                statsMusicEnabled = enabled
                                statsPrefs.setMusicStatsEnabled(enabled)
                                onStatsChanged()
                            },
                        )
                        SettingsToggleRow(
                            title = stringResource(R.string.settings_stats_recent_sessions),
                            subtitle = stringResource(R.string.settings_stats_recent_sessions_hint),
                            checked = statsRecentSessionsEnabled,
                            enabled = statsAudiobookEnabled,
                            onCheckedChange = { enabled ->
                                statsRecentSessionsEnabled = enabled
                                statsPrefs.setRecentSessionsEnabled(enabled)
                                onStatsChanged()
                            },
                        )
                    }
                    SettingsHubSection(title = stringResource(R.string.settings_section_appearance)) {
                        SettingsFieldBlock(
                            title = stringResource(R.string.settings_stats_chart_theme),
                            subtitle = stringResource(R.string.settings_stats_chart_theme_hint),
                            icon = Icons.Default.Palette,
                        ) {
                            StatsChartThemePicker(
                                selected = statsChartTheme,
                                onSelected = { theme ->
                                    statsChartTheme = theme
                                    appPrefs.setStatsChartTheme(theme)
                                    onStatsChartThemeChanged(theme)
                                },
                            )
                        }
                    }
                }
                SettingsCategory.Downloaded,
                SettingsCategory.DownloadManager,
                -> Unit
                SettingsCategory.Notifications -> {
                    SettingsHubSection(title = stringResource(R.string.settings_section_notifications)) {
                        SettingsToggleRow(
                            title = stringResource(R.string.settings_followed_artist_notifications),
                            subtitle = stringResource(R.string.settings_followed_artist_notifications_hint),
                            icon = Icons.Default.NotificationsActive,
                            checked = followedArtistNotificationsEnabled,
                            onCheckedChange = { enabled ->
                                followedArtistNotificationsEnabled = enabled
                                musicPrefs.setFollowedArtistNotificationsEnabled(enabled)
                                se.soundnav.app.notifications.FollowedArtistReleaseWorker
                                    .rescheduleIfNeeded(context)
                            },
                            showDivider = true,
                        )
                        SettingsToggleRow(
                            title = stringResource(R.string.settings_followed_author_notifications),
                            subtitle = stringResource(R.string.settings_followed_author_notifications_hint),
                            icon = Icons.Default.NotificationsActive,
                            checked = followedAuthorNotificationsEnabled,
                            onCheckedChange = { enabled ->
                                followedAuthorNotificationsEnabled = enabled
                                audiobooksPrefs.setFollowedAuthorNotificationsEnabled(enabled)
                                se.soundnav.app.notifications.FollowedAuthorReleaseWorker
                                    .rescheduleIfNeeded(context)
                            },
                        )
                    }
                    SettingsHubGroup {
                        SettingsClickRow(
                            title = stringResource(R.string.settings_notifications_history),
                            subtitle = stringResource(
                                R.string.settings_notifications_history_count,
                                savedNotifications.size,
                            ),
                            icon = Icons.Default.NotificationsActive,
                            onClick = onOpenNotificationInbox,
                        )
                    }
                }
                SettingsCategory.Changelog -> {
                    SettingsHubSection(title = stringResource(R.string.settings_section_whats_new)) {
                        SettingsGroupContent {
                            Text(
                                text = stringResource(R.string.settings_changelog_intro),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        val entries = listOf(
                            R.string.changelog_v15000_title to R.string.changelog_v15000_body,
                            R.string.changelog_v14290_title to R.string.changelog_v14290_body,
                            R.string.changelog_v14280_title to R.string.changelog_v14280_body,
                            R.string.changelog_v14270_title to R.string.changelog_v14270_body,
                            R.string.changelog_v14260_title to R.string.changelog_v14260_body,
                            R.string.changelog_v14250_title to R.string.changelog_v14250_body,
                            R.string.changelog_v14240_title to R.string.changelog_v14240_body,
                            R.string.changelog_v14230_title to R.string.changelog_v14230_body,
                            R.string.changelog_v14220_title to R.string.changelog_v14220_body,
                            R.string.changelog_v14210_title to R.string.changelog_v14210_body,
                            R.string.changelog_v14200_title to R.string.changelog_v14200_body,
                            R.string.changelog_v14190_title to R.string.changelog_v14190_body,
                            R.string.changelog_v14180_title to R.string.changelog_v14180_body,
                            R.string.changelog_v14170_title to R.string.changelog_v14170_body,
                            R.string.changelog_v14160_title to R.string.changelog_v14160_body,
                            R.string.changelog_v14150_title to R.string.changelog_v14150_body,
                            R.string.changelog_v14140_title to R.string.changelog_v14140_body,
                            R.string.changelog_v14130_title to R.string.changelog_v14130_body,
                            R.string.changelog_v14120_title to R.string.changelog_v14120_body,
                            R.string.changelog_v14110_title to R.string.changelog_v14110_body,
                            R.string.changelog_v14100_title to R.string.changelog_v14100_body,
                            R.string.changelog_v1490_title to R.string.changelog_v1490_body,
                            R.string.changelog_v1480_title to R.string.changelog_v1480_body,
                            R.string.changelog_v1470_title to R.string.changelog_v1470_body,
                            R.string.changelog_v1460_title to R.string.changelog_v1460_body,
                            R.string.changelog_v1450_title to R.string.changelog_v1450_body,
                            R.string.changelog_v1440_title to R.string.changelog_v1440_body,
                            R.string.changelog_v1430_title to R.string.changelog_v1430_body,
                            R.string.changelog_v1420_title to R.string.changelog_v1420_body,
                            R.string.changelog_v1410_title to R.string.changelog_v1410_body,
                            R.string.changelog_v1400_title to R.string.changelog_v1400_body,
                            R.string.changelog_v1390_title to R.string.changelog_v1390_body,
                            R.string.changelog_v1380_title to R.string.changelog_v1380_body,
                            R.string.changelog_v1370_title to R.string.changelog_v1370_body,
                            R.string.changelog_v1360_title to R.string.changelog_v1360_body,
                            R.string.changelog_v1350_title to R.string.changelog_v1350_body,
                            R.string.changelog_v1340_title to R.string.changelog_v1340_body,
                            R.string.changelog_v1330_title to R.string.changelog_v1330_body,
                            R.string.changelog_v1320_title to R.string.changelog_v1320_body,
                            R.string.changelog_v1310_title to R.string.changelog_v1310_body,
                            R.string.changelog_v1300_title to R.string.changelog_v1300_body,
                            R.string.changelog_v1200_title to R.string.changelog_v1200_body,
                            R.string.changelog_v1100_title to R.string.changelog_v1100_body,
                        )
                        entries.forEachIndexed { index, (titleRes, bodyRes) ->
                            SettingsFieldBlock(
                                title = stringResource(titleRes),
                                subtitle = stringResource(bodyRes),
                                showDivider = index != entries.lastIndex,
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDataClear?.let { (label, action) ->
        AlertDialog(
            onDismissRequest = { pendingDataClear = null },
            title = { Text(label) },
            text = { Text(stringResource(R.string.settings_data_clear_hint)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDataClear = null
                        action()
                    },
                ) {
                    Text(text = label, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDataClear = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    if (showAppearanceResetConfirm) {
        AlertDialog(
            onDismissRequest = { showAppearanceResetConfirm = false },
            title = { Text(stringResource(R.string.settings_appearance_reset_defaults)) },
            text = { Text(stringResource(R.string.settings_appearance_reset_defaults_hint)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showAppearanceResetConfirm = false
                        appPrefs.resetAppearance()
                        applyAppearancePreferences()
                        toastScope.launch {
                            toastHostState.showSuccess(
                                context.getString(R.string.settings_appearance_reset_defaults_done),
                            )
                        }
                    },
                ) {
                    Text(
                        text = stringResource(R.string.settings_appearance_reset_defaults),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showAppearanceResetConfirm = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    if (showSleepTimerDialog) {
        SleepTimerDialog(
            selectedMinutes = sleepTimerMinutes,
            chapterActive = chapterSleepTarget != null,
            onSelectChapter = onSleepAtChapterEnd?.let { select ->
                {
                    sleepTimerMinutes = null
                    showSleepTimerDialog = false
                    select()
                }
            },
            onDismiss = { showSleepTimerDialog = false },
            onSelect = { minutes ->
                if (minutes == null) {
                    sleepTimerPrefs.clearTimer()
                } else {
                    sleepTimerPrefs.setTimer(minutes)
                }
                sleepTimerMinutes = minutes
                showSleepTimerDialog = false
                onSleepTimerChanged()
            },
        )
    }

    if (showServerEditor) {
        ServerEditorDialog(
            initial = credentials,
            isSaving = isSaving,
            errorMessage = serverError,
            onDismiss = {
                if (!isSaving) {
                    showServerEditor = false
                    serverError = null
                }
            },
            onSave = { name, internalUrl, externalUrl, username, password ->
                scope.launch {
                    isSaving = true
                    serverError = null
                    try {
                        val passwordToUse = password.ifBlank {
                            credentials?.password.orEmpty()
                        }
                        if (username.isBlank() || passwordToUse.isBlank()) {
                            serverError = context.getString(R.string.settings_server_required)
                            isSaving = false
                            return@launch
                        }
                        val primaryUrl = resolvePrimaryServerUrl(
                            internalUrl = internalUrl,
                            externalUrl = externalUrl,
                            fallbackUrl = credentials?.serverUrl,
                        )
                        if (primaryUrl == null) {
                            serverError = context.getString(R.string.settings_server_url_required)
                            isSaving = false
                            return@launch
                        }
                        withContext(Dispatchers.IO) {
                            repository.ping(primaryUrl, username, passwordToUse)
                            credentialsStore.saveCredentials(
                                serverUrl = primaryUrl,
                                username = username,
                                password = passwordToUse,
                                serverName = name.ifBlank { null },
                                internalUrl = internalUrl.ifBlank { null },
                                externalUrl = externalUrl.ifBlank { null },
                            )
                            repository.invalidateCache()
                        }
                        credentials = credentialsStore.getCredentials()
                        if (!musicPrefs.isTabEnabled()) {
                            musicPrefs.setTabEnabled(true)
                            musicTabEnabled = true
                        }
                        isSaving = false
                        showServerEditor = false
                        toastScope.launch { toastHostState.showSuccess(context.getString(R.string.settings_server_connected)) }
                        statusMessage = null
                        onServerChanged()
                        onMusicChanged()
                    } catch (e: Exception) {
                        isSaving = false
                        serverError = context.getString(R.string.settings_server_failed)
                        toastScope.launch { toastHostState.showWarning(context.getString(R.string.settings_server_failed)) }
                    }
                }
            },
        )
    }

    if (showRemoveConfirm) {
        AlertDialog(
            onDismissRequest = { showRemoveConfirm = false },
            title = { Text(stringResource(R.string.settings_server_remove_title)) },
            text = { Text(stringResource(R.string.settings_server_remove_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        credentialsStore.clearCredentials()
                        repository.invalidateCache()
                        credentials = null
                        showRemoveConfirm = false
                        statusMessage = null
                        onServerChanged()
                        onMusicChanged()
                    },
                ) {
                    Text(stringResource(R.string.settings_server_remove))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveConfirm = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    if (showAbsEditor) {
        ServerEditorDialog(
            initial = absCredentials?.let {
                ServerCredentials(
                    serverUrl = it.serverUrl,
                    username = it.username,
                    password = it.password,
                    serverName = it.serverName,
                    internalUrl = it.internalUrl,
                    externalUrl = it.externalUrl,
                )
            },
            isSaving = isAbsSaving,
            errorMessage = absError,
            titleRes = R.string.settings_abs_editor_title,
            onDismiss = {
                if (!isAbsSaving) {
                    showAbsEditor = false
                    absError = null
                }
            },
            onSave = { name, internalUrl, externalUrl, username, password ->
                scope.launch {
                    isAbsSaving = true
                    absError = null
                    try {
                        val passwordToUse = password.ifBlank {
                            absCredentials?.password.orEmpty()
                        }
                        if (username.isBlank() || passwordToUse.isBlank()) {
                            absError = context.getString(R.string.settings_server_required)
                            isAbsSaving = false
                            return@launch
                        }
                        val primaryUrl = resolvePrimaryServerUrl(
                            internalUrl = internalUrl,
                            externalUrl = externalUrl,
                            fallbackUrl = absCredentials?.serverUrl,
                        )
                        if (primaryUrl == null) {
                            absError = context.getString(R.string.settings_server_url_required)
                            isAbsSaving = false
                            return@launch
                        }
                        withContext(Dispatchers.IO) {
                            absRepository.loginAndSave(primaryUrl, username, passwordToUse)
                            val saved = absCredentialsStore.getCredentials()
                            if (saved != null) {
                                absCredentialsStore.saveCredentials(
                                    serverUrl = saved.serverUrl,
                                    username = saved.username,
                                    password = saved.password,
                                    token = saved.token,
                                    libraryId = saved.libraryId,
                                    serverName = name.ifBlank { null },
                                    internalUrl = internalUrl.ifBlank { null },
                                    externalUrl = externalUrl.ifBlank { null },
                                )
                            }
                        }
                        absCredentials = absCredentialsStore.getCredentials()
                        if (!audiobooksPrefs.isTabEnabled()) {
                            audiobooksPrefs.setTabEnabled(true)
                            audiobooksTabEnabled = true
                        }
                        isAbsSaving = false
                        showAbsEditor = false
                        toastScope.launch { toastHostState.showSuccess(context.getString(R.string.settings_abs_saved)) }
                        absStatusMessage = null
                        onAudiobooksChanged()
                    } catch (e: Exception) {
                        isAbsSaving = false
                        absError = context.getString(R.string.settings_server_failed)
                        toastScope.launch { toastHostState.showWarning(context.getString(R.string.settings_server_failed)) }
                    }
                }
            },
        )
    }

    if (showAbsRemoveConfirm) {
        AlertDialog(
            onDismissRequest = { showAbsRemoveConfirm = false },
            title = { Text(stringResource(R.string.settings_abs_remove_title)) },
            text = { Text(stringResource(R.string.settings_abs_remove_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        absCredentialsStore.clearCredentials()
                        absCredentials = null
                        showAbsRemoveConfirm = false
                        absStatusMessage = null
                        onAudiobooksChanged()
                    },
                ) {
                    Text(stringResource(R.string.settings_abs_remove))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAbsRemoveConfirm = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    if (showMusicExclusions) {
        MusicExclusionsDialog(container = container, onDismiss = { showMusicExclusions = false })
    }

    if (showHiddenGenresEditor) {
        HiddenGenresDialog(
            genres = availableGenres,
            hiddenGenres = hiddenGenres,
            onDismiss = { showHiddenGenresEditor = false },
            onToggleGenre = { genre, hidden ->
                val key = genre.trim().lowercase()
                val updated = hiddenGenres.toMutableSet().apply {
                    if (hidden) add(key) else remove(key)
                }
                hiddenGenres = updated
                musicPrefs.setHiddenGenres(updated)
                onMusicChanged()
            },
            onClearAll = {
                hiddenGenres = emptySet()
                musicPrefs.setHiddenGenres(emptySet())
                onMusicChanged()
            },
        )
    }
}

@Composable
private fun ServerSettingsCard(
    title: String,
    hint: String,
    serverUrl: String?,
    signedInAs: String?,
    emptyMessage: String,
    primaryAction: () -> Unit,
    primaryLabel: String,
    removeAction: (() -> Unit)?,
    removeLabel: String,
    statusMessage: String?,
    icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Default.Link,
    /** Extra settings shown between the header and the actions (e.g. the ABS library). */
    extraContent: (@Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit)? = null,
) {
    val connected = serverUrl != null && signedInAs != null
    val statusColor = if (connected) SettingsTileColors.Green else SettingsTileColors.Slate
    SettingsHubSection(title = title) {
        // Header: colour strip with the server icon, address / user, and a status pill.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(androidx.compose.foundation.layout.IntrinsicSize.Min)
                .heightIn(min = 76.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsColorStrip(icon = icon, color = statusColor)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = SoundnavSpacing.Md, vertical = 12.dp),
            ) {
                Text(
                    text = if (connected) serverUrl.orEmpty().substringAfter("://").trimEnd('/') else emptyMessage,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (connected) {
                        stringResource(R.string.settings_server_user, signedInAs.orEmpty())
                    } else {
                        hint
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
            }
            Text(
                text = stringResource(
                    if (connected) R.string.settings_status_connected else R.string.settings_status_not_connected,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = if (connected) statusColor else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier
                    .padding(end = SoundnavSpacing.Md)
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(50))
                    .background(statusColor.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 3.dp),
            )
        }
        SettingsItemDivider()
        extraContent?.invoke(this)
        SettingsClickRow(
            title = primaryLabel,
            subtitle = if (connected) null else hint,
            icon = if (connected) Icons.Default.Edit else Icons.Default.Add,
            onClick = primaryAction,
            showDivider = removeAction != null || statusMessage != null,
        )
        removeAction?.let { remove ->
            SettingsClickRow(
                title = removeLabel,
                icon = Icons.Default.DeleteForever,
                showChevron = false,
                destructive = true,
                onClick = remove,
                showDivider = statusMessage != null,
            )
        }
        statusMessage?.let { message ->
            SettingsGroupContent {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoundnavPurpleLight,
                )
            }
        }
    }
}

@Composable
private fun SleepTimerModeOption(
    label: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(selectedColor = SoundnavPurpleLight),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(text = label, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}


@Composable
private fun HiddenGenresDialog(
    genres: List<Genre>,
    hiddenGenres: Set<String>,
    onDismiss: () -> Unit,
    onToggleGenre: (genre: String, hidden: Boolean) -> Unit,
    onClearAll: () -> Unit,
) {
    val sortedGenres = genres
        .filter { it.value.isNotBlank() }
        .sortedBy { it.value.lowercase() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_music_hidden_genres)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                sortedGenres.forEach { genre ->
                    val key = genre.value.trim().lowercase()
                    val checked = key in hiddenGenres
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleGenre(genre.value, !checked) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        androidx.compose.material3.Checkbox(
                            checked = checked,
                            onCheckedChange = { onToggleGenre(genre.value, it) },
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = genre.value,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = genre.songCount.toString(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onClearAll, enabled = hiddenGenres.isNotEmpty()) {
                Text(stringResource(R.string.settings_music_hidden_genres_clear))
            }
        },
    )
}

@Composable
private fun ServerEditorDialog(
    initial: ServerCredentials?,
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (
        serverName: String,
        internalUrl: String,
        externalUrl: String,
        username: String,
        password: String,
    ) -> Unit,
    titleRes: Int? = null,
) {
    var serverName by remember(initial) { mutableStateOf(initial?.serverName.orEmpty()) }
    var internalUrl by remember(initial) {
        mutableStateOf(
            initial?.internalUrl.orEmpty().ifBlank {
                if (initial?.externalUrl.isNullOrBlank()) initial?.serverUrl.orEmpty() else ""
            },
        )
    }
    var externalUrl by remember(initial) { mutableStateOf(initial?.externalUrl.orEmpty()) }
    var username by remember(initial) { mutableStateOf(initial?.username.orEmpty()) }
    var password by remember(initial) { mutableStateOf("") }
    val editing = initial != null
    val scrollState = rememberScrollState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    titleRes ?: if (editing) {
                        R.string.settings_server_change
                    } else {
                        R.string.settings_server_add
                    },
                ),
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(scrollState)) {
                OutlinedTextField(
                    value = serverName,
                    onValueChange = { serverName = it },
                    label = { Text(stringResource(R.string.settings_server_name)) },
                    placeholder = { Text(stringResource(R.string.settings_server)) },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = internalUrl,
                    onValueChange = { internalUrl = it },
                    label = { Text(stringResource(R.string.settings_server_url_internal)) },
                    placeholder = { Text("http://192.168.1.10:4533") },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = externalUrl,
                    onValueChange = { externalUrl = it },
                    label = { Text(stringResource(R.string.settings_server_url_external)) },
                    placeholder = { Text("https://music.example.com") },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text(stringResource(R.string.settings_server_username)) },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = {
                        Text(
                            stringResource(
                                if (editing) {
                                    R.string.settings_server_password_keep
                                } else {
                                    R.string.settings_server_password
                                },
                            ),
                        )
                    },
                    singleLine = true,
                    enabled = !isSaving,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
                errorMessage?.let {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = it, color = MaterialTheme.colorScheme.error)
                }
                if (isSaving) {
                    Spacer(modifier = Modifier.height(12.dp))
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        color = SoundnavPurpleLight,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        serverName.trim(),
                        internalUrl.trim(),
                        externalUrl.trim(),
                        username.trim(),
                        password,
                    )
                },
                enabled = !isSaving,
            ) {
                Text(stringResource(R.string.settings_server_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text(stringResource(R.string.common_cancel))
            }
        },
    )
}

@Composable
private fun CastServerUrlPreferenceDropdown(
    selected: CastServerUrlPreference,
    onSelected: (CastServerUrlPreference) -> Unit,
) {
    val options = CastServerUrlPreference.entries
    val labels = mapOf(
        CastServerUrlPreference.INTERNAL to stringResource(R.string.settings_cast_server_url_internal),
        CastServerUrlPreference.EXTERNAL to stringResource(R.string.settings_cast_server_url_external),
    )
    SettingsDropdown(
        selectedLabel = labels.getValue(selected),
        options = options.map { preference -> preference.storageValue to labels.getValue(preference) },
        onOptionSelected = { value ->
            onSelected(CastServerUrlPreference.fromStorage(value))
        },
    )
}

@Composable
private fun LanguageDropdown(
    selected: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
) {
    val languages = AppLanguage.pickerEntries()
    SettingsDropdown(
        selectedLabel = stringResource(selected.labelRes),
        options = languages.map { language ->
            language.storageValue to stringResource(language.labelRes)
        },
        onOptionSelected = { value ->
            onLanguageSelected(AppLanguage.fromStorage(value))
        },
    )
}

@Composable
private fun ThemeModeDropdown(
    selected: SoundnavThemeMode,
    onSelected: (SoundnavThemeMode) -> Unit,
) {
    val options = listOf(
        SoundnavThemeMode.SYSTEM to stringResource(R.string.settings_theme_system),
        SoundnavThemeMode.DARK to stringResource(R.string.settings_theme_dark),
        SoundnavThemeMode.LIGHT to stringResource(R.string.settings_theme_light),
        SoundnavThemeMode.AMOLED to stringResource(R.string.settings_theme_amoled),
    )
    SettingsDropdown(
        selectedLabel = options.first { it.first == selected }.second,
        options = options.map { (mode, label) -> mode.storageValue to label },
        onOptionSelected = { value -> onSelected(SoundnavThemeMode.fromStorage(value)) },
    )
}

@Composable
private fun SleepRewindDropdown(
    selectedMinutes: Int,
    onSelected: (Int) -> Unit,
) {
    val options = listOf(0, 1, 3, 5, 10)
    val labels = options.associateWith { minutes ->
        if (minutes == 0) {
            stringResource(R.string.settings_sleep_rewind_off)
        } else {
            stringResource(R.string.settings_sleep_rewind_minutes, minutes)
        }
    }
    SettingsDropdown(
        selectedLabel = labels.getValue(selectedMinutes),
        options = options.map { minutes -> minutes.toString() to labels.getValue(minutes) },
        onOptionSelected = { value -> onSelected(value.toInt()) },
    )
}

@Composable
private fun StreamBitrateDropdown(
    selectedKbps: Int,
    onSelected: (Int) -> Unit,
) {
    val options = listOf(0, 320, 192, 128)
    val labels = mapOf(
        0 to stringResource(R.string.settings_stream_bitrate_original),
        320 to stringResource(R.string.settings_stream_bitrate_kbps, 320),
        192 to stringResource(R.string.settings_stream_bitrate_kbps, 192),
        128 to stringResource(R.string.settings_stream_bitrate_kbps, 128),
    )
    SettingsDropdown(
        selectedLabel = labels.getValue(selectedKbps),
        options = options.map { kbps -> kbps.toString() to labels.getValue(kbps) },
        onOptionSelected = { value -> onSelected(value.toInt()) },
    )
}

@Composable
private fun CrossfadeDurationDropdown(
    selectedSeconds: Int,
    onSelected: (Int) -> Unit,
) {
    val options = listOf(0, 3, 5, 8, 12)
    val labels = options.associateWith { seconds ->
        if (seconds == 0) {
            stringResource(R.string.settings_crossfade_off)
        } else {
            stringResource(R.string.settings_crossfade_seconds, seconds)
        }
    }
    SettingsDropdown(
        selectedLabel = labels.getValue(selectedSeconds),
        options = options.map { seconds -> seconds.toString() to labels.getValue(seconds) },
        onOptionSelected = { value -> onSelected(value.toInt()) },
    )
}

@Composable
private fun LyricsSourceDropdown(
    selected: LyricsSource,
    onSelected: (LyricsSource) -> Unit,
) {
    val options = listOf(
        LyricsSource.SERVER to stringResource(R.string.settings_music_lyrics_source_server),
        LyricsSource.LRCLIB to stringResource(R.string.settings_music_lyrics_source_lrclib),
    )
    SettingsDropdown(
        selectedLabel = options.first { it.first == selected }.second,
        options = options.map { (source, label) -> source.storageValue to label },
        onOptionSelected = { value ->
            onSelected(LyricsSource.fromStorage(value))
        },
    )
}

@Composable
private fun AbsLibraryDropdown(
    libraries: List<AbsLibrary>,
    selectedLibraryId: String?,
    onSelected: (String) -> Unit,
) {
    val selectedName = libraries.firstOrNull { it.id == selectedLibraryId }?.name
        ?: stringResource(R.string.settings_abs_library_none)
    SettingsDropdown(
        selectedLabel = selectedName,
        options = libraries.map { it.id to it.name },
        onOptionSelected = onSelected,
    )
}

@Composable
private fun LibraryFilterDropdown(
    selected: LibraryFilter?,
    onSelected: (LibraryFilter?) -> Unit,
) {
    val options = buildList {
        add(null to stringResource(R.string.settings_default_view_all))
        LibraryFilter.entries.forEach { filter ->
            add(filter to libraryFilterLabel(filter))
        }
    }
    SettingsDropdown(
        selectedLabel = libraryFilterLabel(selected),
        options = options.map { (filter, label) ->
            (filter?.storageValue ?: "") to label
        },
        onOptionSelected = { value ->
            onSelected(LibraryFilter.fromStorage(value.ifEmpty { null }))
        },
    )
}

@Composable
private fun libraryFilterLabel(filter: LibraryFilter?): String {
    return when (filter) {
        null -> stringResource(R.string.settings_default_view_all)
        LibraryFilter.Playlists -> stringResource(R.string.library_filter_playlists)
        LibraryFilter.Songs -> stringResource(R.string.library_filter_songs)
        LibraryFilter.Albums -> stringResource(R.string.library_filter_albums)
        LibraryFilter.Artists -> stringResource(R.string.library_filter_artists)
    }
}

@Composable
private fun AudiobooksFilterDropdown(
    selected: AudiobooksFilter?,
    onSelected: (AudiobooksFilter?) -> Unit,
) {
    val options = buildList {
        add(null to stringResource(R.string.settings_default_view_all))
        AudiobooksFilter.entries.forEach { filter ->
            add(filter to audiobooksFilterLabel(filter))
        }
    }
    SettingsDropdown(
        selectedLabel = audiobooksFilterLabel(selected),
        options = options.map { (filter, label) ->
            (filter?.storageValue ?: "") to label
        },
        onOptionSelected = { value ->
            onSelected(AudiobooksFilter.fromStorage(value.ifEmpty { null }))
        },
    )
}

@Composable
private fun audiobooksFilterLabel(filter: AudiobooksFilter?): String {
    return when (filter) {
        null -> stringResource(R.string.settings_default_view_all)
        AudiobooksFilter.Books -> stringResource(R.string.audiobooks_filter_books)
        AudiobooksFilter.Series -> stringResource(R.string.audiobooks_filter_series)
        AudiobooksFilter.Collections -> stringResource(R.string.audiobooks_filter_collections)
        AudiobooksFilter.Authors -> stringResource(R.string.audiobooks_filter_authors)
    }
}

@Composable
private fun AudiobookSkipIntervalDropdown(
    selected: AudiobookSkipIntervalSeconds,
    onSelected: (AudiobookSkipIntervalSeconds) -> Unit,
) {
    val options = AudiobookSkipIntervalSeconds.entries
    val labels = options.associateWith { interval ->
        stringResource(R.string.settings_audiobooks_skip_interval_value, interval.seconds)
    }
    SettingsDropdown(
        selectedLabel = labels.getValue(selected),
        options = options.map { interval -> interval.storageValue to labels.getValue(interval) },
        onOptionSelected = { value -> onSelected(AudiobookSkipIntervalSeconds.fromStorage(value)) },
    )
}

@Composable
private fun PlaybackSpeedDropdown(
    selectedSpeed: Float,
    onSelected: (Float) -> Unit,
) {
    val speeds = listOf(0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)
    val labels = speeds.associateWith { speed ->
        stringResource(R.string.settings_audiobook_speed_value, speed)
    }
    val selectedLabel = labels.entries.firstOrNull { kotlin.math.abs(it.key - selectedSpeed) < 0.01f }?.value
        ?: stringResource(R.string.settings_audiobook_speed_value, selectedSpeed)
    SettingsDropdown(
        selectedLabel = selectedLabel,
        options = speeds.map { speed -> speed.toString() to labels.getValue(speed) },
        onOptionSelected = { value -> onSelected(value.toFloat()) },
    )
}

@Composable
private fun OrientationLockDropdown(
    selected: ScreenOrientationLock,
    onSelected: (ScreenOrientationLock) -> Unit,
) {
    val options = listOf(
        ScreenOrientationLock.SYSTEM to stringResource(R.string.settings_orientation_system),
        ScreenOrientationLock.PORTRAIT to stringResource(R.string.settings_orientation_portrait),
        ScreenOrientationLock.LANDSCAPE to stringResource(R.string.settings_orientation_landscape),
    )
    SettingsDropdown(
        selectedLabel = options.first { it.first == selected }.second,
        options = options.map { (mode, label) -> mode.storageValue to label },
        onOptionSelected = { value -> onSelected(ScreenOrientationLock.fromStorage(value)) },
    )
}

@Composable
private fun BottomNavOpacitySlider(
    selected: BottomNavOpacityLevel,
    onSelected: (BottomNavOpacityLevel) -> Unit,
) {
    val levels = BottomNavOpacityLevel.entries
    val labels = mapOf(
        BottomNavOpacityLevel.OFF to stringResource(R.string.settings_bottom_nav_opacity_off),
        BottomNavOpacityLevel.LIGHT to stringResource(R.string.settings_bottom_nav_opacity_light),
        BottomNavOpacityLevel.MEDIUM to stringResource(R.string.settings_bottom_nav_opacity_medium),
        BottomNavOpacityLevel.HEAVY to stringResource(R.string.settings_bottom_nav_opacity_heavy),
    )
    DiscreteSettingsSlider(
        levels = levels,
        selected = selected,
        labels = labels,
        onSelected = onSelected,
    )
}

@Composable
private fun LibraryDensitySlider(
    selected: LibraryDensityLevel,
    onSelected: (LibraryDensityLevel) -> Unit,
) {
    val levels = LibraryDensityLevel.entries
    val labels = mapOf(
        LibraryDensityLevel.COMFORTABLE to stringResource(R.string.settings_library_density_comfortable),
        LibraryDensityLevel.DEFAULT to stringResource(R.string.settings_library_density_default),
        LibraryDensityLevel.COMPACT to stringResource(R.string.settings_library_density_compact),
    )
    DiscreteSettingsSlider(
        levels = levels,
        selected = selected,
        labels = labels,
        onSelected = onSelected,
    )
}

@Composable
private fun MotionIntensityDropdown(
    selected: MotionIntensityLevel,
    onSelected: (MotionIntensityLevel) -> Unit,
) {
    val labels = mapOf(
        MotionIntensityLevel.OFF to stringResource(R.string.appearance_motion_off),
        MotionIntensityLevel.SYSTEM to stringResource(R.string.appearance_motion_system),
        MotionIntensityLevel.REDUCED to stringResource(R.string.settings_motion_intensity_reduced),
        MotionIntensityLevel.NORMAL to stringResource(R.string.settings_motion_intensity_normal),
        MotionIntensityLevel.PLAYFUL to stringResource(R.string.settings_motion_intensity_playful),
    )
    SettingsDropdown(
        selectedLabel = labels.getValue(selected),
        options = labels.map { (level, label) -> level.storageValue to label },
        onOptionSelected = { onSelected(MotionIntensityLevel.fromStorage(it)) },
    )
}

@Composable
private fun FullPlayerLookPicker(
    selected: FullPlayerLookPreset,
    onSelected: (FullPlayerLookPreset) -> Unit,
) {
    val levels = FullPlayerLookPreset.entries
    val labels = mapOf(
        FullPlayerLookPreset.DEFAULT to stringResource(R.string.settings_full_player_look_default),
        FullPlayerLookPreset.VIVID to stringResource(R.string.settings_full_player_look_vivid),
        FullPlayerLookPreset.MINIMAL to stringResource(R.string.settings_full_player_look_minimal),
    )
    DiscreteSettingsSlider(
        levels = levels,
        selected = selected,
        labels = labels,
        onSelected = onSelected,
    )
}

@Composable
private fun PlayerColorModePicker(
    selected: PlayerColorMode,
    onSelected: (PlayerColorMode) -> Unit,
) {
    val levels = listOf(
        PlayerColorMode.FROM_COVER,
        PlayerColorMode.ACCENT,
        PlayerColorMode.SOLID,
    )
    val labels = mapOf(
        PlayerColorMode.FROM_COVER to stringResource(R.string.settings_player_color_from_cover),
        PlayerColorMode.ACCENT to stringResource(R.string.settings_player_color_accent),
        PlayerColorMode.SOLID to stringResource(R.string.settings_player_color_solid),
    )
    DiscreteSettingsSlider(
        levels = levels,
        selected = selected,
        labels = labels,
        onSelected = onSelected,
    )
}

@Composable
private fun MiniPlayerPlayButtonStylePicker(
    selected: MiniPlayerPlayButtonStyle,
    onSelected: (MiniPlayerPlayButtonStyle) -> Unit,
) {
    val levels = listOf(
        MiniPlayerPlayButtonStyle.SQUARE,
        MiniPlayerPlayButtonStyle.ROUND,
        MiniPlayerPlayButtonStyle.TRANSPARENT,
    )
    val labels = mapOf(
        MiniPlayerPlayButtonStyle.SQUARE to stringResource(R.string.settings_mini_player_play_button_square),
        MiniPlayerPlayButtonStyle.ROUND to stringResource(R.string.settings_mini_player_play_button_round),
        MiniPlayerPlayButtonStyle.TRANSPARENT to stringResource(R.string.settings_mini_player_play_button_transparent),
    )
    DiscreteSettingsSlider(
        levels = levels,
        selected = selected,
        labels = labels,
        onSelected = onSelected,
    )
}

@Composable
private fun CoverCornerStyleSlider(
    selected: CoverCornerStyle,
    onSelected: (CoverCornerStyle) -> Unit,
) {
    val levels = listOf(
        CoverCornerStyle.SHARP,
        CoverCornerStyle.SOFT,
        CoverCornerStyle.ROUND,
    )
    val labels = mapOf(
        CoverCornerStyle.SHARP to stringResource(R.string.settings_cover_corner_sharp),
        CoverCornerStyle.SOFT to stringResource(R.string.settings_cover_corner_soft),
        CoverCornerStyle.ROUND to stringResource(R.string.settings_cover_corner_round),
    )
    DiscreteSettingsSlider(
        levels = levels,
        selected = selected,
        labels = labels,
        onSelected = onSelected,
    )
}

@Composable
private fun BottomNavLabelModePicker(
    selected: BottomNavLabelMode,
    onSelected: (BottomNavLabelMode) -> Unit,
) {
    val options = listOf(
        BottomNavLabelMode.LABELS to stringResource(R.string.settings_bottom_nav_labels_show),
        BottomNavLabelMode.ICONS_ONLY to stringResource(R.string.settings_bottom_nav_labels_icons_only),
    )
    SettingsDropdown(
        selectedLabel = options.first { it.first == selected }.second,
        options = options.map { (mode, label) -> mode.storageValue to label },
        onOptionSelected = { value ->
            onSelected(BottomNavLabelMode.fromStorage(value))
        },
    )
}

@Composable
private fun BottomNavSelectionStylePicker(
    selected: BottomNavSelectionStyle,
    onSelected: (BottomNavSelectionStyle) -> Unit,
) {
    val options = listOf(
        BottomNavSelectionStyle.FILLED_PILL to
            stringResource(R.string.settings_bottom_nav_selection_filled_pill),
        BottomNavSelectionStyle.UNDERLINE to
            stringResource(R.string.settings_bottom_nav_selection_underline),
        BottomNavSelectionStyle.ACCENT_GLOW to
            stringResource(R.string.settings_bottom_nav_selection_accent_glow),
        BottomNavSelectionStyle.ICON_TINT to
            stringResource(R.string.settings_bottom_nav_selection_icon_tint),
    )
    SettingsDropdown(
        selectedLabel = options.first { it.first == selected }.second,
        options = options.map { (style, label) -> style.storageValue to label },
        onOptionSelected = { value ->
            onSelected(BottomNavSelectionStyle.fromStorage(value))
        },
    )
}

@Composable
private fun ArtworkTreatmentPicker(
    selected: ArtworkTreatment,
    onSelected: (ArtworkTreatment) -> Unit,
) {
    val options = listOf(
        ArtworkTreatment.FLAT to stringResource(R.string.settings_artwork_treatment_flat),
        ArtworkTreatment.SOFT_SHADOW to
            stringResource(R.string.settings_artwork_treatment_soft_shadow),
        ArtworkTreatment.ACCENT_GLOW to
            stringResource(R.string.settings_artwork_treatment_accent_glow),
        ArtworkTreatment.AMBIENT_HALO to
            stringResource(R.string.settings_artwork_treatment_ambient_halo),
    )
    SettingsDropdown(
        selectedLabel = options.first { it.first == selected }.second,
        options = options.map { (treatment, label) -> treatment.storageValue to label },
        onOptionSelected = { value ->
            onSelected(ArtworkTreatment.fromStorage(value))
        },
    )
}

@Composable
private fun NowPlayingIndicatorStylePicker(
    selected: NowPlayingIndicatorStyle,
    onSelected: (NowPlayingIndicatorStyle) -> Unit,
) {
    val options = listOf(
        NowPlayingIndicatorStyle.ANIMATED_BARS to
            stringResource(R.string.settings_now_playing_indicator_animated_bars),
        NowPlayingIndicatorStyle.PULSING_DOT to
            stringResource(R.string.settings_now_playing_indicator_pulsing_dot),
        NowPlayingIndicatorStyle.STATIC_DOT to
            stringResource(R.string.settings_now_playing_indicator_static_dot),
        NowPlayingIndicatorStyle.COVER_BORDER to
            stringResource(R.string.settings_now_playing_indicator_cover_border),
    )
    SettingsDropdown(
        selectedLabel = options.first { it.first == selected }.second,
        options = options.map { (style, label) -> style.storageValue to label },
        onOptionSelected = { value ->
            onSelected(NowPlayingIndicatorStyle.fromStorage(value))
        },
    )
}

@Composable
private fun <T> DiscreteSettingsSlider(
    levels: List<T>,
    selected: T,
    labels: Map<T, String>,
    onSelected: (T) -> Unit,
) {
    var sliderValue by remember(selected) {
        mutableStateOf(levels.indexOf(selected).coerceAtLeast(0).toFloat())
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = sliderValue,
            onValueChange = { value ->
                sliderValue = value
                onSelected(levels[value.roundToInt().coerceIn(0, levels.lastIndex)])
            },
            valueRange = 0f..(levels.lastIndex.toFloat()),
            steps = (levels.size - 2).coerceAtLeast(0),
            modifier = Modifier.fillMaxWidth(),
            colors = SliderDefaults.colors(
                thumbColor = SoundnavPurple,
                activeTrackColor = SoundnavPurple,
                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f),
            ),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            levels.forEach { level ->
                Text(
                    text = labels.getValue(level),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (level == selected) {
                        SoundnavPurpleLight
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                    },
                )
            }
        }
    }
}

@Composable
private fun HapticLevelDropdown(
    selected: HapticFeedbackLevel,
    onSelected: (HapticFeedbackLevel) -> Unit,
) {
    val options = listOf(
        HapticFeedbackLevel.OFF to stringResource(R.string.settings_haptics_off),
        HapticFeedbackLevel.LIGHT to stringResource(R.string.settings_haptics_light),
        HapticFeedbackLevel.HEAVY to stringResource(R.string.settings_haptics_heavy),
    )
    SettingsDropdown(
        selectedLabel = options.first { it.first == selected }.second,
        options = options.map { (level, label) -> level.storageValue to label },
        onOptionSelected = { value -> onSelected(HapticFeedbackLevel.fromStorage(value)) },
    )
}

@Composable
private fun TimeOfDayDropdown(
    selectedMinutes: Int,
    onSelected: (Int) -> Unit,
) {
    val options = (0 until 24).map { hour -> hour * 60 }
    val labels = options.associateWith { minutes ->
        stringResource(
            R.string.settings_time_of_day,
            minutes / 60,
            minutes % 60,
        )
    }
    SettingsDropdown(
        selectedLabel = labels.getValue(selectedMinutes.coerceIn(0, 23 * 60)),
        options = options.map { minutes -> minutes.toString() to labels.getValue(minutes) },
        onOptionSelected = { value -> onSelected(value.toInt()) },
    )
}

@Composable
private fun SleepTimerDurationDropdown(
    selectedMinutes: Int,
    onSelected: (Int) -> Unit,
) {
    val options = listOf(15, 30, 45, 60, 90, 120)
    val labels = options.associateWith { minutes ->
        stringResource(R.string.settings_sleep_timer_duration, minutes)
    }
    SettingsDropdown(
        selectedLabel = labels.getValue(selectedMinutes),
        options = options.map { minutes -> minutes.toString() to labels.getValue(minutes) },
        onOptionSelected = { value -> onSelected(value.toInt()) },
    )
}

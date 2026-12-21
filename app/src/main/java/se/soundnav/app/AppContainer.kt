package se.soundnav.app

import android.content.Context
import se.soundnav.app.data.audiobookshelf.AudiobookshelfRepository
import se.soundnav.app.data.backup.DefaultSettings
import se.soundnav.app.data.local.AudiobookshelfCredentialsStore
import se.soundnav.app.data.local.AudiobooksPreferenceStore
import se.soundnav.app.data.local.AppPreferenceStore
import se.soundnav.app.data.local.DownloadPreferenceStore
import se.soundnav.app.data.local.BookmarkNotesStore
import se.soundnav.app.data.local.FollowedArtistsStore
import se.soundnav.app.data.local.FollowedAuthorsStore
import se.soundnav.app.data.local.HomeSectionConfigStore
import se.soundnav.app.data.local.AudiobookProgressStore
import se.soundnav.app.data.local.LastPlayedAudiobookStore
import se.soundnav.app.data.local.DeviceMusicLibrary
import se.soundnav.app.data.local.LastPlayedSongsStore
import se.soundnav.app.data.local.LocalListeningStatsStore
import se.soundnav.app.data.local.LocalePreferenceStore
import se.soundnav.app.data.local.MusicExclusionStore
import se.soundnav.app.data.local.MusicPreferenceStore
import se.soundnav.app.data.local.PlaylistOverlayStore
import se.soundnav.app.data.local.SearchHistoryStore
import se.soundnav.app.data.local.SavedNotificationsStore
import se.soundnav.app.data.local.ServerCredentialsStore
import se.soundnav.app.data.local.SleepTimerPreferenceStore
import se.soundnav.app.data.local.StatsPreferenceStore
import se.soundnav.app.data.network.LrcLibClient
import se.soundnav.app.data.network.MusicBrainzReleaseClient
import se.soundnav.app.data.network.NavidromeRepository
import se.soundnav.app.data.network.OpenLibraryAuthorClient
import se.soundnav.app.data.metadata.SeriesMissingBooksLookup
import se.soundnav.app.data.local.MissingSeriesBooksStore
import se.soundnav.app.data.offline.OfflineBookStore
import se.soundnav.app.data.offline.OfflineLibrary
import se.soundnav.app.data.offline.DownloadQueueStore
import se.soundnav.app.data.search.AudiobookSearchIndex
import se.soundnav.app.data.home.HomeFeedCacheStore
import se.soundnav.app.data.local.connectionScope
import se.soundnav.app.data.local.AudiobookSeekUndoStore
import se.soundnav.app.data.local.progressScope
import se.soundnav.app.data.sync.AudiobookProgressSync
import se.soundnav.app.data.sync.DeviceHandoff
import se.soundnav.app.data.local.DeviceHandoffStore
import se.soundnav.app.data.audiobookshelf.AbsClientDevice

/** Public project page; used as contact info in User-Agent headers for open metadata APIs. */
const val PROJECT_URL = "https://github.com/invisibleshrimp/soundnav"

class AppContainer(context: Context) {
    val applicationContext: Context = context.applicationContext
    private val defaultSettings = DefaultSettings(applicationContext).apply {
        initialize {
            @Suppress("DEPRECATION")
            val installed = applicationContext.packageManager.getPackageInfo(applicationContext.packageName, 0)
            installed.firstInstallTime == installed.lastUpdateTime
        }
    }
    val credentialsStore = ServerCredentialsStore(context.applicationContext)
    val localePreferenceStore = LocalePreferenceStore(context.applicationContext)
    val appPreferenceStore = AppPreferenceStore(applicationContext, defaultSettings)
    val audiobookshelfCredentialsStore = AudiobookshelfCredentialsStore(context.applicationContext)
    val audiobooksPreferenceStore = AudiobooksPreferenceStore(context.applicationContext)
    val musicPreferenceStore = MusicPreferenceStore(context.applicationContext)
    val statsPreferenceStore = StatsPreferenceStore(context.applicationContext)
    val downloadPreferenceStore = DownloadPreferenceStore(context.applicationContext)
    val downloadQueueStore = DownloadQueueStore(context.applicationContext)
    val bookmarkNotesStore = BookmarkNotesStore(context.applicationContext)
    val lastPlayedAudiobookStore = LastPlayedAudiobookStore(context.applicationContext)
    val audiobookProgressStore = AudiobookProgressStore(context.applicationContext) {
        audiobookshelfCredentialsStore.getCredentials()?.progressScope()
    }
    val audiobookSeekUndoStore = AudiobookSeekUndoStore(context.applicationContext) {
        audiobookshelfCredentialsStore.getCredentials()?.progressScope()
    }
    val deviceMusicLibrary = DeviceMusicLibrary(context.applicationContext)
    val lastPlayedSongsStore = LastPlayedSongsStore(context.applicationContext)
    val localListeningStatsStore = LocalListeningStatsStore(context.applicationContext)
    val homeFeedCacheStore = HomeFeedCacheStore(context.applicationContext)
    val homeSectionConfigStore = HomeSectionConfigStore(applicationContext, defaultSettings.homeLayout)
    val sleepTimerPreferenceStore = SleepTimerPreferenceStore(context.applicationContext)
    val searchHistoryStore = SearchHistoryStore(context.applicationContext)
    val followedArtistsStore = FollowedArtistsStore(context.applicationContext)
    val followedAuthorsStore = FollowedAuthorsStore(context.applicationContext)
    val savedNotificationsStore = SavedNotificationsStore(context.applicationContext)
    val musicExclusionStore = MusicExclusionStore(applicationContext, ::homePlaylistScope)
    val repository = NavidromeRepository(credentialsStore, musicPreferenceStore)
    val lrcLibClient = LrcLibClient(
        userAgent = "Soundnav/${BuildConfig.VERSION_NAME} (Android)",
    )
    val musicBrainzReleaseClient = MusicBrainzReleaseClient(
        userAgent = "Soundnav/${BuildConfig.VERSION_NAME} ($PROJECT_URL)",
    )
    val openLibraryAuthorClient = OpenLibraryAuthorClient(
        userAgent = "Soundnav/${BuildConfig.VERSION_NAME} ($PROJECT_URL)",
    )
    val deviceHandoffStore = DeviceHandoffStore(context.applicationContext)
    val audiobookshelfRepository = AudiobookshelfRepository(audiobookshelfCredentialsStore, audiobookProgressStore::observeServer) {
        AbsClientDevice(
            deviceId = deviceHandoffStore.audiobookDeviceId(),
            manufacturer = android.os.Build.MANUFACTURER,
            model = android.os.Build.MODEL,
            clientVersion = BuildConfig.VERSION_NAME,
        )
    }
    val deviceHandoff = DeviceHandoff(
        handoffStore = deviceHandoffStore,
        credentialsStore = credentialsStore,
        audiobookshelfCredentialsStore = audiobookshelfCredentialsStore,
        musicPreferenceStore = musicPreferenceStore,
        audiobooksPreferenceStore = audiobooksPreferenceStore,
        audiobookProgressStore = audiobookProgressStore,
        repository = repository,
        audiobookshelfRepository = audiobookshelfRepository,
    )
    val audiobookSearchIndex = AudiobookSearchIndex(context.applicationContext,
        scopeProvider = { audiobookshelfCredentialsStore.getCredentials()?.let {
            // Not the token: ABS 3.x renews it hourly, and the index belongs to the account, not to one token.
            connectionScope(it.serverUrl, it.username, it.libraryId) } },
        loadBooks = audiobookshelfRepository::getBooks)
    val audiobookProgressSync = AudiobookProgressSync(audiobookProgressStore,
        readRemote = { audiobookshelfRepository.getRemoteProgress(it.bookId, it.scope) },
        askOnConflict = audiobooksPreferenceStore::isAskOnProgressConflictEnabled) { value ->
        audiobookshelfRepository.reportProgress(value.bookId, value.currentTimeSeconds,
            value.durationSeconds, expectedScope = value.scope)
    }
    val seriesMissingBooksLookup = SeriesMissingBooksLookup()
    val missingSeriesBooksStore = MissingSeriesBooksStore(context.applicationContext)
    val offlineBookStore = OfflineBookStore(context.applicationContext) {
        audiobookshelfCredentialsStore.getCredentials()?.progressScope()
    }
    val offlineLibrary = OfflineLibrary(
        context.applicationContext,
        repository,
        musicPreferenceStore,
        downloadPreferenceStore,
        downloadQueueStore,
        offlineBookStore,
        audiobookshelfRepository::authenticatedAudioPath,
    )
    val playlistOverlayStore = PlaylistOverlayStore(context.applicationContext, ::homePlaylistScope)
    internal val youtubeImportPreferences = se.soundnav.app.data.local.YouTubeImportPreferences(applicationContext)
    internal val collectionImport = se.soundnav.app.data.export.CollectionExportImportService(
        repository, audiobookshelfRepository, playlistOverlayStore,
        se.soundnav.app.data.network.YouTubePlaylistClient(), youtubeImportPreferences, ::homePlaylistScope,
        musicExclusionStore::current,
    )
    val backupService = se.soundnav.app.data.backup.BackupService(context.applicationContext)
    val updatePreferenceStore = se.soundnav.app.data.local.UpdatePreferenceStore(context.applicationContext)
    val updateChecker = se.soundnav.app.data.update.UpdateChecker(
        currentVersion = BuildConfig.VERSION_NAME,
        userAgent = "Soundnav/${BuildConfig.VERSION_NAME} ($PROJECT_URL)",
    )

    fun homeConnectionScope(): String {
        val music = credentialsStore.getCredentials()
        val books = audiobookshelfCredentialsStore.getCredentials()
        return connectionScope(music?.serverUrl.orEmpty(), music?.username.orEmpty(),
            books?.serverUrl.orEmpty(), books?.username.orEmpty(), books?.libraryId.orEmpty())
    }

    fun homePlaylistScope(): String? = credentialsStore.getCredentials()?.let {
        connectionScope(it.serverUrl, it.username)
    }

    fun homeSeriesScope(): String? = audiobookshelfCredentialsStore.getCredentials()?.let {
        connectionScope(it.serverUrl, it.username, it.libraryId)
    }

    fun isMusicTabVisible(): Boolean {
        return musicPreferenceStore.isTabEnabled() &&
            credentialsStore.hasCredentials()
    }

    fun isAudiobooksTabVisible(): Boolean {
        return audiobooksPreferenceStore.isTabEnabled() &&
            audiobookshelfCredentialsStore.hasCredentials()
    }

    fun isStatsTabVisible(): Boolean = statsPreferenceStore.isTabEnabled()
}

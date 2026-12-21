package se.soundnav.app.playback

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Binder
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import android.util.Log
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.media3.cast.CastPlayer
import androidx.media3.cast.SessionAvailabilityListener
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.PlayerMessage
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaConstants
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionCommands
import androidx.media3.session.SessionResult
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import se.soundnav.app.R
import se.soundnav.app.SoundnavApplication
import se.soundnav.app.data.audiobookshelf.AbsBook
import se.soundnav.app.data.audiobookshelf.AbsSeries
import se.soundnav.app.data.audiobookshelf.AudiobookStartPosition
import se.soundnav.app.data.audiobookshelf.AudiobookshelfRepository
import se.soundnav.app.data.audiobookshelf.resumeStartPosition
import se.soundnav.app.data.local.AppPreferenceStore
import se.soundnav.app.data.local.AudiobookProgressStore
import se.soundnav.app.data.local.AudiobooksPreferenceStore
import se.soundnav.app.data.local.LastPlayedAudiobookStore
import se.soundnav.app.data.local.LastPlayedSongsStore
import se.soundnav.app.data.local.isDeviceMusicTrack
import se.soundnav.app.data.local.LocalListeningKind
import se.soundnav.app.data.local.LocalListeningStatsStore
import se.soundnav.app.data.local.MusicExclusionStore
import se.soundnav.app.data.local.MusicTrackTags
import se.soundnav.app.data.local.MusicPreferenceStore
import se.soundnav.app.data.local.ServerCredentialsStore
import se.soundnav.app.data.local.SleepTimerMode
import se.soundnav.app.data.local.SleepTimerPreferenceStore
import se.soundnav.app.data.network.NavidromeRepository
import se.soundnav.app.data.network.rewriteUrlBase
import se.soundnav.app.data.network.rewriteUrlBaseIfSameHost
import se.soundnav.app.data.network.resolveCastBaseUrl
import se.soundnav.app.data.network.model.Album
import se.soundnav.app.data.network.model.Artist
import se.soundnav.app.data.network.model.Song
import se.soundnav.app.data.offline.OfflineDownloadItem
import se.soundnav.app.data.offline.OfflineDownloadKind
import se.soundnav.app.data.offline.preferLocalAudio
import se.soundnav.app.data.offline.OfflineSongInfo
import se.soundnav.app.ui.player.castDeviceFriendlyName

@UnstableApi
class SoundnavMusicService : MediaLibraryService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var repository: NavidromeRepository
    private lateinit var audiobookshelfRepository: AudiobookshelfRepository
    private lateinit var credentialsStore: ServerCredentialsStore
    private lateinit var lastPlayedAudiobookStore: LastPlayedAudiobookStore
    private lateinit var audiobookProgressStore: AudiobookProgressStore
    private lateinit var lastPlayedSongsStore: LastPlayedSongsStore
    private lateinit var localListeningStatsStore: LocalListeningStatsStore
    private lateinit var offlineLibrary: se.soundnav.app.data.offline.OfflineLibrary
    private lateinit var sleepTimerPreferences: SleepTimerPreferenceStore
    private lateinit var audiobooksPreferenceStore: AudiobooksPreferenceStore
    private lateinit var musicPreferenceStore: MusicPreferenceStore
    private lateinit var appPreferenceStore: AppPreferenceStore
    private var audiobooksVisible = false
    private lateinit var exoPlayer: ExoPlayer
    private var castPlayer: CastPlayer? = null
    private var mediaLibrarySession: MediaLibrarySession? = null
    private var usingCastPlayer = false
    private var autoplayJob: Job? = null
    private var lastAutomaticAudioRecoveryMs: Long? = null
    private var castTransferJob: Job? = null
    private var castWatchdogJob: Job? = null
    private var castPlayerListener: Player.Listener? = null
    private var sleepTimerJob: Job? = null
    private var chapterSleepMessage: PlayerMessage? = null
    private var audiobookProgressJob: Job? = null
    private var localListeningJob: Job? = null
    private var localListeningSegmentStartMs: Long = 0L
    private var localListeningItemId: String? = null
    private var localListeningTitle: String? = null
    private var localListeningSubtitle: String? = null
    private var localListeningKind: LocalListeningKind = LocalListeningKind.Music
    private var localListeningPlayCounted: Boolean = false
    private var musicScrobbleSongId: String? = null
    private var musicScrobbleStartedElapsedMs: Long = 0L
    private var musicScrobbleDurationMs: Long = 0L
    private var skipNextPauseProgressSave = false
    private var suppressAudiobookProgressSaves = false
    private var sleepFadeInProgress = false
    private var sleepPauseInProgress = false
    private var sleepFadeOriginalVolume: Float? = null
    private var crossfadeController: CrossfadeController? = null
    private val artworkCache = LruCache<String, ByteArray>(64)
    private val autoArtworkSemaphore = Semaphore(4)
    private val audiobookLocalSaveMutex = Mutex()
    private val audiobookProgressMutex get() =
        (application as SoundnavApplication).container.audiobookProgressSync.mutex
    private var absPlaybackSessionId: String? = null
    private var absPlaybackSessionBookId: String? = null
    private var absPlaybackSessionScope: String? = null
    private var absSessionLastSyncElapsedMs: Long = 0L

    private lateinit var deviceHandoffStore: se.soundnav.app.data.local.DeviceHandoffStore
    private var musicQueueSyncJob: Job? = null
    private val musicQueueSaveMutex = Mutex()
    private var lastSavedMusicQueueSignature: String? = null
    private var musicQueuePlayedSinceSave = false

    private lateinit var musicExclusions: MusicExclusionStore
    private val queue = ArrayList<Song>()
    private var currentIndex = -1

    /** ReplayGain is applied as PCM gain so it never fights crossfade / sleep-fade volume. */
    private val gainProcessor = GainAudioProcessor()
    private lateinit var audioEffects: EqualizerController
    /** Songs seen while browsing Auto — playFromMediaId only sends mediaId (no extras/URI). */
    private val songCache = java.util.concurrent.ConcurrentHashMap<String, Song>()
    /** Parent collection for a browsed track so Auto can expand album/playlist queues. */
    private val browseParentByMediaId = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val autoSearchCache = java.util.concurrent.ConcurrentHashMap<String, List<MediaItem>>()
    /** Detect servers that ignore browse offsets and repeat their first page. */
    private val firstServerBrowsePageIds =
        java.util.concurrent.ConcurrentHashMap<String, Set<String>>()
    private val audioManager by lazy { getSystemService(AudioManager::class.java) }
    private val powerManager by lazy { getSystemService(PowerManager::class.java) }

            private val phoneStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                // SCREEN_ON alone is too noisy (notifications, AOD) and kept resetting idle sleep.
                Intent.ACTION_USER_PRESENT -> onUserActivity()
                Intent.ACTION_SCREEN_OFF -> onScreenOff()
                AudioManager.ACTION_AUDIO_BECOMING_NOISY -> pauseForAudioRouteLoss()
            }
        }
    }

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
            if (removedDevices.any(::isDisconnectingPersonalAudioDevice)) {
                pauseForAudioRouteLoss()
            }
        }
    }

    override fun onCreate() {
        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this)
                .build()
                .also { it.setSmallIcon(R.drawable.ic_notification) },
        )
        super.onCreate()
        try {
            val app = application as SoundnavApplication
            repository = app.container.repository
            audiobookshelfRepository = app.container.audiobookshelfRepository
            credentialsStore = app.container.credentialsStore
            lastPlayedAudiobookStore = app.container.lastPlayedAudiobookStore
            audiobookProgressStore = app.container.audiobookProgressStore
            lastPlayedSongsStore = app.container.lastPlayedSongsStore
            localListeningStatsStore = app.container.localListeningStatsStore
            offlineLibrary = app.container.offlineLibrary
            sleepTimerPreferences = app.container.sleepTimerPreferenceStore
            audiobooksPreferenceStore = app.container.audiobooksPreferenceStore
            musicPreferenceStore = app.container.musicPreferenceStore
            musicExclusions = app.container.musicExclusionStore
            appPreferenceStore = app.container.appPreferenceStore
            deviceHandoffStore = app.container.deviceHandoffStore
            audiobooksVisible = app.container.isAudiobooksTabVisible()

            audioEffects = EqualizerController(musicPreferenceStore)
            exoPlayer = ExoPlayer.Builder(this, gainRenderersFactory(this, gainProcessor))
                .setAudioAttributes(AudioAttributes.DEFAULT, /* handleAudioFocus= */ true)
                .setHandleAudioBecomingNoisy(true)
                // Audiobook stream URLs get a fresh ABS token each time they are opened (tokens expire hourly).
                .setMediaSourceFactory(androidx.media3.exoplayer.source.DefaultMediaSourceFactory(
                    androidx.media3.datasource.ResolvingDataSource.Factory(
                        androidx.media3.datasource.DefaultDataSource.Factory(this),
                        se.soundnav.app.data.audiobookshelf.AbsStreamTokenResolver(audiobookshelfRepository))))
                .build()
            exoPlayer.volume = 1f
            audioEffects.apply(exoPlayer.audioSessionId)
            exoPlayer.addListener(object : Player.Listener {
                override fun onAudioSessionIdChanged(audioSessionId: Int) {
                    audioEffects.apply(audioSessionId)
                }

                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    flushLocalListening(continueIfPlaying = false)
                    submitPendingMusicScrobble()
                    syncCurrentIndex(mediaItem?.mediaId)
                    scheduleMusicQueuePrune()
                    val song = queue.getOrNull(currentIndex)
                        ?: mediaItem?.let(::songFromMediaItem)
                    recordLastPlayedMusicSong(song)
                    applyReplayGainForCurrentItem()
                    beginMusicScrobbleCandidate(song)
                    song?.let { applyPlaybackSpeedForQueue(listOf(it), exoPlayer) }
                    scheduleArtworkEmbeddingForCurrentItem()
                    scheduleNextAudiobookDownload()
                    if (activePlayer().isPlaying) {
                        beginLocalListeningSegment()
                    }
                    saveMusicQueueToServer()
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (isPlaying) musicQueuePlayedSinceSave = true
                    if (!isPlaying) {
                        saveMusicQueueToServer()
                        flushLocalListening(continueIfPlaying = false)
                        if (skipNextPauseProgressSave) {
                            skipNextPauseProgressSave = false
                            closeAbsPlaybackSessionAsync()
                        } else {
                            // Always save from the active player (Cast or local).
                            saveCurrentAudiobookProgress(activePlayer(), closeSession = true)
                        }
                        if (sleepFadeInProgress && !sleepPauseInProgress) {
                            cancelSleepFadeForInteraction()
                        }
                    } else {
                        ensurePlaybackVolume(exoPlayer)
                        beginLocalListeningSegment()
                        if (sleepFadeInProgress && !sleepPauseInProgress) {
                            cancelSleepFadeForInteraction()
                        } else {
                            onPlaybackBecameActive()
                        }
                    }
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) continueWithSimilarMusic(exoPlayer)
                }

                override fun onPlayerError(error: PlaybackException) {
                    Log.e(
                        TAG,
                        "ExoPlayer error code=${error.errorCode} message=${error.message}",
                        error,
                    )
                    if (error.errorCode == PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED ||
                        error.errorCode == PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED
                    ) {
                        serviceScope.launch {
                            // Let Media3 finish publishing the audio error before preparing again.
                            yield()
                            val now = SystemClock.elapsedRealtime()
                            if (activePlayer() === exoPlayer && exoPlayer.playerError === error &&
                                exoPlayer.playWhenReady &&
                                lastAutomaticAudioRecoveryMs?.let { now - it >= 30_000L } != false
                            ) {
                                lastAutomaticAudioRecoveryMs = now
                                restartLocalAudioOutput()
                            }
                        }
                    }
                }

                override fun onPositionDiscontinuity(
                    oldPosition: Player.PositionInfo,
                    newPosition: Player.PositionInfo,
                    reason: Int,
                ) {
                    handleChapterSleepDiscontinuity(exoPlayer, oldPosition, newPosition, reason)
                    if (suppressAudiobookProgressSaves) return
                    when (reason) {
                        Player.DISCONTINUITY_REASON_SEEK,
                        Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT,
                        -> {
                            if (crossfadeController?.isCrossfading != true) {
                                crossfadeController?.onUserSkipOrSeek()
                            }
                            // Intentional seek — allow rewind and persist the new position only.
                            saveAudiobookProgress(
                                mediaItemIndex = newPosition.mediaItemIndex,
                                positionMs = newPosition.positionMs,
                                allowRewind = true,
                            )
                        }
                        Player.DISCONTINUITY_REASON_AUTO_TRANSITION -> {
                            // Persist the end of the finished track; the next track starts at 0.
                            saveAudiobookProgress(
                                mediaItemIndex = oldPosition.mediaItemIndex,
                                positionMs = oldPosition.positionMs,
                            )
                        }
                        else -> {
                            // IGNORE REMOVE / SKIP / INTERNAL — these fire during queue replaces
                            // and Cast handoffs and were a major source of false rewinds.
                        }
                    }
                }

                override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                    if (!usingCastPlayer) {
                        syncInternalQueueFromPlayer(exoPlayer)
                    }
                }

                override fun onEvents(player: Player, events: Player.Events) {
                    updateChapterSleepForEvents(player, events)
                    if (
                        events.containsAny(
                            Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
                            Player.EVENT_REPEAT_MODE_CHANGED,
                        )
                    ) {
                        serviceScope.launch {
                musicExclusions.revision.collect {
                    autoSearchCache.clear()
                    pruneExcludedQueue()
                }
            }
            updatePlayerCustomLayout()
                    }
                    if (events.containsAny(
                            Player.EVENT_IS_PLAYING_CHANGED,
                            Player.EVENT_MEDIA_METADATA_CHANGED,
                            Player.EVENT_MEDIA_ITEM_TRANSITION,
                        )
                    ) {
                        SoundnavWidgetProvider.push(this@SoundnavMusicService, widgetState())
                    }
                }
            })

            val sessionActivity = PendingIntent.getActivity(
                this,
                0,
                Intent().setClassName(packageName, "se.soundnav.app.ui.main.MainActivity"),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            mediaLibrarySession = MediaLibrarySession.Builder(
                this,
                exoPlayer,
                LibrarySessionCallback(),
            )
                .setSessionActivity(sessionActivity)
                .build()
            updatePlayerCustomLayout()
            registerPhoneAndAudioRouteMonitors()
            setListener(ForegroundServiceStartListener())
            scheduleSleepTimer()
            startAudiobookProgressSync()
            startLocalListeningSync()
            startMusicQueueSync()
            crossfadeController = CrossfadeController(
                context = this,
                primary = exoPlayer,
                scope = serviceScope,
                crossfadeDurationMs = {
                    musicPreferenceStore.getCrossfadeDurationSeconds() * 1_000L
                },
                isAbsTrackId = { id -> audiobookshelfRepository.isAbsTrackId(id) },
                isCasting = { usingCastPlayer },
                isSleepFading = { sleepFadeInProgress },
                replayGainFor = { mediaId ->
                    val index = queue.indexOfFirst { it.id == mediaId }
                    val song = queue.getOrNull(index)
                    val album = song?.album
                    replayGainFactor(
                        song = song,
                        mode = musicPreferenceStore.getReplayGainMode(),
                        preampDb = musicPreferenceStore.getReplayGainPreampDb(),
                        sameAlbumAsNeighbour = album != null &&
                            (queue.getOrNull(index - 1)?.album == album ||
                                queue.getOrNull(index + 1)?.album == album),
                    )
                },
            ).also { it.start() }
            // Defer Cast init so Play Services never blocks service create / login.
            serviceScope.launch {
                delay(750)
                initializeCastPlayer()
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to create music service", t)
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (::exoPlayer.isInitialized) {
            when (intent?.action) {
                ACTION_PLAY_SONGS,
                ACTION_ADD_TO_QUEUE,
                ACTION_PLAY_NEXT,
                ACTION_RESTORE_QUEUE_ITEM,
                ACTION_REFRESH_SLEEP_TIMER,
                ACTION_REFRESH_AUDIO_EFFECTS,
                ACTION_RESTART_AUDIO_OUTPUT,
                ACTION_PHONE_INTERACTION,
                ACTION_DISCONNECT_CAST,
                -> {
                    if (!isInternalServiceCommandAllowed()) {
                        Log.w(
                            TAG,
                            "Rejected internal command ${intent.action} from uid=${Binder.getCallingUid()}",
                        )
                    } else {
                        when (intent.action) {
                            ACTION_PLAY_SONGS -> {
                                val songs = parseSongsFromIntent(intent)
                                val startIndex = intent.getIntExtra(EXTRA_START_INDEX, 0)
                                val startPositionMs =
                                    intent.getLongExtra(EXTRA_START_POSITION_MS, 0L)
                                playSongs(
                                    songs, startIndex, startPositionMs,
                                    searchSelection = intent.getBooleanExtra(EXTRA_SEARCH_SELECTION, false),
                                )
                            }
                            ACTION_ADD_TO_QUEUE -> {
                                val songs = parseSongsFromIntent(intent)
                                addToQueue(songs)
                            }
                            ACTION_PLAY_NEXT -> {
                                val songs = parseSongsFromIntent(intent)
                                playNext(songs)
                            }
                            ACTION_RESTORE_QUEUE_ITEM -> restoreQueueItem(
                                mediaId = intent.getStringExtra(EXTRA_MEDIA_ID).orEmpty(),
                                index = intent.getIntExtra(EXTRA_START_INDEX, 0),
                            )
                            ACTION_REFRESH_SLEEP_TIMER -> {
                                if (sleepFadeInProgress) {
                                    sleepTimerJob?.cancel()
                                    restorePlayerVolumeIfNeeded()
                                }
                                scheduleSleepTimer()
                            }
                            ACTION_REFRESH_AUDIO_EFFECTS -> {
                                applyReplayGainForCurrentItem()
                                audioEffects.apply(exoPlayer.audioSessionId)
                            }
                            ACTION_RESTART_AUDIO_OUTPUT -> restartLocalAudioOutput()
                            ACTION_PHONE_INTERACTION -> onUserActivity()
                            ACTION_DISCONNECT_CAST -> disconnectCast()
                        }
                    }
                }
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    /** App-private startService actions must not be callable by other packages. */
    private fun isInternalServiceCommandAllowed(): Boolean {
        val callingUid = Binder.getCallingUid()
        return callingUid == Process.myUid() || callingUid == Process.SYSTEM_UID
    }

    private fun parseSongsFromIntent(intent: Intent): List<Song> {
        PlaybackCommands.songsForToken(intent.getStringExtra(EXTRA_SONGS_TOKEN))?.let { return it }
        val ids = intent.getStringArrayExtra(EXTRA_SONG_IDS).orEmpty()
        val titles = intent.getStringArrayExtra(EXTRA_SONG_TITLES).orEmpty()
        val artists = intent.getStringArrayExtra(EXTRA_SONG_ARTISTS).orEmpty()
        val albums = intent.getStringArrayExtra(EXTRA_SONG_ALBUMS).orEmpty()
        val artistIds = intent.getStringArrayExtra(EXTRA_SONG_ARTIST_IDS).orEmpty()
        val coverArts = intent.getStringArrayExtra(EXTRA_SONG_COVER_ARTS).orEmpty()
        val streamUrls = intent.getStringArrayExtra(EXTRA_SONG_STREAM_URLS).orEmpty()
        val durations = intent.getIntArrayExtra(EXTRA_SONG_DURATIONS)
        val trackGains = intent.getFloatArrayExtra(EXTRA_SONG_TRACK_GAINS)
        val albumGains = intent.getFloatArrayExtra(EXTRA_SONG_ALBUM_GAINS)
        val trackPeaks = intent.getFloatArrayExtra(EXTRA_SONG_TRACK_PEAKS)
        val albumPeaks = intent.getFloatArrayExtra(EXTRA_SONG_ALBUM_PEAKS)
        val musicTags = intent.getStringArrayExtra(EXTRA_MUSIC_TAGS)
        fun FloatArray?.valueAt(index: Int): Float? = this?.getOrNull(index)?.takeIf { !it.isNaN() }
        return ids.mapIndexed { index, id ->
            Song(
                id = id,
                title = titles.getOrNull(index).orEmpty().ifBlank { "Unknown" },
                artist = artists.getOrNull(index)?.ifBlank { null },
                artistId = artistIds.getOrNull(index)?.ifBlank { null },
                album = albums.getOrNull(index)?.ifBlank { null },
                duration = durations?.getOrNull(index)?.takeIf { it >= 0 },
                coverArt = coverArts.getOrNull(index)?.ifBlank { null },
                path = streamUrls.getOrNull(index)?.ifBlank { null },
                replayTrackGain = trackGains.valueAt(index),
                replayAlbumGain = albumGains.valueAt(index),
                replayTrackPeak = trackPeaks.valueAt(index),
                replayAlbumPeak = albumPeaks.valueAt(index),
            ).let { song -> parseMusicTags(musicTags?.getOrNull(index))?.applyTo(song) ?: song }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? {
        return mediaLibrarySession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (!::exoPlayer.isInitialized) {
            stopSelf()
            return
        }
        // Android Auto (and other browsers) keep a MediaBrowser connection while paused.
        // Stopping the service here drops that link and shows "Soundnav is not working".
        val session = mediaLibrarySession
        if (
            hasAutoController() ||
            (session != null && session.connectedControllers.isNotEmpty())
        ) {
            Log.i(TAG, "onTaskRemoved ignored — media controllers still connected")
            return
        }
        val player = session?.player ?: exoPlayer
        // Paused playback still has media items / an internal queue. Media3's default
        // "stop if not playWhenReady" kills Auto's session after the first pause.
        if (player.mediaItemCount > 0 || queue.isNotEmpty()) {
            Log.i(
                TAG,
                "onTaskRemoved ignored — retaining paused/resumable queue " +
                    "(items=${player.mediaItemCount}, queue=${queue.size})",
            )
            return
        }
        saveCurrentAudiobookProgress(player)
        stopSelf()
    }

    override fun onDestroy() {
        crossfadeController?.stop()
        crossfadeController = null
        if (::audioEffects.isInitialized) audioEffects.release()
        SoundnavWidgetProvider.push(this, state = null)
        sleepTimerJob?.cancel()
        chapterSleepMessage?.cancel()
        if (::sleepTimerPreferences.isInitialized) {
            sleepTimerPreferences.chapterTarget.value?.let(sleepTimerPreferences::clearChapterTimer)
        }
        restorePlayerVolumeIfNeeded()
        audiobookProgressJob?.cancel()
        localListeningJob?.cancel()
        musicQueueSyncJob?.cancel()
        unregisterPhoneAndAudioRouteMonitors()
        if (::exoPlayer.isInitialized) {
            flushLocalListening(continueIfPlaying = false)
            submitPendingMusicScrobble()
            saveCurrentAudiobookProgress(
                mediaLibrarySession?.player ?: exoPlayer,
                closeSession = true,
            )
        }
        mediaLibrarySession?.release()
        mediaLibrarySession = null
        clearListener()
        castTransferJob?.cancel()
        castTransferJob = null
        castWatchdogJob?.cancel()
        castWatchdogJob = null
        castPlayerListener?.let { listener ->
            castPlayer?.removeListener(listener)
        }
        castPlayerListener = null
        castPlayer?.setSessionAvailabilityListener(null)
        castPlayer?.release()
        castPlayer = null
        usingCastPlayer = false
        if (::exoPlayer.isInitialized) {
            exoPlayer.release()
        }
        CastState.setConnected(false)
        super.onDestroy()
    }

    fun playSongs(
        songs: List<Song>,
        startIndex: Int = 0,
        startPositionMs: Long = 0L,
        searchSelection: Boolean = false,
    ) {
        if (songs.isEmpty() || !::exoPlayer.isInitialized) return
        serviceScope.launch {
            autoplayJob?.cancel()
            if (songs.any { isDeviceMusicTrack(it.id) } && (usingCastPlayer || castTransferJob?.isActive == true)) {
                castTransferJob?.cancel()
                disconnectCast()
            }
            crossfadeController?.onQueueReplaced()
            val playback = syncQueue(songs, startIndex, startPositionMs, searchSelection)
            if (playback.mediaItems.isEmpty()) return@launch
            recordLastPlayedMusicSong(queue.getOrNull(currentIndex))
            beginMusicScrobbleCandidate(queue.getOrNull(currentIndex))
            val activePlayer = mediaLibrarySession?.player ?: exoPlayer
            ensurePlaybackVolume(activePlayer)
            if (usingCastPlayer) {
                // When casting, rebuild items with Cast-appropriate URLs so the receiver
                // can actually stream them. Plain local-URL items sent to CastPlayer are
                // silently ignored by the Google Home receiver.
                val castItems = buildMediaItems(queue, preferRemote = true, forCast = true)
                if (castItems.isNotEmpty()) {
                    activePlayer.setMediaItems(castItems, playback.startIndex, playback.startPositionMs)
                    activePlayer.prepare()
                    activePlayer.play()
                }
            } else {
                activePlayer.setMediaItems(playback.mediaItems, playback.startIndex, playback.startPositionMs)
                applyPlaybackSpeedForQueue(queue, activePlayer)
                activePlayer.prepare()
                activePlayer.play()
                scheduleArtworkEmbedding(playback.startIndex)
            }
            if (searchSelection && musicExclusions.current().hides(queue[playback.startIndex])) {
                activePlayer.repeatMode = Player.REPEAT_MODE_OFF
            }
            scheduleSleepTimer()
        }
    }

    private fun scheduleMusicQueuePrune() {
        if (musicExclusions.current().rules.isEmpty()) return
        serviceScope.launch {
            yield()
            pruneExcludedQueue()
        }
    }

    private fun pruneExcludedQueue() {
        val exclusions = musicExclusions.current()
        if (exclusions.rules.isEmpty()) return
        val player = activePlayer()
        val current = player.currentMediaItemIndex
        for (index in player.mediaItemCount - 1 downTo 0) {
            val item = player.getMediaItemAt(index)
            val song = queue.getOrNull(index)?.takeIf { it.id == item.mediaId }
                ?: songCache[item.mediaId] ?: songFromMediaItem(item)
            if (!exclusions.hides(song)) continue
            if (index == current) {
                if (player.repeatMode != Player.REPEAT_MODE_OFF) player.repeatMode = Player.REPEAT_MODE_OFF
            } else {
                if (usingCastPlayer && queue.getOrNull(index)?.id == item.mediaId) queue.removeAt(index)
                player.removeMediaItem(index)
            }
        }
        syncInternalQueueFromPlayer(player)
    }

    private fun continueWithSimilarMusic(player: Player) {
        if (player !== activePlayer() || !musicPreferenceStore.isAutoplayEnabled() ||
            !player.playWhenReady || player.repeatMode != Player.REPEAT_MODE_OFF || sleepFadeInProgress ||
            sleepPauseInProgress || autoplayJob?.isActive == true
        ) return
        val credentials = credentialsStore.getCredentials() ?: return
        val finished = player.currentMediaItem ?: return
        val seed = songCache[finished.mediaId] ?: songFromMediaItem(finished)
        val exclusions = musicExclusions.current()
        if (isDeviceMusicTrack(seed.id) || audiobookshelfRepository.isAbsTrackId(seed.id) || exclusions.hides(seed)) return

        val timeline = player.currentTimeline
        val queuedIds = (0 until player.mediaItemCount).mapTo(mutableSetOf()) { player.getMediaItemAt(it).mediaId }
        val recentlyPlayed = lastPlayedSongsStore.recentSongs().mapTo(mutableSetOf()) { it.id }
        autoplayJob = serviceScope.launch {
            val recommendations = try {
                repository.getInstantMix(seed.id, seed.artist).filterNot { it.id in queuedIds || it.id in recentlyPlayed || exclusions.hides(it) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.w(TAG, "Could not load autoplay recommendations", error)
                emptyList()
            }
            val candidates = if (recommendations.isEmpty() && !seed.genre.isNullOrBlank()) {
                try {
                    repository.getSongsByGenre(seed.genre, count = 80)
                        .filterNot { it.id in queuedIds || it.id in recentlyPlayed || exclusions.hides(it) }
                        .shuffled()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    Log.w(TAG, "Could not load autoplay genre", error)
                    emptyList()
                }
            } else recommendations

            if (player !== activePlayer() || player.currentTimeline != timeline ||
                player.currentMediaItem?.mediaId != finished.mediaId || player.playbackState != Player.STATE_ENDED ||
                !player.playWhenReady || player.repeatMode != Player.REPEAT_MODE_OFF ||
                !musicPreferenceStore.isAutoplayEnabled() || credentialsStore.getCredentials() != credentials ||
                sleepFadeInProgress || sleepPauseInProgress
            ) return@launch
            val songs = candidates.filterNot(musicExclusions.current()::hides).distinctBy(Song::id).take(12)
            val items = buildMediaItems(songs, preferRemote = usingCastPlayer, forCast = usingCastPlayer)
            if (items.isEmpty()) return@launch
            val playableIds = items.mapTo(mutableSetOf()) { it.mediaId }
            val playableSongs = songs.filter { it.id in playableIds }
            playableSongs.forEach { cacheSong(it) }
            if (player.shuffleModeEnabled) {
                // A shuffled timeline can otherwise revisit finished tracks after an append.
                queue.clear()
                queue.addAll(playableSongs)
                player.setMediaItems(items)
            } else {
                val firstNewIndex = player.mediaItemCount
                queue.addAll(playableSongs)
                player.addMediaItems(items)
                player.seekToDefaultPosition(firstNewIndex)
            }
            player.prepare()
            player.play()
        }
    }

    private data class QueuePlayback(
        val mediaItems: List<MediaItem>,
        val startIndex: Int,
        val startPositionMs: Long,
    )

    private fun syncQueue(
        songs: List<Song>,
        startIndex: Int = 0,
        startPositionMs: Long = 0L,
        searchSelection: Boolean = false,
    ): QueuePlayback {
        val (allowed, allowedIndex) = musicExclusions.current().playbackSelection(songs, startIndex, searchSelection)
        if (allowed.isEmpty()) return QueuePlayback(emptyList(), 0, 0)
        val requestedId = songs.getOrNull(startIndex)?.id
        val position = if (requestedId == allowed[allowedIndex].id) startPositionMs.coerceAtLeast(0L) else 0L
        val mediaItems = buildMediaItems(allowed)
        if (mediaItems.isEmpty()) return QueuePlayback(emptyList(), 0, 0)
        val playableIds = mediaItems.mapTo(hashSetOf(), MediaItem::mediaId)
        saveCurrentAudiobookProgress(mediaLibrarySession?.player ?: exoPlayer)
        // Queue swaps fire REMOVE/INTERNAL discontinuities that must not write stale progress.
        suppressAudiobookProgressSaves = true
        queue.clear()
        queue.addAll(allowed.filter { it.id in playableIds })
        queue.forEach { cacheSong(it) }
        currentIndex = allowed.take(allowedIndex).count { it.id in playableIds }.coerceAtMost(queue.lastIndex)
        serviceScope.launch {
            // Re-enable after ExoPlayer has finished applying the replacement timeline.
            delay(750)
            suppressAudiobookProgressSaves = false
        }
        return QueuePlayback(
            mediaItems = mediaItems,
            startIndex = currentIndex,
            startPositionMs = if (queue[currentIndex].id == allowed[allowedIndex].id) position else 0L,
        )
    }

    private fun scheduleNextAudiobookDownload() {
        if (!::offlineLibrary.isInitialized) return
        val queueSnapshot = queue.toList()
        val indexSnapshot = currentIndex
        serviceScope.launch {
            offlineLibrary.autoDownloadNextAudiobookTrack(queueSnapshot, indexSnapshot)
        }
    }

    private fun cacheSong(song: Song, parentId: String? = null) {
        songCache[song.id] = song
        if (parentId != null) {
            browseParentByMediaId[song.id] = parentId
        }
    }

    fun addToQueue(requested: List<Song>) {
        if (requested.isEmpty() || !::exoPlayer.isInitialized) return
        val songs = requested.filterNot(musicExclusions.current()::hides)
        if (songs.isEmpty()) return
        if (queue.isEmpty()) {
            playSongs(songs, startIndex = 0)
            return
        }
        queue.addAll(songs)
        songs.forEach { cacheSong(it) }
        serviceScope.launch {
            val activePlayer = mediaLibrarySession?.player ?: exoPlayer
            val insertIndex = activePlayer.mediaItemCount
            val items = buildMediaItems(songs, preferRemote = usingCastPlayer, forCast = usingCastPlayer)
            activePlayer.addMediaItems(items)
            if (!usingCastPlayer) {
                scheduleArtworkEmbedding(insertIndex)
            }
        }
    }

    fun playNext(requested: List<Song>) {
        if (requested.isEmpty() || !::exoPlayer.isInitialized) return
        val songs = requested.filterNot(musicExclusions.current()::hides)
        if (songs.isEmpty()) return
        if (queue.isEmpty()) {
            playSongs(songs, startIndex = 0)
            return
        }
        val activePlayer = mediaLibrarySession?.player ?: exoPlayer
        val insertIndex = (activePlayer.currentMediaItemIndex + 1).coerceIn(0, queue.size)
        queue.addAll(insertIndex, songs)
        songs.forEach { cacheSong(it) }
        serviceScope.launch {
            val items = buildMediaItems(songs, preferRemote = usingCastPlayer, forCast = usingCastPlayer)
            activePlayer.addMediaItems(insertIndex, items)
            if (!usingCastPlayer) {
                scheduleArtworkEmbedding(insertIndex)
            }
        }
    }

    /**
     * Undo for a track removed from the queue. Adding it through the media session would go via
     * onAddMediaItems, which replaces the internal queue, so the service inserts it itself.
     */
    private fun restoreQueueItem(mediaId: String, index: Int) {
        val song = songCache[mediaId] ?: return
        if (queue.isEmpty()) {
            playSongs(listOf(song), startIndex = 0)
            return
        }
        val player = activePlayer()
        val item = buildMediaItems(listOf(song), preferRemote = usingCastPlayer, forCast = usingCastPlayer)
            .firstOrNull() ?: return
        val insertIndex = index.coerceIn(0, player.mediaItemCount)
        queue.add(insertIndex.coerceAtMost(queue.size), song)
        player.addMediaItem(insertIndex, item)
    }

    private fun scheduleSleepTimer() {
        if (!::sleepTimerPreferences.isInitialized) return
        if (sleepFadeInProgress) return
        sleepTimerJob?.cancel()
        chapterSleepMessage?.cancel()
        chapterSleepMessage = null
        val player = activePlayer()
        val chapter = sleepTimerPreferences.chapterTarget.value
        if (chapter != null) {
            scheduleChapterSleep(player, chapter)
            return
        }
        sleepTimerPreferences.applyAutoSleepSchedule()
        if (!player.isPlaying) return
        var remainingMillis = sleepTimerPreferences.remainingMillis() ?: return
        // Stale deadline from auto-schedule / previous cycle while paused — re-arm instead
        // of fading the moment playback starts.
        if (remainingMillis <= 0L) {
            sleepTimerPreferences.startCountdownFromNow()
            remainingMillis = sleepTimerPreferences.remainingMillis() ?: return
            if (remainingMillis <= 0L) return
        }
        sleepTimerJob = serviceScope.launch {
            delay(remainingMillis)
            expireSleepTimer()
        }
    }

    private fun scheduleChapterSleep(player: Player, target: ChapterSleepTarget) {
        if (player.mediaItemCount == 0) return
        val currentTrack = player.currentMediaItem?.mediaId
        if (!target.contains(currentTrack, player.currentPosition)) {
            if (currentTrack == target.endTrackId && player.currentPosition >= target.endPositionMs) {
                finishChapterSleep(player, target)
            } else {
                sleepTimerPreferences.clearChapterTimer(target)
            }
            return
        }
        if (!player.isPlaying) return
        val endIndex = (0 until player.mediaItemCount).firstOrNull {
            player.getMediaItemAt(it).mediaId == target.endTrackId
        } ?: run {
            sleepTimerPreferences.clearChapterTimer(target)
            return
        }
        if (player === exoPlayer) {
            chapterSleepMessage = exoPlayer.createMessage { _, _ ->
                finishChapterSleep(player, target)
            }.setLooper(android.os.Looper.getMainLooper())
                .setPosition(endIndex, target.endPositionMs)
                .send()
        } else if (currentTrack == target.endTrackId) {
            sleepTimerJob = serviceScope.launch {
                while (activePlayer() === player && player.isPlaying &&
                    player.currentMediaItem?.mediaId == target.endTrackId &&
                    sleepTimerPreferences.chapterTarget.value == target
                ) {
                    val remaining = target.endPositionMs - player.currentPosition
                    if (remaining <= 0L) {
                        finishChapterSleep(player, target)
                        break
                    }
                    val speed = player.playbackParameters.speed.coerceAtLeast(0.1f)
                    delay((remaining / speed).toLong().coerceIn(25L, 1_000L))
                }
            }
        }
    }

    private fun finishChapterSleep(player: Player, target: ChapterSleepTarget) {
        if (activePlayer() === player && sleepTimerPreferences.clearChapterTimer(target)) {
            player.pause()
        }
    }

    private fun handleChapterSleepDiscontinuity(
        player: Player,
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int,
    ) {
        val target = sleepTimerPreferences.chapterTarget.value ?: return
        if (activePlayer() !== player) return
        when (reason) {
            Player.DISCONTINUITY_REASON_AUTO_TRANSITION -> {
                if (oldPosition.mediaItem?.mediaId == target.endTrackId) finishChapterSleep(player, target)
            }
            Player.DISCONTINUITY_REASON_SEEK, Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT -> {
                if (!target.contains(newPosition.mediaItem?.mediaId, newPosition.positionMs)) {
                    sleepTimerPreferences.clearChapterTimer(target)
                    chapterSleepMessage?.cancel()
                    sleepTimerJob?.cancel()
                }
            }
        }
    }

    private fun updateChapterSleepForEvents(player: Player, events: Player.Events) {
        val target = sleepTimerPreferences.chapterTarget.value ?: return
        if (activePlayer() !== player) return
        if (player.playbackState == Player.STATE_ENDED) {
            sleepTimerPreferences.clearChapterTimer(target)
            chapterSleepMessage?.cancel()
            sleepTimerJob?.cancel()
            return
        }
        if (events.containsAny(
                Player.EVENT_MEDIA_ITEM_TRANSITION,
                Player.EVENT_TIMELINE_CHANGED,
                Player.EVENT_IS_PLAYING_CHANGED,
                Player.EVENT_PLAYBACK_STATE_CHANGED,
            )
        ) {
            scheduleSleepTimer()
        }
    }

    private fun activePlayer(): Player = mediaLibrarySession?.player ?: exoPlayer

    /** Sets the ReplayGain factor for the item now playing on the local player. */
    private fun applyReplayGainForCurrentItem() {
        if (!::exoPlayer.isInitialized || !::musicPreferenceStore.isInitialized) return
        val mediaId = exoPlayer.currentMediaItem?.mediaId
        val index = queue.indexOfFirst { it.id == mediaId }
        val song = queue.getOrNull(index)
        val album = song?.album
        val sameAlbumAsNeighbour = album != null &&
            (queue.getOrNull(index - 1)?.album == album || queue.getOrNull(index + 1)?.album == album)
        gainProcessor.targetGain = replayGainFactor(
            song = song,
            mode = musicPreferenceStore.getReplayGainMode(),
            preampDb = musicPreferenceStore.getReplayGainPreampDb(),
            sameAlbumAsNeighbour = sameAlbumAsNeighbour,
        )
    }

    /** Snapshot of what the local player is doing, for the home-screen widget. */
    internal fun widgetState(): SoundnavWidgetProvider.State? {
        if (!::exoPlayer.isInitialized) return null
        val player = activePlayer()
        val metadata = player.mediaMetadata
        val title = metadata.title?.toString().orEmpty()
        if (player.currentMediaItem == null || title.isBlank()) return null
        return SoundnavWidgetProvider.State(
            title = title,
            subtitle = metadata.artist?.toString().orEmpty(),
            isPlaying = player.isPlaying,
            artworkUri = metadata.artworkUri?.toString(),
        )
    }

    private fun ensurePlaybackVolume(player: Player = activePlayer()) {
        if (sleepFadeInProgress) return
        if (crossfadeController?.isCrossfading == true) return
        if (player.volume < 1f) {
            player.volume = 1f
        }
    }

    private fun restartLocalAudioOutput() {
        if (!::exoPlayer.isInitialized || activePlayer() !== exoPlayer ||
            castTransferJob?.isActive == true || exoPlayer.mediaItemCount == 0
        ) return

        if (sleepFadeInProgress) cancelSleepFadeForInteraction()
        crossfadeController?.onQueueReplaced()
        audioEffects.release()
        try {
            val sessionId = runCatching { audioManager.generateAudioSessionId() }
                .getOrDefault(C.AUDIO_SESSION_ID_UNSET)
            reopenLocalAudioOutput(exoPlayer, sessionId)
        } catch (error: Exception) {
            Log.w(TAG, "Unable to restart the local audio output", error)
        }
    }

    private fun restorePlayerVolumeIfNeeded(player: Player = activePlayer()) {
        sleepFadeOriginalVolume?.let { player.volume = it }
            ?: run {
                if (player.volume < 1f) {
                    player.volume = 1f
                }
            }
        sleepFadeOriginalVolume = null
        sleepFadeInProgress = false
        sleepPauseInProgress = false
    }

    private suspend fun expireSleepTimer() {
        if (sleepFadeInProgress || sleepTimerPreferences.chapterTarget.value != null) return
        val player = activePlayer()
        if (!player.isPlaying) {
            return
        }
        crossfadeController?.onUserSkipOrSeek()
        val originalVolume = 1f
        if (player.volume < originalVolume) {
            player.volume = originalVolume
        }
        sleepFadeInProgress = true
        sleepFadeOriginalVolume = originalVolume
        try {
            if (sleepTimerPreferences.isSleepFadeOutEnabled()) {
                val isAudiobook = audiobookshelfRepository.isAbsTrackId(
                    player.currentMediaItem?.mediaId.orEmpty(),
                )
                fadeSleepTimerVolume(isAudiobook) { volume ->
                    player.volume = originalVolume * volume
                }
            }

            // The normal pause listener would save the pre-rewind position. Suppress that one
            // save so this path persists the rewind instead.
            val trackId = player.currentMediaItem?.mediaId.orEmpty()
            val bookId = audiobookshelfRepository.bookIdFromTrackId(trackId)
            val backtrackMs = sleepTimerPreferences.audiobookSleepRewindMillis()
            val shouldRewind = bookId != null && backtrackMs > 0L
            // Mark only the intentional sleep pause so a user pause during fade cancels instead.
            sleepPauseInProgress = true
            if (shouldRewind) {
                skipNextPauseProgressSave = true
            }
            player.pause()
            // Keep duration armed; clear the clock so the next play starts a fresh countdown.
            sleepTimerPreferences.prepareNextCycle()

            if (!shouldRewind) return
            val rewindBookId = bookId ?: return
            val positionMs = seekAudiobookBack(player, rewindBookId, backtrackMs)
            saveAudiobookProgress(
                mediaItemIndex = player.currentMediaItemIndex,
                positionMs = player.currentPosition,
                allowRewind = true,
                forcedBookTimeMs = positionMs,
            )
        } catch (error: CancellationException) {
            player.volume = originalVolume
            throw error
        } catch (error: Exception) {
            Log.w(TAG, "Sleep timer fade failed", error)
            player.volume = originalVolume
        } finally {
            player.volume = originalVolume
            sleepPauseInProgress = false
            sleepFadeInProgress = false
            sleepFadeOriginalVolume = null
        }
    }

    private fun onPlaybackBecameActive() {
        if (!::sleepTimerPreferences.isInitialized) return
        sleepTimerPreferences.applyAutoSleepSchedule()
        sleepTimerPreferences.onPlaybackStarted()
        scheduleSleepTimer()
    }

    private fun onUserActivity() {
        if (!::sleepTimerPreferences.isInitialized) return
        if (sleepFadeInProgress) {
            cancelSleepFadeForInteraction()
            return
        }
        noteIdleAwareActivity()
    }

    private fun noteIdleAwareActivity() {
        if (!::sleepTimerPreferences.isInitialized) return
        if (sleepTimerPreferences.getMode() != SleepTimerMode.IDLE_AWARE) return
        if (sleepTimerPreferences.activeDurationMinutes() == null) return
        sleepTimerPreferences.restartIdleCountdown()
        scheduleSleepTimer()
    }

    private fun onScreenOff() {
        scheduleSleepTimer()
    }

    private fun cancelSleepFadeForInteraction() {
        if (!sleepFadeInProgress) return
        sleepTimerJob?.cancel()
        restorePlayerVolumeIfNeeded()
        if (sleepTimerPreferences.activeDurationMinutes() != null) {
            sleepTimerPreferences.startCountdownFromNow()
        }
        scheduleSleepTimer()
    }

    private fun pauseForAudioRouteLoss() {
        // Local route loss (unplug headphones, etc.) must not pause Chromecast playback.
        if (usingCastPlayer || CastState.isConnected.value) return
        // Connecting to Android Auto remaps audio devices; don't treat that as "headphones unplugged".
        if (hasAutoController()) return
        if (!::exoPlayer.isInitialized || !exoPlayer.isPlaying) return
        cancelSleepFadeForInteraction()
        exoPlayer.pause()
    }

    private fun initializeCastPlayer() {
        if (castPlayer != null) return
        SoundnavCast.getAsync(
            context = this,
            onReady = { castContext ->
                serviceScope.launch {
                    if (castPlayer != null) return@launch
                    try {
                        val player = CastPlayer(castContext)
                        val listener = object : Player.Listener {
                            override fun onPlayerError(error: PlaybackException) {
                                Log.e(TAG, "CastPlayer error", error)
                                abortCastToLocal(
                                    message = getString(R.string.player_cast_failed),
                                    resumeLocal = true,
                                )
                            }

                            override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                                if (usingCastPlayer) {
                                    syncCurrentIndex(player.currentMediaItem?.mediaId)
                                }
                            }

                            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                                if (usingCastPlayer) {
                                    flushLocalListening(continueIfPlaying = false)
                                    submitPendingMusicScrobble()
                                    syncCurrentIndex(mediaItem?.mediaId)
                                    scheduleMusicQueuePrune()
                                    val song = queue.getOrNull(currentIndex)
                                        ?: mediaItem?.let(::songFromMediaItem)
                                    recordLastPlayedMusicSong(song)
                                    beginMusicScrobbleCandidate(song)
                                    song?.let { applyPlaybackSpeedForQueue(listOf(it), player) }
                                    scheduleNextAudiobookDownload()
                                    if (player.isPlaying) {
                                        beginLocalListeningSegment()
                                    }
                                }
                            }

                            override fun onPlaybackStateChanged(playbackState: Int) {
                                if (!usingCastPlayer) return
                                if (
                                    playbackState == Player.STATE_ENDED &&
                                    player.mediaItemCount == 0 &&
                                    queue.isNotEmpty()
                                ) {
                                    forceRestoreLocalPlayer(resumeLocal = false)
                                } else if (playbackState == Player.STATE_ENDED) {
                                    continueWithSimilarMusic(player)
                                }
                            }

                            override fun onPositionDiscontinuity(
                                oldPosition: Player.PositionInfo,
                                newPosition: Player.PositionInfo,
                                reason: Int,
                            ) {
                                handleChapterSleepDiscontinuity(player, oldPosition, newPosition, reason)
                            }

                            override fun onEvents(player: Player, events: Player.Events) {
                                updateChapterSleepForEvents(player, events)
                                if (
                                    !usingCastPlayer ||
                                    !events.containsAny(
                                        Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
                                        Player.EVENT_REPEAT_MODE_CHANGED,
                                    )
                                ) {
                                    return
                                }
                                updatePlayerCustomLayout()
                            }
                        }
                        castPlayerListener = listener
                        player.addListener(listener)
                        player.setSessionAvailabilityListener(
                            object : SessionAvailabilityListener {
                                override fun onCastSessionAvailable() {
                                    serviceScope.launch {
                                        try {
                                            if (hasAutoController()) {
                                                Log.i(
                                                    TAG,
                                                    "Skipping Cast transfer — Android Auto connected",
                                                )
                                                return@launch
                                            }
                                            transferPlaybackToCast(player)
                                        } catch (error: Throwable) {
                                            Log.e(TAG, "Cast session available handler failed", error)
                                            abortCastToLocal(
                                                message = getString(R.string.player_cast_failed),
                                                resumeLocal = true,
                                            )
                                        }
                                    }
                                }

                                override fun onCastSessionUnavailable() {
                                    serviceScope.launch {
                                        try {
                                            transferPlaybackToLocal(resumeIfNeeded = true)
                                        } catch (error: Throwable) {
                                            Log.e(TAG, "Cast session unavailable handler failed", error)
                                            forceRestoreLocalPlayer(resumeLocal = true)
                                        }
                                    }
                                }
                            },
                        )
                        castPlayer = player
                        if (player.isCastSessionAvailable && !hasAutoController()) {
                            transferPlaybackToCast(player)
                        }
                        Log.i(TAG, "CastPlayer ready")
                    } catch (error: Exception) {
                        Log.w(TAG, "CastPlayer unavailable", error)
                        castPlayer = null
                    }
                }
            },
            onError = { error ->
                Log.w(TAG, "Cast unavailable", error)
                castPlayer = null
            },
        )
    }

    private fun transferPlaybackToCast(player: CastPlayer) {
        if (queue.any { isDeviceMusicTrack(it.id) }) {
            disconnectCast()
            return
        }
        if (usingCastPlayer || !::exoPlayer.isInitialized) return
        if (hasAutoController()) {
            Log.i(TAG, "Skipping Cast transfer while Android Auto is connected")
            return
        }
        val session = mediaLibrarySession ?: return
        castTransferJob?.cancel()
        castWatchdogJob?.cancel()
        castTransferJob = serviceScope.launch {
            val wasPlaying = exoPlayer.isPlaying
            val position = exoPlayer.currentPosition.coerceAtLeast(0L)
            val currentSong = queue.getOrNull(currentIndex)
                ?: queue.getOrNull(exoPlayer.currentMediaItemIndex)
            if (currentSong == null) {
                abortCastToLocal(
                    message = getString(R.string.player_cast_failed),
                    resumeLocal = wasPlaying,
                    endSession = true,
                )
                return@launch
            }
            suppressAudiobookProgressSaves = true
            try {
                // Probe with the current track first so Cast must actually buffer/play before we
                // pause local audio. Loading the full queue here often never reaches READY in time.
                val probeItem = buildMediaItem(currentSong, preferRemote = true, forCast = true)
                player.setMediaItems(listOf(probeItem), /* startIndex= */ 0, position)
                player.prepare()
                if (wasPlaying) {
                    player.play()
                }
                val ready = waitForCastPlayerReady(
                    player = player,
                    timeoutMs = 15_000L,
                    requirePlaying = wasPlaying,
                )
                if (!ready || !player.isCastSessionAvailable || player.playerError != null) {
                    Log.w(
                        TAG,
                        "Cast not ready (state=${player.playbackState}, playing=${player.isPlaying}, " +
                            "session=${player.isCastSessionAvailable}, error=${player.playerError})",
                    )
                    abortCastToLocal(
                        message = getString(R.string.player_cast_failed),
                        resumeLocal = wasPlaying,
                        endSession = true,
                    )
                    return@launch
                }

                val remoteItems = buildMediaItems(queue, preferRemote = true, forCast = true)
                if (remoteItems.isEmpty()) {
                    abortCastToLocal(
                        message = getString(R.string.player_cast_failed),
                        resumeLocal = wasPlaying,
                        endSession = true,
                    )
                    return@launch
                }
                if (remoteItems.size < queue.size) {
                    Log.w(
                        TAG,
                        "Cast queue truncated: built ${remoteItems.size} of ${queue.size} items",
                    )
                }
                val startIndex = remoteItems.indexOfFirst { it.mediaId == currentSong.id }
                    .takeIf { it >= 0 }
                    ?: 0

                // Probe proved Cast is reachable. Reload the full queue using the preserved
                // *local* position — Cast receivers often reset currentPosition to 0 on reload,
                // and syncing that would rewind progress by an entire file (often ~1-3 hours).
                exoPlayer.pause()
                player.setMediaItems(remoteItems, startIndex, position)
                player.prepare()
                if (wasPlaying && !player.isPlaying) {
                    player.play()
                }
                session.setPlayer(player)
                usingCastPlayer = true
                syncCurrentIndex(currentSong.id)
                CastState.setConnected(
                    connected = true,
                    deviceName = castDeviceFriendlyName(this@SoundnavMusicService),
                )
                startCastPlaybackWatchdog(wasPlaying = wasPlaying)
            } catch (error: Throwable) {
                Log.e(TAG, "Failed to transfer playback to Cast", error)
                abortCastToLocal(
                    message = getString(R.string.player_cast_failed),
                    resumeLocal = wasPlaying,
                    endSession = true,
                )
            } finally {
                suppressAudiobookProgressSaves = false
            }
        }
    }

    /**
     * Wait until Cast has really loaded media. Do **not** treat [Player.STATE_BUFFERING] as
     * success — that is how audio was lost on both phone and Google Home speakers.
     */
    private suspend fun waitForCastPlayerReady(
        player: CastPlayer,
        timeoutMs: Long,
        requirePlaying: Boolean,
    ): Boolean {
        return withTimeoutOrNull(timeoutMs) {
            var sawReady = false
            var positionAtReady = 0L
            while (true) {
                if (player.playerError != null) return@withTimeoutOrNull false
                if (!player.isCastSessionAvailable) return@withTimeoutOrNull false
                when (player.playbackState) {
                    Player.STATE_READY -> {
                        if (!requirePlaying) return@withTimeoutOrNull true
                        if (player.isPlaying) return@withTimeoutOrNull true
                        if (!sawReady) {
                            sawReady = true
                            positionAtReady = player.currentPosition
                        } else if (player.currentPosition > positionAtReady + 250L) {
                            return@withTimeoutOrNull true
                        }
                    }
                    Player.STATE_ENDED -> return@withTimeoutOrNull true
                    Player.STATE_IDLE -> {
                        if (player.playerError != null) return@withTimeoutOrNull false
                    }
                    else -> Unit
                }
                delay(200)
            }
            @Suppress("UNREACHABLE_CODE")
            false
        } ?: false
    }

    private fun startCastPlaybackWatchdog(wasPlaying: Boolean) {
        castWatchdogJob?.cancel()
        castWatchdogJob = serviceScope.launch {
            delay(CAST_POST_SWAP_WATCHDOG_MS)
            if (!usingCastPlayer) return@launch
            val cast = castPlayer ?: return@launch
            val stuckBuffering = cast.playbackState == Player.STATE_BUFFERING && !cast.isPlaying
            val errorState = cast.playerError != null
            val lostMediaWhileCasting = cast.playbackState == Player.STATE_IDLE &&
                cast.mediaItemCount == 0 &&
                wasPlaying
            if (stuckBuffering || errorState || lostMediaWhileCasting) {
                Log.w(
                    TAG,
                    "Cast watchdog abort (state=${cast.playbackState}, playing=${cast.isPlaying}, " +
                        "error=${cast.playerError})",
                )
                abortCastToLocal(
                    message = getString(R.string.player_cast_failed),
                    resumeLocal = wasPlaying,
                    endSession = true,
                )
            }
        }
    }

    private fun disconnectCast() {
        if (!usingCastPlayer) {
            runCatching {
                SoundnavCast.getOrNull()
                    ?.sessionManager
                    ?.endCurrentSession(/* stopCasting= */ true)
            }
            CastState.setConnected(false)
            return
        }
        transferPlaybackToLocal(resumeIfNeeded = false)
        runCatching {
            SoundnavCast.getOrNull()
                ?.sessionManager
                ?.endCurrentSession(/* stopCasting= */ true)
        }
    }

    private fun transferPlaybackToLocal(resumeIfNeeded: Boolean = true) {
        castTransferJob?.cancel()
        castTransferJob = null
        castWatchdogJob?.cancel()
        castWatchdogJob = null
        if (!::exoPlayer.isInitialized) return
        val cast = castPlayer
        val wasPlaying = cast?.isPlaying == true || (resumeIfNeeded && usingCastPlayer)
        val index = when {
            cast != null && cast.mediaItemCount > 0 -> {
                val castId = cast.currentMediaItem?.mediaId
                queue.indexOfFirst { it.id == castId }.takeIf { it >= 0 }
                    ?: currentIndex.coerceAtLeast(0)
            }
            else -> currentIndex.coerceAtLeast(0)
        }
        val position = cast?.currentPosition?.coerceAtLeast(0L)
            ?: exoPlayer.currentPosition.coerceAtLeast(0L)
        forceRestoreLocalPlayer(
            resumeLocal = wasPlaying,
            seekIndex = index,
            seekPositionMs = position,
        )
        // Clear remote items so a later reconnect starts clean.
        runCatching {
            cast?.stop()
            cast?.clearMediaItems()
        }
        CastState.setConnected(false)
    }

    private fun abortCastToLocal(
        message: String,
        resumeLocal: Boolean,
        endSession: Boolean = true,
    ) {
        castTransferJob?.cancel()
        castTransferJob = null
        castWatchdogJob?.cancel()
        castWatchdogJob = null
        Log.w(TAG, "Aborting cast: $message")
        val cast = castPlayer
        val index = when {
            cast != null && cast.mediaItemCount > 0 -> {
                val castId = cast.currentMediaItem?.mediaId
                queue.indexOfFirst { it.id == castId }.takeIf { it >= 0 }
                    ?: currentIndex.coerceAtLeast(0)
            }
            queue.isNotEmpty() -> currentIndex.coerceAtLeast(0)
            else -> null
        }
        val position = cast?.currentPosition?.coerceAtLeast(0L)
            ?: if (::exoPlayer.isInitialized) exoPlayer.currentPosition.coerceAtLeast(0L) else 0L
        forceRestoreLocalPlayer(
            resumeLocal = resumeLocal,
            seekIndex = index,
            seekPositionMs = position,
        )
        runCatching {
            castPlayer?.stop()
            castPlayer?.clearMediaItems()
        }
        if (endSession) {
            runCatching {
                SoundnavCast.getOrNull()
                    ?.sessionManager
                    ?.endCurrentSession(/* stopCasting= */ true)
            }
        }
        CastState.reportFailure(message)
    }

    private fun forceRestoreLocalPlayer(
        resumeLocal: Boolean,
        seekIndex: Int? = null,
        seekPositionMs: Long? = null,
    ) {
        if (!::exoPlayer.isInitialized) return
        val session = mediaLibrarySession
        try {
            val alreadyBoundToExo = session?.player === exoPlayer
            val alreadyOnLocal = !usingCastPlayer && alreadyBoundToExo
            if (alreadyOnLocal) {
                // Do not call session.setPlayer(exoPlayer) when already bound — that
                // resets Media3's legacy Auto bridge and drops play/pause control.
                usingCastPlayer = false
                CastState.setConnected(false)
                if (
                    seekIndex != null &&
                    seekPositionMs != null &&
                    exoPlayer.mediaItemCount > 0
                ) {
                    val safeIndex = seekIndex.coerceIn(0, exoPlayer.mediaItemCount - 1)
                    exoPlayer.seekTo(safeIndex, seekPositionMs.coerceAtLeast(0L))
                    currentIndex = queue.indexOfFirst {
                        it.id == exoPlayer.getMediaItemAt(safeIndex).mediaId
                    }.takeIf { it >= 0 } ?: safeIndex.coerceIn(0, queue.lastIndex.coerceAtLeast(0))
                }
                if (resumeLocal && exoPlayer.mediaItemCount > 0 && !exoPlayer.isPlaying) {
                    exoPlayer.play()
                }
                return
            }
            if (queue.isNotEmpty()) {
                val safeIndex = (seekIndex ?: currentIndex.coerceAtLeast(0))
                    .coerceIn(0, queue.lastIndex)
                val items = buildMediaItems(queue, preferRemote = false)
                if (items.isNotEmpty()) {
                    val mappedIndex = items.indexOfFirst {
                        it.mediaId == queue[safeIndex].id
                    }.takeIf { it >= 0 } ?: safeIndex.coerceIn(0, items.lastIndex)
                    val position = seekPositionMs?.coerceAtLeast(0L)
                        ?: exoPlayer.currentPosition.coerceAtLeast(0L)
                    exoPlayer.setMediaItems(items, mappedIndex, position)
                    exoPlayer.prepare()
                    currentIndex = queue.indexOfFirst { it.id == items[mappedIndex].mediaId }
                        .takeIf { it >= 0 } ?: safeIndex
                }
            }
            if (!alreadyBoundToExo) {
                session?.setPlayer(exoPlayer)
            }
            usingCastPlayer = false
            CastState.setConnected(false)
            if (resumeLocal && exoPlayer.mediaItemCount > 0) {
                exoPlayer.play()
            }
        } catch (error: Throwable) {
            Log.e(TAG, "Failed to restore local player after cast", error)
            if (session?.player !== exoPlayer) {
                runCatching { session?.setPlayer(exoPlayer) }
            }
            usingCastPlayer = false
            CastState.setConnected(false)
            if (resumeLocal && exoPlayer.mediaItemCount > 0) {
                runCatching { exoPlayer.play() }
            }
        }
    }

    private fun registerPhoneAndAudioRouteMonitors() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(phoneStateReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(phoneStateReceiver, filter)
        }
        audioManager.registerAudioDeviceCallback(audioDeviceCallback, null)
    }

    private fun unregisterPhoneAndAudioRouteMonitors() {
        runCatching { unregisterReceiver(phoneStateReceiver) }
        runCatching { audioManager.unregisterAudioDeviceCallback(audioDeviceCallback) }
    }

    private fun isDisconnectingPersonalAudioDevice(device: AudioDeviceInfo): Boolean {
        return device.type in PERSONAL_AUDIO_DEVICE_TYPES
    }

    private fun seekAudiobookBack(player: Player, bookId: String, backtrackMs: Long): Long {
        var index = player.currentMediaItemIndex
        var positionMs = player.currentPosition.coerceAtLeast(0L)
        var remainingBacktrackMs = backtrackMs
        while (
            positionMs < remainingBacktrackMs &&
            index > 0 &&
            queue.getOrNull(index - 1)?.let {
                audiobookshelfRepository.bookIdFromTrackId(it.id) == bookId
            } == true
        ) {
            remainingBacktrackMs -= positionMs
            index--
            positionMs = queue[index].duration?.times(1_000L) ?: 0L
        }
        val targetPositionMs = (positionMs - remainingBacktrackMs).coerceAtLeast(0L)
        player.seekTo(index, targetPositionMs)
        return queue
            .take(index)
            .asReversed()
            .takeWhile { audiobookshelfRepository.bookIdFromTrackId(it.id) == bookId }
            .sumOf { it.duration?.times(1_000L) ?: 0L } + targetPositionMs
    }

    private fun applyPlaybackSpeedForQueue(songs: List<Song>, player: Player) {
        if (!::audiobooksPreferenceStore.isInitialized) return
        val isAudiobook = songs.any { audiobookshelfRepository.isAbsTrackId(it.id) }
        val speed = if (isAudiobook) {
            songs.firstNotNullOfOrNull { audiobookshelfRepository.bookIdFromTrackId(it.id) }
                ?.let(audiobooksPreferenceStore::getPlaybackSpeedForBook)
                ?: audiobooksPreferenceStore.getDefaultPlaybackSpeed()
        } else {
            1f
        }
        player.playbackParameters = PlaybackParameters(speed)
    }

    private fun audiobookDurationMs(bookId: String): Long? {
        val bookTracks = queue.filter { audiobookshelfRepository.bookIdFromTrackId(it.id) == bookId }
        if (bookTracks.isEmpty()) return null
        if (bookTracks.any { (it.duration ?: 0) <= 0 }) {
            Log.w(TAG, "Audiobook duration incomplete for $bookId; refusing progress write")
            return null
        }
        return bookTracks.sumOf { it.duration!!.times(1_000L) }
    }

    private fun audiobookCurrentTimeMs(
        bookId: String,
        mediaItemIndex: Int,
        positionMs: Long,
    ): Long? {
        val priorTracks = queue
            .take(mediaItemIndex.coerceAtLeast(0))
            .filter { audiobookshelfRepository.bookIdFromTrackId(it.id) == bookId }
        if (priorTracks.any { (it.duration ?: 0) <= 0 }) {
            Log.w(TAG, "Skipping progress save: missing prior track duration for $bookId")
            return null
        }
        return priorTracks.sumOf { it.duration!!.times(1_000L) } + positionMs.coerceAtLeast(0L)
    }

    private fun saveCurrentAudiobookProgress(player: Player, closeSession: Boolean = false) {
        saveAudiobookProgress(
            mediaItemIndex = player.currentMediaItemIndex,
            positionMs = player.currentPosition,
            closeSession = closeSession,
        )
    }

    private fun saveAudiobookProgress(
        mediaItemIndex: Int,
        positionMs: Long,
        allowRewind: Boolean = false,
        forcedBookTimeMs: Long? = null,
        closeSession: Boolean = false,
    ) {
        if (suppressAudiobookProgressSaves && forcedBookTimeMs == null) return
        val track = queue.getOrNull(mediaItemIndex) ?: run {
            if (closeSession) closeAbsPlaybackSessionAsync()
            return
        }
        val bookId = audiobookshelfRepository.bookIdFromTrackId(track.id) ?: run {
            if (closeSession) closeAbsPlaybackSessionAsync()
            return
        }
        val durationMs = audiobookDurationMs(bookId) ?: run {
            if (closeSession) closeAbsPlaybackSessionAsync()
            return
        }
        val currentTimeMs = forcedBookTimeMs
            ?: audiobookCurrentTimeMs(bookId, mediaItemIndex, positionMs)
            ?: run {
                if (closeSession) closeAbsPlaybackSessionAsync()
                return
            }
        if (durationMs <= 0L) {
            if (closeSession) closeAbsPlaybackSessionAsync()
            return
        }
        val currentTimeSeconds = currentTimeMs / 1_000.0
        val durationSeconds = durationMs / 1_000.0
        val connectionScope = audiobookProgressStore.currentScope()
        serviceScope.launch {
            val snapshot = try {
                // Preserve event order even if disk I/O for a previous seek is still running.
                audiobookLocalSaveMutex.withLock {
                    withContext(Dispatchers.IO) {
                        audiobookProgressStore.recordProgress(
                            bookId, currentTimeSeconds, durationSeconds, allowRewind, connectionScope,
                            bookTitle = track.album ?: track.title,
                        )
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e(TAG, "Could not persist local audiobook position", error)
                return@launch
            } ?: run {
                if (closeSession) closeAbsPlaybackSessionAsync()
                return@launch
            }
            // Schedule before network I/O; a failed request or process restart keeps this entry.
            se.soundnav.app.data.sync.AudiobookProgressSyncWorker.schedule(this@SoundnavMusicService)
            audiobookProgressMutex.withLock {
                if (!audiobookProgressStore.isCurrent(snapshot)) return@withLock
                try {
                    (application as SoundnavApplication).container.audiobookProgressSync.syncLocked(snapshot) { checked ->
                        ensureAbsPlaybackSession(bookId, checked.scope)
                        val sessionId = absPlaybackSessionId
                        val nowElapsed = SystemClock.elapsedRealtime()
                        val listenedSeconds = if (absSessionLastSyncElapsedMs > 0L) {
                            ((nowElapsed - absSessionLastSyncElapsedMs) / 1_000.0).coerceAtLeast(0.0)
                        } else 0.0
                        absSessionLastSyncElapsedMs = nowElapsed
                        if (sessionId != null && listenedSeconds > 0.05) {
                            audiobookshelfRepository.syncListeningSession(
                                sessionId, checked.currentTimeSeconds, listenedSeconds,
                                checked.durationSeconds, expectedScope = checked.scope,
                            )
                        } else {
                            audiobookshelfRepository.reportProgress(
                                bookId, checked.currentTimeSeconds, checked.durationSeconds,
                                expectedScope = checked.scope,
                            )
                        }
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    // Do not count time spent disconnected/paused as a later session increment.
                    absSessionLastSyncElapsedMs = 0L
                    if (error is se.soundnav.app.data.audiobookshelf.AudiobookshelfException &&
                        error.statusCode in listOf(401, 403, 404)) {
                        absPlaybackSessionId = null
                        absPlaybackSessionBookId = null
                        absPlaybackSessionScope = null
                    }
                    Log.w(TAG, "Audiobook position saved locally; server sync pending", error)
                } finally {
                    if (closeSession) closeAbsPlaybackSession()
                }
            }
        }
    }

    private fun startAudiobookProgressSync() {
        audiobookProgressJob?.cancel()
        audiobookProgressJob = serviceScope.launch {
            while (true) {
                delay(AUDIOBOOK_PROGRESS_SYNC_INTERVAL_MS)
                val player = mediaLibrarySession?.player ?: exoPlayer
                if (player.isPlaying) {
                    saveCurrentAudiobookProgress(player)
                }
            }
        }
    }

    private suspend fun ensureAbsPlaybackSession(bookId: String, scope: String) {
        if (!::audiobookshelfRepository.isInitialized) return
        if (absPlaybackSessionId != null && absPlaybackSessionBookId == bookId && absPlaybackSessionScope == scope) return
        if (absPlaybackSessionId != null) {
            closeAbsPlaybackSession()
        }
        val session = audiobookshelfRepository.openListeningSession(bookId, expectedScope = scope)
        absPlaybackSessionId = session.id
        absPlaybackSessionBookId = session.bookId
        absPlaybackSessionScope = scope
        absSessionLastSyncElapsedMs = SystemClock.elapsedRealtime()
    }

    private fun closeAbsPlaybackSessionAsync() {
        if (absPlaybackSessionId == null) return
        serviceScope.launch {
            audiobookProgressMutex.withLock {
                closeAbsPlaybackSession()
            }
        }
    }

    private suspend fun closeAbsPlaybackSession() {
        val sessionId = absPlaybackSessionId ?: return
        val sessionScope = absPlaybackSessionScope
        absPlaybackSessionScope = null
        absPlaybackSessionId = null
        absPlaybackSessionBookId = null
        absSessionLastSyncElapsedMs = 0L
        runCatching {
            audiobookshelfRepository.closeListeningSession(sessionId, expectedScope = sessionScope)
        }.onFailure { error ->
            Log.w(TAG, "Could not close audiobook playback session", error)
        }
    }

    private fun startLocalListeningSync() {
        localListeningJob?.cancel()
        localListeningJob = serviceScope.launch {
            while (true) {
                delay(LOCAL_LISTENING_FLUSH_INTERVAL_MS)
                val player = activePlayer()
                if (player.isPlaying) {
                    if (localListeningSegmentStartMs <= 0L) {
                        beginLocalListeningSegment()
                    } else {
                        flushLocalListening(continueIfPlaying = true)
                    }
                } else if (localListeningSegmentStartMs > 0L) {
                    flushLocalListening(continueIfPlaying = false)
                }
            }
        }
    }

    /** Keeps the server play queue fresh while music plays (also covers Cast, which has no exoPlayer events). */
    private fun startMusicQueueSync() {
        musicQueueSyncJob?.cancel()
        musicQueueSyncJob = serviceScope.launch {
            while (true) {
                delay(MUSIC_QUEUE_SYNC_INTERVAL_MS)
                if (activePlayer().isPlaying) {
                    musicQueuePlayedSinceSave = true
                    saveMusicQueueToServer()
                }
            }
        }
    }

    /**
     * Saves the music queue on Navidrome (Subsonic `savePlayQueue`) so other devices can continue
     * it. Only after something actually played here, so restoring a paused queue never overwrites
     * what another device saved. Audiobook and on-device tracks are left out.
     */
    private fun saveMusicQueueToServer() {
        if (!::musicPreferenceStore.isInitialized || !musicPreferenceStore.isQueueSyncEnabled()) return
        if (!musicQueuePlayedSinceSave || credentialsStore.getCredentials() == null) return
        val player = activePlayer()
        val current = queue.getOrNull(currentIndex) ?: return
        fun isServerTrack(id: String) = !audiobookshelfRepository.isAbsTrackId(id) && !isDeviceMusicTrack(id)
        if (!isServerTrack(current.id)) return
        val ids = queue.map { it.id }.filter(::isServerTrack)
        val positionMs = player.currentPosition.coerceAtLeast(0L)
        val signature = "${ids.hashCode()}|${current.id}|${positionMs / 5_000L}"
        if (signature == lastSavedMusicQueueSignature) return
        lastSavedMusicQueueSignature = signature
        if (!player.isPlaying) musicQueuePlayedSinceSave = false
        val clientName = deviceHandoffStore.musicClientName()
        serviceScope.launch {
            musicQueueSaveMutex.withLock {
                try {
                    repository.savePlayQueue(ids, current.id, positionMs, clientName)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    Log.w(TAG, "Could not save play queue", error)
                    if (lastSavedMusicQueueSignature == signature) lastSavedMusicQueueSignature = null
                }
            }
        }
    }

    private fun beginLocalListeningSegment() {
        if (!::localListeningStatsStore.isInitialized || !::exoPlayer.isInitialized) return
        val song = queue.getOrNull(currentIndex)
            ?: activePlayer().currentMediaItem?.let(::songFromMediaItem)
            ?: return
        val isAbs = audiobookshelfRepository.isAbsTrackId(song.id)
        localListeningItemId = if (isAbs) {
            audiobookshelfRepository.bookIdFromTrackId(song.id) ?: song.id
        } else {
            song.id
        }
        localListeningTitle = song.displayTitle.ifBlank { "Unknown" }
        localListeningSubtitle = song.artist
        localListeningKind = when {
            isAbs -> LocalListeningKind.Audiobook
            isDeviceMusicTrack(song.id) -> LocalListeningKind.Local
            else -> LocalListeningKind.Music
        }
        localListeningSegmentStartMs = System.currentTimeMillis()
        localListeningPlayCounted = false
    }

    private fun flushLocalListening(continueIfPlaying: Boolean) {
        if (!::localListeningStatsStore.isInitialized) return
        val startMs = localListeningSegmentStartMs
        val itemId = localListeningItemId
        if (startMs <= 0L || itemId.isNullOrBlank()) {
            localListeningSegmentStartMs = 0L
            return
        }
        val now = System.currentTimeMillis()
        val seconds = ((now - startMs) / 1_000L).coerceAtLeast(0L)
        if (seconds >= MIN_LOCAL_LISTENING_SECONDS) {
            val countPlay = !localListeningPlayCounted && seconds >= MIN_LOCAL_LISTENING_PLAY_SECONDS
            if (countPlay) {
                localListeningPlayCounted = true
            }
            localListeningStatsStore.recordListening(
                itemId = itemId,
                title = localListeningTitle.orEmpty().ifBlank { "Unknown" },
                subtitle = localListeningSubtitle,
                kind = localListeningKind,
                seconds = seconds,
                atMillis = now,
                countPlay = countPlay,
            )
        }
        val stillPlaying = continueIfPlaying && ::exoPlayer.isInitialized && activePlayer().isPlaying
        localListeningSegmentStartMs = if (stillPlaying) now else 0L
        if (!stillPlaying) {
            localListeningPlayCounted = false
        }
    }

    private suspend fun loadArtworkBytes(url: String?): ByteArray? {
        if (url.isNullOrBlank()) return null
        artworkCache.get(url)?.let { return it }
        val bytes = withContext(Dispatchers.IO) {
            repository.downloadUrlBytes(url)
        } ?: return null
        artworkCache.put(url, bytes)
        return bytes
    }

    private fun applyArtworkUri(
        builder: MediaMetadata.Builder,
        artworkUrl: String?,
        httpOnly: Boolean = false,
    ) {
        if (artworkUrl.isNullOrBlank()) return
        if (httpOnly &&
            !artworkUrl.startsWith("http://") &&
            !artworkUrl.startsWith("https://")
        ) {
            return
        }
        builder.setArtworkUri(android.net.Uri.parse(artworkUrl))
    }

    private fun applyArtworkForBrowse(
        builder: MediaMetadata.Builder,
        artworkUrl: String?,
    ) {
        applyArtworkUri(builder, artworkUrl)
        if (artworkUrl == null) return
        artworkCache.get(artworkUrl)?.let { artworkBytes ->
            builder.setArtworkData(artworkBytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
        }
        // Also check sized browse URL key used by Auto embedding.
        artworkCache.get(browseSizedCoverUrl(artworkUrl))?.let { artworkBytes ->
            builder.setArtworkData(artworkBytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
        }
    }

    private fun browseSizedCoverUrl(url: String): String {
        if (!url.contains("getCoverArt", ignoreCase = true)) return url
        if (url.contains("size=", ignoreCase = true)) return url
        return "$url&size=$AUTO_BROWSE_COVER_SIZE"
    }

    private fun hasAutoController(): Boolean {
        val session = mediaLibrarySession ?: return false
        return session.connectedControllers.any { controller ->
            isAutomotiveBrowser(session, controller)
        }
    }

    private fun isAutomotiveBrowser(
        session: MediaSession,
        browser: MediaSession.ControllerInfo,
    ): Boolean {
        if (session.isAutomotiveController(browser) || session.isAutoCompanionController(browser)) {
            return true
        }
        // Some AA / OEM builds don't match Media3's package helpers.
        val pkg = browser.packageName
        return pkg == "com.google.android.projection.gearhead" ||
            pkg == "com.android.car.media" ||
            pkg == "com.android.car.carlauncher" ||
            pkg.contains("android.auto", ignoreCase = true) ||
            pkg.contains("projection.gearhead", ignoreCase = true)
    }

    /**
     * Android Auto cannot reliably fetch LAN/`http` cover URLs from the car. Embed bytes
     * before returning browse children so artwork shows immediately.
     */
    private suspend fun withEmbeddedBrowseArtwork(items: List<MediaItem>): List<MediaItem> {
        if (items.isEmpty()) return items
        return coroutineScope {
            items.map { item ->
                async(Dispatchers.IO) {
                    autoArtworkSemaphore.withPermit {
                        embedArtworkInBrowseItem(item)
                    }
                }
            }.awaitAll()
        }
    }

    private suspend fun embedArtworkInBrowseItem(item: MediaItem): MediaItem {
        if (item.mediaMetadata.artworkData != null) return item
        val url = item.mediaMetadata.artworkUri?.toString() ?: return item
        if (!url.startsWith("http://") && !url.startsWith("https://")) return item
        val bytes = withTimeoutOrNull(AUTO_ARTWORK_TIMEOUT_MS) {
            loadArtworkBytes(browseSizedCoverUrl(url))
                ?: loadArtworkBytes(url)
        } ?: return item
        if (bytes.size > AUTO_ARTWORK_MAX_BYTES) return item
        return item.buildUpon()
            .setMediaMetadata(
                item.mediaMetadata.buildUpon()
                    .setArtworkData(bytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
                    .build(),
            )
            .build()
    }

    /**
     * CastPlayer cannot serve Android Auto. Switch to local ExoPlayer only when needed —
     * calling setPlayer() while already on ExoPlayer disrupts Auto's legacy session bridge.
     */
    private fun ensureLocalPlayerForExternalPlayback(reason: String) {
        if (!::exoPlayer.isInitialized) return
        val session = mediaLibrarySession ?: return
        if (usingCastPlayer || session.player !== exoPlayer) {
            Log.i(TAG, "Forcing local ExoPlayer ($reason)")
            forceRestoreLocalPlayer(resumeLocal = false)
        }
        // Already on ExoPlayer: do nothing. Re-calling setPlayer() drops Auto control.
    }

    /**
     * Apply a resolved queue to the local player. Prefer letting Media3 apply the
     * onSetMediaItems future when possible; use this when we must start playback ourselves
     * (e.g. after leaving Cast).
     */
    private fun startLocalPlayback(queuePlayback: QueuePlayback) {
        ensureLocalPlayerForExternalPlayback("startLocalPlayback")
        ensurePlaybackVolume(exoPlayer)
        exoPlayer.setMediaItems(
            queuePlayback.mediaItems,
            queuePlayback.startIndex,
            queuePlayback.startPositionMs,
        )
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
        exoPlayer.play()
        Log.i(
            TAG,
            "startLocalPlayback items=${queuePlayback.mediaItems.size} " +
                "start=${queuePlayback.startIndex} state=${exoPlayer.playbackState} " +
                "playWhenReady=${exoPlayer.playWhenReady}",
        )
    }

    private fun ensureLocalPlayerForAutomotive(controller: MediaSession.ControllerInfo) {
        val session = mediaLibrarySession ?: return
        val autoRequest = isAutomotiveBrowser(session, controller)
        val autoConnected = hasAutoController()
        if (!autoRequest && !autoConnected) return
        ensureLocalPlayerForExternalPlayback(
            "Android Auto requestAuto=$autoRequest connected=$autoConnected pkg=${controller.packageName}",
        )
    }

    private fun isAllowedMediaController(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
    ): Boolean {
        if (controller.packageName == packageName) return true
        if (controller.isTrusted) return true
        if (session.isMediaNotificationController(controller)) return true
        if (isAutomotiveBrowser(session, controller)) return true
        // Wear / Bluetooth / OEM media routers that aren't Auto but are platform-trusted above.
        val pkg = controller.packageName
        return pkg == "com.google.android.gms" ||
            pkg == "com.android.bluetooth" ||
            pkg == "com.google.android.bluetooth" ||
            pkg.startsWith("com.google.android.apps.wearable")
    }

    private fun acceptMediaController(session: MediaSession): MediaSession.ConnectionResult {
        // Keep default session+library commands. Replacing them with library-only commands
        // breaks Android Auto's legacy playFromMediaId path.
        val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS
            .buildUpon()
            .add(SessionCommand(COMMAND_SHUFFLE, Bundle.EMPTY))
            .add(SessionCommand(BROWSER_ACTION_PLAY, Bundle.EMPTY))
            .add(SessionCommand(BROWSER_ACTION_SHUFFLE, Bundle.EMPTY))
            .add(SessionCommand(COMMAND_TOGGLE_SHUFFLE, Bundle.EMPTY))
            .add(SessionCommand(COMMAND_CYCLE_REPEAT, Bundle.EMPTY))
            .build()
        return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
            .setAvailablePlayerCommands(
                Player.Commands.Builder()
                    .addAllCommands()
                    .build(),
            )
            .setAvailableSessionCommands(sessionCommands)
            .setCustomLayout(buildPlayerCustomLayout())
            .build()
    }

    /** Now-playing Shuffle / Repeat buttons for Android Auto (and other Media3 controllers). */
    private fun buildPlayerCustomLayout(): ImmutableList<CommandButton> {
        val player = if (::exoPlayer.isInitialized) activePlayer() else null
        val shuffleEnabled = player?.shuffleModeEnabled == true
        val repeatMode = player?.repeatMode ?: Player.REPEAT_MODE_OFF

        val shuffleButton = CommandButton.Builder(
            if (shuffleEnabled) CommandButton.ICON_SHUFFLE_ON else CommandButton.ICON_SHUFFLE_OFF,
        )
            .setSessionCommand(SessionCommand(COMMAND_TOGGLE_SHUFFLE, Bundle.EMPTY))
            .setDisplayName(
                getString(
                    if (shuffleEnabled) R.string.auto_shuffle_on else R.string.auto_shuffle_off,
                ),
            )
            .setCustomIconResId(
                if (shuffleEnabled) R.drawable.ic_auto_shuffle_on else R.drawable.ic_auto_shuffle_off,
            )
            .build()

        val (repeatIcon, repeatLabelRes, repeatIconRes) = when (repeatMode) {
            Player.REPEAT_MODE_ONE -> Triple(
                CommandButton.ICON_REPEAT_ONE,
                R.string.auto_repeat_one,
                R.drawable.ic_auto_repeat_one,
            )
            Player.REPEAT_MODE_ALL -> Triple(
                CommandButton.ICON_REPEAT_ALL,
                R.string.auto_repeat_all,
                R.drawable.ic_auto_repeat_all,
            )
            else -> Triple(
                CommandButton.ICON_REPEAT_OFF,
                R.string.auto_repeat_off,
                R.drawable.ic_auto_repeat_off,
            )
        }
        val repeatButton = CommandButton.Builder(repeatIcon)
            .setSessionCommand(SessionCommand(COMMAND_CYCLE_REPEAT, Bundle.EMPTY))
            .setDisplayName(getString(repeatLabelRes))
            .setCustomIconResId(repeatIconRes)
            .build()

        return ImmutableList.of(shuffleButton, repeatButton)
    }

    private fun updatePlayerCustomLayout() {
        val session = mediaLibrarySession ?: return
        session.setCustomLayout(buildPlayerCustomLayout())
    }

    private fun toggleShuffleMode() {
        val player = activePlayer()
        player.shuffleModeEnabled = !player.shuffleModeEnabled
        updatePlayerCustomLayout()
    }

    private fun cycleRepeatMode() {
        val player = activePlayer()
        player.repeatMode = when (player.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        updatePlayerCustomLayout()
    }

    private fun resourceArtworkUri(@DrawableRes resId: Int): android.net.Uri {
        return android.net.Uri.parse("android.resource://$packageName/$resId")
    }

    /** Global Play / Shuffle actions shown as chrome buttons (like Search) on Auto. */
    private fun customBrowseActionRootList(): ArrayList<Bundle> {
        return arrayListOf(
            Bundle().apply {
                putString(EXTRAS_KEY_CUSTOM_BROWSER_ACTION_ID, BROWSER_ACTION_PLAY)
                putString(
                    EXTRAS_KEY_CUSTOM_BROWSER_ACTION_LABEL,
                    getString(R.string.auto_play_all),
                )
                putString(
                    EXTRAS_KEY_CUSTOM_BROWSER_ACTION_ICON_URI,
                    resourceArtworkUri(R.drawable.ic_auto_play).toString(),
                )
            },
            Bundle().apply {
                putString(EXTRAS_KEY_CUSTOM_BROWSER_ACTION_ID, BROWSER_ACTION_SHUFFLE)
                putString(
                    EXTRAS_KEY_CUSTOM_BROWSER_ACTION_LABEL,
                    getString(R.string.auto_shuffle_all),
                )
                putString(
                    EXTRAS_KEY_CUSTOM_BROWSER_ACTION_ICON_URI,
                    resourceArtworkUri(R.drawable.ic_auto_shuffle).toString(),
                )
            },
        )
    }

    private fun Bundle.putCollectionBrowseActionIds() {
        putStringArrayList(
            DESCRIPTION_EXTRAS_KEY_CUSTOM_BROWSER_ACTION_ID_LIST,
            arrayListOf(BROWSER_ACTION_PLAY, BROWSER_ACTION_SHUFFLE),
        )
        // Songs inside a collection should be list rows, not cover-sized grid tiles
        // (so Play/Shuffle fallbacks also render as compact buttons).
        putInt(
            MediaConstants.EXTRAS_KEY_CONTENT_STYLE_PLAYABLE,
            MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM,
        )
    }

    private fun MediaItem.withCollectionBrowseActions(): MediaItem {
        val extras = Bundle(mediaMetadata.extras ?: Bundle.EMPTY).apply {
            putCollectionBrowseActionIds()
        }
        return buildUpon()
            .setMediaMetadata(
                mediaMetadata.buildUpon()
                    .setExtras(extras)
                    .build(),
            )
            .build()
    }

    private fun scheduleArtworkEmbedding(priorityIndex: Int) {
        // Disabled: embedding covers into the player queue after Auto play was crashing
        // (ExoPlayer accessed off the main thread) and previously blew Binder limits.
        // Browse covers still use withEmbeddedBrowseArtwork; now-playing uses artworkUri.
    }

    private fun scheduleArtworkEmbeddingForCurrentItem() {
        // See scheduleArtworkEmbedding — intentionally a no-op.
    }

    private fun scheduleArtworkEmbeddingForIndex(index: Int) {
        // Kept for call-site compatibility; embedding into the player is disabled.
    }

    private suspend fun embedArtworkAtIndex(player: Player, index: Int) {
        // All ExoPlayer reads/writes must run on the application thread.
        val item = withContext(Dispatchers.Main.immediate) {
            if (index < 0 || index >= player.mediaItemCount) return@withContext null
            val current = player.getMediaItemAt(index)
            if (current.mediaMetadata.artworkData != null) return@withContext null
            current
        } ?: return
        val url = item.mediaMetadata.artworkUri?.toString() ?: return
        val bytes = loadArtworkBytes(browseSizedCoverUrl(url))
            ?: loadArtworkBytes(url)
            ?: return
        if (bytes.size > AUTO_PLAYER_ARTWORK_MAX_BYTES) return
        withContext(Dispatchers.Main.immediate) {
            if (
                index < player.mediaItemCount &&
                player.getMediaItemAt(index).mediaId == item.mediaId
            ) {
                player.replaceMediaItem(
                    index,
                    item.buildUpon()
                        .setMediaMetadata(
                            item.mediaMetadata.buildUpon()
                                .setArtworkData(bytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
                                .build(),
                        )
                        .build(),
                )
            }
        }
    }

    private fun buildMediaItems(
        songs: List<Song>,
        preferRemote: Boolean = false,
        forCast: Boolean = false,
    ): List<MediaItem> {
        return songs.mapNotNull { song ->
            try {
                buildMediaItem(song, preferRemote = preferRemote, forCast = forCast)
            } catch (error: Exception) {
                Log.w(TAG, "Skipping unplayable item ${song.id}", error)
                null
            }
        }
    }

    private fun buildMediaItem(
        song: Song,
        preferRemote: Boolean = false,
        forCast: Boolean = false,
    ): MediaItem {
        if (isDeviceMusicTrack(song.id)) {
            require(!forCast)
            val uri = android.net.Uri.parse(requireNotNull(song.path))
            require(uri.scheme == android.content.ContentResolver.SCHEME_CONTENT)
            return MediaItem.Builder()
                .setMediaId(song.id)
                .setUri(uri)
                .setMediaMetadata(MediaMetadata.Builder().setTitle(song.displayTitle).build())
                .build()
        }
        val artworkUri = coverArtUrlForSong(song, forCast = forCast)
        val musicCastBase = if (forCast) musicCastBaseUrl() else null
        val absCastBase = if (forCast) absCastBaseUrl() else null
        val localUri = if (preferRemote) {
            null
        } else {
            offlineLibrary.localUriForSong(song.id)
        }
        val playbackUri = android.net.Uri.parse(preferLocalAudio(localUri?.toString()) {
            when {
                song.path?.startsWith("http://") == true ||
                    song.path?.startsWith("https://") == true -> {
                    val path = song.path!!
                    if (forCast && absCastBase != null && audiobookshelfRepository.isAbsTrackId(song.id)) {
                        rewriteUrlBase(path, absCastBase)
                    } else if (forCast && musicCastBase != null) {
                        rewriteUrlBaseIfSameHost(path, credentialsStore.getCredentials()?.serverUrl.orEmpty(), musicCastBase)
                    } else {
                        path
                    }
                }
                audiobookshelfRepository.isAbsTrackId(song.id) -> {
                    val path = song.path
                        ?: throw IllegalStateException("Missing audiobook stream URL for ${song.id}")
                    if (forCast && absCastBase != null) rewriteUrlBase(path, absCastBase) else path
                }
                else -> {
                    // Google Home / Cast default receiver is picky: force MP3 transcode when casting
                    // so FLAC/OGG/etc. from Navidrome don't silently fail after session connect.
                    val maxBitRate = if (forCast) {
                        musicPreferenceStore.getMaxBitRateKbps().takeIf { it > 0 } ?: CAST_DEFAULT_BITRATE_KBPS
                    } else {
                        musicPreferenceStore.getMaxBitRateKbps().takeIf { it > 0 }
                    }
                    repository.getStreamUrl(
                        songId = song.id,
                        maxBitRateKbps = maxBitRate,
                        format = if (forCast) "mp3" else null,
                        baseUrlOverride = musicCastBase,
                    )
                }
            }
        })
        val mimeType = if (forCast && !audiobookshelfRepository.isAbsTrackId(song.id)) {
            MimeTypes.AUDIO_MPEG
        } else {
            mimeTypeForSong(song, playbackUri)
        }
        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(song.displayTitle)
            .setArtist(song.artist)
            .setAlbumTitle(song.album)
        val extras = Bundle()
        extras.putString(EXTRA_MUSIC_TAGS, Json.encodeToString(MusicTrackTags(song)))
        song.artistId?.let { artistId ->
            extras.putString(EXTRA_ARTIST_ID, artistId)
        }
        song.duration?.takeIf { it > 0 }?.let { durationSeconds ->
            extras.putInt(EXTRA_DURATION_SECONDS, durationSeconds)
        }
        metadataBuilder.setExtras(extras)
        applyArtworkUri(metadataBuilder, artworkUri, httpOnly = preferRemote)
        // Never embed artworkData on playback-queue items. After Auto browse warms the
        // artwork cache, stuffing multi-hundred-KB bitmaps into every MediaItem blows
        // Media3's ~256KB Binder budget when the legacy session publishes the queue —
        // Auto then shows "doesn't seem to be working right now".
        return MediaItem.Builder()
            .setMediaId(song.id)
            .setUri(playbackUri)
            .setMimeType(mimeType)
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }

    private fun mimeTypeForSong(song: Song, playbackUri: android.net.Uri): String {
        val candidates = listOfNotNull(
            song.path,
            playbackUri.lastPathSegment,
            playbackUri.toString(),
        )
        for (candidate in candidates) {
            val lower = candidate.lowercase()
            when {
                lower.endsWith(".mp3") || lower.contains("format=mp3") ->
                    return MimeTypes.AUDIO_MPEG
                lower.endsWith(".flac") || lower.contains("format=flac") ->
                    return MimeTypes.AUDIO_FLAC
                lower.endsWith(".ogg") || lower.endsWith(".oga") ||
                    lower.contains("format=ogg") || lower.contains("format=opus") ->
                    return MimeTypes.AUDIO_OGG
                lower.endsWith(".m4a") || lower.endsWith(".m4b") || lower.endsWith(".aac") ||
                    lower.endsWith(".mp4") || lower.contains("format=aac") ||
                    lower.contains("format=mp4") ->
                    return MimeTypes.AUDIO_MP4
                lower.endsWith(".wav") || lower.contains("format=wav") ->
                    return MimeTypes.AUDIO_WAV
                lower.endsWith(".webm") ->
                    return MimeTypes.AUDIO_WEBM
            }
        }
        // Subsonic/Navidrome stream endpoints often omit extensions; Chromecast still needs a type.
        return if (audiobookshelfRepository.isAbsTrackId(song.id)) {
            MimeTypes.AUDIO_MP4
        } else {
            MimeTypes.AUDIO_MPEG
        }
    }

    private fun syncInternalQueueFromPlayer(player: Player) {
        if (usingCastPlayer) {
            syncCurrentIndex(player.currentMediaItem?.mediaId)
            return
        }
        if (player.mediaItemCount == 0) {
            // Transient empty timelines during setMediaItems / cast handoff must not wipe
            // the queue while Auto is connected or while we are applying a new playlist.
            if (suppressAudiobookProgressSaves || hasAutoController()) {
                Log.d(TAG, "Ignoring empty player timeline while Auto/queue-swap active")
                return
            }
            queue.clear()
            currentIndex = -1
            return
        }
        val songById = queue.associateBy { it.id }
        val rebuilt = buildList {
            for (index in 0 until player.mediaItemCount) {
                val item = player.getMediaItemAt(index)
                add(songById[item.mediaId] ?: songCache[item.mediaId] ?: songFromMediaItem(item))
            }
        }
        queue.clear()
        queue.addAll(rebuilt)
        syncCurrentIndex(player.currentMediaItem?.mediaId)
    }

    private fun syncCurrentIndex(mediaId: String?) {
        if (mediaId == null) return
        currentIndex = queue.indexOfFirst { it.id == mediaId }
    }

    private fun recordLastPlayedMusicSong(song: Song?) {
        if (song == null || !::lastPlayedSongsStore.isInitialized) return
        if (audiobookshelfRepository.isAbsTrackId(song.id) || isDeviceMusicTrack(song.id)) return
        lastPlayedSongsStore.recordPlay(song)
    }

    private fun beginMusicScrobbleCandidate(song: Song?) {
        if (song == null ||
            !::repository.isInitialized ||
            !::audiobookshelfRepository.isInitialized ||
            (audiobookshelfRepository.isAbsTrackId(song.id) || isDeviceMusicTrack(song.id))
        ) {
            musicScrobbleSongId = null
            return
        }
        musicScrobbleSongId = song.id
        musicScrobbleStartedElapsedMs = SystemClock.elapsedRealtime()
        musicScrobbleDurationMs = (song.duration?.coerceAtLeast(0) ?: 0) * 1_000L
        val songId = song.id
        serviceScope.launch(Dispatchers.IO) {
            repository.scrobble(songId, submission = false)
        }
    }

    private fun submitPendingMusicScrobble() {
        val songId = musicScrobbleSongId ?: return
        musicScrobbleSongId = null
        if (!::repository.isInitialized) return
        val playedMs = (SystemClock.elapsedRealtime() - musicScrobbleStartedElapsedMs).coerceAtLeast(0L)
        val durationMs = musicScrobbleDurationMs
        val longEnough = playedMs >= MUSIC_SCROBBLE_MIN_MS ||
            (durationMs > 0L && playedMs >= durationMs / 2L)
        if (!longEnough) return
        serviceScope.launch(Dispatchers.IO) {
            repository.scrobble(songId, submission = true)
        }
    }

    private fun browseRoot(): MediaItem {
        return MediaItem.Builder()
            .setMediaId(ROOT_ID)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setIsBrowsable(true)
                    .setIsPlayable(false)
                    .setTitle(getString(R.string.app_name))
                    .build(),
            )
            .build()
    }

    private fun browseNode(id: String, title: String): MediaItem {
        return tabNode(
            id = id,
            title = title,
            iconRes = null,
        )
    }

    /**
     * Root children become Android Auto top tabs. Tintable vector icons are required
     * via android.resource:// artwork URIs.
     */
    private fun tabNode(
        id: String,
        title: String,
        @DrawableRes iconRes: Int?,
        browsableChildrenStyle: Int = MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM,
        playableChildrenStyle: Int = MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_GRID_ITEM,
    ): MediaItem {
        val extras = Bundle().apply {
            putInt(
                MediaConstants.EXTRAS_KEY_CONTENT_STYLE_BROWSABLE,
                browsableChildrenStyle,
            )
            putInt(
                MediaConstants.EXTRAS_KEY_CONTENT_STYLE_PLAYABLE,
                playableChildrenStyle,
            )
        }
        val metadataBuilder = MediaMetadata.Builder()
            .setIsBrowsable(true)
            .setIsPlayable(false)
            .setTitle(title)
            .setExtras(extras)
        if (iconRes != null) {
            metadataBuilder.setArtworkUri(
                android.net.Uri.parse("android.resource://$packageName/$iconRes"),
            )
        }
        return MediaItem.Builder()
            .setMediaId(id)
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }

    private fun MediaItem.withGroupTitle(groupTitle: String): MediaItem {
        val extras = Bundle(mediaMetadata.extras ?: Bundle.EMPTY).apply {
            putString(MediaConstants.EXTRAS_KEY_CONTENT_STYLE_GROUP_TITLE, groupTitle)
        }
        return buildUpon()
            .setMediaMetadata(
                mediaMetadata.buildUpon()
                    .setExtras(extras)
                    .build(),
            )
            .build()
    }

    private suspend fun albumToBrowsableItem(album: Album): MediaItem {
        val artworkUri = repository.getCoverArtUrl(album.coverArt ?: album.id)
        val extras = Bundle().apply { putCollectionBrowseActionIds() }
        val metadataBuilder = MediaMetadata.Builder()
            .setIsBrowsable(true)
            .setIsPlayable(false)
            .setMediaType(MediaMetadata.MEDIA_TYPE_ALBUM)
            .setTitle(album.name)
            .setArtist(album.artist)
            .setExtras(extras)
        applyArtworkForBrowse(metadataBuilder, artworkUri)
        return MediaItem.Builder()
            .setMediaId("$PREFIX_ALBUM${album.id}")
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }

    private suspend fun artistToBrowsableItem(artist: Artist): MediaItem {
        val artworkUri = repository.getCoverArtUrl(artist.coverArt ?: artist.id)
        val extras = Bundle().apply { putCollectionBrowseActionIds() }
        val metadataBuilder = MediaMetadata.Builder()
            .setIsBrowsable(true)
            .setIsPlayable(false)
            .setMediaType(MediaMetadata.MEDIA_TYPE_ARTIST)
            .setTitle(artist.name)
            .setExtras(extras)
        applyArtworkForBrowse(metadataBuilder, artworkUri)
        return MediaItem.Builder()
            .setMediaId("$PREFIX_ARTIST${artist.id}")
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }

    private suspend fun playlistToBrowsableItem(playlist: se.soundnav.app.data.network.model.Playlist): MediaItem {
        val artworkUri = repository.getCoverArtUrl(playlist.coverArt ?: playlist.id)
        val extras = Bundle().apply { putCollectionBrowseActionIds() }
        val metadataBuilder = MediaMetadata.Builder()
            .setIsBrowsable(true)
            .setIsPlayable(false)
            .setMediaType(MediaMetadata.MEDIA_TYPE_PLAYLIST)
            .setTitle(playlist.name)
            .setExtras(extras)
        applyArtworkForBrowse(metadataBuilder, artworkUri)
        return MediaItem.Builder()
            .setMediaId("$PREFIX_PLAYLIST${playlist.id}")
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }

    private suspend fun bookToPlayableItem(book: AbsBook): MediaItem {
        browseParentByMediaId["$PREFIX_ABS_BOOK${book.id}"] = "$PREFIX_ABS_BOOK${book.id}"
        val artworkUri = book.coverUrl
        val metadataBuilder = MediaMetadata.Builder()
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .setMediaType(MediaMetadata.MEDIA_TYPE_AUDIO_BOOK)
            .setTitle(book.title)
            .setArtist(book.author ?: book.narrator)
        applyArtworkForBrowse(metadataBuilder, artworkUri)
        return MediaItem.Builder()
            .setMediaId("$PREFIX_ABS_BOOK${book.id}")
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }

    private suspend fun seriesToBrowsableItem(series: AbsSeries): MediaItem {
        val artworkUri = series.coverUrl
        val extras = Bundle().apply { putCollectionBrowseActionIds() }
        val metadataBuilder = MediaMetadata.Builder()
            .setIsBrowsable(true)
            .setIsPlayable(false)
            .setMediaType(MediaMetadata.MEDIA_TYPE_AUDIO_BOOK)
            .setTitle(series.name)
            .setExtras(extras)
        applyArtworkForBrowse(metadataBuilder, artworkUri)
        return MediaItem.Builder()
            .setMediaId("$PREFIX_ABS_SERIES${series.id}")
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }

    private suspend fun songToBrowsableItem(
        song: Song,
        parentId: String? = null,
    ): MediaItem {
        cacheSong(song, parentId)
        val artworkUri = coverArtUrlForSong(song)
        val metadataBuilder = MediaMetadata.Builder()
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
            .setTitle(song.displayTitle)
            .setArtist(song.artist)
            .setAlbumTitle(song.album)
        applyArtworkForBrowse(metadataBuilder, artworkUri)
        if (parentId != null) {
            metadataBuilder.setExtras(
                Bundle().apply {
                    putString(EXTRA_BROWSE_PARENT_ID, parentId)
                },
            )
        }
        // Attach a real stream URI so Auto/legacy clients can play even if extras are dropped.
        val streamUri = runCatching {
            buildMediaItem(song).localConfiguration?.uri
        }.getOrNull()
        val builder = MediaItem.Builder()
            .setMediaId(song.id)
            .setMediaMetadata(metadataBuilder.build())
        if (streamUri != null) {
            builder.setUri(streamUri)
        }
        return builder.build()
    }

    private suspend fun collectionActionItem(
        mediaId: String,
        title: String,
        shuffle: Boolean,
    ): MediaItem {
        // Compact list-row fallback with real icons (not cover-sized empty tiles).
        val iconRes = if (shuffle) R.drawable.ic_auto_shuffle else R.drawable.ic_auto_play
        val extras = Bundle().apply {
            putInt(
                MediaConstants.EXTRAS_KEY_CONTENT_STYLE_SINGLE_ITEM,
                MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM,
            )
        }
        val metadataBuilder = MediaMetadata.Builder()
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .setMediaType(MediaMetadata.MEDIA_TYPE_MIXED)
            .setTitle(title)
            .setArtworkUri(resourceArtworkUri(iconRes))
            .setExtras(extras)
        // Never reuse the browsable parent's mediaId for "Play all".
        val actionId = if (shuffle) "$mediaId$SUFFIX_SHUFFLE" else "$mediaId$SUFFIX_PLAY"
        return MediaItem.Builder()
            .setMediaId(actionId)
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }

    private fun stripCollectionActionSuffix(mediaId: String): String {
        return when {
            mediaId.endsWith(SUFFIX_SHUFFLE) -> mediaId.removeSuffix(SUFFIX_SHUFFLE)
            mediaId.endsWith(SUFFIX_PLAY) -> mediaId.removeSuffix(SUFFIX_PLAY)
            else -> mediaId
        }
    }

    private fun isCollectionActionId(mediaId: String): Boolean {
        return mediaId.endsWith(SUFFIX_PLAY) || mediaId.endsWith(SUFFIX_SHUFFLE)
    }

    private fun coverArtUrlForSong(song: Song, forCast: Boolean = false): String? {
        if (isDeviceMusicTrack(song.id)) return null
        val musicCastBase = if (forCast) musicCastBaseUrl() else null
        val absCastBase = if (forCast) absCastBaseUrl() else null
        val musicPrimary = credentialsStore.getCredentials()?.serverUrl
        return when {
            song.coverArt?.startsWith("http://") == true ||
                song.coverArt?.startsWith("https://") == true -> {
                val cover = song.coverArt!!
                if (forCast && musicCastBase != null && musicPrimary != null) {
                    rewriteUrlBaseIfSameHost(cover, musicPrimary, musicCastBase)
                } else {
                    cover
                }
            }
            audiobookshelfRepository.isAbsTrackId(song.id) ->
                song.coverArt ?: audiobookshelfRepository.bookIdFromTrackId(song.id)
                    ?.let { audiobookshelfRepository.coverUrlForItem(it, absCastBase) }
            else -> {
                val cover = repository.preferredSongCoverUrl(song)
                if (forCast && cover != null && musicCastBase != null && musicPrimary != null) {
                    rewriteUrlBaseIfSameHost(cover, musicPrimary, musicCastBase)
                } else {
                    cover
                }
            }
        }
    }

    private fun musicCastBaseUrl(): String? {
        val creds = credentialsStore.getCredentials() ?: return null
        val preference = appPreferenceStore.getCastServerUrlPreference()
        return resolveCastBaseUrl(
            creds.serverUrl,
            creds.internalUrl,
            creds.externalUrl,
            preference,
        )
    }

    private fun absCastBaseUrl(): String? {
        return audiobookshelfRepository.castBaseUrl(appPreferenceStore.getCastServerUrlPreference())
    }

    private fun songFromMediaItem(item: MediaItem): Song {
        val metadata = item.mediaMetadata
        val extras = metadata.extras
        return Song(
            id = item.mediaId,
            title = metadata.title?.toString().orEmpty().ifBlank { "Unknown" },
            artist = metadata.artist?.toString(),
            album = metadata.albumTitle?.toString(),
            duration = extras?.getInt(EXTRA_DURATION_SECONDS, -1)?.takeIf { it > 0 },
            coverArt = metadata.artworkUri?.toString(),
            path = item.localConfiguration?.uri?.toString(),
        ).let { song -> parseMusicTags(extras?.getString(EXTRA_MUSIC_TAGS))?.applyTo(song) ?: song }
    }

    private fun parseMusicTags(value: String?): MusicTrackTags? =
        value?.let { runCatching { Json.decodeFromString<MusicTrackTags>(it) }.getOrNull() }

    private fun paginate(items: List<MediaItem>, page: Int, pageSize: Int): List<MediaItem> {
        if (pageSize <= 0) return items
        val fromIndex = page * pageSize
        if (fromIndex >= items.size) return emptyList()
        return items.subList(fromIndex, minOf(fromIndex + pageSize, items.size))
    }

    private inner class LibrarySessionCallback : MediaLibrarySession.Callback {

        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            Log.d(
                TAG,
                "Media controller connecting: pkg=${controller.packageName}, " +
                    "trusted=${controller.isTrusted}, ver=${controller.controllerVersion}",
            )
            if (
                (isAutomotiveBrowser(session, controller) ||
                    session.isMediaNotificationController(controller)) &&
                usingCastPlayer
            ) {
                serviceScope.launch {
                    ensureLocalPlayerForExternalPlayback(
                        "onConnect pkg=${controller.packageName}",
                    )
                }
            }
            if (!isAllowedMediaController(session, controller)) {
                Log.w(
                    TAG,
                    "Rejected media controller pkg=${controller.packageName} trusted=${controller.isTrusted}",
                )
                return MediaSession.ConnectionResult.reject()
            }
            return acceptMediaController(session)
        }

        @Suppress("DEPRECATION")
        override fun onPlayerCommandRequest(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            playerCommand: Int,
        ): Int {
            // Never silently drop playFromMediaId / prepare / play from Auto or legacy clients.
            return SessionResult.RESULT_SUCCESS
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            command: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            when (command.customAction) {
                COMMAND_TOGGLE_SHUFFLE -> {
                    toggleShuffleMode()
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                COMMAND_CYCLE_REPEAT -> {
                    cycleRepeatMode()
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
            }
            val browseAction = command.customAction == BROWSER_ACTION_PLAY ||
                command.customAction == BROWSER_ACTION_SHUFFLE
            if (command.customAction != COMMAND_SHUFFLE && !browseAction) {
                return super.onCustomCommand(session, controller, command, args)
            }
            val mediaId = when {
                browseAction ->
                    args.getString(EXTRAS_KEY_CUSTOM_BROWSER_ACTION_MEDIA_ITEM_ID)
                        ?: args.getString(EXTRA_MEDIA_ID)
                else -> args.getString(EXTRA_MEDIA_ID)
            }
            if (mediaId.isNullOrBlank()) {
                return Futures.immediateFuture(
                    SessionResult(SessionResult.RESULT_ERROR_BAD_VALUE),
                )
            }
            val shuffle = command.customAction == BROWSER_ACTION_SHUFFLE ||
                command.customAction == COMMAND_SHUFFLE
            val requestId = when {
                isCollectionActionId(mediaId) -> mediaId
                shuffle -> "$mediaId$SUFFIX_SHUFFLE"
                else -> "$mediaId$SUFFIX_PLAY"
            }
            val future = SettableFuture.create<SessionResult>()
            serviceScope.launch {
                try {
                    ensureLocalPlayerForExternalPlayback(
                        "onCustomCommand action=${command.customAction} mediaId=$mediaId",
                    )
                    val playback = withContext(Dispatchers.IO) {
                        resolvePlaybackRequest(
                            mediaItems = listOf(
                                MediaItem.Builder().setMediaId(requestId).build(),
                            ),
                            startIndex = 0,
                            startPositionMs = 0L,
                        )
                    }
                    val queuePlayback = syncQueue(
                        songs = playback.songs,
                        startIndex = playback.startIndex,
                        startPositionMs = playback.startPositionMs,
                    )
                    if (queuePlayback.mediaItems.isEmpty()) {
                        future.set(SessionResult(SessionResult.RESULT_ERROR_UNKNOWN))
                        return@launch
                    }
                    startLocalPlayback(queuePlayback)
                    scheduleArtworkEmbedding(queuePlayback.startIndex)
                    scheduleSleepTimer()
                    future.set(
                        SessionResult(
                            SessionResult.RESULT_SUCCESS,
                            Bundle().apply {
                                putBoolean(
                                    EXTRAS_KEY_CUSTOM_BROWSER_ACTION_RESULT_SHOW_PLAYING_ITEM,
                                    true,
                                )
                            },
                        ),
                    )
                } catch (error: Exception) {
                    Log.w(TAG, "Failed custom command ${command.customAction} for $mediaId", error)
                    future.set(SessionResult(SessionResult.RESULT_ERROR_UNKNOWN))
                }
            }
            return future
        }

        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<MediaItem>> {
            val rootExtras = Bundle().apply {
                putInt(
                    MediaConstants.EXTRAS_KEY_CONTENT_STYLE_BROWSABLE,
                    MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM,
                )
                putInt(
                    MediaConstants.EXTRAS_KEY_CONTENT_STYLE_PLAYABLE,
                    MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_GRID_ITEM,
                )
                // Play / Shuffle chrome buttons (same affordance class as Search).
                putParcelableArrayList(
                    BROWSER_SERVICE_EXTRAS_KEY_CUSTOM_BROWSER_ACTION_ROOT_LIST,
                    customBrowseActionRootList(),
                )
            }
            val libraryParams = LibraryParams.Builder()
                .setExtras(rootExtras)
                .setOffline(params?.isOffline == true)
                .setRecent(params?.isRecent == true)
                .setSuggested(params?.isSuggested == true)
                .build()
            return Futures.immediateFuture(LibraryResult.ofItem(browseRoot(), libraryParams))
        }

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
            val future = SettableFuture.create<LibraryResult<ImmutableList<MediaItem>>>()
            val forAuto = isAutomotiveBrowser(session, browser)
            serviceScope.launch {
                try {
                    val items = withContext(Dispatchers.IO) {
                        val effectivePage = page.coerceAtLeast(0)
                        val effectivePageSize = pageSize
                            .takeIf { it > 0 }
                            ?: AUTO_LIBRARY_PAGE_SIZE
                        val pageItems = loadChildrenPage(
                            parentId = parentId,
                            page = effectivePage,
                            pageSize = effectivePageSize,
                        )
                        if (forAuto) {
                            withEmbeddedBrowseArtwork(pageItems)
                        } else {
                            pageItems
                        }
                    }
                    future.set(LibraryResult.ofItemList(ImmutableList.copyOf(items), params))
                } catch (error: Exception) {
                    Log.w(TAG, "Failed to load browse children for $parentId", error)
                    future.set(LibraryResult.ofError(LibraryResult.RESULT_ERROR_IO, params))
                }
            }
            return future
        }

        override fun onSearch(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            query: String,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<Void>> {
            val future = SettableFuture.create<LibraryResult<Void>>()
            serviceScope.launch {
                try {
                    val items = withContext(Dispatchers.IO) { searchLibrary(query) }
                    autoSearchCache[query.trim()] = items
                    session.notifySearchResultChanged(browser, query, items.size, params)
                    future.set(LibraryResult.ofVoid())
                } catch (error: Exception) {
                    Log.w(TAG, "Failed Auto search for \"$query\"", error)
                    autoSearchCache.remove(query.trim())
                    future.set(LibraryResult.ofError(LibraryResult.RESULT_ERROR_IO))
                }
            }
            return future
        }

        override fun onGetSearchResult(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            query: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
            val future = SettableFuture.create<LibraryResult<ImmutableList<MediaItem>>>()
            val forAuto = isAutomotiveBrowser(session, browser)
            serviceScope.launch {
                try {
                    val cached = autoSearchCache[query.trim()]
                    val items = withContext(Dispatchers.IO) {
                        val all = cached ?: searchLibrary(query).also {
                            autoSearchCache[query.trim()] = it
                        }
                        val pageItems = paginate(all, page.coerceAtLeast(0), pageSize.takeIf { it > 0 } ?: AUTO_SEARCH_LIMIT)
                        if (forAuto) withEmbeddedBrowseArtwork(pageItems) else pageItems
                    }
                    future.set(LibraryResult.ofItemList(ImmutableList.copyOf(items), params))
                } catch (error: Exception) {
                    Log.w(TAG, "Failed Auto search results for \"$query\"", error)
                    future.set(LibraryResult.ofError(LibraryResult.RESULT_ERROR_IO, params))
                }
            }
            return future
        }

        override fun onGetItem(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            mediaId: String,
        ): ListenableFuture<LibraryResult<MediaItem>> {
            val knownItem = when (mediaId) {
                ROOT_ID -> browseRoot()
                HOME_ID -> tabNode(HOME_ID, getString(R.string.home_title), R.drawable.ic_auto_home)
                LATEST_ID -> tabNode(LATEST_ID, getString(R.string.auto_tab_latest), R.drawable.ic_auto_latest)
                MUSIC_ID -> tabNode(MUSIC_ID, getString(R.string.nav_music), R.drawable.ic_auto_music)
                AUDIOBOOKS_ID -> tabNode(
                    AUDIOBOOKS_ID,
                    getString(R.string.nav_audiobooks),
                    R.drawable.ic_auto_audiobooks,
                )
                DOWNLOADED_ID -> tabNode(
                    DOWNLOADED_ID,
                    getString(R.string.auto_downloaded),
                    R.drawable.ic_auto_downloaded,
                )
                DOWNLOADED_MUSIC_ID -> browseNode(
                    DOWNLOADED_MUSIC_ID,
                    getString(R.string.auto_downloaded_music),
                )
                DOWNLOADED_AUDIOBOOKS_ID -> browseNode(
                    DOWNLOADED_AUDIOBOOKS_ID,
                    getString(R.string.auto_downloaded_audiobooks),
                )
                SETUP_ID -> browseNode(SETUP_ID, getString(R.string.auto_setup_required))
                else -> null
            }
            if (knownItem != null) {
                return Futures.immediateFuture(LibraryResult.ofItem(knownItem, null))
            }
            val future = SettableFuture.create<LibraryResult<MediaItem>>()
            serviceScope.launch {
                try {
                    // Play/Shuffle actions: return a playable stub so Auto does not refuse play.
                    if (isCollectionActionId(mediaId)) {
                        val shuffle = mediaId.endsWith(SUFFIX_SHUFFLE)
                        val title = if (shuffle) {
                            getString(R.string.auto_shuffle_all)
                        } else {
                            getString(R.string.auto_play_all)
                        }
                        future.set(
                            LibraryResult.ofItem(
                                collectionActionItem(
                                    stripCollectionActionSuffix(mediaId),
                                    title,
                                    shuffle,
                                ),
                                null,
                            ),
                        )
                        return@launch
                    }
                    if (mediaId.startsWith(PREFIX_SEARCH_SONG)) {
                        val id = mediaId.removePrefix(PREFIX_SEARCH_SONG)
                        val song = songCache[id] ?: withContext(Dispatchers.IO) { repository.getSong(id) }
                        if (song != null) {
                            future.set(LibraryResult.ofItem(searchBrowseSong(song, excluded = true), null))
                        } else {
                            future.set(LibraryResult.ofError(LibraryResult.RESULT_ERROR_BAD_VALUE))
                        }
                        return@launch
                    }
                    val cachedSong = songCache[mediaId]
                    if (cachedSong != null && musicExclusions.current().hides(cachedSong)) {
                        future.set(LibraryResult.ofError(LibraryResult.RESULT_ERROR_BAD_VALUE))
                        return@launch
                    }
                    if (cachedSong != null) {
                        val playable = runCatching {
                            songToBrowsableItem(
                                cachedSong,
                                browseParentByMediaId[mediaId],
                            )
                        }.getOrNull()
                        if (playable != null) {
                            future.set(LibraryResult.ofItem(playable, null))
                            return@launch
                        }
                    }
                    val item = withContext(Dispatchers.IO) { resolveBrowsableItem(mediaId) }
                    if (item != null) {
                        future.set(LibraryResult.ofItem(item, null))
                    } else {
                        // Android Auto may call getItem before playFromMediaId for songs.
                        val playable = runCatching {
                            resolvePlayableMediaItem(
                                MediaItem.Builder().setMediaId(mediaId).build(),
                            )
                        }.getOrNull()
                        if (playable != null) {
                            future.set(LibraryResult.ofItem(playable, null))
                        } else {
                            future.set(LibraryResult.ofError(LibraryResult.RESULT_ERROR_BAD_VALUE))
                        }
                    }
                } catch (error: Exception) {
                    Log.w(TAG, "Failed to resolve media item $mediaId", error)
                    future.set(LibraryResult.ofError(LibraryResult.RESULT_ERROR_IO))
                }
            }
            return future
        }

        override fun onPlaybackResumption(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
            val future = SettableFuture.create<MediaSession.MediaItemsWithStartPosition>()
            serviceScope.launch {
                try {
                    future.set(resolvePlaybackResumption(isForPlayback = true))
                } catch (error: Exception) {
                    Log.w(TAG, "Playback resumption failed", error)
                    val player = mediaLibrarySession?.player ?: exoPlayer
                    if (player.mediaItemCount > 0 && musicExclusions.current().rules.isEmpty()) {
                        future.set(
                            MediaSession.MediaItemsWithStartPosition(
                                buildMediaItems(queue).toMutableList(),
                                player.currentMediaItemIndex.coerceAtLeast(0),
                                player.currentPosition.coerceAtLeast(0L),
                            ),
                        )
                    } else {
                        future.set(
                            MediaSession.MediaItemsWithStartPosition(
                                mutableListOf(),
                                0,
                                0L,
                            ),
                        )
                    }
                }
            }
            return future
        }

        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
        ): ListenableFuture<MutableList<MediaItem>> {
            val future = SettableFuture.create<MutableList<MediaItem>>()
            serviceScope.launch {
                try {
                    ensureLocalPlayerForExternalPlayback(
                        "onAddMediaItems pkg=${controller.packageName}",
                    )
                    val playback = withContext(Dispatchers.IO) {
                        resolvePlaybackRequest(mediaItems, startIndex = 0, startPositionMs = 0L)
                    }
                    if (playback.songs.isEmpty()) {
                        throw IllegalStateException(
                            "No playable items for add: ${mediaItems.map { it.mediaId }}",
                        )
                    }
                    val queuePlayback = syncQueue(
                        songs = playback.songs,
                        startIndex = playback.startIndex,
                        startPositionMs = playback.startPositionMs,
                    )
                    if (queuePlayback.mediaItems.isEmpty()) {
                        throw IllegalStateException(
                            "Could not build media items for add: ${mediaItems.map { it.mediaId }}",
                        )
                    }
                    future.set(queuePlayback.mediaItems.toMutableList())
                } catch (error: Exception) {
                    Log.e(TAG, "Failed to resolve media items for queue add", error)
                    // Never return URI-less browse items — ExoPlayer can't play them.
                    future.set(mutableListOf())
                }
            }
            return future
        }

        override fun onSetMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
            startIndex: Int,
            startPositionMs: Long,
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
            val future = SettableFuture.create<MediaSession.MediaItemsWithStartPosition>()
            val requestIds = mediaItems.map { it.mediaId }
            Log.i(
                TAG,
                "onSetMediaItems pkg=${controller.packageName} ids=$requestIds " +
                    "startIndex=$startIndex startPositionMs=$startPositionMs " +
                    "usingCast=$usingCastPlayer playerIsExo=${mediaLibrarySession?.player === exoPlayer}",
            )
            serviceScope.launch {
                try {
                    val fromAuto = isAutomotiveBrowser(mediaSession, controller) || hasAutoController()
                    val wasOnCast =
                        usingCastPlayer || mediaLibrarySession?.player !== exoPlayer
                    // Leave Cast if needed — CastPlayer cannot serve Auto play/pause.
                    ensureLocalPlayerForExternalPlayback(
                        "onSetMediaItems pkg=${controller.packageName}",
                    )
                    val safeStartIndex = if (startIndex == C.INDEX_UNSET) 0 else startIndex
                    val safeStartPositionMs =
                        if (startPositionMs == C.TIME_UNSET || startPositionMs < 0L) {
                            0L
                        } else {
                            startPositionMs
                        }
                    val playback = withContext(Dispatchers.IO) {
                        resolvePlaybackRequest(mediaItems, safeStartIndex, safeStartPositionMs)
                    }
                    if (playback.songs.isEmpty()) {
                        throw IllegalStateException(
                            "No playable items resolved for $requestIds",
                        )
                    }
                    val queuePlayback = syncQueue(
                        songs = playback.songs,
                        startIndex = playback.startIndex,
                        startPositionMs = playback.startPositionMs,
                        searchSelection = playback.searchSelection,
                    )
                    if (queuePlayback.mediaItems.isEmpty()) {
                        throw IllegalStateException(
                            "Could not build playable media items for $requestIds " +
                                "(songs=${playback.songs.map { it.id }})",
                        )
                    }
                    ensurePlaybackVolume(exoPlayer)
                    // After leaving Cast, start locally ourselves. Otherwise let Media3 apply
                    // the returned items (double setMediaItems races the Auto legacy bridge).
                    if (wasOnCast) {
                        startLocalPlayback(queuePlayback)
                    }
                    recordLastPlayedMusicSong(queue.getOrNull(queuePlayback.startIndex))
                    Log.i(
                        TAG,
                        "onSetMediaItems resolved ${queuePlayback.mediaItems.size} items, " +
                            "start=${queuePlayback.startIndex} fromAuto=$fromAuto " +
                            "wasOnCast=$wasOnCast " +
                            "uri0=${queuePlayback.mediaItems.firstOrNull()?.localConfiguration?.uri}",
                    )
                    future.set(
                        MediaSession.MediaItemsWithStartPosition(
                            queuePlayback.mediaItems.toMutableList(),
                            queuePlayback.startIndex,
                            queuePlayback.startPositionMs,
                        ),
                    )
                    scheduleArtworkEmbedding(queuePlayback.startIndex)
                    scheduleSleepTimer()
                } catch (error: Exception) {
                    // Media3's Android Auto legacy bridge treats setException as a no-op
                    // (onFailure is empty), which surfaces as "Soundnav is not working right now".
                    Log.e(TAG, "Failed to resolve playback request for $requestIds", error)
                    val lastDitch = runCatching {
                        ensureLocalPlayerForExternalPlayback("onSetMediaItems-fallback")
                        val id = mediaItems.firstOrNull()?.mediaId ?: return@runCatching null
                        if (
                            id.startsWith(PREFIX_ALBUM) ||
                            id.startsWith(PREFIX_ARTIST) ||
                            id.startsWith(PREFIX_PLAYLIST) ||
                            id.startsWith(PREFIX_ABS_BOOK) ||
                            id.startsWith(PREFIX_ABS_SERIES) ||
                            id == SONGS_ID ||
                            isCollectionActionId(id)
                        ) {
                            val playback = withContext(Dispatchers.IO) {
                                resolvePlaybackRequest(mediaItems, 0, 0L)
                            }
                            if (playback.songs.isEmpty()) return@runCatching null
                            val built = syncQueue(
                                playback.songs,
                                playback.startIndex,
                                playback.startPositionMs,
                            )
                            if (built.mediaItems.isEmpty()) return@runCatching null
                            startLocalPlayback(built)
                            built
                        } else {
                            val song = withContext(Dispatchers.IO) {
                                songCache[id] ?: if (musicExclusions.current().rules.isNotEmpty() &&
                                    !audiobookshelfRepository.isAbsTrackId(id)
                                ) {
                                    repository.getSong(id) ?: return@withContext null
                                } else hydrateSongForPlayback(Song(id = id, title = id))
                            } ?: return@runCatching null
                            val built = syncQueue(listOf(song), 0, 0L)
                            if (built.mediaItems.isEmpty()) return@runCatching null
                            startLocalPlayback(built)
                            built
                        }
                    }.onFailure {
                        Log.e(TAG, "Playback fallback failed for $requestIds", it)
                    }.getOrNull()

                    if (lastDitch != null) {
                        future.set(
                            MediaSession.MediaItemsWithStartPosition(
                                lastDitch.mediaItems.toMutableList(),
                                lastDitch.startIndex,
                                lastDitch.startPositionMs,
                            ),
                        )
                    } else {
                        Log.e(TAG, "Playback completely failed for $requestIds")
                        future.set(
                            MediaSession.MediaItemsWithStartPosition(
                                mutableListOf(),
                                0,
                                0L,
                            ),
                        )
                    }
                }
            }
            return future
        }
    }

    private data class PlaybackRequest(
        val songs: List<Song>,
        val startIndex: Int,
        val startPositionMs: Long,
        val searchSelection: Boolean = false,
    )

    private suspend fun resolvePlaybackRequest(
        mediaItems: List<MediaItem>,
        startIndex: Int,
        startPositionMs: Long,
    ): PlaybackRequest {
        if (mediaItems.isEmpty()) {
            return PlaybackRequest(emptyList(), 0, 0L)
        }

        val rawMediaId = mediaItems.first().mediaId
        val shuffle = rawMediaId.endsWith(SUFFIX_SHUFFLE)
        val firstId = stripCollectionActionSuffix(rawMediaId)

        fun shuffledIfNeeded(songs: List<Song>, index: Int): PlaybackRequest {
            return if (shuffle) {
                PlaybackRequest(songs.shuffled(), 0, 0L)
            } else {
                PlaybackRequest(songs, index, startPositionMs.coerceAtLeast(0L))
            }
        }

        return when {
            firstId.startsWith(PREFIX_SEARCH_SONG) && mediaItems.size == 1 -> {
                val id = firstId.removePrefix(PREFIX_SEARCH_SONG)
                val song = songCache[id] ?: repository.getSong(id)
                PlaybackRequest(listOfNotNull(song), 0, 0L, searchSelection = !shuffle && rawMediaId == firstId)
            }
            firstId.startsWith(PREFIX_DOWNLOADED_BOOK) -> {
                val bookId = firstId.removePrefix(PREFIX_DOWNLOADED_BOOK)
                val tracks = offlineLibrary.offlineBookTracks(bookId)
                if (tracks.isEmpty()) return PlaybackRequest(emptyList(), 0, 0L)
                val time = audiobookProgressStore.getCurrentTimeSeconds(bookId) ?: 0.0
                val resume = AbsBook(bookId, tracks.first().album.orEmpty(), currentTimeSeconds = time).resumeStartPosition(tracks)
                lastPlayedAudiobookStore.setLastPlayedBookId(bookId)
                PlaybackRequest(tracks, resume.trackIndex, resume.positionMs)
            }
            firstId.startsWith(PREFIX_ABS_BOOK) -> {
                val bookId = firstId.removePrefix(PREFIX_ABS_BOOK)
                val tracks = offlineLibrary.offlineBookTracks(bookId).ifEmpty { audiobookshelfRepository.getBookTracks(bookId) }
                if (tracks.isEmpty()) {
                    return PlaybackRequest(emptyList(), 0, 0L)
                }
                val book = findAudiobook(bookId)?.let(::applyLocalAudiobookProgressFloor)
                val resume = book?.resumeStartPosition(tracks) ?: AudiobookStartPosition(0, 0L)
                lastPlayedAudiobookStore.setLastPlayedBookId(bookId)
                if (shuffle) {
                    PlaybackRequest(tracks.shuffled(), 0, 0L)
                } else {
                    PlaybackRequest(tracks, resume.trackIndex, resume.positionMs)
                }
            }
            firstId.startsWith(PREFIX_ABS_SERIES) && mediaItems.size == 1 -> {
                val seriesId = firstId.removePrefix(PREFIX_ABS_SERIES)
                val tracks = audiobookshelfRepository.getSeriesBooks(seriesId).flatMap { book ->
                    audiobookshelfRepository.getBookTracks(book.id)
                }
                shuffledIfNeeded(tracks, 0)
            }
            firstId.startsWith(PREFIX_ALBUM) && mediaItems.size == 1 -> {
                val songs = repository.getAlbumSongs(firstId.removePrefix(PREFIX_ALBUM))
                shuffledIfNeeded(songs, 0)
            }
            firstId.startsWith(PREFIX_ARTIST) && mediaItems.size == 1 -> {
                val songs = repository.getArtistSongs(firstId.removePrefix(PREFIX_ARTIST))
                shuffledIfNeeded(songs, 0)
            }
            firstId.startsWith(PREFIX_PLAYLIST) && mediaItems.size == 1 -> {
                val songs = repository.getPlaylist(firstId.removePrefix(PREFIX_PLAYLIST)).entry
                shuffledIfNeeded(songs, 0)
            }
            firstId == SONGS_ID && mediaItems.size == 1 -> {
                val songs = repository.getLibrarySongs()
                shuffledIfNeeded(songs, 0)
            }
            firstId == DOWNLOADED_MUSIC_ID && mediaItems.size == 1 -> {
                val songs = loadSongsForParentId(DOWNLOADED_MUSIC_ID)
                shuffledIfNeeded(songs, 0)
            }
            firstId.startsWith(PREFIX_DOWNLOADED_BOOK) && mediaItems.size == 1 -> {
                val songs = loadSongsForParentId(firstId)
                shuffledIfNeeded(songs, 0)
            }
            else -> {
                // playFromMediaId only delivers mediaId — browse extras are lost. Recover the
                // parent collection from what we cached while serving onGetChildren.
                val parentId = mediaItems.first().mediaMetadata.extras
                    ?.getString(EXTRA_BROWSE_PARENT_ID)
                    ?: browseParentByMediaId[mediaItems.first().mediaId]
                if (parentId != null) {
                    val allSongs = loadSongsForParentId(parentId)
                    if (allSongs.isNotEmpty()) {
                        allSongs.forEach { cacheSong(it, parentId) }
                        val selectedId = mediaItems.first().mediaId
                        val selectedIndex = allSongs.indexOfFirst { it.id == selectedId }
                        if (selectedIndex >= 0) return shuffledIfNeeded(allSongs, selectedIndex)
                    }
                }
                val songs = mediaItems.map { item ->
                    val id = item.mediaId.removePrefix(PREFIX_SEARCH_SONG)
                    val cached = songCache[id]
                    val song = cached ?: songFromMediaItem(item).copy(id = id)
                    if (cached == null && musicExclusions.current().requiresTags &&
                        !audiobookshelfRepository.isAbsTrackId(song.id) && !isDeviceMusicTrack(song.id)
                    ) repository.getSong(song.id) else hydrateSongForPlayback(song)
                }.filterNotNull()
                songs.forEach { cacheSong(it) }
                PlaybackRequest(
                    songs = songs,
                    startIndex = startIndex.coerceIn(0, (songs.size - 1).coerceAtLeast(0)),
                    startPositionMs = startPositionMs.coerceAtLeast(0L),
                )
            }
        }
    }

    private suspend fun hydrateSongForPlayback(song: Song): Song {
        if (!audiobookshelfRepository.isAbsTrackId(song.id)) return song
        if (!song.path.isNullOrBlank()) return song
        if (offlineLibrary.localUriForSong(song.id) != null) return song
        val bookId = audiobookshelfRepository.bookIdFromTrackId(song.id) ?: return song
        return audiobookshelfRepository.getBookTracks(bookId).find { it.id == song.id } ?: song
    }

    private suspend fun loadSongsForParentId(parentId: String): List<Song> {
        return when {
            parentId.startsWith(PREFIX_PLAYLIST) ->
                repository.getPlaylist(parentId.removePrefix(PREFIX_PLAYLIST)).entry
            parentId.startsWith(PREFIX_ALBUM) ->
                repository.getAlbumSongs(parentId.removePrefix(PREFIX_ALBUM))
            parentId.startsWith(PREFIX_ARTIST) ->
                repository.getArtistSongs(parentId.removePrefix(PREFIX_ARTIST))
            parentId == SONGS_ID || parentId == DOWNLOADED_MUSIC_ID ->
                if (parentId == DOWNLOADED_MUSIC_ID) {
                    downloadedMusicForPlayback()
                } else {
                    repository.getLibrarySongs()
                }
            parentId.startsWith(PREFIX_DOWNLOADED_BOOK) -> {
                val bookId = parentId.removePrefix(PREFIX_DOWNLOADED_BOOK)
                offlineLibrary.offlineBookTracks(bookId).ifEmpty {
                    offlineLibrary.downloadedSongs().filter { it.id.startsWith("abs:$bookId:") }.map(::offlineSongInfoToSong)
                }
            }
            parentId.startsWith(PREFIX_ABS_SERIES) -> {
                val seriesId = parentId.removePrefix(PREFIX_ABS_SERIES)
                audiobookshelfRepository.getSeriesBooks(seriesId).flatMap { book ->
                    audiobookshelfRepository.getBookTracks(book.id)
                }
            }
            else -> emptyList()
        }
    }

    private suspend fun findAudiobook(bookId: String): AbsBook? {
        val local = offlineLibrary.offlineBookTracks(bookId)
        if (local.isNotEmpty()) return AbsBook(bookId, local.first().album.orEmpty(), author = local.first().artist,
            durationSeconds = local.sumOf { it.duration ?: 0 }.toDouble(),
            currentTimeSeconds = audiobookProgressStore.getCurrentTimeSeconds(bookId))
        return runCatching { audiobookshelfRepository.getBookDetail(bookId).book }.getOrNull()
    }

    private fun applyLocalAudiobookProgressFloor(book: AbsBook): AbsBook {
        if (book.progressUpdatedAt != null) audiobookProgressStore.acceptServerForPlayback(book.id,
            se.soundnav.app.data.sync.RemoteAudiobookProgress(book.currentTimeSeconds ?: 0.0, book.isFinished, book.progressUpdatedAt))
        val pending = audiobookProgressStore.pendingForBook(book.id)
        if (book.isFinished && pending == null) return book
        val local = audiobookProgressStore.resumeTimeSeconds(book.id, book.currentTimeSeconds) ?: return book
        return book.copy(currentTimeSeconds = local, isFinished = if (pending != null) false else book.isFinished)
    }

    private suspend fun resolveMediaItemsAsync(mediaItems: List<MediaItem>): MutableList<MediaItem> {
        return mediaItems.map { item ->
            if (item.localConfiguration?.uri != null) {
                item
            } else {
                resolvePlayableMediaItem(item)
            }
        }.toMutableList()
    }

    private suspend fun resolvePlayableMediaItem(item: MediaItem): MediaItem {
        val exclusions = musicExclusions.current()
        val candidate = songFromMediaItem(item)
        val song = if (exclusions.requiresTags && !audiobookshelfRepository.isAbsTrackId(candidate.id) &&
            !isDeviceMusicTrack(candidate.id)
        ) songCache[candidate.id] ?: requireNotNull(repository.getSong(candidate.id)) else candidate
        check(!exclusions.hides(song))
        if (audiobookshelfRepository.isAbsTrackId(song.id)) {
            val bookId = audiobookshelfRepository.bookIdFromTrackId(song.id)
            if (bookId != null && song.path.isNullOrBlank() && offlineLibrary.localUriForSong(song.id) == null) {
                val track = audiobookshelfRepository.getBookTracks(bookId).find { it.id == song.id }
                if (track != null) {
                    return buildMediaItems(listOf(track)).firstOrNull()
                        ?: throw IllegalStateException("Could not resolve audiobook track ${song.id}")
                }
            }
        }
        return buildMediaItems(listOf(song)).firstOrNull()
            ?: throw IllegalStateException("Could not resolve playable media item for ${item.mediaId}")
    }

    private fun setupHintItem(): MediaItem {
        return MediaItem.Builder()
            .setMediaId("$SETUP_ID:hint")
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setIsBrowsable(false)
                    .setIsPlayable(false)
                    .setTitle(getString(R.string.auto_setup_hint))
                    .build(),
            )
            .build()
    }

    private suspend fun resolveBrowsableItem(mediaId: String): MediaItem? {
        // Play/Shuffle action ids must not resolve to the browsable parent (isPlayable=false).
        if (isCollectionActionId(mediaId)) return null
        val resolvedId = mediaId
        return when {
            resolvedId.startsWith(PREFIX_ALBUM) -> {
                val albumId = resolvedId.removePrefix(PREFIX_ALBUM)
                repository.getAlbum(albumId)?.let { albumToBrowsableItem(it) }
            }
            resolvedId.startsWith(PREFIX_ARTIST) -> {
                val artistId = resolvedId.removePrefix(PREFIX_ARTIST)
                repository.getArtists()
                    .find { it.id == artistId }
                    ?.let { artistToBrowsableItem(it) }
            }
            resolvedId.startsWith(PREFIX_PLAYLIST) -> {
                val playlistId = resolvedId.removePrefix(PREFIX_PLAYLIST)
                repository.getPlaylists()
                    .find { it.id == playlistId }
                    ?.let { playlistToBrowsableItem(it) }
            }
            resolvedId.startsWith(PREFIX_ABS_BOOK) -> {
                val bookId = resolvedId.removePrefix(PREFIX_ABS_BOOK)
                findAudiobook(bookId)?.let { bookToPlayableItem(it) }
            }
            resolvedId.startsWith(PREFIX_ABS_SERIES) -> {
                val seriesId = resolvedId.removePrefix(PREFIX_ABS_SERIES)
                audiobookshelfRepository.getSeries()
                    .find { it.id == seriesId }
                    ?.let { seriesToBrowsableItem(it) }
            }
            resolvedId.startsWith(PREFIX_DOWNLOADED_BOOK) -> {
                val bookId = resolvedId.removePrefix(PREFIX_DOWNLOADED_BOOK)
                offlineLibrary.listDownloadItems()
                    .find {
                        it.kind == OfflineDownloadKind.Book &&
                            it.id == bookId
                    }
                    ?.let { downloadedBookToBrowsableItem(it) }
            }
            else -> null
        }
    }

    private suspend fun resolvePlaybackResumption(
        isForPlayback: Boolean,
    ): MediaSession.MediaItemsWithStartPosition {
        val player = mediaLibrarySession?.player ?: exoPlayer
        val exclusions = musicExclusions.current()
        if (player.mediaItemCount > 0) {
            val current = player.currentMediaItemIndex
            val (allowed, index) = exclusions.playbackSelection(queue, current)
            if (allowed.isNotEmpty()) {
                return MediaSession.MediaItemsWithStartPosition(
                    buildMediaItems(allowed).toMutableList(), index,
                    if (!isForPlayback) C.TIME_UNSET
                    else if (allowed[index].id == queue.getOrNull(current)?.id) player.currentPosition.coerceAtLeast(0L)
                    else 0L,
                )
            }
        }

        val lastSong = lastPlayedSongsStore.recentSongs().asSequence()
            .filter { !exclusions.requiresTags || it.musicTagsJson != null }
            .map { it.toSong() }
            .firstOrNull { !exclusions.hides(it) }
        if (lastSong != null && credentialsStore.hasCredentials()) {
            val mediaItems = buildMediaItems(listOf(lastSong))
            return MediaSession.MediaItemsWithStartPosition(
                mediaItems.toMutableList(),
                0,
                if (isForPlayback) 0L else C.TIME_UNSET,
            )
        }

        val lastBookId = lastPlayedAudiobookStore.lastPlayedBookId()
        if (lastBookId != null && audiobooksVisible) {
            val tracks = offlineLibrary.offlineBookTracks(lastBookId).ifEmpty { audiobookshelfRepository.getBookTracks(lastBookId) }
            if (tracks.isNotEmpty()) {
                val book = findAudiobook(lastBookId)?.let(::applyLocalAudiobookProgressFloor)
                val resume = book?.resumeStartPosition(tracks) ?: AudiobookStartPosition(0, 0L)
                val mediaItems = buildMediaItems(tracks)
                return MediaSession.MediaItemsWithStartPosition(
                    mediaItems.toMutableList(),
                    resume.trackIndex,
                    if (isForPlayback) resume.positionMs else C.TIME_UNSET,
                )
            }
        }

        throw IllegalStateException("No media available for playback resumption")
    }

    private inner class ForegroundServiceStartListener : Listener {
        override fun onForegroundServiceStartNotAllowedException() {
            if (
                Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
                android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
            val notificationManager = NotificationManagerCompat.from(this@SoundnavMusicService)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (notificationManager.getNotificationChannel(NOTIFICATION_CHANNEL_ID) == null) {
                    notificationManager.createNotificationChannel(
                        NotificationChannel(
                            NOTIFICATION_CHANNEL_ID,
                            getString(R.string.notification_channel_playback),
                            NotificationManager.IMPORTANCE_DEFAULT,
                        ),
                    )
                }
            }
            val launchIntent = PendingIntent.getActivity(
                this@SoundnavMusicService,
                0,
                Intent().setClassName(packageName, "se.soundnav.app.ui.main.MainActivity"),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            notificationManager.notify(
                FOREGROUND_PROMPT_NOTIFICATION_ID,
                NotificationCompat.Builder(this@SoundnavMusicService, NOTIFICATION_CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setContentTitle(getString(R.string.app_name))
                    .setContentText(getString(R.string.notification_open_to_play))
                    .setContentIntent(launchIntent)
                    .setAutoCancel(true)
                    .build(),
            )
        }
    }

    private suspend fun loadChildren(parentId: String): List<MediaItem> {
        return when (parentId) {
            ROOT_ID -> buildRootChildren()
            SETUP_ID -> listOf(setupHintItem())
            HOME_ID -> loadHomeChildren()
            LATEST_ID -> loadLatestChildren()
            MUSIC_ID -> buildMusicChildren()
            AUDIOBOOKS_ID -> buildAudiobookChildren()
            DOWNLOADED_ID -> buildDownloadedChildren()
            DOWNLOADED_MUSIC_ID -> loadDownloadedMusic()
            DOWNLOADED_AUDIOBOOKS_ID -> loadDownloadedAudiobooks()
            PLAYLISTS_ID -> loadPlaylists()
            ALBUMS_ID -> loadAlbums()
            ARTISTS_ID -> loadArtists()
            SONGS_ID -> loadLibrarySongs()
            ABS_CONTINUE_ID -> loadContinueListeningBooks()
            ABS_BOOKS_ID -> loadAudiobookBooks()
            ABS_SERIES_ID -> loadAudiobookSeries()
            else -> {
                if (parentId.startsWith(PREFIX_DOWNLOADED_BOOK)) {
                    loadDownloadedBookTracks(parentId.removePrefix(PREFIX_DOWNLOADED_BOOK))
                } else {
                    loadNestedChildren(parentId)
                }
            }
        }
    }

    private suspend fun loadChildrenPage(
        parentId: String,
        page: Int,
        pageSize: Int,
    ): List<MediaItem> {
        val offset = (page.toLong() * pageSize)
            .coerceAtMost(Int.MAX_VALUE.toLong())
            .toInt()
        val exclusions = musicExclusions.current()
        if (exclusions.rules.isNotEmpty()) {
            when (parentId) {
                ALBUMS_ID -> return repository.getAlbums().asSequence().filterNot(exclusions::hides)
                    .drop(offset).take(pageSize).toList().map { albumToBrowsableItem(it) }
                SONGS_ID -> return repository.getLibrarySongs().asSequence().filterNot(exclusions::hides)
                    .drop(offset).take(pageSize).toList().map { songToBrowsableItem(it, SONGS_ID) }
            }
        }
        val items = when (parentId) {
            ALBUMS_ID -> repository.getAlbumsPage(offset = offset, size = pageSize)
                .map { albumToBrowsableItem(it) }
            SONGS_ID -> repository.getLibrarySongsPage(offset = offset, size = pageSize)
                .map { songToBrowsableItem(it, SONGS_ID) }
            ABS_BOOKS_ID -> audiobookshelfRepository.getBooksPage(page = page, limit = pageSize)
                .map { bookToPlayableItem(it) }
            else -> paginate(loadChildren(parentId), page, pageSize)
        }
        if (parentId !in setOf(ALBUMS_ID, SONGS_ID, ABS_BOOKS_ID)) return items
        if (page == 0) {
            firstServerBrowsePageIds[parentId] = items.mapTo(mutableSetOf(), MediaItem::mediaId)
            return items
        }
        val firstPageIds = firstServerBrowsePageIds[parentId].orEmpty()
        return items.filterNot { it.mediaId in firstPageIds }
    }

    private fun buildRootChildren(): List<MediaItem> {
        val hasMusic = credentialsStore.hasCredentials()
        val hasAudiobooks = audiobooksVisible
        if (!hasMusic && !hasAudiobooks) {
            return listOf(
                tabNode(
                    SETUP_ID,
                    getString(R.string.auto_setup_required),
                    R.drawable.ic_auto_home,
                ),
            )
        }
        val children = mutableListOf<MediaItem>()
        children += tabNode(
            id = HOME_ID,
            title = getString(R.string.home_title),
            iconRes = R.drawable.ic_auto_home,
            browsableChildrenStyle = MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_GRID_ITEM,
            playableChildrenStyle = MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_GRID_ITEM,
        )
        children += tabNode(
            id = LATEST_ID,
            title = getString(R.string.auto_tab_latest),
            iconRes = R.drawable.ic_auto_latest,
            browsableChildrenStyle = MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_GRID_ITEM,
            playableChildrenStyle = MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_GRID_ITEM,
        )
        if (hasMusic) {
            children += tabNode(
                id = MUSIC_ID,
                title = getString(R.string.nav_music),
                iconRes = R.drawable.ic_auto_music,
                browsableChildrenStyle = MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_CATEGORY_LIST_ITEM,
                playableChildrenStyle = MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM,
            )
        }
        if (hasAudiobooks) {
            children += tabNode(
                id = AUDIOBOOKS_ID,
                title = getString(R.string.nav_audiobooks),
                iconRes = R.drawable.ic_auto_audiobooks,
                browsableChildrenStyle = MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_CATEGORY_LIST_ITEM,
                playableChildrenStyle = MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM,
            )
        }
        if (offlineLibrary.listDownloadItems().isNotEmpty()) {
            children += tabNode(
                id = DOWNLOADED_ID,
                title = getString(R.string.auto_downloaded),
                iconRes = R.drawable.ic_auto_downloaded,
                browsableChildrenStyle = MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_CATEGORY_LIST_ITEM,
                playableChildrenStyle = MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM,
            )
        }
        return children
    }

    private suspend fun loadHomeChildren(): List<MediaItem> {
        val items = mutableListOf<MediaItem>()
        if (credentialsStore.hasCredentials()) {
            val playlistsTitle = getString(R.string.library_filter_playlists)
            items += runCatching { repository.getPlaylists() }
                .getOrDefault(emptyList())
                .take(AUTO_HOME_SECTION_SIZE)
                .map { playlistToBrowsableItem(it).withGroupTitle(playlistsTitle) }
        }
        if (audiobooksVisible) {
            val seriesTitle = getString(R.string.audiobooks_filter_series)
            items += runCatching { audiobookshelfRepository.getSeries() }
                .getOrDefault(emptyList())
                .take(AUTO_HOME_SECTION_SIZE)
                .map { seriesToBrowsableItem(it).withGroupTitle(seriesTitle) }
        }
        if (items.isEmpty()) {
            return listOf(setupHintItem())
        }
        return items
    }

    private suspend fun loadLatestChildren(): List<MediaItem> {
        val items = mutableListOf<MediaItem>()
        if (credentialsStore.hasCredentials()) {
            val exclusions = musicExclusions.current()
            val playedSongsTitle = getString(R.string.home_recently_played_songs)
            items += lastPlayedSongsStore.recentSongs()
                .filter { !exclusions.requiresTags || it.musicTagsJson != null }
                .map { it.toSong() }
                .filterNot(exclusions::hides)
                .take(AUTO_HOME_SECTION_SIZE)
                .map { songToBrowsableItem(it).withGroupTitle(playedSongsTitle) }

            val playedAlbumsTitle = getString(R.string.home_recently_played)
            items += runCatching { repository.getRecentlyPlayedAlbums(AUTO_HOME_SECTION_SIZE) }
                .getOrDefault(emptyList())
                .filterNot(exclusions::hides)
                .map { albumToBrowsableItem(it).withGroupTitle(playedAlbumsTitle) }

            val addedAlbumsTitle = getString(R.string.home_recently_added)
            items += runCatching { repository.getRecentlyAddedAlbums(AUTO_HOME_SECTION_SIZE) }
                .getOrDefault(emptyList())
                .filterNot(exclusions::hides)
                .map { albumToBrowsableItem(it).withGroupTitle(addedAlbumsTitle) }

            val addedSongsTitle = getString(R.string.home_recently_added_songs)
            items += runCatching {
                repository.getRecentlyAddedSongs(AUTO_HOME_SECTION_SIZE, AUTO_HOME_SECTION_SIZE)
            }
                .getOrDefault(emptyList())
                .filterNot(exclusions::hides)
                .map { songToBrowsableItem(it).withGroupTitle(addedSongsTitle) }
        }
        if (audiobooksVisible) {
            val addedBooksTitle = getString(R.string.home_recently_added_audiobooks)
            items += runCatching {
                audiobookshelfRepository.getRecentlyAddedBooks(AUTO_HOME_SECTION_SIZE)
            }
                .getOrDefault(emptyList())
                .map { bookToPlayableItem(it).withGroupTitle(addedBooksTitle) }
        }
        if (items.isEmpty()) {
            return listOf(setupHintItem())
        }
        return items
    }

    private fun buildMusicChildren(): List<MediaItem> {
        if (!credentialsStore.hasCredentials()) return emptyList()
        return listOf(
            browseNode(PLAYLISTS_ID, getString(R.string.library_filter_playlists)),
            browseNode(ALBUMS_ID, getString(R.string.library_filter_albums)),
            browseNode(ARTISTS_ID, getString(R.string.library_filter_artists)),
            browseNode(SONGS_ID, getString(R.string.library_filter_songs))
                .withCollectionBrowseActions(),
        )
    }

    private fun buildAudiobookChildren(): List<MediaItem> {
        if (!audiobooksVisible) return emptyList()
        return listOf(
            browseNode(ABS_CONTINUE_ID, getString(R.string.home_continue_listening)),
            browseNode(ABS_BOOKS_ID, getString(R.string.audiobooks_filter_books)),
            browseNode(ABS_SERIES_ID, getString(R.string.audiobooks_filter_series)),
        )
    }

    private fun buildDownloadedChildren(): List<MediaItem> {
        val items = offlineLibrary.listDownloadItems()
        val hasMusic = items.any { it.kind == OfflineDownloadKind.Song }
        val hasBooks = items.any { it.kind == OfflineDownloadKind.Book }
        val children = mutableListOf<MediaItem>()
        if (hasMusic) {
            children += browseNode(DOWNLOADED_MUSIC_ID, getString(R.string.auto_downloaded_music))
                .withCollectionBrowseActions()
        }
        if (hasBooks) {
            children += browseNode(
                DOWNLOADED_AUDIOBOOKS_ID,
                getString(R.string.auto_downloaded_audiobooks),
            )
        }
        if (children.isEmpty()) {
            return listOf(
                browseNode(SETUP_ID, getString(R.string.settings_downloaded_empty)),
            )
        }
        return children
    }

    private fun downloadedMusicForPlayback(): List<Song> {
        val exclusions = musicExclusions.current()
        return offlineLibrary.downloadedSongs()
            .filter { !it.id.startsWith("abs:") && (!exclusions.requiresTags || it.musicTagsJson != null) }
            .map(::offlineSongInfoToSong)
            .filterNot(exclusions::hides)
    }

    private suspend fun loadDownloadedMusic(): List<MediaItem> {
        return downloadedMusicForPlayback().map { songToBrowsableItem(it, DOWNLOADED_MUSIC_ID) }
    }

    private suspend fun loadDownloadedAudiobooks(): List<MediaItem> {
        return offlineLibrary.listDownloadItems()
            .filter { it.kind == OfflineDownloadKind.Book }
            .map { item -> downloadedBookToBrowsableItem(item) }
    }

    private suspend fun loadDownloadedBookTracks(bookId: String): List<MediaItem> {
        val parentId = "$PREFIX_DOWNLOADED_BOOK$bookId"
        val tracks = offlineLibrary.offlineBookTracks(bookId).ifEmpty {
            offlineLibrary.downloadedSongs().filter { it.id.startsWith("abs:$bookId:") }.map(::offlineSongInfoToSong)
        }
        return tracks.map { songToBrowsableItem(it, parentId) }
    }

    private suspend fun downloadedBookToBrowsableItem(
        item: OfflineDownloadItem,
    ): MediaItem {
        val mediaId = "$PREFIX_DOWNLOADED_BOOK${item.id}"
        browseParentByMediaId[mediaId] = mediaId
        val extras = Bundle().apply { putCollectionBrowseActionIds() }
        val metadataBuilder = MediaMetadata.Builder()
            .setIsBrowsable(true)
            .setIsPlayable(false)
            .setMediaType(MediaMetadata.MEDIA_TYPE_AUDIO_BOOK)
            .setTitle(item.title)
            .setArtist(item.subtitle)
            .setExtras(extras)
        applyArtworkForBrowse(metadataBuilder, item.coverArt)
        return MediaItem.Builder()
            .setMediaId(mediaId)
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }

    private fun offlineSongInfoToSong(info: OfflineSongInfo): Song {
        return Song(
            id = info.id,
            title = info.title,
            artist = info.artist,
            album = info.album,
            coverArt = info.coverArt,
            duration = info.duration,
        ).let { song -> parseMusicTags(info.musicTagsJson)?.applyTo(song) ?: song }
    }

    private suspend fun searchLibrary(query: String): List<MediaItem> {
        val needle = query.trim()
        if (needle.isEmpty()) return emptyList()
        return coroutineScope {
            val musicDeferred = async(Dispatchers.IO) {
                if (!credentialsStore.hasCredentials()) emptyList()
                else runCatching { repository.search(needle, AUTO_SEARCH_LIMIT) }.getOrDefault(emptyList())
            }
            val booksDeferred = async(Dispatchers.IO) {
                if (!audiobooksVisible) emptyList()
                else runCatching {
                    audiobookshelfRepository.searchBooks(needle).take(AUTO_SEARCH_LIMIT)
                }.getOrDefault(emptyList())
            }
            val music = musicDeferred.await()
            val books = booksDeferred.await()
            val musicTitle = getString(R.string.nav_music)
            val booksTitle = getString(R.string.nav_audiobooks)
            music.map { searchBrowseSong(it).withGroupTitle(musicTitle) } +
                books.map { bookToPlayableItem(it).withGroupTitle(booksTitle) }
        }
    }

    private suspend fun searchBrowseSong(song: Song, excluded: Boolean = musicExclusions.current().hides(song)): MediaItem {
        val item = songToBrowsableItem(song)
        return if (excluded) item.buildUpon().setMediaId("$PREFIX_SEARCH_SONG${song.id}").build() else item
    }

    private suspend fun loadPlaylists(): List<MediaItem> {
        return repository.getPlaylists().map { playlistToBrowsableItem(it) }
    }

    private suspend fun loadAlbums(): List<MediaItem> {
        val exclusions = musicExclusions.current()
        return repository.getAlbums(AUTO_LIBRARY_PAGE_SIZE)
            .filterNot(exclusions::hides).map { albumToBrowsableItem(it) }
    }

    private suspend fun loadArtists(): List<MediaItem> {
        return repository.getArtists().filterNot(musicExclusions.current()::hides).map { artistToBrowsableItem(it) }
    }

    private suspend fun loadLibrarySongs(): List<MediaItem> {
        // Play / Shuffle are chrome browse actions on the Songs node — not giant grid tiles.
        return repository.getLibrarySongs(AUTO_LIBRARY_PAGE_SIZE)
            .filterNot(musicExclusions.current()::hides)
            .map { songToBrowsableItem(it, SONGS_ID) }
    }

    private suspend fun loadContinueListeningBooks(): List<MediaItem> {
        val books = audiobookshelfRepository.getBooks()
            .filter { book ->
                !book.isFinished &&
                    (
                        (book.playProgress ?: 0f) > 0f ||
                            (book.currentTimeSeconds ?: 0.0) > 0.0 ||
                            book.id == lastPlayedAudiobookStore.lastPlayedBookId()
                        )
            }
            .sortedByDescending { book ->
                when {
                    book.id == lastPlayedAudiobookStore.lastPlayedBookId() -> Double.MAX_VALUE
                    else -> book.currentTimeSeconds ?: book.playProgress?.toDouble() ?: 0.0
                }
            }
            .take(AUTO_LIBRARY_PAGE_SIZE)
        return books.map { bookToPlayableItem(it) }
    }

    private suspend fun loadAudiobookBooks(): List<MediaItem> {
        return audiobookshelfRepository.getBooks()
            .take(AUTO_LIBRARY_PAGE_SIZE)
            .map { bookToPlayableItem(it) }
    }

    private suspend fun loadAudiobookSeries(): List<MediaItem> {
        return audiobookshelfRepository.getSeries().map { seriesToBrowsableItem(it) }
    }

    private suspend fun loadNestedChildren(parentId: String): List<MediaItem> {
        val resolvedParentId = stripCollectionActionSuffix(parentId)
        val exclusions = musicExclusions.current()
        val childItems = when {
            resolvedParentId.startsWith(PREFIX_PLAYLIST) -> {
                val playlistId = resolvedParentId.removePrefix(PREFIX_PLAYLIST)
                repository.getPlaylist(playlistId).entry.filterNot(exclusions::hides)
                    .map { songToBrowsableItem(it, resolvedParentId) }
            }
            resolvedParentId.startsWith(PREFIX_ALBUM) -> {
                val albumId = resolvedParentId.removePrefix(PREFIX_ALBUM)
                repository.getAlbumSongs(albumId).filterNot(exclusions::hides)
                    .map { songToBrowsableItem(it, resolvedParentId) }
            }
            resolvedParentId.startsWith(PREFIX_ARTIST) -> {
                val artistId = resolvedParentId.removePrefix(PREFIX_ARTIST)
                repository.getArtistSongs(artistId).filterNot(exclusions::hides)
                    .map { songToBrowsableItem(it, resolvedParentId) }
            }
            resolvedParentId.startsWith(PREFIX_ABS_SERIES) -> {
                val seriesId = resolvedParentId.removePrefix(PREFIX_ABS_SERIES)
                audiobookshelfRepository.getSeriesBooks(seriesId).map { bookToPlayableItem(it) }
            }
            resolvedParentId.startsWith(PREFIX_DOWNLOADED_BOOK) -> {
                loadDownloadedBookTracks(resolvedParentId.removePrefix(PREFIX_DOWNLOADED_BOOK))
            }
            else -> emptyList()
        }
        if (childItems.isEmpty() ||
            resolvedParentId.startsWith(PREFIX_ABS_SERIES) ||
            resolvedParentId.startsWith(PREFIX_DOWNLOADED_BOOK)
        ) {
            return childItems
        }
        // Play / Shuffle live on the parent as custom browse actions (search-style buttons).
        // Keep compact list-row fallbacks for hosts that don't render those chrome actions.
        return listOf(
            collectionActionItem(resolvedParentId, getString(R.string.auto_play_all), shuffle = false),
            collectionActionItem(resolvedParentId, getString(R.string.auto_shuffle_all), shuffle = true),
        ) + childItems
    }

    companion object {
        private const val TAG = "SoundnavMusicService"
        private const val MUSIC_SCROBBLE_MIN_MS = 30_000L
        const val ROOT_ID = "root"
        const val SETUP_ID = "setup"
        const val HOME_ID = "home"
        const val LATEST_ID = "latest"
        const val MUSIC_ID = "music"
        const val AUDIOBOOKS_ID = "audiobooks"
        const val DOWNLOADED_ID = "downloaded"
        const val DOWNLOADED_MUSIC_ID = "downloaded:music"
        const val DOWNLOADED_AUDIOBOOKS_ID = "downloaded:audiobooks"
        const val PLAYLISTS_ID = "playlists"
        const val ALBUMS_ID = "albums"
        const val ARTISTS_ID = "artists"
        const val SONGS_ID = "songs"
        const val ABS_CONTINUE_ID = "abs:continue"
        const val ABS_BOOKS_ID = "abs:books"
        const val ABS_SERIES_ID = "abs:series"
        private const val PREFIX_SEARCH_SONG = "search-song:"
        private const val PREFIX_ALBUM = "album:"
        private const val PREFIX_ARTIST = "artist:"
        private const val PREFIX_PLAYLIST = "playlist:"
        private const val PREFIX_ABS_BOOK = "abs:book:"
        private const val PREFIX_ABS_SERIES = "abs:series:"
        private const val PREFIX_DOWNLOADED_BOOK = "downloaded:book:"
        /** Distinct from the browsable parent id — Auto getItem must see a playable item. */
        private const val SUFFIX_PLAY = ":play"
        private const val SUFFIX_SHUFFLE = ":shuffle"
        private const val COMMAND_SHUFFLE = "soundnav.shuffle"
        private const val COMMAND_TOGGLE_SHUFFLE = "soundnav.toggle_shuffle"
        private const val COMMAND_CYCLE_REPEAT = "soundnav.cycle_repeat"
        private const val BROWSER_ACTION_PLAY = "soundnav.browse.play"
        private const val BROWSER_ACTION_SHUFFLE = "soundnav.browse.shuffle"
        // androidx.media custom browse action keys (also in Media3 legacy MediaConstants).
        private const val BROWSER_SERVICE_EXTRAS_KEY_CUSTOM_BROWSER_ACTION_ROOT_LIST =
            "androidx.media.utils.extras.CUSTOM_BROWSER_ACTION_ROOT_LIST"
        private const val DESCRIPTION_EXTRAS_KEY_CUSTOM_BROWSER_ACTION_ID_LIST =
            "androidx.media.utils.extras.CUSTOM_BROWSER_ACTION_ID_LIST"
        private const val EXTRAS_KEY_CUSTOM_BROWSER_ACTION_ID =
            "androidx.media.utils.extras.KEY_CUSTOM_BROWSER_ACTION_ID"
        private const val EXTRAS_KEY_CUSTOM_BROWSER_ACTION_LABEL =
            "androidx.media.utils.extras.KEY_CUSTOM_BROWSER_ACTION_LABEL"
        private const val EXTRAS_KEY_CUSTOM_BROWSER_ACTION_ICON_URI =
            "androidx.media.utils.extras.KEY_CUSTOM_BROWSER_ACTION_ICON_URI"
        private const val EXTRAS_KEY_CUSTOM_BROWSER_ACTION_MEDIA_ITEM_ID =
            "androidx.media.utils.extras.KEY_CUSTOM_BROWSER_ACTION_MEDIA_ITEM_ID"
        private const val EXTRAS_KEY_CUSTOM_BROWSER_ACTION_RESULT_SHOW_PLAYING_ITEM =
            "androidx.media.utils.extras.KEY_CUSTOM_BROWSER_ACTION_RESULT_SHOW_PLAYING_ITEM"
        private const val EXTRA_BROWSE_PARENT_ID = "browse_parent_id"
        const val EXTRA_ARTIST_ID = "artist_id"
        const val EXTRA_MUSIC_TAGS = "music_tags"
        private const val EXTRA_DURATION_SECONDS = "duration_seconds"
        const val EXTRA_MEDIA_ID = "media_id"
        private const val AUTO_LIBRARY_PAGE_SIZE = 100
        private const val AUTO_HOME_SECTION_SIZE = 12
        private const val AUTO_SEARCH_LIMIT = 40
        private const val AUTO_BROWSE_COVER_SIZE = 200
        private const val AUTO_ARTWORK_TIMEOUT_MS = 2_500L
        /** Browse children only — keep well under Media3's ~256KB Binder budget per transaction. */
        private const val AUTO_ARTWORK_MAX_BYTES = 96 * 1024
        /** Now-playing cover only (never whole queue). */
        private const val AUTO_PLAYER_ARTWORK_MAX_BYTES = 48 * 1024
        private const val NOTIFICATION_CHANNEL_ID = "soundnav_playback"
        private const val FOREGROUND_PROMPT_NOTIFICATION_ID = 1001

        const val ACTION_PLAY_SONGS = "se.soundnav.app.action.PLAY_SONGS"
        const val ACTION_ADD_TO_QUEUE = "se.soundnav.app.action.ADD_TO_QUEUE"
        const val ACTION_PLAY_NEXT = "se.soundnav.app.action.PLAY_NEXT"
        const val ACTION_RESTORE_QUEUE_ITEM = "se.soundnav.app.action.RESTORE_QUEUE_ITEM"
        const val ACTION_REFRESH_SLEEP_TIMER ="se.soundnav.app.action.REFRESH_SLEEP_TIMER"
        const val ACTION_PHONE_INTERACTION = "se.soundnav.app.action.PHONE_INTERACTION"
        const val ACTION_DISCONNECT_CAST = "se.soundnav.app.action.DISCONNECT_CAST"
        const val EXTRA_SONG_IDS = "extra_song_ids"
        const val EXTRA_SEARCH_SELECTION = "extra_search_selection"
        const val EXTRA_SONGS_TOKEN = "extra_songs_token"
        const val EXTRA_SONG_TITLES = "extra_song_titles"
        const val EXTRA_SONG_ARTISTS = "extra_song_artists"
        const val EXTRA_SONG_ARTIST_IDS = "extra_song_artist_ids"
        const val EXTRA_SONG_ALBUMS = "extra_song_albums"
        const val EXTRA_SONG_COVER_ARTS = "extra_song_cover_arts"
        const val EXTRA_SONG_STREAM_URLS = "extra_song_stream_urls"
        const val EXTRA_SONG_DURATIONS = "extra_song_durations"
        const val EXTRA_SONG_TRACK_GAINS = "extra_song_track_gains"
        const val EXTRA_SONG_ALBUM_GAINS = "extra_song_album_gains"
        const val EXTRA_SONG_TRACK_PEAKS = "extra_song_track_peaks"
        const val EXTRA_SONG_ALBUM_PEAKS = "extra_song_album_peaks"
        const val ACTION_REFRESH_AUDIO_EFFECTS = "se.soundnav.app.action.REFRESH_AUDIO_EFFECTS"
        const val ACTION_RESTART_AUDIO_OUTPUT = "se.soundnav.app.RESTART_AUDIO_OUTPUT"
        const val EXTRA_START_INDEX = "extra_start_index"
        const val EXTRA_START_POSITION_MS = "extra_start_position_ms"
        private const val AUDIOBOOK_PROGRESS_SYNC_INTERVAL_MS = 20_000L
        private const val LOCAL_LISTENING_FLUSH_INTERVAL_MS = 15_000L
        private const val MUSIC_QUEUE_SYNC_INTERVAL_MS = 30_000L
        private const val MIN_LOCAL_LISTENING_SECONDS = 1L
        private const val MIN_LOCAL_LISTENING_PLAY_SECONDS = 5L
        private const val AUDIOBOOK_PROGRESS_REWIND_EPSILON_SECONDS = 2.0
        private const val CAST_POST_SWAP_WATCHDOG_MS = 12_000L
        private const val CAST_DEFAULT_BITRATE_KBPS = 320
        val PERSONAL_AUDIO_DEVICE_TYPES = setOf(
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_HEARING_AID,
        )
    }
}

object CastState {
    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _deviceName = MutableStateFlow<String?>(null)
    val deviceName: StateFlow<String?> = _deviceName.asStateFlow()

    private val _failures = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val failures: SharedFlow<String> = _failures.asSharedFlow()

    fun setConnected(connected: Boolean, deviceName: String? = null) {
        _isConnected.value = connected
        _deviceName.value = if (connected) deviceName else null
    }

    fun reportFailure(message: String) {
        _isConnected.value = false
        _deviceName.value = null
        _failures.tryEmit(message)
    }
}

object PlaybackCommands {
    fun playSongsIntent(
        context: android.content.Context,
        songs: List<Song>,
        startIndex: Int = 0,
        startPositionMs: Long = 0L,
        searchSelection: Boolean = false,
    ): Intent {
        return songsIntent(context, SoundnavMusicService.ACTION_PLAY_SONGS, songs).apply {
            putExtra(SoundnavMusicService.EXTRA_START_INDEX, startIndex)
            putExtra(SoundnavMusicService.EXTRA_START_POSITION_MS, startPositionMs)
            putExtra(SoundnavMusicService.EXTRA_SEARCH_SELECTION, searchSelection)
        }
    }

    fun addToQueueIntent(
        context: android.content.Context,
        songs: List<Song>,
    ): Intent = songsIntent(context, SoundnavMusicService.ACTION_ADD_TO_QUEUE, songs)

    fun playNextIntent(
        context: android.content.Context,
        songs: List<Song>,
    ): Intent = songsIntent(context, SoundnavMusicService.ACTION_PLAY_NEXT, songs)

    /** Puts a track that was just removed from the queue back at [index]. */
    fun restoreQueueItemIntent(context: android.content.Context, mediaId: String, index: Int): Intent =
        Intent(context, SoundnavMusicService::class.java)
            .setAction(SoundnavMusicService.ACTION_RESTORE_QUEUE_ITEM)
            .putExtra(SoundnavMusicService.EXTRA_MEDIA_ID, mediaId)
            .putExtra(SoundnavMusicService.EXTRA_START_INDEX, index)

    /** Re-read ReplayGain and equalizer settings and apply them to playback. */
    fun refreshAudioEffectsIntent(context: android.content.Context): Intent {
        return Intent(context, SoundnavMusicService::class.java).setAction(
            SoundnavMusicService.ACTION_REFRESH_AUDIO_EFFECTS,
        )
    }

    fun restartAudioOutputIntent(context: android.content.Context): Intent =
        Intent(context, SoundnavMusicService::class.java).setAction(
            SoundnavMusicService.ACTION_RESTART_AUDIO_OUTPUT,
        )

    fun refreshSleepTimerIntent(context: android.content.Context): Intent {
        return Intent(context, SoundnavMusicService::class.java).setAction(
            SoundnavMusicService.ACTION_REFRESH_SLEEP_TIMER,
        )
    }

    fun disconnectCastIntent(context: android.content.Context): Intent {
        return Intent(context, SoundnavMusicService::class.java).setAction(
            SoundnavMusicService.ACTION_DISCONNECT_CAST,
        )
    }

    fun phoneInteractionIntent(context: android.content.Context): Intent {
        return Intent(context, SoundnavMusicService::class.java).setAction(
            SoundnavMusicService.ACTION_PHONE_INTERACTION,
        )
    }

    private fun songsIntent(
        context: android.content.Context,
        action: String,
        songs: List<Song>,
    ): Intent {
        return Intent(context, SoundnavMusicService::class.java).apply {
            this.action = action
            // The service runs in the app process, so hand the list over in memory. Large
            // queues (e.g. "all songs" on the Music tab) exceed Binder's ~1 MB transaction
            // limit as extras and startService() then throws TransactionTooLargeException.
            putExtra(SoundnavMusicService.EXTRA_SONGS_TOKEN, rememberSongs(songs))
            // Small lists also travel as extras, as a fallback if the in-memory copy is gone.
            if (songs.size > MAX_INLINE_SONGS) return@apply
            putExtra(SoundnavMusicService.EXTRA_SONG_IDS, songs.map { it.id }.toTypedArray())
            putExtra(SoundnavMusicService.EXTRA_MUSIC_TAGS, songs.map { Json.encodeToString(MusicTrackTags(it)) }.toTypedArray())
            putExtra(SoundnavMusicService.EXTRA_SONG_TITLES, songs.map { it.displayTitle }.toTypedArray())
            putExtra(
                SoundnavMusicService.EXTRA_SONG_ARTISTS,
                songs.map { it.artist.orEmpty() }.toTypedArray(),
            )
            putExtra(
                SoundnavMusicService.EXTRA_SONG_ARTIST_IDS,
                songs.map { it.artistId.orEmpty() }.toTypedArray(),
            )
            putExtra(
                SoundnavMusicService.EXTRA_SONG_ALBUMS,
                songs.map { it.album.orEmpty() }.toTypedArray(),
            )
            putExtra(
                SoundnavMusicService.EXTRA_SONG_COVER_ARTS,
                songs.map { it.coverArt.orEmpty() }.toTypedArray(),
            )
            putExtra(
                SoundnavMusicService.EXTRA_SONG_STREAM_URLS,
                songs.map { it.path.orEmpty() }.toTypedArray(),
            )
            putExtra(
                SoundnavMusicService.EXTRA_SONG_DURATIONS,
                songs.map { it.duration ?: -1 }.toIntArray(),
            )
            // ReplayGain values; NaN marks "not tagged".
            putExtra(
                SoundnavMusicService.EXTRA_SONG_TRACK_GAINS,
                songs.map { it.replayTrackGain ?: Float.NaN }.toFloatArray(),
            )
            putExtra(
                SoundnavMusicService.EXTRA_SONG_ALBUM_GAINS,
                songs.map { it.replayAlbumGain ?: Float.NaN }.toFloatArray(),
            )
            putExtra(
                SoundnavMusicService.EXTRA_SONG_TRACK_PEAKS,
                songs.map { it.replayTrackPeak ?: Float.NaN }.toFloatArray(),
            )
            putExtra(
                SoundnavMusicService.EXTRA_SONG_ALBUM_PEAKS,
                songs.map { it.replayAlbumPeak ?: Float.NaN }.toFloatArray(),
            )
        }
    }

    private const val MAX_INLINE_SONGS = 300
    private const val MAX_PENDING_SONG_LISTS = 8

    /** Recent song lists keyed by token. Kept (not removed on read) so retries can reuse an intent. */
    private val pendingSongLists = object : LinkedHashMap<String, List<Song>>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<Song>>?): Boolean =
            size > MAX_PENDING_SONG_LISTS
    }

    private fun rememberSongs(songs: List<Song>): String {
        val token = java.util.UUID.randomUUID().toString()
        // Same normalisation as the extras path in parseSongsFromIntent.
        val normalized = songs.map { song ->
            song.copy(
                title = song.displayTitle.ifBlank { "Unknown" },
                artist = song.artist?.ifBlank { null },
                artistId = song.artistId?.ifBlank { null },
                album = song.album?.ifBlank { null },
                coverArt = song.coverArt?.ifBlank { null },
                path = song.path?.ifBlank { null },
            )
        }
        synchronized(pendingSongLists) { pendingSongLists[token] = normalized }
        return token
    }

    internal fun songsForToken(token: String?): List<Song>? {
        if (token.isNullOrBlank()) return null
        return synchronized(pendingSongLists) { pendingSongLists[token] }
    }
}

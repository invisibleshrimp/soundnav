package se.soundnav.app.ui.player

import androidx.annotation.OptIn
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.content.ComponentName
import android.content.Context
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import se.soundnav.app.playback.AudioOutputKind
import se.soundnav.app.playback.AudioOutputMonitor
import se.soundnav.app.playback.CastState
import se.soundnav.app.playback.SoundnavMusicService
import se.soundnav.app.playback.toggleAudiobookIfCurrent
import se.soundnav.app.playback.seekFromTimeline
import se.soundnav.app.playback.restoreSeek
import se.soundnav.app.playback.canRestoreSeek
import se.soundnav.app.data.local.AudiobookSeekUndoStore
import se.soundnav.app.data.local.SavedAudiobookSeek

data class QueueTrack(
    val id: String,
    val title: String,
    val artist: String,
)

data class PlaybackUiState(
    val isConnected: Boolean = false,
    val hasActiveTrack: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val loadingTitle: String? = null,
    val requestError: PlaybackFailure? = null,
    val playerError: PlaybackFailure? = null,
    val currentTrackId: String? = null,
    val currentQueueIndex: Int = -1,
    val title: String = "",
    val artist: String = "",
    val artistId: String? = null,
    val artworkUri: String? = null,
    val playingFrom: String = "",
    val audioOutputLabel: String = "This phone",
    val audioOutputKind: AudioOutputKind = AudioOutputKind.PHONE,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val playbackSpeed: Float = 1f,
    val isCastConnected: Boolean = false,
    val castDeviceName: String? = null,
    val queue: List<QueueTrack> = emptyList(),
    val nextQueueIndex: Int = -1,
) {
    val nextTrack: QueueTrack?
        get() = queue.getOrNull(nextQueueIndex)
}

@OptIn(UnstableApi::class)
class SoundnavPlaybackViewModel(
    context: Context,
    private val seekUndoStore: AudiobookSeekUndoStore,
) : ViewModel() {

    private val appContext = context.applicationContext
    private var mediaController: MediaController? = null
    private var isConnecting = false
    private var progressJob: Job? = null
    private val audioOutputMonitor = AudioOutputMonitor(appContext)

    private val _uiState = MutableStateFlow(PlaybackUiState())
    val uiState: StateFlow<PlaybackUiState> = _uiState.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            if (events.containsAny(
                    Player.EVENT_MEDIA_ITEM_TRANSITION,
                    Player.EVENT_PLAYBACK_STATE_CHANGED,
                    Player.EVENT_PLAYER_ERROR,
                    Player.EVENT_PLAY_WHEN_READY_CHANGED,
                    Player.EVENT_IS_PLAYING_CHANGED,
                    Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
                    Player.EVENT_REPEAT_MODE_CHANGED,
                    Player.EVENT_TIMELINE_CHANGED,
                    Player.EVENT_PLAYBACK_PARAMETERS_CHANGED,
                )
            ) {
                syncFromPlayer(player)
            }
            if (events.containsAny(
                    Player.EVENT_IS_PLAYING_CHANGED,
                    Player.EVENT_MEDIA_ITEM_TRANSITION,
                )
            ) {
                // Output switches (e.g. car Bluetooth -> phone) don't always raise a callback.
                audioOutputMonitor.refresh()
            }
        }
    }

    init {
        // Do not connect MediaController here — that starts the music service and can
        // crash the process before the UI is usable. Connect lazily on first playback.
        audioOutputMonitor.start()
        viewModelScope.launch {
            audioOutputMonitor.output.collect { output ->
                _uiState.update {
                    it.copy(
                        audioOutputLabel = output.label,
                        audioOutputKind = output.kind,
                    )
                }
            }
        }
        viewModelScope.launch {
            CastState.isConnected.collect { connected ->
                _uiState.update {
                    it.copy(
                        isCastConnected = connected,
                        castDeviceName = if (connected) {
                            it.castDeviceName ?: CastState.deviceName.value
                        } else {
                            null
                        },
                    )
                }
            }
        }
        viewModelScope.launch {
            CastState.deviceName.collect { name ->
                _uiState.update { it.copy(castDeviceName = name) }
            }
        }
        viewModelScope.launch {
            CastState.failures.collect {
                // Cast aborted — make sure the MediaController tracks the restored local player.
                reconnectToSession()
            }
        }
    }

    fun ensureConnected() {
        if (mediaController != null || isConnecting) return
        connectController()
    }

    /**
     * Recreate the controller client when the app returns to the foreground. The playback
     * service owns the player and queue, so releasing this client must not clear UI state or
     * affect notification playback.
     */
    fun reconnectToSession() {
        if (isConnecting) return
        mediaController?.let { controller ->
            controller.removeListener(playerListener)
            controller.release()
        }
        mediaController = null
        progressJob?.cancel()
        progressJob = null
        _uiState.update { it.copy(isConnected = false) }
        connectController()
    }

    fun setPlayingFrom(source: String) {
        _uiState.update { it.copy(playingFrom = source) }
    }

    private fun connectController() {
        isConnecting = true
        val sessionToken = SessionToken(
            appContext,
            ComponentName(appContext, SoundnavMusicService::class.java),
        )
        val future = MediaController.Builder(appContext, sessionToken).buildAsync()
        future.addListener(
            {
                try {
                    mediaController = future.get().also { controller ->
                        controller.addListener(playerListener)
                        syncFromPlayer(controller)
                        startProgressUpdates()
                    }
                    _uiState.update { it.copy(isConnected = true) }
                } catch (t: Throwable) {
                    Log.e("SoundnavPlaybackVM", "MediaController connect failed", t)
                    _uiState.update { it.copy(isConnected = false, loadingTitle = null,
                        requestError = if (it.loadingTitle != null || it.hasActiveTrack) PlaybackFailure.Generic else it.requestError) }
                } finally {
                    isConnecting = false
                }
            },
            ContextCompat.getMainExecutor(appContext),
        )
    }

    private fun startProgressUpdates() {
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            while (true) {
                mediaController?.let { syncProgress(it) }
                delay(500)
            }
        }
    }

    private fun syncFromPlayer(player: Player) {
        val metadata = player.currentMediaItem?.mediaMetadata
        val playerQueue = buildQueue(player)
        val nextIndex = player.nextMediaItemIndex
        val clearlyEmpty = player.mediaItemCount == 0 &&
            player.currentMediaItem == null &&
            player.playbackState == Player.STATE_IDLE
        _uiState.update { state ->
            val castConnected = state.isCastConnected || CastState.isConnected.value
            val hasActiveTrack = when {
                clearlyEmpty -> false
                player.mediaItemCount > 0 -> true
                player.currentMediaItem != null -> true
                player.playbackState == Player.STATE_ENDED && state.title.isNotBlank() -> true
                state.hasActiveTrack && state.title.isNotBlank() -> true
                else -> false
            }
            val title = metadata?.title?.toString().orEmpty().ifBlank {
                if (hasActiveTrack) state.title else ""
            }
            val artist = metadata?.artist?.toString().orEmpty().ifBlank {
                if (hasActiveTrack) state.artist else ""
            }
            val queue = when {
                playerQueue.isNotEmpty() -> playerQueue
                castConnected && state.queue.isNotEmpty() -> state.queue
                hasActiveTrack -> state.queue
                else -> emptyList()
            }
            val currentQueueIndex = when {
                player.currentMediaItem?.mediaId != null -> {
                    queue.indexOfFirst { it.id == player.currentMediaItem?.mediaId }
                        .takeIf { it >= 0 }
                        ?: player.currentMediaItemIndex.takeIf { it >= 0 }
                        ?: state.currentQueueIndex
                }
                player.currentMediaItemIndex >= 0 -> player.currentMediaItemIndex
                hasActiveTrack && queue.isNotEmpty() -> state.currentQueueIndex.coerceIn(0, queue.lastIndex)
                else -> -1
            }
            val resolvedNextIndex = when {
                nextIndex >= 0 -> nextIndex
                currentQueueIndex >= 0 && currentQueueIndex < queue.lastIndex -> currentQueueIndex + 1
                else -> state.nextQueueIndex
            }
            state.copy(
                hasActiveTrack = hasActiveTrack,
                isBuffering = player.playbackState == Player.STATE_BUFFERING && player.playWhenReady,
                playerError = player.playerError?.let(::playbackFailure),
                isPlaying = player.isPlaying,
                currentTrackId = player.currentMediaItem?.mediaId ?: state.currentTrackId.takeIf { hasActiveTrack },
                currentQueueIndex = currentQueueIndex,
                title = title,
                artist = artist,
                artistId = metadata?.extras?.getString(SoundnavMusicService.EXTRA_ARTIST_ID)?.ifBlank { null }
                    ?: state.artistId.takeIf { hasActiveTrack },
                artworkUri = metadata?.artworkUri?.toString() ?: state.artworkUri.takeIf { hasActiveTrack },
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = player.duration.coerceAtLeast(0L),
                shuffleEnabled = player.shuffleModeEnabled,
                repeatMode = player.repeatMode,
                playbackSpeed = player.playbackParameters.speed,
                queue = queue,
                nextQueueIndex = resolvedNextIndex,
            )
        }
    }

    private fun buildQueue(player: Player): List<QueueTrack> {
        return (0 until player.mediaItemCount).map { index ->
            val item = player.getMediaItemAt(index)
            val meta = item.mediaMetadata
            QueueTrack(
                id = item.mediaId,
                title = meta.title?.toString().orEmpty().ifBlank { "Unknown" },
                artist = meta.artist?.toString().orEmpty(),
            )
        }
    }

    private fun syncProgress(player: Player) {
        val clearlyEmpty = player.mediaItemCount == 0 &&
            player.currentMediaItem == null &&
            player.playbackState == Player.STATE_IDLE
        _uiState.update { state ->
            val hasActiveTrack = when {
                clearlyEmpty -> false
                player.mediaItemCount > 0 -> true
                player.currentMediaItem != null -> true
                state.hasActiveTrack && state.title.isNotBlank() -> true
                else -> false
            }
            val currentQueueIndex = when {
                player.currentMediaItem?.mediaId != null -> {
                    state.queue.indexOfFirst { it.id == player.currentMediaItem?.mediaId }
                        .takeIf { it >= 0 }
                        ?: player.currentMediaItemIndex.takeIf { it >= 0 }
                        ?: state.currentQueueIndex
                }
                player.currentMediaItemIndex >= 0 -> player.currentMediaItemIndex
                hasActiveTrack && state.queue.isNotEmpty() -> state.currentQueueIndex.coerceIn(0, state.queue.lastIndex)
                else -> state.currentQueueIndex
            }
            val nextQueueIndex = when {
                player.nextMediaItemIndex >= 0 -> player.nextMediaItemIndex
                currentQueueIndex >= 0 && currentQueueIndex < state.queue.lastIndex -> currentQueueIndex + 1
                else -> state.nextQueueIndex
            }
            state.copy(
                hasActiveTrack = hasActiveTrack,
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = player.duration.coerceAtLeast(0L),
                isPlaying = player.isPlaying,
                currentTrackId = player.currentMediaItem?.mediaId ?: state.currentTrackId.takeIf { hasActiveTrack },
                currentQueueIndex = currentQueueIndex,
                nextQueueIndex = nextQueueIndex,
            )
        }
    }

    fun beginLoading(title: String) {
        _uiState.update { it.copy(loadingTitle = title, requestError = null, playerError = null) }
    }

    fun requestStarted() { _uiState.update { it.copy(loadingTitle = null, requestError = null) } }
    fun requestFailed(error: Throwable? = null) { _uiState.update { it.copy(loadingTitle = null, requestError = requestFailure(error)) } }
    fun dismissError() { _uiState.update { it.copy(requestError = null, playerError = null) } }

    fun retryPlayer(): Boolean {
        val controller = mediaController ?: return false
        if (controller.playerError == null) return false
        dismissError()
        controller.prepare()
        controller.play()
        return true
    }

    /** Use the live controller so Continue never rebuilds a paused/playing book's queue. */
    fun toggleAudiobookIfCurrent(bookId: String): Boolean {
        val controller = mediaController ?: return false
        return controller.toggleAudiobookIfCurrent(bookId)
    }

    fun playPause() {
        ensureConnected()
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            controller.play()
        }
    }

    fun seekTimeline(trackId: String, positionMs: Long): SavedAudiobookSeek? =
        mediaController?.seekFromTimeline(trackId, positionMs, seekUndoStore)

    fun canUndoSeek(point: SavedAudiobookSeek): Boolean =
        mediaController?.canRestoreSeek(point, seekUndoStore) == true

    fun undoSeek(point: SavedAudiobookSeek): Boolean =
        mediaController?.restoreSeek(point, seekUndoStore) == true

    fun seekTo(positionMs: Long) {
        ensureConnected()
        mediaController?.seekTo(positionMs)
    }

    fun seekRelative(offsetMs: Long) {
        ensureConnected()
        val controller = mediaController ?: return
        val target = (controller.currentPosition + offsetMs).coerceIn(0L, controller.duration.coerceAtLeast(0L))
        controller.seekTo(target)
    }

    fun cyclePlaybackSpeed() {
        ensureConnected()
        val controller = mediaController ?: return
        val speeds = floatArrayOf(0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)
        val current = controller.playbackParameters.speed
        val nextIndex = speeds.indexOfFirst { kotlin.math.abs(it - current) < 0.01f }
            .let { if (it == -1) 1 else (it + 1) % speeds.size }
        controller.setPlaybackSpeed(speeds[nextIndex])
    }

    fun playQueueIndex(index: Int) {
        ensureConnected()
        val controller = mediaController ?: return
        if (index !in 0 until controller.mediaItemCount) return
        controller.seekTo(index, 0L)
        controller.play()
    }

    fun seekKeepingState(index: Int, positionMs: Long, bookId: String): Boolean {
        val controller = mediaController ?: return false
        if (!controller.currentMediaItem?.mediaId.orEmpty().startsWith("abs:$bookId:")) return false
        if (index !in 0 until controller.mediaItemCount || !controller.getMediaItemAt(index).mediaId.startsWith("abs:$bookId:")) return false
        controller.seekTo(index, positionMs.coerceAtLeast(0L))
        return true
    }

    fun seekToQueueItem(index: Int, positionMs: Long) {
        ensureConnected()
        val controller = mediaController ?: return
        if (index !in 0 until controller.mediaItemCount) return
        controller.seekTo(index, positionMs.coerceAtLeast(0L))
        controller.play()
    }

    fun removeQueueItem(index: Int) {
        ensureConnected()
        val controller = mediaController ?: return
        if (index !in 0 until controller.mediaItemCount) return
        controller.removeMediaItem(index)
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        ensureConnected()
        val controller = mediaController ?: return
        if (fromIndex !in 0 until controller.mediaItemCount) return
        if (toIndex !in 0 until controller.mediaItemCount) return
        if (fromIndex == toIndex) return
        controller.moveMediaItem(fromIndex, toIndex)
    }

    fun clearUpcomingQueue() {
        ensureConnected()
        val controller = mediaController ?: return
        val current = controller.currentMediaItemIndex
        for (index in controller.mediaItemCount - 1 downTo current + 1) {
            controller.removeMediaItem(index)
        }
    }

    fun clearAllQueue() {
        ensureConnected()
        val controller = mediaController ?: return
        controller.pause()
        controller.clearMediaItems()
    }

    fun skipNext() {
        ensureConnected()
        mediaController?.seekToNextMediaItem()
    }

    fun skipPrevious() {
        ensureConnected()
        mediaController?.seekToPreviousMediaItem()
    }

    fun toggleShuffle() {
        ensureConnected()
        val controller = mediaController ?: return
        controller.shuffleModeEnabled = !controller.shuffleModeEnabled
    }

    fun cycleRepeat() {
        ensureConnected()
        val controller = mediaController ?: return
        controller.repeatMode = when (controller.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    override fun onCleared() {
        progressJob?.cancel()
        audioOutputMonitor.stop()
        mediaController?.removeListener(playerListener)
        mediaController?.release()
        mediaController = null
        isConnecting = false
        super.onCleared()
    }
}

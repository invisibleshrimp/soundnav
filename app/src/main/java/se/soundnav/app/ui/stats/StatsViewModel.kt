package se.soundnav.app.ui.stats

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import se.soundnav.app.AppContainer
import se.soundnav.app.R
import se.soundnav.app.data.audiobookshelf.AbsListeningStats
import se.soundnav.app.data.audiobookshelf.AudiobookshelfRepository
import se.soundnav.app.data.local.LocalListeningStats
import se.soundnav.app.data.local.LocalListeningStatsStore
import se.soundnav.app.data.local.StatsPreferenceStore
import se.soundnav.app.data.network.NavidromeRepository
import se.soundnav.app.data.network.model.Album

data class MusicStatsSnapshot(
    val mostPlayedAlbums: List<Album> = emptyList(),
    val recentlyPlayedAlbums: List<Album> = emptyList(),
    val starredSongCount: Int = 0,
    val starredAlbumCount: Int = 0,
)

data class StatsUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val audiobookConfigured: Boolean = false,
    val musicConfigured: Boolean = false,
    val showAudiobookStats: Boolean = true,
    val showMusicStats: Boolean = true,
    val showSoundnavStats: Boolean = true,
    val showRecentSessions: Boolean = true,
    val audiobookStats: AbsListeningStats? = null,
    val musicStats: MusicStatsSnapshot? = null,
    val soundnavStats: LocalListeningStats? = null,
    val audiobookError: String? = null,
    val musicError: String? = null,
)

class StatsViewModel(
    private val appContext: Context,
    private val absRepository: AudiobookshelfRepository,
    private val musicRepository: NavidromeRepository,
    private val localListeningStatsStore: LocalListeningStatsStore,
    private val statsPrefs: StatsPreferenceStore,
    private val hasMusicCredentials: () -> Boolean,
    private val hasAbsCredentials: () -> Boolean,
) : ViewModel() {

    private val _uiState = MutableStateFlow(StatsUiState())
    val uiState: StateFlow<StatsUiState> = _uiState.asStateFlow()

    init {
        refresh(isUserRefresh = false)
    }

    fun refresh(isUserRefresh: Boolean = true) {
        viewModelScope.launch {
            val prefsSnapshot = PreferenceSnapshot(
                showAudiobookStats = statsPrefs.isAudiobookStatsEnabled(),
                showMusicStats = statsPrefs.isMusicStatsEnabled(),
                showSoundnavStats = statsPrefs.isSoundnavStatsEnabled(),
                showRecentSessions = statsPrefs.isRecentSessionsEnabled(),
                audiobookConfigured = hasAbsCredentials(),
                musicConfigured = hasMusicCredentials(),
            )
            _uiState.update {
                it.copy(
                    isLoading = !isUserRefresh &&
                        it.audiobookStats == null &&
                        it.musicStats == null &&
                        it.soundnavStats == null,
                    isRefreshing = isUserRefresh,
                    showAudiobookStats = prefsSnapshot.showAudiobookStats,
                    showMusicStats = prefsSnapshot.showMusicStats,
                    showSoundnavStats = prefsSnapshot.showSoundnavStats,
                    showRecentSessions = prefsSnapshot.showRecentSessions,
                    audiobookConfigured = prefsSnapshot.audiobookConfigured,
                    musicConfigured = prefsSnapshot.musicConfigured,
                    audiobookError = null,
                    musicError = null,
                )
            }

            val showAbs = prefsSnapshot.showAudiobookStats && prefsSnapshot.audiobookConfigured
            val showMusic = prefsSnapshot.showMusicStats && prefsSnapshot.musicConfigured
            val showSoundnav = prefsSnapshot.showSoundnavStats

            coroutineScope {
                val absDeferred = async {
                    if (!showAbs) {
                        null to null
                    } else {
                        runCatching { absRepository.getListeningStats() }
                            .fold(
                                onSuccess = { it to null },
                                onFailure = { error ->
                                    null to (
                                        error.message?.takeIf { it.isNotBlank() }
                                            ?: appContext.getString(R.string.stats_audiobooks_failed)
                                        )
                                },
                            )
                    }
                }
                val musicDeferred = async {
                    if (!showMusic) {
                        null to null
                    } else {
                        runCatching { loadMusicStats() }
                            .fold(
                                onSuccess = { it to null },
                                onFailure = { error ->
                                    null to (
                                        error.message?.takeIf { it.isNotBlank() }
                                            ?: appContext.getString(R.string.stats_music_failed)
                                        )
                                },
                            )
                    }
                }
                val soundnavDeferred = async {
                    if (!showSoundnav) {
                        null
                    } else {
                        withContext(Dispatchers.IO) { localListeningStatsStore.snapshot() }
                    }
                }
                val (absStats, absError) = absDeferred.await()
                val (musicStats, musicError) = musicDeferred.await()
                val soundnavStats = soundnavDeferred.await()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        audiobookStats = absStats,
                        musicStats = musicStats,
                        soundnavStats = soundnavStats,
                        audiobookError = absError,
                        musicError = musicError,
                        showAudiobookStats = statsPrefs.isAudiobookStatsEnabled(),
                        showMusicStats = statsPrefs.isMusicStatsEnabled(),
                        showSoundnavStats = statsPrefs.isSoundnavStatsEnabled(),
                        showRecentSessions = statsPrefs.isRecentSessionsEnabled(),
                        audiobookConfigured = hasAbsCredentials(),
                        musicConfigured = hasMusicCredentials(),
                    )
                }
            }
        }
    }

    fun reloadPreferences() {
        refresh(isUserRefresh = true)
    }

    private suspend fun loadMusicStats(): MusicStatsSnapshot {
        return coroutineScope {
            val mostPlayed = async {
                runCatching { musicRepository.getMostPlayedAlbums(size = 10) }.getOrDefault(emptyList())
            }
            val recent = async {
                runCatching { musicRepository.getRecentlyPlayedAlbums(size = 10) }.getOrDefault(emptyList())
            }
            val starredSongs = async {
                runCatching { musicRepository.getStarred() }.getOrDefault(emptyList())
            }
            val starredAlbums = async {
                runCatching { musicRepository.getStarredAlbums() }.getOrDefault(emptyList())
            }
            MusicStatsSnapshot(
                mostPlayedAlbums = mostPlayed.await(),
                recentlyPlayedAlbums = recent.await(),
                starredSongCount = starredSongs.await().size,
                starredAlbumCount = starredAlbums.await().size,
            )
        }
    }

    private data class PreferenceSnapshot(
        val showAudiobookStats: Boolean,
        val showMusicStats: Boolean,
        val showSoundnavStats: Boolean,
        val showRecentSessions: Boolean,
        val audiobookConfigured: Boolean,
        val musicConfigured: Boolean,
    )
}

class StatsViewModelFactory(
    private val container: AppContainer,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(StatsViewModel::class.java)) {
            return StatsViewModel(
                appContext = container.applicationContext,
                absRepository = container.audiobookshelfRepository,
                musicRepository = container.repository,
                localListeningStatsStore = container.localListeningStatsStore,
                statsPrefs = container.statsPreferenceStore,
                hasMusicCredentials = { container.credentialsStore.hasCredentials() },
                hasAbsCredentials = { container.audiobookshelfCredentialsStore.hasCredentials() },
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

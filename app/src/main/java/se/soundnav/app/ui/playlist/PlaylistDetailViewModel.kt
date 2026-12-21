package se.soundnav.app.ui.playlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import se.soundnav.app.data.export.SoundnavExportItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import se.soundnav.app.AppContainer
import se.soundnav.app.R
import se.soundnav.app.ui.common.userFacingError
import se.soundnav.app.data.local.PlaylistOverlay
import se.soundnav.app.data.local.PlaylistOverlaySlot
import se.soundnav.app.data.network.model.Playlist
import se.soundnav.app.data.network.model.Song

sealed interface PlaylistRow {
    data class Local(
        val song: Song,
        val serverIndex: Int,
        val overlayIndex: Int? = null,
    ) : PlaylistRow

    data class Missing(
        val title: String,
        val artist: String,
        val album: String? = null,
        val overlayIndex: Int,
        val sourceKey: String? = null,
    ) : PlaylistRow
}

data class PlaylistDetailUiState(
    val playlistId: String = "",
    val name: String = "",
    val coverArtUrl: String? = null,
    val rows: List<PlaylistRow> = emptyList(),
    val playableSongs: List<Song> = emptyList(),
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val sourceUrl: String? = null,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val showRenameDialog: Boolean = false,
    val showAddSongs: Boolean = false,
    val searchQuery: String = "",
    val searchResults: List<Song> = emptyList(),
    val isSearching: Boolean = false,
) {
    val isEmpty: Boolean get() = rows.isEmpty()
}

fun buildPlaylistRows(
    entry: List<Song>,
    overlay: PlaylistOverlay?,
    sourceTracks: Map<String, SoundnavExportItem> = emptyMap(),
): List<PlaylistRow> {
    if (overlay == null || overlay.slots.isEmpty()) {
        return entry.mapIndexed { index, song -> PlaylistRow.Local(song, index) }
    }
    val indexesById = entry.indices.groupBy { entry[it].id }.mapValues { ArrayDeque(it.value) }
    val used = mutableSetOf<Int>()
    val rows = mutableListOf<PlaylistRow>()
    overlay.slots.forEachIndexed { overlayIndex, slot ->
        when (slot) {
            is PlaylistOverlaySlot.Matched -> {
                val serverIndex = indexesById[slot.songId]?.removeFirstOrNull()
                if (serverIndex != null) {
                    used += serverIndex
                    rows += PlaylistRow.Local(entry[serverIndex], serverIndex, overlayIndex)
                }
            }
            is PlaylistOverlaySlot.Missing -> {
                val source = slot.sourceKey?.let(sourceTracks::get)
                rows += PlaylistRow.Missing(
                    title = source?.title ?: slot.title,
                    artist = source?.artist ?: slot.artist,
                    album = source?.album ?: slot.album,
                    overlayIndex = overlayIndex,
                    sourceKey = slot.sourceKey,
                )
            }
        }
    }
    entry.forEachIndexed { index, song ->
        if (index !in used) {
            rows += PlaylistRow.Local(song, index)
        }
    }
    return rows
}

class PlaylistDetailViewModel(
    private val container: AppContainer,
    private val playlistId: String,
    initialName: String,
) : ViewModel() {

    private val repository = container.repository
    private val overlayStore = container.playlistOverlayStore
    private val appContext = container.applicationContext
    private var sourceTracks: Map<String, SoundnavExportItem> = emptyMap()
    private var playlistScope = container.homePlaylistScope()

    private val _uiState = MutableStateFlow(
        PlaylistDetailUiState(
            playlistId = playlistId,
            name = initialName,
        ),
    )
    val uiState: StateFlow<PlaylistDetailUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() = loadPlaylist(manualRematch = false)

    fun rematch() = loadPlaylist(manualRematch = true)

    private fun loadPlaylist(manualRematch: Boolean) {
        if (_uiState.value.isSaving) return
        viewModelScope.launch {
            val scope = container.homePlaylistScope()
            playlistScope = scope
            _uiState.update { it.copy(isLoading = !manualRematch, isSaving = true, errorMessage = null) }
            try {
                val playlist = repository.getPlaylist(playlistId)
                if (container.homePlaylistScope() != scope) return@launch
                sourceTracks = emptyMap()
                applyPlaylist(playlist, saving = true)
                val refreshed = container.collectionImport.rematchPlaylist(playlist)
                if (container.homePlaylistScope() != scope) return@launch
                sourceTracks = refreshed.sourceTracks
                applyPlaylist(refreshed.playlist, refreshed.overlay)
                if (manualRematch) {
                    val message = if (refreshed.retryFailed) R.string.export_import_failed
                        else R.string.playlist_rematch_done
                    _uiState.update { it.copy(infoMessage = appContext.getString(message)) }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = appContext.userFacingError(R.string.error_load_playlist),
                    )
                }
            } finally {
                _uiState.update { it.copy(isLoading = false, isSaving = false) }
            }
        }
    }

    private fun applyPlaylist(
        playlist: Playlist,
        overlay: PlaylistOverlay? = overlayStore.get(playlistId, playlistScope),
        saving: Boolean = false,
    ) {
        val rows = buildPlaylistRows(playlist.entry, overlay, sourceTracks)
        val playable = rows.mapNotNull { (it as? PlaylistRow.Local)?.song }
        _uiState.update {
            it.copy(
                isLoading = false,
                isSaving = saving,
                sourceUrl = overlay?.sourceUrl,
                name = playlist.name.ifBlank { it.name },
                coverArtUrl = repository.getCoverArtUrl(playlist.coverArt ?: playlist.id),
                rows = rows,
                playableSongs = playable,
            )
        }
    }

    fun openRenameDialog() {
        _uiState.update { it.copy(showRenameDialog = true) }
    }

    fun dismissRenameDialog() {
        _uiState.update { it.copy(showRenameDialog = false) }
    }

    fun rename(newName: String) {
        if (_uiState.value.isSaving) return
        val trimmed = newName.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, showRenameDialog = false) }
            try {
                repository.updatePlaylist(playlistId = playlistId, name = trimmed, expectedScope = playlistScope)
                _uiState.update {
                    it.copy(isSaving = false, name = trimmed, infoMessage = "Playlist renamed")
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = appContext.userFacingError(R.string.error_rename_playlist),
                    )
                }
            }
        }
    }

    fun openAddSongs() {
        _uiState.update { it.copy(showAddSongs = true, searchQuery = "", searchResults = emptyList()) }
    }

    fun dismissAddSongs() {
        _uiState.update {
            it.copy(showAddSongs = false, searchQuery = "", searchResults = emptyList())
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        viewModelScope.launch {
            if (query.isBlank()) {
                _uiState.update { it.copy(searchResults = emptyList(), isSearching = false) }
                return@launch
            }
            _uiState.update { it.copy(isSearching = true) }
            try {
                val results = repository.search(query)
                _uiState.update { it.copy(isSearching = false, searchResults = results) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        errorMessage = appContext.userFacingError(R.string.search_failed),
                    )
                }
            }
        }
    }

    fun addSong(song: Song) {
        if (_uiState.value.isSaving || container.musicExclusionStore.current().hides(song)) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                repository.updatePlaylist(playlistId = playlistId, songIdsToAdd = listOf(song.id), expectedScope = playlistScope)
                val overlay = overlayStore.get(playlistId, playlistScope)
                if (overlay != null) {
                    overlayStore.save(
                        overlay.copy(slots = overlay.slots + PlaylistOverlaySlot.Matched(song.id)),
                        playlistScope,
                    )
                }
                val playlist = repository.getPlaylist(playlistId)
                applyPlaylist(playlist)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = appContext.userFacingError(R.string.error_add_song),
                    )
                }
            }
        }
    }

    fun removeRowAt(rowIndex: Int) {
        if (_uiState.value.isSaving) return
        val row = _uiState.value.rows.getOrNull(rowIndex) ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                when (row) {
                    is PlaylistRow.Local -> {
                        repository.updatePlaylist(
                            playlistId = playlistId,
                            songIndexesToRemove = listOf(row.serverIndex),
                            expectedScope = playlistScope,
                        )
                        val overlay = overlayStore.get(playlistId, playlistScope)
                        if (overlay != null) {
                            val nextSlots = overlay.slots.toMutableList()
                            row.overlayIndex
                                ?.takeIf { (nextSlots.getOrNull(it) as? PlaylistOverlaySlot.Matched)?.songId == row.song.id }
                                ?.let(nextSlots::removeAt)
                            overlayStore.save(overlay.copy(slots = nextSlots), playlistScope)
                        }
                        val playlist = repository.getPlaylist(playlistId)
                        applyPlaylist(playlist)
                        _uiState.update {
                            it.copy(infoMessage = "Removed \"${row.song.displayTitle}\"")
                        }
                    }
                    is PlaylistRow.Missing -> {
                        val overlay = overlayStore.get(playlistId, playlistScope)
                        if (overlay == null) {
                            _uiState.update { it.copy(isSaving = false) }
                            return@launch
                        }
                        val nextSlots = overlay.slots.toMutableList()
                        if (row.overlayIndex in nextSlots.indices) {
                            nextSlots.removeAt(row.overlayIndex)
                        } else {
                            nextSlots.removeAll {
                                it is PlaylistOverlaySlot.Missing &&
                                    it.title == row.title &&
                                    it.artist == row.artist
                            }
                        }
                        overlayStore.save(overlay.copy(slots = nextSlots), playlistScope)
                        val playlist = repository.getPlaylist(playlistId)
                        applyPlaylist(playlist)
                        _uiState.update {
                            it.copy(infoMessage = "Removed \"${row.title}\"")
                        }
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = appContext.userFacingError(R.string.error_remove_song),
                    )
                }
            }
        }
    }

    fun uploadCover(imageBytes: ByteArray, mimeType: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            try {
                repository.uploadPlaylistCover(playlistId, imageBytes, mimeType)
                val coverUrl = repository.getCoverArtUrl(playlistId)?.let { "$it&cb=${System.currentTimeMillis()}" }
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        coverArtUrl = coverUrl,
                        infoMessage = "Cover updated",
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = appContext.userFacingError(R.string.error_upload_cover),
                    )
                }
            }
        }
    }

    fun consumeInfoMessage() {
        _uiState.update { it.copy(infoMessage = null) }
    }

    fun consumeErrorMessage() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun asPlaylist(): Playlist {
        val state = _uiState.value
        return Playlist(
            id = state.playlistId,
            name = state.name,
            songCount = state.playableSongs.size,
            entry = state.playableSongs,
        )
    }
}

class PlaylistDetailViewModelFactory(
    private val container: AppContainer,
    private val playlistId: String,
    private val initialName: String,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return PlaylistDetailViewModel(container, playlistId, initialName) as T
    }
}

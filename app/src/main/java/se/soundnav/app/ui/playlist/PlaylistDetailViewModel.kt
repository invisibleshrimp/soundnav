package se.soundnav.app.ui.playlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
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
    ) : PlaylistRow

    data class Missing(
        val title: String,
        val artist: String,
        val album: String? = null,
        val overlayIndex: Int,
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

fun buildPlaylistRows(entry: List<Song>, overlay: PlaylistOverlay?): List<PlaylistRow> {
    if (overlay == null || overlay.slots.isEmpty()) {
        return entry.mapIndexed { index, song -> PlaylistRow.Local(song, index) }
    }
    val byId = entry.associateBy { it.id }
    val used = mutableSetOf<String>()
    val rows = mutableListOf<PlaylistRow>()
    overlay.slots.forEachIndexed { overlayIndex, slot ->
        when (slot) {
            is PlaylistOverlaySlot.Matched -> {
                val song = byId[slot.songId]
                if (song != null && song.id !in used) {
                    used += song.id
                    val serverIndex = entry.indexOfFirst { it.id == song.id }
                    rows += PlaylistRow.Local(song, serverIndex)
                }
            }
            is PlaylistOverlaySlot.Missing -> {
                rows += PlaylistRow.Missing(
                    title = slot.title,
                    artist = slot.artist,
                    album = slot.album,
                    overlayIndex = overlayIndex,
                )
            }
        }
    }
    entry.forEachIndexed { index, song ->
        if (song.id !in used) {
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

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val playlist = repository.getPlaylist(playlistId)
                applyPlaylist(playlist)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = appContext.userFacingError(R.string.error_load_playlist),
                    )
                }
            }
        }
    }

    private fun applyPlaylist(playlist: Playlist) {
        val overlay = overlayStore.get(playlistId)
        val rows = buildPlaylistRows(playlist.entry, overlay)
        val playable = rows.mapNotNull { (it as? PlaylistRow.Local)?.song }
        _uiState.update {
            it.copy(
                isLoading = false,
                isSaving = false,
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
        val trimmed = newName.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, showRenameDialog = false) }
            try {
                repository.updatePlaylist(playlistId = playlistId, name = trimmed)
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
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                repository.updatePlaylist(playlistId = playlistId, songIdsToAdd = listOf(song.id))
                val overlay = overlayStore.get(playlistId)
                if (overlay != null) {
                    overlayStore.save(
                        overlay.copy(slots = overlay.slots + PlaylistOverlaySlot.Matched(song.id)),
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
        val row = _uiState.value.rows.getOrNull(rowIndex) ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                when (row) {
                    is PlaylistRow.Local -> {
                        repository.updatePlaylist(
                            playlistId = playlistId,
                            songIndexesToRemove = listOf(row.serverIndex),
                        )
                        val overlay = overlayStore.get(playlistId)
                        if (overlay != null) {
                            val nextSlots = overlay.slots.toMutableList()
                            val slotIndex = nextSlots.indexOfFirst {
                                it is PlaylistOverlaySlot.Matched && it.songId == row.song.id
                            }
                            if (slotIndex >= 0) nextSlots.removeAt(slotIndex)
                            overlayStore.save(overlay.copy(slots = nextSlots))
                        }
                        val playlist = repository.getPlaylist(playlistId)
                        applyPlaylist(playlist)
                        _uiState.update {
                            it.copy(infoMessage = "Removed \"${row.song.displayTitle}\"")
                        }
                    }
                    is PlaylistRow.Missing -> {
                        val overlay = overlayStore.get(playlistId)
                            ?: return@launch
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
                        overlayStore.save(overlay.copy(slots = nextSlots))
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
                val coverUrl = repository.getCoverArtUrl(playlistId)?.let { "$it&t=${System.currentTimeMillis()}" }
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

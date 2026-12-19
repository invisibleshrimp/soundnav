package se.soundnav.app.ui.library

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import se.soundnav.app.data.network.NavidromeRepository
import se.soundnav.app.data.network.SubsonicApiException
import se.soundnav.app.data.network.model.Album
import se.soundnav.app.data.network.model.Artist
import se.soundnav.app.data.network.model.Playlist
import se.soundnav.app.data.network.model.Song
import se.soundnav.app.data.local.MusicPreferenceStore
import se.soundnav.app.data.local.LibrarySecondaryFilterType
import se.soundnav.app.data.local.LibrarySortOrder
import se.soundnav.app.data.local.LibraryViewMode
import se.soundnav.app.data.offline.OfflineLibrary
import se.soundnav.app.R
import se.soundnav.app.ui.common.userFacingError

enum class LibraryFilter {
    Playlists,
    Songs,
    Albums,
    Artists,
    ;

    val storageValue: String
        get() = when (this) {
            Playlists -> "playlists"
            Songs -> "songs"
            Albums -> "albums"
            Artists -> "artists"
        }

    companion object {
        fun fromStorage(value: String?): LibraryFilter? {
            if (value.isNullOrBlank()) return null
            return entries.firstOrNull { it.storageValue == value }
        }
    }
}

enum class LibrarySourceMode {
    All,
    Downloaded,
}

data class LibraryUiState(
    val filter: LibraryFilter? = null,
    val sourceMode: LibrarySourceMode = LibrarySourceMode.All,
    val playlists: List<Playlist> = emptyList(),
    val songs: List<Song> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val searchQuery: String = "",
    /** Playlist ids that contain at least one downloaded song (or were downloaded as a whole). */
    val playlistsWithDownloads: Set<String> = emptySet(),
    val isResolvingDownloads: Boolean = false,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val selectedIds: Set<String> = emptySet(),
    val selectionFilter: LibraryFilter? = null,
    val isDeleting: Boolean = false,
    val viewMode: LibraryViewMode = LibraryViewMode.LIST,
    val sortOrder: LibrarySortOrder = LibrarySortOrder.NAME,
    val secondaryFilterType: LibrarySecondaryFilterType? = null,
    val secondaryFilterValue: String? = null,
) {
    val isSelectionMode: Boolean get() = selectedIds.isNotEmpty()
    val selectedCount: Int get() = selectedIds.size

    val displayedPlaylists: List<Playlist>
        get() = playlists.filterByQuery(searchQuery) { it.name }

    val displayedSongs: List<Song>
        get() = songs.filterByQuery(searchQuery) {
            listOfNotNull(it.displayTitle, it.artist, it.album).joinToString(" ")
        }

    val displayedAlbums: List<Album>
        get() = albums.filterByQuery(searchQuery) {
            listOfNotNull(it.displayTitle, it.artist).joinToString(" ")
        }

    val displayedArtists: List<Artist>
        get() = artists.filterByQuery(searchQuery) { it.name }

    val hasLoadedContent: Boolean
        get() = when (filter) {
            null -> playlists.isNotEmpty() || songs.isNotEmpty() || albums.isNotEmpty() || artists.isNotEmpty()
            LibraryFilter.Playlists -> playlists.isNotEmpty()
            LibraryFilter.Songs -> songs.isNotEmpty()
            LibraryFilter.Albums -> albums.isNotEmpty()
            LibraryFilter.Artists -> artists.isNotEmpty()
        }

    val displayedIsEmpty: Boolean
        get() = when (filter) {
            null -> displayedPlaylists.isEmpty() && displayedSongs.isEmpty() &&
                displayedAlbums.isEmpty() && displayedArtists.isEmpty()
            LibraryFilter.Playlists -> displayedPlaylists.isEmpty()
            LibraryFilter.Songs -> displayedSongs.isEmpty()
            LibraryFilter.Albums -> displayedAlbums.isEmpty()
            LibraryFilter.Artists -> displayedArtists.isEmpty()
        }
}

class LibraryViewModel(
    private val repository: NavidromeRepository,
    private val offlineLibrary: OfflineLibrary,
    private val musicPrefs: MusicPreferenceStore,
    private val appContext: Context,
    private val playlistOverlayStore: se.soundnav.app.data.local.PlaylistOverlayStore? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        LibraryUiState(
            filter = musicPrefs.getDefaultLibraryFilter(),
            viewMode = musicPrefs.getLibraryViewMode(musicPrefs.getDefaultLibraryFilter()),
            sortOrder = musicPrefs.getLibrarySortOrder(musicPrefs.getDefaultLibraryFilter()),
            secondaryFilterType = musicPrefs.getSecondaryFilterType(),
            secondaryFilterValue = musicPrefs.getSecondaryFilterValue(),
        ),
    )
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    private val refreshMutex = Mutex()

    init {
        refresh()
        viewModelScope.launch {
            offlineLibrary.state
                .map { it.songIds to it.playlistIds }
                .distinctUntilChanged()
                .collect {
                    if (_uiState.value.sourceMode == LibrarySourceMode.Downloaded) {
                        resolvePlaylistsWithDownloads()
                    }
                }
        }
    }

    private var sourceBeforeAutomaticOffline: LibrarySourceMode? = null

    fun applyAutomaticOfflineView(offline: Boolean) {
        if (offline && sourceBeforeAutomaticOffline == null) {
            sourceBeforeAutomaticOffline = _uiState.value.sourceMode
            setSourceMode(LibrarySourceMode.Downloaded)
        } else if (!offline) {
            val previous = sourceBeforeAutomaticOffline ?: return
            sourceBeforeAutomaticOffline = null
            setSourceMode(previous)
            if (previous == LibrarySourceMode.All) refresh()
        }
    }

    fun setSourceMode(mode: LibrarySourceMode) {
        if (_uiState.value.sourceMode == mode) return
        _uiState.update { it.copy(sourceMode = mode, selectedIds = emptySet(), selectionFilter = null) }
        if (mode == LibrarySourceMode.Downloaded) {
            viewModelScope.launch { resolvePlaylistsWithDownloads() }
        } else {
            _uiState.update {
                it.copy(playlistsWithDownloads = emptySet(), isResolvingDownloads = false)
            }
        }
    }

    fun selectFilter(filter: LibraryFilter) {
        if (_uiState.value.filter == filter) {
            clearFilter()
            return
        }
        _uiState.update {
            it.copy(
                filter = filter,
                viewMode = musicPrefs.getLibraryViewMode(filter),
                sortOrder = musicPrefs.getLibrarySortOrder(filter),
                selectedIds = emptySet(),
                selectionFilter = null,
                errorMessage = null,
            )
        }
        refresh()
    }

    fun clearFilter() {
        if (_uiState.value.filter == null) return
        _uiState.update {
            it.copy(
                filter = null,
                viewMode = musicPrefs.getLibraryViewMode(null),
                sortOrder = musicPrefs.getLibrarySortOrder(null),
                selectedIds = emptySet(),
                selectionFilter = null,
                errorMessage = null,
            )
        }
        refresh()
    }

    fun applyDefaultView() {
        val filter = musicPrefs.getDefaultLibraryFilter()
        if (_uiState.value.filter == filter) return
        _uiState.update {
            it.copy(
                filter = filter,
                viewMode = musicPrefs.getLibraryViewMode(filter),
                sortOrder = musicPrefs.getLibrarySortOrder(filter),
                selectedIds = emptySet(),
                selectionFilter = null,
                errorMessage = null,
            )
        }
        refresh()
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun clearSearchQuery() {
        if (_uiState.value.searchQuery.isEmpty()) return
        _uiState.update { it.copy(searchQuery = "") }
    }

    fun applyLibraryPresentationPreference() {
        _uiState.update {
            it.copy(
                viewMode = musicPrefs.getLibraryViewMode(it.filter),
                sortOrder = musicPrefs.getLibrarySortOrder(it.filter),
            )
        }
    }

    fun setViewMode(mode: LibraryViewMode) {
        if (_uiState.value.viewMode == mode) return
        musicPrefs.setLibraryViewMode(_uiState.value.filter, mode)
        _uiState.update { it.copy(viewMode = mode) }
    }

    fun setSortOrder(order: LibrarySortOrder) {
        if (_uiState.value.sortOrder == order) return
        musicPrefs.setLibrarySortOrder(_uiState.value.filter, order)
        _uiState.update { it.copy(sortOrder = order) }
    }

    fun setSecondaryFilter(type: LibrarySecondaryFilterType?, value: String?) {
        musicPrefs.setSecondaryFilter(type, value)
        _uiState.update {
            it.copy(
                secondaryFilterType = type,
                secondaryFilterValue = value?.takeIf { v -> v.isNotBlank() },
            )
        }
    }

    fun refresh() {
        viewModelScope.launch {
            refreshInternal()
        }
    }

    private suspend fun refreshInternal() {
        refreshMutex.withLock {
            val filter = _uiState.value.filter
            val hadContent = when (filter) {
                null -> _uiState.value.hasLoadedContent
                LibraryFilter.Playlists -> _uiState.value.playlists.isNotEmpty()
                LibraryFilter.Songs -> _uiState.value.songs.isNotEmpty()
                LibraryFilter.Albums -> _uiState.value.albums.isNotEmpty()
                LibraryFilter.Artists -> _uiState.value.artists.isNotEmpty()
            }
            _uiState.update {
                it.copy(
                    isLoading = !hadContent,
                    errorMessage = null,
                )
            }
            try {
                when (filter) {
                    null -> {
                        loadPlaylists()
                        loadSongs()
                        loadAlbums()
                        loadArtists()
                    }
                    LibraryFilter.Playlists -> loadPlaylists()
                    LibraryFilter.Songs -> loadSongs()
                    LibraryFilter.Albums -> loadAlbums()
                    LibraryFilter.Artists -> loadArtists()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: SubsonicApiException) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = appContext.userFacingError(R.string.error_load_library),
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = appContext.userFacingError(R.string.error_load_library),
                    )
                }
            }
        }
    }

    private suspend fun loadPlaylists() {
        val playlists = repository.getPlaylists()
        _uiState.update { state ->
            if (playlists.isEmpty() && state.playlists.isNotEmpty()) {
                state.copy(isLoading = false, errorMessage = null)
            } else {
                val validIds = playlists.map { it.id }.toSet()
                state.copy(
                    isLoading = false,
                    playlists = playlists,
                    errorMessage = null,
                    selectedIds = state.selectedIds.intersect(validIds),
                )
            }
        }
        if (_uiState.value.sourceMode == LibrarySourceMode.Downloaded) {
            resolvePlaylistsWithDownloads()
        }
    }

    private suspend fun resolvePlaylistsWithDownloads() {
        val playlists = _uiState.value.playlists
        val offline = offlineLibrary.state.value
        if (playlists.isEmpty()) {
            _uiState.update {
                it.copy(
                    playlistsWithDownloads = offline.playlistIds,
                    isResolvingDownloads = false,
                )
            }
            return
        }
        _uiState.update { it.copy(isResolvingDownloads = true) }
        val withDownloads = mutableSetOf<String>()
        withDownloads += offline.playlistIds.intersect(playlists.map { it.id }.toSet())
        val songIds = offline.songIds
        if (songIds.isNotEmpty()) {
            for (playlist in playlists) {
                if (playlist.id in withDownloads) continue
                val entry = runCatching { repository.getPlaylist(playlist.id).entry }
                    .getOrDefault(emptyList())
                if (entry.any { it.id in songIds }) {
                    withDownloads += playlist.id
                }
            }
        }
        _uiState.update {
            it.copy(
                playlistsWithDownloads = withDownloads,
                isResolvingDownloads = false,
            )
        }
    }

    private suspend fun loadSongs() {
        val songs = repository.getLibrarySongs()
        _uiState.update {
            it.copy(isLoading = false, songs = songs, errorMessage = null)
        }
    }

    private suspend fun loadAlbums() {
        val albums = repository.getAlbums()
        _uiState.update {
            it.copy(isLoading = false, albums = albums, errorMessage = null)
        }
    }

    private suspend fun loadArtists() {
        val artists = repository.getArtists()
        _uiState.update {
            it.copy(isLoading = false, artists = artists, errorMessage = null)
        }
    }

    fun startSelection(itemId: String, filter: LibraryFilter) {
        if (filter !in setOf(LibraryFilter.Playlists, LibraryFilter.Songs)) return
        _uiState.update {
            it.copy(selectedIds = setOf(itemId), selectionFilter = filter)
        }
    }

    fun toggleSelection(itemId: String, filter: LibraryFilter) {
        if (_uiState.value.selectionFilter != filter) return
        _uiState.update { state ->
            val next = if (itemId in state.selectedIds) {
                state.selectedIds - itemId
            } else {
                state.selectedIds + itemId
            }
            state.copy(
                selectedIds = next,
                selectionFilter = filter.takeIf { next.isNotEmpty() },
            )
        }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedIds = emptySet(), selectionFilter = null) }
    }

    fun deleteSelected(onSuccess: () -> Unit, onError: (String) -> Unit) {
        val ids = _uiState.value.selectedIds.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true) }
            try {
                ids.forEach { id ->
                    repository.deletePlaylist(id)
                    playlistOverlayStore?.remove(id)
                }
                _uiState.update { state ->
                    state.copy(
                        playlists = state.playlists.filterNot { it.id in ids },
                        selectedIds = emptySet(),
                        selectionFilter = null,
                        isDeleting = false,
                        errorMessage = null,
                    )
                }
                refreshInternal()
                onSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isDeleting = false) }
                onError(appContext.userFacingError(R.string.error_delete_playlists))
            }
        }
    }

    /**
     * Creates a playlist named like "Playlist #1", picking the next free number
     * from existing playlist titles that match [nameFormat] (e.g. `"Playlist #%1$d"`).
     */
    fun createDefaultPlaylist(
        nameFormat: String,
        onSuccess: (id: String, name: String) -> Unit,
        onError: (String) -> Unit,
    ) {
        viewModelScope.launch {
            try {
                val existingNames = runCatching { repository.getPlaylists().map { it.name } }
                    .getOrElse { _uiState.value.playlists.map { it.name } }
                val name = nextDefaultPlaylistName(nameFormat, existingNames)
                val playlist = repository.createPlaylist(name)
                val createdName = playlist.name.ifBlank { name }
                _uiState.update { state ->
                    val rest = state.playlists.filter { it.id != playlist.id }
                    state.copy(
                        playlists = listOf(playlist) + rest,
                        isLoading = false,
                        errorMessage = null,
                    )
                }
                if (_uiState.value.filter in setOf(null, LibraryFilter.Playlists)) {
                    refreshInternal()
                }
                onSuccess(playlist.id, createdName)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError(appContext.userFacingError(R.string.error_create_playlist))
            }
        }
    }

    suspend fun loadPlaylistSongs(playlistId: String) = repository.getPlaylist(playlistId).entry

    /**
     * Resolves every track represented by the current Music filter pill for shuffle playback.
     */
    suspend fun loadShuffleSongs(): List<Song> {
        val songs = when (_uiState.value.filter) {
            null, LibraryFilter.Songs -> repository.getLibrarySongs()
            LibraryFilter.Playlists -> repository.getPlaylists()
                .flatMap { playlist -> repository.getPlaylist(playlist.id).entry }
            LibraryFilter.Albums -> repository.getAlbums()
                .flatMap { album -> repository.getAlbumSongs(album.id) }
            LibraryFilter.Artists -> repository.getArtists()
                .flatMap { artist -> repository.getArtistSongs(artist.id) }
        }
        return songs.distinctBy { it.id }
    }
}

private fun <T> List<T>.filterByQuery(query: String, text: (T) -> String): List<T> {
    val needle = query.trim()
    if (needle.isEmpty()) return this
    return filter { text(it).contains(needle, ignoreCase = true) }
}

internal fun nextDefaultPlaylistName(format: String, existingNames: List<String>): String {
    val placeholder = "%1\$d"
    val altPlaceholder = "%d"
    val prefix = when {
        format.contains(placeholder) -> format.substringBefore(placeholder)
        format.contains(altPlaceholder) -> format.substringBefore(altPlaceholder)
        else -> format
    }
    val regex = Regex("^${Regex.escape(prefix)}(\\d+)$")
    val max = existingNames
        .mapNotNull { regex.matchEntire(it.trim())?.groupValues?.get(1)?.toIntOrNull() }
        .maxOrNull()
        ?: 0
    val next = max + 1
    return when {
        format.contains(placeholder) -> format.replace(placeholder, next.toString())
        format.contains(altPlaceholder) -> format.replace(altPlaceholder, next.toString())
        else -> "$prefix$next"
    }
}

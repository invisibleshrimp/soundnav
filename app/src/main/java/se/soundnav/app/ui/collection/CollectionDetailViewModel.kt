package se.soundnav.app.ui.collection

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
import se.soundnav.app.data.network.model.Song

enum class CollectionKind {
    Album,
    Artist,
}

data class CollectionDetailUiState(
    val kind: CollectionKind = CollectionKind.Album,
    val id: String = "",
    val name: String = "",
    val subtitle: String? = null,
    val coverArtUrl: String? = null,
    val songs: List<Song> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)

class CollectionDetailViewModel(
    private val container: AppContainer,
    private val kind: CollectionKind,
    private val collectionId: String,
    initialName: String,
) : ViewModel() {

    private val repository = container.repository
    private val appContext = container.applicationContext

    private val _uiState = MutableStateFlow(
        CollectionDetailUiState(
            kind = kind,
            id = collectionId,
            name = initialName,
        ),
    )
    val uiState: StateFlow<CollectionDetailUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                when (kind) {
                    CollectionKind.Album -> loadAlbum()
                    CollectionKind.Artist -> loadArtist()
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = appContext.userFacingError(R.string.error_load),
                    )
                }
            }
        }
    }

    private suspend fun loadAlbum() {
        val songs = repository.getAlbumSongs(collectionId)
        val coverId = songs.firstOrNull()?.coverArt ?: collectionId
        val subtitle = songs.firstOrNull()?.artist
        _uiState.update {
            it.copy(
                isLoading = false,
                songs = songs,
                subtitle = subtitle,
                coverArtUrl = repository.getCoverArtUrl(coverId),
                errorMessage = null,
            )
        }
    }

    private suspend fun loadArtist() {
        val (artist, songs) = repository.getArtistWithSongs(collectionId)
        val artistInfo = runCatching { repository.getArtistInfo(collectionId) }.getOrNull()
        val coverArtUrl = repository.resolveArtistImageUrl(
            artistInfo = artistInfo,
            artistCoverArt = artist?.coverArt,
            artistId = collectionId,
            fallbackCoverArt = songs.firstOrNull()?.coverArt,
        )
        _uiState.update {
            it.copy(
                isLoading = false,
                name = artist?.name?.takeIf { name -> name.isNotBlank() } ?: it.name,
                songs = songs,
                subtitle = null,
                coverArtUrl = coverArtUrl,
                errorMessage = null,
            )
        }
    }
}

class CollectionDetailViewModelFactory(
    private val container: AppContainer,
    private val kind: CollectionKind,
    private val collectionId: String,
    private val initialName: String,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return CollectionDetailViewModel(container, kind, collectionId, initialName) as T
    }
}

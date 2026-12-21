package se.soundnav.app.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import androidx.lifecycle.viewModelScope
import se.soundnav.app.AppContainer
import se.soundnav.app.R
import se.soundnav.app.data.network.model.Song
import se.soundnav.app.ui.common.rememberMusicExclusions
import se.soundnav.app.ui.common.SoundnavListRowDensity
import se.soundnav.app.ui.common.SoundnavMediaListRow
import se.soundnav.app.ui.common.ErrorStateContent
import se.soundnav.app.ui.common.ReportScrollToTop
import se.soundnav.app.ui.common.userFacingError
import se.soundnav.app.ui.player.LocalMiniPlayerOverlap
import se.soundnav.app.ui.theme.PitchBlack
import se.soundnav.app.ui.theme.SoundnavPurpleLight

data class GenreDetailUiState(
    val songs: List<Song> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)

class GenreDetailViewModel(
    private val container: AppContainer,
    private val genre: String,
) : ViewModel() {
    private val _uiState = MutableStateFlow(GenreDetailUiState())
    val uiState: StateFlow<GenreDetailUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching { container.repository.getSongsByGenre(genre) }
                .onSuccess { songs ->
                    _uiState.update { it.copy(songs = songs, isLoading = false, errorMessage = null) }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = container.applicationContext.userFacingError(R.string.error_load_genre),
                        )
                    }
                }
        }
    }
}

private class GenreDetailViewModelFactory(
    private val container: AppContainer,
    private val genre: String,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return GenreDetailViewModel(container, genre) as T
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GenreDetailScreen(
    container: AppContainer,
    genre: String,
    onBack: () -> Unit,
    onPlaySongs: (List<Song>, Int, String) -> Unit,
    onSongSelected: (List<Song>, Int, String) -> Unit = onPlaySongs,
    onSongOverflow: (Song) -> Unit,
    viewModel: GenreDetailViewModel = viewModel(
        factory = GenreDetailViewModelFactory(container, genre),
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val exclusions = rememberMusicExclusions(container)
    val songs = remember(uiState.songs, exclusions) { uiState.songs.filterNot(exclusions::hides) }
    val offlineState by container.offlineLibrary.state.collectAsStateWithLifecycle()
    val miniPlayerOverlap = LocalMiniPlayerOverlap.current
    val listState = rememberLazyListState()
    ReportScrollToTop(listState = listState)

    Scaffold(
        containerColor = PitchBlack,
        topBar = {
            TopAppBar(
                title = { Text(genre, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.settings_back),
                        )
                    }
                },
                actions = {
                    if (songs.isNotEmpty()) {
                        IconButton(onClick = { onPlaySongs(songs, 0, genre) }) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = stringResource(R.string.common_play),
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PitchBlack,
                    scrolledContainerColor = PitchBlack,
                ),
            )
        },
    ) { padding ->
        when {
            uiState.isLoading -> Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = SoundnavPurpleLight)
            }
            uiState.errorMessage != null -> Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                ErrorStateContent(
                    message = uiState.errorMessage.orEmpty(),
                    onRetry = viewModel::refresh,
                )
            }
            songs.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.search_genre_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            else -> LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(bottom = miniPlayerOverlap),
            ) {
                itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                    SoundnavMediaListRow(
                        title = song.displayTitle,
                        subtitle = listOfNotNull(song.artist, song.album).joinToString(" · "),
                        showCover = false,
                        density = SoundnavListRowDensity.Compact,
                        contentPadding = PaddingValues(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                        showOfflineIndicator = true,
                        downloaded = song.id in offlineState.songIds,
                        downloadProgress = offlineState.songProgress[song.id],
                        onClick = { onSongSelected(songs, index, genre) },
                        onOverflow = { onSongOverflow(song) },
                    )
                }
            }
        }
    }
}

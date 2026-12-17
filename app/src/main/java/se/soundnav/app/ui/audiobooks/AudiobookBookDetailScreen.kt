package se.soundnav.app.ui.audiobooks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import se.soundnav.app.AppContainer
import se.soundnav.app.R
import se.soundnav.app.data.audiobookshelf.AbsBook
import se.soundnav.app.data.audiobookshelf.AbsBookDetail
import se.soundnav.app.data.network.model.Song
import se.soundnav.app.ui.common.CollapsingCollectionHeroScaffold
import se.soundnav.app.ui.common.CoverArtKind
import se.soundnav.app.ui.common.ErrorStateContent
import se.soundnav.app.ui.common.HeroGlassIconButton
import se.soundnav.app.ui.common.OverflowTarget
import se.soundnav.app.ui.common.SoundnavListRowDensity
import se.soundnav.app.ui.common.SoundnavMediaListRow
import se.soundnav.app.ui.common.htmlToAnnotatedString
import se.soundnav.app.ui.common.isAudiobookTrackForBook
import se.soundnav.app.ui.common.userFacingError
import se.soundnav.app.ui.player.LocalMiniPlayerOverlap
import se.soundnav.app.ui.theme.PitchBlack
import se.soundnav.app.ui.theme.LocalSoundnavColors
import se.soundnav.app.ui.theme.SoundnavPurple
import se.soundnav.app.ui.theme.SoundnavPurpleLight
import se.soundnav.app.ui.theme.TextSecondary

data class AudiobookBookDetailUiState(
    val detail: AbsBookDetail? = null,
    val tracks: List<Song> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)

class AudiobookBookDetailViewModel(
    private val container: AppContainer,
    private val bookId: String,
) : ViewModel() {
    private val appContext = container.applicationContext

    private val _uiState = MutableStateFlow(AudiobookBookDetailUiState())
    val uiState: StateFlow<AudiobookBookDetailUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = it.detail == null, errorMessage = null) }
            try {
                val repository = container.audiobookshelfRepository
                val detail = repository.getBookDetail(bookId)
                val tracks = repository.getBookTracks(bookId)
                _uiState.update { it.copy(detail = detail, tracks = tracks, isLoading = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = appContext.userFacingError(R.string.error_load_detail),
                    )
                }
            }
        }
    }
}

class AudiobookBookDetailViewModelFactory(
    private val container: AppContainer,
    private val bookId: String,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        AudiobookBookDetailViewModel(container, bookId) as T
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudiobookBookDetailScreen(
    container: AppContainer,
    bookId: String,
    initialName: String,
    onBack: () -> Unit,
    onPlay: (AbsBook, List<Song>, Double?) -> Unit,
    onOverflow: (OverflowTarget) -> Unit = {},
    currentTrackId: String? = null,
    isPlaying: Boolean = false,
    viewModel: AudiobookBookDetailViewModel = viewModel(
        key = bookId,
        factory = AudiobookBookDetailViewModelFactory(container, bookId),
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val miniPlayerOverlap = LocalMiniPlayerOverlap.current

    Scaffold(
        containerColor = PitchBlack,
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding()),
        ) {
            when {
                uiState.isLoading && uiState.detail == null -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = SoundnavPurpleLight,
                    )
                }
                uiState.errorMessage != null && uiState.detail == null -> {
                    ErrorStateContent(
                        message = uiState.errorMessage.orEmpty(),
                        onRetry = viewModel::refresh,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                uiState.detail != null -> {
                    val detail = uiState.detail!!
                    val book = detail.book
                    val tracks = uiState.tracks
                    val durationSeconds = book.durationSeconds
                        ?: tracks.sumOf { it.duration?.toDouble() ?: 0.0 }.takeIf { it > 0.0 }
                    val heroSubtitle = listOfNotNull(
                        book.author?.takeIf { it.isNotBlank() },
                        book.narrator?.takeIf { it.isNotBlank() },
                    ).joinToString(" · ").takeIf { it.isNotBlank() }

                    CollapsingCollectionHeroScaffold(
                        modifier = Modifier.fillMaxSize(),
                        title = book.title.ifBlank { initialName },
                        coverImageUrl = book.coverUrl,
                        subtitle = heroSubtitle,
                        showPlay = tracks.isNotEmpty(),
                        showShuffle = false,
                        coverKind = CoverArtKind.Book,
                        onBack = onBack,
                        onPlay = { onPlay(book, tracks, null) },
                        topActions = {
                            val topActionTint = if (!book.coverUrl.isNullOrBlank() || LocalSoundnavColors.current.isDark) {
                                Color.White
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                            HeroGlassIconButton(
                                onClick = { onOverflow(OverflowTarget.AbsBookItem(book)) },
                                contentDescription = stringResource(R.string.player_more_options),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = null,
                                    tint = topActionTint,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        },
                    ) {
                        item {
                            BookProgressSection(
                                book = book,
                                durationSeconds = durationSeconds,
                            )
                        }
                        item {
                            BookMetadataSection(
                                detail = detail,
                                durationSeconds = durationSeconds,
                            )
                        }
                        detail.description?.let { description ->
                            item {
                                BookDescriptionSection(description = description)
                            }
                        }
                        if (detail.chapters.isNotEmpty() || tracks.isNotEmpty()) {
                            item {
                                Text(
                                    stringResource(R.string.audiobook_detail_chapters_tracks),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = 8.dp,
                                        bottom = 4.dp,
                                    ),
                                )
                            }
                            if (detail.chapters.isNotEmpty()) {
                                itemsIndexed(
                                    detail.chapters,
                                    key = { index, _ -> "chapter-$index" },
                                ) { index, chapter ->
                                    SoundnavMediaListRow(
                                        title = chapter.title,
                                        subtitle = formatDuration(chapter.startSeconds),
                                        coverUrl = book.coverUrl,
                                        coverContentDescription = book.title,
                                        coverPlaceholder = Icons.Default.Headset,
                                        density = SoundnavListRowDensity.Compact,
                                        onClick = { onPlay(book, tracks, chapter.startSeconds) },
                                    )
                                    if (index < detail.chapters.lastIndex || tracks.isNotEmpty()) {
                                        DetailDivider()
                                    }
                                }
                            }
                            itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
                                val trackIsCurrent = isAudiobookTrackForBook(currentTrackId, book.id) &&
                                    currentTrackId == track.id
                                SoundnavMediaListRow(
                                    title = track.title,
                                    subtitle = track.duration?.let { formatDuration(it.toDouble()) },
                                    coverUrl = book.coverUrl,
                                    coverContentDescription = book.title,
                                    coverPlaceholder = Icons.Default.Headset,
                                    density = SoundnavListRowDensity.Compact,
                                    isCurrent = trackIsCurrent,
                                    isPlaying = isPlaying && trackIsCurrent,
                                    onClick = {
                                        onPlay(book, tracks, trackStartSeconds(tracks, index))
                                    },
                                )
                                if (index < tracks.lastIndex) {
                                    DetailDivider()
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(24.dp + miniPlayerOverlap)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookProgressSection(
    book: AbsBook,
    durationSeconds: Double?,
) {
    val progress = if (book.isFinished) 1f else book.playProgress ?: 0f
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            stringResource(
                R.string.audiobook_detail_progress,
                formatDuration(book.currentTimeSeconds ?: (durationSeconds ?: 0.0) * progress),
                (progress * 100).toInt(),
            ),
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
        )
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = SoundnavPurple,
            trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f),
        )
    }
}

@Composable
private fun BookMetadataSection(
    detail: AbsBookDetail,
    durationSeconds: Double?,
) {
    val book = detail.book
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        BookMetadata(R.string.audiobook_detail_author, book.author)
        BookMetadata(R.string.audiobook_detail_series, detail.series)
        BookMetadata(R.string.audiobook_detail_duration, durationSeconds?.let(::formatDuration))
        BookMetadata(R.string.audiobook_detail_narrators, book.narrator)
        BookMetadata(
            R.string.audiobook_detail_genres,
            detail.genres.joinToString(", ").takeIf { it.isNotBlank() },
        )
        BookMetadata(R.string.audiobook_detail_published_year, detail.publishedYear)
    }
}

@Composable
private fun BookDescriptionSection(description: String) {
    var descriptionExpanded by remember(description) { mutableStateOf(false) }
    val annotatedDescription = remember(description) { htmlToAnnotatedString(description) }
    val isTruncatable = annotatedDescription.length > 220
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            stringResource(R.string.audiobook_detail_description),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            annotatedDescription,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
            color = TextSecondary,
            maxLines = if (descriptionExpanded) Int.MAX_VALUE else 4,
            overflow = TextOverflow.Ellipsis,
        )
        if (isTruncatable) {
            Text(
                stringResource(
                    if (descriptionExpanded) R.string.audiobook_detail_show_less
                    else R.string.audiobook_detail_show_more,
                ),
                modifier = Modifier
                    .padding(top = 6.dp)
                    .clickable { descriptionExpanded = !descriptionExpanded },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = SoundnavPurpleLight,
            )
        }
    }
}

@Composable
private fun BookMetadata(label: Int, value: String?) {
    value?.takeIf { it.isNotBlank() }?.let {
        Row(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
            Text(
                stringResource(label),
                Modifier.weight(0.34f),
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
            )
            Text(
                it,
                Modifier.weight(0.66f),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun DetailDivider() {
    HorizontalDivider(
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
    )
}

private fun trackStartSeconds(tracks: List<Song>, index: Int): Double =
    tracks.take(index).sumOf { it.duration?.toDouble() ?: 0.0 }

private fun formatDuration(seconds: Double): String {
    val totalMinutes = (seconds.coerceAtLeast(0.0) / 60).toInt()
    return if (totalMinutes >= 60) "${totalMinutes / 60}h ${totalMinutes % 60}m" else "${totalMinutes}m"
}

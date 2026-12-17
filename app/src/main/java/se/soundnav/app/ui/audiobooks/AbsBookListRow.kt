package se.soundnav.app.ui.audiobooks

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import se.soundnav.app.R
import se.soundnav.app.data.audiobookshelf.AbsBook
import se.soundnav.app.data.metadata.RemoteSeriesBook
import se.soundnav.app.ui.common.SoundnavListRowDensity
import se.soundnav.app.ui.common.SoundnavListRowSeriesSequencePill
import se.soundnav.app.ui.common.SoundnavMediaListRow

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AbsBookListRow(
    book: AbsBook,
    downloaded: Boolean = false,
    offlineProgress: Float? = null,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
    selected: Boolean = false,
    selectionMode: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onOverflow: (() -> Unit)? = null,
    showSeriesSequence: Boolean = false,
    density: SoundnavListRowDensity = SoundnavListRowDensity.Standard,
    modifier: Modifier = Modifier,
) {
    SoundnavMediaListRow(
        title = book.title,
        subtitle = listOfNotNull(book.author, book.narrator).joinToString(" · "),
        coverUrl = book.coverUrl,
        coverContentDescription = book.title,
        coverPlaceholder = Icons.Default.Headset,
        showFinishedBadge = book.isFinished || (book.playProgress ?: 0f) >= 0.995f,
        titleLeading = book.sequence?.takeIf { showSeriesSequence && it.isNotBlank() }?.let { sequence ->
            {
                SoundnavListRowSeriesSequencePill(sequence)
            }
        },
        belowSubtitle = {
            BookListeningProgress(book, Modifier.padding(top = 6.dp))
        },
        isCurrent = isCurrent,
        isPlaying = isPlaying,
        selected = selected,
        selectionMode = selectionMode,
        showOfflineIndicator = true,
        downloaded = downloaded,
        downloadProgress = offlineProgress,
        onOverflow = if (!selectionMode) onOverflow else null,
        enabled = enabled,
        onClick = onClick,
        onLongClick = onLongClick,
        density = density,
        modifier = modifier,
    )
}

@Composable
internal fun MissingSeriesBookListRow(
    remote: RemoteSeriesBook,
    density: SoundnavListRowDensity = SoundnavListRowDensity.Compact,
    modifier: Modifier = Modifier,
) {
    val muted = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
    val mutedVariant = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    SoundnavMediaListRow(
        title = remote.title,
        subtitle = listOfNotNull(
            remote.author,
            stringResource(R.string.series_book_not_in_library),
        ).joinToString(" · "),
        coverUrl = null,
        coverContentDescription = remote.title,
        coverPlaceholder = Icons.Default.Headset,
        titleColor = muted,
        subtitleColor = mutedVariant,
        titleLeading = remote.sequence?.takeIf { it.isNotBlank() }?.let { sequence ->
            {
                SoundnavListRowSeriesSequencePill(sequence)
            }
        },
        showOfflineIndicator = false,
        enabled = false,
        onClick = {},
        density = density,
        modifier = modifier.alpha(0.72f),
    )
}

package se.soundnav.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import se.soundnav.app.AppContainer
import se.soundnav.app.R
import se.soundnav.app.data.audiobookshelf.AbsBook
import se.soundnav.app.data.local.HomeSectionEntry
import se.soundnav.app.data.local.HomeSectionId
import se.soundnav.app.data.network.model.Song
import se.soundnav.app.ui.audiobooks.remainingTimeSeconds
import se.soundnav.app.ui.common.CoverArtKind
import se.soundnav.app.ui.common.OverflowTarget
import se.soundnav.app.ui.common.isAudiobookTrackForBook
import se.soundnav.app.ui.theme.SoundnavSpacing

private sealed interface PinnedContent {
    data class Playlist(val name: String, val songs: List<Song>) : PinnedContent
    data class Series(val books: List<AbsBook>) : PinnedContent
}

@Composable
internal fun PinnedHomeSection(
    entry: HomeSectionEntry,
    container: AppContainer,
    refreshToken: Pair<Int, Int>,
    currentTrackId: String?,
    isPlaying: Boolean,
    onOpen: () -> Unit,
    onOverflow: (OverflowTarget) -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onOpenBook: (AbsBook) -> Unit,
) {
    val pin = entry.pin ?: return
    var content by remember(entry.key) { mutableStateOf<PinnedContent?>(null) }
    var failed by remember(entry.key) { mutableStateOf(false) }
    var retry by remember(entry.key) { mutableIntStateOf(0) }
    LaunchedEffect(entry.key, refreshToken, retry) {
        failed = false
        try {
            content = if (entry.id == HomeSectionId.PinnedPlaylist) {
                val playlist = container.repository.getPlaylist(pin.mediaId)
                PinnedContent.Playlist(playlist.name, playlist.entry)
            } else {
                PinnedContent.Series(container.audiobookshelfRepository.getSeriesBooks(pin.mediaId))
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            failed = true
        }
    }

    when (val loaded = content) {
        is PinnedContent.Playlist -> HomeSection(
            title = loaded.name,
            layout = entry.layout,
            items = loaded.songs,
            itemLimit = entry.displayedItemLimit,
            itemKey = { index, song -> "$index:${song.id}" },
            onOpen = onOpen,
        ) { index, song ->
            MediaCard(
                title = song.displayTitle,
                subtitle = song.artist.orEmpty(),
                imageUrl = container.repository.getCoverArtUrl(song.coverArt ?: song.id),
                isCurrent = currentTrackId == song.id,
                isPlaying = isPlaying,
                onClick = { onPlaySongs(loaded.songs, index) },
                onLongClick = { onOverflow(OverflowTarget.SongItem(song)) },
            )
        }
        is PinnedContent.Series -> HomeSection(
            title = pin.title,
            layout = entry.layout,
            items = loaded.books,
            itemLimit = entry.displayedItemLimit,
            itemKey = { _, book -> book.id },
            onOpen = onOpen,
        ) { _, book ->
            MediaCard(
                title = book.title,
                subtitle = listOfNotNull(book.author, book.narrator).joinToString(" · "),
                imageUrl = book.coverUrl,
                progress = book.playProgress,
                isFinished = book.isFinished,
                remainingTimeSeconds = book.remainingTimeSeconds(),
                isCurrent = isAudiobookTrackForBook(currentTrackId, book.id),
                isPlaying = isPlaying,
                coverKind = CoverArtKind.Book,
                onClick = { onOpenBook(book) },
                onLongClick = { onOverflow(OverflowTarget.AbsBookItem(book)) },
            )
        }
        null -> Column {
            HomeSection<Unit>(
                title = pin.title,
                layout = entry.layout,
                items = emptyList(),
                itemKey = { _, _ -> "" },
                onOpen = onOpen,
            ) { _, _ -> }
            if (!failed) {
                CircularProgressIndicator(modifier = Modifier.padding(horizontal = SoundnavSpacing.Md).size(18.dp),
                    strokeWidth = 2.dp)
            }
        }
    }
    if (failed) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = SoundnavSpacing.Md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.settings_server_failed), style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = { retry++ }) { Text(stringResource(R.string.common_retry)) }
        }
    }
}

package se.soundnav.app.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import se.soundnav.app.R
import se.soundnav.app.data.network.SongLyrics
import se.soundnav.app.ui.theme.LocalAnimationsEnabled
import se.soundnav.app.ui.theme.SoundnavPurpleLight

/** How long automatic scrolling waits after the user has scrolled the lyrics. */
private const val MANUAL_SCROLL_PAUSE_MS = 5_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerLyricsSheet(
    trackId: String,
    artist: String,
    title: String,
    durationSeconds: Int?,
    positionMs: Long,
    onFetchLyrics: suspend (
        trackId: String,
        artist: String,
        title: String,
        durationSeconds: Int?,
    ) -> SongLyrics?,
    onSeek: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var isLoading by remember(trackId) { mutableStateOf(true) }
    var lyrics by remember(trackId) { mutableStateOf<SongLyrics?>(null) }

    LaunchedEffect(trackId, artist, title, durationSeconds) {
        isLoading = true
        lyrics = try {
            onFetchLyrics(trackId, artist, title, durationSeconds)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
        isLoading = false
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Text(
            text = stringResource(R.string.player_lyrics),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )
        val loaded = lyrics
        when {
            isLoading -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = SoundnavPurpleLight)
            }
            loaded == null -> Text(
                text = stringResource(R.string.player_lyrics_unavailable),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp),
            )
            else -> LyricsLines(loaded, positionMs, onSeek)
        }
    }
}

@Composable
private fun LyricsLines(
    lyrics: SongLyrics,
    positionMs: Long,
    onSeek: (Long) -> Unit,
) {
    val listState = rememberLazyListState()
    val animationsEnabled = LocalAnimationsEnabled.current
    val currentLine = lyrics.lineIndexAt(positionMs)
    var followPlayback by remember(lyrics) { mutableStateOf(true) }

    LaunchedEffect(listState) {
        listState.interactionSource.interactions
            .filter { it is DragInteraction }
            .collectLatest { interaction ->
                followPlayback = false
                if (interaction !is DragInteraction.Start) {
                    delay(MANUAL_SCROLL_PAUSE_MS)
                    followPlayback = true
                }
            }
    }
    LaunchedEffect(currentLine, followPlayback) {
        if (currentLine < 0 || !followPlayback) return@LaunchedEffect
        // Keep the current line in the upper third, with the next lines readable below it.
        val offset = -listState.layoutInfo.viewportSize.height / 3
        if (animationsEnabled) listState.animateScrollToItem(currentLine, offset)
        else listState.scrollToItem(currentLine, offset)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 520.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
    ) {
        itemsIndexed(lyrics.lines) { index, line ->
            val isCurrent = index == currentLine
            val startMs = line.startMs
            Text(
                text = line.text.ifBlank { if (lyrics.isSynced) "♪" else " " },
                style = if (lyrics.isSynced) {
                    MaterialTheme.typography.titleMedium
                } else {
                    MaterialTheme.typography.bodyLarge
                },
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    isCurrent -> SoundnavPurpleLight
                    lyrics.isSynced -> MaterialTheme.colorScheme.onSurfaceVariant
                    else -> MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (lyrics.isSynced && startMs != null) {
                            Modifier
                                .clickable {
                                    followPlayback = true
                                    onSeek(startMs)
                                }
                                .semantics { selected = isCurrent }
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = 20.dp, vertical = if (lyrics.isSynced) 10.dp else 3.dp),
            )
        }
    }
}

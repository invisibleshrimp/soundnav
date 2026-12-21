package se.soundnav.app.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import se.soundnav.app.data.audiobookshelf.AbsAuthor
import se.soundnav.app.data.audiobookshelf.AbsBook
import se.soundnav.app.data.audiobookshelf.AbsSeries
import se.soundnav.app.data.home.HomeFeed
import se.soundnav.app.data.local.HomeSectionId
import se.soundnav.app.data.network.model.Album
import se.soundnav.app.data.network.model.Song
import se.soundnav.app.ui.audiobooks.AudiobookProgress
import se.soundnav.app.ui.audiobooks.remainingTimeSeconds
import se.soundnav.app.ui.common.CoverArtKind
import se.soundnav.app.ui.common.ErrorStateContent
import se.soundnav.app.ui.common.OverflowTarget
import se.soundnav.app.ui.common.ReportScrollToTop
import se.soundnav.app.ui.common.SoundnavListRowDensity
import se.soundnav.app.ui.common.SoundnavMediaListRow
import se.soundnav.app.ui.common.booksCountLabel
import se.soundnav.app.ui.common.isAudiobookTrackForBook
import se.soundnav.app.ui.common.rememberMusicExclusions
import se.soundnav.app.ui.player.LocalMiniPlayerOverlap
import se.soundnav.app.ui.theme.SoundnavPurpleLight

private const val FULL_SECTION_LIMIT = 100

/** Everything behind "Show all" on a Home section, as one list. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeSectionScreen(
    container: AppContainer,
    section: HomeSectionId,
    onBack: () -> Unit,
    onSongSelected: (List<Song>, Int, String) -> Unit,
    onAlbumSelected: (Album) -> Unit,
    onAudiobookSelected: (AbsBook) -> Unit,
    onSeriesSelected: (AbsSeries) -> Unit,
    onAuthorSelected: (AbsAuthor) -> Unit,
    onOverflow: (OverflowTarget) -> Unit,
    currentTrackId: String?,
    isPlaying: Boolean,
) {
    val title = stringResource(section.titleRes)
    val exclusions = rememberMusicExclusions(container)
    var loaded by remember(section) { mutableStateOf<HomeFeed?>(null) }
    var failed by remember(section) { mutableStateOf(false) }
    var attempt by remember(section) { mutableIntStateOf(0) }
    LaunchedEffect(section, attempt, exclusions) {
        failed = false
        try {
            val request = homeSectionRequests(container, setOf(section), FULL_SECTION_LIMIT)[section]
            loaded = request?.invoke()?.invoke(HomeFeed()) ?: HomeFeed()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            failed = loaded == null
        }
    }
    val listState = rememberLazyListState()
    ReportScrollToTop(listState = listState)

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(title) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.settings_back))
                }
            },
        )
        val feed = remember(loaded, exclusions) { loaded?.withMusicExclusions(exclusions) }
        val overlap = LocalMiniPlayerOverlap.current
        if (feed == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(bottom = overlap),
                contentAlignment = Alignment.Center,
            ) {
                if (failed) {
                    ErrorStateContent(message = stringResource(R.string.error_load), onRetry = { attempt++ })
                } else {
                    CircularProgressIndicator(color = SoundnavPurpleLight)
                }
            }
            return@Column
        }
        val songs = feed.songsFor(section)
        val albums = feed.albumsFor(section)
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = overlap + 16.dp),
        ) {
            itemsIndexed(songs, key = { _, song -> "song-${song.id}" }) { index, song ->
                SoundnavMediaListRow(
                    title = song.displayTitle,
                    subtitle = listOfNotNull(song.artist, song.album).joinToString(" · "),
                    coverUrl = container.repository.getCoverArtUrl(song.coverArt ?: song.id),
                    density = SoundnavListRowDensity.Search,
                    isCurrent = song.id == currentTrackId,
                    isPlaying = isPlaying,
                    onClick = { onSongSelected(songs, index, title) },
                    onOverflow = { onOverflow(OverflowTarget.SongItem(song)) },
                )
            }
            itemsIndexed(albums, key = { _, album -> "album-${album.id}" }) { _, album ->
                SoundnavMediaListRow(
                    title = album.displayTitle,
                    subtitle = album.artist,
                    coverUrl = container.repository.getCoverArtUrl(album.coverArt ?: album.id),
                    density = SoundnavListRowDensity.Search,
                    onClick = { onAlbumSelected(album) },
                    onOverflow = { onOverflow(OverflowTarget.AlbumItem(album)) },
                )
            }
            itemsIndexed(feed.recentlyAddedAudiobooks, key = { _, book -> "book-${book.id}" }) { _, book ->
                SoundnavMediaListRow(
                    title = book.title,
                    subtitle = listOfNotNull(book.author, book.narrator).joinToString(" · "),
                    coverUrl = book.coverUrl,
                    coverKind = CoverArtKind.Book,
                    showFinishedBadge = book.isFinished,
                    belowSubtitle = {
                        AudiobookProgress(
                            progress = book.playProgress,
                            isFinished = book.isFinished,
                            remainingTimeSeconds = book.remainingTimeSeconds(),
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    },
                    density = SoundnavListRowDensity.Search,
                    isCurrent = isAudiobookTrackForBook(currentTrackId, book.id),
                    isPlaying = isPlaying,
                    onClick = { onAudiobookSelected(book) },
                    onOverflow = { onOverflow(OverflowTarget.AbsBookItem(book)) },
                )
            }
            itemsIndexed(feed.recentlyAddedSeries, key = { _, series -> "series-${series.id}" }) { _, series ->
                SoundnavMediaListRow(
                    title = series.name,
                    subtitle = booksCountLabel(series.bookCount),
                    coverUrl = series.coverUrl,
                    coverKind = CoverArtKind.Book,
                    showFinishedBadge = series.isFinished,
                    density = SoundnavListRowDensity.Search,
                    onClick = { onSeriesSelected(series) },
                    onOverflow = { onOverflow(OverflowTarget.AbsSeriesItem(series)) },
                )
            }
            itemsIndexed(feed.newestAuthors, key = { _, author -> "author-${author.id}" }) { _, author ->
                SoundnavMediaListRow(
                    title = author.name,
                    subtitle = booksCountLabel(author.bookCount),
                    coverUrl = author.imageUrl,
                    circularCover = true,
                    density = SoundnavListRowDensity.Search,
                    onClick = { onAuthorSelected(author) },
                )
            }
        }
    }
}

private fun HomeFeed.songsFor(section: HomeSectionId): List<Song> = when (section) {
    HomeSectionId.Liked -> liked
    HomeSectionId.RecentlyAddedSongs -> recentlyAddedSongs
    HomeSectionId.RecentlyPlayedSongs -> recentlyPlayedSongs
    else -> emptyList()
}.distinctBy { it.id }

private fun HomeFeed.albumsFor(section: HomeSectionId): List<Album> = when (section) {
    HomeSectionId.Favorites -> favorites
    HomeSectionId.TopRated -> topRated
    HomeSectionId.RecentlyAddedAlbums -> recentlyAdded
    HomeSectionId.RecentlyPlayedAlbums -> recentlyPlayed
    else -> emptyList()
}.distinctBy { it.id }

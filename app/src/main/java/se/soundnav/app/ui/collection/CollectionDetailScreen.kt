package se.soundnav.app.ui.collection

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import se.soundnav.app.AppContainer
import se.soundnav.app.R
import se.soundnav.app.data.network.model.Song
import se.soundnav.app.data.offline.OfflineState
import se.soundnav.app.notifications.FollowedArtistReleaseWorker
import se.soundnav.app.ui.common.rememberMusicExclusions
import se.soundnav.app.ui.common.CollapsingCollectionHeroScaffold
import se.soundnav.app.ui.common.ErrorStateContent
import se.soundnav.app.ui.common.HeroGlassIconButton
import se.soundnav.app.ui.common.OverflowTarget
import se.soundnav.app.ui.common.SoundnavListRowDensity
import se.soundnav.app.ui.common.SoundnavMediaListRow
import se.soundnav.app.ui.common.songsCountLabel
import se.soundnav.app.ui.player.LocalMiniPlayerOverlap
import se.soundnav.app.ui.theme.PitchBlack
import se.soundnav.app.ui.theme.SoundnavIconSize
import se.soundnav.app.ui.theme.SoundnavPurpleLight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionDetailScreen(
    container: AppContainer,
    kind: CollectionKind,
    collectionId: String,
    initialName: String,
    onBack: () -> Unit,
    onPlaySongs: (List<Song>, Int, String) -> Unit,
    onSongSelected: (List<Song>, Int, String) -> Unit = onPlaySongs,
    onOverflow: (OverflowTarget) -> Unit,
    currentTrackId: String? = null,
    isPlaying: Boolean = false,
    offlineOnly: Boolean = false,
    viewModel: CollectionDetailViewModel = viewModel(
        factory = CollectionDetailViewModelFactory(container, kind, collectionId, initialName),
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val exclusions = rememberMusicExclusions(container)
    val songs = remember(uiState.songs, exclusions) { uiState.songs.filterNot(exclusions::hides) }
    val offlineState by container.offlineLibrary.state.collectAsStateWithLifecycle()
    val miniPlayerOverlap = LocalMiniPlayerOverlap.current
    val scope = rememberCoroutineScope()
    var isFollowing by remember(collectionId, kind) {
        mutableStateOf(
            kind == CollectionKind.Artist &&
                container.followedArtistsStore.isFollowed(collectionId),
        )
    }
    val fallbackNameRes = when (kind) {
        CollectionKind.Album -> R.string.collection_album
        CollectionKind.Artist -> R.string.collection_artist
    }
    val emptyMessageRes = when (kind) {
        CollectionKind.Album -> R.string.library_album_empty
        CollectionKind.Artist -> R.string.library_artist_empty
    }

    Scaffold(
        containerColor = PitchBlack,
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding()),
        ) {
            when {
                uiState.isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = SoundnavPurpleLight,
                    )
                }
                uiState.errorMessage != null && songs.isEmpty() -> {
                    ErrorStateContent(
                        message = uiState.errorMessage.orEmpty(),
                        onRetry = viewModel::refresh,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                else -> {
                    val playableSongs = if (offlineOnly) {
                        songs.filter { it.id in offlineState.songIds }
                    } else {
                        songs
                    }
                    val displayName = uiState.name.ifBlank { stringResource(fallbackNameRes) }
                    val heroSubtitle = uiState.subtitle?.takeIf { it.isNotBlank() }
                        ?: playableSongs.size.takeIf { it > 0 }?.let {
                            songsCountLabel(it)
                        }

                    CollapsingCollectionHeroScaffold(
                        modifier = Modifier.fillMaxSize(),
                        title = displayName,
                        coverImageUrl = uiState.coverArtUrl,
                        subtitle = heroSubtitle,
                        showPlay = playableSongs.isNotEmpty(),
                        showShuffle = playableSongs.isNotEmpty(),
                        onBack = onBack,
                        onPlay = {
                            if (playableSongs.isNotEmpty()) {
                                onPlaySongs(playableSongs, 0, uiState.name)
                            }
                        },
                        onShuffle = {
                            if (playableSongs.isNotEmpty()) {
                                onPlaySongs(playableSongs.shuffled(), 0, uiState.name)
                            }
                        },
                        topActions = {
                            if (kind == CollectionKind.Artist) {
                                HeroGlassIconButton(
                                    onClick = {
                                        scope.launch {
                                            if (isFollowing) {
                                                container.followedArtistsStore.unfollow(collectionId)
                                                isFollowing = false
                                            } else {
                                                val mbMatch = withContext(Dispatchers.IO) {
                                                    runCatching {
                                                        container.musicBrainzReleaseClient
                                                            .findArtist(displayName)
                                                    }.getOrNull()
                                                }
                                                container.followedArtistsStore.follow(
                                                    artistId = collectionId,
                                                    name = displayName,
                                                    musicBrainzId = mbMatch?.mbid,
                                                )
                                                val seedIds = withContext(Dispatchers.IO) {
                                                    val mbid = mbMatch?.mbid ?: return@withContext emptySet()
                                                    runCatching {
                                                        container.musicBrainzReleaseClient
                                                            .recentReleaseGroups(mbid)
                                                            .map { it.id }
                                                            .toSet()
                                                    }.getOrDefault(emptySet())
                                                }
                                                container.followedArtistsStore.setKnownReleaseGroupIds(
                                                    collectionId,
                                                    seedIds,
                                                )
                                                isFollowing = true
                                            }
                                            FollowedArtistReleaseWorker.rescheduleIfNeeded(
                                                container.applicationContext,
                                            )
                                        }
                                    },
                                    contentDescription = stringResource(
                                        if (isFollowing) {
                                            R.string.artist_unfollow
                                        } else {
                                            R.string.artist_follow
                                        },
                                    ),
                                ) {
                                    Icon(
                                        imageVector = if (isFollowing) {
                                            Icons.Default.PersonRemove
                                        } else {
                                            Icons.Default.PersonAdd
                                        },
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(SoundnavIconSize.Md),
                                    )
                                }
                            }
                        },
                    ) {
                        if (songs.isEmpty()) {
                            item {
                                Text(
                                    text = stringResource(emptyMessageRes),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 32.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            itemsIndexed(
                                songs,
                                key = { index, song -> "${song.id}-$index" },
                            ) { index, song ->
                                ArtistSongListRow(
                                    container = container,
                                    song = song,
                                    kind = kind,
                                    offlineOnly = offlineOnly,
                                    offlineState = offlineState,
                                    currentTrackId = currentTrackId,
                                    isPlaying = isPlaying,
                                    playableSongs = playableSongs,
                                    onSongSelected = onSongSelected,
                                    collectionName = uiState.name,
                                    onOverflow = onOverflow,
                                )
                            }
                            item { Spacer(modifier = Modifier.height(24.dp + miniPlayerOverlap)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtistSongListRow(
    container: AppContainer,
    song: Song,
    kind: CollectionKind,
    offlineOnly: Boolean,
    offlineState: OfflineState,
    currentTrackId: String?,
    isPlaying: Boolean,
    playableSongs: List<Song>,
    onSongSelected: (List<Song>, Int, String) -> Unit,
    collectionName: String,
    onOverflow: (OverflowTarget) -> Unit,
) {
    val coverArtUrl by produceState<String?>(initialValue = null, key1 = song.id, key2 = song.coverArt) {
        value = runCatching { container.repository.resolveSongCoverUrl(song) }.getOrNull()
    }
    val unavailable = offlineOnly && song.id !in offlineState.songIds
    val isCurrent = song.id == currentTrackId
    val muted = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    val titleColor = when {
        unavailable -> muted
        isCurrent -> SoundnavPurpleLight
        else -> Color.Unspecified
    }
    val artistColor = when {
        unavailable -> muted
        isCurrent -> SoundnavPurpleLight.copy(alpha = 0.75f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val playIndex = playableSongs.indexOfFirst { it.id == song.id }
    SoundnavMediaListRow(
        title = song.displayTitle,
        subtitle = when (kind) {
            CollectionKind.Album -> song.artist.orEmpty()
            CollectionKind.Artist ->
                listOfNotNull(song.album, song.artist)
                    .joinToString(" · ")
        },
        titleColor = titleColor,
        subtitleColor = artistColor,
        coverUrl = coverArtUrl,
        coverContentDescription = song.displayTitle,
        density = SoundnavListRowDensity.Compact,
        extraLines = if (unavailable) {
            {
                Text(
                    text = stringResource(R.string.playlist_track_not_downloaded),
                    style = MaterialTheme.typography.labelSmall,
                    color = muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            null
        },
        isCurrent = isCurrent,
        isPlaying = isPlaying,
        showPlayingIndicator = !unavailable,
        showOfflineIndicator = true,
        downloaded = song.id in offlineState.songIds,
        downloadProgress = offlineState.songProgress[song.id],
        enabled = !unavailable && playIndex >= 0,
        onClick = {
            if (!unavailable && playIndex >= 0) {
                onSongSelected(playableSongs, playIndex, collectionName)
            }
        },
        onOverflow = {
            onOverflow(OverflowTarget.SongItem(song))
        },
    )
}

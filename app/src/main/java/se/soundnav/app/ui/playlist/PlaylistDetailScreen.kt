package se.soundnav.app.ui.playlist

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import se.soundnav.app.AppContainer
import se.soundnav.app.R
import se.soundnav.app.data.export.SoundnavExportType
import se.soundnav.app.data.export.buildPlaylistExport
import se.soundnav.app.data.export.encodeSoundnavExport
import se.soundnav.app.data.export.suggestedExportFilename
import se.soundnav.app.data.network.model.Playlist
import se.soundnav.app.data.network.model.Song
import se.soundnav.app.ui.common.rememberMusicExclusions
import se.soundnav.app.ui.common.CollapsingCollectionHeroScaffold
import se.soundnav.app.ui.common.BottomMenuActionIconBox
import se.soundnav.app.ui.common.BottomMenuActionRowHorizontalPadding
import se.soundnav.app.ui.common.BottomMenuActionRowIconSpacing
import se.soundnav.app.ui.common.BottomMenuActionRowVerticalPadding
import se.soundnav.app.ui.common.BottomMenuSheet
import se.soundnav.app.ui.common.BottomMenuSheetContentHorizontalPadding
import se.soundnav.app.ui.common.BottomMenuSheetContentVerticalPadding
import se.soundnav.app.ui.common.HeroGlassIconButton
import se.soundnav.app.ui.common.OverflowTarget
import se.soundnav.app.ui.common.SoundnavListRowDensity
import se.soundnav.app.ui.common.SoundnavMediaListRow
import se.soundnav.app.ui.common.songsCountLabel
import se.soundnav.app.ui.player.LocalMiniPlayerOverlap
import se.soundnav.app.ui.theme.DownloadedGreen
import se.soundnav.app.ui.theme.LocalSoundnavColors
import se.soundnav.app.ui.theme.PitchBlack
import se.soundnav.app.ui.theme.SoundnavPurpleLight
import se.soundnav.app.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(
    container: AppContainer,
    playlistId: String,
    initialName: String,
    onBack: () -> Unit,
    onPlaySongs: (List<Song>, Int, String) -> Unit,
    onSongSelected: (List<Song>, Int, String) -> Unit = onPlaySongs,
    onOverflow: (OverflowTarget) -> Unit,
    onDelete: (Playlist) -> Unit,
    onMessage: (String) -> Unit,
    currentTrackId: String? = null,
    isPlaying: Boolean = false,
    offlineOnly: Boolean = false,
    viewModel: PlaylistDetailViewModel = viewModel(
        factory = PlaylistDetailViewModelFactory(container, playlistId, initialName),
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val exclusions = rememberMusicExclusions(container)
    val visibleRows = remember(uiState.rows, exclusions) {
        uiState.rows.filterNot { it is PlaylistRow.Local && exclusions.hides(it.song) }
    }
    val offlineState by container.offlineLibrary.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var renameDraft by remember(uiState.showRenameDialog, uiState.name) {
        mutableStateOf(uiState.name)
    }
    var menuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.infoMessage) {
        uiState.infoMessage?.let {
            onMessage(it)
            viewModel.consumeInfoMessage()
        }
    }
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            onMessage(it)
            viewModel.consumeErrorMessage()
        }
    }

    val pickCover = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@runCatching
            viewModel.uploadCover(bytes, mime)
        }.onFailure {
            onMessage(it.message ?: "Could not read image")
        }
    }

    var pendingExportJson by remember { mutableStateOf<String?>(null) }
    val exportPlaylist = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        val json = pendingExportJson
        pendingExportJson = null
        if (uri == null || json == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(json.toByteArray(Charsets.UTF_8))
            } ?: error("Could not open output stream")
            onMessage(context.getString(R.string.playlist_export_saved))
        }.onFailure {
            onMessage(context.getString(R.string.playlist_export_failed))
        }
    }

    fun launchExport() {
        val document = buildPlaylistExport(uiState.name, visibleRows, uiState.sourceUrl)
        pendingExportJson = encodeSoundnavExport(document)
        exportPlaylist.launch(suggestedExportFilename(uiState.name, SoundnavExportType.Playlist))
    }

    fun launchCoverPicker() {
        pickCover.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }

    Scaffold(
        containerColor = PitchBlack,
    ) { padding ->
        val miniPlayerOverlap = LocalMiniPlayerOverlap.current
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
                else -> {
                    val playableRows = remember(visibleRows, offlineOnly, offlineState.songIds) {
                        visibleRows.filterIsInstance<PlaylistRow.Local>()
                            .filter { !offlineOnly || it.song.id in offlineState.songIds }
                    }
                    val playableSongs = remember(playableRows) { playableRows.map { it.song } }
                    val playIndexByServerIndex = remember(playableRows) {
                        playableRows.mapIndexed { index, row -> row.serverIndex to index }.toMap()
                    }
                    val missingCount = visibleRows.count { it is PlaylistRow.Missing }
                    CollapsingCollectionHeroScaffold(
                        modifier = Modifier.fillMaxSize(),
                        title = uiState.name.ifBlank { stringResource(R.string.search_explore_type_playlist) },
                        coverImageUrl = uiState.coverArtUrl,
                        subtitle = if (missingCount > 0) {
                            stringResource(
                                R.string.playlist_song_count_with_missing,
                                playableSongs.size,
                                missingCount,
                            )
                        } else {
                            songsCountLabel(playableSongs.size)
                        },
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
                            val topActionTint = if (!uiState.coverArtUrl.isNullOrBlank() || LocalSoundnavColors.current.isDark) {
                                Color.White
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                            Box {
                                HeroGlassIconButton(
                                    onClick = { menuExpanded = true },
                                    contentDescription = stringResource(R.string.playlist_menu),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = null,
                                        tint = topActionTint,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                DropdownMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.playlist_edit_name)) },
                                        onClick = {
                                            menuExpanded = false
                                            viewModel.openRenameDialog()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.playlist_edit_cover)) },
                                        onClick = {
                                            menuExpanded = false
                                            launchCoverPicker()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.playlist_add_song)) },
                                        onClick = {
                                            menuExpanded = false
                                            viewModel.openAddSongs()
                                        },
                                    )
                                    if (missingCount > 0) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.playlist_rematch)) },
                                            enabled = !uiState.isSaving,
                                            onClick = {
                                                menuExpanded = false
                                                viewModel.rematch()
                                            },
                                        )
                                    }
                                    uiState.sourceUrl?.let { source ->
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.playlist_youtube_source)) },
                                            onClick = {
                                                menuExpanded = false
                                                val link = runCatching {
                                                    se.soundnav.app.data.network.youtubePlaylistUrl(source)
                                                }.getOrNull()
                                                if (link != null) runCatching {
                                                    context.startActivity(android.content.Intent(
                                                        android.content.Intent.ACTION_VIEW, Uri.parse(link),
                                                    ))
                                                }
                                            },
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.playlist_export)) },
                                        onClick = {
                                            menuExpanded = false
                                            launchExport()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.library_delete)) },
                                        onClick = {
                                            menuExpanded = false
                                            onDelete(viewModel.asPlaylist())
                                        },
                                    )
                                }
                            }
                        },
                    ) {
                            if (visibleRows.isEmpty()) {
                                item {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(32.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.playlist_empty_title),
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = stringResource(R.string.playlist_empty_hint),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Button(onClick = viewModel::openAddSongs) {
                                            Icon(Icons.Default.Add, contentDescription = null)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(stringResource(R.string.playlist_add_song))
                                        }
                                    }
                                }
                            } else {
                                itemsIndexed(
                                    visibleRows,
                                    key = { index, row ->
                                        when (row) {
                                            is PlaylistRow.Local -> "local-${row.song.id}-$index"
                                            is PlaylistRow.Missing -> "missing-${row.title}-${row.artist}-$index"
                                        }
                                    },
                                ) { index, row ->
                                when (row) {
                                    is PlaylistRow.Local -> {
                                        val song = row.song
                                        val coverArtUrl by produceState<String?>(
                                            initialValue = null,
                                            key1 = song.id,
                                            key2 = song.coverArt,
                                        ) {
                                            value = runCatching {
                                                container.repository.resolveSongCoverUrl(song)
                                            }.getOrNull()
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
                                        val playIndex = playIndexByServerIndex[row.serverIndex] ?: -1
                                        SoundnavMediaListRow(
                                            title = song.displayTitle,
                                            subtitle = song.artist.orEmpty(),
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
                                                    onSongSelected(
                                                        playableSongs,
                                                        playIndex,
                                                        uiState.name,
                                                    )
                                                }
                                            },
                                            onOverflow = {
                                                onOverflow(
                                                    OverflowTarget.SongItem(
                                                        song = song,
                                                        onRemoveFromPlaylist = {
                                                            viewModel.removeRowAt(index)
                                                        },
                                                    ),
                                                )
                                            },
                                        )
                                    }
                                    is PlaylistRow.Missing -> {
                                        var missingMenuExpanded by remember { mutableStateOf(false) }
                                        val muted = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(vertical = 6.dp)) {
                                                Text(
                                                    text = row.title.ifBlank {
                                                        stringResource(R.string.playlist_youtube_unavailable)
                                                    },
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = muted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = row.artist,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = muted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = stringResource(R.string.playlist_track_not_found),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = muted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Box {
                                                IconButton(onClick = { missingMenuExpanded = true }) {
                                                    Icon(
                                                        imageVector = Icons.Default.MoreVert,
                                                        contentDescription = stringResource(
                                                            R.string.item_actions_menu,
                                                        ),
                                                        tint = muted,
                                                    )
                                                }
                                                DropdownMenu(
                                                    expanded = missingMenuExpanded,
                                                    onDismissRequest = { missingMenuExpanded = false },
                                                ) {
                                                    DropdownMenuItem(
                                                        text = {
                                                            Text(
                                                                stringResource(
                                                                    R.string.item_action_remove_from_playlist,
                                                                ),
                                                            )
                                                        },
                                                        onClick = {
                                                            missingMenuExpanded = false
                                                            viewModel.removeRowAt(index)
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            item { Spacer(modifier = Modifier.height(24.dp + miniPlayerOverlap)) }
                        }
                    }
                }
            }

            if (uiState.isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = SoundnavPurpleLight,
                )
            }
        }
    }

    if (uiState.showRenameDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissRenameDialog,
            title = { Text(stringResource(R.string.playlist_rename_title)) },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.playlist_name_label)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.rename(renameDraft) }) {
                    Text(stringResource(R.string.common_save))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissRenameDialog) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    if (uiState.showAddSongs) {
        BottomMenuSheet(
            onDismiss = viewModel::dismissAddSongs,
            bottomBarVisible = true,
            title = stringResource(R.string.playlist_add_song),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = BottomMenuSheetContentHorizontalPadding,
                        vertical = BottomMenuSheetContentVerticalPadding,
                    ),
            ) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = viewModel::updateSearchQuery,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(stringResource(R.string.library_search_songs)) },
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (uiState.isSearching) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        color = SoundnavPurpleLight,
                    )
                } else {
                    val playlistSongIds = remember(uiState.playableSongs) {
                        uiState.playableSongs.map { it.id }.toSet()
                    }
                    uiState.searchResults.filterNot(exclusions::hides).forEach { song ->
                        AddSongSearchRow(
                            song = song,
                            isAdded = song.id in playlistSongIds,
                            onClick = { viewModel.addSong(song) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddSongSearchRow(
    song: Song,
    isAdded: Boolean,
    onClick: () -> Unit,
) {
    val subtitle = listOfNotNull(song.artist, song.album).joinToString(" · ")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isAdded) {
                    Modifier
                } else {
                    Modifier.clickable(onClick = onClick)
                },
            )
            .padding(
                horizontal = BottomMenuActionRowHorizontalPadding,
                vertical = BottomMenuActionRowVerticalPadding,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BottomMenuActionRowIconSpacing),
    ) {
        BottomMenuActionIconBox(
            icon = Icons.Default.Add,
            showSuccess = isAdded,
            successIcon = Icons.Default.CheckCircle,
            successTint = DownloadedGreen,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.displayTitle,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

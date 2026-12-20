package se.soundnav.app.ui.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import se.soundnav.app.R
import se.soundnav.app.data.local.DeviceMusicLibrary
import se.soundnav.app.data.network.model.Song
import se.soundnav.app.ui.common.SoundnavMediaListRow
import se.soundnav.app.ui.player.LocalMiniPlayerOverlap

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DeviceMusicScreen(
    library: DeviceMusicLibrary,
    onBack: () -> Unit,
    onPlaySongs: (List<Song>, Int, String) -> Unit,
    currentTrackId: String?,
    isPlaying: Boolean,
) {
    var folder by remember { mutableStateOf(library.selectedFolder()) }
    var songs by remember { mutableStateOf(emptyList<Song>()) }
    var revision by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(folder != null) }
    var error by remember { mutableStateOf(false) }
    val chooseFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            try {
                library.selectFolder(uri)
                folder = uri
                loading = true
                revision++
            } catch (_: Exception) {
                error = true
            }
        }
    }
    LaunchedEffect(folder, revision) {
        val selected = folder ?: return@LaunchedEffect
        val scanRevision = revision
        loading = true
        error = false
        val scannedSongs = try {
            library.songs(selected)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            currentCoroutineContext().ensureActive()
            null
        }
        if (folder != selected || revision != scanRevision) return@LaunchedEffect
        songs = scannedSongs.orEmpty()
        error = scannedSongs == null
        loading = false
    }

    val title = stringResource(R.string.device_music_title)
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(title) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.settings_back))
                }
            },
            actions = {
                if (folder != null) {
                    IconButton(onClick = { revision++ }, enabled = !loading) {
                        Icon(Icons.Default.Refresh, stringResource(R.string.home_refresh))
                    }
                }
            },
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(onClick = { chooseFolder.launch(folder) }) {
                Text(stringResource(R.string.device_music_choose_folder))
            }
            if (songs.isNotEmpty() && !loading && !error) {
                TextButton(onClick = { onPlaySongs(songs, 0, title) }) {
                    Text(stringResource(R.string.device_music_play_all))
                }
            }
            if (folder != null) {
                TextButton(onClick = {
                    library.clearFolder()
                    folder = null
                    songs = emptyList()
                    error = false
                    loading = false
                }) {
                    Text(stringResource(R.string.device_music_unlink_folder))
                }
            }
        }
        val playerOverlap = LocalMiniPlayerOverlap.current
        if (loading || error || songs.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, bottom = playerOverlap),
                contentAlignment = Alignment.Center,
            ) {
                if (loading) {
                    CircularProgressIndicator()
                } else {
                    val message = when {
                        error -> R.string.device_music_folder_error
                        folder == null -> R.string.device_music_no_folder
                        else -> R.string.device_music_no_audio
                    }
                    Text(stringResource(message))
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = playerOverlap + 16.dp),
            ) {
                itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                    SoundnavMediaListRow(
                        title = song.displayTitle,
                        isCurrent = currentTrackId == song.id,
                        isPlaying = isPlaying,
                        onClick = { onPlaySongs(songs, index, title) },
                    )
                }
            }
        }
    }
}

package se.soundnav.app.ui.create

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import se.soundnav.app.R
import se.soundnav.app.data.local.MusicExclusions
import se.soundnav.app.data.network.NavidromeRepository
import se.soundnav.app.data.network.model.Artist
import se.soundnav.app.data.network.model.Song

@Composable
fun RadioBuilderDialog(
    repository: NavidromeRepository,
    exclusions: MusicExclusions,
    onDismiss: () -> Unit,
    onStart: (List<Song>) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var artists by remember { mutableStateOf(emptyList<Artist>()) }
    var selected by remember { mutableStateOf(emptySet<String>()) }
    var query by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var building by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<Int?>(null) }
    var revision by remember { mutableIntStateOf(0) }
    val matchingArtists = remember(artists, query) {
        artists.filter { it.name.contains(query.trim(), ignoreCase = true) }
    }

    LaunchedEffect(repository, revision, exclusions) {
        loading = true
        error = null
        try {
            artists = repository.getArtists().filterNot(exclusions::hides)
                .distinctBy(Artist::id).sortedBy { it.name.lowercase() }
            selected = selected.intersect(artists.mapTo(hashSetOf(), Artist::id))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            error = R.string.settings_server_failed
        } finally {
            loading = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.radio_builder_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (loading || building) {
                    CircularProgressIndicator()
                } else {
                    error?.let { Text(stringResource(it)) }
                    if (artists.isNotEmpty()) {
                        Text(stringResource(R.string.radio_builder_hint))
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            label = { Text(stringResource(R.string.nav_search)) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                            items(matchingArtists, key = Artist::id) { artist ->
                                val checked = artist.id in selected
                                ListItem(
                                    headlineContent = { Text(artist.name) },
                                    trailingContent = { Checkbox(checked, onCheckedChange = null) },
                                    modifier = Modifier.toggleable(
                                        value = checked,
                                        enabled = checked || selected.size < 5,
                                        role = Role.Checkbox,
                                        onValueChange = { select ->
                                            selected = if (select) selected + artist.id else selected - artist.id
                                        },
                                    ),
                                )
                            }
                        }
                    } else if (error == null) {
                        Text(stringResource(R.string.radio_builder_empty))
                    }
                }
            }
        },
        confirmButton = {
            if (artists.isEmpty() && error != null) {
                TextButton(onClick = { revision++ }, enabled = !loading) { Text(stringResource(R.string.common_retry)) }
            } else {
                TextButton(
                    enabled = selected.isNotEmpty() && !building,
                    onClick = {
                        building = true
                        error = null
                        val seeds = artists.filter { it.id in selected }
                        scope.launch {
                            try {
                                val songs = buildRadioMix(repository, seeds, exclusions)
                                if (songs.isEmpty()) error = R.string.radio_builder_empty else onStart(songs)
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                error = R.string.settings_server_failed
                            } finally {
                                building = false
                            }
                        }
                    },
                ) { Text(stringResource(R.string.radio_builder_play)) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        },
    )
}

private suspend fun buildRadioMix(
    repository: NavidromeRepository,
    artists: List<Artist>,
    exclusions: MusicExclusions,
): List<Song> =
    coroutineScope {
        val lists = artists.map { artist ->
            async {
                val similar = try {
                    repository.getInstantMix(artist.id, artist.name, count = 10)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    emptyList()
                }
                similar.filterNot(exclusions::hides).ifEmpty {
                    repository.getArtistSongs(artist.id).filterNot(exclusions::hides).shuffled().take(10)
                }
            }
        }.awaitAll()
        (0 until 10).flatMap { index -> lists.mapNotNull { it.getOrNull(index) } }.distinctBy(Song::id)
    }

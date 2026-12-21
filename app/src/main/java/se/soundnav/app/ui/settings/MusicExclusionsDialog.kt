package se.soundnav.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import se.soundnav.app.AppContainer
import se.soundnav.app.R
import se.soundnav.app.data.local.MusicExclusion
import se.soundnav.app.data.local.MusicExclusionKind

@Composable
internal fun MusicExclusionsDialog(container: AppContainer, onDismiss: () -> Unit) {
    val store = container.musicExclusionStore
    val revision by store.revision.collectAsStateWithLifecycle()
    val rules = remember(revision) { store.current().rules }
    var kind by remember { mutableStateOf(MusicExclusionKind.Genre) }
    var query by remember { mutableStateOf("") }
    var retry by remember { mutableStateOf(0) }
    var genres by remember { mutableStateOf<List<MusicExclusion>?>(null) }
    val needle = query.trim()
    var results by remember(kind, needle) { mutableStateOf<List<MusicExclusion>>(emptyList()) }
    var failed by remember(kind, needle) { mutableStateOf(false) }
    var loading by remember(kind, needle) { mutableStateOf(false) }

    LaunchedEffect(kind, needle, retry) {
        failed = false
        if (kind != MusicExclusionKind.Genre && needle.isBlank()) return@LaunchedEffect
        loading = true
        try {
            results = if (kind == MusicExclusionKind.Genre) {
                val choices = genres ?: container.repository.getGenres().map {
                    MusicExclusion(kind, it.value.trim().lowercase(), it.value)
                }.also { genres = it }
                choices.filter { it.title.contains(needle, ignoreCase = true) }
            } else {
                delay(300)
                val response = container.repository.searchMusicEntities(needle)
                when (kind) {
                    MusicExclusionKind.Album -> response.album.map {
                        MusicExclusion(kind, it.id, it.displayTitle, it.artist)
                    }
                    MusicExclusionKind.Song -> response.song.map {
                        MusicExclusion(kind, it.id, it.displayTitle, listOfNotNull(it.artist, it.album).joinToString(" · "))
                    }
                    MusicExclusionKind.Artist -> response.artist.map { MusicExclusion(kind, it.id, it.name) }
                    MusicExclusionKind.Genre -> emptyList()
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            failed = true
        } finally {
            loading = false
        }
    }

    val selected = rules.filter { it.kind == kind }
    val choices = (selected.filter { needle.isBlank() || it.title.contains(needle, ignoreCase = true) } + results)
        .filter { it.id.isNotBlank() }
        .distinctBy { it.id }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_music_exclusions)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MusicExclusionKind.entries.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { option ->
                            FilterChip(
                                selected = kind == option,
                                onClick = {
                                    if (kind != option) {
                                        kind = option
                                        query = ""
                                    }
                                },
                                label = { Text(stringResource(when (option) {
                                    MusicExclusionKind.Genre -> R.string.library_filter_genre
                                    MusicExclusionKind.Album -> R.string.library_filter_albums
                                    MusicExclusionKind.Song -> R.string.library_filter_songs
                                    MusicExclusionKind.Artist -> R.string.library_filter_artists
                                })) },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(R.string.common_search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(Modifier.heightIn(max = 300.dp)) {
                    items(choices, key = { it.id }) { rule ->
                        val checked = selected.any { it.id == rule.id }
                        Row(
                            Modifier.fillMaxWidth()
                                .toggleable(checked, role = Role.Checkbox, onValueChange = { store.set(rule, it) })
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked, onCheckedChange = null)
                            Column(Modifier.padding(start = 12.dp)) {
                                Text(rule.title)
                                rule.artist?.takeIf { it.isNotBlank() }?.let {
                                    Text(it, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    if (loading) item { CircularProgressIndicator(Modifier.padding(8.dp)) }
                    if (failed) item {
                        TextButton(onClick = { retry++ }) { Text(stringResource(R.string.common_retry)) }
                    }
                    if (!loading && !failed && choices.isEmpty() && needle.isNotBlank()) item {
                        Text(stringResource(R.string.search_no_results), Modifier.padding(vertical = 12.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_close)) } },
    )
}

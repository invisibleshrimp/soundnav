package se.soundnav.app.ui.create

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import se.soundnav.app.R
import se.soundnav.app.data.export.ImportResult
import se.soundnav.app.data.export.SoundnavExportDocument

@Composable
internal fun ExternalPlaylistImportDialog(
    savedApiKey: String?,
    onSelectFile: () -> Unit,
    onSaveApiKey: (String) -> Unit,
    onImportYouTube: suspend (String, String, String) -> ImportResult,
    onImported: (ImportResult) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var link by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var apiKey by remember { mutableStateOf(savedApiKey.orEmpty()) }
    var importing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    val defaultName = stringResource(R.string.playlist_youtube_default_name)
    AlertDialog(
        onDismissRequest = { if (!importing) onDismiss() },
        title = { Text(stringResource(R.string.create_option_import_playlist)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(onClick = onSelectFile, enabled = !importing) {
                    Text(stringResource(R.string.playlist_import_json))
                }
                OutlinedTextField(
                    value = link,
                    onValueChange = { link = it },
                    label = { Text(stringResource(R.string.playlist_youtube_url)) },
                    singleLine = true,
                    enabled = !importing,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.library_sort_name)) },
                    placeholder = { Text(defaultName) },
                    singleLine = true,
                    enabled = !importing,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text(stringResource(R.string.playlist_youtube_api_key)) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    enabled = !importing,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (importing) CircularProgressIndicator()
                if (error) Text(stringResource(R.string.playlist_youtube_import_error))
            }
        },
        confirmButton = {
            val saveKeyOnly = link.isBlank()
            TextButton(
                enabled = !importing && if (saveKeyOnly) apiKey.trim() != savedApiKey.orEmpty() else apiKey.isNotBlank(),
                onClick = {
                    if (saveKeyOnly) {
                        onSaveApiKey(apiKey)
                        return@TextButton
                    }
                    importing = true
                    error = false
                    scope.launch {
                        try {
                            onImported(onImportYouTube(name.trim().ifBlank { defaultName }, link, apiKey.trim()))
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            error = true
                        } finally {
                            importing = false
                        }
                    }
                },
            ) {
                Text(stringResource(if (saveKeyOnly) R.string.common_save else R.string.settings_section_import))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !importing) { Text(stringResource(R.string.common_cancel)) }
        },
    )
}

@Composable
internal fun ChooseImportedPlaylistDialog(
    playlists: List<SoundnavExportDocument>,
    onPick: (SoundnavExportDocument) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.create_option_import_playlist)) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                items(playlists) { playlist ->
                    TextButton(onClick = { onPick(playlist) }, modifier = Modifier.fillMaxWidth()) {
                        Text(playlist.name)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        },
    )
}

package se.soundnav.app.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import se.soundnav.app.BuildConfig
import se.soundnav.app.R
import se.soundnav.app.data.backup.BackupService
import se.soundnav.app.ui.common.LocalSoundnavToastHostState

/** Settings → Data → Backup: export and restore local data as a JSON file. */
@Composable
fun BackupSettingsSection(backupService: BackupService) {
    val context = LocalContext.current
    val toastHostState = LocalSoundnavToastHostState.current
    val scope = rememberCoroutineScope()
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    val json = backupService.export(appVersion = BuildConfig.VERSION_NAME)
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Could not open output stream")
                }.isSuccess
            }
            if (saved) {
                toastHostState.showSuccess(context.getString(R.string.settings_backup_exported))
            } else {
                toastHostState.showWarning(context.getString(R.string.settings_backup_export_failed))
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) pendingRestoreUri = uri
    }

    SettingsHubSection(title = stringResource(R.string.settings_section_backup)) {
        SettingsGroupContent {
            Text(
                text = stringResource(R.string.settings_backup_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))
            SettingsOutlineButton(
                onClick = { exportLauncher.launch("soundnav-backup-${LocalDate.now()}.json") },
            ) {
                Text(stringResource(R.string.settings_backup_export))
            }
            Spacer(modifier = Modifier.height(8.dp))
            SettingsOutlineButton(
                onClick = { restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
            ) {
                Text(stringResource(R.string.settings_backup_import))
            }
        }
    }

    pendingRestoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            title = { Text(stringResource(R.string.settings_backup_restore_confirm_title)) },
            text = { Text(stringResource(R.string.settings_backup_restore_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRestoreUri = null
                        scope.launch { restoreFrom(context, uri, backupService) { toastHostState.showWarning(it) } }
                    },
                ) {
                    Text(stringResource(R.string.settings_backup_restore_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreUri = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

private suspend fun restoreFrom(
    context: Context,
    uri: Uri,
    backupService: BackupService,
    showWarning: suspend (String) -> Unit,
) {
    val error = withContext(Dispatchers.IO) {
        runCatching {
            val json = context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.readBytes().toString(Charsets.UTF_8)
            } ?: error("Could not open input stream")
            backupService.restore(json)
        }.exceptionOrNull()
    }
    when (error) {
        null -> {
            // Stores keep state in memory, so restart cleanly to load the restored data.
            delay(150)
            restartApp(context)
        }
        is BackupService.InvalidBackupException ->
            showWarning(context.getString(R.string.settings_backup_invalid))
        else -> showWarning(context.getString(R.string.settings_backup_restore_failed))
    }
}

private fun restartApp(context: Context) {
    val intent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    context.startActivity(intent)
    Runtime.getRuntime().exit(0)
}

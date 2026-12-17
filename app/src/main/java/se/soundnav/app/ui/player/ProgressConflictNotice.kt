package se.soundnav.app.ui.player

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import java.util.Locale
import se.soundnav.app.R
import se.soundnav.app.data.local.AudiobookProgressSnapshot

@Composable
fun ProgressConflictNotice(conflict: AudiobookProgressSnapshot, expanded: Boolean,
    onReview: () -> Unit, onDismiss: () -> Unit, onChoose: (Boolean) -> Unit) {
    Snackbar(action = { TextButton(onClick = onReview) { Text(stringResource(R.string.progress_conflict_review)) } }) {
        Text(stringResource(R.string.progress_conflict_title))
    }
    if (expanded) AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.progress_conflict_title)) },
        text = { Text(stringResource(R.string.progress_conflict_message,
            conflict.bookTitle.ifBlank { stringResource(R.string.home_continue_listening) },
            clock(conflict.currentTimeSeconds), clock(conflict.conflict?.currentTimeSeconds ?: 0.0))) },
        confirmButton = { TextButton(onClick = { onChoose(true) }) { Text(stringResource(R.string.progress_conflict_local)) } },
        dismissButton = { TextButton(onClick = { onChoose(false) }) { Text(stringResource(R.string.progress_conflict_server)) } },
    )
}
private fun clock(seconds: Double): String {
    val value = seconds.toLong().coerceAtLeast(0)
    return String.format(Locale.getDefault(), "%d:%02d:%02d", value / 3600, value / 60 % 60, value % 60)
}

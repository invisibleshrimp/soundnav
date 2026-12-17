package se.soundnav.app.ui.player

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import se.soundnav.app.R

@Composable
fun SeekUndoBanner(onUndo: () -> Unit, onDismiss: () -> Unit) {
    Snackbar(
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        action = { TextButton(onClick = onUndo) { Text(stringResource(R.string.player_seek_undo)) } },
        dismissAction = { IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.common_close))
        } },
    ) { Text(stringResource(R.string.player_seek_changed)) }
}

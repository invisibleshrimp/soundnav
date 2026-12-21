package se.soundnav.app.ui.player

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import java.util.Locale
import se.soundnav.app.R
import se.soundnav.app.data.sync.HandoffOffer

/** "Continue from Pixel 8: Song – Artist · 2:14" with a Continue here action. */
@Composable
fun HandoffBanner(offer: HandoffOffer, onContinue: () -> Unit, onDismiss: () -> Unit) {
    Snackbar(
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        action = { TextButton(onClick = onContinue) { Text(stringResource(R.string.handoff_continue_here)) } },
        dismissAction = { IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.common_close))
        } },
    ) {
        Column {
            Text(
                text = offer.deviceName?.let { stringResource(R.string.handoff_title_device, it) }
                    ?: stringResource(R.string.handoff_title),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = listOfNotNull(offer.title.ifBlank { null }, offer.subtitle?.ifBlank { null })
                    .joinToString(" – ") + " · " + clock(offer.positionMs),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun clock(positionMs: Long): String {
    val seconds = (positionMs / 1000).coerceAtLeast(0)
    val hours = seconds / 3600
    return if (hours > 0) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", hours, seconds / 60 % 60, seconds % 60)
    } else {
        String.format(Locale.getDefault(), "%d:%02d", seconds / 60, seconds % 60)
    }
}

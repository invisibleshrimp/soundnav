package se.soundnav.app.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import se.soundnav.app.R
import se.soundnav.app.ui.theme.SoundnavPurpleLight

@Composable
internal fun SleepTimerDialog(
    selectedMinutes: Int?,
    chapterActive: Boolean,
    onSelectChapter: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onSelect: (Int?) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_sleep_timer)) },
        text = {
            Column {
                SleepTimerOption(
                    label = stringResource(R.string.settings_sleep_timer_off),
                    selected = selectedMinutes == null && !chapterActive,
                    onClick = { onSelect(null) },
                )
                if (onSelectChapter != null || chapterActive) {
                    SleepTimerOption(
                        label = stringResource(R.string.settings_sleep_timer_chapter_end),
                        selected = chapterActive,
                        onClick = onSelectChapter ?: {},
                    )
                }
                listOf(15, 30, 45, 60).forEach { minutes ->
                    SleepTimerOption(
                        label = stringResource(R.string.settings_sleep_timer_duration, minutes),
                        selected = selectedMinutes == minutes,
                        onClick = { onSelect(minutes) },
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel))
            }
        },
    )
}

@Composable
private fun SleepTimerOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(
                selectedColor = SoundnavPurpleLight,
                unselectedColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
            ),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

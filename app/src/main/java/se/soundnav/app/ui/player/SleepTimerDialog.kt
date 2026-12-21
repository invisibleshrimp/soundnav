package se.soundnav.app.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import se.soundnav.app.R
import se.soundnav.app.ui.theme.SoundnavPurple
import se.soundnav.app.ui.theme.SoundnavPurpleLight

internal const val SLEEP_TIMER_EXTEND_MINUTES = 5
private val PresetMinutes = listOf(15, 30, 45, 60)
private const val CUSTOM_STEP_MINUTES = 5
private const val CUSTOM_MAX_MINUTES = 180

@Composable
internal fun SleepTimerDialog(
    selectedMinutes: Int?,
    chapterActive: Boolean,
    onSelectChapter: (() -> Unit)? = null,
    remainingMillis: Long? = null,
    onExtend: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onSelect: (Int?) -> Unit,
) {
    val customActive = selectedMinutes != null && selectedMinutes !in PresetMinutes
    var customOpen by remember { mutableStateOf(customActive) }
    var customMinutes by remember {
        mutableIntStateOf((selectedMinutes ?: 20).coerceIn(CUSTOM_STEP_MINUTES, CUSTOM_MAX_MINUTES))
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_sleep_timer)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (remainingMillis != null && selectedMinutes != null) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = formatPlaybackTime(remainingMillis),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = SoundnavPurpleLight,
                            modifier = Modifier.weight(1f),
                        )
                        if (onExtend != null) {
                            TextButton(onClick = onExtend) {
                                Text(
                                    "+" + stringResource(
                                        R.string.settings_sleep_timer_duration,
                                        SLEEP_TIMER_EXTEND_MINUTES,
                                    ),
                                )
                            }
                        }
                    }
                }
                SleepTimerOption(
                    label = stringResource(R.string.settings_sleep_timer_off),
                    selected = selectedMinutes == null && !chapterActive && !customOpen,
                    onClick = { onSelect(null) },
                )
                if (onSelectChapter != null || chapterActive) {
                    SleepTimerOption(
                        label = stringResource(R.string.settings_sleep_timer_chapter_end),
                        selected = chapterActive && !customOpen,
                        onClick = onSelectChapter ?: {},
                    )
                }
                PresetMinutes.forEach { minutes ->
                    SleepTimerOption(
                        label = stringResource(R.string.settings_sleep_timer_duration, minutes),
                        selected = selectedMinutes == minutes && !customOpen,
                        onClick = { onSelect(minutes) },
                    )
                }
                val customLabel = stringResource(R.string.sleep_timer_custom)
                SleepTimerOption(
                    label = customLabel,
                    selected = customOpen,
                    onClick = { customOpen = true },
                )
                if (customOpen) {
                    val minutesLabel = stringResource(R.string.settings_sleep_timer_duration, customMinutes)
                    Text(
                        text = minutesLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 16.dp),
                    )
                    Slider(
                        value = customMinutes.toFloat(),
                        onValueChange = {
                            customMinutes = (it / CUSTOM_STEP_MINUTES).roundToInt() * CUSTOM_STEP_MINUTES
                        },
                        valueRange = CUSTOM_STEP_MINUTES.toFloat()..CUSTOM_MAX_MINUTES.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = SoundnavPurple,
                            activeTrackColor = SoundnavPurple,
                        ),
                        modifier = Modifier.semantics {
                            contentDescription = customLabel
                            stateDescription = minutesLabel
                        },
                    )
                }
            }
        },
        confirmButton = {
            if (customOpen) {
                TextButton(onClick = { onSelect(customMinutes) }) {
                    Text(stringResource(R.string.common_save))
                }
            }
        },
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
            .padding(vertical = 4.dp),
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

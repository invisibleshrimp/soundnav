package se.soundnav.app.ui.settings

import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import java.util.Date
import java.util.TimeZone
import se.soundnav.app.R
import se.soundnav.app.data.local.AppPreferenceStore

@Composable
internal fun AppearanceScheduleSettings(preferences: AppPreferenceStore, activeProfileName: String?) {
    val schedule by preferences.appearanceProfileSchedule.collectAsState()
    val revision by preferences.appearanceProfileRevision.collectAsState()
    val names = remember(preferences, revision) { preferences.appearanceProfileNames() }
    val validTimes = schedule.startMinutes != schedule.endMinutes

    SettingsHubSection(title = stringResource(R.string.appearance_schedule)) {
        if (names.isEmpty()) {
            SettingsGroupContent {
                Text(
                    text = stringResource(R.string.appearance_schedule_empty),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        } else {
            SettingsToggleRow(
                title = stringResource(R.string.appearance_schedule_enabled),
                subtitle = if (activeProfileName != null) {
                    stringResource(R.string.appearance_schedule_active, activeProfileName)
                } else {
                    stringResource(R.string.appearance_schedule_hint)
                },
                checked = schedule.enabled,
                enabled = schedule.enabled || (schedule.profileName != null && validTimes),
                onCheckedChange = {
                    preferences.setAppearanceProfileSchedule(preferences.appearanceProfileSchedule.value.copy(enabled = it))
                },
                showDivider = true,
            )
            SettingsFieldBlock(
                title = stringResource(R.string.appearance_profiles),
                showDivider = true,
            ) {
                SettingsDropdown(
                    selectedLabel = schedule.profileName ?: stringResource(R.string.appearance_profile_select),
                    options = names.map { it to it },
                    onOptionSelected = {
                        preferences.setAppearanceProfileSchedule(preferences.appearanceProfileSchedule.value.copy(profileName = it))
                    },
                )
            }
            ScheduleTimeRow(
                title = stringResource(R.string.settings_auto_sleep_timer_start),
                minutes = schedule.startMinutes,
                showDivider = true,
                onSelected = {
                    preferences.setAppearanceProfileSchedule(preferences.appearanceProfileSchedule.value.copy(startMinutes = it))
                },
            )
            ScheduleTimeRow(
                title = stringResource(R.string.settings_auto_sleep_timer_end),
                minutes = schedule.endMinutes,
                showDivider = !validTimes,
                onSelected = {
                    preferences.setAppearanceProfileSchedule(preferences.appearanceProfileSchedule.value.copy(endMinutes = it))
                },
            )
            if (!validTimes) {
                SettingsGroupContent {
                    Text(
                        text = stringResource(R.string.appearance_schedule_equal_times),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun ScheduleTimeRow(
    title: String,
    minutes: Int,
    showDivider: Boolean,
    onSelected: (Int) -> Unit,
) {
    val context = LocalContext.current
    val timeLabel = DateFormat.getTimeFormat(context).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }.format(Date(minutes * 60_000L))
    SettingsClickRow(
        title = title,
        trailingText = timeLabel,
        showDivider = showDivider,
        onClick = {
            TimePickerDialog(
                context,
                { _, hour, minute -> onSelected(hour * 60 + minute) },
                minutes / 60,
                minutes % 60,
                DateFormat.is24HourFormat(context),
            ).apply {
                setTitle(title)
                show()
            }
        },
    )
}

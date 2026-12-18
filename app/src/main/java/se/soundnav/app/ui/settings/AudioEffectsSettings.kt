package se.soundnav.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import se.soundnav.app.R
import se.soundnav.app.data.local.EqualizerBandFrequencies
import se.soundnav.app.data.local.EqualizerMaxBandDb
import se.soundnav.app.data.local.EqualizerPreset
import se.soundnav.app.data.local.MusicPreferenceStore
import se.soundnav.app.data.local.ReplayGainMode
import kotlin.math.roundToInt

/**
 * Settings → Music → Sound: ReplayGain levelling and the five-band equalizer.
 * [onChanged] asks the playback service to re-apply the effects immediately.
 */
@Composable
internal fun AudioEffectsSettings(
    preferences: MusicPreferenceStore,
    onChanged: () -> Unit,
) {
    var replayGainMode by remember { mutableStateOf(preferences.getReplayGainMode()) }
    var preampDb by remember { mutableStateOf(preferences.getReplayGainPreampDb()) }
    var equalizerEnabled by remember { mutableStateOf(preferences.isEqualizerEnabled()) }
    var preset by remember { mutableStateOf(preferences.getEqualizerPreset()) }
    var customBands by remember { mutableStateOf(preferences.getCustomEqualizerBands().toList()) }

    SettingsHubSection(title = stringResource(R.string.settings_section_sound)) {
        SettingsFieldBlock(
            title = stringResource(R.string.settings_replay_gain),
            subtitle = stringResource(R.string.settings_replay_gain_hint),
            showDivider = true,
        ) {
            val options = listOf(
                ReplayGainMode.OFF to stringResource(R.string.replay_gain_off),
                ReplayGainMode.TRACK to stringResource(R.string.replay_gain_track),
                ReplayGainMode.ALBUM to stringResource(R.string.replay_gain_album),
                ReplayGainMode.AUTO to stringResource(R.string.replay_gain_auto),
            )
            SettingsDropdown(
                selectedLabel = options.first { it.first == replayGainMode }.second,
                options = options.map { (mode, label) -> mode.storageValue to label },
                onOptionSelected = { value ->
                    replayGainMode = ReplayGainMode.fromStorage(value)
                    preferences.setReplayGainMode(replayGainMode)
                    onChanged()
                },
            )
        }
        if (replayGainMode != ReplayGainMode.OFF) {
            SettingsFieldBlock(
                title = stringResource(R.string.settings_replay_gain_preamp),
                subtitle = stringResource(R.string.settings_replay_gain_preamp_hint),
                showDivider = true,
            ) {
                val values = (-6..6 step 3).toList()
                SettingsDropdown(
                    selectedLabel = dbLabel(preampDb),
                    options = values.map { it.toString() to dbLabel(it) },
                    onOptionSelected = { value ->
                        preampDb = value.toInt()
                        preferences.setReplayGainPreampDb(preampDb)
                        onChanged()
                    },
                )
            }
        }
        SettingsToggleRow(
            title = stringResource(R.string.settings_equalizer),
            subtitle = stringResource(R.string.settings_equalizer_hint),
            checked = equalizerEnabled,
            onCheckedChange = { enabled ->
                equalizerEnabled = enabled
                preferences.setEqualizerEnabled(enabled)
                onChanged()
            },
            showDivider = equalizerEnabled,
        )
        if (equalizerEnabled) {
            SettingsFieldBlock(
                title = stringResource(R.string.settings_equalizer_preset),
                showDivider = preset == EqualizerPreset.CUSTOM,
            ) {
                val options = EqualizerPreset.entries.map { it.storageValue to presetLabel(it) }
                SettingsDropdown(
                    selectedLabel = presetLabel(preset),
                    options = options,
                    onOptionSelected = { value ->
                        preset = EqualizerPreset.fromStorage(value)
                        preferences.setEqualizerPreset(preset)
                        onChanged()
                    },
                )
            }
            if (preset == EqualizerPreset.CUSTOM) {
                SettingsGroupContent {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        EqualizerBandFrequencies.forEachIndexed { index, hz ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = frequencyLabel(hz),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(56.dp),
                                )
                                Slider(
                                    value = customBands[index].toFloat(),
                                    onValueChange = { value ->
                                        customBands = customBands.toMutableList().also {
                                            it[index] = value.roundToInt()
                                        }
                                    },
                                    onValueChangeFinished = {
                                        preferences.setCustomEqualizerBands(customBands.toIntArray())
                                        onChanged()
                                    },
                                    valueRange = -EqualizerMaxBandDb.toFloat()..EqualizerMaxBandDb.toFloat(),
                                    steps = EqualizerMaxBandDb * 2 - 1,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = dbLabel(customBands[index]),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.width(52.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun dbLabel(db: Int): String = if (db > 0) "+$db dB" else "$db dB"

private fun frequencyLabel(hz: Int): String =
    if (hz >= 1_000) "${(hz / 100) / 10.0} kHz".replace(".0 kHz", " kHz") else "$hz Hz"

@Composable
private fun presetLabel(preset: EqualizerPreset): String = stringResource(
    when (preset) {
        EqualizerPreset.FLAT -> R.string.eq_preset_flat
        EqualizerPreset.BASS_BOOST -> R.string.eq_preset_bass
        EqualizerPreset.TREBLE_BOOST -> R.string.eq_preset_treble
        EqualizerPreset.VOCAL -> R.string.eq_preset_vocal
        EqualizerPreset.ROCK -> R.string.eq_preset_rock
        EqualizerPreset.POP -> R.string.eq_preset_pop
        EqualizerPreset.JAZZ -> R.string.eq_preset_jazz
        EqualizerPreset.CLASSICAL -> R.string.eq_preset_classical
        EqualizerPreset.ELECTRONIC -> R.string.eq_preset_electronic
        EqualizerPreset.CUSTOM -> R.string.eq_preset_custom
    },
)

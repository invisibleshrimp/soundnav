package se.soundnav.app.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import kotlin.math.abs
import kotlin.math.roundToInt
import se.soundnav.app.R
import se.soundnav.app.ui.common.FilterSelectionPill
import se.soundnav.app.ui.theme.SoundnavPurple

internal const val MIN_PLAYBACK_SPEED = 0.5f
internal const val MAX_PLAYBACK_SPEED = 3f
private const val SPEED_STEP = 0.05f
private val SpeedPresets = listOf(0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)

/** Snaps to 0.05 steps, computed in whole steps so 1.0 stays exactly 1.0. */
internal fun snapPlaybackSpeed(speed: Float): Float =
    ((speed / SPEED_STEP).roundToInt() * 5 / 100f).coerceIn(MIN_PLAYBACK_SPEED, MAX_PLAYBACK_SPEED)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun PlaybackSpeedSheet(
    speed: Float,
    onSpeedChange: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by remember { mutableFloatStateOf(speed) }
    val title = stringResource(R.string.player_speed)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = formatPlaybackSpeed(selected),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Slider(
                value = selected,
                onValueChange = { selected = snapPlaybackSpeed(it) },
                onValueChangeFinished = { onSpeedChange(selected) },
                valueRange = MIN_PLAYBACK_SPEED..MAX_PLAYBACK_SPEED,
                colors = SliderDefaults.colors(thumbColor = SoundnavPurple, activeTrackColor = SoundnavPurple),
                modifier = Modifier.semantics {
                    contentDescription = title
                    stateDescription = formatPlaybackSpeed(selected)
                },
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SpeedPresets.forEach { preset ->
                    FilterSelectionPill(
                        label = formatPlaybackSpeed(preset),
                        selected = abs(preset - selected) < 0.01f,
                        onClick = {
                            selected = preset
                            onSpeedChange(preset)
                        },
                    )
                }
            }
        }
    }
}

internal fun formatPlaybackSpeed(speed: Float): String {
    val hundredths = (speed * 100).roundToInt()
    val numeric = if (hundredths % 100 == 0) {
        (hundredths / 100).toString()
    } else {
        "%.2f".format(hundredths / 100f).trimEnd('0')
    }
    return "${numeric}x"
}

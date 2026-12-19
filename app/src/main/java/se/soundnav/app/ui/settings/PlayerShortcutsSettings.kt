package se.soundnav.app.ui.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import se.soundnav.app.R
import se.soundnav.app.data.local.AppearanceOptions
import se.soundnav.app.data.local.PlayerShortcut
import se.soundnav.app.data.local.PlayerTimeDisplay
import se.soundnav.app.ui.player.icon

@Composable
internal fun PlayerShortcutsSettings(
    appearance: AppearanceOptions,
    onChange: (AppearanceOptions) -> Unit,
) {
    var isAudiobook by rememberSaveable { mutableStateOf(false) }
    val visible = appearance.playerShortcuts(isAudiobook)
    val available = PlayerShortcut.defaults(isAudiobook)
    fun save(shortcuts: List<PlayerShortcut>) {
        onChange(appearance.withPlayerShortcuts(isAudiobook, shortcuts))
    }
    fun move(index: Int, by: Int) {
        save(visible.toMutableList().apply { add(index + by, removeAt(index)) })
    }

    SettingsGroupContent(showDivider = true) {
        TabRow(selectedTabIndex = if (isAudiobook) 1 else 0) {
            Tab(selected = !isAudiobook, onClick = { isAudiobook = false },
                text = { Text(stringResource(R.string.settings_title_music)) })
            Tab(selected = isAudiobook, onClick = { isAudiobook = true },
                text = { Text(stringResource(R.string.settings_title_audiobooks)) })
        }
        SettingsFieldBlock(title = stringResource(R.string.settings_player_time_display), showDivider = true) {
            SettingsDropdown(
                selectedLabel = stringResource(appearance.playerTimeDisplay(isAudiobook).labelRes),
                options = PlayerTimeDisplay.options(isAudiobook).map { it.name to stringResource(it.labelRes) },
                onOptionSelected = {
                    onChange(appearance.withPlayerTimeDisplay(isAudiobook, PlayerTimeDisplay.valueOf(it)))
                },
            )
        }
        Text(stringResource(R.string.appearance_player_shortcuts))
        Text(stringResource(R.string.appearance_player_shortcuts_hint))
        (visible + (available - visible.toSet())).forEachIndexed { index, shortcut ->
            val shown = index < visible.size
            val label = stringResource(shortcut.labelRes)
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = shown,
                    onCheckedChange = { save(if (it) visible + shortcut else visible - shortcut) },
                    modifier = Modifier.semantics { contentDescription = label },
                )
                Icon(shortcut.icon, contentDescription = null)
                Text(text = label, modifier = Modifier.weight(1f))
                if (shown) {
                    IconButton(enabled = index > 0, onClick = { move(index, -1) }) {
                        Icon(Icons.Default.ArrowUpward, contentDescription =
                            stringResource(R.string.appearance_shortcut_move_up, label))
                    }
                    IconButton(enabled = index < visible.lastIndex, onClick = { move(index, 1) }) {
                        Icon(Icons.Default.ArrowDownward, contentDescription =
                            stringResource(R.string.appearance_shortcut_move_down, label))
                    }
                }
            }
        }
    }
}

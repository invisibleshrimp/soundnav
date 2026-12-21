package se.soundnav.app.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import se.soundnav.app.R
import se.soundnav.app.data.local.AppearanceOptions
import se.soundnav.app.data.local.PlayerShortcut
import se.soundnav.app.data.local.PlayerTimeDisplay
import se.soundnav.app.ui.player.icon
import se.soundnav.app.ui.theme.LocalSoundnavColors
import se.soundnav.app.ui.theme.SoundnavRadii
import se.soundnav.app.ui.theme.SoundnavSpacing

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
        PlayerTypeSelector(isAudiobook = isAudiobook, onSelect = { isAudiobook = it })
        Spacer(modifier = Modifier.height(SoundnavSpacing.Sm))
        SettingsFieldBlock(title = stringResource(R.string.settings_player_time_display), showDivider = true) {
            SettingsDropdown(
                selectedLabel = stringResource(appearance.playerTimeDisplay(isAudiobook).labelRes),
                options = PlayerTimeDisplay.options(isAudiobook).map { it.name to stringResource(it.labelRes) },
                onOptionSelected = {
                    onChange(appearance.withPlayerTimeDisplay(isAudiobook, PlayerTimeDisplay.valueOf(it)))
                },
            )
        }
        Spacer(modifier = Modifier.height(SoundnavSpacing.Md))
        Text(
            text = stringResource(R.string.appearance_player_shortcuts),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = stringResource(R.string.appearance_player_shortcuts_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(SoundnavSpacing.Sm))
        (visible + (available - visible.toSet())).forEachIndexed { index, shortcut ->
            val shown = index < visible.size
            val label = stringResource(shortcut.labelRes)
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = shown,
                    onCheckedChange = { save(if (it) visible + shortcut else visible - shortcut) },
                    modifier = Modifier.semantics { contentDescription = label },
                )
                Icon(
                    imageVector = shortcut.icon,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = if (shown) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.width(SoundnavSpacing.Md))
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (shown) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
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

/** Pill-shaped segmented switch that makes it obvious which player the settings below edit. */
@Composable
private fun PlayerTypeSelector(
    isAudiobook: Boolean,
    onSelect: (Boolean) -> Unit,
) {
    val colors = LocalSoundnavColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(SoundnavRadii.Pill))
            .background(colors.controlContainer)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        PlayerTypeSegment(
            selected = !isAudiobook,
            icon = Icons.Outlined.MusicNote,
            label = stringResource(R.string.settings_title_music),
            onClick = { onSelect(false) },
        )
        PlayerTypeSegment(
            selected = isAudiobook,
            icon = Icons.Outlined.AutoStories,
            label = stringResource(R.string.settings_title_audiobooks),
            onClick = { onSelect(true) },
        )
    }
}

@Composable
private fun RowScope.PlayerTypeSegment(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val container by animateColorAsState(
        targetValue = if (selected) scheme.primary else scheme.primary.copy(alpha = 0f),
        label = "playerTypeContainer",
    )
    val content by animateColorAsState(
        targetValue = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
        label = "playerTypeContent",
    )
    Row(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(SoundnavRadii.Pill))
            .background(container)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(SoundnavSpacing.Sm))
        Text(
            text = label,
            color = content,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

package se.soundnav.app.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import se.soundnav.app.data.local.HomeSectionConfigStore
import se.soundnav.app.data.local.HomeSectionEntry
import se.soundnav.app.data.local.HomeSectionId
import se.soundnav.app.ui.theme.SoundnavSpacing

@Composable
fun HomeLayoutSettingsCard(
    homeSectionConfigStore: HomeSectionConfigStore,
    onLayoutChanged: () -> Unit = {},
) {
    var sections by remember { mutableStateOf(homeSectionConfigStore.getConfig()) }

    fun persist(updated: List<HomeSectionEntry>) {
        sections = updated
        homeSectionConfigStore.saveConfig(updated)
        onLayoutChanged()
    }

    SettingsHubSection(title = stringResource(se.soundnav.app.R.string.settings_section_home)) {
        SettingsGroupContent(showDivider = true) {
            Text(
                text = stringResource(se.soundnav.app.R.string.settings_home_layout_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        sections.forEachIndexed { index, entry ->
            HomeLayoutSectionRow(
                entry = entry,
                canMoveUp = index > 0,
                canMoveDown = index < sections.lastIndex,
                onMoveUp = {
                    if (index > 0) {
                        val updated = sections.toMutableList()
                        val item = updated.removeAt(index)
                        updated.add(index - 1, item)
                        persist(updated)
                    }
                },
                onMoveDown = {
                    if (index < sections.lastIndex) {
                        val updated = sections.toMutableList()
                        val item = updated.removeAt(index)
                        updated.add(index + 1, item)
                        persist(updated)
                    }
                },
                onToggleVisibility = {
                    persist(
                        sections.map { section ->
                            if (section.id == entry.id) {
                                section.copy(visible = !section.visible)
                            } else {
                                section
                            }
                        },
                    )
                },
                showDivider = true,
            )
        }
        SettingsGroupContent {
            SettingsOutlineButton(
                onClick = {
                    persist(HomeSectionId.defaultConfig())
                },
            ) {
                Text(stringResource(se.soundnav.app.R.string.settings_home_layout_reset))
            }
        }
    }
}

@Composable
private fun HomeLayoutSectionRow(
    entry: HomeSectionEntry,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggleVisibility: () -> Unit,
    showDivider: Boolean,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SoundnavSpacing.Md, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(entry.id.titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (entry.visible) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onMoveUp, enabled = canMoveUp) {
                Icon(
                    imageVector = Icons.Default.ArrowUpward,
                    contentDescription = stringResource(se.soundnav.app.R.string.settings_home_layout_move_up),
                )
            }
            IconButton(onClick = onMoveDown, enabled = canMoveDown) {
                Icon(
                    imageVector = Icons.Default.ArrowDownward,
                    contentDescription = stringResource(se.soundnav.app.R.string.settings_home_layout_move_down),
                )
            }
            IconButton(onClick = onToggleVisibility) {
                Icon(
                    imageVector = if (entry.visible) {
                        Icons.Default.Visibility
                    } else {
                        Icons.Default.VisibilityOff
                    },
                    contentDescription = stringResource(
                        if (entry.visible) {
                            se.soundnav.app.R.string.home_edit_hide_section
                        } else {
                            se.soundnav.app.R.string.home_edit_show_section
                        },
                    ),
                )
            }
        }
        if (showDivider) {
            SettingsItemDivider()
        }
    }
}

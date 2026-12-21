package se.soundnav.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import se.soundnav.app.AppContainer
import se.soundnav.app.R
import se.soundnav.app.data.local.HomeBackdropStyle
import se.soundnav.app.data.local.HomePin
import se.soundnav.app.data.local.HomeSectionEntry
import se.soundnav.app.data.local.HomeSectionId
import se.soundnav.app.data.local.HomeSectionLayout
import se.soundnav.app.ui.home.glowColors
import se.soundnav.app.ui.home.homeColorBackdrop
import se.soundnav.app.ui.theme.LocalSoundnavColors
import se.soundnav.app.ui.theme.SoundnavPurple
import se.soundnav.app.ui.theme.SoundnavSpacing

@Composable
fun HomeLayoutSettingsCard(
    container: AppContainer,
    onLayoutChanged: () -> Unit = {},
) {
    val homeSectionConfigStore = container.homeSectionConfigStore
    var sections by remember { mutableStateOf(homeSectionConfigStore.getConfig()) }
    var picker by rememberSaveable { mutableStateOf<HomeSectionId?>(null) }
    val playlistScope = container.homePlaylistScope()
    val seriesScope = container.homeSeriesScope()

    fun persist(updated: List<HomeSectionEntry>) {
        sections = updated
        homeSectionConfigStore.saveConfig(updated)
        onLayoutChanged()
    }

    fun moveSection(from: Int, to: Int) {
        persist(sections.toMutableList().apply { add(to, removeAt(from)) })
    }

    SettingsHubSection(title = stringResource(R.string.settings_section_home)) {
        SettingsGroupContent(showDivider = true) {
            Text(
                text = stringResource(R.string.settings_home_layout_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (playlistScope != null) {
            SettingsClickRow(
                title = stringResource(R.string.home_section_pin_playlist),
                onClick = { picker = HomeSectionId.PinnedPlaylist },
                showDivider = true,
            )
        }
        if (seriesScope != null) {
            SettingsClickRow(
                title = stringResource(R.string.home_section_pin_series),
                onClick = { picker = HomeSectionId.PinnedSeries },
                showDivider = true,
            )
        }
        sections.forEachIndexed { index, entry ->
            key(entry.key) {
                HomeLayoutSectionRow(
                    entry = entry,
                    canMoveUp = index > 0,
                    canMoveDown = index < sections.lastIndex,
                    onMoveUp = { moveSection(index, index - 1) },
                    onMoveDown = { moveSection(index, index + 1) },
                    onToggleVisibility = {
                        persist(sections.map {
                            if (it.key == entry.key) it.copy(visible = !it.visible) else it
                        })
                    },
                    onChangeLayout = { layout ->
                        persist(sections.map { if (it.key == entry.key) it.copy(layout = layout) else it })
                    },
                    onChangeItemLimit = { limit ->
                        persist(sections.map { if (it.key == entry.key) it.copy(itemLimit = limit) else it })
                    },
                    onUnpin = entry.pin?.let { { persist(sections.filterNot { it.key == entry.key }) } },
                    showDivider = true,
                )
            }
        }
        SettingsGroupContent {
            SettingsOutlineButton(
                onClick = {
                    persist(homeSectionConfigStore.defaultConfig() + sections.filter { it.pin != null }
                        .map { it.copy(layout = HomeSectionLayout.Carousel, itemLimit = null) })
                },
            ) {
                Text(stringResource(R.string.settings_home_layout_reset))
            }
        }
    }
    val pickerId = picker
    val serverScope = if (pickerId == HomeSectionId.PinnedPlaylist) playlistScope else seriesScope
    if (pickerId != null && serverScope != null) {
        HomePinPicker(
            container = container,
            type = pickerId,
            serverScope = serverScope,
            pinned = sections.map { it.key }.toSet(),
            onDismiss = { picker = null },
            onAdd = { entry ->
                persist((sections + entry).distinctBy { it.key })
                picker = null
            },
        )
    }
}

/**
 * Settings → Layout & navigation → Common: the soft colour backdrop shown behind every
 * bottom-menu tab, with a preview and its colour sets.
 */
@Composable
fun ColorBackdropSettings(container: AppContainer) {
    val appPreferences = container.appPreferenceStore
    val appearance by appPreferences.appearanceOptions.collectAsState()
    SettingsHubSection(title = stringResource(R.string.settings_home_color_backdrop)) {
        SettingsToggleRow(
            title = stringResource(R.string.settings_home_color_backdrop),
            subtitle = stringResource(R.string.settings_home_color_backdrop_hint),
            checked = appearance.homeColorBackdrop,
            onCheckedChange = { enabled ->
                appPreferences.setAppearanceOptions(appPreferences.appearanceOptions.value.copy(homeColorBackdrop = enabled))
            },
            showDivider = appearance.homeColorBackdrop,
        )
        if (appearance.homeColorBackdrop) {
            val colors = LocalSoundnavColors.current
            val accent = SoundnavPurple
            SettingsGroupContent(showDivider = true) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(96.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .homeColorBackdrop(colors.background, colors.isDark, appearance.homeBackdropStyle, accent),
                )
            }
            SettingsFieldBlock(title = stringResource(R.string.settings_home_backdrop_colors)) {
                HomeBackdropStylePicker(
                    selected = appearance.homeBackdropStyle,
                    accent = accent,
                    onSelected = { style ->
                        appPreferences.setAppearanceOptions(
                            appPreferences.appearanceOptions.value.copy(homeBackdropStyle = style),
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun HomeBackdropStylePicker(
    selected: HomeBackdropStyle,
    accent: Color,
    onSelected: (HomeBackdropStyle) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HomeBackdropStyle.entries.forEachIndexed { index, style ->
            val isSelected = style == selected
            val label = stringResource(R.string.settings_home_backdrop_variant, index + 1)
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(style.glowColors(accent)))
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        },
                        shape = CircleShape,
                    )
                    .clickable { onSelected(style) }
                    .semantics {
                        role = Role.RadioButton
                        this.selected = isSelected
                        contentDescription = label
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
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
    onChangeLayout: (HomeSectionLayout) -> Unit,
    onChangeItemLimit: (Int?) -> Unit,
    onUnpin: (() -> Unit)?,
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
                    text = entry.pin?.title ?: stringResource(entry.id.titleRes),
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
                    contentDescription = stringResource(R.string.settings_home_layout_move_up),
                )
            }
            IconButton(onClick = onMoveDown, enabled = canMoveDown) {
                Icon(
                    imageVector = Icons.Default.ArrowDownward,
                    contentDescription = stringResource(R.string.settings_home_layout_move_down),
                )
            }
            if (onUnpin != null) {
                IconButton(onClick = onUnpin) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.home_section_unpin))
                }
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
                            R.string.home_edit_hide_section
                        } else {
                            R.string.home_edit_show_section
                        },
                    ),
                )
            }
        }
        SettingsFieldBlock(
            title = stringResource(R.string.home_section_layout),
            showDivider = false,
        ) {
            SettingsDropdown(
                selectedLabel = stringResource(entry.layout.labelRes),
                options = HomeSectionLayout.entries.map { it.name to stringResource(it.labelRes) },
                onOptionSelected = { onChangeLayout(HomeSectionLayout.valueOf(it)) },
            )
        }
        if (entry.id != HomeSectionId.ContinueListening) {
            SettingsFieldBlock(title = stringResource(R.string.home_section_item_limit)) {
                val defaultLabel = stringResource(R.string.settings_library_density_default)
                SettingsDropdown(
                    selectedLabel = entry.itemLimit?.toString() ?: defaultLabel,
                    options = listOf("" to defaultLabel) +
                        HomeSectionEntry.itemLimits.map { it.toString() to it.toString() },
                    onOptionSelected = { onChangeItemLimit(it.toIntOrNull()) },
                )
            }
        }
        if (showDivider) {
            SettingsItemDivider()
        }
    }
}

@Composable
private fun HomePinPicker(
    container: AppContainer,
    type: HomeSectionId,
    serverScope: String,
    pinned: Set<String>,
    onDismiss: () -> Unit,
    onAdd: (HomeSectionEntry) -> Unit,
) {
    var choices by remember(type, serverScope) { mutableStateOf<List<HomeSectionEntry>?>(null) }
    var failed by remember(type, serverScope) { mutableStateOf(false) }
    var attempt by remember { mutableStateOf(0) }
    LaunchedEffect(type, serverScope, attempt) {
        failed = false
        try {
            val media = if (type == HomeSectionId.PinnedPlaylist) {
                container.repository.getPlaylists().map { it.id to it.name }
            } else {
                container.audiobookshelfRepository.getSeries().map { it.id to it.name }
            }
            choices = media.sortedBy { it.second.lowercase() }.map { (id, name) ->
                HomeSectionEntry(type, visible = true, pin = HomePin(id, name, serverScope))
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            failed = true
        }
    }
    val available = choices.orEmpty().filterNot { it.key in pinned }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(type.titleRes)) },
        text = {
            when {
                failed -> Column {
                    Text(stringResource(R.string.settings_server_failed))
                    TextButton(onClick = { attempt++ }) { Text(stringResource(R.string.common_retry)) }
                }
                choices == null -> CircularProgressIndicator()
                available.isEmpty() -> Text(stringResource(R.string.home_section_nothing_to_pin))
                else -> LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    items(available, key = { it.key }) { entry ->
                        TextButton(onClick = { onAdd(entry) }, modifier = Modifier.fillMaxWidth()) {
                            Text(entry.pin?.title.orEmpty())
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        },
    )
}

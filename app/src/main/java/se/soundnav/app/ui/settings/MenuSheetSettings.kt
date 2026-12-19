package se.soundnav.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import se.soundnav.app.R
import se.soundnav.app.data.local.AppearanceOptions
import se.soundnav.app.data.local.MenuCorners
import se.soundnav.app.data.local.MenuIconColor
import se.soundnav.app.data.local.MenuIconShape
import se.soundnav.app.data.local.MenuIconSize
import se.soundnav.app.data.local.MenuRowSpacing
import se.soundnav.app.data.local.MenuScrim
import se.soundnav.app.ui.common.BottomMenuSheetContainer
import se.soundnav.app.ui.common.BottomMenuSheetContentHorizontalPadding
import se.soundnav.app.ui.common.BottomMenuSheetScrim
import se.soundnav.app.ui.common.ItemActionRow
import se.soundnav.app.ui.theme.LocalAppearanceOptions
import se.soundnav.app.ui.theme.LocalSoundnavColors

/** Settings → Layout & navigation → Menus: look of the menus that slide up from the bottom. */
@Composable
internal fun MenuSheetSettings(
    appearance: AppearanceOptions,
    onChange: (AppearanceOptions) -> Unit,
) {
    SettingsHubSection(title = stringResource(R.string.settings_layout_menus)) {
        SettingsGroupContent(showDivider = true) {
            MenuSheetPreview(appearance)
        }
        SettingsFieldBlock(title = stringResource(R.string.settings_menu_icon_shape), showDivider = true) {
            MenuDropdown(
                selected = appearance.menuIconShape,
                options = listOf(
                    MenuIconShape.ROUNDED to stringResource(R.string.search_field_shape_rounded),
                    MenuIconShape.CIRCLE to stringResource(R.string.menu_option_circle),
                    MenuIconShape.SQUARE to stringResource(R.string.search_field_shape_square),
                    MenuIconShape.NONE to stringResource(R.string.search_field_shadow_none),
                ),
                onSelected = { onChange(appearance.copy(menuIconShape = it)) },
            )
        }
        SettingsFieldBlock(title = stringResource(R.string.settings_menu_icon_color), showDivider = true) {
            MenuDropdown(
                selected = appearance.menuIconColor,
                options = listOf(
                    MenuIconColor.MUTED to stringResource(R.string.search_field_color_surface),
                    MenuIconColor.ACCENT_TINT to stringResource(R.string.menu_option_accent_tint),
                    MenuIconColor.ACCENT to stringResource(R.string.search_field_color_accent),
                    MenuIconColor.COLORFUL to stringResource(R.string.menu_option_colorful),
                ),
                onSelected = { onChange(appearance.copy(menuIconColor = it)) },
            )
        }
        SettingsFieldBlock(title = stringResource(R.string.settings_menu_icon_size), showDivider = true) {
            MenuDropdown(
                selected = appearance.menuIconSize,
                options = listOf(
                    MenuIconSize.SMALL to stringResource(R.string.menu_option_small),
                    MenuIconSize.MEDIUM to stringResource(R.string.settings_bottom_nav_opacity_medium),
                    MenuIconSize.LARGE to stringResource(R.string.menu_option_large),
                ),
                onSelected = { onChange(appearance.copy(menuIconSize = it)) },
            )
        }
        SettingsFieldBlock(title = stringResource(R.string.settings_menu_row_spacing), showDivider = true) {
            MenuDropdown(
                selected = appearance.menuRowSpacing,
                options = listOf(
                    MenuRowSpacing.COMPACT to stringResource(R.string.settings_library_density_compact),
                    MenuRowSpacing.DEFAULT to stringResource(R.string.settings_library_density_default),
                    MenuRowSpacing.SPACIOUS to stringResource(R.string.settings_library_density_comfortable),
                ),
                onSelected = { onChange(appearance.copy(menuRowSpacing = it)) },
            )
        }
        SettingsFieldBlock(title = stringResource(R.string.settings_menu_corners), showDivider = true) {
            MenuDropdown(
                selected = appearance.menuCorners,
                options = listOf(
                    MenuCorners.SMALL to stringResource(R.string.menu_option_small),
                    MenuCorners.MEDIUM to stringResource(R.string.settings_bottom_nav_opacity_medium),
                    MenuCorners.LARGE to stringResource(R.string.menu_option_large),
                ),
                onSelected = { onChange(appearance.copy(menuCorners = it)) },
            )
        }
        SettingsFieldBlock(title = stringResource(R.string.settings_menu_scrim), showDivider = true) {
            MenuDropdown(
                selected = appearance.menuScrim,
                options = listOf(
                    MenuScrim.LIGHT to stringResource(R.string.settings_theme_light),
                    MenuScrim.DEFAULT to stringResource(R.string.settings_library_density_default),
                    MenuScrim.DARK to stringResource(R.string.settings_theme_dark),
                ),
                onSelected = { onChange(appearance.copy(menuScrim = it)) },
            )
        }
        SettingsToggleRow(
            title = stringResource(R.string.settings_menu_subtitles),
            checked = appearance.menuShowSubtitles,
            onCheckedChange = { onChange(appearance.copy(menuShowSubtitles = it)) },
            showDivider = true,
        )
        SettingsToggleRow(
            title = stringResource(R.string.settings_menu_dividers),
            checked = appearance.menuDividers,
            onCheckedChange = { onChange(appearance.copy(menuDividers = it)) },
            showDivider = true,
        )
        SettingsToggleRow(
            title = stringResource(R.string.settings_menu_drag_handle),
            checked = appearance.menuDragHandle,
            onCheckedChange = { onChange(appearance.copy(menuDragHandle = it)) },
        )
    }
}

@Composable
private fun <T> MenuDropdown(
    selected: T,
    options: List<Pair<T, String>>,
    onSelected: (T) -> Unit,
) {
    SettingsDropdown(
        selectedLabel = options.firstOrNull { it.first == selected }?.second ?: options.first().second,
        options = options.mapIndexed { index, (_, label) -> index.toString() to label },
        onOptionSelected = { key -> key.toIntOrNull()?.let { options.getOrNull(it) }?.let { onSelected(it.first) } },
    )
}

/** A non-interactive copy of a song menu, drawn with the chosen menu look. */
@Composable
private fun MenuSheetPreview(appearance: AppearanceOptions) {
    val colors = LocalSoundnavColors.current
    val baseScrim = BottomMenuSheetScrim
    val scrim = baseScrim.copy(alpha = (baseScrim.alpha * appearance.menuScrim.alpha).coerceIn(0f, 1f))
    val corner = appearance.menuCorners.radiusDp.dp
    val sheetShape = RoundedCornerShape(topStart = corner, topEnd = corner)
    CompositionLocalProvider(LocalAppearanceOptions provides appearance) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.background)
                .background(scrim)
                .padding(top = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(sheetShape)
                    .background(BottomMenuSheetContainer)
                    .border(1.dp, colors.sheetBorder, sheetShape),
            ) {
                if (appearance.menuDragHandle) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(top = 12.dp, bottom = 4.dp)
                            .size(width = 40.dp, height = 4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)),
                    )
                } else {
                    Spacer(modifier = Modifier.height(12.dp))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.settings_menu_preview_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Box {
                    Column(
                        modifier = Modifier.padding(
                            horizontal = BottomMenuSheetContentHorizontalPadding,
                            vertical = 4.dp,
                        ),
                    ) {
                        ItemActionRow(
                            icon = Icons.AutoMirrored.Filled.QueueMusic,
                            label = stringResource(R.string.item_action_play_next),
                            subtitle = stringResource(R.string.item_action_play_next_hint),
                            onClick = {},
                            firstInList = true,
                        )
                        ItemActionRow(
                            icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                            label = stringResource(R.string.item_action_add_to_playlist),
                            subtitle = stringResource(R.string.item_action_add_to_playlist_hint),
                            onClick = {},
                        )
                        ItemActionRow(
                            icon = Icons.Default.FavoriteBorder,
                            label = stringResource(R.string.item_action_like),
                            subtitle = stringResource(R.string.item_action_like_hint),
                            onClick = {},
                        )
                        ItemActionRow(
                            icon = Icons.Default.Download,
                            label = stringResource(R.string.item_action_download),
                            subtitle = stringResource(R.string.item_action_download_hint),
                            onClick = {},
                        )
                    }
                    // Preview only: swallow taps.
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            ),
                    )
                }
            }
        }
    }
}

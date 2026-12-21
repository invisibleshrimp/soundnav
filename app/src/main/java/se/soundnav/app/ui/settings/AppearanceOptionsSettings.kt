package se.soundnav.app.ui.settings

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import se.soundnav.app.data.local.SearchFieldColor
import se.soundnav.app.data.local.SearchFieldShadow
import se.soundnav.app.data.local.SearchFieldShape
import se.soundnav.app.data.local.SearchFieldStyle
import se.soundnav.app.ui.common.SoundnavSearchField
import se.soundnav.app.ui.common.FilterSelectionPill
import se.soundnav.app.ui.common.LocalFilterPillStyle
import se.soundnav.app.data.local.FilterPillStyle
import se.soundnav.app.data.local.AppFont
import se.soundnav.app.data.local.AudiobookProgressColor
import se.soundnav.app.data.local.AudiobookProgressStyle
import se.soundnav.app.data.local.BottomNavHeight
import se.soundnav.app.data.local.PillFillStyle
import se.soundnav.app.data.local.PillShapeStyle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import se.soundnav.app.ui.theme.SoundnavRadii
import se.soundnav.app.ui.theme.SoundnavSpacing
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import se.soundnav.app.R
import se.soundnav.app.data.local.AccentSource
import se.soundnav.app.data.local.AppPreferenceStore
import se.soundnav.app.data.local.AppearanceOptions
import se.soundnav.app.data.local.LibraryDensityLevel
import se.soundnav.app.data.local.PlayerBackdrop
import se.soundnav.app.data.local.PlayerLayout
import se.soundnav.app.ui.common.LocalSoundnavToastHostState
import java.text.NumberFormat

@Composable
internal fun AccentSourceSettings(
    appearance: AppearanceOptions,
    matchCover: Boolean,
    onSourceSelected: (AccentSource, Boolean) -> Unit,
    onCustomColorSaved: (String) -> Unit,
) {
    var showCustomColor by rememberSaveable { mutableStateOf(false) }
    val supportsSystemColors = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val options = buildList {
        add(AccentSource.PALETTE.name to stringResource(R.string.appearance_accent_palette))
        add("cover" to stringResource(R.string.appearance_accent_cover))
        if (supportsSystemColors) add(AccentSource.ANDROID.name to stringResource(R.string.appearance_accent_android))
        add(AccentSource.CUSTOM.name to stringResource(R.string.appearance_accent_custom))
    }
    val selected = when {
        matchCover -> "cover"
        appearance.accentSource == AccentSource.ANDROID && !supportsSystemColors -> AccentSource.PALETTE.name
        else -> appearance.accentSource.name
    }
    SettingsFieldBlock(
        title = stringResource(R.string.appearance_accent_source),
        showDivider = true,
    ) {
        SettingsDropdown(options.first { it.first == selected }.second, options, { value ->
            if (value == AccentSource.CUSTOM.name) {
                showCustomColor = true
            } else {
                val source = if (value == "cover") AccentSource.PALETTE else AccentSource.valueOf(value)
                onSourceSelected(source, value == "cover")
            }
        })
        if (selected == AccentSource.CUSTOM.name) {
            TextButton(onClick = { showCustomColor = true }) {
                Text(stringResource(R.string.appearance_edit_accent, appearance.customAccent))
            }
        }
    }
    if (showCustomColor) {
        AppearanceTextDialog(
            title = stringResource(R.string.appearance_accent_custom),
            label = stringResource(R.string.appearance_hex_color),
            initialValue = appearance.customAccent,
            canSave = { AppearanceOptions.normalizeAccentHex(it) != null },
            onDismiss = { showCustomColor = false },
            onSave = { color ->
                AppearanceOptions.normalizeAccentHex(color)?.let(onCustomColorSaved)
                showCustomColor = false
            },
        )
    }
}

@Composable
internal fun ReadingAppearanceSettings(
    appearance: AppearanceOptions,
    onChange: (AppearanceOptions) -> Unit,
) {
    SettingsFieldBlock(
        title = stringResource(R.string.appearance_text_size),
        showDivider = true,
    ) {
        val percent = NumberFormat.getPercentInstance()
        AppearanceDropdown(
            selected = appearance.textSizePercent,
            options = AppearanceOptions.textSizes.map { it to percent.format(it / 100.0) },
            onSelected = { onChange(appearance.copy(textSizePercent = it)) },
        )
    }
    SettingsFieldBlock(
        title = stringResource(R.string.appearance_font),
        subtitle = stringResource(R.string.appearance_font_hint),
        showDivider = true,
    ) {
        AppearanceDropdown(
            selected = appearance.font,
            options = listOf(
                AppFont.PLUS_JAKARTA_SANS to stringResource(R.string.font_name_plus_jakarta_sans),
                AppFont.INTER to stringResource(R.string.font_name_inter),
                AppFont.MANROPE to stringResource(R.string.font_name_manrope),
            ),
            onSelected = { onChange(appearance.copy(font = it)) },
        )
    }
    SettingsToggleRow(
        title = stringResource(R.string.appearance_high_contrast),
        checked = appearance.highContrast,
        onCheckedChange = { onChange(appearance.copy(highContrast = it)) },
    )
}

/** Settings → Layout & navigation → Library: how audiobook listening progress is drawn. */
@Composable
internal fun AudiobookProgressSettings(
    appearance: AppearanceOptions,
    onChange: (AppearanceOptions) -> Unit,
) {
    SettingsFieldBlock(
        title = stringResource(R.string.settings_audiobook_progress_style),
        subtitle = stringResource(R.string.settings_audiobook_progress_style_hint),
        showDivider = true,
    ) {
        // One preview for both style and colour, shown with the style menu.
        AudiobookProgressPreview()
        AppearanceDropdown(
            selected = appearance.audiobookProgressStyle,
            options = listOf(
                AudiobookProgressStyle.LABELED_BAR to stringResource(R.string.progress_style_labeled_bar),
                AudiobookProgressStyle.THIN_BAR to stringResource(R.string.progress_style_thin_bar),
                AudiobookProgressStyle.PERCENT_BADGE to stringResource(R.string.progress_style_percent_badge),
                AudiobookProgressStyle.RING to stringResource(R.string.progress_style_ring),
                AudiobookProgressStyle.HIDDEN to stringResource(R.string.progress_style_hidden),
            ),
            onSelected = { onChange(appearance.copy(audiobookProgressStyle = it)) },
        )
    }
    if (appearance.audiobookProgressStyle != AudiobookProgressStyle.HIDDEN) {
        SettingsFieldBlock(
            title = stringResource(R.string.settings_audiobook_progress_color),
            showDivider = true,
        ) {
            AppearanceDropdown(
                selected = appearance.audiobookProgressColor,
                options = listOf(
                    AudiobookProgressColor.ACCENT to stringResource(R.string.progress_color_accent),
                    AudiobookProgressColor.WHITE to stringResource(R.string.progress_color_white),
                    AudiobookProgressColor.GREEN to stringResource(R.string.progress_color_green),
                ),
                onSelected = { onChange(appearance.copy(audiobookProgressColor = it)) },
            )
        }
    }
}

/** Settings → Layout & navigation → Navigation: bottom bar height. */
@Composable
internal fun BottomNavHeightSetting(
    appearance: AppearanceOptions,
    onChange: (AppearanceOptions) -> Unit,
) {
    SettingsFieldBlock(
        title = stringResource(R.string.settings_bottom_nav_height),
        subtitle = stringResource(R.string.settings_bottom_nav_height_hint),
        showDivider = true,
    ) {
        AppearanceDropdown(
            selected = appearance.bottomNavHeight,
            options = listOf(
                BottomNavHeight.LOW to stringResource(R.string.bottom_nav_height_low),
                BottomNavHeight.MEDIUM to stringResource(R.string.bottom_nav_height_medium),
                BottomNavHeight.HIGH to stringResource(R.string.bottom_nav_height_high),
            ),
            onSelected = { onChange(appearance.copy(bottomNavHeight = it)) },
        )
    }
}

@Composable
internal fun FullPlayerAppearanceSettings(
    appearance: AppearanceOptions,
    onChange: (AppearanceOptions) -> Unit,
) {
    SettingsFieldBlock(
        title = stringResource(R.string.appearance_player_backdrop),
        subtitle = stringResource(R.string.appearance_player_backdrop_hint),
        showDivider = true,
    ) {
        AppearanceDropdown(
            selected = appearance.backdrop,
            options = listOf(
                PlayerBackdrop.PRESET to stringResource(R.string.appearance_backdrop_preset),
                PlayerBackdrop.SOLID to stringResource(R.string.appearance_backdrop_solid),
                PlayerBackdrop.COVER_TINT to stringResource(R.string.appearance_backdrop_tint),
                PlayerBackdrop.BLURRED_COVER to stringResource(R.string.appearance_backdrop_blurred),
            ),
            onSelected = { onChange(appearance.copy(backdrop = it)) },
        )
    }
    PlayerLayoutSetting(
        title = stringResource(R.string.appearance_music_player_layout),
        selected = appearance.musicPlayerLayout,
        alternative = PlayerLayout.LARGE_ARTWORK,
        alternativeLabel = stringResource(R.string.appearance_layout_artwork),
        onSelected = { onChange(appearance.copy(musicPlayerLayout = it)) },
    )
    PlayerLayoutSetting(
        title = stringResource(R.string.appearance_audiobook_player_layout),
        selected = appearance.audiobookPlayerLayout,
        alternative = PlayerLayout.CHAPTER_FOCUS,
        alternativeLabel = stringResource(R.string.appearance_layout_chapters),
        onSelected = { onChange(appearance.copy(audiobookPlayerLayout = it)) },
    )
}

@Composable
private fun PlayerLayoutSetting(
    title: String,
    selected: PlayerLayout,
    alternative: PlayerLayout,
    alternativeLabel: String,
    onSelected: (PlayerLayout) -> Unit,
) {
    SettingsFieldBlock(title = title, showDivider = true) {
        AppearanceDropdown(
            selected = if (selected == alternative) alternative else PlayerLayout.STANDARD,
            options = listOf(
                PlayerLayout.STANDARD to stringResource(R.string.appearance_layout_standard),
                alternative to alternativeLabel,
            ),
            onSelected = onSelected,
        )
    }
}

@Composable
internal fun CoverDensitySetting(
    title: String,
    selected: LibraryDensityLevel?,
    onSelected: (LibraryDensityLevel?) -> Unit,
) {
    SettingsFieldBlock(title = title, showDivider = true) {
        AppearanceDropdown(
            selected = selected,
            options = listOf(
                null to stringResource(R.string.appearance_density_inherit),
                LibraryDensityLevel.COMFORTABLE to stringResource(R.string.settings_library_density_comfortable),
                LibraryDensityLevel.DEFAULT to stringResource(R.string.settings_library_density_default),
                LibraryDensityLevel.COMPACT to stringResource(R.string.settings_library_density_compact),
            ),
            onSelected = onSelected,
        )
    }
}

/** Settings → Layout & navigation → Filter buttons: shape and fill, with a live preview. */
@Composable
internal fun FilterPillStyleSettings(
    style: FilterPillStyle,
    onChange: (FilterPillStyle) -> Unit,
) {
    SettingsGroupContent(showDivider = true) {
        // Preview with the pending style, independent of the style the app currently provides.
        CompositionLocalProvider(LocalFilterPillStyle provides style) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterSelectionPill(
                    label = stringResource(R.string.library_source_all),
                    selected = true,
                    onClick = {},
                )
                FilterSelectionPill(
                    label = stringResource(R.string.settings_title_music),
                    selected = false,
                    onClick = {},
                )
                FilterSelectionPill(
                    label = stringResource(R.string.settings_title_audiobooks),
                    selected = false,
                    onClick = {},
                )
            }
        }
    }
    SettingsFieldBlock(title = stringResource(R.string.settings_filter_pill_shape), showDivider = true) {
        AppearanceDropdown(
            selected = style.shape,
            options = listOf(
                PillShapeStyle.SOFT to stringResource(R.string.filter_pill_shape_soft),
                PillShapeStyle.ROUND to stringResource(R.string.filter_pill_shape_round),
            ),
            onSelected = { onChange(style.copy(shape = it)) },
        )
    }
    SettingsFieldBlock(title = stringResource(R.string.settings_filter_pill_fill)) {
        AppearanceDropdown(
            selected = style.fill,
            options = listOf(
                PillFillStyle.OUTLINED to stringResource(R.string.filter_pill_fill_outlined),
                PillFillStyle.FILLED to stringResource(R.string.filter_pill_fill_filled),
            ),
            onSelected = { onChange(style.copy(fill = it)) },
        )
    }
}

/** Settings → Layout & navigation → Search field: colour, rounding and shadow, with a live preview. */
@Composable
internal fun SearchFieldStyleSettings(
    style: SearchFieldStyle,
    onChange: (SearchFieldStyle) -> Unit,
) {
    SettingsGroupContent(showDivider = true) {
        Box {
            SoundnavSearchField(
                query = "",
                onQueryChange = {},
                placeholder = stringResource(R.string.search_placeholder),
                style = style,
                modifier = Modifier.fillMaxWidth(),
            )
            // Preview only: swallow taps so the field never takes focus.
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
    SettingsFieldBlock(title = stringResource(R.string.settings_search_field_color), showDivider = true) {
        AppearanceDropdown(
            selected = style.color,
            options = listOf(
                SearchFieldColor.SURFACE to stringResource(R.string.search_field_color_surface),
                SearchFieldColor.ACCENT to stringResource(R.string.search_field_color_accent),
                SearchFieldColor.CONTRAST to stringResource(R.string.search_field_color_contrast),
                SearchFieldColor.OUTLINE to stringResource(R.string.search_field_color_outline),
            ),
            onSelected = { onChange(style.copy(color = it)) },
        )
    }
    SettingsFieldBlock(title = stringResource(R.string.settings_search_field_shape), showDivider = true) {
        AppearanceDropdown(
            selected = style.shape,
            options = listOf(
                SearchFieldShape.SQUARE to stringResource(R.string.search_field_shape_square),
                SearchFieldShape.ROUNDED to stringResource(R.string.search_field_shape_rounded),
                SearchFieldShape.PILL to stringResource(R.string.search_field_shape_pill),
            ),
            onSelected = { onChange(style.copy(shape = it)) },
        )
    }
    SettingsFieldBlock(title = stringResource(R.string.settings_search_field_shadow)) {
        AppearanceDropdown(
            selected = style.shadow,
            options = listOf(
                SearchFieldShadow.NONE to stringResource(R.string.search_field_shadow_none),
                SearchFieldShadow.SOFT to stringResource(R.string.search_field_shadow_soft),
                SearchFieldShadow.STRONG to stringResource(R.string.search_field_shadow_strong),
            ),
            onSelected = { onChange(style.copy(shadow = it)) },
        )
    }
}

@Composable
private fun <T> AppearanceDropdown(
    selected: T,
    options: List<Pair<T, String>>,
    onSelected: (T) -> Unit,
) {
    SettingsDropdown(
        selectedLabel = options.first { it.first == selected }.second,
        options = options.mapIndexed { index, (_, label) -> index.toString() to label },
        onOptionSelected = { onSelected(options[it.toInt()].first) },
    )
}

@Composable
internal fun AppearanceProfilesSettings(
    preferences: AppPreferenceStore,
    onApplied: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val toastHost = LocalSoundnavToastHostState.current
    var applying by remember { mutableStateOf(false) }
    val revision by preferences.appearanceProfileRevision.collectAsState()
    val names = remember(preferences, revision) { preferences.appearanceProfileNames() }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var showSave by rememberSaveable { mutableStateOf(false) }
    var deleteName by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedName = selected?.takeIf { it in names }
    SettingsGroupContent {
        Text(
            text = stringResource(R.string.appearance_profiles_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(SoundnavSpacing.Md))
        if (names.isNotEmpty()) {
            SettingsDropdown(
                selectedLabel = selectedName ?: stringResource(R.string.appearance_profile_select),
                options = names.map { it to it },
                onOptionSelected = { selected = it },
            )
            Spacer(modifier = Modifier.height(SoundnavSpacing.Md))
            if (selectedName != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(SoundnavSpacing.Sm),
                ) {
                    SettingsPrimaryButton(
                        modifier = Modifier.weight(1f),
                        enabled = !applying,
                        onClick = {
                            val reloadSettings = preferences.profileIncludesSettings(selectedName)
                            applying = true
                            scope.launch {
                                val applied = withContext(Dispatchers.IO) {
                                    runCatching { preferences.applyAppearanceProfile(selectedName) }.getOrDefault(false)
                                }
                                applying = false
                                when {
                                    !applied -> toastHost.showWarning(context.getString(R.string.error_generic))
                                    reloadSettings -> restartApp(context)
                                    else -> onApplied()
                                }
                            }
                        },
                    ) {
                        Text(stringResource(R.string.appearance_profile_apply))
                    }
                    if (!preferences.isBuiltInAppearanceProfile(selectedName)) {
                        OutlinedButton(
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp),
                            enabled = !applying,
                            onClick = { deleteName = selectedName },
                            shape = RoundedCornerShape(SoundnavRadii.Pill),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error,
                            ),
                        ) {
                            Text(stringResource(R.string.appearance_profile_delete))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(SoundnavSpacing.Sm))
            }
        }
        SettingsOutlineButton(enabled = !applying, onClick = { showSave = true }) {
            Text(stringResource(R.string.appearance_profile_save))
        }
    }
    if (showSave) {
        AppearanceTextDialog(
            title = stringResource(R.string.appearance_profile_save),
            label = stringResource(R.string.appearance_profile_name),
            initialValue = "",
            canSave = { value -> value.trim().length in 1..60 && names.none { it.equals(value.trim(), true) } },
            onDismiss = { showSave = false },
            onSave = { value ->
                val name = value.trim()
                preferences.saveAppearanceProfile(name)
                selected = name
                showSave = false
            },
        )
    }
    deleteName?.let { name ->
        AlertDialog(
            onDismissRequest = { deleteName = null },
            title = { Text(stringResource(R.string.appearance_profile_delete)) },
            text = { Text(name) },
            confirmButton = {
                TextButton(onClick = {
                    preferences.deleteAppearanceProfile(name)
                    selected = null
                    deleteName = null
                }) {
                    Text(stringResource(R.string.appearance_profile_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteName = null }) { Text(stringResource(R.string.common_cancel)) }
            },
        )
    }
}

@Composable
private fun AppearanceTextDialog(
    title: String,
    label: String,
    initialValue: String,
    canSave: (String) -> Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var input by rememberSaveable { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text(label) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(enabled = canSave(input), onClick = { onSave(input) }) {
                Text(stringResource(R.string.common_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        },
    )
}

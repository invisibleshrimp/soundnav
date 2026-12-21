package se.soundnav.app.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import se.soundnav.app.R

/** A single searchable setting and the page it lives on. */
data class SettingsSearchEntry(
    @StringRes val titleRes: Int,
    val category: SettingsCategory,
)

/** Every setting that can be found from the search field in the settings hub. */
val settingsSearchEntries: List<SettingsSearchEntry> = listOf(
    // Servers
    SettingsSearchEntry(R.string.settings_server_navidrome_title, SettingsCategory.Servers),
    SettingsSearchEntry(R.string.settings_server_abs_title, SettingsCategory.Servers),
    SettingsSearchEntry(R.string.settings_abs_library, SettingsCategory.Servers),
    SettingsSearchEntry(R.string.settings_cast_server_url, SettingsCategory.Servers),
    // Music
    SettingsSearchEntry(R.string.settings_stream_bitrate, SettingsCategory.Music),
    SettingsSearchEntry(R.string.settings_music_autoplay, SettingsCategory.Music),
    SettingsSearchEntry(R.string.settings_music_queue_sync, SettingsCategory.Music),
    SettingsSearchEntry(R.string.settings_music_exclusions, SettingsCategory.Music),
    SettingsSearchEntry(R.string.settings_crossfade, SettingsCategory.Music),
    SettingsSearchEntry(R.string.settings_replay_gain, SettingsCategory.Music),
    SettingsSearchEntry(R.string.settings_equalizer, SettingsCategory.Music),
    SettingsSearchEntry(R.string.settings_cover_fallback_toggle, SettingsCategory.Music),
    SettingsSearchEntry(R.string.settings_music_lyrics, SettingsCategory.Music),
    SettingsSearchEntry(R.string.settings_music_lyrics_source, SettingsCategory.Music),
    SettingsSearchEntry(R.string.settings_music_default_view, SettingsCategory.Music),
    SettingsSearchEntry(R.string.settings_music_hidden_genres, SettingsCategory.Music),
    SettingsSearchEntry(R.string.settings_song_tap_action, SettingsCategory.Music),
    SettingsSearchEntry(R.string.settings_library_presentation_per_type, SettingsCategory.Music),
    // Audiobooks
    SettingsSearchEntry(R.string.settings_library_presentation_per_type, SettingsCategory.Audiobooks),
    SettingsSearchEntry(R.string.settings_audiobooks_hide_library_pills, SettingsCategory.Audiobooks),
    SettingsSearchEntry(R.string.settings_audiobooks_show_missing_series_books, SettingsCategory.Audiobooks),
    SettingsSearchEntry(R.string.settings_audiobooks_default_view, SettingsCategory.Audiobooks),
    SettingsSearchEntry(R.string.settings_audiobooks_default_not_completed, SettingsCategory.Audiobooks),
    SettingsSearchEntry(R.string.settings_audiobook_speed, SettingsCategory.Audiobooks),
    SettingsSearchEntry(R.string.settings_audiobooks_skip_back, SettingsCategory.Audiobooks),
    SettingsSearchEntry(R.string.settings_audiobooks_skip_forward, SettingsCategory.Audiobooks),
    SettingsSearchEntry(R.string.settings_audiobooks_ask_progress_conflict, SettingsCategory.Audiobooks),
    SettingsSearchEntry(R.string.settings_audiobooks_continue_other_device, SettingsCategory.Audiobooks),
    // Sleep timer
    SettingsSearchEntry(R.string.settings_sleep_timer, SettingsCategory.SleepTimer),
    SettingsSearchEntry(R.string.settings_sleep_timer_mode, SettingsCategory.SleepTimer),
    SettingsSearchEntry(R.string.settings_sleep_timer_chapter_end, SettingsCategory.SleepTimer),
    SettingsSearchEntry(R.string.settings_sleep_fadeout, SettingsCategory.SleepTimer),
    SettingsSearchEntry(R.string.settings_auto_sleep_timer, SettingsCategory.SleepTimer),
    SettingsSearchEntry(R.string.settings_sleep_rewind, SettingsCategory.SleepTimer),
    // Downloads
    SettingsSearchEntry(R.string.settings_offline_music_library, SettingsCategory.Downloaded),
    SettingsSearchEntry(R.string.settings_offline_audiobook_library, SettingsCategory.Downloaded),
    SettingsSearchEntry(R.string.settings_wifi_only_downloads, SettingsCategory.Downloaded),
    SettingsSearchEntry(R.string.settings_require_charging_downloads, SettingsCategory.Downloaded),
    SettingsSearchEntry(R.string.settings_download_auto_next_audiobook, SettingsCategory.Downloaded),
    SettingsSearchEntry(R.string.settings_download_concurrency, SettingsCategory.Downloaded),
    SettingsSearchEntry(R.string.settings_download_storage_limit, SettingsCategory.Downloaded),
    SettingsSearchEntry(R.string.settings_download_cleanup, SettingsCategory.Downloaded),
    SettingsSearchEntry(R.string.settings_download_series_automation_title, SettingsCategory.Downloaded),
    SettingsSearchEntry(R.string.settings_download_queue, SettingsCategory.DownloadManager),
    SettingsSearchEntry(R.string.settings_downloaded_clear_all, SettingsCategory.DownloadManager),
    // Theme and colours
    SettingsSearchEntry(R.string.settings_appearance_randomize, SettingsCategory.Appearance),
    SettingsSearchEntry(R.string.settings_theme, SettingsCategory.Appearance),
    SettingsSearchEntry(R.string.settings_accent_color, SettingsCategory.Appearance),
    SettingsSearchEntry(R.string.settings_on_accent_color, SettingsCategory.Appearance),
    SettingsSearchEntry(R.string.appearance_text_size, SettingsCategory.Appearance),
    SettingsSearchEntry(R.string.appearance_font, SettingsCategory.Appearance),
    SettingsSearchEntry(R.string.appearance_high_contrast, SettingsCategory.Appearance),
    SettingsSearchEntry(R.string.settings_motion_intensity, SettingsCategory.Appearance),
    SettingsSearchEntry(R.string.appearance_profiles, SettingsCategory.Appearance),
    SettingsSearchEntry(R.string.appearance_schedule, SettingsCategory.Appearance),
    SettingsSearchEntry(R.string.settings_appearance_reset_defaults, SettingsCategory.Appearance),
    // Players
    SettingsSearchEntry(R.string.settings_mini_player, SettingsCategory.Players),
    SettingsSearchEntry(R.string.settings_mini_player_joined, SettingsCategory.Players),
    SettingsSearchEntry(R.string.settings_mini_player_compact, SettingsCategory.Players),
    SettingsSearchEntry(R.string.settings_mini_player_play_button, SettingsCategory.Players),
    SettingsSearchEntry(R.string.settings_mini_player_color, SettingsCategory.Players),
    SettingsSearchEntry(R.string.settings_full_player_look, SettingsCategory.Players),
    SettingsSearchEntry(R.string.appearance_player_shortcuts, SettingsCategory.Players),
    SettingsSearchEntry(R.string.settings_player_time_display, SettingsCategory.Players),
    SettingsSearchEntry(R.string.settings_full_player_color, SettingsCategory.Players),
    SettingsSearchEntry(R.string.appearance_player_backdrop, SettingsCategory.Players),
    SettingsSearchEntry(R.string.appearance_music_player_layout, SettingsCategory.Players),
    SettingsSearchEntry(R.string.appearance_audiobook_player_layout, SettingsCategory.Players),
    SettingsSearchEntry(R.string.settings_now_playing_indicator_style, SettingsCategory.Players),
    SettingsSearchEntry(R.string.settings_now_playing_indicator_background, SettingsCategory.Players),
    // Layout and navigation
    SettingsSearchEntry(R.string.settings_layout_common, SettingsCategory.LayoutCommon),
    SettingsSearchEntry(R.string.settings_music_show, SettingsCategory.LayoutCommon),
    SettingsSearchEntry(R.string.settings_audiobooks_show, SettingsCategory.LayoutCommon),
    SettingsSearchEntry(R.string.settings_stats_show, SettingsCategory.LayoutCommon),
    SettingsSearchEntry(R.string.settings_startup_tab, SettingsCategory.LayoutCommon),
    SettingsSearchEntry(R.string.settings_home_color_backdrop, SettingsCategory.LayoutCommon),
    SettingsSearchEntry(R.string.settings_home_backdrop_colors, SettingsCategory.LayoutCommon),
    SettingsSearchEntry(R.string.settings_section_filter_pills, SettingsCategory.LayoutCommon),
    SettingsSearchEntry(R.string.settings_section_search_field, SettingsCategory.LayoutCommon),
    SettingsSearchEntry(R.string.settings_home_layout, SettingsCategory.HomeLayout),
    SettingsSearchEntry(R.string.settings_default_home_filter, SettingsCategory.HomeLayout),
    SettingsSearchEntry(R.string.home_section_add_pin, SettingsCategory.HomeLayout),
    SettingsSearchEntry(R.string.home_section_item_limit, SettingsCategory.HomeLayout),
    SettingsSearchEntry(R.string.settings_layout_bottom_nav, SettingsCategory.BottomNavLayout),
    SettingsSearchEntry(R.string.settings_bottom_nav_color, SettingsCategory.BottomNavLayout),
    SettingsSearchEntry(R.string.settings_bottom_nav_icons, SettingsCategory.BottomNavLayout),
    SettingsSearchEntry(R.string.settings_bottom_nav_labels, SettingsCategory.BottomNavLayout),
    SettingsSearchEntry(R.string.settings_bottom_nav_height, SettingsCategory.BottomNavLayout),
    SettingsSearchEntry(R.string.settings_bottom_nav_opacity, SettingsCategory.BottomNavLayout),
    SettingsSearchEntry(R.string.settings_bottom_nav_blur, SettingsCategory.BottomNavLayout),
    SettingsSearchEntry(R.string.settings_bottom_nav_selection_style, SettingsCategory.BottomNavLayout),
    SettingsSearchEntry(R.string.settings_layout_menus, SettingsCategory.MenuLayout),
    SettingsSearchEntry(R.string.settings_menu_icon_shape, SettingsCategory.MenuLayout),
    SettingsSearchEntry(R.string.settings_menu_icon_color, SettingsCategory.MenuLayout),
    SettingsSearchEntry(R.string.settings_menu_icon_size, SettingsCategory.MenuLayout),
    SettingsSearchEntry(R.string.settings_menu_row_spacing, SettingsCategory.MenuLayout),
    SettingsSearchEntry(R.string.settings_menu_corners, SettingsCategory.MenuLayout),
    SettingsSearchEntry(R.string.settings_menu_scrim, SettingsCategory.MenuLayout),
    SettingsSearchEntry(R.string.settings_menu_subtitles, SettingsCategory.MenuLayout),
    SettingsSearchEntry(R.string.settings_menu_dividers, SettingsCategory.MenuLayout),
    SettingsSearchEntry(R.string.settings_menu_drag_handle, SettingsCategory.MenuLayout),
    SettingsSearchEntry(R.string.settings_library_density, SettingsCategory.LibraryLayout),
    SettingsSearchEntry(R.string.settings_cover_corner_style, SettingsCategory.LibraryLayout),
    SettingsSearchEntry(R.string.settings_artwork_treatment, SettingsCategory.LibraryLayout),
    SettingsSearchEntry(R.string.appearance_music_density, SettingsCategory.MusicLayout),
    SettingsSearchEntry(R.string.settings_genre_layout, SettingsCategory.MusicLayout),
    SettingsSearchEntry(R.string.settings_genre_covers, SettingsCategory.MusicLayout),
    SettingsSearchEntry(R.string.appearance_audiobook_density, SettingsCategory.AudiobookLayout),
    SettingsSearchEntry(R.string.settings_audiobook_progress_style, SettingsCategory.AudiobookLayout),
    // App
    SettingsSearchEntry(R.string.settings_language, SettingsCategory.App),
    SettingsSearchEntry(R.string.settings_orientation_lock, SettingsCategory.App),
    SettingsSearchEntry(R.string.settings_haptics, SettingsCategory.App),
    SettingsSearchEntry(R.string.settings_update_auto_check, SettingsCategory.App),
    SettingsSearchEntry(R.string.settings_update_check_now, SettingsCategory.App),
    // Notifications
    SettingsSearchEntry(R.string.settings_followed_artist_notifications, SettingsCategory.Notifications),
    SettingsSearchEntry(R.string.settings_followed_author_notifications, SettingsCategory.Notifications),
    SettingsSearchEntry(R.string.settings_notifications_history, SettingsCategory.Notifications),
    // Stats
    SettingsSearchEntry(R.string.settings_stats_soundnav, SettingsCategory.Stats),
    SettingsSearchEntry(R.string.settings_stats_audiobooks, SettingsCategory.Stats),
    SettingsSearchEntry(R.string.settings_stats_music, SettingsCategory.Stats),
    SettingsSearchEntry(R.string.settings_stats_recent_sessions, SettingsCategory.Stats),
    SettingsSearchEntry(R.string.settings_stats_chart_theme, SettingsCategory.Stats),
    // Data
    SettingsSearchEntry(R.string.settings_save_search_history, SettingsCategory.Data),
    SettingsSearchEntry(R.string.settings_section_clear_data, SettingsCategory.Data),
    SettingsSearchEntry(R.string.settings_data_clear_cache, SettingsCategory.Data),
    SettingsSearchEntry(R.string.settings_section_backup, SettingsCategory.Data),
    SettingsSearchEntry(R.string.settings_section_import, SettingsCategory.Data),
    // About
    SettingsSearchEntry(R.string.settings_title_changelog, SettingsCategory.Changelog),
)

/**
 * Search field for the settings hub. Uses the same component and user-chosen style
 * (colour, rounding, shadow) as the field on the Search page.
 */
@Composable
fun SettingsSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    style: se.soundnav.app.data.local.SearchFieldStyle? = null,
) {
    se.soundnav.app.ui.common.SoundnavSearchField(
        query = query,
        onQueryChange = onQueryChange,
        placeholder = stringResource(R.string.settings_search_hint),
        modifier = modifier.fillMaxWidth(),
        style = style,
    )
}

/**
 * Lists settings whose title, or whose page title, contains [query].
 * Each result opens the page the setting lives on.
 */
@Composable
fun SettingsSearchResults(
    query: String,
    onOpenCategory: (SettingsCategory) -> Unit,
) {
    val needle = query.trim()
    val results = settingsSearchEntries.mapNotNull { entry ->
        val title = stringResource(entry.titleRes)
        val pageTitle = stringResource(entry.category.titleRes)
        if (title.contains(needle, ignoreCase = true) || pageTitle.contains(needle, ignoreCase = true)) {
            Triple(entry, title, pageTitle)
        } else {
            null
        }
    }
    SettingsHubGroup {
        if (results.isEmpty()) {
            SettingsGroupContent {
                Text(
                    text = stringResource(R.string.settings_search_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            results.forEachIndexed { index, (entry, title, pageTitle) ->
                SettingsClickRow(
                    title = title,
                    subtitle = pageTitle,
                    onClick = { onOpenCategory(entry.category) },
                    showDivider = index != results.lastIndex,
                )
            }
        }
    }
}

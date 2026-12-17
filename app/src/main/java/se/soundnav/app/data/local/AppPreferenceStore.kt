package se.soundnav.app.data.local

import android.content.Context
import android.content.SharedPreferences
import se.soundnav.app.data.network.CastServerUrlPreference

enum class SoundnavAccentColor(val storageValue: String) {
    PINK("pink"),
    BLUE("blue"),
    MINT("mint"),
    ORANGE("orange"),
    LAVENDER("lavender"),
    GREEN("green"),
    RED("red"),
    YELLOW("yellow"),
    TEAL("teal"),
    CORAL("coral"),
    INDIGO("indigo"),
    CYAN("cyan"),
    LIME("lime"),
    WHITE("white"),
    GREY("grey"),
    BLACK("black"),
    ;

    companion object {
        fun fromStorage(value: String?): SoundnavAccentColor {
            // Gold was removed as a near-duplicate of yellow.
            if (value == "gold") return YELLOW
            return entries.firstOrNull { it.storageValue == value } ?: BLUE
        }
    }
}

/** Color used for text/icons drawn on top of the accent background. */
enum class SoundnavOnAccentColor(val storageValue: String) {
    AUTO("auto"),
    BLACK("black"),
    WHITE("white"),
    GREY("grey"),
    ;

    companion object {
        fun fromStorage(value: String?): SoundnavOnAccentColor {
            return entries.firstOrNull { it.storageValue == value } ?: AUTO
        }
    }
}

enum class MiniPlayerStyle(val storageValue: String) {
    FLOATING("floating"),
    ATTACHED("attached"),
    PILL("pill"),
    ;

    companion object {
        fun fromStorage(value: String?): MiniPlayerStyle {
            return entries.firstOrNull { it.storageValue == value } ?: ATTACHED
        }
    }
}

/** Play/pause control background shape in the expanded mini player. */
enum class MiniPlayerPlayButtonStyle(val storageValue: String) {
    SQUARE("square"),
    ROUND("round"),
    TRANSPARENT("transparent"),
    ;

    companion object {
        fun fromStorage(value: String?): MiniPlayerPlayButtonStyle {
            return entries.firstOrNull { it.storageValue == value } ?: SQUARE
        }
    }
}

/** Backdrop / wash color source for mini and full players. */
enum class PlayerColorMode(val storageValue: String) {
    FROM_COVER("from_cover"),
    ACCENT("accent"),
    SOLID("solid"),
    ;

    companion object {
        fun fromStorage(value: String?): PlayerColorMode {
            return entries.firstOrNull { it.storageValue == value } ?: FROM_COVER
        }
    }
}

enum class SoundnavThemeMode(val storageValue: String) {
    SYSTEM("system"),
    DARK("dark"),
    LIGHT("light"),
    AMOLED("amoled"),
    ;

    companion object {
        fun fromStorage(value: String?): SoundnavThemeMode {
            return entries.firstOrNull { it.storageValue == value } ?: DARK
        }
    }
}

class AppPreferenceStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getAccentColor(): SoundnavAccentColor {
        return SoundnavAccentColor.fromStorage(prefs.getString(KEY_ACCENT_COLOR, null))
    }

    fun setAccentColor(color: SoundnavAccentColor) {
        prefs.edit().putString(KEY_ACCENT_COLOR, color.storageValue).apply()
    }

    fun getOnAccentColor(): SoundnavOnAccentColor {
        return SoundnavOnAccentColor.fromStorage(prefs.getString(KEY_ON_ACCENT_COLOR, null))
    }

    fun setOnAccentColor(color: SoundnavOnAccentColor) {
        prefs.edit().putString(KEY_ON_ACCENT_COLOR, color.storageValue).apply()
    }

    fun getThemeMode(): SoundnavThemeMode {
        return SoundnavThemeMode.fromStorage(prefs.getString(KEY_THEME_MODE, null))
    }

    fun setThemeMode(mode: SoundnavThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.storageValue).apply()
    }

    fun getMiniPlayerStyle(): MiniPlayerStyle {
        return MiniPlayerStyle.fromStorage(prefs.getString(KEY_MINI_PLAYER_STYLE, null))
    }

    fun setMiniPlayerStyle(style: MiniPlayerStyle) {
        prefs.edit().putString(KEY_MINI_PLAYER_STYLE, style.storageValue).apply()
    }

    fun getMiniPlayerPlayButtonStyle(): MiniPlayerPlayButtonStyle {
        return MiniPlayerPlayButtonStyle.fromStorage(
            prefs.getString(KEY_MINI_PLAYER_PLAY_BUTTON_STYLE, null),
        )
    }

    fun setMiniPlayerPlayButtonStyle(style: MiniPlayerPlayButtonStyle) {
        prefs.edit().putString(KEY_MINI_PLAYER_PLAY_BUTTON_STYLE, style.storageValue).apply()
    }

    fun getMiniPlayerColorMode(): PlayerColorMode {
        return PlayerColorMode.fromStorage(prefs.getString(KEY_MINI_PLAYER_COLOR_MODE, null))
    }

    fun setMiniPlayerColorMode(mode: PlayerColorMode) {
        prefs.edit().putString(KEY_MINI_PLAYER_COLOR_MODE, mode.storageValue).apply()
    }

    fun getMiniPlayerSolidColor(): SoundnavAccentColor {
        return SoundnavAccentColor.fromStorage(prefs.getString(KEY_MINI_PLAYER_SOLID_COLOR, null))
    }

    fun setMiniPlayerSolidColor(color: SoundnavAccentColor) {
        prefs.edit().putString(KEY_MINI_PLAYER_SOLID_COLOR, color.storageValue).apply()
    }

    fun getFullPlayerColorMode(): PlayerColorMode {
        return PlayerColorMode.fromStorage(prefs.getString(KEY_FULL_PLAYER_COLOR_MODE, null))
    }

    fun setFullPlayerColorMode(mode: PlayerColorMode) {
        prefs.edit().putString(KEY_FULL_PLAYER_COLOR_MODE, mode.storageValue).apply()
    }

    fun getFullPlayerSolidColor(): SoundnavAccentColor {
        return SoundnavAccentColor.fromStorage(prefs.getString(KEY_FULL_PLAYER_SOLID_COLOR, null))
    }

    fun setFullPlayerSolidColor(color: SoundnavAccentColor) {
        prefs.edit().putString(KEY_FULL_PLAYER_SOLID_COLOR, color.storageValue).apply()
    }

    fun isMiniPlayerGestureHintShown(): Boolean {
        return prefs.getBoolean(KEY_MINI_PLAYER_GESTURE_HINT_SHOWN, false)
    }

    fun setMiniPlayerGestureHintShown(shown: Boolean) {
        prefs.edit().putBoolean(KEY_MINI_PLAYER_GESTURE_HINT_SHOWN, shown).apply()
    }

    fun isMusicPullSearchHintShown(): Boolean {
        return prefs.getBoolean(KEY_MUSIC_PULL_SEARCH_HINT_SHOWN, false)
    }

    fun setMusicPullSearchHintShown(shown: Boolean) {
        prefs.edit().putBoolean(KEY_MUSIC_PULL_SEARCH_HINT_SHOWN, shown).apply()
    }

    fun isAudiobooksPullSearchHintShown(): Boolean {
        return prefs.getBoolean(KEY_AUDIOBOOKS_PULL_SEARCH_HINT_SHOWN, false)
    }

    fun setAudiobooksPullSearchHintShown(shown: Boolean) {
        prefs.edit().putBoolean(KEY_AUDIOBOOKS_PULL_SEARCH_HINT_SHOWN, shown).apply()
    }

    fun getCastServerUrlPreference(): CastServerUrlPreference {
        return CastServerUrlPreference.fromStorage(prefs.getString(KEY_CAST_SERVER_URL_PREFERENCE, null))
    }

    fun setCastServerUrlPreference(preference: CastServerUrlPreference) {
        prefs.edit().putString(KEY_CAST_SERVER_URL_PREFERENCE, preference.storageValue).apply()
    }

    fun getScreenOrientationLock(): ScreenOrientationLock {
        return ScreenOrientationLock.fromStorage(prefs.getString(KEY_SCREEN_ORIENTATION, null))
    }

    fun setScreenOrientationLock(lock: ScreenOrientationLock) {
        prefs.edit().putString(KEY_SCREEN_ORIENTATION, lock.storageValue).apply()
    }

    fun getHapticFeedbackLevel(): HapticFeedbackLevel {
        return HapticFeedbackLevel.fromStorage(prefs.getString(KEY_HAPTIC_LEVEL, null))
    }

    fun setHapticFeedbackLevel(level: HapticFeedbackLevel) {
        prefs.edit().putString(KEY_HAPTIC_LEVEL, level.storageValue).apply()
    }

    fun getBottomNavIconPreferences(): BottomNavIconPreferences {
        return BottomNavIconPreferences(
            home = HomeBottomNavIcon.fromStorage(prefs.getString(KEY_NAV_ICON_HOME, null)),
            search = SearchBottomNavIcon.fromStorage(prefs.getString(KEY_NAV_ICON_SEARCH, null)),
            music = MusicBottomNavIcon.fromStorage(prefs.getString(KEY_NAV_ICON_MUSIC, null)),
            audiobooks = AudiobooksBottomNavIcon.fromStorage(
                prefs.getString(KEY_NAV_ICON_AUDIOBOOKS, null),
            ),
            stats = StatsBottomNavIcon.fromStorage(prefs.getString(KEY_NAV_ICON_STATS, null)),
        )
    }

    fun setHomeBottomNavIcon(icon: HomeBottomNavIcon) {
        prefs.edit().putString(KEY_NAV_ICON_HOME, icon.storageValue).apply()
    }

    fun setSearchBottomNavIcon(icon: SearchBottomNavIcon) {
        prefs.edit().putString(KEY_NAV_ICON_SEARCH, icon.storageValue).apply()
    }

    fun setMusicBottomNavIcon(icon: MusicBottomNavIcon) {
        prefs.edit().putString(KEY_NAV_ICON_MUSIC, icon.storageValue).apply()
    }

    fun setAudiobooksBottomNavIcon(icon: AudiobooksBottomNavIcon) {
        prefs.edit().putString(KEY_NAV_ICON_AUDIOBOOKS, icon.storageValue).apply()
    }

    fun setStatsBottomNavIcon(icon: StatsBottomNavIcon) {
        prefs.edit().putString(KEY_NAV_ICON_STATS, icon.storageValue).apply()
    }

    fun getBottomNavTabOrder(): List<BottomNavTabId> {
        return BottomNavTabId.orderFromStorage(prefs.getString(KEY_NAV_TAB_ORDER, null))
    }

    fun setBottomNavTabOrder(order: List<BottomNavTabId>) {
        prefs.edit().putString(KEY_NAV_TAB_ORDER, BottomNavTabId.orderToStorage(order)).apply()
    }

    fun isCompactGenreGridEnabled(): Boolean {
        return prefs.getBoolean(KEY_COMPACT_GENRE_GRID, false)
    }

    fun setCompactGenreGridEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_COMPACT_GENRE_GRID, enabled).apply()
    }

    fun isTransparentBottomNavEnabled(): Boolean {
        return getBottomNavOpacityLevel().isTransparent
    }

    fun getBottomNavOpacityLevel(): BottomNavOpacityLevel {
        val stored = prefs.getString(KEY_BOTTOM_NAV_OPACITY, null)
        if (stored != null) return BottomNavOpacityLevel.fromStorage(stored)
        // Migrate the previous Plus on/off toggle.
        return if (prefs.getBoolean(KEY_TRANSPARENT_BOTTOM_NAV, false)) {
            BottomNavOpacityLevel.MEDIUM
        } else {
            BottomNavOpacityLevel.OFF
        }
    }

    fun setBottomNavOpacityLevel(level: BottomNavOpacityLevel) {
        prefs.edit()
            .putString(KEY_BOTTOM_NAV_OPACITY, level.storageValue)
            .putBoolean(KEY_TRANSPARENT_BOTTOM_NAV, level.isTransparent)
            .apply()
    }

    fun getBottomNavSelectionStyle(): BottomNavSelectionStyle {
        return BottomNavSelectionStyle.fromStorage(
            prefs.getString(KEY_BOTTOM_NAV_SELECTION_STYLE, null),
        )
    }

    fun setBottomNavSelectionStyle(style: BottomNavSelectionStyle) {
        prefs.edit().putString(KEY_BOTTOM_NAV_SELECTION_STYLE, style.storageValue).apply()
    }

    fun getArtworkTreatment(): ArtworkTreatment {
        return ArtworkTreatment.fromStorage(prefs.getString(KEY_ARTWORK_TREATMENT, null))
    }

    fun setArtworkTreatment(treatment: ArtworkTreatment) {
        prefs.edit().putString(KEY_ARTWORK_TREATMENT, treatment.storageValue).apply()
    }

    fun getNowPlayingIndicatorStyle(): NowPlayingIndicatorStyle {
        return NowPlayingIndicatorStyle.fromStorage(
            prefs.getString(KEY_NOW_PLAYING_INDICATOR_STYLE, null),
        )
    }

    fun setNowPlayingIndicatorStyle(style: NowPlayingIndicatorStyle) {
        prefs.edit().putString(KEY_NOW_PLAYING_INDICATOR_STYLE, style.storageValue).apply()
    }

    @Deprecated("Use setBottomNavOpacityLevel", ReplaceWith("setBottomNavOpacityLevel(...)"))
    fun setTransparentBottomNavEnabled(enabled: Boolean) {
        setBottomNavOpacityLevel(
            if (enabled) BottomNavOpacityLevel.MEDIUM else BottomNavOpacityLevel.OFF,
        )
    }

    fun getLibraryDensityLevel(): LibraryDensityLevel {
        return LibraryDensityLevel.fromStorage(prefs.getString(KEY_LIBRARY_DENSITY, null))
    }

    fun setLibraryDensityLevel(level: LibraryDensityLevel) {
        prefs.edit().putString(KEY_LIBRARY_DENSITY, level.storageValue).apply()
    }

    fun getMotionIntensityLevel(): MotionIntensityLevel {
        return MotionIntensityLevel.fromStorage(prefs.getString(KEY_MOTION_INTENSITY, null))
    }

    fun setMotionIntensityLevel(level: MotionIntensityLevel) {
        prefs.edit().putString(KEY_MOTION_INTENSITY, level.storageValue).apply()
    }

    fun isMatchAccentToCoverEnabled(): Boolean {
        return prefs.getBoolean(KEY_MATCH_ACCENT_TO_COVER, false)
    }

    fun setMatchAccentToCoverEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_MATCH_ACCENT_TO_COVER, enabled).apply()
    }

    fun getFullPlayerLookPreset(): FullPlayerLookPreset {
        return FullPlayerLookPreset.fromStorage(prefs.getString(KEY_FULL_PLAYER_LOOK, null))
    }

    fun setFullPlayerLookPreset(preset: FullPlayerLookPreset) {
        prefs.edit().putString(KEY_FULL_PLAYER_LOOK, preset.storageValue).apply()
    }

    fun getCoverCornerStyle(): CoverCornerStyle {
        return CoverCornerStyle.fromStorage(prefs.getString(KEY_COVER_CORNER_STYLE, null))
    }

    fun setCoverCornerStyle(style: CoverCornerStyle) {
        prefs.edit().putString(KEY_COVER_CORNER_STYLE, style.storageValue).apply()
    }

    fun getBottomNavLabelMode(): BottomNavLabelMode {
        return BottomNavLabelMode.fromStorage(prefs.getString(KEY_BOTTOM_NAV_LABEL_MODE, null))
    }

    fun setBottomNavLabelMode(mode: BottomNavLabelMode) {
        prefs.edit().putString(KEY_BOTTOM_NAV_LABEL_MODE, mode.storageValue).apply()
    }

    fun getStatsChartTheme(): StatsChartTheme {
        return StatsChartTheme.fromStorage(prefs.getString(KEY_STATS_CHART_THEME, null))
    }

    fun setStatsChartTheme(theme: StatsChartTheme) {
        prefs.edit().putString(KEY_STATS_CHART_THEME, theme.storageValue).apply()
    }

    fun isNotificationsPermissionPrompted(): Boolean {
        return prefs.getBoolean(KEY_NOTIFICATIONS_PERMISSION_PROMPTED, false)
    }

    fun setNotificationsPermissionPrompted(prompted: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFICATIONS_PERMISSION_PROMPTED, prompted).apply()
    }

    private companion object {
        const val PREFS_NAME = "soundnav_app_prefs"
        const val KEY_ACCENT_COLOR = "accent_color"
        const val KEY_ON_ACCENT_COLOR = "on_accent_color"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_MINI_PLAYER_STYLE = "mini_player_style"
        const val KEY_MINI_PLAYER_PLAY_BUTTON_STYLE = "mini_player_play_button_style"
        const val KEY_MINI_PLAYER_COLOR_MODE = "mini_player_color_mode"
        const val KEY_MINI_PLAYER_SOLID_COLOR = "mini_player_solid_color"
        const val KEY_FULL_PLAYER_COLOR_MODE = "full_player_color_mode"
        const val KEY_FULL_PLAYER_SOLID_COLOR = "full_player_solid_color"
        const val KEY_MINI_PLAYER_GESTURE_HINT_SHOWN = "mini_player_gesture_hint_shown"
        const val KEY_MUSIC_PULL_SEARCH_HINT_SHOWN = "music_pull_search_hint_shown"
        const val KEY_AUDIOBOOKS_PULL_SEARCH_HINT_SHOWN = "audiobooks_pull_search_hint_shown"
        const val KEY_CAST_SERVER_URL_PREFERENCE = "cast_server_url_preference"
        const val KEY_SCREEN_ORIENTATION = "screen_orientation_lock"
        const val KEY_HAPTIC_LEVEL = "haptic_feedback_level"
        const val KEY_NAV_ICON_HOME = "bottom_nav_icon_home"
        const val KEY_NAV_ICON_SEARCH = "bottom_nav_icon_search"
        const val KEY_NAV_ICON_MUSIC = "bottom_nav_icon_music"
        const val KEY_NAV_ICON_AUDIOBOOKS = "bottom_nav_icon_audiobooks"
        const val KEY_NAV_ICON_STATS = "bottom_nav_icon_stats"
        const val KEY_NAV_TAB_ORDER = "bottom_nav_tab_order"
        const val KEY_COMPACT_GENRE_GRID = "compact_genre_grid_enabled"
        const val KEY_TRANSPARENT_BOTTOM_NAV = "transparent_bottom_nav_enabled"
        const val KEY_BOTTOM_NAV_OPACITY = "bottom_nav_opacity_level"
        const val KEY_BOTTOM_NAV_SELECTION_STYLE = "bottom_nav_selection_style"
        const val KEY_ARTWORK_TREATMENT = "artwork_treatment"
        const val KEY_NOW_PLAYING_INDICATOR_STYLE = "now_playing_indicator_style"
        const val KEY_LIBRARY_DENSITY = "library_density_level"
        const val KEY_MOTION_INTENSITY = "motion_intensity_level"
        const val KEY_MATCH_ACCENT_TO_COVER = "match_accent_to_cover"
        const val KEY_FULL_PLAYER_LOOK = "full_player_look_preset"
        const val KEY_COVER_CORNER_STYLE = "cover_corner_style"
        const val KEY_BOTTOM_NAV_LABEL_MODE = "bottom_nav_label_mode"
        const val KEY_STATS_CHART_THEME = "stats_chart_theme"
        const val KEY_NOTIFICATIONS_PERMISSION_PROMPTED = "notifications_permission_prompted"
    }
}

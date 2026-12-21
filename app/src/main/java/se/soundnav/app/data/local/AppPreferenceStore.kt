package se.soundnav.app.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import se.soundnav.app.data.backup.DefaultSettings
import se.soundnav.app.data.backup.PreferenceSnapshots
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
    JOINED("joined"),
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

class AppPreferenceStore internal constructor(
    private val prefs: SharedPreferences,
    private val profilePreferences: PreferenceSnapshots? = null,
    private val defaultSettings: DefaultSettings? = null,
) {
    internal constructor(context: Context, defaultSettings: DefaultSettings) : this(
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
        PreferenceSnapshots { context.applicationContext.getSharedPreferences(it, Context.MODE_PRIVATE) },
        defaultSettings,
    )

    private val mutableAppearanceOptions =
        MutableStateFlow(AppearanceOptions.decode(prefs.getString(KEY_APPEARANCE_OPTIONS, null)))
    val appearanceOptions = mutableAppearanceOptions.asStateFlow()

    fun setAppearanceOptions(options: AppearanceOptions) {
        prefs.edit().putString(KEY_APPEARANCE_OPTIONS, options.encode()).apply()
        mutableAppearanceOptions.value = options
    }

    internal fun randomizeAppearance(
        navigation: RandomNavigation,
        supportsAndroidAccent: Boolean,
        onAccentOptions: (SoundnavAccentColor) -> List<SoundnavOnAccentColor>,
        random: Random = Random.Default,
        currentOptions: AppearanceOptions = appearanceOptions.value,
    ) {
        val options = randomAppearanceOptions(currentOptions, supportsAndroidAccent, random)
        val accent = SoundnavAccentColor.entries.random(random)
        val matchCover = options.accentSource == AccentSource.PALETTE && random.nextBoolean()
        val onAccent = if (options.accentSource == AccentSource.PALETTE && !matchCover) {
            onAccentOptions(accent).random(random)
        } else SoundnavOnAccentColor.AUTO
        val navOpacity = BottomNavOpacityLevel.entries.random(random)

        prefs.edit()
            .putString(KEY_APPEARANCE_OPTIONS, options.encode())
            .putString(KEY_ACCENT_COLOR, accent.storageValue)
            .putString(KEY_ON_ACCENT_COLOR, onAccent.storageValue)
            .putString(KEY_THEME_MODE, SoundnavThemeMode.entries.random(random).storageValue)
            .putString(KEY_MINI_PLAYER_STYLE, MiniPlayerStyle.entries.random(random).storageValue)
            .putBoolean(KEY_MINI_PLAYER_COMPACT, random.nextBoolean())
            .putString(KEY_MINI_PLAYER_PLAY_BUTTON_STYLE, MiniPlayerPlayButtonStyle.entries.random(random).storageValue)
            .putString(KEY_MINI_PLAYER_COLOR_MODE, PlayerColorMode.entries.random(random).storageValue)
            .putString(KEY_MINI_PLAYER_SOLID_COLOR, SoundnavAccentColor.entries.random(random).storageValue)
            .putString(KEY_FULL_PLAYER_COLOR_MODE, PlayerColorMode.entries.random(random).storageValue)
            .putString(KEY_FULL_PLAYER_SOLID_COLOR, SoundnavAccentColor.entries.random(random).storageValue)
            .putString(KEY_FULL_PLAYER_LOOK, FullPlayerLookPreset.entries.random(random).storageValue)
            .putString(KEY_NAV_ICON_HOME, HomeBottomNavIcon.entries.random(random).storageValue)
            .putString(KEY_NAV_ICON_SEARCH, SearchBottomNavIcon.entries.random(random).storageValue)
            .putString(KEY_NAV_ICON_MUSIC, MusicBottomNavIcon.entries.random(random).storageValue)
            .putString(KEY_NAV_ICON_AUDIOBOOKS, AudiobooksBottomNavIcon.entries.random(random).storageValue)
            .putString(KEY_NAV_ICON_STATS, StatsBottomNavIcon.entries.random(random).storageValue)
            .putString(KEY_NAV_TAB_ORDER, BottomNavTabId.orderToStorage(BottomNavTabId.entries.shuffled(random)))
            .putString(KEY_STARTUP_TAB, navigation.startupTab.name)
            .putString(KEY_DEFAULT_HOME_FILTER, navigation.homeFilter.name)
            .putString(KEY_BOTTOM_NAV_OPACITY, navOpacity.storageValue)
            .putBoolean(KEY_TRANSPARENT_BOTTOM_NAV, navOpacity.isTransparent)
            .putString(KEY_BOTTOM_NAV_SELECTION_STYLE, BottomNavSelectionStyle.entries.random(random).storageValue)
            .putString(KEY_BOTTOM_NAV_LABEL_MODE, BottomNavLabelMode.entries.random(random).storageValue)
            .putString(KEY_ARTWORK_TREATMENT, ArtworkTreatment.entries.random(random).storageValue)
            .putString(KEY_NOW_PLAYING_INDICATOR_STYLE, NowPlayingIndicatorStyle.entries.random(random).storageValue)
            .putString(KEY_COVER_CORNER_STYLE, CoverCornerStyle.entries.random(random).storageValue)
            .putString(KEY_LIBRARY_DENSITY, LibraryDensityLevel.entries.random(random).storageValue)
            .putString(KEY_MOTION_INTENSITY, MotionIntensityLevel.entries.random(random).storageValue)
            .putString(KEY_STATS_CHART_THEME, StatsChartTheme.entries.random(random).storageValue)
            .putBoolean(KEY_MATCH_ACCENT_TO_COVER, matchCover)
            .putBoolean(KEY_COMPACT_GENRE_GRID, random.nextBoolean())
            .putBoolean(KEY_GENRE_COVERS, random.nextBoolean())
            .putString(KEY_SEARCH_FIELD_COLOR, SearchFieldColor.entries.random(random).storageValue)
            .putString(KEY_SEARCH_FIELD_SHAPE, SearchFieldShape.entries.random(random).storageValue)
            .putString(KEY_SEARCH_FIELD_SHADOW, SearchFieldShadow.entries.random(random).storageValue)
            .putString(KEY_FILTER_PILL_SHAPE, PillShapeStyle.entries.random(random).storageValue)
            .putString(KEY_FILTER_PILL_FILL, PillFillStyle.entries.random(random).storageValue)
            .apply()

        mutableAppearanceOptions.value = options
    }

    private fun readAppearanceProfiles(): Map<String, Map<String, JsonPrimitive>> {
        val stored = prefs.getString(KEY_APPEARANCE_PROFILES, null) ?: return emptyMap()
        return runCatching { Json.decodeFromString<Map<String, Map<String, JsonPrimitive>>>(stored) }
            .getOrDefault(emptyMap())
    }

    private val defaultAppearanceProfile by lazy {
        defaultSettings?.let { appearanceSnapshot(it.appPreferences) }
    }

    private fun findAppearanceProfile(name: String): Map<String, JsonPrimitive>? =
        readAppearanceProfiles()[name] ?: defaultAppearanceProfile.takeIf { name == DEFAULT_PROFILE_NAME }

    internal fun isBuiltInAppearanceProfile(name: String): Boolean =
        name == DEFAULT_PROFILE_NAME && defaultSettings != null && name !in readAppearanceProfiles()

    private val mutableAppearanceProfileRevision = MutableStateFlow(0)
    internal val appearanceProfileRevision = mutableAppearanceProfileRevision.asStateFlow()

    private val mutableAppearanceProfileSchedule = MutableStateFlow(readAppearanceProfileSchedule())
    val appearanceProfileSchedule = mutableAppearanceProfileSchedule.asStateFlow()

    fun appearanceProfileNames(): List<String> = buildSet {
        if (defaultSettings != null) add(DEFAULT_PROFILE_NAME)
        addAll(readAppearanceProfiles().keys)
    }.sorted()

    fun setAppearanceProfileSchedule(schedule: AppearanceProfileSchedule) {
        val profile = schedule.profileName?.takeIf { findAppearanceProfile(it) != null }
        val normalized = schedule.copy(
            profileName = profile,
            enabled = schedule.enabled && profile != null,
            startMinutes = schedule.startMinutes.coerceIn(0, 1439),
            endMinutes = schedule.endMinutes.coerceIn(0, 1439),
        )
        prefs.edit().writeAppearanceProfileSchedule(normalized).apply()
        mutableAppearanceProfileSchedule.value = normalized
    }

    private fun readAppearanceProfileSchedule(): AppearanceProfileSchedule {
        val defaults = AppearanceProfileSchedule()
        val profile = prefs.getString(KEY_SCHEDULED_PROFILE, null)?.takeIf { findAppearanceProfile(it) != null }
        return AppearanceProfileSchedule(
            profileName = profile,
            enabled = profile != null && prefs.getBoolean(KEY_APPEARANCE_SCHEDULE_ENABLED, false),
            startMinutes = prefs.getInt(KEY_APPEARANCE_SCHEDULE_START, defaults.startMinutes).coerceIn(0, 1439),
            endMinutes = prefs.getInt(KEY_APPEARANCE_SCHEDULE_END, defaults.endMinutes).coerceIn(0, 1439),
        )
    }

    private fun SharedPreferences.Editor.writeAppearanceProfileSchedule(value: AppearanceProfileSchedule) =
        putString(KEY_SCHEDULED_PROFILE, value.profileName)
            .putBoolean(KEY_APPEARANCE_SCHEDULE_ENABLED, value.enabled)
            .putInt(KEY_APPEARANCE_SCHEDULE_START, value.startMinutes)
            .putInt(KEY_APPEARANCE_SCHEDULE_END, value.endMinutes)

    internal fun scheduledAppearance(name: String): ScheduledAppearance? {
        val snapshot = findAppearanceProfile(name) ?: return null
        val profilePreferences = object : SharedPreferences by prefs {
            override fun getString(key: String, defValue: String?): String? =
                if (key in appearanceKeys) snapshot[key]?.takeIf { it.isString }?.content ?: defValue
                else prefs.getString(key, defValue)

            override fun getBoolean(key: String, defValue: Boolean): Boolean =
                if (key in appearanceKeys) snapshot[key]?.takeUnless { it.isString }?.booleanOrNull ?: defValue
                else prefs.getBoolean(key, defValue)
        }
        return ScheduledAppearance(AppPreferenceStore(profilePreferences))
    }

    private fun appearanceSnapshot(values: Map<String, *>): Map<String, JsonPrimitive> = buildMap {
        for (key in appearanceKeys) {
            when (val value = values[key]) {
                is String -> put(key, JsonPrimitive(value))
                is Boolean -> put(key, JsonPrimitive(value))
            }
        }
    }

    fun saveAppearanceProfile(name: String) {
        if (isBuiltInAppearanceProfile(name)) return
        val snapshot = appearanceSnapshot(prefs.all)
        val settings = profilePreferences?.capture(profile = true)
        val profile = if (settings == null) snapshot else {
            // Keep the original appearance keys readable by the scheduler and by older app versions.
            snapshot + (PROFILE_SETTINGS to JsonPrimitive(settings.toString()))
        }
        writeAppearanceProfiles(readAppearanceProfiles() + (name to profile))
    }

    internal fun profileIncludesSettings(name: String): Boolean =
        isBuiltInAppearanceProfile(name) ||
            (profilePreferences != null && readAppearanceProfiles()[name]?.containsKey(PROFILE_SETTINGS) == true)

    fun applyAppearanceProfile(name: String): Boolean {
        if (defaultSettings != null && isBuiltInAppearanceProfile(name)) {
            defaultSettings.apply()
        } else {
            val snapshot = readAppearanceProfiles()[name] ?: return false
            val settings = snapshot[PROFILE_SETTINGS]
            if (settings != null && profilePreferences != null) {
                val encoded = Json.decodeFromString<JsonObject>(settings.content)
                val decoded = profilePreferences.decode(encoded, profile = true)
                profilePreferences.restore(decoded, profile = true)
            } else {
                applyAppearanceSnapshot(snapshot)
            }
        }
        reloadAppearanceOptions()
        return true
    }

    internal fun resetAppearance() {
        val snapshot = defaultAppearanceProfile ?: return
        applyAppearanceSnapshot(snapshot)
        reloadAppearanceOptions()
    }

    private fun reloadAppearanceOptions() {
        mutableAppearanceOptions.value = AppearanceOptions.decode(prefs.getString(KEY_APPEARANCE_OPTIONS, null))
    }

    private fun applyAppearanceSnapshot(snapshot: Map<String, JsonPrimitive>) {
        val editor = prefs.edit()
        for (key in appearanceKeys) {
            val value = snapshot[key]
            if (key in appearanceBooleanKeys) {
                val boolean = value?.takeUnless { it.isString }?.booleanOrNull
                if (boolean != null) editor.putBoolean(key, boolean) else editor.remove(key)
            } else {
                if (value?.isString == true) editor.putString(key, value.content) else editor.remove(key)
            }
        }
        editor.apply()
    }

    fun deleteAppearanceProfile(name: String) {
        if (isBuiltInAppearanceProfile(name)) return
        writeAppearanceProfiles(readAppearanceProfiles() - name)
    }

    private fun writeAppearanceProfiles(profiles: Map<String, Map<String, JsonPrimitive>>) {
        val schedule = appearanceProfileSchedule.value
        val editor = prefs.edit().putString(KEY_APPEARANCE_PROFILES, Json.encodeToString(profiles))
        val scheduledProfileExists = schedule.profileName in profiles ||
            (defaultSettings != null && schedule.profileName == DEFAULT_PROFILE_NAME)
        if (schedule.profileName != null && !scheduledProfileExists) {
            val cleared = schedule.copy(profileName = null, enabled = false)
            editor.writeAppearanceProfileSchedule(cleared).apply()
            mutableAppearanceProfileSchedule.value = cleared
        } else {
            editor.apply()
        }
        mutableAppearanceProfileRevision.value++
    }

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

    fun getSearchFieldStyle(): SearchFieldStyle = SearchFieldStyle(
        color = SearchFieldColor.fromStorage(prefs.getString(KEY_SEARCH_FIELD_COLOR, null)),
        shape = SearchFieldShape.fromStorage(prefs.getString(KEY_SEARCH_FIELD_SHAPE, null)),
        shadow = SearchFieldShadow.fromStorage(prefs.getString(KEY_SEARCH_FIELD_SHADOW, null)),
    )

    fun setSearchFieldStyle(style: SearchFieldStyle) {
        prefs.edit()
            .putString(KEY_SEARCH_FIELD_COLOR, style.color.storageValue)
            .putString(KEY_SEARCH_FIELD_SHAPE, style.shape.storageValue)
            .putString(KEY_SEARCH_FIELD_SHADOW, style.shadow.storageValue)
            .apply()
    }

    fun getFilterPillStyle(): FilterPillStyle = FilterPillStyle(
        shape = PillShapeStyle.fromStorage(prefs.getString(KEY_FILTER_PILL_SHAPE, null)),
        fill = PillFillStyle.fromStorage(prefs.getString(KEY_FILTER_PILL_FILL, null)),
    )

    fun setFilterPillStyle(style: FilterPillStyle) {
        prefs.edit()
            .putString(KEY_FILTER_PILL_SHAPE, style.shape.storageValue)
            .putString(KEY_FILTER_PILL_FILL, style.fill.storageValue)
            .apply()
    }

    fun isGenreCoversEnabled(): Boolean = prefs.getBoolean(KEY_GENRE_COVERS, false)

    fun setGenreCoversEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GENRE_COVERS, enabled).apply()
    }

    fun isMiniPlayerCompact(): Boolean = prefs.getBoolean(KEY_MINI_PLAYER_COMPACT, false)

    fun setMiniPlayerCompact(compact: Boolean) {
        prefs.edit().putBoolean(KEY_MINI_PLAYER_COMPACT, compact).apply()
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

    fun getStartupTab(): StartupTab =
        StartupTab.entries.firstOrNull { it.name == prefs.getString(KEY_STARTUP_TAB, null) } ?: StartupTab.Home

    fun setStartupTab(tab: StartupTab) {
        prefs.edit().putString(KEY_STARTUP_TAB, tab.name).apply()
    }

    fun getLastBottomTab(): BottomNavTabId? = BottomNavTabId.fromStorage(prefs.getString(KEY_LAST_TAB, null))

    fun setLastBottomTab(tab: BottomNavTabId) {
        prefs.edit().putString(KEY_LAST_TAB, tab.storageValue).apply()
    }

    fun getDefaultHomeFilter(): HomeContentFilter =
        HomeContentFilter.entries.firstOrNull { it.name == prefs.getString(KEY_DEFAULT_HOME_FILTER, null) }
            ?: HomeContentFilter.All

    fun setDefaultHomeFilter(filter: HomeContentFilter) {
        prefs.edit().putString(KEY_DEFAULT_HOME_FILTER, filter.name).apply()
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
        const val KEY_MINI_PLAYER_COMPACT = "mini_player_compact"
        const val KEY_GENRE_COVERS = "genre_covers_enabled"
        const val KEY_SEARCH_FIELD_COLOR = "search_field_color"
        const val KEY_SEARCH_FIELD_SHAPE = "search_field_shape"
        const val KEY_SEARCH_FIELD_SHADOW = "search_field_shadow"
        const val KEY_FILTER_PILL_SHAPE = "filter_pill_shape"
        const val KEY_FILTER_PILL_FILL = "filter_pill_fill"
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
        const val KEY_STARTUP_TAB = "startup_tab"
        const val KEY_LAST_TAB = "last_bottom_tab"
        const val KEY_DEFAULT_HOME_FILTER = "default_home_filter"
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
        const val KEY_APPEARANCE_OPTIONS = "appearance_options"
        const val KEY_SCHEDULED_PROFILE = "scheduled_appearance_profile"
        const val KEY_APPEARANCE_SCHEDULE_ENABLED = "appearance_schedule_enabled"
        const val KEY_APPEARANCE_SCHEDULE_START = "appearance_schedule_start"
        const val KEY_APPEARANCE_SCHEDULE_END = "appearance_schedule_end"
        const val KEY_APPEARANCE_PROFILES = "appearance_profiles"
        const val PROFILE_SETTINGS = "settings_snapshot"
        const val DEFAULT_PROFILE_NAME = "Default"
        const val KEY_NOTIFICATIONS_PERMISSION_PROMPTED = "notifications_permission_prompted"

        val appearanceBooleanKeys = setOf(
            KEY_COMPACT_GENRE_GRID, KEY_TRANSPARENT_BOTTOM_NAV, KEY_MATCH_ACCENT_TO_COVER,
            KEY_MINI_PLAYER_COMPACT, KEY_GENRE_COVERS,
        )
        val appearanceKeys = appearanceBooleanKeys + setOf(
            KEY_ACCENT_COLOR, KEY_ON_ACCENT_COLOR, KEY_THEME_MODE,
            KEY_MINI_PLAYER_STYLE, KEY_MINI_PLAYER_PLAY_BUTTON_STYLE,
            KEY_MINI_PLAYER_COLOR_MODE, KEY_MINI_PLAYER_SOLID_COLOR,
            KEY_FULL_PLAYER_COLOR_MODE, KEY_FULL_PLAYER_SOLID_COLOR, KEY_FULL_PLAYER_LOOK,
            KEY_NAV_ICON_HOME, KEY_NAV_ICON_SEARCH, KEY_NAV_ICON_MUSIC, KEY_NAV_ICON_AUDIOBOOKS,
            KEY_NAV_ICON_STATS, KEY_NAV_TAB_ORDER, KEY_BOTTOM_NAV_OPACITY,
            KEY_BOTTOM_NAV_SELECTION_STYLE, KEY_BOTTOM_NAV_LABEL_MODE,
            KEY_ARTWORK_TREATMENT, KEY_NOW_PLAYING_INDICATOR_STYLE, KEY_COVER_CORNER_STYLE,
            KEY_LIBRARY_DENSITY, KEY_MOTION_INTENSITY, KEY_STATS_CHART_THEME,
            KEY_APPEARANCE_OPTIONS,
            KEY_SEARCH_FIELD_COLOR, KEY_SEARCH_FIELD_SHAPE, KEY_SEARCH_FIELD_SHADOW,
            KEY_FILTER_PILL_SHAPE, KEY_FILTER_PILL_FILL,
        )
    }
}

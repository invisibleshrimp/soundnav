package se.soundnav.app.data.local

data class AppearanceProfileSchedule(
    val profileName: String? = null,
    val enabled: Boolean = false,
    val startMinutes: Int = 22 * 60,
    val endMinutes: Int = 7 * 60,
) {
    internal fun activeProfileAt(minutes: Int): String? {
        if (!enabled || profileName == null || startMinutes == endMinutes) return null
        val inWindow = if (startMinutes < endMinutes) {
            minutes in startMinutes until endMinutes
        } else {
            minutes >= startMinutes || minutes < endMinutes
        }
        return profileName.takeIf { inWindow }
    }
}

/** Read-only appearance values used while a saved profile is scheduled. */
internal data class ScheduledAppearance(
    val options: AppearanceOptions,
    val accentColor: SoundnavAccentColor,
    val onAccentColor: SoundnavOnAccentColor,
    val themeMode: SoundnavThemeMode,
    val bottomNavOpacity: BottomNavOpacityLevel,
    val bottomNavSelectionStyle: BottomNavSelectionStyle,
    val artworkTreatment: ArtworkTreatment,
    val nowPlayingIndicatorStyle: NowPlayingIndicatorStyle,
    val libraryDensity: LibraryDensityLevel,
    val motionIntensity: MotionIntensityLevel,
    val coverCornerStyle: CoverCornerStyle,
    val fullPlayerLook: FullPlayerLookPreset,
    val miniPlayerColorMode: PlayerColorMode,
    val miniPlayerSolidColor: SoundnavAccentColor,
    val miniPlayerPlayButtonStyle: MiniPlayerPlayButtonStyle,
    val fullPlayerColorMode: PlayerColorMode,
    val fullPlayerSolidColor: SoundnavAccentColor,
    val statsChartTheme: StatsChartTheme,
    val matchAccentToCover: Boolean,
    val miniPlayerStyle: MiniPlayerStyle,
    val miniPlayerCompact: Boolean,
    val bottomNavIcons: BottomNavIconPreferences,
    val bottomNavTabOrder: List<BottomNavTabId>,
    val bottomNavLabelMode: BottomNavLabelMode,
    val compactGenreGridEnabled: Boolean,
    val genreCoversEnabled: Boolean,
    val searchFieldStyle: SearchFieldStyle,
    val filterPillStyle: FilterPillStyle,
) {
    constructor(settings: AppPreferenceStore) : this(
        options = settings.appearanceOptions.value,
        accentColor = settings.getAccentColor(),
        onAccentColor = settings.getOnAccentColor(),
        themeMode = settings.getThemeMode(),
        bottomNavOpacity = settings.getBottomNavOpacityLevel(),
        bottomNavSelectionStyle = settings.getBottomNavSelectionStyle(),
        artworkTreatment = settings.getArtworkTreatment(),
        nowPlayingIndicatorStyle = settings.getNowPlayingIndicatorStyle(),
        libraryDensity = settings.getLibraryDensityLevel(),
        motionIntensity = settings.getMotionIntensityLevel(),
        coverCornerStyle = settings.getCoverCornerStyle(),
        fullPlayerLook = settings.getFullPlayerLookPreset(),
        miniPlayerColorMode = settings.getMiniPlayerColorMode(),
        miniPlayerSolidColor = settings.getMiniPlayerSolidColor(),
        miniPlayerPlayButtonStyle = settings.getMiniPlayerPlayButtonStyle(),
        fullPlayerColorMode = settings.getFullPlayerColorMode(),
        fullPlayerSolidColor = settings.getFullPlayerSolidColor(),
        statsChartTheme = settings.getStatsChartTheme(),
        matchAccentToCover = settings.isMatchAccentToCoverEnabled(),
        miniPlayerStyle = settings.getMiniPlayerStyle(),
        miniPlayerCompact = settings.isMiniPlayerCompact(),
        bottomNavIcons = settings.getBottomNavIconPreferences(),
        bottomNavTabOrder = settings.getBottomNavTabOrder(),
        bottomNavLabelMode = settings.getBottomNavLabelMode(),
        compactGenreGridEnabled = settings.isCompactGenreGridEnabled(),
        genreCoversEnabled = settings.isGenreCoversEnabled(),
        searchFieldStyle = settings.getSearchFieldStyle(),
        filterPillStyle = settings.getFilterPillStyle(),
    )
}

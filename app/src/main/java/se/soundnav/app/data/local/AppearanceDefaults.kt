package se.soundnav.app.data.local

/** Default appearance values, used by Settings → Appearance → Reset to defaults. */
object AppearanceDefaults {

    val ACCENT_COLOR = SoundnavAccentColor.BLUE
    val MINI_PLAYER_STYLE = MiniPlayerStyle.ATTACHED
    val MINI_PLAYER_PLAY_BUTTON_STYLE = MiniPlayerPlayButtonStyle.SQUARE
    val PLAYER_COLOR_MODE = PlayerColorMode.FROM_COVER

    fun bottomNavIconPreferences(): BottomNavIconPreferences =
        BottomNavIconPreferences(
            home = HomeBottomNavIcon.Home,
            search = SearchBottomNavIcon.ManageSearch,
            music = MusicBottomNavIcon.MusicNote,
            audiobooks = AudiobooksBottomNavIcon.AutoStories,
            stats = StatsBottomNavIcon.Insights,
        )

    fun reset(appPreferenceStore: AppPreferenceStore) {
        val icons = bottomNavIconPreferences()
        with(appPreferenceStore) {
            setAppearanceOptions(AppearanceOptions())
            setAccentColor(ACCENT_COLOR)
            setOnAccentColor(SoundnavOnAccentColor.AUTO)
            setMiniPlayerStyle(MINI_PLAYER_STYLE)
            setMiniPlayerCompact(false)
            setGenreCoversEnabled(false)
            setSearchFieldStyle(SearchFieldStyle())
            setFilterPillStyle(FilterPillStyle())
            setMiniPlayerPlayButtonStyle(MINI_PLAYER_PLAY_BUTTON_STYLE)
            setHomeBottomNavIcon(icons.home)
            setSearchBottomNavIcon(icons.search)
            setMusicBottomNavIcon(icons.music)
            setAudiobooksBottomNavIcon(icons.audiobooks)
            setStatsBottomNavIcon(icons.stats)
            setBottomNavTabOrder(BottomNavTabId.DEFAULT_ORDER)
            setCompactGenreGridEnabled(false)
            setBottomNavOpacityLevel(BottomNavOpacityLevel.OFF)
            setLibraryDensityLevel(LibraryDensityLevel.DEFAULT)
            setMotionIntensityLevel(MotionIntensityLevel.NORMAL)
            setMatchAccentToCoverEnabled(false)
            setFullPlayerLookPreset(FullPlayerLookPreset.DEFAULT)
            setMiniPlayerColorMode(PLAYER_COLOR_MODE)
            setFullPlayerColorMode(PLAYER_COLOR_MODE)
            setCoverCornerStyle(CoverCornerStyle.SOFT)
            setBottomNavSelectionStyle(BottomNavSelectionStyle.ICON_TINT)
            setArtworkTreatment(ArtworkTreatment.FLAT)
            setNowPlayingIndicatorStyle(NowPlayingIndicatorStyle.ANIMATED_BARS)
            setBottomNavLabelMode(BottomNavLabelMode.LABELS)
            setStatsChartTheme(StatsChartTheme.ACCENT)
            setMiniPlayerSolidColor(ACCENT_COLOR)
            setFullPlayerSolidColor(ACCENT_COLOR)
        }
    }
}

package se.soundnav.app.data.local

import kotlin.random.Random

internal data class RandomNavigation(
    val musicVisible: Boolean,
    val audiobooksVisible: Boolean,
    val statsVisible: Boolean,
    val startupTab: StartupTab,
    val homeFilter: HomeContentFilter,
) {
    companion object {
        fun create(hasMusic: Boolean, hasAudiobooks: Boolean, random: Random): RandomNavigation {
            // Keep at least one of the connected libraries accessible in the bottom bar.
            val bothConnected = hasMusic && hasAudiobooks
            val hide = if (bothConnected) random.nextInt(3) else 0
            val musicVisible = hasMusic && hide != 1
            val audiobooksVisible = hasAudiobooks && hide != 2
            val statsVisible = random.nextBoolean()
            val startupOptions = buildList {
                add(StartupTab.Home)
                add(StartupTab.LastUsed)
                if (musicVisible) add(StartupTab.Music)
                if (audiobooksVisible) add(StartupTab.Audiobooks)
            }
            return RandomNavigation(
                musicVisible = musicVisible,
                audiobooksVisible = audiobooksVisible,
                statsVisible = statsVisible,
                startupTab = startupOptions.random(random),
                homeFilter = if (bothConnected) HomeContentFilter.entries.random(random) else HomeContentFilter.All,
            )
        }
    }
}

internal fun randomAppearanceOptions(
    currentFont: AppFont,
    supportsAndroidAccent: Boolean,
    random: Random,
): AppearanceOptions {
    val accentSources = AccentSource.entries.filter { supportsAndroidAccent || it != AccentSource.ANDROID }
    val densities = LibraryDensityLevel.entries + null
    fun shortcuts(isAudiobook: Boolean): List<String> {
        val available = PlayerShortcut.defaults(isAudiobook)
        return available.shuffled(random).take(random.nextInt(1, available.size + 1)).map(PlayerShortcut::name)
    }

    return AppearanceOptions(
        textSizePercent = AppearanceOptions.textSizes.random(random),
        highContrast = random.nextBoolean(),
        accentSource = accentSources.random(random),
        customAccent = random.nextInt(0x1000000).toString(16).padStart(6, '0').uppercase(),
        backdrop = PlayerBackdrop.entries.random(random),
        musicPlayerLayout = listOf(PlayerLayout.STANDARD, PlayerLayout.LARGE_ARTWORK).random(random),
        audiobookPlayerLayout = listOf(PlayerLayout.STANDARD, PlayerLayout.CHAPTER_FOCUS).random(random),
        musicDensity = densities.random(random),
        audiobookDensity = densities.random(random),
        font = AppFont.entries.filterNot { it == currentFont }.random(random),
        bottomNavHeight = BottomNavHeight.entries.random(random),
        bottomNavColor = (SoundnavAccentColor.entries + null).random(random),
        homeColorBackdrop = random.nextBoolean(),
        homeBackdropStyle = HomeBackdropStyle.entries.random(random),
        menuIconShape = MenuIconShape.entries.random(random),
        menuIconColor = MenuIconColor.entries.random(random),
        menuIconSize = MenuIconSize.entries.random(random),
        menuRowSpacing = MenuRowSpacing.entries.random(random),
        menuCorners = MenuCorners.entries.random(random),
        menuShowSubtitles = random.nextBoolean(),
        menuDividers = random.nextBoolean(),
        menuDragHandle = random.nextBoolean(),
        menuScrim = MenuScrim.entries.random(random),
        audiobookProgressStyle = AudiobookProgressStyle.entries.random(random),
        audiobookProgressColor = AudiobookProgressColor.entries.random(random),
        nowPlayingIndicatorBackground = random.nextBoolean(),
        musicPlayerShortcuts = shortcuts(isAudiobook = false),
        audiobookPlayerShortcuts = shortcuts(isAudiobook = true),
        musicPlayerTimeDisplay = PlayerTimeDisplay.options(isAudiobook = false).random(random),
        audiobookPlayerTimeDisplay = PlayerTimeDisplay.options(isAudiobook = true).random(random),
    )
}

internal fun randomHomeSections(
    sections: List<HomeSectionEntry>,
    random: Random,
): List<HomeSectionEntry> {
    val shuffled = sections.shuffled(random).map { section ->
        if (section.id == HomeSectionId.ContinueListening) {
            section.copy(visible = random.nextBoolean())
        } else {
            section.copy(
                visible = random.nextBoolean(),
                layout = HomeSectionLayout.entries.random(random),
                itemLimit = (HomeSectionEntry.itemLimits + null).random(random),
            )
        }
    }.toMutableList()

    // Pinned entries can belong to another account. Keep a regular section visible for each library.
    for (isAudiobook in listOf(false, true)) {
        val regular = shuffled.indices.filter { index ->
            val id = shuffled[index].id
            !id.isPin && id.isAudiobookSection == isAudiobook
        }
        if (regular.isNotEmpty() && regular.none { shuffled[it].visible }) {
            val index = regular.random(random)
            shuffled[index] = shuffled[index].copy(visible = true)
        }
    }
    return shuffled
}

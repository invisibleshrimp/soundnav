package se.soundnav.app.data.local

import se.soundnav.app.R

enum class StartupTab(val labelRes: Int, private val tab: BottomNavTabId?) {
    Home(R.string.nav_home, BottomNavTabId.Home),
    Music(R.string.nav_music, BottomNavTabId.Music),
    Audiobooks(R.string.nav_audiobooks, BottomNavTabId.Audiobooks),
    LastUsed(R.string.settings_startup_last_tab, null),
    ;

    internal fun resolve(
        lastTab: BottomNavTabId?,
        musicVisible: Boolean,
        audiobooksVisible: Boolean,
        statsVisible: Boolean,
    ): BottomNavTabId {
        return when (val requested = tab ?: lastTab ?: BottomNavTabId.Home) {
            BottomNavTabId.Music -> requested.takeIf { musicVisible } ?: BottomNavTabId.Home
            BottomNavTabId.Audiobooks -> requested.takeIf { audiobooksVisible } ?: BottomNavTabId.Home
            BottomNavTabId.Stats -> requested.takeIf { statsVisible } ?: BottomNavTabId.Home
            BottomNavTabId.Home, BottomNavTabId.Search -> requested
        }
    }
}

enum class HomeContentFilter(val labelRes: Int) {
    All(R.string.library_source_all),
    Music(R.string.settings_title_music),
    Audiobooks(R.string.settings_title_audiobooks),
}

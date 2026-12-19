package se.soundnav.app.data.local

import org.junit.Assert.assertEquals
import org.junit.Test
import se.soundnav.app.testing.MemoryPreferences

class StartNavigationTest {
    @Test
    fun fallsBackToHomeWhenTheRequestedTabIsHidden() {
        assertEquals(BottomNavTabId.Home, StartupTab.Music.resolve(null, false, true, true))
        assertEquals(BottomNavTabId.Audiobooks, StartupTab.LastUsed.resolve(BottomNavTabId.Audiobooks, true, true, false))
        assertEquals(BottomNavTabId.Home, StartupTab.LastUsed.resolve(BottomNavTabId.Stats, true, true, false))
        assertEquals(BottomNavTabId.Search, StartupTab.LastUsed.resolve(BottomNavTabId.Search, false, false, false))
    }

    @Test
    fun defaultsAndLastUsedTabAreStoredIndependently() {
        val prefs = MemoryPreferences()
        val store = AppPreferenceStore(prefs)
        assertEquals(StartupTab.Home, store.getStartupTab())
        assertEquals(HomeContentFilter.All, store.getDefaultHomeFilter())
        store.setStartupTab(StartupTab.LastUsed)
        store.setDefaultHomeFilter(HomeContentFilter.Audiobooks)
        store.setLastBottomTab(BottomNavTabId.Music)

        val restored = AppPreferenceStore(prefs)
        assertEquals(StartupTab.LastUsed, restored.getStartupTab())
        assertEquals(HomeContentFilter.Audiobooks, restored.getDefaultHomeFilter())
        assertEquals(BottomNavTabId.Music, restored.getLastBottomTab())
    }
}

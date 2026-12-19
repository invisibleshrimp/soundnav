package se.soundnav.app.data.local

import org.junit.Assert.assertEquals
import org.junit.Test
import se.soundnav.app.testing.MemoryPreferences

class LibraryPresentationPreferencesTest {
    @Test
    fun perTypeChoicesPreserveTheSharedSettingsAndRemainIndependent() {
        val prefs = MemoryPreferences()
        val state = LibraryPresentationPreferences(prefs, "view", "sort")
        state.setViewMode(null, LibraryViewMode.LIST)
        state.setSortOrder(null, LibrarySortOrder.YEAR)
        state.setPerType(true)

        assertEquals(LibrarySortOrder.YEAR, state.sortOrder("albums"))
        state.setViewMode("albums", LibraryViewMode.COVERS)
        state.setSortOrder("songs", LibrarySortOrder.NAME)

        val restored = LibraryPresentationPreferences(prefs, "view", "sort")
        assertEquals(LibraryViewMode.COVERS, restored.viewMode("albums"))
        assertEquals(LibraryViewMode.LIST, restored.viewMode("songs"))
        assertEquals(LibrarySortOrder.NAME, restored.sortOrder("songs"))
        assertEquals(LibrarySortOrder.YEAR, restored.sortOrder("albums"))
        restored.setPerType(false)
        assertEquals(LibraryViewMode.LIST, restored.viewMode("albums"))
        assertEquals(LibrarySortOrder.YEAR, restored.sortOrder("songs"))
    }
}

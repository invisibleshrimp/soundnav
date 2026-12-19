package se.soundnav.app.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import se.soundnav.app.testing.MemoryPreferences

class SavedNotificationsStoreTest {
    @Test
    fun loadsLegacyHistoryWithoutMarkingOldAlertsAsNew() {
        val prefs = MemoryPreferences()
        prefs.edit().putString("items_json", """
            [{"id":"old","kind":"Book","creatorName":"Author","releaseTitle":"Book",
            "title":"New book","body":"A new book","createdAtEpochMs":1000}]
        """.trimIndent()).apply()

        val item = SavedNotificationsStore(prefs).items.value.single()

        assertEquals(SavedNotificationKind.Book, item.kind)
        assertEquals("Book", item.releaseTitle)
        assertFalse(item.isUnread)
    }

    @Test
    fun markingVisibleAlertsDoesNotMarkNewArrivalsAndSurvivesRestart() {
        val prefs = MemoryPreferences()
        val store = SavedNotificationsStore(prefs)
        store.addAlbum("Artist", "Album", "New album", "", createdAtEpochMs = 1000)
        val visibleIds = store.items.value.mapTo(mutableSetOf()) { it.id }

        store.addBook("Author", "Book", "New book", "", createdAtEpochMs = 2000)
        store.markSeen(visibleIds)

        val items = SavedNotificationsStore(prefs).items.value
        assertEquals(listOf(SavedNotificationKind.Book, SavedNotificationKind.Album), items.map { it.kind })
        assertEquals(listOf(true, false), items.map { it.isUnread })
    }

    @Test
    fun deletingUnreadAlertsClearsTheirBadgeStateWithoutDeletingOtherAlerts() {
        val prefs = MemoryPreferences()
        val store = SavedNotificationsStore(prefs)
        store.addAlbum("Artist", "Album", "New album", "")
        store.markSeen(setOf(store.items.value.single().id))
        store.addBook("Author", "Book", "New book", "")

        store.remove(store.items.value.first().id)

        assertEquals("Album", store.items.value.single().releaseTitle)
        assertFalse(store.items.value.any { it.isUnread })
        store.clear()
        assertTrue(SavedNotificationsStore(prefs).items.value.isEmpty())
    }
}

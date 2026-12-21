package se.soundnav.app.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import se.soundnav.app.testing.MemoryPreferences

class AppearanceProfileScheduleTest {
    @Test
    fun scheduleUsesInclusiveStartAndExclusiveEndAcrossMidnight() {
        val schedule = AppearanceProfileSchedule(profileName = "Night", enabled = true)

        assertNull(schedule.activeProfileAt(21 * 60 + 59))
        assertEquals("Night", schedule.activeProfileAt(22 * 60))
        assertEquals("Night", schedule.activeProfileAt(0))
        assertEquals("Night", schedule.activeProfileAt(6 * 60 + 59))
        assertNull(schedule.activeProfileAt(7 * 60))
    }

    @Test
    fun scheduleSupportsSameDayAndTreatsEqualTimesAsInactive() {
        val schedule = AppearanceProfileSchedule("Day", true, 8 * 60, 16 * 60)
        assertNull(schedule.activeProfileAt(7 * 60))
        assertEquals("Day", schedule.activeProfileAt(8 * 60))
        assertNull(schedule.activeProfileAt(16 * 60))
        assertNull(schedule.copy(endMinutes = schedule.startMinutes).activeProfileAt(8 * 60))
        assertNull(schedule.copy(enabled = false).activeProfileAt(8 * 60))
    }

    @Test
    fun scheduledAppearanceUsesTheSavedProfileWithoutOverwritingManualValues() {
        val prefs = MemoryPreferences()
        val store = AppPreferenceStore(prefs)
        store.setAppearanceOptions(AppearanceOptions(textSizePercent = 130))
        store.setThemeMode(SoundnavThemeMode.AMOLED)
        store.setMiniPlayerCompact(true)
        store.saveAppearanceProfile("Night")

        store.setAppearanceOptions(AppearanceOptions(textSizePercent = 115))
        store.setThemeMode(SoundnavThemeMode.LIGHT)
        store.setMiniPlayerCompact(false)
        val schedule = AppearanceProfileSchedule("Night", true, 22 * 60 + 35, 7 * 60 + 15)
        store.setAppearanceProfileSchedule(schedule)

        val restored = AppPreferenceStore(prefs)
        assertEquals(schedule, restored.appearanceProfileSchedule.value)
        val activeName = checkNotNull(restored.appearanceProfileSchedule.value.activeProfileAt(23 * 60))
        val profile = checkNotNull(restored.scheduledAppearance(activeName))
        assertEquals(SoundnavThemeMode.AMOLED, profile.themeMode)
        assertEquals(130, profile.options.textSizePercent)
        assertEquals(true, profile.miniPlayerCompact)
        assertEquals(SoundnavThemeMode.LIGHT, restored.getThemeMode())
        assertEquals(115, restored.appearanceOptions.value.textSizePercent)
        assertFalse(restored.isMiniPlayerCompact())

        restored.deleteAppearanceProfile("Night")
        assertFalse(restored.appearanceProfileSchedule.value.enabled)
        assertNull(AppPreferenceStore(prefs).appearanceProfileSchedule.value.profileName)
        assertEquals(SoundnavThemeMode.LIGHT, restored.getThemeMode())
    }

    @Test
    fun joinedMiniPlayerAndBottomNavAppearanceAreStoredWithTheProfile() {
        val prefs = MemoryPreferences()
        val store = AppPreferenceStore(prefs)
        store.setAppearanceOptions(
            AppearanceOptions(bottomNavColor = SoundnavAccentColor.TEAL, bottomNavBlur = true),
        )
        store.setMiniPlayerStyle(MiniPlayerStyle.JOINED)
        store.saveAppearanceProfile("Joined")

        val restored = AppPreferenceStore(prefs)
        assertEquals(MiniPlayerStyle.JOINED, restored.getMiniPlayerStyle())
        assertEquals(SoundnavAccentColor.TEAL, restored.appearanceOptions.value.bottomNavColor)
        assertTrue(restored.appearanceOptions.value.bottomNavBlur)
        restored.setMiniPlayerStyle(MiniPlayerStyle.ATTACHED)
        restored.setAppearanceOptions(AppearanceOptions())

        val scheduled = checkNotNull(restored.scheduledAppearance("Joined"))
        assertEquals(MiniPlayerStyle.JOINED, scheduled.miniPlayerStyle)
        assertEquals(SoundnavAccentColor.TEAL, scheduled.options.bottomNavColor)
        assertTrue(scheduled.options.bottomNavBlur)
        assertEquals(MiniPlayerStyle.ATTACHED, restored.getMiniPlayerStyle())
        assertNull(restored.appearanceOptions.value.bottomNavColor)
        assertNull(AppearanceOptions.decode("{}").bottomNavColor)
        assertFalse(AppearanceOptions.decode("{}").bottomNavBlur)
    }

    @Test
    fun homeColorBackdropIsOptInAndCanBeSavedWithAProfile() {
        val prefs = MemoryPreferences()
        val store = AppPreferenceStore(prefs)
        assertFalse(store.appearanceOptions.value.homeColorBackdrop)
        store.setAppearanceOptions(AppearanceOptions(homeColorBackdrop = true))
        store.saveAppearanceProfile("Colour")
        store.setAppearanceOptions(AppearanceOptions())

        val restored = AppPreferenceStore(prefs)
        assertFalse(restored.appearanceOptions.value.homeColorBackdrop)
        assertEquals(true, restored.scheduledAppearance("Colour")?.options?.homeColorBackdrop)
        restored.applyAppearanceProfile("Colour")
        assertEquals(true, restored.appearanceOptions.value.homeColorBackdrop)
        assertFalse(AppearanceOptions.decode("{}").homeColorBackdrop)
    }

    @Test
    fun defaultsForMissingProfileValuesMatchManualProfileApplication() {
        val store = AppPreferenceStore(MemoryPreferences())
        store.saveAppearanceProfile("Original")
        store.setOnAccentColor(SoundnavOnAccentColor.WHITE)
        store.setGenreCoversEnabled(true)

        val profile = checkNotNull(store.scheduledAppearance("Original"))
        store.applyAppearanceProfile("Original")

        assertEquals(store.getOnAccentColor(), profile.onAccentColor)
        assertEquals(store.isGenreCoversEnabled(), profile.genreCoversEnabled)
        assertEquals(store.getBottomNavIconPreferences(), profile.bottomNavIcons)
    }
}

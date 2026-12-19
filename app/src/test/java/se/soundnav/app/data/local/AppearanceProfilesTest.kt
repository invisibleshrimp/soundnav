package se.soundnav.app.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import se.soundnav.app.testing.MemoryPreferences

class AppearanceProfilesTest {
    @Test
    fun profilesRestoreAppearanceAtomicallyAcrossStoreRecreation() {
        val prefs = MemoryPreferences()
        val firstStore = AppPreferenceStore(prefs)
        firstStore.saveAppearanceProfile("Defaults")
        val night = AppearanceOptions(
            textSizePercent = 130,
            highContrast = true,
            accentSource = AccentSource.CUSTOM,
            customAccent = "FF8844",
            backdrop = PlayerBackdrop.COVER_TINT,
            musicPlayerLayout = PlayerLayout.LARGE_ARTWORK,
            audiobookPlayerLayout = PlayerLayout.CHAPTER_FOCUS,
            musicDensity = LibraryDensityLevel.COMPACT,
            audiobookDensity = LibraryDensityLevel.COMFORTABLE,
        )
        firstStore.setAppearanceOptions(night)
        firstStore.setThemeMode(SoundnavThemeMode.AMOLED)
        firstStore.setMatchAccentToCoverEnabled(true)
        firstStore.setMotionIntensityLevel(MotionIntensityLevel.OFF)
        firstStore.saveAppearanceProfile("Night")

        val restored = AppPreferenceStore(prefs)
        restored.setScreenOrientationLock(ScreenOrientationLock.LANDSCAPE)
        val beforeApply = prefs.commits
        assertTrue(restored.applyAppearanceProfile("Defaults"))
        assertEquals(beforeApply + 1, prefs.commits)
        assertEquals(AppearanceOptions(), restored.appearanceOptions.value)
        assertEquals(MotionIntensityLevel.NORMAL, restored.getMotionIntensityLevel())
        assertFalse(restored.isMatchAccentToCoverEnabled())
        assertTrue(restored.applyAppearanceProfile("Night"))
        assertEquals(night, restored.appearanceOptions.value)
        assertEquals(SoundnavThemeMode.AMOLED, restored.getThemeMode())
        assertTrue(restored.isMatchAccentToCoverEnabled())
        assertEquals(MotionIntensityLevel.OFF, restored.getMotionIntensityLevel())
        assertEquals(ScreenOrientationLock.LANDSCAPE, restored.getScreenOrientationLock())
        restored.deleteAppearanceProfile("Night")
        assertFalse(restored.applyAppearanceProfile("Night"))
        assertEquals(listOf("Defaults"), restored.appearanceProfileNames())
        assertEquals(night, restored.appearanceOptions.value)
    }

    @Test
    fun shortcutOrderAndEmptySelectionAreIndependentAndRestoredWithProfiles() {
        val prefs = MemoryPreferences()
        val store = AppPreferenceStore(prefs)
        val music = listOf(PlayerShortcut.QUEUE, PlayerShortcut.SHUFFLE)
        val custom = AppearanceOptions()
            .withPlayerShortcuts(isAudiobook = false, shortcuts = music)
            .withPlayerShortcuts(isAudiobook = true, shortcuts = emptyList())
        store.setAppearanceOptions(custom)
        store.saveAppearanceProfile("Shortcuts")

        val restored = AppPreferenceStore(prefs)
        restored.setAppearanceOptions(AppearanceOptions())
        assertTrue(restored.applyAppearanceProfile("Shortcuts"))
        assertEquals(music, restored.appearanceOptions.value.playerShortcuts(isAudiobook = false))
        assertEquals(emptyList<PlayerShortcut>(), restored.appearanceOptions.value.playerShortcuts(isAudiobook = true))
    }

    @Test
    fun shortcutsIgnoreUnknownDuplicatesAndActionsFromTheOtherPlayer() {
        val decoded = AppearanceOptions.decode(
            """{"musicPlayerShortcuts":["QUEUE","UNKNOWN","CHAPTERS","QUEUE","SLEEP"]}""",
        )

        assertEquals(listOf(PlayerShortcut.QUEUE, PlayerShortcut.SLEEP), decoded.playerShortcuts(false))
        assertEquals(PlayerShortcut.defaults(true), decoded.playerShortcuts(true))
        assertEquals(PlayerShortcut.defaults(false), AppearanceOptions.decode("{}").playerShortcuts(false))
    }

    @Test
    fun timeDisplayIsSavedSeparatelyAndIncludesSafeDefaults() {
        val prefs = MemoryPreferences()
        val store = AppPreferenceStore(prefs)
        store.setAppearanceOptions(
            AppearanceOptions()
                .withPlayerTimeDisplay(false, PlayerTimeDisplay.ELAPSED_AND_TOTAL)
                .withPlayerTimeDisplay(true, PlayerTimeDisplay.BOOK_REMAINING),
        )
        store.saveAppearanceProfile("Timing")
        val restored = AppPreferenceStore(prefs)
        restored.setAppearanceOptions(AppearanceOptions())
        assertTrue(restored.applyAppearanceProfile("Timing"))
        assertEquals(PlayerTimeDisplay.ELAPSED_AND_TOTAL, restored.appearanceOptions.value.playerTimeDisplay(false))
        assertEquals(PlayerTimeDisplay.BOOK_REMAINING, restored.appearanceOptions.value.playerTimeDisplay(true))
        assertEquals(PlayerTimeDisplay.TRACK_REMAINING, AppearanceOptions.decode("{}").playerTimeDisplay(true))
        assertEquals(PlayerTimeDisplay.TRACK_REMAINING,
            AppearanceOptions(musicPlayerTimeDisplay = PlayerTimeDisplay.CHAPTER_REMAINING).playerTimeDisplay(false))
    }

    @Test
    fun olderAndUnsupportedValuesKeepSafeDefaults() {
        assertEquals(AppearanceOptions(), AppearanceOptions.decode(null))
        val decoded = AppearanceOptions.decode(
            """{"textSizePercent":999,"customAccent":"red","backdrop":"FUTURE","highContrast":true,"futureKey":true}""",
        )
        assertEquals(AppearanceOptions(highContrast = true), decoded)
        assertEquals("AA22BB", AppearanceOptions.normalizeAccentHex(" #aa22bb "))
    }
}

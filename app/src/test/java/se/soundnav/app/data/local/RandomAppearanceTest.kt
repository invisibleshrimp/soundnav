package se.soundnav.app.data.local

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import se.soundnav.app.testing.MemoryPreferences

class RandomAppearanceTest {
    @Test
    fun eachShuffleChangesFontAtTheSameTextSizeAndUsesSupportedPlayerOptions() {
        val random = Random(31)
        var current = AppearanceOptions(textSizePercent = 150)
        val sampled = mutableSetOf<AppearanceOptions>()
        repeat(30) {
            val next = randomAppearanceOptions(current, supportsAndroidAccent = false, random)
            assertNotEquals(current.font, next.font)
            assertEquals(current.textSizePercent, next.textSizePercent)
            assertNotEquals(AccentSource.ANDROID, next.accentSource)
            assertEquals(next.customAccent, AppearanceOptions.normalizeAccentHex(next.customAccent))
            assertNotEquals(PlayerLayout.CHAPTER_FOCUS, next.musicPlayerLayout)
            assertNotEquals(PlayerLayout.LARGE_ARTWORK, next.audiobookPlayerLayout)
            for (isAudiobook in listOf(false, true)) {
                val shortcuts = next.playerShortcuts(isAudiobook)
                assertTrue(shortcuts.isNotEmpty())
                assertEquals(shortcuts.distinct(), shortcuts)
                assertTrue(PlayerShortcut.defaults(isAudiobook).containsAll(shortcuts))
                assertTrue(next.playerTimeDisplay(isAudiobook) in PlayerTimeDisplay.options(isAudiobook))
            }
            sampled += next
            current = next
        }
        assertEquals(30, sampled.size)
    }

    @Test
    fun shufflingOnlyChoosesStartupTabsThatAreCurrentlyVisible() {
        val random = Random(19)
        val commonTabs = setOf(StartupTab.Home, StartupTab.LastUsed)
        val expectedByVisibility = mapOf(
            (false to false) to commonTabs,
            (true to false) to commonTabs + StartupTab.Music,
            (false to true) to commonTabs + StartupTab.Audiobooks,
            (true to true) to StartupTab.entries.toSet(),
        )
        for ((visibility, expected) in expectedByVisibility) {
            val (musicVisible, audiobooksVisible) = visibility
            val choices = List(48) {
                RandomNavigation.create(
                    hasBothLibraries = true,
                    musicTabVisible = musicVisible,
                    audiobooksTabVisible = audiobooksVisible,
                    random = random,
                )
            }
            assertEquals(expected, choices.map { it.startupTab }.toSet())
        }
    }

    @Test
    fun homeShuffleKeepsPinsAndAtLeastOneRegularSectionForEachLibrary() {
        val pin = HomePin("playlist", "My list", "server")
        val sections = HomeSectionId.defaultConfig() + HomeSectionEntry(HomeSectionId.PinnedPlaylist, true, pin = pin)
        val random = Random(20)
        repeat(32) {
            val next = randomHomeSections(sections, random)
            assertEquals(sections.map { it.key }.toSet(), next.map { it.key }.toSet())
            assertEquals(pin, next.single { it.id.isPin }.pin)
            assertTrue(next.any { it.visible && !it.id.isPin && !it.id.isAudiobookSection })
            assertTrue(next.any { it.visible && !it.id.isPin && it.id.isAudiobookSection })
        }
    }

    @Test
    fun appearanceIsSavedWithoutOverwritingProfilesOrUnrelatedPreferences() {
        val preferences = MemoryPreferences()
        val store = AppPreferenceStore(preferences)
        store.saveAppearanceProfile("Saved")
        store.setAppearanceProfileSchedule(AppearanceProfileSchedule(profileName = "Saved", enabled = true))
        store.setNotificationsPermissionPrompted(true)
        val schedule = store.appearanceProfileSchedule.value
        val before = preferences.commits
        val random = Random(42)
        val navigation = RandomNavigation.create(
            hasBothLibraries = true,
            musicTabVisible = true,
            audiobooksTabVisible = true,
            random = random,
        )
        val activeOptions = AppearanceOptions(font = AppFont.INTER, textSizePercent = 130)
        store.randomizeAppearance(
            navigation = navigation,
            supportsAndroidAccent = true,
            onAccentOptions = { listOf(SoundnavOnAccentColor.AUTO) },
            random = random,
            currentOptions = activeOptions,
        )

        val reloaded = AppPreferenceStore(preferences)
        assertEquals(before + 1, preferences.commits)
        assertEquals(store.appearanceOptions.value, reloaded.appearanceOptions.value)
        assertNotEquals(activeOptions.font, reloaded.appearanceOptions.value.font)
        assertEquals(activeOptions.textSizePercent, reloaded.appearanceOptions.value.textSizePercent)
        assertEquals(BottomNavTabId.entries.toSet(), reloaded.getBottomNavTabOrder().toSet())
        assertEquals(navigation.startupTab, reloaded.getStartupTab())
        assertEquals(navigation.homeFilter, reloaded.getDefaultHomeFilter())
        assertEquals(schedule, reloaded.appearanceProfileSchedule.value)
        assertEquals(listOf("Saved"), reloaded.appearanceProfileNames())
        assertTrue(reloaded.isNotificationsPermissionPrompted())
        assertFalse(reloaded.appearanceOptions.value.musicPlayerShortcuts.isNullOrEmpty())
    }
}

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
    fun eachShuffleChangesFontAndUsesSupportedPlayerOptions() {
        val random = Random(31)
        var current = AppearanceOptions()
        val sampled = mutableSetOf<AppearanceOptions>()
        repeat(30) {
            val next = randomAppearanceOptions(current.font, supportsAndroidAccent = false, random)
            assertNotEquals(current.font, next.font)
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
    fun shufflingKeepsAConnectedLibraryTabAndCanVaryAllTabChoices() {
        val random = Random(19)
        assertTrue(RandomNavigation.create(hasMusic = true, hasAudiobooks = false, random).musicVisible)
        assertTrue(RandomNavigation.create(hasMusic = false, hasAudiobooks = true, random).audiobooksVisible)
        val choices = List(48) { RandomNavigation.create(hasMusic = true, hasAudiobooks = true, random) }
        assertTrue(choices.all { it.musicVisible || it.audiobooksVisible })
        assertTrue(choices.any { !it.musicVisible })
        assertTrue(choices.any { !it.audiobooksVisible })
        assertTrue(choices.any { !it.statsVisible })
        assertTrue(choices.none { !it.musicVisible && it.startupTab == StartupTab.Music })
        assertTrue(choices.none { !it.audiobooksVisible && it.startupTab == StartupTab.Audiobooks })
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
        val navigation = RandomNavigation.create(hasMusic = true, hasAudiobooks = true, random)
        store.randomizeAppearance(
            navigation = navigation,
            supportsAndroidAccent = true,
            onAccentOptions = { listOf(SoundnavOnAccentColor.AUTO) },
            random = random,
        )

        val reloaded = AppPreferenceStore(preferences)
        assertEquals(before + 1, preferences.commits)
        assertEquals(store.appearanceOptions.value, reloaded.appearanceOptions.value)
        assertNotEquals(AppearanceOptions().font, reloaded.appearanceOptions.value.font)
        assertEquals(BottomNavTabId.entries.toSet(), reloaded.getBottomNavTabOrder().toSet())
        assertEquals(navigation.startupTab, reloaded.getStartupTab())
        assertEquals(navigation.homeFilter, reloaded.getDefaultHomeFilter())
        assertEquals(schedule, reloaded.appearanceProfileSchedule.value)
        assertEquals(listOf("Saved"), reloaded.appearanceProfileNames())
        assertTrue(reloaded.isNotificationsPermissionPrompted())
        assertFalse(reloaded.appearanceOptions.value.musicPlayerShortcuts.isNullOrEmpty())
    }
}

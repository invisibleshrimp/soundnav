package se.soundnav.app.data.backup

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import se.soundnav.app.data.local.AppPreferenceStore
import se.soundnav.app.data.local.AppearanceOptions
import se.soundnav.app.data.local.HomeContentFilter
import se.soundnav.app.data.local.ScreenOrientationLock
import se.soundnav.app.testing.MemoryPreferences

class BackupServiceTest {

    private class Device {
        val prefs = mutableMapOf<String, MemoryPreferences>()
        val filesDir: File = Files.createTempDirectory("soundnav-backup").toFile()
        val service = BackupService({ name -> prefs.getOrPut(name) { MemoryPreferences() } }, filesDir)
        fun prefs(name: String) = prefs.getOrPut(name) { MemoryPreferences() }
        fun appPreferences() = AppPreferenceStore(prefs("soundnav_app_prefs"), PreferenceSnapshots(::prefs))
    }

    @Test
    fun roundTripKeepsTypedValuesAndFiles() {
        val source = Device()
        source.prefs("soundnav_app_prefs").edit()
            .putString("accent_color", "mint")
            .putBoolean("match_accent_to_cover", true)
            .putInt("haptic_level", 2)
            .putLong("some_long", 9_000_000_000L)
            .putFloat("some_float", 1.25f)
            .commit()
        source.prefs("soundnav_music_prefs").edit()
            .putStringSet("hidden_genres", mutableSetOf("Podcast", "Spoken"))
            .commit()
        source.prefs("soundnav_local_listening_stats").edit().putString("state", "{\"days\":[1,2]}").commit()
        File(source.filesDir, "playlist_overlays").apply { mkdirs() }
            .resolve("p1.json").writeText("{\"id\":\"p1\"}")

        val json = source.service.export(appVersion = "1.2.0", createdAtMillis = 1L)

        val target = Device()
        target.prefs("soundnav_app_prefs").edit().putString("stale", "x").commit()
        val result = target.service.restore(json)

        val app = target.prefs("soundnav_app_prefs")
        assertEquals("mint", app.getString("accent_color", null))
        assertTrue(app.getBoolean("match_accent_to_cover", false))
        assertEquals(2, app.getInt("haptic_level", 0))
        assertEquals(9_000_000_000L, app.getLong("some_long", 0L))
        assertEquals(1.25f, app.getFloat("some_float", 0f))
        assertNull("restore replaces the whole file", app.getString("stale", null))
        assertEquals(setOf("Podcast", "Spoken"), target.prefs("soundnav_music_prefs").getStringSet("hidden_genres", null))
        assertEquals("{\"days\":[1,2]}", target.prefs("soundnav_local_listening_stats").getString("state", null))
        assertEquals("{\"id\":\"p1\"}", File(target.filesDir, "playlist_overlays/p1.json").readText())
        assertEquals(1, result.files)
    }

    @Test
    fun credentialsAndTransientStateAreNeverExported() {
        val source = Device()
        source.prefs("soundnav_server_credentials_v2").edit().putString("password", "secret").commit()
        source.prefs("soundnav_audiobookshelf_credentials").edit().putString("token", "secret-token").commit()
        source.prefs("soundnav_audiobook_progress").edit().putString("pending", "x").commit()
        source.prefs("soundnav_sleep_timer").edit()
            .putBoolean("timer_enabled", true)
            .putLong("expires_at_millis", 123L)
            .putInt("duration_minutes", 30)
            .putInt("auto_sleep_timer_duration_minutes", 45)
            .commit()

        val json = source.service.export(appVersion = "1.2.0")

        assertFalse(json.contains("secret"))
        assertFalse(json.contains("soundnav_server_credentials"))
        assertFalse(json.contains("soundnav_audiobook_progress"))
        assertFalse(json.contains("expires_at_millis"))
        assertFalse(json.contains("\"duration_minutes\""))
        assertTrue(json.contains("auto_sleep_timer_duration_minutes"))
    }

    @Test
    fun restoreKeepsLocalTransientKeysAndIgnoresUnknownFiles() {
        val source = Device()
        source.prefs("soundnav_sleep_timer").edit().putInt("auto_sleep_timer_duration_minutes", 45).commit()
        val json = source.service.export(appVersion = "1.2.0")
            .replace("\"preferences\": {", "\"preferences\": {\n\"soundnav_server_credentials_v2\": {\"password\": {\"t\": \"s\", \"v\": \"injected\"}},")

        val target = Device()
        target.prefs("soundnav_sleep_timer").edit()
            .putBoolean("timer_enabled", true)
            .putInt("duration_minutes", 20)
            .commit()
        target.service.restore(json)

        val sleep = target.prefs("soundnav_sleep_timer")
        assertEquals(45, sleep.getInt("auto_sleep_timer_duration_minutes", 0))
        assertEquals(20, sleep.getInt("duration_minutes", 0))
        assertTrue("running timer on this device is left alone", sleep.getBoolean("timer_enabled", false))
        assertNull(target.prefs("soundnav_server_credentials_v2").getString("password", null))
    }

    @Test
    fun fullProfileSurvivesBackupAndRestoresAppearanceAndBehaviorAcrossStores() {
        val source = Device()
        val app = source.appPreferences()
        val look = AppearanceOptions(bottomNavBlur = true, homeColorBackdrop = true)
        app.setAppearanceOptions(look)
        app.setDefaultHomeFilter(HomeContentFilter.Audiobooks)
        app.setScreenOrientationLock(ScreenOrientationLock.LANDSCAPE)
        source.prefs("soundnav_locale_prefs").edit().putString("app_language", "sv").commit()
        source.prefs("soundnav_home_sections").edit().putString("sections", "[]").commit()
        source.prefs("soundnav_music_prefs").edit()
            .putBoolean("autoplay_enabled", true)
            .putStringSet("hidden_genres", setOf("Podcast"))
            .putString("library_view_mode_albums", "grid")
            .commit()
        source.prefs("soundnav_music_exclusions").edit().putString("account", "[]").commit()
        source.prefs("soundnav_audiobooks_prefs").edit().putFloat("default_playback_speed", 1.5f).commit()
        source.prefs("soundnav_stats_prefs").edit().putBoolean("stats_tab_enabled", false).commit()
        source.prefs("soundnav_download_prefs").edit().putLong("storage_limit_bytes", 7_000_000_000L).commit()
        source.prefs("soundnav_search_history").edit()
            .putBoolean("search_history_enabled", false)
            .putString("recent_queries", """["old query"]""")
            .commit()
        source.prefs("soundnav_sleep_timer").edit().putInt("auto_sleep_timer_duration_minutes", 50).commit()
        source.prefs("soundnav_update_prefs").edit().putBoolean("auto_check_enabled", false).commit()
        app.saveAppearanceProfile("Custom")
        app.setAppearanceOptions(AppearanceOptions())
        app.setDefaultHomeFilter(HomeContentFilter.All)
        source.prefs("soundnav_music_prefs").edit().clear().commit()

        val target = Device()
        target.service.restore(source.service.export(appVersion = "1.4.24"))
        val settings = target.appPreferences()
        settings.saveAppearanceProfile("Other")
        target.prefs("soundnav_search_history").edit().putString("recent_queries", """["new query"]""").commit()
        target.prefs("soundnav_sleep_timer").edit().putInt("duration_minutes", 30).commit()

        assertTrue(settings.profileIncludesSettings("Custom"))
        assertEquals(look, settings.scheduledAppearance("Custom")?.options)
        assertTrue(settings.applyAppearanceProfile("Custom"))
        assertEquals(look, settings.appearanceOptions.value)
        assertEquals(HomeContentFilter.Audiobooks, settings.getDefaultHomeFilter())
        assertEquals(ScreenOrientationLock.LANDSCAPE, settings.getScreenOrientationLock())
        assertEquals(listOf("Custom", "Other"), settings.appearanceProfileNames())
        assertEquals("sv", target.prefs("soundnav_locale_prefs").getString("app_language", null))
        assertEquals("[]", target.prefs("soundnav_home_sections").getString("sections", null))
        val music = target.prefs("soundnav_music_prefs")
        assertTrue(music.getBoolean("autoplay_enabled", false))
        assertEquals(setOf("Podcast"), music.getStringSet("hidden_genres", null))
        assertEquals("grid", music.getString("library_view_mode_albums", null))
        assertEquals("[]", target.prefs("soundnav_music_exclusions").getString("account", null))
        assertEquals(1.5f, target.prefs("soundnav_audiobooks_prefs").getFloat("default_playback_speed", 1f))
        assertFalse(target.prefs("soundnav_stats_prefs").getBoolean("stats_tab_enabled", true))
        assertEquals(7_000_000_000L, target.prefs("soundnav_download_prefs").getLong("storage_limit_bytes", 0L))
        val searchHistory = target.prefs("soundnav_search_history")
        assertFalse(searchHistory.getBoolean("search_history_enabled", true))
        assertEquals("""["new query"]""", searchHistory.getString("recent_queries", null))
        val sleep = target.prefs("soundnav_sleep_timer")
        assertEquals(50, sleep.getInt("auto_sleep_timer_duration_minutes", 0))
        assertEquals(30, sleep.getInt("duration_minutes", 0))
        assertFalse(target.prefs("soundnav_update_prefs").getBoolean("auto_check_enabled", true))
    }

    @Test
    fun defaultBackupAndProfileClearStoredOverrides() {
        val source = Device()
        source.appPreferences().saveAppearanceProfile("Defaults")
        val target = Device()
        val music = target.prefs("soundnav_music_prefs")
        music.edit().putBoolean("autoplay_enabled", true).commit()
        target.service.restore(source.service.export(appVersion = "1.4.24"))
        assertFalse(music.contains("autoplay_enabled"))

        music.edit().putBoolean("autoplay_enabled", true).commit()
        assertTrue(target.appPreferences().applyAppearanceProfile("Defaults"))
        assertFalse(music.contains("autoplay_enabled"))
    }

    @Test(expected = BackupService.InvalidBackupException::class)
    fun rejectsOtherJson() {
        Device().service.restore("{\"format\":\"soundnav-export\",\"version\":1}")
    }

    @Test(expected = BackupService.InvalidBackupException::class)
    fun rejectsNewerBackupVersion() {
        Device().service.restore("{\"format\":\"soundnav-backup\",\"version\":99}")
    }

    @Test
    fun malformedBackupChangesNothing() {
        val target = Device()
        target.prefs("soundnav_app_prefs").edit().putString("accent_color", "blue").commit()
        val broken = """
            {"format":"soundnav-backup","version":1,"preferences":{
              "soundnav_app_prefs":{"accent_color":{"t":"s","v":"red"}},
              "soundnav_music_prefs":{"x":{"t":"??","v":1}}
            }}
        """.trimIndent()

        runCatching { target.service.restore(broken) }

        assertEquals("blue", target.prefs("soundnav_app_prefs").getString("accent_color", null))
    }
}

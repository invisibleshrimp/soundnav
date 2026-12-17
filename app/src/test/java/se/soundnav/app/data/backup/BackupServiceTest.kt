package se.soundnav.app.data.backup

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import se.soundnav.app.testing.MemoryPreferences

class BackupServiceTest {

    private class Device {
        val prefs = mutableMapOf<String, MemoryPreferences>()
        val filesDir: File = Files.createTempDirectory("soundnav-backup").toFile()
        val service = BackupService({ name -> prefs.getOrPut(name) { MemoryPreferences() } }, filesDir)
        fun prefs(name: String) = prefs.getOrPut(name) { MemoryPreferences() }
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
            .commit()

        val json = source.service.export(appVersion = "1.2.0")

        assertFalse(json.contains("secret"))
        assertFalse(json.contains("soundnav_server_credentials"))
        assertFalse(json.contains("soundnav_audiobook_progress"))
        assertFalse(json.contains("expires_at_millis"))
        assertTrue(json.contains("duration_minutes"))
    }

    @Test
    fun restoreKeepsLocalTransientKeysAndIgnoresUnknownFiles() {
        val source = Device()
        source.prefs("soundnav_sleep_timer").edit().putInt("duration_minutes", 45).commit()
        val json = source.service.export(appVersion = "1.2.0")
            .replace("\"preferences\": {", "\"preferences\": {\n\"soundnav_server_credentials_v2\": {\"password\": {\"t\": \"s\", \"v\": \"injected\"}},")

        val target = Device()
        target.prefs("soundnav_sleep_timer").edit().putBoolean("timer_enabled", true).commit()
        target.service.restore(json)

        val sleep = target.prefs("soundnav_sleep_timer")
        assertEquals(45, sleep.getInt("duration_minutes", 0))
        assertTrue("running timer on this device is left alone", sleep.getBoolean("timer_enabled", false))
        assertNull(target.prefs("soundnav_server_credentials_v2").getString("password", null))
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

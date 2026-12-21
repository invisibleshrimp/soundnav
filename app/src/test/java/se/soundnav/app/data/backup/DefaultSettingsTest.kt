package se.soundnav.app.data.backup

import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import se.soundnav.app.data.local.AppPreferenceStore
import se.soundnav.app.data.local.AppearanceProfileSchedule
import se.soundnav.app.data.local.HomeContentFilter
import se.soundnav.app.data.local.MiniPlayerStyle
import se.soundnav.app.data.local.SoundnavAccentColor
import se.soundnav.app.testing.MemoryPreferences

class DefaultSettingsTest {
    private class Device {
        val stores = mutableMapOf<String, MemoryPreferences>()
        fun prefs(name: String) = stores.getOrPut(name, ::MemoryPreferences)

        private val preset = Json.decodeFromString<JsonObject>(File("src/main/res/raw/default_settings.json").readText())
        val defaults = DefaultSettings(::prefs, preset)
        fun appPreferences() = AppPreferenceStore(prefs("soundnav_app_prefs"), PreferenceSnapshots(::prefs), defaults)
    }

    @Test
    fun firstLaunchSeedsTheNewDefaultsExactlyOnce() {
        val device = Device()
        device.defaults.initialize { true }
        val app = device.appPreferences()
        assertEquals(SoundnavAccentColor.WHITE, app.getAccentColor())
        assertEquals(MiniPlayerStyle.JOINED, app.getMiniPlayerStyle())
        assertTrue(app.appearanceOptions.value.bottomNavBlur)
        assertEquals(HomeContentFilter.Audiobooks, app.getDefaultHomeFilter())
        assertEquals("en", device.prefs("soundnav_locale_prefs").getString("app_language", null))
        assertTrue(device.prefs("soundnav_music_prefs").getBoolean("autoplay_enabled", false))
        assertEquals(3, device.prefs("soundnav_music_prefs").getInt("crossfade_seconds", 0))
        assertFalse(device.prefs("soundnav_search_history").getBoolean("search_history_enabled", true))
        assertTrue(device.prefs("soundnav_sleep_timer").getBoolean("auto_sleep_timer_enabled", false))
        assertEquals(listOf("Default"), app.appearanceProfileNames())
        assertTrue(app.isBuiltInAppearanceProfile("Default"))
        assertTrue(app.profileIncludesSettings("Default"))

        val sections = Json.parseToJsonElement(
            device.prefs("soundnav_home_sections").getString("sections", null)!!,
        ).jsonArray
        assertEquals("continue_listening", sections.first().jsonObject.getValue("id").jsonPrimitive.content)
        assertEquals(13, sections.size)
        assertTrue(sections.all { it.jsonObject.keys.all { key -> key in setOf("id", "visible", "layout", "itemLimit") } })
        assertFalse(device.prefs("soundnav_music_prefs").contains("hidden_genres"))
        assertFalse(device.prefs("soundnav_app_prefs").contains("appearance_profiles"))

        app.setAccentColor(SoundnavAccentColor.MINT)
        device.defaults.initialize { error("Installation defaults have already been initialized") }
        assertEquals(SoundnavAccentColor.MINT, device.appPreferences().getAccentColor())
    }

    @Test
    fun updateExposesDefaultWithoutApplyingIt() {
        val device = Device()
        val app = device.appPreferences()
        app.setAccentColor(SoundnavAccentColor.ORANGE)
        device.defaults.initialize { false }

        assertEquals(SoundnavAccentColor.ORANGE, app.getAccentColor())
        assertFalse(device.prefs("soundnav_music_prefs").contains("autoplay_enabled"))
        assertEquals(listOf("Default"), app.appearanceProfileNames())

        app.setAppearanceProfileSchedule(AppearanceProfileSchedule(profileName = "Default", enabled = true))
        app.saveAppearanceProfile("Custom")
        app.deleteAppearanceProfile("Default")
        assertTrue(app.appearanceProfileSchedule.value.enabled)
        assertEquals(SoundnavAccentColor.WHITE, app.scheduledAppearance("Default")?.accentColor)
        assertEquals(SoundnavAccentColor.ORANGE, app.getAccentColor())
    }

    @Test
    fun applyingDefaultRestoresSettingsAndKeepsCurrentLibraryData() {
        val device = Device()
        val pinned = """{"id":"pinned_playlist","mediaId":"playlist","title":"My pin","serverScope":"account"}"""
        val home = device.prefs("soundnav_home_sections")
        home.edit().putString("sections", "[$pinned]").commit()
        val music = device.prefs("soundnav_music_prefs")
        music.edit().putStringSet("hidden_genres", setOf("genre")).putInt("max_bitrate_kbps", 128).commit()
        val books = device.prefs("soundnav_audiobooks_prefs")
        books.edit().putFloat("book_speed_example", 1.5f).commit()
        val downloads = device.prefs("soundnav_download_prefs")
        downloads.edit().putStringSet("offline_series", setOf("series")).commit()
        val exclusions = device.prefs("soundnav_music_exclusions")
        exclusions.edit().putString("account", "[]").commit()
        val app = device.appPreferences()

        assertTrue(app.applyAppearanceProfile("Default"))
        assertEquals(SoundnavAccentColor.WHITE, app.getAccentColor())
        assertFalse(music.contains("max_bitrate_kbps"))
        assertTrue(music.getBoolean("autoplay_enabled", false))
        assertEquals(setOf("genre"), music.getStringSet("hidden_genres", null))
        assertEquals(1.5f, books.getFloat("book_speed_example", 1f), 0f)
        assertEquals(setOf("series"), downloads.getStringSet("offline_series", null))
        assertEquals("[]", exclusions.getString("account", null))
        assertEquals(
            Json.parseToJsonElement(pinned),
            Json.parseToJsonElement(home.getString("sections", null)!!).jsonArray.last(),
        )
    }

    @Test
    fun resettingAppearanceKeepsBehaviorChoices() {
        val device = Device()
        val app = device.appPreferences()
        app.setAccentColor(SoundnavAccentColor.PINK)
        app.setDefaultHomeFilter(HomeContentFilter.Music)
        app.resetAppearance()

        assertEquals(SoundnavAccentColor.WHITE, app.getAccentColor())
        assertTrue(app.appearanceOptions.value.bottomNavBlur)
        assertEquals(HomeContentFilter.Music, app.getDefaultHomeFilter())
        assertFalse(device.prefs("soundnav_music_prefs").contains("crossfade_seconds"))
    }
}

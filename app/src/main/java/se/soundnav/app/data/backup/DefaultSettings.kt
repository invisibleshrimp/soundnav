package se.soundnav.app.data.backup

import android.content.Context
import android.content.SharedPreferences
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import se.soundnav.app.R
import se.soundnav.app.data.local.HomeSectionId

internal class DefaultSettings(
    private val prefsProvider: (String) -> SharedPreferences,
    snapshot: JsonObject,
) {
    constructor(context: Context) : this(
        { context.applicationContext.getSharedPreferences(it, Context.MODE_PRIVATE) },
        context.resources.openRawResource(R.raw.default_settings).bufferedReader().use {
            Json.decodeFromString<JsonObject>(it.readText())
        },
    )

    private val preferences = PreferenceSnapshots(prefsProvider)
    private val settings = preferences.decode(snapshot, profile = true)
    val appPreferences: Map<String, Any> = settings.getValue("soundnav_app_prefs")
    val homeLayout: String = settings.getValue(HOME_PREFS).getValue(HOME_SECTIONS) as String

    fun initialize(isNewInstallation: () -> Boolean) {
        val installation = prefsProvider("soundnav_installation")
        if (installation.getBoolean("defaults_initialized", false)) return
        if (isNewInstallation()) apply()
        check(installation.edit().putBoolean("defaults_initialized", true).commit())
    }

    fun apply() {
        val currentLayout = prefsProvider(HOME_PREFS).getString(HOME_SECTIONS, null)
        val personalPins = currentLayout?.let(::pinnedSections).orEmpty()
        val values = if (personalPins.isEmpty()) settings else {
            val merged = JsonArray(Json.parseToJsonElement(homeLayout).jsonArray + personalPins)
            settings + (HOME_PREFS to mapOf(HOME_SECTIONS to merged.toString()))
        }
        preferences.restore(values, profile = true, preserve = ::isPersonalPreference)
    }

    private fun pinnedSections(layout: String) = runCatching {
        Json.parseToJsonElement(layout).jsonArray.filter { section ->
            val id = ((section as? JsonObject)?.get("id") as? JsonPrimitive)?.content
            id != null && HomeSectionId.fromId(id)?.isPin == true
        }
    }.getOrDefault(emptyList())

    private fun isPersonalPreference(file: String, key: String): Boolean = when (file) {
        "soundnav_music_prefs" -> key == "hidden_genres" || key.startsWith("library_secondary_filter_")
        "soundnav_audiobooks_prefs" ->
            key.startsWith("book_speed_") || key.startsWith("audiobooks_secondary_filter_")
        "soundnav_download_prefs" -> key == "offline_series"
        else -> false
    }

    private companion object {
        const val HOME_PREFS = "soundnav_home_sections"
        const val HOME_SECTIONS = "sections"
    }
}

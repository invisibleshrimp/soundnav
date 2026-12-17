package se.soundnav.app.data.local

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

class HomeSectionConfigStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getConfig(): List<HomeSectionEntry> {
        val saved = prefs.getString(KEY_SECTIONS, null) ?: return HomeSectionId.defaultConfig()
        return runCatching { parseConfig(saved) }
            .getOrDefault(HomeSectionId.defaultConfig())
    }

    fun saveConfig(entries: List<HomeSectionEntry>) {
        val serialized = JSONArray().apply {
            entries.forEach { entry ->
                put(
                    JSONObject().apply {
                        put(KEY_ID, entry.id.id)
                        put(KEY_VISIBLE, entry.visible)
                    },
                )
            }
        }.toString()
        prefs.edit().putString(KEY_SECTIONS, serialized).apply()
    }

    private fun parseConfig(json: String): List<HomeSectionEntry> {
        val array = JSONArray(json)
        val parsed = buildList {
            for (index in 0 until array.length()) {
                val obj = array.getJSONObject(index)
                val id = HomeSectionId.fromId(obj.getString(KEY_ID)) ?: continue
                add(HomeSectionEntry(id, obj.optBoolean(KEY_VISIBLE, true)))
            }
        }
        return mergeWithDefaults(parsed)
    }

    private fun mergeWithDefaults(parsed: List<HomeSectionEntry>): List<HomeSectionEntry> {
        val knownIds = parsed.map { it.id }.toSet()
        val missing = HomeSectionId.defaultConfig().filter { it.id !in knownIds }
        return parsed + missing
    }

    private companion object {
        const val PREFS_NAME = "soundnav_home_sections"
        const val KEY_SECTIONS = "sections"
        const val KEY_ID = "id"
        const val KEY_VISIBLE = "visible"
    }
}

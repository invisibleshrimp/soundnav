package se.soundnav.app.data.local

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

class HomeSectionConfigStore(context: Context, private val defaultLayout: String) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getConfig(): List<HomeSectionEntry> {
        val saved = prefs.getString(KEY_SECTIONS, null) ?: return HomeSectionId.defaultConfig()
        return runCatching { parseConfig(saved) }
            .getOrDefault(HomeSectionId.defaultConfig())
    }

    internal fun defaultConfig(): List<HomeSectionEntry> = parseConfig(defaultLayout)

    fun saveConfig(entries: List<HomeSectionEntry>) {
        val serialized = JSONArray().apply {
            entries.forEach { entry ->
                put(
                    JSONObject().apply {
                        put(KEY_ID, entry.id.id)
                        put(KEY_VISIBLE, entry.visible)
                        put(KEY_LAYOUT, entry.layout.name)
                        entry.itemLimit?.let { put(KEY_ITEM_LIMIT, it) }
                        entry.pin?.let {
                            put(KEY_MEDIA_ID, it.mediaId)
                            put(KEY_TITLE, it.title)
                            put(KEY_SERVER_SCOPE, it.serverScope)
                        }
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
                val obj = array.optJSONObject(index) ?: continue
                val id = HomeSectionId.fromId(obj.optString(KEY_ID)) ?: continue
                val layout = HomeSectionLayout.entries.firstOrNull { it.name == obj.optString(KEY_LAYOUT) }
                    ?: HomeSectionLayout.Carousel
                val pin = if (id.isPin) {
                    val mediaId = obj.optString(KEY_MEDIA_ID).takeIf { it.isNotBlank() } ?: continue
                    val serverScope = obj.optString(KEY_SERVER_SCOPE).takeIf { it.isNotBlank() } ?: continue
                    HomePin(mediaId, obj.optString(KEY_TITLE), serverScope)
                } else null
                val itemLimit = obj.optInt(KEY_ITEM_LIMIT).takeIf { it in HomeSectionEntry.itemLimits }
                add(HomeSectionEntry(id, obj.optBoolean(KEY_VISIBLE, true), layout, pin, itemLimit))
            }
        }
        return mergeWithDefaults(parsed.distinctBy { it.key })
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
        const val KEY_LAYOUT = "layout"
        const val KEY_ITEM_LIMIT = "itemLimit"
        const val KEY_MEDIA_ID = "mediaId"
        const val KEY_TITLE = "title"
        const val KEY_SERVER_SCOPE = "serverScope"
    }
}

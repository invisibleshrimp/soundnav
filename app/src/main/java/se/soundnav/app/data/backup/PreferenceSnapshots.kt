package se.soundnav.app.data.backup

import android.content.SharedPreferences
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.float
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put

// Settings are shared by backups and profiles. Backups also carry local user data.
internal class PreferenceSnapshots(private val prefsProvider: (String) -> SharedPreferences) {
    fun capture(profile: Boolean): JsonObject = buildJsonObject {
        val files = if (profile) settingsFiles else settingsFiles + backupDataFiles
        files.forEach { name ->
            val values = prefsProvider(name).all.filterKeys { isIncluded(name, it, profile) }
            // An empty settings file restores defaults, even onto an already configured device.
            if (values.isNotEmpty() || name in settingsFiles) put(name, encodePreferences(values))
        }
    }

    fun decode(snapshot: JsonObject, profile: Boolean): Map<String, Map<String, Any>> {
        val files = if (profile) settingsFiles else settingsFiles + backupDataFiles
        return snapshot.filterKeys { it in files }.mapValues { (name, value) ->
            decodePreferences(JsonObject(value.jsonObject.filterKeys { isIncluded(name, it, profile) }))
        }
    }

    fun restore(
        values: Map<String, Map<String, Any>>,
        profile: Boolean,
        preserve: (file: String, key: String) -> Boolean = { _, _ -> false },
    ) {
        values.forEach { (name, entries) ->
            val target = prefsProvider(name)
            val editor = target.edit()
            target.all.keys.filter { it !in entries && isIncluded(name, it, profile) && !preserve(name, it) }
                .forEach(editor::remove)
            entries.forEach { (key, value) ->
                if (!preserve(name, key)) editor.putTyped(key, value)
            }
            check(editor.commit()) { "Could not restore preferences: $name" }
        }
    }

    private fun isIncluded(name: String, key: String, profile: Boolean): Boolean =
        key !in transientKeys[name].orEmpty() && (!profile || key !in backupOnlyKeys[name].orEmpty())

    private fun encodePreferences(values: Map<String, Any?>): JsonObject = buildJsonObject {
        values.toSortedMap().forEach { (key, value) ->
            val encoded = when (value) {
                is String -> typed("s", JsonPrimitive(value))
                is Boolean -> typed("b", JsonPrimitive(value))
                is Int -> typed("i", JsonPrimitive(value))
                is Long -> typed("l", JsonPrimitive(value))
                is Float -> typed("f", JsonPrimitive(value))
                is Set<*> -> typed("ss", buildJsonArray {
                    value.filterIsInstance<String>().sorted().forEach { add(JsonPrimitive(it)) }
                })
                else -> null
            }
            if (encoded != null) put(key, encoded)
        }
    }

    private fun typed(type: String, value: JsonElement) = buildJsonObject {
        put("t", type)
        put("v", value)
    }

    private fun decodePreferences(values: JsonObject): Map<String, Any> =
        values.mapValues { (key, element) ->
            val obj = element.jsonObject
            val value = obj["v"] ?: throw BackupService.InvalidBackupException("Missing value for $key")
            when (obj["t"]?.jsonPrimitive?.content) {
                "s" -> value.jsonPrimitive.content
                "b" -> value.jsonPrimitive.booleanOrNull
                    ?: throw BackupService.InvalidBackupException("Bad boolean for $key")
                "i" -> value.jsonPrimitive.int
                "l" -> value.jsonPrimitive.long
                "f" -> value.jsonPrimitive.float
                "ss" -> (value as JsonArray).map { it.jsonPrimitive.content }.toSet()
                else -> throw BackupService.InvalidBackupException("Unknown type for $key")
            }
        }

    private fun SharedPreferences.Editor.putTyped(key: String, value: Any?) {
        when (value) {
            is String -> putString(key, value)
            is Boolean -> putBoolean(key, value)
            is Int -> putInt(key, value)
            is Long -> putLong(key, value)
            is Float -> putFloat(key, value)
            is Set<*> -> putStringSet(key, value.filterIsInstance<String>().toSet())
        }
    }

    private companion object {
        val settingsFiles = setOf(
            "soundnav_app_prefs",
            "soundnav_locale_prefs",
            "soundnav_music_prefs",
            "soundnav_music_exclusions",
            "soundnav_audiobooks_prefs",
            "soundnav_stats_prefs",
            "soundnav_download_prefs",
            "soundnav_sleep_timer",
            "soundnav_home_sections",
            "soundnav_search_history",
            "soundnav_update_prefs",
        )

        val backupDataFiles = setOf(
            "soundnav_local_listening_stats",
            "soundnav_last_played_songs",
            "soundnav_last_played_audiobook",
            "soundnav_bookmark_notes",
            "soundnav_followed_artists",
            "soundnav_followed_authors",
            "soundnav_saved_notifications",
        )

        val transientKeys = mapOf(
            "soundnav_sleep_timer" to setOf(
                "timer_enabled",
                "duration_minutes",
                "last_duration_minutes",
                "idle_since_millis",
                "expires_at_millis",
                "auto_sleep_schedule_active",
            ),
            "soundnav_app_prefs" to setOf(
                "notifications_permission_prompted",
                "last_bottom_tab",
                "mini_player_gesture_hint_shown",
                "music_pull_search_hint_shown",
                "audiobooks_pull_search_hint_shown",
            ),
            "soundnav_update_prefs" to setOf("last_check_millis"),
        )

        val backupOnlyKeys = mapOf(
            "soundnav_app_prefs" to setOf(
                "appearance_profiles",
                "scheduled_appearance_profile",
                "appearance_schedule_enabled",
                "appearance_schedule_start",
                "appearance_schedule_end",
            ),
            "soundnav_search_history" to setOf("recent_queries"),
            "soundnav_update_prefs" to setOf("skipped_version"),
        )
    }
}

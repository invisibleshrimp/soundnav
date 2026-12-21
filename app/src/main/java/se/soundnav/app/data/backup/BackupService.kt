package se.soundnav.app.data.backup

import android.content.Context
import android.content.SharedPreferences
import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.float
import kotlinx.serialization.json.int
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put

/**
 * Exports and restores Soundnav's local, device-only data as one JSON document:
 * settings, appearance, local listening stats, bookmark notes, followed artists/authors,
 * saved notifications, search history and playlist overlays.
 *
 * Deliberately excluded: server credentials and tokens, downloads and the download queue,
 * caches, pending progress sync (the server keeps progress) and a running sleep timer.
 */
class BackupService(
    private val prefsProvider: (String) -> SharedPreferences,
    private val filesDir: File,
) {

    constructor(context: Context) : this(
        prefsProvider = { name ->
            context.applicationContext.getSharedPreferences(name, Context.MODE_PRIVATE)
        },
        filesDir = context.applicationContext.filesDir,
    )

    data class RestoreResult(val preferenceFiles: Int, val files: Int)

    class InvalidBackupException(message: String) : Exception(message)

    fun export(appVersion: String, createdAtMillis: Long = System.currentTimeMillis()): String {
        val document = buildJsonObject {
            put(KEY_FORMAT, FORMAT)
            put(KEY_VERSION, VERSION)
            put(KEY_APP_VERSION, appVersion)
            put(KEY_CREATED_AT, createdAtMillis)
            put(KEY_PREFS, buildJsonObject {
                PREFERENCE_FILES.forEach { name ->
                    val excluded = EXCLUDED_KEYS[name].orEmpty()
                    val values = prefsProvider(name).all.filterKeys { it !in excluded }
                    if (values.isNotEmpty()) put(name, encodePreferences(values))
                }
            })
            put(KEY_FILES, buildJsonObject {
                FILE_DIRECTORIES.forEach { dirName ->
                    val files = File(filesDir, dirName).listFiles { file -> file.isFile }.orEmpty()
                    if (files.isNotEmpty()) {
                        put(dirName, buildJsonObject {
                            files.sortedBy { it.name }.forEach { put(it.name, it.readText()) }
                        })
                    }
                }
            })
        }
        return JSON.encodeToString(JsonObject.serializer(), document)
    }

    /** Replaces the included local data with the backup. The app should restart afterwards. */
    fun restore(json: String): RestoreResult {
        val root = runCatching { JSON.parseToJsonElement(json).jsonObject }
            .getOrElse { throw InvalidBackupException("Not JSON") }
        if (root[KEY_FORMAT]?.jsonPrimitive?.content != FORMAT) {
            throw InvalidBackupException("Not a Soundnav backup")
        }
        val version = root[KEY_VERSION]?.jsonPrimitive?.intOrNull
            ?: throw InvalidBackupException("Missing version")
        if (version > VERSION) throw InvalidBackupException("Backup is from a newer Soundnav")

        val prefs = root[KEY_PREFS]?.jsonObject ?: JsonObject(emptyMap())
        val files = root[KEY_FILES]?.jsonObject ?: JsonObject(emptyMap())

        // Decode everything before writing, so a malformed backup changes nothing.
        val decodedPrefs = prefs.filterKeys { it in PREFERENCE_FILES }.mapValues { (name, value) ->
            decodePreferences(value.jsonObject).filterKeys { it !in EXCLUDED_KEYS[name].orEmpty() }
        }
        val decodedFiles = files.filterKeys { it in FILE_DIRECTORIES }.mapValues { (_, value) ->
            value.jsonObject.mapValues { it.value.jsonPrimitive.content }
                .filterKeys { isSafeFileName(it) }
        }

        decodedPrefs.forEach { (name, values) ->
            val target = prefsProvider(name)
            val keep = target.all.filterKeys { it in EXCLUDED_KEYS[name].orEmpty() }
            val editor = target.edit().clear()
            (keep + values).forEach { (key, value) -> editor.putTyped(key, value) }
            editor.commit()
        }
        decodedFiles.forEach { (dirName, entries) ->
            val dir = File(filesDir, dirName).apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            entries.forEach { (fileName, content) -> File(dir, fileName).writeText(content) }
        }
        return RestoreResult(preferenceFiles = decodedPrefs.size, files = decodedFiles.values.sumOf { it.size })
    }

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
            val value = obj["v"] ?: throw InvalidBackupException("Missing value for $key")
            when (obj["t"]?.jsonPrimitive?.content) {
                "s" -> value.jsonPrimitive.content
                "b" -> value.jsonPrimitive.booleanOrNull
                    ?: throw InvalidBackupException("Bad boolean for $key")
                "i" -> value.jsonPrimitive.int
                "l" -> value.jsonPrimitive.long
                "f" -> value.jsonPrimitive.float
                "ss" -> (value as JsonArray).map { it.jsonPrimitive.content }.toSet()
                else -> throw InvalidBackupException("Unknown type for $key")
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

    private fun isSafeFileName(name: String): Boolean =
        name.isNotBlank() && !name.contains('/') && !name.contains('\\') && name != "." && name != ".."

    companion object {
        const val FORMAT = "soundnav-backup"
        const val VERSION = 1

        private const val KEY_FORMAT = "format"
        private const val KEY_VERSION = "version"
        private const val KEY_APP_VERSION = "appVersion"
        private const val KEY_CREATED_AT = "createdAt"
        private const val KEY_PREFS = "preferences"
        private const val KEY_FILES = "files"

        /** SharedPreferences files that hold only local, non-secret data. */
        val PREFERENCE_FILES = listOf(
            "soundnav_app_prefs",
            "soundnav_locale_prefs",
            "soundnav_music_prefs",
            "soundnav_music_exclusions",
            "soundnav_audiobooks_prefs",
            "soundnav_stats_prefs",
            "soundnav_download_prefs",
            "soundnav_sleep_timer",
            "soundnav_home_sections",
            "soundnav_local_listening_stats",
            "soundnav_last_played_songs",
            "soundnav_last_played_audiobook",
            "soundnav_bookmark_notes",
            "soundnav_followed_artists",
            "soundnav_followed_authors",
            "soundnav_saved_notifications",
            "soundnav_search_history",
            "soundnav_update_prefs",
        )

        /** Transient state that must not travel between devices or installs. */
        val EXCLUDED_KEYS = mapOf(
            "soundnav_sleep_timer" to setOf(
                "timer_enabled",
                "idle_since_millis",
                "expires_at_millis",
                "auto_sleep_schedule_active",
            ),
            "soundnav_app_prefs" to setOf("notifications_permission_prompted", "last_bottom_tab"),
            "soundnav_update_prefs" to setOf("last_check_millis"),
        )

        /** Directories under filesDir that hold small local JSON documents. */
        val FILE_DIRECTORIES = listOf("playlist_overlays")

        private val JSON = Json { prettyPrint = true }
    }
}

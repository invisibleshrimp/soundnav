package se.soundnav.app.data.backup

import android.content.Context
import android.content.SharedPreferences
import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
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
    prefsProvider: (String) -> SharedPreferences,
    private val filesDir: File,
) {

    constructor(context: Context) : this(
        prefsProvider = { name ->
            context.applicationContext.getSharedPreferences(name, Context.MODE_PRIVATE)
        },
        filesDir = context.applicationContext.filesDir,
    )

    private val preferences = PreferenceSnapshots(prefsProvider)

    data class RestoreResult(val preferenceFiles: Int, val files: Int)

    class InvalidBackupException(message: String) : Exception(message)

    fun export(appVersion: String, createdAtMillis: Long = System.currentTimeMillis()): String {
        val document = buildJsonObject {
            put(KEY_FORMAT, FORMAT)
            put(KEY_VERSION, VERSION)
            put(KEY_APP_VERSION, appVersion)
            put(KEY_CREATED_AT, createdAtMillis)
            put(KEY_PREFS, preferences.capture(profile = false))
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
        val decodedPrefs = preferences.decode(prefs, profile = false)
        val decodedFiles = files.filterKeys { it in FILE_DIRECTORIES }.mapValues { (_, value) ->
            value.jsonObject.mapValues { it.value.jsonPrimitive.content }
                .filterKeys { isSafeFileName(it) }
        }

        preferences.restore(decodedPrefs, profile = false)
        decodedFiles.forEach { (dirName, entries) ->
            val dir = File(filesDir, dirName).apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            entries.forEach { (fileName, content) -> File(dir, fileName).writeText(content) }
        }
        return RestoreResult(preferenceFiles = decodedPrefs.size, files = decodedFiles.values.sumOf { it.size })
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

        /** Directories under filesDir that hold small local JSON documents. */
        val FILE_DIRECTORIES = listOf("playlist_overlays")

        private val JSON = Json { prettyPrint = true }
    }
}

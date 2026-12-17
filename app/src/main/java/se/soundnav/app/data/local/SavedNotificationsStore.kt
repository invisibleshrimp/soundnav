package se.soundnav.app.data.local

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class SavedNotificationKind {
    Album,
    Book,
}

data class SavedNotification(
    val id: String,
    val kind: SavedNotificationKind,
    val creatorName: String,
    val releaseTitle: String,
    val title: String,
    val body: String,
    val createdAtEpochMs: Long,
)

/** Inbox of followed-artist / followed-author release alerts for Settings → Notifications. */
class SavedNotificationsStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun all(): List<SavedNotification> {
        val raw = prefs.getString(KEY_ITEMS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { index ->
                array.getJSONObject(index).toSavedNotification()
            }
        }.getOrDefault(emptyList())
    }

    fun addAlbum(
        artistName: String,
        albumName: String,
        title: String,
        body: String,
        createdAtEpochMs: Long = System.currentTimeMillis(),
    ): List<SavedNotification> = add(
        SavedNotification(
            id = UUID.randomUUID().toString(),
            kind = SavedNotificationKind.Album,
            creatorName = artistName,
            releaseTitle = albumName,
            title = title,
            body = body,
            createdAtEpochMs = createdAtEpochMs,
        ),
    )

    fun addBook(
        authorName: String,
        bookTitle: String,
        title: String,
        body: String,
        createdAtEpochMs: Long = System.currentTimeMillis(),
    ): List<SavedNotification> = add(
        SavedNotification(
            id = UUID.randomUUID().toString(),
            kind = SavedNotificationKind.Book,
            creatorName = authorName,
            releaseTitle = bookTitle,
            title = title,
            body = body,
            createdAtEpochMs = createdAtEpochMs,
        ),
    )

    fun clear() {
        prefs.edit().remove(KEY_ITEMS).apply()
    }

    fun remove(id: String): List<SavedNotification> {
        val next = all().filterNot { it.id == id }
        save(next)
        return next
    }

    private fun add(item: SavedNotification): List<SavedNotification> {
        val next = (listOf(item) + all()).take(MAX_ITEMS)
        save(next)
        return next
    }

    private fun save(items: List<SavedNotification>) {
        val array = JSONArray()
        items.forEach { array.put(it.toJson()) }
        prefs.edit().putString(KEY_ITEMS, array.toString()).apply()
    }

    private fun SavedNotification.toJson(): JSONObject =
        JSONObject()
            .put("id", id)
            .put("kind", kind.name)
            .put("creatorName", creatorName)
            .put("releaseTitle", releaseTitle)
            .put("title", title)
            .put("body", body)
            .put("createdAtEpochMs", createdAtEpochMs)

    private fun JSONObject.toSavedNotification(): SavedNotification {
        val kindName = optString("kind", SavedNotificationKind.Album.name)
        val kind = runCatching { SavedNotificationKind.valueOf(kindName) }
            .getOrDefault(SavedNotificationKind.Album)
        return SavedNotification(
            id = optString("id", UUID.randomUUID().toString()),
            kind = kind,
            creatorName = optString("creatorName"),
            releaseTitle = optString("releaseTitle"),
            title = optString("title"),
            body = optString("body"),
            createdAtEpochMs = optLong("createdAtEpochMs", 0L),
        )
    }

    private companion object {
        const val PREFS_NAME = "soundnav_saved_notifications"
        const val KEY_ITEMS = "items_json"
        const val MAX_ITEMS = 100
    }
}

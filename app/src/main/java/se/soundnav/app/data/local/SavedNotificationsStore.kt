package se.soundnav.app.data.local

import android.content.Context
import android.content.SharedPreferences
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
enum class SavedNotificationKind {
    Album,
    Book,
}

@Serializable
data class SavedNotification(
    val id: String,
    val kind: SavedNotificationKind = SavedNotificationKind.Album,
    val creatorName: String = "",
    val releaseTitle: String = "",
    val title: String = "",
    val body: String = "",
    val createdAtEpochMs: Long = 0L,
    val isUnread: Boolean = false,
)

/** Shared inbox for followed-artist and followed-author releases. */
class SavedNotificationsStore internal constructor(private val prefs: SharedPreferences) {
    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
    )

    private val lock = Any()
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
    private val savedItems = MutableStateFlow(load())
    val items = savedItems.asStateFlow()

    fun addAlbum(
        artistName: String,
        albumName: String,
        title: String,
        body: String,
        createdAtEpochMs: Long = System.currentTimeMillis(),
    ) = add(SavedNotificationKind.Album, artistName, albumName, title, body, createdAtEpochMs)

    fun addBook(
        authorName: String,
        bookTitle: String,
        title: String,
        body: String,
        createdAtEpochMs: Long = System.currentTimeMillis(),
    ) = add(SavedNotificationKind.Book, authorName, bookTitle, title, body, createdAtEpochMs)

    fun clear() = update { emptyList() }

    fun remove(id: String) = update { items -> items.filterNot { it.id == id } }

    fun markSeen(ids: Set<String>) = update { items ->
        items.map { item ->
            if (item.isUnread && item.id in ids) item.copy(isUnread = false) else item
        }
    }

    private fun add(
        kind: SavedNotificationKind,
        creatorName: String,
        releaseTitle: String,
        title: String,
        body: String,
        createdAtEpochMs: Long,
    ) {
        val item = SavedNotification(
            id = UUID.randomUUID().toString(),
            kind = kind,
            creatorName = creatorName,
            releaseTitle = releaseTitle,
            title = title,
            body = body,
            createdAtEpochMs = createdAtEpochMs,
            isUnread = true,
        )
        update { items -> (listOf(item) + items).take(MAX_ITEMS) }
    }

    private fun update(transform: (List<SavedNotification>) -> List<SavedNotification>) {
        synchronized(lock) {
            val current = savedItems.value
            val next = transform(current)
            if (current == next) return
            val edit = prefs.edit()
            if (next.isEmpty()) edit.remove(KEY_ITEMS) else edit.putString(KEY_ITEMS, json.encodeToString(next))
            edit.apply()
            savedItems.value = next
        }
    }

    private fun load(): List<SavedNotification> {
        val raw = prefs.getString(KEY_ITEMS, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<SavedNotification>>(raw) }.getOrDefault(emptyList())
    }

    private companion object {
        const val PREFS_NAME = "soundnav_saved_notifications"
        const val KEY_ITEMS = "items_json"
        const val MAX_ITEMS = 100
    }
}

package se.soundnav.app.data.local

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class FollowedAuthor(
    val id: String,
    val name: String,
    /** Open Library author key, e.g. OL23919A (without /authors/ prefix). */
    val openLibraryKey: String? = null,
)

/**
 * Local follow list for audiobook authors.
 * New-release notifications use Open Library (internet), not Audiobookshelf.
 */
class FollowedAuthorsStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getFollowed(): List<FollowedAuthor> {
        val raw = prefs.getString(KEY_FOLLOWED, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val name = obj.optString("name").trim()
                    val olKey = obj.optString("openLibraryKey").trim().takeIf { it.isNotEmpty() }
                    if (id.isNotEmpty()) {
                        add(
                            FollowedAuthor(
                                id = id,
                                name = name.ifBlank { id },
                                openLibraryKey = olKey,
                            ),
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun isFollowed(authorId: String): Boolean {
        val id = authorId.trim()
        if (id.isEmpty()) return false
        return getFollowed().any { it.id == id }
    }

    fun follow(authorId: String, name: String, openLibraryKey: String? = null) {
        val id = authorId.trim()
        if (id.isEmpty()) return
        val current = getFollowed().filterNot { it.id == id }
        val updated = listOf(
            FollowedAuthor(
                id = id,
                name = name.trim().ifBlank { id },
                openLibraryKey = openLibraryKey?.trim()?.takeIf { it.isNotEmpty() },
            ),
        ) + current
        saveFollowed(updated.take(MAX_FOLLOWED))
    }

    fun updateOpenLibraryKey(authorId: String, openLibraryKey: String) {
        val id = authorId.trim()
        val key = openLibraryKey.trim().removePrefix("/authors/")
        if (id.isEmpty() || key.isEmpty()) return
        saveFollowed(
            getFollowed().map { author ->
                if (author.id == id) author.copy(openLibraryKey = key) else author
            },
        )
    }

    fun unfollow(authorId: String) {
        val id = authorId.trim()
        if (id.isEmpty()) return
        saveFollowed(getFollowed().filterNot { it.id == id })
        prefs.edit().remove(worksKey(id)).apply()
    }

    fun getKnownWorkIds(authorId: String): Set<String> {
        return prefs.getStringSet(worksKey(authorId), emptySet()).orEmpty()
    }

    fun setKnownWorkIds(authorId: String, workIds: Set<String>) {
        prefs.edit().putStringSet(worksKey(authorId), workIds).apply()
    }

    fun addKnownWorkIds(authorId: String, workIds: Collection<String>) {
        setKnownWorkIds(authorId, getKnownWorkIds(authorId) + workIds)
    }

    private fun saveFollowed(authors: List<FollowedAuthor>) {
        val array = JSONArray()
        authors.forEach { author ->
            array.put(
                JSONObject()
                    .put("id", author.id)
                    .put("name", author.name)
                    .put("openLibraryKey", author.openLibraryKey.orEmpty()),
            )
        }
        prefs.edit().putString(KEY_FOLLOWED, array.toString()).apply()
    }

    private fun worksKey(authorId: String): String = "$KEY_WORKS_PREFIX$authorId"

    private companion object {
        const val PREFS_NAME = "soundnav_followed_authors"
        const val KEY_FOLLOWED = "followed_authors_json"
        const val KEY_WORKS_PREFIX = "known_works_"
        const val MAX_FOLLOWED = 200
    }
}

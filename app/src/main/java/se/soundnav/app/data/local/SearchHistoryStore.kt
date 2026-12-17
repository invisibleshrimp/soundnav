package se.soundnav.app.data.local

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import java.util.Locale

class SearchHistoryStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun recentQueries(): List<String> {
        val savedQueries = prefs.getString(KEY_RECENT_QUERIES, null) ?: return emptyList()
        return runCatching {
            JSONArray(savedQueries).let { queries ->
                List(queries.length()) { index -> queries.getString(index) }
            }
        }.getOrDefault(emptyList())
    }

    fun add(query: String): List<String> {
        val normalizedQuery = query.trim()
        if (normalizedQuery.isEmpty()) return recentQueries()

        val queries = (listOf(normalizedQuery) + recentQueries())
            .distinctBy { it.lowercase(Locale.ROOT) }
            .take(MAX_RECENT_QUERIES)
        save(queries)
        return queries
    }

    fun remove(query: String): List<String> {
        val queries = recentQueries().filterNot { it.equals(query, ignoreCase = true) }
        save(queries)
        return queries
    }

    fun clear() {
        prefs.edit().remove(KEY_RECENT_QUERIES).apply()
    }

    private fun save(queries: List<String>) {
        val serializedQueries = JSONArray().apply {
            queries.forEach(::put)
        }.toString()
        prefs.edit().putString(KEY_RECENT_QUERIES, serializedQueries).apply()
    }

    private companion object {
        const val PREFS_NAME = "soundnav_search_history"
        const val KEY_RECENT_QUERIES = "recent_queries"
        const val MAX_RECENT_QUERIES = 10
    }
}

package se.soundnav.app.data.network

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.time.LocalDate
import java.util.concurrent.TimeUnit

data class OnlineAuthorMatch(
    val openLibraryKey: String,
    val name: String,
)

data class OnlineAuthorWork(
    val id: String,
    val title: String,
    val firstPublishYear: Int?,
)

/**
 * Open Library lookups for followed-author new-book notifications.
 */
class OpenLibraryAuthorClient(
    private val userAgent: String,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build(),
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private var lastRequestAtMs: Long = 0L

    suspend fun findAuthor(name: String): OnlineAuthorMatch? = withContext(Dispatchers.IO) {
        val queryName = name.trim()
        if (queryName.isBlank()) return@withContext null
        val url = "https://openlibrary.org/search/authors.json".toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("q", queryName)
            ?.addQueryParameter("limit", "5")
            ?.build()
            ?.toString()
            ?: return@withContext null
        val root = getJson(url) ?: return@withContext null
        val docs = root["docs"]?.jsonArray.orEmpty()
        val exact = docs.firstOrNull { element ->
            element.jsonObject["name"]?.jsonPrimitive?.contentOrNull
                ?.equals(queryName, ignoreCase = true) == true
        } ?: docs.firstOrNull()
        val obj = exact?.jsonObject ?: return@withContext null
        val key = obj["key"]?.jsonPrimitive?.contentOrNull
            ?.removePrefix("/authors/")
            ?.takeIf { it.isNotBlank() }
            ?: return@withContext null
        val resolvedName = obj["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: queryName
        OnlineAuthorMatch(openLibraryKey = key, name = resolvedName)
    }

    suspend fun recentWorks(
        openLibraryAuthorKey: String,
        limit: Int = 40,
    ): List<OnlineAuthorWork> = withContext(Dispatchers.IO) {
        val key = openLibraryAuthorKey.removePrefix("/authors/")
        if (key.isBlank()) return@withContext emptyList()
        // Search works by author key, newest first.
        val url = "https://openlibrary.org/search.json".toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("author_key", key)
            ?.addQueryParameter("sort", "new")
            ?.addQueryParameter("limit", limit.coerceIn(1, 100).toString())
            ?.addQueryParameter("fields", "key,title,first_publish_year,author_key,author_name")
            ?.build()
            ?.toString()
            ?: return@withContext emptyList()
        val root = getJson(url) ?: return@withContext emptyList()
        val docs = root["docs"]?.jsonArray.orEmpty()
        docs.mapNotNull { element ->
            val obj = element.jsonObject
            val id = obj["key"]?.jsonPrimitive?.contentOrNull
                ?.removePrefix("/works/")
                ?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            val title = obj["title"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            OnlineAuthorWork(
                id = id,
                title = title,
                firstPublishYear = obj["first_publish_year"]?.jsonPrimitive?.intOrNull,
            )
        }
    }

    fun filterRecentlyPublished(
        works: List<OnlineAuthorWork>,
        withinYears: Int = 1,
        today: LocalDate = LocalDate.now(),
    ): List<OnlineAuthorWork> {
        val earliestYear = today.year - withinYears
        return works.filter { work ->
            val year = work.firstPublishYear ?: return@filter false
            year >= earliestYear && year <= today.year + 1
        }
    }

    private suspend fun getJson(url: String): kotlinx.serialization.json.JsonObject? {
        throttle()
        return try {
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", userAgent)
                .get()
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.w(TAG, "Open Library HTTP ${response.code} for $url")
                    return null
                }
                val body = response.body?.string().orEmpty()
                json.parseToJsonElement(body).jsonObject
            }
        } catch (error: Exception) {
            Log.w(TAG, "Open Library request failed", error)
            null
        }
    }

    private suspend fun throttle() {
        val elapsed = System.currentTimeMillis() - lastRequestAtMs
        if (elapsed < MIN_INTERVAL_MS) {
            delay(MIN_INTERVAL_MS - elapsed)
        }
        lastRequestAtMs = System.currentTimeMillis()
    }

    private companion object {
        const val TAG = "OpenLibraryAuthors"
        const val MIN_INTERVAL_MS = 800L
    }
}

package se.soundnav.app.data.network

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

data class OnlineArtistMatch(
    val mbid: String,
    val name: String,
)

data class OnlineReleaseGroup(
    val id: String,
    val title: String,
    val primaryType: String?,
    val firstReleaseDate: String?,
)

/**
 * MusicBrainz lookups for followed-artist new-release notifications.
 * Respects the 1 request/second guideline with spacing between calls.
 */
class MusicBrainzReleaseClient(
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

    suspend fun findArtist(name: String): OnlineArtistMatch? = withContext(Dispatchers.IO) {
        val queryName = name.trim()
        if (queryName.isBlank()) return@withContext null
        val url = "$BASE/artist/".toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("query", "artist:\"$queryName\"")
            ?.addQueryParameter("fmt", "json")
            ?.addQueryParameter("limit", "5")
            ?.build()
            ?.toString()
            ?: return@withContext null
        val root = getJson(url) ?: return@withContext null
        val artists = root["artists"]?.jsonArray.orEmpty()
        val exact = artists.firstOrNull { element ->
            element.jsonObject["name"]?.jsonPrimitive?.contentOrNull
                ?.equals(queryName, ignoreCase = true) == true
        } ?: artists.firstOrNull()
        val obj = exact?.jsonObject ?: return@withContext null
        val mbid = obj["id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: return@withContext null
        val resolvedName = obj["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: queryName
        OnlineArtistMatch(mbid = mbid, name = resolvedName)
    }

    suspend fun recentReleaseGroups(
        artistMbid: String,
        limit: Int = 25,
    ): List<OnlineReleaseGroup> = withContext(Dispatchers.IO) {
        val url = "$BASE/release-group".toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("artist", artistMbid)
            ?.addQueryParameter("type", "album|ep|single")
            ?.addQueryParameter("limit", limit.coerceIn(1, 100).toString())
            ?.addQueryParameter("offset", "0")
            ?.addQueryParameter("fmt", "json")
            ?.build()
            ?.toString()
            ?: return@withContext emptyList()
        val root = getJson(url) ?: return@withContext emptyList()
        val groups = root["release-groups"]?.jsonArray.orEmpty()
        groups.mapNotNull { element ->
            val obj = element.jsonObject
            val id = obj["id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            val title = obj["title"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            OnlineReleaseGroup(
                id = id,
                title = title,
                primaryType = obj["primary-type"]?.jsonPrimitive?.contentOrNull,
                firstReleaseDate = obj["first-release-date"]?.jsonPrimitive?.contentOrNull,
            )
        }.sortedByDescending { parseDate(it.firstReleaseDate) ?: LocalDate.MIN }
    }

    /** Releases first published within [withinDays] (inclusive of today). */
    fun filterRecentlyReleased(
        groups: List<OnlineReleaseGroup>,
        withinDays: Long = 30,
        today: LocalDate = LocalDate.now(),
    ): List<OnlineReleaseGroup> {
        val earliest = today.minusDays(withinDays)
        return groups.filter { group ->
            val date = parseDate(group.firstReleaseDate) ?: return@filter false
            !date.isBefore(earliest) && !date.isAfter(today.plusDays(1))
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
                    Log.w(TAG, "MusicBrainz HTTP ${response.code} for $url")
                    return null
                }
                val body = response.body?.string().orEmpty()
                json.parseToJsonElement(body).jsonObject
            }
        } catch (error: Exception) {
            Log.w(TAG, "MusicBrainz request failed", error)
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

    private fun parseDate(value: String?): LocalDate? {
        if (value.isNullOrBlank()) return null
        return runCatching { LocalDate.parse(value, DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()
            ?: runCatching { LocalDate.parse("$value-01", DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()
            ?: runCatching { LocalDate.parse("$value-01-01", DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()
    }

    private companion object {
        const val TAG = "MusicBrainzReleases"
        const val BASE = "https://musicbrainz.org/ws/2"
        const val MIN_INTERVAL_MS = 1_100L
    }
}

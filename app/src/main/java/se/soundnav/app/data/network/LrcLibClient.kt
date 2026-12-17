package se.soundnav.app.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Fetches plain lyrics from [lrclib.net](https://lrclib.net/docs).
 * No API key required; identify the client with a descriptive User-Agent.
 */
class LrcLibClient(
    private val userAgent: String,
    private val httpClient: OkHttpClient = OkHttpClient.Builder().build(),
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    suspend fun getPlainLyrics(
        artist: String?,
        title: String?,
        durationSeconds: Int? = null,
    ): String? = withContext(Dispatchers.IO) {
        val artistName = artist?.trim().orEmpty()
        val trackName = title?.trim().orEmpty()
        if (artistName.isBlank() || trackName.isBlank()) return@withContext null

        val urlBuilder = BASE_URL.toHttpUrlOrNull()?.newBuilder()
            ?: return@withContext null
        urlBuilder
            .addQueryParameter("artist_name", artistName)
            .addQueryParameter("track_name", trackName)
        val duration = durationSeconds?.takeIf { it in 1..3600 }
        if (duration != null) {
            urlBuilder.addQueryParameter("duration", duration.toString())
        }

        val request = Request.Builder()
            .url(urlBuilder.build())
            .header("Accept", "application/json")
            .header("User-Agent", userAgent)
            .get()
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (response.code == 404) return@withContext null
            if (!response.isSuccessful) return@withContext null
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return@withContext null
            val record = runCatching {
                json.decodeFromString(LrcLibRecord.serializer(), body)
            }.getOrNull() ?: return@withContext null
            if (record.instrumental) return@withContext null
            val plain = record.plainLyrics?.takeIf { it.isNotBlank() }
                ?: record.syncedLyrics?.takeIf { it.isNotBlank() }
                ?: return@withContext null
            LyricsText.normalize(plain).ifBlank { null }
        }
    }

    @Serializable
    private data class LrcLibRecord(
        val plainLyrics: String? = null,
        val syncedLyrics: String? = null,
        val instrumental: Boolean = false,
    )

    private companion object {
        const val BASE_URL = "https://lrclib.net/api/get"
    }
}

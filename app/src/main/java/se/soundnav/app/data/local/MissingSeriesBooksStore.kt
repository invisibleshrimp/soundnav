package se.soundnav.app.data.local

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import se.soundnav.app.data.metadata.RemoteSeriesBook
import java.io.File

@Serializable
data class MissingSeriesBooksCache(
    val seriesId: String,
    val seriesNameQuery: String,
    val books: List<RemoteSeriesBook> = emptyList(),
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
)

/**
 * Persists online missing-series lookup results so series screens can reopen without refetching.
 * Manual "Search for missing books" writes a fresh entry.
 */
class MissingSeriesBooksStore(context: Context) {

    private val dir = File(context.applicationContext.filesDir, "missing_series_books").apply { mkdirs() }
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun get(seriesId: String): MissingSeriesBooksCache? {
        val file = fileFor(seriesId)
        if (!file.exists()) return null
        return runCatching {
            json.decodeFromString(MissingSeriesBooksCache.serializer(), file.readText())
        }.getOrNull()
    }

    fun save(cache: MissingSeriesBooksCache) {
        fileFor(cache.seriesId).writeText(
            json.encodeToString(MissingSeriesBooksCache.serializer(), cache),
        )
    }

    fun save(
        seriesId: String,
        seriesNameQuery: String,
        books: List<RemoteSeriesBook>,
    ) {
        save(
            MissingSeriesBooksCache(
                seriesId = seriesId,
                seriesNameQuery = seriesNameQuery.trim(),
                books = books,
                updatedAtEpochMs = System.currentTimeMillis(),
            ),
        )
    }

    fun remove(seriesId: String) {
        fileFor(seriesId).delete()
    }

    private fun fileFor(seriesId: String): File {
        val safe = seriesId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(dir, "$safe.json")
    }
}

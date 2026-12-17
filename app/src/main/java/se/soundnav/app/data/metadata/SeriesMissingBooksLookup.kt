package se.soundnav.app.data.metadata

import android.util.Log
import kotlinx.coroutines.Dispatchers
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
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

import kotlinx.serialization.Serializable

@Serializable
data class RemoteSeriesBook(
    val key: String,
    val title: String,
    val author: String? = null,
    val sequence: String? = null,
    val firstPublishYear: Int? = null,
)

enum class SeriesLookupSource(val storageKey: String) {
    Hardcover("hardcover"),
    Goodreads("goodreads"),
    OpenLibrary("open_library"),
    GoogleBooks("google_books"),
}

sealed class SeriesLookupResult {
    data class Found(val books: List<RemoteSeriesBook>) : SeriesLookupResult()
    data object Empty : SeriesLookupResult()
    data object NetworkUnavailable : SeriesLookupResult()
    data class ProviderError(val detail: String?) : SeriesLookupResult()
}

/**
 * Looks up known titles in a book series from public web catalogs (informational only).
 *
 * Primary: Hardcover series pages (JSON-LD BookSeries).
 * Fallbacks: Goodreads, Open Library, Google Books.
 */
class SeriesMissingBooksLookup(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .callTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build(),
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val cache = ConcurrentHashMap<String, SeriesLookupResult>()

    suspend fun findSeriesBooks(
        seriesName: String,
        authorHint: String?,
        enabledSources: Set<SeriesLookupSource> = SeriesLookupSource.entries.toSet(),
        bypassCache: Boolean = false,
    ): SeriesLookupResult = withContext(Dispatchers.IO) {
        val trimmedSeries = seriesName.trim()
        if (trimmedSeries.isBlank()) return@withContext SeriesLookupResult.Empty
        val sources = SeriesLookupSource.entries.filter { it in enabledSources }
        if (sources.isEmpty()) {
            return@withContext SeriesLookupResult.ProviderError("No catalog sources enabled")
        }
        val sourceKey = sources.joinToString(",") { it.storageKey }
        val cacheKey =
            "${trimmedSeries.lowercase()}|${authorHint.orEmpty().trim().lowercase()}|$sourceKey"
        if (!bypassCache) {
            cache[cacheKey]?.let { return@withContext it }
        }

        var sawNetworkFailure = false
        var lastProviderError: String? = null
        val merged = linkedMapOf<String, RemoteSeriesBook>()

        fun absorb(result: SeriesLookupResult) {
            when (result) {
                is SeriesLookupResult.Found -> {
                    result.books.forEach { book ->
                        val dedupe = book.sequence?.takeIf { it.isNotBlank() }
                            ?: SeriesTitleMatcher.normalizeTitle(book.title, trimmedSeries)
                        if (dedupe.isNotBlank()) merged.putIfAbsent(dedupe, book)
                    }
                }
                is SeriesLookupResult.NetworkUnavailable -> sawNetworkFailure = true
                is SeriesLookupResult.ProviderError -> lastProviderError = result.detail
                SeriesLookupResult.Empty -> Unit
            }
        }

        for (source in sources) {
            val result = when (source) {
                SeriesLookupSource.Hardcover -> findViaHardcover(trimmedSeries, authorHint)
                SeriesLookupSource.Goodreads -> findViaGoodreads(trimmedSeries, authorHint)
                SeriesLookupSource.OpenLibrary -> findViaOpenLibrary(trimmedSeries, authorHint)
                SeriesLookupSource.GoogleBooks -> findViaGoogleBooks(trimmedSeries, authorHint)
            }
            absorb(result)
            // Prefer a quick win when the primary catalog already returned a solid list.
            if (source == SeriesLookupSource.Hardcover && merged.size >= 3) {
                break
            }
        }

        val resolved = when {
            merged.isNotEmpty() -> SeriesLookupResult.Found(sortRemoteBooks(merged.values.toList()))
            sawNetworkFailure && lastProviderError == null -> SeriesLookupResult.NetworkUnavailable
            lastProviderError != null -> SeriesLookupResult.ProviderError(lastProviderError)
            else -> SeriesLookupResult.Empty
        }
        cache[cacheKey] = resolved
        resolved
    }

    private fun findViaHardcover(
        seriesName: String,
        authorHint: String?,
    ): SeriesLookupResult {
        val slugs = hardcoverSlugCandidates(seriesName, authorHint)
        var networkFailure = false
        for (slug in slugs) {
            val url = "https://hardcover.app/series/$slug"
            when (val fetch = fetchHtml(url)) {
                is HtmlFetch.Ok -> {
                    if (isSoftBlocked(fetch.body) || isBlockedOrErrorPage(fetch.body)) {
                        continue
                    }
                    val books = parseHardcoverSeriesHtml(fetch.body, seriesName, authorHint)
                    if (books.isNotEmpty()) {
                        return SeriesLookupResult.Found(books)
                    }
                }
                is HtmlFetch.HttpError -> {
                    if (fetch.code in 500..599) {
                        return SeriesLookupResult.ProviderError("Hardcover HTTP ${fetch.code}")
                    }
                    // 404 → try next slug
                }
                HtmlFetch.NetworkError -> networkFailure = true
            }
        }
        return if (networkFailure) {
            SeriesLookupResult.NetworkUnavailable
        } else {
            SeriesLookupResult.Empty
        }
    }

    private fun hardcoverSlugCandidates(seriesName: String, authorHint: String?): List<String> {
        val base = slugify(seriesName)
        if (base.isBlank()) return emptyList()
        val out = linkedSetOf<String>()
        if (!authorHint.isNullOrBlank()) {
            val authorSlug = slugify(authorHint)
            if (authorSlug.isNotBlank()) {
                out += "$base-$authorSlug"
            }
            val parts = authorHint.trim().split(Regex("""\s+""")).filter { it.isNotBlank() }
            if (parts.size >= 2) {
                out += "$base-${slugify(parts.first())}-${slugify(parts.last())}"
            }
            val last = parts.lastOrNull()?.let(::slugify).orEmpty()
            if (last.isNotBlank()) {
                out += "$base-$last"
            }
        }
        out += base
        val compact = seriesName.lowercase().replace(Regex("""[^a-z0-9]+"""), "")
        if (compact.isNotBlank() && compact != base) {
            out += compact
        }
        return out.toList()
    }

    private fun parseHardcoverSeriesHtml(
        html: String,
        seriesName: String,
        authorHint: String?,
    ): List<RemoteSeriesBook> {
        val seen = linkedSetOf<String>()
        val out = mutableListOf<RemoteSeriesBook>()
        for (match in HARDCOVER_LD_JSON.findAll(html)) {
            val raw = decodeHtmlEntities(match.groupValues[1])
            val root = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()
                ?: continue
            val type = root["@type"]?.jsonPrimitive?.contentOrNull.orEmpty()
            if (!type.equals("BookSeries", ignoreCase = true)) continue
            val catalogSeries = root["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
            if (catalogSeries.isNotBlank() && !seriesNamesCloseEnough(catalogSeries, seriesName)) {
                continue
            }
            val seriesAuthors = jsonLdPersonNames(root["author"])
            if (!authorHint.isNullOrBlank() && !authorsMatchHint(authorHint, seriesAuthors)) {
                continue
            }
            val parts = root["hasPart"]?.jsonArray ?: continue
            for (element in parts) {
                val book = element.jsonObject
                val title = cleanBookTitle(
                    book["name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(),
                )
                if (title.isBlank() || isExcludedTitle(title)) continue
                val bookAuthors = jsonLdPersonNames(book["author"]).ifEmpty { seriesAuthors }
                if (!authorHint.isNullOrBlank() &&
                    bookAuthors.isNotEmpty() &&
                    !authorsMatchHint(authorHint, bookAuthors)
                ) {
                    continue
                }
                val sequence = book["position"]?.jsonPrimitive?.contentOrNull
                    ?.let { SeriesTitleMatcher.normalizeSequence(it) }
                val author = bookAuthors.firstOrNull() ?: authorHint
                val year = book["datePublished"]?.jsonPrimitive?.contentOrNull
                    ?.take(4)
                    ?.toIntOrNull()
                val dedupe = sequence?.takeIf { it.isNotBlank() }
                    ?: SeriesTitleMatcher.normalizeTitle(title, seriesName)
                if (dedupe.isBlank() || !seen.add(dedupe)) continue
                out += RemoteSeriesBook(
                    key = "hc:$dedupe:${title.lowercase()}",
                    title = title,
                    author = author,
                    sequence = sequence,
                    firstPublishYear = year,
                )
            }
        }
        return sortRemoteBooks(out)
    }

    private fun findViaGoodreads(
        seriesName: String,
        authorHint: String?,
    ): SeriesLookupResult {
        val searchQuery = buildString {
            append(seriesName)
            if (!authorHint.isNullOrBlank()) {
                append(' ')
                append(authorHint.trim())
            }
        }
        val searchUrl = "https://www.goodreads.com/search".toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("q", searchQuery)
            ?.addQueryParameter("search_type", "books")
            ?.build()
            ?.toString()
            ?: return SeriesLookupResult.Empty

        return when (val fetch = fetchHtml(searchUrl)) {
            is HtmlFetch.Ok -> {
                if (isSoftBlocked(fetch.body) || isBlockedOrErrorPage(fetch.body)) {
                    return SeriesLookupResult.ProviderError("Goodreads blocked/unavailable")
                }
                val fromSearch = parseGoodreadsSearchTitles(fetch.body, seriesName, authorHint)
                val seriesPath = GOODREADS_SERIES_PATH.find(fetch.body)?.value
                    ?: findSeriesPathFromFirstBook(fetch.body, seriesName)
                val fromSeries = if (seriesPath != null) {
                    when (val seriesFetch = fetchHtml("https://www.goodreads.com$seriesPath")) {
                        is HtmlFetch.Ok -> {
                            if (isSoftBlocked(seriesFetch.body) || isBlockedOrErrorPage(seriesFetch.body)) {
                                emptyList()
                            } else {
                                parseGoodreadsSeriesPage(seriesFetch.body, seriesName, authorHint)
                            }
                        }
                        else -> emptyList()
                    }
                } else {
                    emptyList()
                }
                val merged = linkedMapOf<String, RemoteSeriesBook>()
                (fromSeries + fromSearch).forEach { book ->
                    val dedupe = book.sequence?.takeIf { it.isNotBlank() }
                        ?: SeriesTitleMatcher.normalizeTitle(book.title, seriesName)
                    if (dedupe.isNotBlank()) merged.putIfAbsent(dedupe, book)
                }
                if (merged.isNotEmpty()) {
                    SeriesLookupResult.Found(sortRemoteBooks(merged.values.toList()))
                } else {
                    SeriesLookupResult.Empty
                }
            }
            is HtmlFetch.HttpError -> {
                if (fetch.code in 500..599 || fetch.code == 202 || fetch.code == 429) {
                    SeriesLookupResult.ProviderError("Goodreads HTTP ${fetch.code}")
                } else {
                    SeriesLookupResult.Empty
                }
            }
            HtmlFetch.NetworkError -> SeriesLookupResult.NetworkUnavailable
        }
    }

    private fun findSeriesPathFromFirstBook(searchHtml: String, seriesName: String): String? {
        val bookPath = GOODREADS_BOOK_PATH.findAll(searchHtml)
            .map { it.value }
            .firstOrNull { path ->
                val around = searchHtml.indexOf(path).takeIf { it >= 0 } ?: return@firstOrNull false
                val window = searchHtml.substring(around, (around + 500).coerceAtMost(searchHtml.length))
                seriesNamesCloseEnough(
                    SERIES_IN_PAREN.find(window)?.groupValues?.getOrNull(1).orEmpty(),
                    seriesName,
                ) || window.contains(seriesName, ignoreCase = true)
            } ?: return null
        return when (val bookFetch = fetchHtml("https://www.goodreads.com$bookPath")) {
            is HtmlFetch.Ok -> GOODREADS_SERIES_PATH.find(bookFetch.body)?.value
            else -> null
        }
    }

    private fun parseGoodreadsSearchTitles(
        html: String,
        seriesName: String,
        authorHint: String?,
    ): List<RemoteSeriesBook> {
        val seen = linkedSetOf<String>()
        val out = mutableListOf<RemoteSeriesBook>()
        for (match in GOODREADS_ITEM_NAME.findAll(html)) {
            val raw = decodeHtmlEntities(match.groupValues[1]).trim()
            addSeriesTitledBook(raw, seriesName, authorHint, seen, out, source = "gr-search")
        }
        return sortRemoteBooks(out)
    }

    private fun parseGoodreadsSeriesPage(
        html: String,
        seriesName: String,
        authorHint: String?,
    ): List<RemoteSeriesBook> {
        val seen = linkedSetOf<String>()
        val out = mutableListOf<RemoteSeriesBook>()
        val decoded = decodeHtmlEntities(html)
        for (match in GOODREADS_JSON_TITLE.findAll(decoded)) {
            val raw = match.groupValues[1]
                .replace("\\u003c", "<")
                .replace("\\u003e", ">")
                .replace("\\\"", "\"")
                .trim()
            addSeriesTitledBook(raw, seriesName, authorHint, seen, out, source = "gr-series")
        }
        for (match in GOODREADS_ITEM_NAME.findAll(html)) {
            val raw = decodeHtmlEntities(match.groupValues[1]).trim()
            addSeriesTitledBook(raw, seriesName, authorHint, seen, out, source = "gr-series")
        }
        return sortRemoteBooks(out)
    }

    private fun addSeriesTitledBook(
        rawTitle: String,
        seriesName: String,
        authorHint: String?,
        seen: MutableSet<String>,
        out: MutableList<RemoteSeriesBook>,
        source: String,
    ) {
        if (rawTitle.isBlank() || isExcludedTitle(rawTitle)) return
        val match = SERIES_NUMBERED_TITLE.find(rawTitle) ?: return
        val title = cleanBookTitle(match.groupValues[1].trim())
        val seriesInTitle = match.groupValues[2].trim()
        val sequence = SeriesTitleMatcher.normalizeSequence(match.groupValues[3])
        if (title.isBlank()) return
        if (!seriesNamesCloseEnough(seriesInTitle, seriesName)) return
        val dedupe = sequence.ifBlank { SeriesTitleMatcher.normalizeTitle(title, seriesName) }
        if (dedupe.isBlank() || !seen.add(dedupe)) return
        out += RemoteSeriesBook(
            key = "$source:$sequence:${title.lowercase()}",
            title = title,
            author = authorHint,
            sequence = sequence,
            firstPublishYear = null,
        )
    }

    private fun findViaOpenLibrary(
        seriesName: String,
        authorHint: String?,
    ): SeriesLookupResult {
        val safeSeries = seriesName.replace("\"", "")
        val safeAuthor = authorHint?.trim()?.replace("\"", "").orEmpty()
        val queries = buildList {
            add("\"$safeSeries\"")
            if (safeAuthor.isNotBlank()) add("\"$safeSeries\" author:\"$safeAuthor\"")
        }
        val merged = linkedMapOf<String, RemoteSeriesBook>()
        var networkFailure = false
        var providerError: String? = null
        for (query in queries.distinct()) {
            when (val page = runOpenLibraryQuery(query, seriesName)) {
                is ProviderPage.Ok -> page.books.forEach { merged.putIfAbsent(it.key, it) }
                is ProviderPage.HttpError -> {
                    if (page.code in 500..599 || page.code == 429) {
                        providerError = "Open Library HTTP ${page.code}"
                        break
                    }
                }
                ProviderPage.NetworkError -> {
                    networkFailure = true
                    break
                }
            }
            if (merged.size >= 8) break
        }
        if (merged.isNotEmpty()) {
            return SeriesLookupResult.Found(sortRemoteBooks(merged.values.toList()))
        }
        return when {
            networkFailure -> SeriesLookupResult.NetworkUnavailable
            providerError != null -> SeriesLookupResult.ProviderError(providerError)
            else -> SeriesLookupResult.Empty
        }
    }

    private fun runOpenLibraryQuery(query: String, seriesName: String): ProviderPage {
        val url = "https://openlibrary.org/search.json".toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("q", query)
            ?.addQueryParameter("limit", "40")
            ?.addQueryParameter(
                "fields",
                "key,title,author_name,first_publish_year,edition_count,subject",
            )
            ?.build()
            ?.toString()
            ?: return ProviderPage.NetworkError
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .get()
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@use ProviderPage.HttpError(response.code)
                }
                val body = response.body?.string().orEmpty()
                ProviderPage.Ok(parseOpenLibraryDocs(body, seriesName))
            }
        } catch (error: Exception) {
            Log.w(TAG, "Open Library query failed: $query", error)
            ProviderPage.NetworkError
        }
    }

    private fun parseOpenLibraryDocs(body: String, seriesName: String): List<RemoteSeriesBook> {
        val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
            ?: return emptyList()
        val docs = root["docs"]?.jsonArray ?: return emptyList()
        val seenTitles = linkedSetOf<String>()
        val results = mutableListOf<RemoteSeriesBook>()
        for (element in docs) {
            val doc = element.jsonObject
            val title = doc["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (title.isBlank() || isExcludedTitle(title)) continue
            val authors = doc["author_name"]?.jsonArray
                ?.mapNotNull { it.jsonPrimitive.contentOrNull?.trim()?.takeIf(String::isNotBlank) }
                .orEmpty()
            val author = authors.firstOrNull()
            val sequence = SeriesTitleMatcher.sequenceFromTitle(title, seriesName)
            val normalized = SeriesTitleMatcher.normalizeTitle(title, seriesName)
            val dedupeKey = normalized.ifBlank {
                sequence?.let { "seq:$it" } ?: "raw:${title.lowercase()}"
            }
            if (!seenTitles.add(dedupeKey)) continue
            val key = doc["key"]?.jsonPrimitive?.contentOrNull
                ?: "title:${normalized.ifBlank { title.lowercase() }}"
            results += RemoteSeriesBook(
                key = "ol:$key",
                title = title,
                author = author,
                sequence = sequence,
                firstPublishYear = doc["first_publish_year"]?.jsonPrimitive?.intOrNull,
            )
        }
        return results
    }

    private fun findViaGoogleBooks(
        seriesName: String,
        authorHint: String?,
    ): SeriesLookupResult {
        val safeSeries = seriesName.replace("\"", "")
        val safeAuthor = authorHint?.trim()?.replace("\"", "").orEmpty()
        val query = if (safeAuthor.isNotBlank()) {
            "\"$safeSeries\" inauthor:\"$safeAuthor\""
        } else {
            "\"$safeSeries\""
        }
        return when (val page = runGoogleBooksQuery(query, seriesName)) {
            is ProviderPage.Ok -> {
                if (page.books.isNotEmpty()) {
                    SeriesLookupResult.Found(sortRemoteBooks(page.books))
                } else {
                    SeriesLookupResult.Empty
                }
            }
            is ProviderPage.HttpError -> {
                if (page.code == 429 || page.code in 500..599) {
                    SeriesLookupResult.ProviderError("Google Books HTTP ${page.code}")
                } else {
                    SeriesLookupResult.Empty
                }
            }
            ProviderPage.NetworkError -> SeriesLookupResult.NetworkUnavailable
        }
    }

    private fun runGoogleBooksQuery(query: String, seriesName: String): ProviderPage {
        val url = "https://www.googleapis.com/books/v1/volumes".toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("q", query)
            ?.addQueryParameter("maxResults", "40")
            ?.addQueryParameter("printType", "books")
            ?.build()
            ?.toString()
            ?: return ProviderPage.NetworkError
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .get()
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@use ProviderPage.HttpError(response.code)
                }
                val body = response.body?.string().orEmpty()
                ProviderPage.Ok(parseGoogleBooksDocs(body, seriesName))
            }
        } catch (error: Exception) {
            Log.w(TAG, "Google Books query failed: $query", error)
            ProviderPage.NetworkError
        }
    }

    private fun parseGoogleBooksDocs(body: String, seriesName: String): List<RemoteSeriesBook> {
        val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
            ?: return emptyList()
        if (root["error"] != null) return emptyList()
        val items = root["items"]?.jsonArray ?: return emptyList()
        val seen = linkedSetOf<String>()
        val out = mutableListOf<RemoteSeriesBook>()
        val nSeries = seriesName.trim().lowercase()
        for (element in items) {
            val obj = element.jsonObject
            val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: continue
            val info = obj["volumeInfo"]?.jsonObject ?: continue
            val title = info["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (title.isBlank() || isExcludedTitle(title)) continue
            val subtitle = info["subtitle"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val haystack = "$title $subtitle".lowercase()
            val sequence = SeriesTitleMatcher.sequenceFromTitle("$title $subtitle", seriesName)
            val mentionsSeries = haystack.contains(nSeries) ||
                SERIES_NUMBERED_TITLE.containsMatchIn("$title $subtitle")
            if (!mentionsSeries && sequence == null) continue
            val authors = info["authors"]?.jsonArray
                ?.mapNotNull { it.jsonPrimitive.contentOrNull?.trim()?.takeIf(String::isNotBlank) }
                .orEmpty()
            val author = authors.firstOrNull()
            val dedupeKey = SeriesTitleMatcher.normalizeTitle(title, seriesName).ifBlank {
                sequence?.let { "seq:$it" } ?: "raw:${title.lowercase()}"
            }
            if (!seen.add(dedupeKey)) continue
            val year = info["publishedDate"]?.jsonPrimitive?.contentOrNull
                ?.take(4)
                ?.toIntOrNull()
            out += RemoteSeriesBook(
                key = "gb:$id",
                title = title,
                author = author,
                sequence = sequence,
                firstPublishYear = year,
            )
        }
        return out
    }

    private fun fetchHtml(url: String): HtmlFetch = try {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", BROWSER_UA)
            .header("Accept", "text/html,application/xhtml+xml")
            .header("Accept-Language", "en-US,en;q=0.9")
            .get()
            .build()
        httpClient.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                Log.w(TAG, "HTTP ${response.code} for $url")
                return@use HtmlFetch.HttpError(response.code)
            }
            // Goodreads sometimes returns 202 with an empty shell page.
            if (response.code == 202 || isSoftBlocked(body)) {
                return@use HtmlFetch.HttpError(response.code)
            }
            HtmlFetch.Ok(body)
        }
    } catch (error: Exception) {
        Log.w(TAG, "Fetch failed for $url", error)
        HtmlFetch.NetworkError
    }

    private fun isSoftBlocked(html: String): Boolean {
        if (html.length < 4_000) return true
        val lower = html.lowercase()
        return "captcha" in lower ||
            ("just a moment" in lower && "cloudflare" in lower)
    }

    private fun isBlockedOrErrorPage(html: String): Boolean {
        val lower = html.lowercase()
        return "page not found" in lower ||
            "series not found" in lower
    }

    private fun seriesNamesCloseEnough(candidate: String, expected: String): Boolean {
        val a = SeriesTitleMatcher.normalizePerson(seriesBaseName(candidate))
        val b = SeriesTitleMatcher.normalizePerson(seriesBaseName(expected))
        if (a.isBlank() || b.isBlank()) return false
        // Exact base-name match only. Soft contains matching caused "Legion" to accept
        // unrelated series like "Legion (William C. Dietz)".
        return a == b
    }

    private fun seriesBaseName(name: String): String =
        name.replace(Regex("""\s*\([^)]*\)\s*$"""), "").trim()

    private fun jsonLdPersonNames(element: kotlinx.serialization.json.JsonElement?): List<String> {
        if (element == null) return emptyList()
        return when {
            element is kotlinx.serialization.json.JsonObject -> {
                listOfNotNull(
                    element["name"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() },
                )
            }
            element is kotlinx.serialization.json.JsonArray -> {
                element.flatMap { jsonLdPersonNames(it) }
            }
            else -> emptyList()
        }
    }

    private fun authorsMatchHint(hint: String, candidates: List<String>): Boolean {
        if (candidates.isEmpty()) return false
        return candidates.any { SeriesTitleMatcher.authorsMatch(hint, it) }
    }

    private fun cleanBookTitle(title: String): String =
        title
            .replace(Regex(""":\s*A\s+LitRPG.*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex(""":\s*A\s+LitRPG\s+Progression\s+Fantasy.*$""", RegexOption.IGNORE_CASE), "")
            .trim()

    private fun slugify(value: String): String =
        value.lowercase()
            .replace(Regex("""[^\p{L}\p{N}]+"""), "-")
            .trim('-')

    private fun sortRemoteBooks(books: List<RemoteSeriesBook>): List<RemoteSeriesBook> =
        books.sortedWith(
            compareBy(
                { SeriesTitleMatcher.sequenceSortKey(it.sequence) == null },
                { SeriesTitleMatcher.sequenceSortKey(it.sequence) },
                { it.firstPublishYear ?: Int.MAX_VALUE },
                { it.title.lowercase() },
            ),
        )

    private fun decodeHtmlEntities(value: String): String =
        value
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("\\u0026", "&")

    private fun isExcludedTitle(title: String): Boolean =
        EXCLUDED_TITLE_PATTERN.containsMatchIn(title.lowercase())

    private sealed class HtmlFetch {
        data class Ok(val body: String) : HtmlFetch()
        data class HttpError(val code: Int) : HtmlFetch()
        data object NetworkError : HtmlFetch()
    }

    private sealed class ProviderPage {
        data class Ok(val books: List<RemoteSeriesBook>) : ProviderPage()
        data class HttpError(val code: Int) : ProviderPage()
        data object NetworkError : ProviderPage()
    }

    private companion object {
        const val TAG = "SeriesMissingLookup"
        const val USER_AGENT = "Soundnav/1.0.3 (audiobook-series-gap-finder)"
        const val BROWSER_UA =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36"
        private val EXCLUDED_TITLE_PATTERN = Regex(
            """\b(omnibus|box\s*set|boxed\s*set|complete\s+series|collection|trilogy\s+set)\b""",
        )
        private val HARDCOVER_LD_JSON = Regex(
            """<script[^>]*type=["']application/ld\+json["'][^>]*>(.*?)</script>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
        )
        private val GOODREADS_SERIES_PATH = Regex(
            """/series/\d+-[a-z0-9-]+""",
            RegexOption.IGNORE_CASE,
        )
        private val GOODREADS_BOOK_PATH = Regex(
            """/book/show/\d+-[a-z0-9-]+""",
            RegexOption.IGNORE_CASE,
        )
        private val GOODREADS_ITEM_NAME = Regex(
            """itemprop=['"]name['"][^>]*>\s*([^<]+)""",
            RegexOption.IGNORE_CASE,
        )
        private val GOODREADS_JSON_TITLE = Regex(
            """"title"\s*:\s*"([^"\\]*(?:\\.[^"\\]*)*)"""",
        )
        private val SERIES_NUMBERED_TITLE = Regex(
            """^(.+?)\s*\(([^)]+?)\s*#(\d+(?:\.\d+)?)\)\s*$""",
        )
        private val SERIES_IN_PAREN = Regex(
            """\(([^)]+?)\s*#\d+(?:\.\d+)?\)""",
        )
    }
}

object SeriesTitleMatcher {
    fun normalizeTitle(title: String, seriesName: String?): String {
        var text = title.lowercase()
        if (!seriesName.isNullOrBlank()) {
            text = text.replace(seriesName.lowercase(), " ")
        }
        text = text
            .replace(Regex("""[\[\](){}]"""), " ")
            .replace(Regex("""\b(book|vol\.?|volume|part|pt\.?|#)\s*\d+(\.\d+)?\b"""), " ")
            .replace(Regex("""#\s*\d+(\.\d+)?"""), " ")
            .replace(Regex("""[^\p{L}\p{N}\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        return text
    }

    fun normalizePerson(name: String): String =
        name.lowercase()
            .replace(Regex("""[^\p{L}\p{N}\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

    fun authorsMatch(hint: String, candidate: String): Boolean {
        val a = normalizePerson(hint)
        val b = normalizePerson(candidate)
        if (a.isBlank() || b.isBlank()) return false
        if (a == b) return true
        if (a.contains(b) || b.contains(a)) return true
        val tokensA = a.split(' ').filter { it.length > 1 }
        val tokensB = b.split(' ').filter { it.length > 1 }
        if (tokensA.isEmpty() || tokensB.isEmpty()) return false
        // Require last-name match plus at least one other shared token when both have multiple parts.
        val lastA = tokensA.last()
        val lastB = tokensB.last()
        if (lastA != lastB) return false
        if (tokensA.size == 1 || tokensB.size == 1) return true
        return tokensA.intersect(tokensB.toSet()).size >= 2
    }

    fun titlesMatch(ownedTitle: String, remoteTitle: String, seriesName: String?): Boolean {
        val a = normalizeTitle(ownedTitle, seriesName)
        val b = normalizeTitle(remoteTitle, seriesName)
        if (a.isBlank() || b.isBlank()) return false
        if (a == b) return true
        if (a.length >= 5 && b.length >= 5 && (a.contains(b) || b.contains(a))) return true
        val tokensA = a.split(' ').filter { it.length > 2 }.toSet()
        val tokensB = b.split(' ').filter { it.length > 2 }.toSet()
        if (tokensA.isEmpty() || tokensB.isEmpty()) return false
        val inter = tokensA.intersect(tokensB).size.toDouble()
        val union = tokensA.union(tokensB).size.toDouble()
        return union > 0 && inter / union >= 0.7
    }

    fun ownedMatchesRemote(
        ownedTitle: String,
        ownedSequence: String?,
        remote: RemoteSeriesBook,
        seriesName: String?,
    ): Boolean {
        if (titlesMatch(ownedTitle, remote.title, seriesName)) return true
        val ownedSeq = sequenceSortKey(ownedSequence)
            ?: sequenceSortKey(sequenceFromTitle(ownedTitle, seriesName))
        val remoteSeq = sequenceSortKey(remote.sequence)
        return ownedSeq != null && remoteSeq != null && ownedSeq.compareTo(remoteSeq) == 0
    }

    fun sequenceFromTitle(title: String, seriesName: String?): String? {
        val patterns = listOf(
            Regex("""#\s*(\d+(?:\.\d+)?)"""),
            Regex("""\b(?:book|vol\.?|volume|part|pt\.?)\s*(\d+(?:\.\d+)?)\b""", RegexOption.IGNORE_CASE),
            Regex(""":\s*(\d+(?:\.\d+)?)\s*$"""),
        )
        for (pattern in patterns) {
            val match = pattern.find(title) ?: continue
            return normalizeSequence(match.groupValues[1])
        }
        if (!seriesName.isNullOrBlank()) {
            val afterSeries = Regex(
                """${Regex.escape(seriesName)}\s*[#:\-–]?\s*(\d+(?:\.\d+)?)""",
                RegexOption.IGNORE_CASE,
            ).find(title)
            if (afterSeries != null) {
                return normalizeSequence(afterSeries.groupValues[1])
            }
        }
        return null
    }

    fun sequenceSortKey(sequence: String?): java.math.BigDecimal? =
        sequence?.toBigDecimalOrNull()

    fun normalizeSequence(raw: String): String {
        val value = raw.trim().toBigDecimalOrNull() ?: return raw.trim()
        return value.stripTrailingZeros().toPlainString()
    }
}

package se.soundnav.app.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import se.soundnav.app.data.export.SoundnavExportItem
import se.soundnav.app.data.export.text
import se.soundnav.app.data.local.connectionScope

internal class YouTubePlaylistClient(
    private val client: OkHttpClient = OkHttpClient.Builder().followRedirects(false).build(),
) {

    suspend fun tracks(sourceUrl: String, apiKey: String): Map<String, SoundnavExportItem> =
        withContext(Dispatchers.IO) {
            val playlistId = youtubePlaylistId(sourceUrl)
            val tracks = linkedMapOf<String, SoundnavExportItem>()
            val pages = mutableSetOf<String?>()
            var page: String? = null
            do {
                check(pages.add(page)) { "Repeated YouTube page" }
                val url = API_URL.newBuilder()
                    .addQueryParameter("part", "snippet")
                    .addQueryParameter("playlistId", playlistId)
                    .addQueryParameter("maxResults", "50")
                    .addQueryParameter("fields", "nextPageToken,items(id,snippet(title,videoOwnerChannelTitle))")
                    .apply { page?.let { addQueryParameter("pageToken", it) } }
                    .build()
                val request = Request.Builder().url(url).header("X-Goog-Api-Key", apiKey).build()
                val root = client.newCall(request).execute().use { response ->
                    check(response.isSuccessful) { "YouTube error ${response.code}" }
                    val body = checkNotNull(response.body)
                    Json.parseToJsonElement(body.string()) as JsonObject
                }
                (root["items"] as? JsonArray).orEmpty().forEach { value ->
                    val item = value as? JsonObject ?: return@forEach
                    val key = item.text("id")?.let { connectionScope(it) } ?: return@forEach
                    val snippet = item["snippet"] as? JsonObject
                    val title = snippet?.text("title").orEmpty()
                    tracks[key] = youtubeTrack(title, snippet?.text("videoOwnerChannelTitle"))
                }
                page = root.text("nextPageToken")
            } while (page != null)
            tracks
        }

    private companion object {
        val API_URL = checkNotNull("https://youtube.googleapis.com/youtube/v3/playlistItems".toHttpUrlOrNull())
    }
}

internal fun youtubePlaylistUrl(value: String): String =
    "https://www.youtube.com/playlist?list=${youtubePlaylistId(value)}"

private fun youtubePlaylistId(value: String): String {
    val url = requireNotNull(value.trim().toHttpUrlOrNull()) { "Invalid YouTube link" }
    val youtubeHosts = setOf("www.youtube.com", "youtube.com", "m.youtube.com", "music.youtube.com")
    val supportedPath = url.host in youtubeHosts && url.encodedPath in setOf("/playlist", "/watch")
    require(url.isHttps && (supportedPath || url.host == "youtu.be")) { "Unsupported YouTube link" }
    val id = url.queryParameter("list").orEmpty()
    require(id.matches(Regex("[A-Za-z0-9_-]{2,100}"))) { "Missing playlist ID" }
    return id
}

internal fun youtubeTrack(title: String, channel: String?): SoundnavExportItem {
    val cleaned = title.replace(Regex("""\s*[\[(](?:official (?:music )?video|official audio|lyric video)[\])]\s*$""",
        RegexOption.IGNORE_CASE), "").trim()
    val topicArtist = channel?.takeIf { it.endsWith(" - Topic", ignoreCase = true) }
        ?.dropLast(" - Topic".length)?.trim()
    if (!topicArtist.isNullOrBlank()) {
        val prefix = "$topicArtist - "
        val trackTitle = if (cleaned.startsWith(prefix, ignoreCase = true)) cleaned.drop(prefix.length) else cleaned
        return SoundnavExportItem(title = trackTitle, artist = topicArtist)
    }
    val separator = cleaned.indexOf(" - ")
    return if (separator > 0) {
        SoundnavExportItem(title = cleaned.substring(separator + 3), artist = cleaned.substring(0, separator))
    } else {
        SoundnavExportItem(title = cleaned)
    }
}

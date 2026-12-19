package se.soundnav.app.data.export

import java.text.Normalizer
import java.time.Instant
import java.util.Locale
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import se.soundnav.app.data.network.model.Song

internal fun decodePlaylistFile(json: String): List<SoundnavExportDocument> {
    val root = Json.parseToJsonElement(json.removePrefix("\uFEFF").trim()) as? JsonObject
        ?: throw IllegalArgumentException("Invalid playlist file")
    val playlists = root["playlists"] as? JsonArray
    if (playlists == null) return listOf(decodeSoundnavExport(root.toString()))

    return playlists.mapNotNull { element ->
        val playlist = element as? JsonObject ?: return@mapNotNull null
        val name = playlist.text("name") ?: return@mapNotNull null
        val entries = playlist["items"] as? JsonArray ?: return@mapNotNull null
        val tracks = entries.mapNotNull trackEntry@{ value ->
            val item = value as? JsonObject ?: return@trackEntry null
            val track = item["track"] as? JsonObject
            if (track != null) {
                val title = track.text("trackName") ?: return@trackEntry null
                SoundnavExportItem(title = title, artist = track.text("artistName"), album = track.text("albumName"))
            } else {
                item.text("localTrack")?.let { SoundnavExportItem(title = it) }
            }
        }
        SoundnavExportDocument(
            type = SoundnavExportType.Playlist,
            name = name,
            exportedAt = Instant.now().toString(),
            items = tracks,
        )
    }.also { require(it.isNotEmpty()) { "No Spotify playlists" } }
}

internal fun JsonObject.text(name: String): String? =
    (get(name) as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf(String::isNotBlank)

internal class PlaylistTrackMatcher(library: List<Song>) {
    private val byId = library.associateBy(Song::id)
    private val byTitle = library.distinctBy(Song::id).groupBy { normalized(it.displayTitle) }

    fun match(item: SoundnavExportItem): Song? {
        item.id?.let(byId::get)?.let { return it }
        val artist = item.artist?.takeIf(String::isNotBlank) ?: return null
        val candidates = byTitle[normalized(item.title)].orEmpty()
            .filter { normalized(it.artist.orEmpty()) == normalized(artist) }
        val album = item.album?.takeIf(String::isNotBlank)
        if (album != null && candidates.size > 1) {
            return candidates.filter { normalized(it.album.orEmpty()) == normalized(album) }.singleOrNull()
        }
        return candidates.singleOrNull()
    }

    private fun normalized(value: String): String = Normalizer.normalize(value, Normalizer.Form.NFKC)
        .lowercase(Locale.ROOT).trim().replace(WHITESPACE, " ")

    private companion object {
        val WHITESPACE = Regex("""\s+""")
    }
}

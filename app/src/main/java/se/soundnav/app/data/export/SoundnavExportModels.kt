package se.soundnav.app.data.export

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import se.soundnav.app.data.audiobookshelf.AbsBook
import se.soundnav.app.ui.playlist.PlaylistRow
import java.time.Instant

const val SOUNDNAV_EXPORT_VERSION = 1

@Serializable
enum class SoundnavExportType {
    @SerialName("playlist")
    Playlist,

    @SerialName("series")
    Series,
}

@Serializable
data class SoundnavExportItem(
    val id: String? = null,
    val title: String,
    val artist: String? = null,
    val album: String? = null,
    val author: String? = null,
    val sequence: String? = null,
    val sourceKey: String? = null,
)

@Serializable
data class SoundnavExportDocument(
    val version: Int = SOUNDNAV_EXPORT_VERSION,
    val type: SoundnavExportType,
    val name: String,
    val exportedAt: String,
    val items: List<SoundnavExportItem> = emptyList(),
    val sourceUrl: String? = null,
)

private val exportJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    prettyPrint = true
}

fun encodeSoundnavExport(document: SoundnavExportDocument): String =
    exportJson.encodeToString(document)

fun decodeSoundnavExport(json: String): SoundnavExportDocument {
    val document = exportJson.decodeFromString<SoundnavExportDocument>(json.trim())
    require(document.version == SOUNDNAV_EXPORT_VERSION) {
        "Unsupported export version: ${document.version}"
    }
    require(document.name.isNotBlank()) { "Export name is blank" }
    return document
}

fun buildPlaylistExport(
    name: String,
    rows: List<PlaylistRow>,
    sourceUrl: String? = null,
): SoundnavExportDocument {
    val items = rows.map { row ->
        when (row) {
            is PlaylistRow.Local -> SoundnavExportItem(
                id = row.song.id,
                title = row.song.displayTitle,
                artist = row.song.artist,
                album = row.song.album,
            )
            is PlaylistRow.Missing -> SoundnavExportItem(
                title = if (row.sourceKey == null) row.title else "",
                artist = row.artist.takeIf { row.sourceKey == null },
                album = row.album.takeIf { row.sourceKey == null },
                sourceKey = row.sourceKey,
            )
        }
    }
    return SoundnavExportDocument(
        type = SoundnavExportType.Playlist,
        name = name.trim(),
        exportedAt = Instant.now().toString(),
        items = items,
        sourceUrl = sourceUrl,
    )
}

fun buildSeriesExport(name: String, books: List<AbsBook>): SoundnavExportDocument {
    val items = books.map { book ->
        SoundnavExportItem(
            id = book.id,
            title = book.title,
            author = book.author,
            sequence = book.sequence,
        )
    }
    return SoundnavExportDocument(
        type = SoundnavExportType.Series,
        name = name.trim(),
        exportedAt = Instant.now().toString(),
        items = items,
    )
}

fun suggestedExportFilename(name: String, type: SoundnavExportType): String {
    val safe = name.trim()
        .replace(Regex("[^a-zA-Z0-9._-]+"), "_")
        .trim('_')
        .ifBlank { if (type == SoundnavExportType.Playlist) "playlist" else "series" }
    val suffix = when (type) {
        SoundnavExportType.Playlist -> "playlist"
        SoundnavExportType.Series -> "series"
    }
    return "${safe.take(64)}-$suffix.json"
}

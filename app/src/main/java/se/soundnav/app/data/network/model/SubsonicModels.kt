package se.soundnav.app.data.network.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.descriptors.element
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonTransformingSerializer
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/**
 * Subsonic JSON sometimes returns a single object instead of a one-element array.
 */
object SongListSerializer : KSerializer<List<Song>> {
    private val listSerializer = ListSerializer(SongSerializer)

    override val descriptor: SerialDescriptor = listSerializer.descriptor

    override fun deserialize(decoder: Decoder): List<Song> {
        val jsonDecoder = decoder as? JsonDecoder
            ?: return listSerializer.deserialize(decoder)
        val element = toArray(jsonDecoder.decodeJsonElement())
        val array = element as? JsonArray ?: return emptyList()
        return array.mapNotNull(::parseSong)
    }

    override fun serialize(encoder: Encoder, value: List<Song>) {
        listSerializer.serialize(encoder, value)
    }
}

object AlbumListSerializer : JsonTransformingSerializer<List<Album>>(
    ListSerializer(Album.serializer()),
) {
    override fun transformDeserialize(element: JsonElement): JsonElement = toArray(element)
}

object ArtistListSerializer : JsonTransformingSerializer<List<Artist>>(
    ListSerializer(Artist.serializer()),
) {
    override fun transformDeserialize(element: JsonElement): JsonElement = toArray(element)
}

object PlaylistListSerializer : JsonTransformingSerializer<List<Playlist>>(
    ListSerializer(PlaylistSerializer),
) {
    override fun transformDeserialize(element: JsonElement): JsonElement = toArray(element)
}

object GenreListSerializer : JsonTransformingSerializer<List<Genre>>(
    ListSerializer(Genre.serializer()),
) {
    override fun transformDeserialize(element: JsonElement): JsonElement = toArray(element)
}

private fun toArray(element: JsonElement): JsonElement {
    return when (element) {
        is JsonArray -> element
        is JsonObject -> JsonArray(listOf(element))
        JsonNull -> JsonArray(emptyList())
        else -> JsonArray(emptyList())
    }
}

internal fun softString(element: JsonElement?): String {
    return when (element) {
        is JsonPrimitive -> element.contentOrNull.orEmpty()
        else -> ""
    }
}

internal fun softInt(element: JsonElement?): Int? {
    val primitive = element as? JsonPrimitive ?: return null
    primitive.intOrNull?.let { return it }
    primitive.longOrNull?.let { return it.toInt() }
    primitive.doubleOrNull?.let { return it.toInt() }
    return primitive.contentOrNull?.toDoubleOrNull()?.toInt()
}

internal fun softLong(element: JsonElement?): Long? {
    val primitive = element as? JsonPrimitive ?: return null
    primitive.longOrNull?.let { return it }
    primitive.intOrNull?.let { return it.toLong() }
    primitive.doubleOrNull?.let { return it.toLong() }
    return primitive.contentOrNull?.toDoubleOrNull()?.toLong()
}

/** Subsonic servers may encode ids as JSON strings or numbers. */
object SoftStringSerializer : KSerializer<String> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("SoftString", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): String {
        val jsonDecoder = decoder as? JsonDecoder
            ?: return decoder.decodeString()
        return softString(jsonDecoder.decodeJsonElement())
    }

    override fun serialize(encoder: Encoder, value: String) {
        encoder.encodeString(value)
    }
}

/** Lenient optional int for fields like album year that may arrive as string or number. */
object SoftNullableIntSerializer : KSerializer<Int?> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("SoftNullableInt", PrimitiveKind.INT)

    override fun deserialize(decoder: Decoder): Int? {
        val jsonDecoder = decoder as? JsonDecoder
            ?: return runCatching { decoder.decodeInt() }.getOrNull()
        return softInt(jsonDecoder.decodeJsonElement())
    }

    override fun serialize(encoder: Encoder, value: Int?) {
        if (value == null) {
            val jsonEncoder = encoder as? JsonEncoder
            if (jsonEncoder != null) {
                jsonEncoder.encodeJsonElement(JsonNull)
            } else {
                encoder.encodeNull()
            }
        } else {
            encoder.encodeInt(value)
        }
    }
}

object SoftNullableStringSerializer : KSerializer<String?> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("SoftNullableString", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): String? {
        val jsonDecoder = decoder as? JsonDecoder
            ?: return runCatching { decoder.decodeString() }.getOrNull()?.ifBlank { null }
        return softString(jsonDecoder.decodeJsonElement()).ifBlank { null }
    }

    override fun serialize(encoder: Encoder, value: String?) {
        if (value == null) {
            val jsonEncoder = encoder as? JsonEncoder
            if (jsonEncoder != null) {
                jsonEncoder.encodeJsonElement(JsonNull)
            } else {
                encoder.encodeNull()
            }
        } else {
            encoder.encodeString(value)
        }
    }
}

/**
 * Lenient song decoder — Subsonic/Navidrome often mix string/number types for
 * id, coverArt, and duration, which breaks generated serializers.
 */
object SongSerializer : KSerializer<Song> {
    override val descriptor: SerialDescriptor = buildClassSerialDescriptor("Song") {
        element<String>("id")
        element<String>("title", isOptional = true)
        element<String>("artist", isOptional = true)
        element<String>("artistId", isOptional = true)
        element<String>("album", isOptional = true)
        element<Int>("duration", isOptional = true)
        element<String>("coverArt", isOptional = true)
        element<String>("created", isOptional = true)
        element<Boolean>("isDir", isOptional = true)
        element<String>("name", isOptional = true)
    }

    override fun deserialize(decoder: Decoder): Song {
        val jsonDecoder = decoder as? JsonDecoder
            ?: error("SongSerializer only supports JSON")
        return parseSong(jsonDecoder.decodeJsonElement())
            ?: Song(id = "", title = "")
    }

    override fun serialize(encoder: Encoder, value: Song) {
        val jsonEncoder = encoder as? JsonEncoder
            ?: error("SongSerializer only supports JSON")
        jsonEncoder.encodeJsonElement(
            buildJsonObject {
                put("id", value.id)
                put("title", value.title)
                value.artist?.let { put("artist", it) }
                value.artistId?.let { put("artistId", it) }
                value.album?.let { put("album", it) }
                value.albumId?.let { put("albumId", it) }
                value.albumArtist?.let { put("albumArtist", it) }
                value.genre?.let { put("genre", it) }
                if (value.genres.isNotEmpty()) put("genres", JsonArray(value.genres.map { genre ->
                    buildJsonObject { put("name", genre) }
                }))
                if (value.contributors.isNotEmpty()) put("artists", JsonArray(value.contributors.map { artist ->
                    buildJsonObject {
                        put("id", artist.id)
                        put("name", artist.name)
                    }
                }))
                value.duration?.let { put("duration", it) }
                value.coverArt?.let { put("coverArt", it) }
                value.created?.let { put("created", it) }
                value.userRating?.let { put("userRating", it) }
                value.playCount?.let { put("playCount", it) }
                if (value.replayTrackGain != null || value.replayAlbumGain != null) {
                    put(
                        "replayGain",
                        buildJsonObject {
                            value.replayTrackGain?.let { put("trackGain", it) }
                            value.replayAlbumGain?.let { put("albumGain", it) }
                            value.replayTrackPeak?.let { put("trackPeak", it) }
                            value.replayAlbumPeak?.let { put("albumPeak", it) }
                        },
                    )
                }
            },
        )
    }
}

internal fun parseSong(element: JsonElement): Song? {
    val obj = element as? JsonObject ?: return null
    val id = softString(obj["id"])
    if (id.isBlank()) return null
    val title = softString(obj["title"]).ifBlank { softString(obj["name"]) }
    return Song(
        id = id,
        title = title,
        artist = softString(obj["artist"]).ifBlank { null },
        artistId = softString(obj["artistId"]).ifBlank { null },
        album = softString(obj["album"]).ifBlank { null },
        albumId = softString(obj["albumId"]).ifBlank { null },
        albumArtist = softString(obj["albumArtist"]).ifBlank { null },
        genres = (obj["genres"] as? JsonArray).orEmpty().mapNotNull { item ->
            softString((item as? JsonObject)?.get("name") ?: item).ifBlank { null }
        },
        contributors = listOf("artists", "albumArtists").flatMap { key ->
            (obj[key] as? JsonArray).orEmpty().mapNotNull { item ->
                val artist = item as? JsonObject ?: return@mapNotNull null
                val name = softString(artist["name"]).ifBlank { return@mapNotNull null }
                Artist(softString(artist["id"]), name)
            }
        },
        duration = softInt(obj["duration"]),
        coverArt = softString(obj["coverArt"]).ifBlank { null },
        isDir = (obj["isDir"] as? JsonPrimitive)?.contentOrNull?.toBooleanStrictOrNull(),
        name = softString(obj["name"]).ifBlank { null },
        starred = softString(obj["starred"]).isNotBlank(),
        year = softInt(obj["year"]),
        genre = softString(obj["genre"]).ifBlank { null },
        bitRate = softInt(obj["bitRate"]),
        size = softLong(obj["size"]),
        path = softString(obj["path"]).ifBlank { null },
        created = softString(obj["created"]).ifBlank { null },
        playCount = softInt(obj["playCount"]),
        userRating = softInt(obj["userRating"])?.takeIf { it in 1..5 },
        replayTrackGain = softFloat((obj["replayGain"] as? JsonObject)?.get("trackGain")),
        replayAlbumGain = softFloat((obj["replayGain"] as? JsonObject)?.get("albumGain")),
        replayTrackPeak = softFloat((obj["replayGain"] as? JsonObject)?.get("trackPeak"))?.takeIf { it > 0f },
        replayAlbumPeak = softFloat((obj["replayGain"] as? JsonObject)?.get("albumPeak"))?.takeIf { it > 0f },
    )
}

internal fun softFloat(element: JsonElement?): Float? {
    val primitive = element as? JsonPrimitive ?: return null
    primitive.doubleOrNull?.let { return it.toFloat().takeIf(Float::isFinite) }
    return primitive.contentOrNull?.toFloatOrNull()?.takeIf(Float::isFinite)
}

/**
 * Manually decode playlists so track `entry` arrays are never dropped.
 */
object PlaylistSerializer : KSerializer<Playlist> {
    override val descriptor: SerialDescriptor = buildClassSerialDescriptor("Playlist") {
        element<String>("id")
        element<String>("name")
        element<Int>("songCount", isOptional = true)
        element<Int>("duration", isOptional = true)
        element<String>("owner", isOptional = true)
        element<String>("created", isOptional = true)
        element<String>("changed", isOptional = true)
        element<String>("comment", isOptional = true)
        element<String>("coverArt", isOptional = true)
        element<List<Song>>("entry", isOptional = true)
    }

    override fun deserialize(decoder: Decoder): Playlist {
        val jsonDecoder = decoder as? JsonDecoder
            ?: error("PlaylistSerializer only supports JSON")
        val obj = jsonDecoder.decodeJsonElement().jsonObject
        val entryElement = obj["entry"]
        val entries = when (entryElement) {
            null, JsonNull -> emptyList()
            is JsonArray -> entryElement.mapNotNull(::parseSong)
            is JsonObject -> listOfNotNull(parseSong(entryElement))
            else -> emptyList()
        }
        return Playlist(
            id = softString(obj["id"]),
            name = softString(obj["name"]),
            songCount = softInt(obj["songCount"]) ?: entries.size,
            duration = softInt(obj["duration"]) ?: 0,
            owner = softString(obj["owner"]).ifBlank { null },
            created = softString(obj["created"]).ifBlank { null },
            changed = softString(obj["changed"]).ifBlank { null },
            comment = softString(obj["comment"]).ifBlank { null },
            coverArt = softString(obj["coverArt"]).ifBlank { null },
            entry = entries,
        )
    }

    override fun serialize(encoder: Encoder, value: Playlist) {
        val jsonEncoder = encoder as? JsonEncoder
            ?: error("PlaylistSerializer only supports JSON")
        jsonEncoder.encodeJsonElement(
            buildJsonObject {
                put("id", value.id)
                put("name", value.name)
                put("songCount", value.songCount)
                put("duration", value.duration)
                value.owner?.let { put("owner", it) }
                value.created?.let { put("created", it) }
                value.changed?.let { put("changed", it) }
                value.comment?.let { put("comment", it) }
                value.coverArt?.let { put("coverArt", it) }
            },
        )
    }
}

@Serializable
data class SubsonicResponseWrapper(
    @SerialName("subsonic-response")
    val response: SubsonicResponse,
)

@Serializable
data class SubsonicResponse(
    val status: String,
    val version: String? = null,
    val error: SubsonicError? = null,
    val playlists: PlaylistsContainer? = null,
    val playlist: Playlist? = null,
    @SerialName("searchResult3")
    val searchResult3: SearchResult3? = null,
    val starred: StarredContainer? = null,
    val albumList2: AlbumList2Container? = null,
    val album: AlbumDetail? = null,
    val artist: ArtistDetail? = null,
    val artistInfo: ArtistInfo? = null,
    val artists: ArtistsContainer? = null,
    val genres: GenresContainer? = null,
    val songsByGenre: SongsByGenreContainer? = null,
    val song: Song? = null,
    /** getSimilarSongs2 result; same `{ song: [] }` shape as songsByGenre. */
    val similarSongs2: SongsByGenreContainer? = null,
    /** getTopSongs result; same `{ song: [] }` shape as songsByGenre. */
    val topSongs: SongsByGenreContainer? = null,
    val lyrics: Lyrics? = null,
    val lyricsList: LyricsList? = null,
)

@Serializable
data class Lyrics(
    val artist: String? = null,
    val title: String? = null,
    val value: String? = null,
)

@Serializable
data class LyricsList(
    @Serializable(with = StructuredLyricsListSerializer::class)
    val structuredLyrics: List<StructuredLyrics> = emptyList(),
)

@Serializable
data class StructuredLyrics(
    val displayArtist: String? = null,
    val displayTitle: String? = null,
    val lang: String? = null,
    val synced: Boolean = false,
    val kind: String? = null,
    @Serializable(with = LyricLineListSerializer::class)
    val line: List<LyricLine> = emptyList(),
)

@Serializable
data class LyricLine(
    val value: String = "",
    val start: Long? = null,
)

object StructuredLyricsListSerializer : JsonTransformingSerializer<List<StructuredLyrics>>(
    ListSerializer(StructuredLyrics.serializer()),
) {
    override fun transformDeserialize(element: JsonElement): JsonElement = toArray(element)
}

object LyricLineListSerializer : JsonTransformingSerializer<List<LyricLine>>(
    ListSerializer(LyricLine.serializer()),
) {
    override fun transformDeserialize(element: JsonElement): JsonElement = toArray(element)
}

@Serializable
data class SubsonicError(
    val code: Int,
    val message: String,
)

@Serializable
data class PlaylistsContainer(
    @Serializable(with = PlaylistListSerializer::class)
    val playlist: List<Playlist> = emptyList(),
)

@Serializable(with = PlaylistSerializer::class)
data class Playlist(
    val id: String,
    val name: String,
    val songCount: Int = 0,
    /** Total duration in seconds (Subsonic). */
    val duration: Int = 0,
    val owner: String? = null,
    val created: String? = null,
    val changed: String? = null,
    val comment: String? = null,
    val coverArt: String? = null,
    val entry: List<Song> = emptyList(),
)

@Serializable
data class SearchResult3(
    @Serializable(with = SongListSerializer::class)
    val song: List<Song> = emptyList(),
    @Serializable(with = AlbumListSerializer::class)
    val album: List<Album> = emptyList(),
    @Serializable(with = ArtistListSerializer::class)
    val artist: List<Artist> = emptyList(),
)

@Serializable
data class GenresContainer(
    @Serializable(with = GenreListSerializer::class)
    val genre: List<Genre> = emptyList(),
)

@Serializable
data class Genre(
    val value: String = "",
    val songCount: Int = 0,
    val albumCount: Int = 0,
)

@Serializable
data class SongsByGenreContainer(
    @Serializable(with = SongListSerializer::class)
    val song: List<Song> = emptyList(),
)

@Serializable
data class StarredContainer(
    @Serializable(with = SongListSerializer::class)
    val song: List<Song> = emptyList(),
    @Serializable(with = AlbumListSerializer::class)
    val album: List<Album> = emptyList(),
)

@Serializable(with = SongSerializer::class)
data class Song(
    val id: String,
    val title: String = "",
    val artist: String? = null,
    val artistId: String? = null,
    val album: String? = null,
    val duration: Int? = null,
    val coverArt: String? = null,
    val isDir: Boolean? = null,
    val name: String? = null,
    val starred: Boolean = false,
    val year: Int? = null,
    val genre: String? = null,
    val bitRate: Int? = null,
    /** File size in bytes when provided by the Subsonic server. */
    val size: Long? = null,
    val path: String? = null,
    val created: String? = null,
    val playCount: Int? = null,
    /** User rating 1–5 (0 or null = unrated). */
    val userRating: Int? = null,
    /** ReplayGain values in dB / linear peak, from the OpenSubsonic `replayGain` object. */
    val replayTrackGain: Float? = null,
    val replayAlbumGain: Float? = null,
    val replayTrackPeak: Float? = null,
    val replayAlbumPeak: Float? = null,
    val albumId: String? = null,
    val albumArtist: String? = null,
    val genres: List<String> = emptyList(),
    val contributors: List<Artist> = emptyList(),
) {
    val displayTitle: String
        get() = title.ifBlank { name.orEmpty() }
}

@Serializable
data class Album(
    @Serializable(with = SoftStringSerializer::class)
    val id: String,
    val name: String = "",
    val artist: String? = null,
    @Serializable(with = SoftNullableStringSerializer::class)
    val artistId: String? = null,
    val coverArt: String? = null,
    val songCount: Int = 0,
    val playCount: Int = 0,
    @Serializable(with = SoftNullableIntSerializer::class)
    val year: Int? = null,
    val created: String? = null,
    val genre: String? = null,
    val genres: List<AlbumGenre> = emptyList(),
) {
    val displayTitle: String
        get() = name.ifBlank { "Album" }
}

@Serializable
data class AlbumGenre(val name: String = "")

@Serializable
data class AlbumDetail(
    @Serializable(with = SoftStringSerializer::class)
    val id: String,
    val name: String = "",
    val artist: String? = null,
    val coverArt: String? = null,
    @Serializable(with = SongListSerializer::class)
    val song: List<Song> = emptyList(),
)

@Serializable
data class AlbumList2Container(
    @Serializable(with = AlbumListSerializer::class)
    val album: List<Album> = emptyList(),
)

@Serializable
data class Artist(
    @Serializable(with = SoftStringSerializer::class)
    val id: String,
    val name: String,
    val coverArt: String? = null,
    val albumCount: Int = 0,
)

@Serializable
data class ArtistDetail(
    @Serializable(with = SoftStringSerializer::class)
    val id: String,
    val name: String = "",
    val coverArt: String? = null,
    @Serializable(with = AlbumListSerializer::class)
    val album: List<Album> = emptyList(),
)

@Serializable
data class ArtistInfo(
    val smallImageUrl: String? = null,
    val mediumImageUrl: String? = null,
    val largeImageUrl: String? = null,
)

@Serializable
data class ArtistsContainer(
    @Serializable(with = ArtistIndexListSerializer::class)
    val index: List<ArtistIndex> = emptyList(),
)

@Serializable
data class ArtistIndex(
    val name: String = "",
    @Serializable(with = ArtistListSerializer::class)
    val artist: List<Artist> = emptyList(),
)

object ArtistIndexListSerializer : JsonTransformingSerializer<List<ArtistIndex>>(
    ListSerializer(ArtistIndex.serializer()),
) {
    override fun transformDeserialize(element: JsonElement): JsonElement = toArray(element)
}

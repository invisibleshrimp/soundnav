package se.soundnav.app.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import se.soundnav.app.data.network.model.Album
import se.soundnav.app.data.network.model.Artist
import se.soundnav.app.data.network.model.Song

@Serializable
enum class MusicExclusionKind { Genre, Album, Song, Artist }

@Serializable
data class MusicExclusion(
    val kind: MusicExclusionKind,
    val id: String,
    val title: String,
    val artist: String? = null,
)

@Serializable
internal data class MusicTrackTags(
    val artistId: String? = null,
    val albumId: String? = null,
    val albumArtist: String? = null,
    val genre: String? = null,
    val genres: List<String> = emptyList(),
    val contributors: List<Artist> = emptyList(),
) {
    constructor(song: Song) : this(song.artistId, song.albumId, song.albumArtist, song.genre, song.genres, song.contributors)

    fun applyTo(song: Song) = song.copy(
        artistId = artistId, albumId = albumId, albumArtist = albumArtist,
        genre = genre, genres = genres, contributors = contributors,
    )
}

private fun String?.musicKey() = this?.trim()?.lowercase().orEmpty()

class MusicExclusions(val rules: List<MusicExclusion> = emptyList()) {
    val requiresTags = rules.any { it.kind != MusicExclusionKind.Song }
    private val songs = rules.ids(MusicExclusionKind.Song)
    private val albums = rules.ids(MusicExclusionKind.Album)
    private val albumNames = rules.filter { it.kind == MusicExclusionKind.Album }
        .mapTo(hashSetOf()) { it.title.musicKey() to it.artist.musicKey() }
    private val artists = rules.ids(MusicExclusionKind.Artist)
    private val artistNames = rules.filter { it.kind == MusicExclusionKind.Artist }
        .mapTo(hashSetOf()) { it.title.musicKey() }
    private val genres = rules.ids(MusicExclusionKind.Genre)

    fun hidesGenre(name: String?) = name.musicKey() in genres

    fun hides(song: Song): Boolean {
        if (rules.isEmpty() || song.id.startsWith("abs:") || isDeviceMusicTrack(song.id)) return false
        return song.id in songs ||
            song.albumId in albums ||
            (song.albumId == null && (song.album.musicKey() to (song.albumArtist ?: song.artist).musicKey()) in albumNames) ||
            hidesArtist(song.artistId, song.artist) ||
            song.albumArtist.musicKey() in artistNames ||
            song.contributors.any { hidesArtist(it.id, it.name) } ||
            hidesGenre(song.genre) || song.genres.any(::hidesGenre) ||
            song.genre.orEmpty().split(';').any(::hidesGenre)
    }

    fun playbackSelection(songs: List<Song>, startIndex: Int, searchSelection: Boolean = false): Pair<List<Song>, Int> {
        if (songs.isEmpty()) return emptyList<Song>() to 0
        val index = startIndex.coerceIn(songs.indices)
        if (rules.isEmpty()) return songs to index
        val selected = songs[index]
        if (searchSelection && hides(selected)) return listOf(selected) to 0

        val allowed = ArrayList<Song>(songs.size)
        var newIndex = 0
        songs.forEachIndexed { originalIndex, song ->
            if (!hides(song)) {
                if (originalIndex < index) newIndex++
                allowed.add(song)
            }
        }
        return allowed to newIndex.coerceAtMost(allowed.lastIndex.coerceAtLeast(0))
    }

    fun hides(album: Album) = album.id in albums || hidesArtist(album.artistId, album.artist) ||
        hidesGenre(album.genre) || album.genres.any { hidesGenre(it.name) }

    fun hides(artist: Artist) = hidesArtist(artist.id, artist.name)

    private fun hidesArtist(id: String?, name: String?) =
        id in artists || (id.isNullOrBlank() && name.musicKey() in artistNames)

    private fun List<MusicExclusion>.ids(kind: MusicExclusionKind) =
        filter { it.kind == kind }.mapTo(hashSetOf()) { it.id }
}

class MusicExclusionStore(context: Context, private val scope: () -> String?) {
    private val prefs = context.getSharedPreferences("soundnav_music_exclusions", Context.MODE_PRIVATE)
    private val stored = mutableMapOf<String, MusicExclusions>()
    private val changes = MutableStateFlow(0)
    val revision = changes.asStateFlow()

    @Synchronized
    fun current(): MusicExclusions = scope()?.let(::load) ?: MusicExclusions()

    @Synchronized
    fun set(rule: MusicExclusion, excluded: Boolean) {
        val key = scope() ?: return
        val rules = load(key).rules.filterNot { it.kind == rule.kind && it.id == rule.id }
        val updated = if (excluded) rules + rule else rules
        prefs.edit().putString(key, Json.encodeToString(updated)).apply()
        stored[key] = MusicExclusions(updated)
        changes.value++
    }

    private fun load(key: String) = stored.getOrPut(key) {
        MusicExclusions(
            prefs.getString(key, null)?.let { runCatching { Json.decodeFromString<List<MusicExclusion>>(it) }.getOrNull() }
                .orEmpty(),
        )
    }
}

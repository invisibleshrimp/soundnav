package se.soundnav.app.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.json.JSONArray
import org.json.JSONObject
import se.soundnav.app.data.network.model.Song

data class LastPlayedSongEntry(
    val id: String,
    val title: String,
    val artist: String?,
    val coverArt: String?,
    val album: String?,
    val playedAt: Long,
    internal val musicTagsJson: String? = null,
) {
    fun toSong(): Song = Song(
        id = id,
        title = title,
        artist = artist,
        album = album,
        coverArt = coverArt,
    ).let { song ->
        musicTagsJson?.let { runCatching { Json.decodeFromString<MusicTrackTags>(it) }.getOrNull() }
            ?.applyTo(song) ?: song
    }
}

class LastPlayedSongsStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun recentSongs(): List<LastPlayedSongEntry> {
        val savedEntries = prefs.getString(KEY_RECENT_SONGS, null) ?: return emptyList()
        return runCatching {
            JSONArray(savedEntries).let { entries ->
                List(entries.length()) { index -> parseEntry(entries.getJSONObject(index)) }
            }
        }.getOrDefault(emptyList())
    }

    fun clear() {
        prefs.edit().remove(KEY_RECENT_SONGS).apply()
    }

    fun recordPlay(song: Song): List<LastPlayedSongEntry> {
        if (song.id.isBlank()) return recentSongs()

        val entry = LastPlayedSongEntry(
            id = song.id,
            title = song.displayTitle.ifBlank { "Unknown" },
            artist = song.artist,
            coverArt = song.coverArt,
            album = song.album,
            playedAt = System.currentTimeMillis(),
            musicTagsJson = Json.encodeToString(MusicTrackTags(song)),
        )
        val entries = (listOf(entry) + recentSongs().filterNot { it.id == song.id })
            .take(MAX_RECENT_SONGS)
        save(entries)
        return entries
    }

    private fun parseEntry(obj: JSONObject): LastPlayedSongEntry {
        return LastPlayedSongEntry(
            id = obj.getString(KEY_ID),
            title = obj.optString(KEY_TITLE, ""),
            artist = obj.optString(KEY_ARTIST).ifBlank { null },
            coverArt = obj.optString(KEY_COVER_ART).ifBlank { null },
            album = obj.optString(KEY_ALBUM).ifBlank { null },
            playedAt = obj.optLong(KEY_PLAYED_AT, 0L),
            musicTagsJson = obj.optString(KEY_MUSIC_TAGS).ifBlank { null },
        )
    }

    private fun save(entries: List<LastPlayedSongEntry>) {
        val serializedEntries = JSONArray().apply {
            entries.forEach { entry ->
                put(
                    JSONObject().apply {
                        put(KEY_ID, entry.id)
                        put(KEY_TITLE, entry.title)
                        entry.artist?.let { put(KEY_ARTIST, it) }
                        entry.coverArt?.let { put(KEY_COVER_ART, it) }
                        entry.album?.let { put(KEY_ALBUM, it) }
                        entry.musicTagsJson?.let { put(KEY_MUSIC_TAGS, it) }
                        put(KEY_PLAYED_AT, entry.playedAt)
                    },
                )
            }
        }.toString()
        prefs.edit().putString(KEY_RECENT_SONGS, serializedEntries).apply()
    }

    private companion object {
        const val PREFS_NAME = "soundnav_last_played_songs"
        const val KEY_RECENT_SONGS = "recent_songs"
        const val KEY_ID = "id"
        const val KEY_TITLE = "title"
        const val KEY_ARTIST = "artist"
        const val KEY_COVER_ART = "coverArt"
        const val KEY_ALBUM = "album"
        const val KEY_MUSIC_TAGS = "musicTags"
        const val KEY_PLAYED_AT = "playedAt"
        const val MAX_RECENT_SONGS = 50
    }
}

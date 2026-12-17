package se.soundnav.app.data.local

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class FollowedArtist(
    val id: String,
    val name: String,
    /** MusicBrainz artist MBID used for online new-release checks. */
    val musicBrainzId: String? = null,
)

/**
 * Local follow list for music artists.
 * New-release notifications use MusicBrainz (internet), not the user's library server.
 */
class FollowedArtistsStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getFollowed(): List<FollowedArtist> {
        val raw = prefs.getString(KEY_FOLLOWED, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val name = obj.optString("name").trim()
                    val mbid = obj.optString("musicBrainzId").trim().takeIf { it.isNotEmpty() }
                    if (id.isNotEmpty()) {
                        add(
                            FollowedArtist(
                                id = id,
                                name = name.ifBlank { id },
                                musicBrainzId = mbid,
                            ),
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun isFollowed(artistId: String): Boolean {
        val id = artistId.trim()
        if (id.isEmpty()) return false
        return getFollowed().any { it.id == id }
    }

    fun follow(artistId: String, name: String, musicBrainzId: String? = null) {
        val id = artistId.trim()
        if (id.isEmpty()) return
        val current = getFollowed().filterNot { it.id == id }
        val updated = listOf(
            FollowedArtist(
                id = id,
                name = name.trim().ifBlank { id },
                musicBrainzId = musicBrainzId?.trim()?.takeIf { it.isNotEmpty() },
            ),
        ) + current
        saveFollowed(updated.take(MAX_FOLLOWED))
    }

    fun updateMusicBrainzId(artistId: String, musicBrainzId: String) {
        val id = artistId.trim()
        val mbid = musicBrainzId.trim()
        if (id.isEmpty() || mbid.isEmpty()) return
        val updated = getFollowed().map { artist ->
            if (artist.id == id) artist.copy(musicBrainzId = mbid) else artist
        }
        saveFollowed(updated)
    }

    fun unfollow(artistId: String) {
        val id = artistId.trim()
        if (id.isEmpty()) return
        saveFollowed(getFollowed().filterNot { it.id == id })
        prefs.edit().remove(releaseKey(id)).apply()
    }

    fun getKnownReleaseGroupIds(artistId: String): Set<String> {
        return prefs.getStringSet(releaseKey(artistId), emptySet()).orEmpty()
    }

    fun setKnownReleaseGroupIds(artistId: String, releaseGroupIds: Set<String>) {
        prefs.edit().putStringSet(releaseKey(artistId), releaseGroupIds).apply()
    }

    fun addKnownReleaseGroupIds(artistId: String, releaseGroupIds: Collection<String>) {
        val merged = getKnownReleaseGroupIds(artistId) + releaseGroupIds
        setKnownReleaseGroupIds(artistId, merged)
    }

    /** @deprecated Kept briefly for migration; prefer [getKnownReleaseGroupIds]. */
    fun getKnownAlbumIds(artistId: String): Set<String> = getKnownReleaseGroupIds(artistId)

    fun setKnownAlbumIds(artistId: String, albumIds: Set<String>) =
        setKnownReleaseGroupIds(artistId, albumIds)

    private fun saveFollowed(artists: List<FollowedArtist>) {
        val array = JSONArray()
        artists.forEach { artist ->
            array.put(
                JSONObject()
                    .put("id", artist.id)
                    .put("name", artist.name)
                    .put("musicBrainzId", artist.musicBrainzId.orEmpty()),
            )
        }
        prefs.edit().putString(KEY_FOLLOWED, array.toString()).apply()
    }

    private fun releaseKey(artistId: String): String = "$KEY_RELEASES_PREFIX$artistId"

    private companion object {
        const val PREFS_NAME = "soundnav_followed_artists"
        const val KEY_FOLLOWED = "followed_artists_json"
        const val KEY_RELEASES_PREFIX = "known_releases_"
        const val MAX_FOLLOWED = 200
    }
}

package se.soundnav.app.data.local

import se.soundnav.app.R

enum class HomeSectionId(val id: String) {
    Liked("liked"),
    RecentlyAddedSongs("recently_added_songs"),
    RecentlyPlayedSongs("recently_played_songs"),
    Favorites("favorites"),
    TopRated("top_rated"),
    RecentlyAddedAlbums("recently_added_albums"),
    RecentlyPlayedAlbums("recently_played_albums"),
    ContinueListening("continue_listening"),
    RecentlyAddedAudiobooks("recently_added_audiobooks"),
    RecentlyAddedSeries("recently_added_series"),
    NewestAuthors("newest_authors"),
    ;

    val titleRes: Int
        get() = when (this) {
            Liked -> R.string.home_liked
            RecentlyAddedSongs -> R.string.home_recently_added_songs
            RecentlyPlayedSongs -> R.string.home_recently_played_songs
            Favorites -> R.string.home_favorites
            TopRated -> R.string.home_top_rated
            RecentlyAddedAlbums -> R.string.home_recently_added
            RecentlyPlayedAlbums -> R.string.home_recently_played
            ContinueListening -> R.string.home_continue_listening
            RecentlyAddedAudiobooks -> R.string.home_recently_added_audiobooks
            RecentlyAddedSeries -> R.string.home_recently_added_series
            NewestAuthors -> R.string.home_newest_authors
        }

    companion object {
        fun fromId(id: String): HomeSectionId? = entries.firstOrNull { it.id == id }

        fun defaultConfig(): List<HomeSectionEntry> = entries.map { HomeSectionEntry(it, visible = true) }
    }
}

data class HomeSectionEntry(
    val id: HomeSectionId,
    val visible: Boolean,
)

package se.soundnav.app.data.local

import se.soundnav.app.R

enum class HomeSectionId(val id: String) {
    Liked("liked"),
    ForgottenFavorites("forgotten_favorites"),
    GenreDiscovery("genre_discovery"),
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
    PinnedPlaylist("pinned_playlist"),
    PinnedSeries("pinned_series"),
    ;

    val titleRes: Int
        get() = when (this) {
            Liked -> R.string.home_liked
            ForgottenFavorites -> R.string.home_forgotten_favorites
            GenreDiscovery -> R.string.home_genre_discovery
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
            PinnedPlaylist -> R.string.home_section_pin_playlist
            PinnedSeries -> R.string.home_section_pin_series
        }

    val isPin: Boolean get() = this == PinnedPlaylist || this == PinnedSeries

    internal val isAudiobookSection: Boolean
        get() = when (this) {
            ContinueListening, RecentlyAddedAudiobooks, RecentlyAddedSeries, PinnedSeries, NewestAuthors -> true
            else -> false
        }

    companion object {
        fun fromId(id: String): HomeSectionId? = entries.firstOrNull { it.id == id }

        fun defaultConfig(): List<HomeSectionEntry> = entries
            .filterNot { it.isPin }
            .map { HomeSectionEntry(it, visible = true) }
    }
}

enum class HomeSectionLayout(val labelRes: Int) {
    Carousel(R.string.home_section_carousel),
    Grid(R.string.home_section_grid),
    CompactList(R.string.home_section_compact_list),
}

data class HomePin(val mediaId: String, val title: String, val serverScope: String)

data class HomeSectionEntry(
    val id: HomeSectionId,
    val visible: Boolean,
    val layout: HomeSectionLayout = HomeSectionLayout.Carousel,
    val pin: HomePin? = null,
    val itemLimit: Int? = null,
) {
    val displayedItemLimit: Int?
        get() = itemLimit ?: if (id.isPin) DEFAULT_PIN_ITEM_LIMIT else null

    val key: String get() = pin?.let { "${id.id}:${it.serverScope}:${it.mediaId}" } ?: id.id

    companion object {
        val itemLimits = listOf(4, 8, 12)
        private const val DEFAULT_PIN_ITEM_LIMIT = 12
    }
}

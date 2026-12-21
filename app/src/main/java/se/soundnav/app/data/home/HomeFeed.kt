package se.soundnav.app.data.home

import se.soundnav.app.data.audiobookshelf.AbsBook
import se.soundnav.app.data.audiobookshelf.AbsBookDetail
import se.soundnav.app.data.audiobookshelf.AbsAuthor
import se.soundnav.app.data.audiobookshelf.AbsSeries
import se.soundnav.app.data.network.model.Song
import se.soundnav.app.data.network.model.Album
import se.soundnav.app.data.local.HomeSectionId
import se.soundnav.app.data.local.MusicExclusions

@kotlinx.serialization.Serializable
data class HomeFeed(
    val liked: List<Song> = emptyList(),
    val forgottenFavorites: List<Song> = emptyList(),
    val genreDiscovery: List<Song> = emptyList(),
    val recentlyAddedSongs: List<Song> = emptyList(),
    val recentlyPlayedSongs: List<Song> = emptyList(),
    val favorites: List<Album> = emptyList(),
    val topRated: List<Album> = emptyList(),
    val recentlyAdded: List<Album> = emptyList(),
    val recentlyPlayed: List<Album> = emptyList(),
    val continueListening: AbsBookDetail? = null,
    val recentlyAddedAudiobooks: List<AbsBook> = emptyList(),
    val recentlyAddedSeries: List<AbsSeries> = emptyList(),
    val newestAuthors: List<AbsAuthor> = emptyList(),
) {
    fun withMusicExclusions(exclusions: MusicExclusions) = if (exclusions.rules.isEmpty()) this else copy(
        liked = liked.filterNot(exclusions::hides),
        forgottenFavorites = forgottenFavorites.filterNot(exclusions::hides),
        genreDiscovery = genreDiscovery.filterNot(exclusions::hides),
        recentlyAddedSongs = recentlyAddedSongs.filterNot(exclusions::hides),
        recentlyPlayedSongs = recentlyPlayedSongs.filterNot(exclusions::hides),
        favorites = favorites.filterNot(exclusions::hides),
        topRated = topRated.filterNot(exclusions::hides),
        recentlyAdded = recentlyAdded.filterNot(exclusions::hides),
        recentlyPlayed = recentlyPlayed.filterNot(exclusions::hides),
    )

    fun cachePreview() = copy(
        forgottenFavorites = forgottenFavorites.take(20), genreDiscovery = genreDiscovery.take(20),
        liked = liked.take(20), recentlyAddedSongs = recentlyAddedSongs.take(20),
        recentlyPlayedSongs = emptyList(), favorites = favorites.take(20),
        topRated = topRated.take(20), recentlyAdded = recentlyAdded.take(20),
        recentlyPlayed = recentlyPlayed.take(20), recentlyAddedAudiobooks = recentlyAddedAudiobooks.take(20),
        recentlyAddedSeries = recentlyAddedSeries.take(20), newestAuthors = newestAuthors.take(20),
    )

    fun withLocalProgress(store: se.soundnav.app.data.local.AudiobookProgressStore): HomeFeed {
        val detail = continueListening ?: return this
        val pending = store.pendingForBook(detail.book.id) ?: return this
        return copy(continueListening = detail.copy(book = detail.book.copy(
            currentTimeSeconds = pending.currentTimeSeconds, durationSeconds = pending.durationSeconds,
            playProgress = (pending.currentTimeSeconds / pending.durationSeconds).toFloat().coerceIn(0f, 1f),
            isFinished = pending.currentTimeSeconds / pending.durationSeconds >= 0.995,
        )))
    }

    fun retainSections(ids: Set<HomeSectionId>) = copy(
        forgottenFavorites = if (HomeSectionId.ForgottenFavorites in ids) forgottenFavorites else emptyList(),
        genreDiscovery = if (HomeSectionId.GenreDiscovery in ids) genreDiscovery else emptyList(),
        liked = if (HomeSectionId.Liked in ids) liked else emptyList(),
        recentlyAddedSongs = if (HomeSectionId.RecentlyAddedSongs in ids) recentlyAddedSongs else emptyList(),
        recentlyPlayedSongs = if (HomeSectionId.RecentlyPlayedSongs in ids) recentlyPlayedSongs else emptyList(),
        favorites = if (HomeSectionId.Favorites in ids) favorites else emptyList(),
        topRated = if (HomeSectionId.TopRated in ids) topRated else emptyList(),
        recentlyAdded = if (HomeSectionId.RecentlyAddedAlbums in ids) recentlyAdded else emptyList(),
        recentlyPlayed = if (HomeSectionId.RecentlyPlayedAlbums in ids) recentlyPlayed else emptyList(),
        continueListening = continueListening.takeIf { HomeSectionId.ContinueListening in ids },
        recentlyAddedAudiobooks = if (HomeSectionId.RecentlyAddedAudiobooks in ids) recentlyAddedAudiobooks else emptyList(),
        recentlyAddedSeries = if (HomeSectionId.RecentlyAddedSeries in ids) recentlyAddedSeries else emptyList(),
        newestAuthors = if (HomeSectionId.NewestAuthors in ids) newestAuthors else emptyList(),
    )

    val isEmpty: Boolean
        get() = liked.isEmpty() &&
            forgottenFavorites.isEmpty() &&
            genreDiscovery.isEmpty() &&
            recentlyAddedSongs.isEmpty() &&
            recentlyPlayedSongs.isEmpty() &&
            favorites.isEmpty() &&
            topRated.isEmpty() &&
            recentlyAdded.isEmpty() &&
            recentlyPlayed.isEmpty() &&
            continueListening == null &&
            recentlyAddedAudiobooks.isEmpty() &&
            recentlyAddedSeries.isEmpty() &&
            newestAuthors.isEmpty()
}

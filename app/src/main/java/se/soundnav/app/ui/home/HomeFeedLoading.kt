package se.soundnav.app.ui.home

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import se.soundnav.app.data.home.favoriteGenres
import se.soundnav.app.data.home.forgottenFavorites
import se.soundnav.app.data.home.genreDiscovery
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import se.soundnav.app.AppContainer
import se.soundnav.app.data.home.HomeFeed
import se.soundnav.app.data.local.HomeSectionId
import se.soundnav.app.data.network.model.Song

typealias HomeFeedUpdate = (HomeFeed) -> HomeFeed

/** Publish each successful section immediately; a failed source never clears saved content. */
internal suspend fun refreshHomeSections(
    requests: Map<HomeSectionId, suspend () -> HomeFeedUpdate>,
    onSuccess: suspend (HomeSectionId, HomeFeedUpdate) -> Unit,
    onFailure: (HomeSectionId) -> Unit,
) = supervisorScope {
    requests.forEach { (id, request) ->
        launch {
            try { onSuccess(id, request()) }
            catch (error: CancellationException) { throw error }
            catch (_: Exception) { onFailure(id) }
        }
    }
}

internal fun homeSectionRequests(
    container: AppContainer,
    visible: Set<HomeSectionId>,
    itemLimit: Int = 20,
): Map<HomeSectionId, suspend () -> HomeFeedUpdate> {
    val music = container.credentialsStore.hasCredentials()
    val abs = container.audiobookshelfRepository.hasConfiguredBackend()
    val repository = container.repository
    val exclusions = container.musicExclusionStore.current()
    val books = container.audiobookshelfRepository
    val requests = linkedMapOf<HomeSectionId, suspend () -> HomeFeedUpdate>()
    val favoritesMutex = Mutex()
    var favorites: List<Song>? = null
    suspend fun loadFavorites(): List<Song> = favoritesMutex.withLock {
        favorites ?: repository.getStarred().also { favorites = it }
    }
    fun add(id: HomeSectionId, enabled: Boolean, request: suspend () -> HomeFeedUpdate) {
        if (enabled && id in visible) requests[id] = request
    }
    add(HomeSectionId.ContinueListening, abs) {
        val detail = container.lastPlayedAudiobookStore.lastPlayedBookId()?.let { books.getBookDetail(it) }
        val updated = detail?.let {
            val time = container.audiobookProgressStore.resumeTimeSeconds(it.book.id, it.book.currentTimeSeconds)
            it.copy(book = it.book.copy(currentTimeSeconds = time,
                isFinished = if (container.audiobookProgressStore.pendingForBook(it.book.id) != null) false else it.book.isFinished))
        }
        val update: HomeFeedUpdate = { it.copy(continueListening = updated).withLocalProgress(container.audiobookProgressStore) }; update
    }
    add(HomeSectionId.RecentlyPlayedSongs, music) {
        val songs = container.lastPlayedSongsStore.recentSongs().asSequence()
            .filter { !exclusions.requiresTags || it.musicTagsJson != null }
            .map { it.toSong() }
            .filterNot(exclusions::hides)
            .take(itemLimit).toList()
        val update: HomeFeedUpdate = { it.copy(recentlyPlayedSongs = songs) }; update
    }
    add(HomeSectionId.Liked, music) {
        val songs = loadFavorites()
        val update: HomeFeedUpdate = { it.copy(liked = songs) }; update
    }
    add(HomeSectionId.ForgottenFavorites, music) {
        val favorites = loadFavorites()
        val history = homeMusicHistory(container)
        val mix = withContext(Dispatchers.Default) { forgottenFavorites(favorites.filterNot(exclusions::hides), history) }
        val update: HomeFeedUpdate = { it.copy(forgottenFavorites = mix) }; update
    }
    add(HomeSectionId.GenreDiscovery, music) {
        val favorites = loadFavorites()
        val history = homeMusicHistory(container)
        val genres = favoriteGenres(favorites.filterNot(exclusions::hides), container.musicPreferenceStore.getHiddenGenres())
            .filterNot(exclusions::hidesGenre)
        val candidates = coroutineScope {
            genres.map { genre -> async { repository.getSongsByGenre(genre, count = 120) } }
                .awaitAll().flatten()
        }
        val mix = genreDiscovery(candidates.filterNot(exclusions::hides), favorites.mapTo(mutableSetOf()) { it.id }, history.keys)
        val update: HomeFeedUpdate = { it.copy(genreDiscovery = mix) }; update
    }
    add(HomeSectionId.RecentlyAddedSongs, music) {
        // Every album is one request, so the long list reads more songs per album instead.
        val songs = repository.getRecentlyAddedSongs(albumCount = 20, limit = itemLimit)
        val update: HomeFeedUpdate = { it.copy(recentlyAddedSongs = songs) }; update
    }
    add(HomeSectionId.Favorites, music) {
        val albums = repository.getStarredAlbums()
        val update: HomeFeedUpdate = { it.copy(favorites = albums) }; update
    }
    add(HomeSectionId.TopRated, music) {
        val albums = repository.getTopRatedAlbums(itemLimit)
        val update: HomeFeedUpdate = { it.copy(topRated = albums) }; update
    }
    add(HomeSectionId.RecentlyAddedAlbums, music) {
        val albums = repository.getRecentlyAddedAlbums(itemLimit)
        val update: HomeFeedUpdate = { it.copy(recentlyAdded = albums) }; update
    }
    add(HomeSectionId.RecentlyPlayedAlbums, music) {
        val albums = repository.getRecentlyPlayedAlbums(itemLimit)
        val update: HomeFeedUpdate = { it.copy(recentlyPlayed = albums) }; update
    }
    add(HomeSectionId.RecentlyAddedAudiobooks, abs) {
        val items = books.getRecentlyAddedBooks(itemLimit)
        val update: HomeFeedUpdate = { it.copy(recentlyAddedAudiobooks = items) }; update
    }
    add(HomeSectionId.RecentlyAddedSeries, abs) {
        val items = books.getRecentlyAddedSeries(itemLimit)
        val update: HomeFeedUpdate = { it.copy(recentlyAddedSeries = items) }; update
    }
    add(HomeSectionId.NewestAuthors, abs) {
        val items = books.getNewestAuthors(itemLimit)
        val update: HomeFeedUpdate = { it.copy(newestAuthors = items) }; update
    }
    return requests
}

private suspend fun homeMusicHistory(container: AppContainer): Map<String, Long> =
    withContext(Dispatchers.IO) {
        val history = container.localListeningStatsStore.musicLastPlayedAt().toMutableMap()
        container.lastPlayedSongsStore.recentSongs().forEach { entry ->
            history[entry.id] = maxOf(history[entry.id] ?: 0L, entry.playedAt)
        }
        history
    }

package se.soundnav.app.ui.home

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import se.soundnav.app.AppContainer
import se.soundnav.app.data.home.HomeFeed
import se.soundnav.app.data.local.HomeSectionId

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
): Map<HomeSectionId, suspend () -> HomeFeedUpdate> {
    val music = container.credentialsStore.hasCredentials()
    val abs = container.audiobookshelfRepository.hasConfiguredBackend()
    val repository = container.repository
    val books = container.audiobookshelfRepository
    val requests = linkedMapOf<HomeSectionId, suspend () -> HomeFeedUpdate>()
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
        val songs = container.lastPlayedSongsStore.recentSongs().take(20).map { it.toSong() }
        val update: HomeFeedUpdate = { it.copy(recentlyPlayedSongs = songs) }; update
    }
    add(HomeSectionId.Liked, music) {
        val songs = repository.getStarred()
        val update: HomeFeedUpdate = { it.copy(liked = songs) }; update
    }
    add(HomeSectionId.RecentlyAddedSongs, music) {
        val songs = repository.getRecentlyAddedSongs(20, 20)
        val update: HomeFeedUpdate = { it.copy(recentlyAddedSongs = songs) }; update
    }
    add(HomeSectionId.Favorites, music) {
        val albums = repository.getStarredAlbums()
        val update: HomeFeedUpdate = { it.copy(favorites = albums) }; update
    }
    add(HomeSectionId.TopRated, music) {
        val albums = repository.getTopRatedAlbums(20)
        val update: HomeFeedUpdate = { it.copy(topRated = albums) }; update
    }
    add(HomeSectionId.RecentlyAddedAlbums, music) {
        val albums = repository.getRecentlyAddedAlbums(20)
        val update: HomeFeedUpdate = { it.copy(recentlyAdded = albums) }; update
    }
    add(HomeSectionId.RecentlyPlayedAlbums, music) {
        val albums = repository.getRecentlyPlayedAlbums(20)
        val update: HomeFeedUpdate = { it.copy(recentlyPlayed = albums) }; update
    }
    add(HomeSectionId.RecentlyAddedAudiobooks, abs) {
        val items = books.getRecentlyAddedBooks(20)
        val update: HomeFeedUpdate = { it.copy(recentlyAddedAudiobooks = items) }; update
    }
    add(HomeSectionId.RecentlyAddedSeries, abs) {
        val items = books.getRecentlyAddedSeries(20)
        val update: HomeFeedUpdate = { it.copy(recentlyAddedSeries = items) }; update
    }
    add(HomeSectionId.NewestAuthors, abs) {
        val items = books.getNewestAuthors(20)
        val update: HomeFeedUpdate = { it.copy(newestAuthors = items) }; update
    }
    return requests
}

package se.soundnav.app.data.home

import java.time.Duration
import java.time.LocalDate
import kotlin.random.Random
import se.soundnav.app.data.network.model.Song

private const val MIX_SIZE = 20

internal fun forgottenFavorites(
    favorites: List<Song>,
    lastPlayed: Map<String, Long>,
    today: LocalDate = LocalDate.now(),
    nowMs: Long = System.currentTimeMillis(),
): List<Song> {
    val cutoff = nowMs - Duration.ofDays(30).toMillis()
    return favorites.distinctBy(Song::id)
        .filter { (lastPlayed[it.id] ?: 0L) < cutoff }
        .sortedBy(Song::id)
        .shuffled(Random(today.toEpochDay()))
        .take(MIX_SIZE)
}

internal fun favoriteGenres(favorites: List<Song>, hiddenGenres: Set<String>): List<String> =
    favorites.mapNotNull { it.genre?.trim()?.takeIf(String::isNotBlank) }
        .groupBy(String::lowercase)
        .filterKeys { it !in hiddenGenres }
        .values
        .sortedWith(compareByDescending<List<String>> { it.size }.thenBy { it.first().lowercase() })
        .take(3)
        .map { it.first() }

internal fun genreDiscovery(
    candidates: List<Song>,
    favorites: Set<String>,
    played: Set<String>,
    today: LocalDate = LocalDate.now(),
): List<Song> = candidates.distinctBy(Song::id)
    .filter { it.id !in favorites && it.id !in played && (it.playCount ?: 0) == 0 }
    .sortedBy(Song::id)
    .shuffled(Random(today.toEpochDay()))
    .take(MIX_SIZE)

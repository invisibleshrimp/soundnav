package se.soundnav.app.data.home

import java.time.Duration
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test
import se.soundnav.app.data.network.model.Song

class PersonalMusicMixesTest {
    private val today = LocalDate.of(2026, 12, 19)
    private val now = Duration.ofDays(1_000).toMillis()

    @Test
    fun forgottenFavoritesExcludeRecentlyPlayedTracks() {
        val favorites = listOf(Song("recent"), Song("old"), Song("unknown"), Song("old"))
        val history = mapOf("recent" to now, "old" to now - Duration.ofDays(31).toMillis())

        val mix = forgottenFavorites(favorites, history, today, now)

        assertEquals(setOf("old", "unknown"), mix.map(Song::id).toSet())
        assertEquals(2, mix.size)
        assertEquals(mix, forgottenFavorites(favorites.reversed(), history, today, now))
    }

    @Test
    fun discoveryExcludesFavoritesAndTracksPlayedLocallyOrOnServer() {
        val candidates = listOf(
            Song("favorite"),
            Song("local"),
            Song("server", playCount = 1),
            Song("new", playCount = 0),
            Song("new", playCount = 0),
        )

        val mix = genreDiscovery(candidates, setOf("favorite"), setOf("local"), today)

        assertEquals(listOf("new"), mix.map(Song::id))
    }

    @Test
    fun favoriteGenresCombineDifferentCapitalizationAndRespectHiddenGenres() {
        val favorites = listOf(
            Song("a", genre = "Rock"), Song("b", genre = " rock "),
            Song("c", genre = "Jazz"), Song("d", genre = "Pop"),
        )

        assertEquals(listOf("Rock", "Pop"), favoriteGenres(favorites, setOf("jazz")))
    }
}

package se.soundnav.app.data.local

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import se.soundnav.app.data.network.model.Artist
import se.soundnav.app.data.network.model.Song

class MusicExclusionsTest {
    private val exclusions = MusicExclusions(listOf(
        MusicExclusion(MusicExclusionKind.Genre, "rock", "Rock"),
        MusicExclusion(MusicExclusionKind.Album, "album-1", "Live", "Artist"),
        MusicExclusion(MusicExclusionKind.Song, "excluded", "Excluded"),
        MusicExclusion(MusicExclusionKind.Artist, "artist-1", "Hidden Artist"),
    ))

    @Test
    fun matchesGenresAndStableIdsIncludingContributors() {
        assertTrue(exclusions.hides(Song("1", genres = listOf(" pop ", " ROCK "))))
        assertTrue(exclusions.hides(Song("2", genre = "Pop; Rock")))
        assertTrue(exclusions.hides(Song("3", albumId = "album-1")))
        assertTrue(exclusions.hides(Song("4", contributors = listOf(Artist("artist-1", "Renamed")))))
        assertTrue(exclusions.hides(Song("5", artist = " HIDDEN ARTIST ")))
        assertFalse(exclusions.hides(Song("6", album = "Live", artist = "Artist", albumId = "other-album")))
        assertFalse(exclusions.hides(Song("7", album = "Live", artist = "Different Artist")))
        assertFalse(exclusions.hides(Song("abs:book:0", genre = "rock")))
    }

    @Test
    fun filteringKeepsOrderAndRetargetsStartIndex() {
        val songs = listOf(Song("before"), Song("excluded"), Song("selected"), Song("after"))
        assertEquals(listOf(songs[0], songs[2], songs[3]) to 1, exclusions.playbackSelection(songs, 2))
        assertEquals(listOf(songs[0], songs[2], songs[3]) to 1, exclusions.playbackSelection(songs, 1))
        assertEquals(emptyList<Song>() to 0, exclusions.playbackSelection(listOf(songs[1]), 0))
    }

    @Test
    fun onlyTheDirectlySelectedSearchResultCanBypassAnExclusion() {
        val songs = listOf(Song("normal"), Song("excluded"), Song("rock-track", genre = "Rock"))
        assertEquals(listOf(songs[1]) to 0, exclusions.playbackSelection(songs, 1, searchSelection = true))
        assertEquals(listOf(songs[0]) to 0, exclusions.playbackSelection(songs, 0, searchSelection = true))
    }

    @Test
    fun cachedSongsPreserveTagsForFiltering() {
        val song = Json.decodeFromString<Song>(
            """{"id":"1","albumId":"album-1","genres":[{"name":"Rock"}],"albumArtists":[{"id":"artist-1","name":"Hidden Artist"}]}""",
        )
        val cached = Json.decodeFromString<Song>(Json.encodeToString(song))
        assertEquals("album-1", cached.albumId)
        assertEquals(listOf("Rock"), cached.genres)
        assertEquals(listOf("artist-1"), cached.contributors.map(Artist::id))
        assertTrue(exclusions.hides(cached))
    }
}

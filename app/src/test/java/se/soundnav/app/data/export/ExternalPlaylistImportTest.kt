package se.soundnav.app.data.export

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import se.soundnav.app.data.local.PendingPlaylistTrack
import se.soundnav.app.data.local.PlaylistOverlay
import se.soundnav.app.data.local.PlaylistOverlaySlot
import se.soundnav.app.data.network.YouTubePlaylistClient
import se.soundnav.app.data.network.model.Song
import se.soundnav.app.data.network.youtubePlaylistUrl
import se.soundnav.app.data.network.youtubeTrack
import se.soundnav.app.ui.playlist.PlaylistRow
import se.soundnav.app.ui.playlist.buildPlaylistRows

class ExternalPlaylistImportTest {
    @Test
    fun spotifyAccountExportKeepsPlaylistsAndRepeatedTracksInOrder() {
        val json = """
            {"playlists":[
              {"name":"Road","items":[
                {"track":{"trackName":"One","artistName":"Band","albumName":"Album","trackUri":"spotify:track:1"}},
                {"track":{"trackName":"Missing","artistName":"Other"}},
                {"track":{"trackName":"One","artistName":"Band"}},
                {"episode":{"episodeName":"Podcast"}, "track":null}
              ]},
              {"name":"Quiet","items":[]}
            ]}
        """.trimIndent()
        val documents = decodePlaylistFile(json)

        assertEquals(listOf("Road", "Quiet"), documents.map { it.name })
        assertEquals(listOf("One", "Missing", "One"), documents.first().items.map { it.title })
        assertEquals("Album", documents.first().items.first().album)
        assertNull(documents.first().items.first().id)
    }

    @Test
    fun soundnavExportsStillDecodeWithTheirServerIds() {
        val oldExport = """
            {"version":1,"type":"playlist","name":"Old","exportedAt":"2026-01-01T00:00:00Z",
            "items":[{"id":"local-id","title":"A song"}]}
        """.trimIndent()

        assertEquals("local-id", decodePlaylistFile(oldExport).single().items.single().id)
    }

    @Test
    fun acceptsPlaylistLinksAndRejectsOtherHosts() {
        val canonical = "https://www.youtube.com/playlist?list=PLabc_123"
        assertEquals(canonical, youtubePlaylistUrl("https://music.youtube.com/playlist?list=PLabc_123&si=example"))
        assertEquals(canonical, youtubePlaylistUrl("https://www.youtube.com/watch?v=abc&list=PLabc_123"))
        assertThrows(IllegalArgumentException::class.java) {
            youtubePlaylistUrl("https://music.youtube.com.example.org/playlist?list=PLabc_123")
        }
        assertThrows(IllegalArgumentException::class.java) {
            youtubePlaylistUrl("https://www.youtube.com/watch?v=abc")
        }
    }

    @Test
    fun youtubeUsesTheOfficialEndpointAndFollowsPlaylistPages() = runBlocking {
        val pages = mutableListOf<String?>()
        val http = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            assertEquals("youtube.googleapis.com", request.url.host)
            assertEquals("/youtube/v3/playlistItems", request.url.encodedPath)
            assertEquals("PLabc", request.url.queryParameter("playlistId"))
            assertNull(request.url.queryParameter("key"))
            assertEquals("test-key", request.header("X-Goog-Api-Key"))
            val page = request.url.queryParameter("pageToken")
            pages += page
            val body = if (page == null) {
                """{"nextPageToken":"next","items":[{"id":"one","snippet":{"title":"First","videoOwnerChannelTitle":"Band - Topic"}}]}"""
            } else {
                """{"items":[{"id":"two","snippet":{"title":"Band - Second (Official Video)"}}]}"""
            }
            Response.Builder().request(request).protocol(Protocol.HTTP_1_1)
                .code(200).message("OK").body(body.toResponseBody()).build()
        }.build()

        val tracks = YouTubePlaylistClient(http).tracks("https://music.youtube.com/playlist?list=PLabc", "test-key")

        assertEquals(listOf(null, "next"), pages)
        assertEquals(listOf("First", "Second"), tracks.values.map { it.title })
        assertEquals(listOf("Band", "Band"), tracks.values.map { it.artist })
        assertFalse("one" in tracks.keys)
    }

    @Test
    fun keepsRecordingVersionsAndSkipsAmbiguousArtistMatches() {
        val studio = Song("studio", title = "Song", artist = "Band", album = "Studio")
        val compilation = studio.copy(id = "compilation", album = "Best of")
        val live = studio.copy(id = "live", title = "Song (Live)", album = "Live")
        val matcher = PlaylistTrackMatcher(listOf(studio, compilation, live))

        assertNull(matcher.match(youtubeTrack("Band - Song (Official Music Video)", "Band VEVO")))
        assertEquals(studio, matcher.match(SoundnavExportItem(title = "Song", artist = "Band", album = "Studio")))
        assertEquals(live, matcher.match(youtubeTrack("Song (Live) (Official Video)", "Band - Topic")))
        assertNull(matcher.match(youtubeTrack("Song", "Unrelated channel")))
    }

    @Test
    fun recoversAlreadyAppendedOccurrencesWithoutAddingDuplicates() {
        val pending = listOf(
            PendingPlaylistTrack("first", serverOccurrence = 2),
            PendingPlaylistTrack("first", serverOccurrence = 3),
            PendingPlaylistTrack("second", serverOccurrence = 1),
        )
        assertEquals(listOf("first", "second"), tracksToAppend(pending, mapOf("first" to 2)))
        assertEquals(emptyList<String>(), tracksToAppend(pending, mapOf("first" to 3, "second" to 1)))
    }

    @Test
    fun rematchedRowRetainsItsPlaceAndRepeatedTracksUseDistinctServerIndexes() {
        val one = Song("one")
        val two = Song("two")
        val overlay = PlaylistOverlay(
            playlistId = "playlist",
            slots = listOf(
                PlaylistOverlaySlot.Matched("one"),
                PlaylistOverlaySlot.Matched("two"),
                PlaylistOverlaySlot.Matched("one"),
            ),
        )

        val rows = buildPlaylistRows(listOf(one, one, two), overlay).filterIsInstance<PlaylistRow.Local>()

        assertEquals(listOf("one", "two", "one"), rows.map { it.song.id })
        assertEquals(listOf(0, 2, 1), rows.map { it.serverIndex })
        assertEquals(listOf(0, 1, 2), rows.map { it.overlayIndex })
    }

    @Test
    fun exportsYouTubeReferenceWithoutPersistingFetchedMissingTrackMetadata() {
        val source = "https://www.youtube.com/playlist?list=PLabc"
        val overlay = PlaylistOverlay("playlist", listOf(PlaylistOverlaySlot.Missing(sourceKey = "ref")), source)
        val rows = buildPlaylistRows(emptyList(), overlay, mapOf(
            "ref" to SoundnavExportItem(title = "Fetched title", artist = "Artist"),
        ))
        val export = buildPlaylistExport("Mix", rows, source)

        assertEquals("Fetched title", (rows.single() as PlaylistRow.Missing).title)
        assertEquals("ref", export.items.single().sourceKey)
        assertEquals(source, export.sourceUrl)
        assertFalse(encodeSoundnavExport(export).contains("Fetched title"))
    }
}

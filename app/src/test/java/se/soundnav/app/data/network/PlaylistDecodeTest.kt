package se.soundnav.app.data.network

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import se.soundnav.app.data.network.model.SubsonicResponseWrapper

class PlaylistDecodeTest {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Test
    fun decodePlaylistWithEntries() {
        val raw = """
        {
          "subsonic-response": {
            "status": "ok",
            "version": "1.16.1",
            "type": "navidrome",
            "playlist": {
              "id": "pl-1",
              "name": "Favorites",
              "songCount": 2,
              "duration": 100,
              "public": false,
              "owner": "root",
              "created": "2023-03-16T03:18:41Z",
              "changed": "2023-03-16T03:18:41Z",
              "entry": [
                {
                  "id": "song-1",
                  "parent": "al-1",
                  "title": "Track One",
                  "isDir": false,
                  "isVideo": false,
                  "type": "music",
                  "albumId": "al-1",
                  "album": "Album",
                  "artistId": "ar-1",
                  "artist": "Artist",
                  "coverArt": "song-1",
                  "duration": 50,
                  "bitRate": 320,
                  "path": "a/b/c.mp3",
                  "bpm": 0,
                  "comment": "",
                  "sortName": "",
                  "mediaType": "song",
                  "musicBrainzId": "",
                  "channelCount": 2,
                  "samplingRate": 44100,
                  "bitDepth": 16
                },
                {
                  "id": "song-2",
                  "title": "Track Two",
                  "isDir": false,
                  "artist": "Artist",
                  "duration": 50
                }
              ]
            }
          }
        }
        """.trimIndent()

        val parsed = json.decodeFromString(SubsonicResponseWrapper.serializer(), raw)
        val playlist = parsed.response.playlist!!
        assertEquals(2, playlist.songCount)
        assertEquals(2, playlist.entry.size)
        assertEquals("Track One", playlist.entry[0].title)
        assertEquals("song-2", playlist.entry[1].id)
    }

    @Test
    fun decodePlaylistWithNumericCoverArtAndDuration() {
        val raw = """
        {
          "subsonic-response": {
            "status": "ok",
            "playlist": {
              "id": 42,
              "name": "Numeric",
              "songCount": 1,
              "entry": [
                {
                  "id": 1001,
                  "title": "Numeric Track",
                  "coverArt": 1001,
                  "duration": 201.7,
                  "isDir": false
                }
              ]
            }
          }
        }
        """.trimIndent()
        val parsed = json.decodeFromString(SubsonicResponseWrapper.serializer(), raw)
        val playlist = parsed.response.playlist!!
        assertEquals(1, playlist.entry.size)
        assertEquals("1001", playlist.entry[0].id)
        assertEquals("1001", playlist.entry[0].coverArt)
        assertEquals(201, playlist.entry[0].duration)
    }

    @Test
    fun decodeSingleEntryObject() {
        val raw = """
        {
          "subsonic-response": {
            "status": "ok",
            "playlist": {
              "id": "pl-1",
              "name": "One",
              "songCount": 1,
              "entry": {
                "id": "song-1",
                "title": "Only",
                "isDir": false
              }
            }
          }
        }
        """.trimIndent()
        val parsed = json.decodeFromString(SubsonicResponseWrapper.serializer(), raw)
        assertEquals(1, parsed.response.playlist!!.entry.size)
    }
}

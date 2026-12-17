package se.soundnav.app.data.local

import android.content.Context
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
sealed class PlaylistOverlaySlot {
    @Serializable
    @SerialName("matched")
    data class Matched(val songId: String) : PlaylistOverlaySlot()

    @Serializable
    @SerialName("missing")
    data class Missing(
        val title: String,
        val artist: String,
        val album: String? = null,
    ) : PlaylistOverlaySlot()
}

@Serializable
data class PlaylistOverlay(
    val playlistId: String,
    val slots: List<PlaylistOverlaySlot> = emptyList(),
    val sourceUrl: String? = null,
)

class PlaylistOverlayStore(context: Context) {

    private val dir = File(context.applicationContext.filesDir, "playlist_overlays").apply { mkdirs() }
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        classDiscriminator = "type"
    }

    fun get(playlistId: String): PlaylistOverlay? {
        val file = fileFor(playlistId)
        if (!file.exists()) return null
        return runCatching {
            json.decodeFromString(PlaylistOverlay.serializer(), file.readText())
        }.getOrNull()
    }

    fun save(overlay: PlaylistOverlay) {
        fileFor(overlay.playlistId).writeText(
            json.encodeToString(PlaylistOverlay.serializer(), overlay),
        )
    }

    fun remove(playlistId: String) {
        fileFor(playlistId).delete()
    }

    private fun fileFor(playlistId: String): File {
        val safe = playlistId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(dir, "$safe.json")
    }
}

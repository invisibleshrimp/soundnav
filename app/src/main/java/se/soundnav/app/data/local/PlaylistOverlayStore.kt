package se.soundnav.app.data.local

import android.content.Context
import android.util.AtomicFile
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
        val title: String = "",
        val artist: String = "",
        val album: String? = null,
        val sourceKey: String? = null,
        val pending: PendingPlaylistTrack? = null,
    ) : PlaylistOverlaySlot()
}

@Serializable
data class PendingPlaylistTrack(val songId: String, val serverOccurrence: Int)

@Serializable
data class PlaylistOverlay(
    val playlistId: String,
    val slots: List<PlaylistOverlaySlot> = emptyList(),
    val sourceUrl: String? = null,
)

class PlaylistOverlayStore(
    context: Context,
    private val serverScope: () -> String? = { null },
) {

    private val dir = File(context.applicationContext.filesDir, "playlist_overlays").apply { mkdirs() }
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        classDiscriminator = "type"
    }

    fun get(playlistId: String, scope: String? = serverScope()): PlaylistOverlay? {
        val scoped = fileFor(playlistId, scope)
        val file = if (scoped.exists()) scoped else fileFor(playlistId, null)
        return runCatching {
            val bytes = AtomicFile(file).readFully()
            json.decodeFromString(PlaylistOverlay.serializer(), bytes.decodeToString())
        }.getOrNull()
    }

    fun save(overlay: PlaylistOverlay, scope: String? = serverScope()) {
        val file = AtomicFile(fileFor(overlay.playlistId, scope))
        val bytes = json.encodeToString(PlaylistOverlay.serializer(), overlay).encodeToByteArray()
        val out = file.startWrite()
        try {
            out.write(bytes)
            file.finishWrite(out)
        } catch (error: Exception) {
            file.failWrite(out)
            throw error
        }
    }

    fun remove(playlistId: String, scope: String? = serverScope()) {
        AtomicFile(fileFor(playlistId, scope)).delete()
        AtomicFile(fileFor(playlistId, null)).delete()
    }

    private fun fileFor(playlistId: String, scope: String?): File {
        val safe = playlistId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val prefix = scope?.let { "$it-" }.orEmpty()
        return File(dir, "$prefix$safe.json")
    }
}

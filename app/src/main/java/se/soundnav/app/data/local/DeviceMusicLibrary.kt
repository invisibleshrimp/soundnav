package se.soundnav.app.data.local

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import se.soundnav.app.data.network.model.Song

class DeviceMusicLibrary(context: Context) {
    private val resolver = context.applicationContext.contentResolver
    private val prefs = context.applicationContext.getSharedPreferences("device_music", Context.MODE_PRIVATE)

    fun selectedFolder(): Uri? = prefs.getString("folder", null)?.let(Uri::parse)

    @Synchronized
    fun selectFolder(uri: Uri) {
        require(uri.scheme == ContentResolver.SCHEME_CONTENT && DocumentsContract.isTreeUri(uri))
        val previous = selectedFolder()
        if (previous == uri && resolver.persistedUriPermissions.any { it.uri == uri && it.isReadPermission }) return
        val read = Intent.FLAG_GRANT_READ_URI_PERMISSION
        resolver.takePersistableUriPermission(uri, read)
        prefs.edit().putString("folder", uri.toString()).apply()
        if (previous != null && previous != uri) {
            runCatching { resolver.releasePersistableUriPermission(previous, read) }
        }
    }

    @Synchronized
    fun clearFolder() {
        val previous = selectedFolder() ?: return
        prefs.edit().remove("folder").apply()
        runCatching { resolver.releasePersistableUriPermission(previous, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    }

    suspend fun songs(folder: Uri): List<Song> = withContext(Dispatchers.IO) {
        val directories = ArrayDeque<String>().apply { add(DocumentsContract.getTreeDocumentId(folder)) }
        val visitedDirectories = mutableSetOf<String>()
        val songs = linkedMapOf<String, Song>()
        while (directories.isNotEmpty()) {
            ensureActive()
            val directory = directories.removeFirst()
            if (!visitedDirectories.add(directory)) continue
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(folder, directory)
            val columns = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE)
            val cursor = resolver.query(children, columns, null, null, null)
                ?: throw IllegalStateException("Music folder is unavailable")
            cursor.use {
                while (it.moveToNext()) {
                    ensureActive()
                    val id = it.getString(0) ?: continue
                    val name = it.getString(1).orEmpty()
                    val mimeType = it.getString(2).orEmpty()
                    if (mimeType == Document.MIME_TYPE_DIR) {
                        directories.add(id)
                    } else if (mimeType.startsWith("audio/") ||
                        name.substringAfterLast('.', "").lowercase() in audioExtensions
                    ) {
                        val uri = DocumentsContract.buildDocumentUriUsingTree(folder, id)
                        if (uri.scheme != ContentResolver.SCHEME_CONTENT) continue
                        songs[id] = Song(
                            id = "$DEVICE_TRACK_PREFIX${connectionScope(uri.toString())}",
                            title = name.substringBeforeLast('.').ifBlank { name },
                            path = uri.toString(),
                        )
                    }
                }
            }
        }
        songs.values.sortedWith(compareBy<Song> { it.title.lowercase() }.thenBy(Song::id))
    }

    private companion object {
        val audioExtensions = setOf("mp3", "flac", "m4a", "m4b", "aac", "wav", "ogg", "oga", "opus", "amr")
    }
}

private const val DEVICE_TRACK_PREFIX = "device-document:"
internal fun isDeviceMusicTrack(id: String?): Boolean = id?.startsWith(DEVICE_TRACK_PREFIX) == true

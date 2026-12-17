package se.soundnav.app.data.local

import android.content.Context

/** Local notes supplement Audiobookshelf bookmarks, whose bookmark API stores only a title. */
class BookmarkNotesStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("soundnav_bookmark_notes", Context.MODE_PRIVATE)

    fun get(bookId: String, timeSeconds: Double): String =
        prefs.getString(key(bookId, timeSeconds), null).orEmpty()

    fun put(bookId: String, timeSeconds: Double, note: String) {
        prefs.edit().putString(key(bookId, timeSeconds), note.trim()).apply()
    }

    fun remove(bookId: String, timeSeconds: Double) {
        prefs.edit().remove(key(bookId, timeSeconds)).apply()
    }

    private fun key(bookId: String, timeSeconds: Double) =
        "$bookId:${kotlin.math.round(timeSeconds).toLong()}"
}

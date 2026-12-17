package se.soundnav.app.data.local

import android.content.Context
import android.content.SharedPreferences

class LastPlayedAudiobookStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun lastPlayedBookId(): String? = prefs.getString(KEY_BOOK_ID, null)

    fun setLastPlayedBookId(bookId: String) {
        prefs.edit().putString(KEY_BOOK_ID, bookId).apply()
    }

    fun clear() {
        prefs.edit().remove(KEY_BOOK_ID).apply()
    }

    private companion object {
        const val PREFS_NAME = "soundnav_last_played_audiobook"
        const val KEY_BOOK_ID = "book_id"
    }
}

package se.soundnav.app.data.local

import android.content.Context
import android.content.SharedPreferences

/** Settings and bookkeeping for the GitHub release update check. */
class UpdatePreferenceStore(private val prefs: SharedPreferences) {

    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
    )

    fun isAutoCheckEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_CHECK, true)

    fun setAutoCheckEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_CHECK, enabled).apply()
    }

    /** True when automatic checks are on and the last check is older than [intervalMillis]. */
    fun isAutoCheckDue(nowMillis: Long, intervalMillis: Long = DAY_MILLIS): Boolean {
        if (!isAutoCheckEnabled()) return false
        val last = prefs.getLong(KEY_LAST_CHECK_MILLIS, 0L)
        return last <= 0L || nowMillis - last >= intervalMillis || nowMillis < last
    }

    fun markChecked(nowMillis: Long) {
        prefs.edit().putLong(KEY_LAST_CHECK_MILLIS, nowMillis).apply()
    }

    fun skippedVersion(): String? = prefs.getString(KEY_SKIPPED_VERSION, null)

    fun skipVersion(version: String) {
        prefs.edit().putString(KEY_SKIPPED_VERSION, version).apply()
    }

    companion object {
        const val PREFS_NAME = "soundnav_update_prefs"
        const val KEY_AUTO_CHECK = "auto_check_enabled"
        const val KEY_LAST_CHECK_MILLIS = "last_check_millis"
        const val KEY_SKIPPED_VERSION = "skipped_version"
        private const val DAY_MILLIS = 24L * 60 * 60 * 1000
    }
}

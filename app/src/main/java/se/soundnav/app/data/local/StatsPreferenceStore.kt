package se.soundnav.app.data.local

import android.content.Context
import android.content.SharedPreferences

class StatsPreferenceStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** User wants the Stats tab visible in the bottom menu. */
    fun isTabEnabled(): Boolean = prefs.getBoolean(KEY_TAB_ENABLED, true)

    fun setTabEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_TAB_ENABLED, enabled).apply()
    }

    fun isAudiobookStatsEnabled(): Boolean = prefs.getBoolean(KEY_AUDIOBOOK_STATS, true)

    fun setAudiobookStatsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUDIOBOOK_STATS, enabled).apply()
    }

    fun isMusicStatsEnabled(): Boolean = prefs.getBoolean(KEY_MUSIC_STATS, true)

    fun setMusicStatsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_MUSIC_STATS, enabled).apply()
    }

    fun isSoundnavStatsEnabled(): Boolean = prefs.getBoolean(KEY_SOUNDNAV_STATS, true)

    fun setSoundnavStatsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SOUNDNAV_STATS, enabled).apply()
    }

    fun isRecentSessionsEnabled(): Boolean = prefs.getBoolean(KEY_RECENT_SESSIONS, true)

    fun setRecentSessionsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_RECENT_SESSIONS, enabled).apply()
    }

    private companion object {
        const val PREFS_NAME = "soundnav_stats_prefs"
        const val KEY_TAB_ENABLED = "stats_tab_enabled"
        const val KEY_AUDIOBOOK_STATS = "stats_audiobook_enabled"
        const val KEY_MUSIC_STATS = "stats_music_enabled"
        const val KEY_SOUNDNAV_STATS = "stats_soundnav_enabled"
        const val KEY_RECENT_SESSIONS = "stats_recent_sessions_enabled"
    }
}

package se.soundnav.app.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AutoOfflineLibrary(val music: Boolean = false, val audiobooks: Boolean = false)

class DownloadPreferenceStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val mutableAutoOfflineLibrary = MutableStateFlow(
        AutoOfflineLibrary(
            music = prefs.getBoolean("auto_offline_music", false),
            audiobooks = prefs.getBoolean("auto_offline_audiobooks", false),
        ),
    )
    val autoOfflineLibrary = mutableAutoOfflineLibrary.asStateFlow()

    fun setAutoOfflineMusic(enabled: Boolean) {
        prefs.edit().putBoolean("auto_offline_music", enabled).apply()
        mutableAutoOfflineLibrary.update { it.copy(music = enabled) }
    }

    fun setAutoOfflineAudiobooks(enabled: Boolean) {
        prefs.edit().putBoolean("auto_offline_audiobooks", enabled).apply()
        mutableAutoOfflineLibrary.update { it.copy(audiobooks = enabled) }
    }

    /** Defaults to true so behavior matches the previous hard Wi-Fi lock. */
    fun isWifiOnly(): Boolean = prefs.getBoolean(KEY_WIFI_ONLY, true)

    fun setWifiOnly(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_WIFI_ONLY, enabled).apply()
    }

    /** Defaults to true so queued WorkManager jobs keep requiring a charger. */
    fun isRequireCharging(): Boolean = prefs.getBoolean(KEY_REQUIRE_CHARGING, true)

    fun setRequireCharging(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_REQUIRE_CHARGING, enabled).apply()
    }

    /** 0 means that downloads may use all available app storage. */
    fun getStorageLimitBytes(): Long = prefs.getLong(KEY_STORAGE_LIMIT_BYTES, 0L)

    fun setStorageLimitBytes(bytes: Long) {
        prefs.edit().putLong(KEY_STORAGE_LIMIT_BYTES, bytes.coerceAtLeast(0L)).apply()
    }

    fun getConcurrentDownloads(): Int =
        prefs.getInt(KEY_CONCURRENT_DOWNLOADS, DEFAULT_CONCURRENT_DOWNLOADS)
            .coerceIn(MIN_CONCURRENT_DOWNLOADS, MAX_CONCURRENT_DOWNLOADS)

    fun setConcurrentDownloads(count: Int) {
        prefs.edit().putInt(
            KEY_CONCURRENT_DOWNLOADS,
            count.coerceIn(MIN_CONCURRENT_DOWNLOADS, MAX_CONCURRENT_DOWNLOADS),
        ).apply()
    }

    fun isAutoDownloadNextAudiobookEnabled(): Boolean =
        prefs.getBoolean(KEY_AUTO_DOWNLOAD_NEXT_AUDIOBOOK, false)

    fun setAutoDownloadNextAudiobookEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_DOWNLOAD_NEXT_AUDIOBOOK, enabled).apply()
    }

    fun getOfflineSeriesIds(): Set<String> =
        prefs.getStringSet(KEY_OFFLINE_SERIES, emptySet())?.toSet().orEmpty()

    fun setSeriesOffline(seriesId: String, enabled: Boolean) {
        val ids = getOfflineSeriesIds().toMutableSet()
        if (enabled) ids.add(seriesId) else ids.remove(seriesId)
        prefs.edit().putStringSet(KEY_OFFLINE_SERIES, ids).apply()
    }

    /** Zero disables automatic cleanup. */
    fun getAutoCleanupDays(): Int = prefs.getInt(KEY_AUTO_CLEANUP_DAYS, 0)

    fun setAutoCleanupDays(days: Int) {
        prefs.edit().putInt(KEY_AUTO_CLEANUP_DAYS, days.coerceAtLeast(0)).apply()
    }

    private companion object {
        const val PREFS_NAME = "soundnav_download_prefs"
        const val KEY_WIFI_ONLY = "wifi_only_downloads"
        const val KEY_REQUIRE_CHARGING = "require_charging_downloads"
        const val KEY_STORAGE_LIMIT_BYTES = "storage_limit_bytes"
        const val KEY_CONCURRENT_DOWNLOADS = "concurrent_downloads"
        const val KEY_AUTO_DOWNLOAD_NEXT_AUDIOBOOK = "auto_download_next_audiobook"
        const val KEY_OFFLINE_SERIES = "offline_series"
        const val KEY_AUTO_CLEANUP_DAYS = "auto_cleanup_days"
        const val DEFAULT_CONCURRENT_DOWNLOADS = 2
        const val MIN_CONCURRENT_DOWNLOADS = 1
        const val MAX_CONCURRENT_DOWNLOADS = 4
    }
}

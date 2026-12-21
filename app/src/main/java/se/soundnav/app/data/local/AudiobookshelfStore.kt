package se.soundnav.app.data.local

import android.content.Context
import android.content.SharedPreferences
import se.soundnav.app.data.metadata.SeriesLookupSource
import se.soundnav.app.data.network.normalizeOptionalServerUrl
import se.soundnav.app.data.network.normalizeServerUrl
import se.soundnav.app.ui.audiobooks.AudiobooksFilter

data class AudiobookshelfCredentials(
    val serverUrl: String,
    val username: String,
    val password: String,
    val token: String,
    val libraryId: String,
    val serverName: String? = null,
    val internalUrl: String? = null,
    val externalUrl: String? = null,
    /** ABS 2.26+/3.x refresh token; null on older servers, whose [token] never expires. */
    val refreshToken: String? = null,
) {
    fun displayLabel(): String = serverName?.takeIf { it.isNotBlank() } ?: serverUrl
}

class AudiobookshelfCredentialsStore(context: Context) {

    private val appContext = context.applicationContext
    private val legacyPrefs: SharedPreferences =
        appContext.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
    private val encryptedPrefs: SharedPreferences? =
        createEncryptedSharedPreferences(appContext, ENCRYPTED_PREFS_NAME)

    private val prefs: SharedPreferences = encryptedPrefs ?: legacyPrefs

    init {
        if (encryptedPrefs != null) {
            migratePlaintextSecrets(
                legacyPrefs = legacyPrefs,
                encryptedPrefs = encryptedPrefs,
                secretKeys = setOf(KEY_PASSWORD, KEY_TOKEN, KEY_REFRESH_TOKEN),
                migrationFlagKey = KEY_MIGRATION_DONE,
                copyKeys = setOf(
                    KEY_SERVER_URL,
                    KEY_SERVER_NAME,
                    KEY_USERNAME,
                    KEY_LIBRARY_ID,
                    KEY_INTERNAL_URL,
                    KEY_EXTERNAL_URL,
                ),
            )
        }
    }

    fun hasCredentials(): Boolean = getCredentials() != null

    fun getCredentials(): AudiobookshelfCredentials? {
        val serverUrl = readString(KEY_SERVER_URL)?.trim().orEmpty()
        val username = readString(KEY_USERNAME)?.trim().orEmpty()
        val password = readString(KEY_PASSWORD).orEmpty()
        val token = readString(KEY_TOKEN).orEmpty()
        val libraryId = readString(KEY_LIBRARY_ID).orEmpty()
        if (serverUrl.isBlank() || username.isBlank() || token.isBlank() || libraryId.isBlank()) {
            return null
        }
        return AudiobookshelfCredentials(
            serverUrl = normalizeServerUrl(serverUrl),
            username = username,
            password = password,
            token = token,
            libraryId = libraryId,
            serverName = readString(KEY_SERVER_NAME)?.trim()?.takeIf { it.isNotBlank() },
            internalUrl = normalizeOptionalServerUrl(readString(KEY_INTERNAL_URL)),
            externalUrl = normalizeOptionalServerUrl(readString(KEY_EXTERNAL_URL)),
            refreshToken = readString(KEY_REFRESH_TOKEN)?.takeIf { it.isNotBlank() },
        )
    }

    fun saveCredentials(
        serverUrl: String,
        username: String,
        password: String,
        token: String,
        libraryId: String,
        serverName: String? = null,
        internalUrl: String? = null,
        externalUrl: String? = null,
        // Re-saving the same login (server name, URLs) keeps its refresh token; a new login passes its own.
        refreshToken: String? = getCredentials()?.takeIf { it.token == token }?.refreshToken,
    ) {
        putOptionalString(KEY_REFRESH_TOKEN, refreshToken)
        prefs.edit()
            .putString(KEY_SERVER_URL, normalizeServerUrl(serverUrl))
            .putString(KEY_USERNAME, username.trim())
            .putString(KEY_PASSWORD, password)
            .putString(KEY_TOKEN, token)
            .putString(KEY_LIBRARY_ID, libraryId)
            .apply()
        putOptionalString(KEY_SERVER_NAME, serverName?.trim())
        putOptionalUrl(KEY_INTERNAL_URL, internalUrl)
        putOptionalUrl(KEY_EXTERNAL_URL, externalUrl)
        legacyPrefs.edit()
            .remove(KEY_SERVER_URL)
            .remove(KEY_SERVER_NAME)
            .remove(KEY_USERNAME)
            .remove(KEY_PASSWORD)
            .remove(KEY_TOKEN)
            .remove(KEY_LIBRARY_ID)
            .putBoolean(KEY_MIGRATION_DONE, true)
            .apply()
    }

    /** Stores renewed tokens for the current login (ABS access tokens expire after about an hour). */
    fun updateTokens(token: String, refreshToken: String?) {
        prefs.edit().putString(KEY_TOKEN, token).apply()
        putOptionalString(KEY_REFRESH_TOKEN, refreshToken)
    }

    fun updateLibraryId(libraryId: String) {
        prefs.edit().putString(KEY_LIBRARY_ID, libraryId).apply()
    }

    fun clearCredentials() {
        prefs.edit()
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_SERVER_URL)
            .remove(KEY_SERVER_NAME)
            .remove(KEY_USERNAME)
            .remove(KEY_PASSWORD)
            .remove(KEY_TOKEN)
            .remove(KEY_LIBRARY_ID)
            .remove(KEY_INTERNAL_URL)
            .remove(KEY_EXTERNAL_URL)
            .apply()
        legacyPrefs.edit()
            .remove(KEY_SERVER_URL)
            .remove(KEY_SERVER_NAME)
            .remove(KEY_USERNAME)
            .remove(KEY_PASSWORD)
            .remove(KEY_TOKEN)
            .remove(KEY_LIBRARY_ID)
            .remove(KEY_INTERNAL_URL)
            .remove(KEY_EXTERNAL_URL)
            .apply()
    }

    private fun putOptionalString(key: String, value: String?) {
        if (!value.isNullOrBlank()) {
            prefs.edit().putString(key, value).apply()
        } else {
            prefs.edit().remove(key).apply()
        }
    }

    private fun putOptionalUrl(key: String, url: String?) {
        val normalized = normalizeOptionalServerUrl(url)
        if (normalized != null) {
            prefs.edit().putString(key, normalized).apply()
        } else {
            prefs.edit().remove(key).apply()
        }
    }

    private fun readString(key: String): String? {
        return prefs.getString(key, null)
            ?: legacyPrefs.getString(key, null)
    }

    private fun normalizeServerUrl(url: String): String =
        se.soundnav.app.data.network.normalizeServerUrl(url)

    private companion object {
        const val LEGACY_PREFS_NAME = "soundnav_audiobookshelf_credentials"
        const val ENCRYPTED_PREFS_NAME = "soundnav_audiobookshelf_credentials_encrypted_v1"
        const val KEY_SERVER_URL = "server_url"
        const val KEY_SERVER_NAME = "server_name"
        const val KEY_INTERNAL_URL = "server_url_internal"
        const val KEY_EXTERNAL_URL = "server_url_external"
        const val KEY_USERNAME = "username"
        const val KEY_PASSWORD = "password"
        const val KEY_TOKEN = "token"
        const val KEY_REFRESH_TOKEN = "refresh_token"
        const val KEY_LIBRARY_ID = "library_id"
        const val KEY_MIGRATION_DONE = "encrypted_migration_done"
    }
}

enum class AudiobookSkipIntervalSeconds(val seconds: Int, val storageValue: String) {
    TEN(10, "10"),
    FIFTEEN(15, "15"),
    THIRTY(30, "30"),
    SIXTY(60, "60"),
    ;

    val millis: Long get() = seconds * 1_000L

    companion object {
        fun fromStorage(value: String?): AudiobookSkipIntervalSeconds =
            entries.firstOrNull { it.storageValue == value } ?: TEN
    }
}

class AudiobooksPreferenceStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** User wants the Audiobooks tab visible (still requires ABS credentials). */
    fun isTabEnabled(): Boolean = prefs.getBoolean(KEY_TAB_ENABLED, true)

    fun setTabEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_TAB_ENABLED, enabled).apply()
    }

    fun getDefaultPlaybackSpeed(): Float =
        prefs.getFloat(KEY_DEFAULT_PLAYBACK_SPEED, DEFAULT_PLAYBACK_SPEED)

    fun setDefaultPlaybackSpeed(speed: Float) {
        prefs.edit().putFloat(KEY_DEFAULT_PLAYBACK_SPEED, speed).apply()
    }

    fun getPlaybackSpeedForBook(bookId: String): Float? =
        prefs.getFloat("book_speed_$bookId", -1f).takeIf { it > 0f }

    fun setPlaybackSpeedForBook(bookId: String, speed: Float) {
        prefs.edit().putFloat("book_speed_$bookId", speed).apply()
    }

    fun getSkipIntervalSeconds(forward: Boolean): AudiobookSkipIntervalSeconds =
        AudiobookSkipIntervalSeconds.fromStorage(
            prefs.getString(skipIntervalKey(forward), null) ?: prefs.getString(KEY_SKIP_INTERVAL_SECONDS, null),
        )

    fun setSkipIntervalSeconds(forward: Boolean, interval: AudiobookSkipIntervalSeconds) {
        prefs.edit().putString(skipIntervalKey(forward), interval.storageValue).apply()
    }

    private fun skipIntervalKey(forward: Boolean): String =
        if (forward) "audiobook_skip_forward_seconds" else "audiobook_skip_back_seconds"

    fun getDefaultAudiobooksFilter(): AudiobooksFilter? =
        AudiobooksFilter.fromStorage(prefs.getString(KEY_DEFAULT_AUDIOBOOKS_FILTER, null))

    fun setDefaultAudiobooksFilter(filter: AudiobooksFilter?) {
        prefs.edit().apply {
            if (filter == null) {
                remove(KEY_DEFAULT_AUDIOBOOKS_FILTER)
            } else {
                putString(KEY_DEFAULT_AUDIOBOOKS_FILTER, filter.storageValue)
            }
        }.apply()
    }

    fun isDefaultShowOnlyNotCompleted(): Boolean =
        prefs.getBoolean(KEY_DEFAULT_SHOW_ONLY_NOT_COMPLETED, false)

    fun setDefaultShowOnlyNotCompleted(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DEFAULT_SHOW_ONLY_NOT_COMPLETED, enabled).apply()
    }

    fun hideLibraryPills(): Boolean =
        prefs.getBoolean(KEY_HIDE_LIBRARY_PILLS, false)

    fun setHideLibraryPills(hidden: Boolean) {
        prefs.edit().putBoolean(KEY_HIDE_LIBRARY_PILLS, hidden).apply()
    }

    /** If enabled, look up titles missing from a series online and show them greyed out. */
    fun showMissingSeriesBooks(): Boolean =
        prefs.getBoolean(KEY_SHOW_MISSING_SERIES_BOOKS, false)

    fun setShowMissingSeriesBooks(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_MISSING_SERIES_BOOKS, enabled).apply()
    }

    /** Notify when followed authors have a new book online (Open Library). */
    fun isFollowedAuthorNotificationsEnabled(): Boolean =
        prefs.getBoolean(KEY_FOLLOWED_AUTHOR_NOTIFICATIONS, true)

    fun setFollowedAuthorNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_FOLLOWED_AUTHOR_NOTIFICATIONS, enabled).apply()
    }

    /** Ask device-vs-server when ABS progress changed elsewhere. Off: the device position wins. */
    fun isAskOnProgressConflictEnabled(): Boolean =
        prefs.getBoolean(KEY_ASK_ON_PROGRESS_CONFLICT, false)

    fun setAskOnProgressConflictEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ASK_ON_PROGRESS_CONFLICT, enabled).apply()
    }

    /** Offer to continue an audiobook that was last played on another device. */
    fun isContinueFromOtherDeviceEnabled(): Boolean =
        prefs.getBoolean(KEY_CONTINUE_FROM_OTHER_DEVICE, true)

    fun setContinueFromOtherDeviceEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CONTINUE_FROM_OTHER_DEVICE, enabled).apply()
    }

    fun isMissingSeriesSourceEnabled(source: SeriesLookupSource): Boolean =
        prefs.getBoolean(sourcePrefKey(source), source == SeriesLookupSource.Hardcover)

    fun setMissingSeriesSourceEnabled(source: SeriesLookupSource, enabled: Boolean) {
        prefs.edit().putBoolean(sourcePrefKey(source), enabled).apply()
    }

    /** Enabled catalog sources for missing-series lookup, in preferred query order. */
    fun enabledMissingSeriesSources(): Set<SeriesLookupSource> {
        val enabled = SeriesLookupSource.entries.filterTo(linkedSetOf()) { source ->
            isMissingSeriesSourceEnabled(source)
        }
        // Keep the feature usable even if the user turns every source off.
        if (enabled.isEmpty()) {
            enabled += SeriesLookupSource.Hardcover
        }
        return enabled
    }

    private val libraryPresentation by lazy {
        LibraryPresentationPreferences(prefs, KEY_LIBRARY_VIEW_MODE, KEY_LIBRARY_SORT_ORDER)
    }

    fun remembersLibraryPresentationPerType(): Boolean = libraryPresentation.isPerType()

    fun setRememberLibraryPresentationPerType(enabled: Boolean) = libraryPresentation.setPerType(enabled)

    fun getLibraryViewMode(filter: AudiobooksFilter?): LibraryViewMode =
        libraryPresentation.viewMode(filter?.storageValue)

    fun setLibraryViewMode(filter: AudiobooksFilter?, mode: LibraryViewMode) =
        libraryPresentation.setViewMode(filter?.storageValue, mode)

    fun getLibrarySortOrder(filter: AudiobooksFilter?): LibrarySortOrder =
        libraryPresentation.sortOrder(filter?.storageValue)

    fun setLibrarySortOrder(filter: AudiobooksFilter?, order: LibrarySortOrder) =
        libraryPresentation.setSortOrder(filter?.storageValue, order)

    fun getSecondaryFilterType(): LibrarySecondaryFilterType? =
        LibrarySecondaryFilterType.fromStorage(prefs.getString(KEY_SECONDARY_FILTER_TYPE, null))

    fun getSecondaryFilterValue(): String? =
        prefs.getString(KEY_SECONDARY_FILTER_VALUE, null)?.takeIf { it.isNotBlank() }

    fun setSecondaryFilter(type: LibrarySecondaryFilterType?, value: String?) {
        prefs.edit().apply {
            if (type == null || value.isNullOrBlank()) {
                remove(KEY_SECONDARY_FILTER_TYPE)
                remove(KEY_SECONDARY_FILTER_VALUE)
            } else {
                putString(KEY_SECONDARY_FILTER_TYPE, type.storageValue)
                putString(KEY_SECONDARY_FILTER_VALUE, value)
            }
        }.apply()
    }

    private companion object {
        const val PREFS_NAME = "soundnav_audiobooks_prefs"
        const val KEY_TAB_ENABLED = "audiobooks_tab_enabled"
        const val KEY_DEFAULT_PLAYBACK_SPEED = "default_playback_speed"
        const val KEY_SKIP_INTERVAL_SECONDS = "skip_interval_seconds"
        const val KEY_DEFAULT_AUDIOBOOKS_FILTER = "default_audiobooks_filter"
        const val KEY_DEFAULT_SHOW_ONLY_NOT_COMPLETED = "default_show_only_not_completed"
        const val KEY_HIDE_LIBRARY_PILLS = "hide_library_pills"
        const val KEY_SHOW_MISSING_SERIES_BOOKS = "show_missing_series_books"
        const val KEY_FOLLOWED_AUTHOR_NOTIFICATIONS = "followed_author_notifications_enabled"
        const val KEY_ASK_ON_PROGRESS_CONFLICT = "ask_on_progress_conflict"
        const val KEY_CONTINUE_FROM_OTHER_DEVICE = "continue_from_other_device"
        const val KEY_LIBRARY_VIEW_MODE = "audiobooks_view_mode"
        const val KEY_LIBRARY_SORT_ORDER = "audiobooks_sort_order"
        const val KEY_SECONDARY_FILTER_TYPE = "audiobooks_secondary_filter_type"
        const val KEY_SECONDARY_FILTER_VALUE = "audiobooks_secondary_filter_value"
        const val DEFAULT_PLAYBACK_SPEED = 1f

        fun sourcePrefKey(source: SeriesLookupSource): String =
            "missing_series_source_${source.storageKey}"
    }
}

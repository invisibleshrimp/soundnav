package se.soundnav.app.data.local

import android.content.Context
import android.content.SharedPreferences
import se.soundnav.app.R
import se.soundnav.app.ui.library.LibraryFilter

enum class SongTapAction(val labelRes: Int) {
    PlayFromHere(R.string.settings_song_tap_play_from_here),
    PlayOnlySong(R.string.settings_song_tap_play_only),
    AddToQueue(R.string.settings_song_tap_enqueue),
}

enum class LyricsSource(val storageValue: String) {
    SERVER("server"),
    LRCLIB("lrclib"),
    ;

    companion object {
        fun fromStorage(value: String?): LyricsSource {
            return entries.firstOrNull { it.storageValue == value } ?: SERVER
        }
    }
}

class MusicPreferenceStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** User wants the Music tab visible (still requires Navidrome credentials). */
    fun isTabEnabled(): Boolean = prefs.getBoolean(KEY_TAB_ENABLED, true)

    fun setTabEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_TAB_ENABLED, enabled).apply()
    }

    fun isAutoplayEnabled(): Boolean = prefs.getBoolean("autoplay_enabled", false)

    fun setAutoplayEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("autoplay_enabled", enabled).apply()
    }

    /** Save the play queue on the music server and offer to continue it from other devices. */
    fun isQueueSyncEnabled(): Boolean = prefs.getBoolean(KEY_QUEUE_SYNC, true)

    fun setQueueSyncEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_QUEUE_SYNC, enabled).apply()
    }

    /** 0 = original quality (no maxBitRate param). Otherwise kbps for Subsonic stream.view. */
    fun getMaxBitRateKbps(): Int = prefs.getInt(KEY_MAX_BITRATE_KBPS, DEFAULT_MAX_BITRATE_KBPS)

    fun setMaxBitRateKbps(kbps: Int) {
        prefs.edit().putInt(KEY_MAX_BITRATE_KBPS, kbps).apply()
    }

    /** If enabled, try MusicBrainz/Cover Art Archive for tracks without server artwork. */
    fun isOnlineCoverFallbackEnabled(): Boolean = prefs.getBoolean(KEY_ONLINE_COVER_FALLBACK, false)

    fun setOnlineCoverFallbackEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ONLINE_COVER_FALLBACK, enabled).apply()
    }

    /** If enabled, show a lyrics button in the full-screen music player. */
    fun isLyricsEnabled(): Boolean = prefs.getBoolean(KEY_LYRICS_ENABLED, false)

    fun setLyricsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LYRICS_ENABLED, enabled).apply()
    }

    fun getLyricsSource(): LyricsSource {
        return LyricsSource.fromStorage(prefs.getString(KEY_LYRICS_SOURCE, null))
    }

    fun setLyricsSource(source: LyricsSource) {
        prefs.edit().putString(KEY_LYRICS_SOURCE, source.storageValue).apply()
    }

    /** Music-only volume overlap between tracks. Off when duration is 0. */
    fun isCrossfadeEnabled(): Boolean = getCrossfadeDurationSeconds() > 0

    fun getReplayGainMode(): ReplayGainMode =
        ReplayGainMode.fromStorage(prefs.getString(KEY_REPLAY_GAIN_MODE, null))

    fun setReplayGainMode(mode: ReplayGainMode) {
        prefs.edit().putString(KEY_REPLAY_GAIN_MODE, mode.storageValue).apply()
    }

    /** Extra gain in dB added on top of ReplayGain (-6…+6). */
    fun getReplayGainPreampDb(): Int = prefs.getInt(KEY_REPLAY_GAIN_PREAMP, 0).coerceIn(-6, 6)

    fun setReplayGainPreampDb(db: Int) {
        prefs.edit().putInt(KEY_REPLAY_GAIN_PREAMP, db.coerceIn(-6, 6)).apply()
    }

    fun isEqualizerEnabled(): Boolean = prefs.getBoolean(KEY_EQ_ENABLED, false)

    fun setEqualizerEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_EQ_ENABLED, enabled).apply()
    }

    fun getEqualizerPreset(): EqualizerPreset =
        EqualizerPreset.fromStorage(prefs.getString(KEY_EQ_PRESET, null))

    fun setEqualizerPreset(preset: EqualizerPreset) {
        prefs.edit().putString(KEY_EQ_PRESET, preset.storageValue).apply()
    }

    /** Custom band gains in dB, one per [EqualizerBandFrequencies]. */
    fun getCustomEqualizerBands(): IntArray {
        val stored = prefs.getString(KEY_EQ_CUSTOM_BANDS, null)
            ?.split(',')
            ?.mapNotNull { it.trim().toIntOrNull() }
            .orEmpty()
        return IntArray(EqualizerBandFrequencies.size) { index ->
            (stored.getOrNull(index) ?: 0).coerceIn(-EqualizerMaxBandDb, EqualizerMaxBandDb)
        }
    }

    fun setCustomEqualizerBands(bands: IntArray) {
        val value = bands.joinToString(",") { it.coerceIn(-EqualizerMaxBandDb, EqualizerMaxBandDb).toString() }
        prefs.edit().putString(KEY_EQ_CUSTOM_BANDS, value).apply()
    }

    /** Band gains in dB for the active preset (custom bands when [EqualizerPreset.CUSTOM]). */
    fun getActiveEqualizerBands(): IntArray {
        val preset = getEqualizerPreset()
        return if (preset == EqualizerPreset.CUSTOM) getCustomEqualizerBands() else preset.bandsDb.copyOf()
    }

    fun getCrossfadeDurationSeconds(): Int =
        prefs.getInt(KEY_CROSSFADE_SECONDS, DEFAULT_CROSSFADE_SECONDS).coerceIn(0, MAX_CROSSFADE_SECONDS)

    fun setCrossfadeDurationSeconds(seconds: Int) {
        prefs.edit().putInt(KEY_CROSSFADE_SECONDS, seconds.coerceIn(0, MAX_CROSSFADE_SECONDS)).apply()
    }

    /** Notify when followed artists get new albums (WorkManager poll). */
    fun isFollowedArtistNotificationsEnabled(): Boolean =
        prefs.getBoolean(KEY_FOLLOWED_ARTIST_NOTIFICATIONS, true)

    fun setFollowedArtistNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_FOLLOWED_ARTIST_NOTIFICATIONS, enabled).apply()
    }

    fun getDefaultLibraryFilter(): LibraryFilter? =
        LibraryFilter.fromStorage(prefs.getString(KEY_DEFAULT_LIBRARY_FILTER, null))

    fun setDefaultLibraryFilter(filter: LibraryFilter?) {
        prefs.edit().apply {
            if (filter == null) {
                remove(KEY_DEFAULT_LIBRARY_FILTER)
            } else {
                putString(KEY_DEFAULT_LIBRARY_FILTER, filter.storageValue)
            }
        }.apply()
    }

    fun getSongTapAction(): SongTapAction =
        SongTapAction.entries.firstOrNull { it.name == prefs.getString("song_tap_action", null) }
            ?: SongTapAction.PlayFromHere

    fun setSongTapAction(action: SongTapAction) {
        prefs.edit().putString("song_tap_action", action.name).apply()
    }

    private val libraryPresentation by lazy {
        LibraryPresentationPreferences(prefs, KEY_LIBRARY_VIEW_MODE, KEY_LIBRARY_SORT_ORDER)
    }

    fun remembersLibraryPresentationPerType(): Boolean = libraryPresentation.isPerType()

    fun setRememberLibraryPresentationPerType(enabled: Boolean) = libraryPresentation.setPerType(enabled)

    fun getLibraryViewMode(filter: LibraryFilter?): LibraryViewMode =
        libraryPresentation.viewMode(filter?.storageValue)

    fun setLibraryViewMode(filter: LibraryFilter?, mode: LibraryViewMode) =
        libraryPresentation.setViewMode(filter?.storageValue, mode)

    fun getLibrarySortOrder(filter: LibraryFilter?): LibrarySortOrder =
        libraryPresentation.sortOrder(filter?.storageValue)

    fun setLibrarySortOrder(filter: LibraryFilter?, order: LibrarySortOrder) =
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

    fun getHiddenGenres(): Set<String> {
        return prefs.getStringSet(KEY_HIDDEN_GENRES, emptySet())
            .orEmpty()
            .mapNotNull { normalizeGenreKey(it) }
            .toSet()
    }

    fun setHiddenGenres(genres: Set<String>) {
        val normalized = genres.mapNotNull(::normalizeGenreKey).toSet()
        prefs.edit().putStringSet(KEY_HIDDEN_GENRES, normalized).apply()
    }

    fun isGenreHidden(genre: String?): Boolean {
        val key = normalizeGenreKey(genre) ?: return false
        return getHiddenGenres().contains(key)
    }

    private fun normalizeGenreKey(value: String?): String? {
        val normalized = value?.trim()?.lowercase()
        return normalized?.takeIf { it.isNotBlank() }
    }

    private companion object {
        const val PREFS_NAME = "soundnav_music_prefs"
        const val KEY_TAB_ENABLED = "music_tab_enabled"
        const val KEY_QUEUE_SYNC = "queue_sync_enabled"
        const val KEY_MAX_BITRATE_KBPS = "max_bitrate_kbps"
        const val KEY_ONLINE_COVER_FALLBACK = "online_cover_fallback_enabled"
        const val KEY_LYRICS_ENABLED = "lyrics_enabled"
        const val KEY_LYRICS_SOURCE = "lyrics_source"
        const val KEY_CROSSFADE_SECONDS = "crossfade_seconds"
        const val KEY_REPLAY_GAIN_MODE = "replay_gain_mode"
        const val KEY_REPLAY_GAIN_PREAMP = "replay_gain_preamp_db"
        const val KEY_EQ_ENABLED = "equalizer_enabled"
        const val KEY_EQ_PRESET = "equalizer_preset"
        const val KEY_EQ_CUSTOM_BANDS = "equalizer_custom_bands"
        const val KEY_FOLLOWED_ARTIST_NOTIFICATIONS = "followed_artist_notifications_enabled"
        const val KEY_DEFAULT_LIBRARY_FILTER = "default_library_filter"
        const val DEFAULT_CROSSFADE_SECONDS = 0
        const val MAX_CROSSFADE_SECONDS = 12
        const val KEY_LIBRARY_VIEW_MODE = "library_view_mode"
        const val KEY_LIBRARY_SORT_ORDER = "library_sort_order"
        const val KEY_SECONDARY_FILTER_TYPE = "library_secondary_filter_type"
        const val KEY_SECONDARY_FILTER_VALUE = "library_secondary_filter_value"
        const val KEY_HIDDEN_GENRES = "hidden_genres"
        const val DEFAULT_MAX_BITRATE_KBPS = 0
    }
}

package se.soundnav.app.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import se.soundnav.app.playback.ChapterSleepTarget

enum class SleepTimerMode(val storageValue: String) {
    STRICT("strict"),
    IDLE_AWARE("idle_aware"),
    ;

    companion object {
        fun fromStorage(value: String?): SleepTimerMode {
            // Default to idle-aware: countdown runs while listening without phone use.
            return entries.firstOrNull { it.storageValue == value } ?: IDLE_AWARE
        }
    }
}

class SleepTimerPreferenceStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val mutableChapterTarget = MutableStateFlow<ChapterSleepTarget?>(null)
    val chapterTarget = mutableChapterTarget.asStateFlow()

    fun setChapterTimer(target: ChapterSleepTarget) {
        clearTimer()
        mutableChapterTarget.value = target
    }

    /** Consume only the target that was scheduled, preserving a newer choice. */
    fun clearChapterTimer(target: ChapterSleepTarget): Boolean =
        mutableChapterTarget.compareAndSet(target, null)

    fun getMode(): SleepTimerMode {
        return SleepTimerMode.fromStorage(prefs.getString(KEY_MODE, null))
    }

    fun setMode(mode: SleepTimerMode) {
        prefs.edit().putString(KEY_MODE, mode.storageValue).apply()
    }

    /** Minutes to rewind when sleep timer expires on an audiobook. 0 = off. Default 5. */
    fun getAudiobookSleepRewindMinutes(): Int =
        prefs.getInt(KEY_AUDIOBOOK_SLEEP_REWIND_MINUTES, DEFAULT_AUDIOBOOK_SLEEP_REWIND_MINUTES)

    fun setAudiobookSleepRewindMinutes(minutes: Int) {
        prefs.edit().putInt(KEY_AUDIOBOOK_SLEEP_REWIND_MINUTES, minutes.coerceAtLeast(0)).apply()
    }

    fun audiobookSleepRewindMillis(): Long {
        if (!isAudiobookSleepRewindEnabled()) return 0L
        return getAudiobookSleepRewindMinutes().coerceAtLeast(0) * MILLIS_PER_MINUTE
    }

    fun isAudiobookSleepRewindEnabled(): Boolean =
        prefs.getBoolean(KEY_AUDIOBOOK_SLEEP_REWIND_ENABLED, true)

    fun setAudiobookSleepRewindEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUDIOBOOK_SLEEP_REWIND_ENABLED, enabled).apply()
    }

    fun isSleepFadeOutEnabled(): Boolean =
        prefs.getBoolean(KEY_SLEEP_FADE_OUT_ENABLED, true)

    fun setSleepFadeOutEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SLEEP_FADE_OUT_ENABLED, enabled).apply()
    }

    fun isAutoSleepTimerEnabled(): Boolean =
        prefs.getBoolean(KEY_AUTO_SLEEP_TIMER_ENABLED, false)

    fun setAutoSleepTimerEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_SLEEP_TIMER_ENABLED, enabled).apply()
    }

    /** Minutes from midnight (0–1439) when the auto sleep timer window starts. Default 22:00. */
    fun getAutoSleepTimerStartMinutes(): Int =
        prefs.getInt(KEY_AUTO_SLEEP_TIMER_START, DEFAULT_AUTO_SLEEP_START_MINUTES)

    fun setAutoSleepTimerStartMinutes(minutes: Int) {
        prefs.edit().putInt(KEY_AUTO_SLEEP_TIMER_START, minutes.coerceIn(0, MINUTES_PER_DAY - 1)).apply()
    }

    /** Minutes from midnight (0–1439) when the auto sleep timer window ends. Default 07:00. */
    fun getAutoSleepTimerEndMinutes(): Int =
        prefs.getInt(KEY_AUTO_SLEEP_TIMER_END, DEFAULT_AUTO_SLEEP_END_MINUTES)

    fun setAutoSleepTimerEndMinutes(minutes: Int) {
        prefs.edit().putInt(KEY_AUTO_SLEEP_TIMER_END, minutes.coerceIn(0, MINUTES_PER_DAY - 1)).apply()
    }

    fun getAutoSleepTimerDurationMinutes(): Int =
        prefs.getInt(KEY_AUTO_SLEEP_TIMER_DURATION, DEFAULT_AUTO_SLEEP_DURATION_MINUTES)

    fun setAutoSleepTimerDurationMinutes(minutes: Int) {
        prefs.edit().putInt(KEY_AUTO_SLEEP_TIMER_DURATION, minutes.coerceAtLeast(1)).apply()
    }

    fun isAutoScheduleTimerActive(): Boolean =
        prefs.getBoolean(KEY_AUTO_SCHEDULE_ACTIVE, false)

    fun isWithinAutoScheduleWindow(nowMinutes: Int = currentMinutesOfDay()): Boolean {
        val start = getAutoSleepTimerStartMinutes()
        val end = getAutoSleepTimerEndMinutes()
        return if (start <= end) {
            nowMinutes in start until end
        } else {
            nowMinutes >= start || nowMinutes < end
        }
    }

    fun applyAutoSleepSchedule(nowMinutes: Int = currentMinutesOfDay()): Boolean {
        if (chapterTarget.value != null) return false
        if (!isAutoSleepTimerEnabled()) {
            if (isAutoScheduleTimerActive()) {
                clearTimer()
            }
            return false
        }
        val inWindow = isWithinAutoScheduleWindow(nowMinutes)
        if (inWindow) {
            if (!isAutoScheduleTimerActive() && activeDurationMinutes() == null) {
                // Arm duration only — countdown starts when playback starts.
                setAutoScheduleTimer(getAutoSleepTimerDurationMinutes())
                return true
            }
        } else if (isAutoScheduleTimerActive()) {
            clearTimer()
            return true
        }
        return false
    }

    /**
     * Enables the auto-schedule duration without starting the countdown clock.
     * Starting the clock while paused caused immediate fade-out when playback began
     * hours after the night window opened.
     */
    private fun setAutoScheduleTimer(minutes: Int) {
        prefs.edit()
            .putInt(KEY_DURATION_MINUTES, minutes.coerceAtLeast(1))
            .remove(KEY_TIMER_ENABLED)
            .remove(KEY_LAST_DURATION_MINUTES)
            .remove(KEY_IDLE_SINCE_MILLIS)
            .remove(KEY_EXPIRES_AT_MILLIS)
            .putBoolean(KEY_AUTO_SCHEDULE_ACTIVE, true)
            .apply()
    }

    fun setTimer(minutes: Int) {
        mutableChapterTarget.value = null
        val now = System.currentTimeMillis()
        val editor = prefs.edit()
            .putInt(KEY_DURATION_MINUTES, minutes)
            .remove(KEY_TIMER_ENABLED)
            .remove(KEY_LAST_DURATION_MINUTES)
        when (getMode()) {
            SleepTimerMode.STRICT -> {
                editor
                    .putLong(KEY_EXPIRES_AT_MILLIS, now + minutes * MILLIS_PER_MINUTE)
                    .remove(KEY_IDLE_SINCE_MILLIS)
            }
            SleepTimerMode.IDLE_AWARE -> {
                editor
                    .putLong(KEY_IDLE_SINCE_MILLIS, now)
                    .remove(KEY_EXPIRES_AT_MILLIS)
            }
        }
        editor
            .putBoolean(KEY_AUTO_SCHEDULE_ACTIVE, false)
            .apply()
    }

    fun clearTimer() {
        mutableChapterTarget.value = null
        prefs.edit()
            .remove(KEY_DURATION_MINUTES)
            .remove(KEY_IDLE_SINCE_MILLIS)
            .remove(KEY_EXPIRES_AT_MILLIS)
            .remove(KEY_TIMER_ENABLED)
            .remove(KEY_LAST_DURATION_MINUTES)
            .remove(KEY_AUTO_SCHEDULE_ACTIVE)
            .apply()
    }

    fun activeDurationMinutes(): Int? {
        if (prefs.contains(KEY_DURATION_MINUTES)) {
            return prefs.getInt(KEY_DURATION_MINUTES, 0).takeIf { it > 0 }
        }

        // Migrate timers saved by the idle-timer harden release.
        if (prefs.getBoolean(KEY_TIMER_ENABLED, false)) {
            return prefs.getInt(KEY_LAST_DURATION_MINUTES, DEFAULT_DURATION_MINUTES)
                .takeIf { it > 0 }
        }

        // Keep timers set by older app versions active after an upgrade.
        val legacyExpiresAt = prefs.getLong(KEY_EXPIRES_AT_MILLIS, 0L)
        return prefs.getInt(KEY_LAST_DURATION_MINUTES, DEFAULT_DURATION_MINUTES)
            .takeIf { it > 0 && legacyExpiresAt > System.currentTimeMillis() }
    }

    /**
     * Starts (or restarts) the countdown from now for the active duration.
     * Call when playback becomes active so stale night-window / paused deadlines
     * cannot expire immediately on play.
     */
    fun startCountdownFromNow() {
        val durationMinutes = activeDurationMinutes() ?: return
        val now = System.currentTimeMillis()
        when (getMode()) {
            SleepTimerMode.STRICT -> {
                prefs.edit()
                    .putLong(KEY_EXPIRES_AT_MILLIS, now + durationMinutes * MILLIS_PER_MINUTE)
                    .remove(KEY_IDLE_SINCE_MILLIS)
                    .apply()
            }
            SleepTimerMode.IDLE_AWARE -> {
                prefs.edit()
                    .putLong(KEY_IDLE_SINCE_MILLIS, now)
                    .remove(KEY_EXPIRES_AT_MILLIS)
                    .apply()
            }
        }
    }

    /**
     * Call when playback starts. Arms a countdown if needed, but does not reset a
     * still-valid idle clock (ExoPlayer buffering briefly clears isPlaying).
     * Strict mode only (re)arms if there is no future deadline left.
     */
    fun onPlaybackStarted() {
        if (activeDurationMinutes() == null) return
        when (getMode()) {
            SleepTimerMode.IDLE_AWARE -> {
                val durationMinutes = activeDurationMinutes() ?: return
                val idleSince = prefs.getLong(KEY_IDLE_SINCE_MILLIS, 0L)
                val expired = idleSince <= 0L ||
                    idleSince + durationMinutes * MILLIS_PER_MINUTE <= System.currentTimeMillis()
                if (expired) {
                    startCountdownFromNow()
                }
            }
            SleepTimerMode.STRICT -> {
                val expiresAt = prefs.getLong(KEY_EXPIRES_AT_MILLIS, 0L)
                if (expiresAt <= System.currentTimeMillis()) {
                    startCountdownFromNow()
                }
            }
        }
    }

    /**
     * After a sleep cycle stops playback, keep the duration armed but clear the clock
     * so the next play starts a fresh countdown instead of fading immediately.
     */
    fun prepareNextCycle() {
        if (activeDurationMinutes() == null) return
        prefs.edit()
            .remove(KEY_EXPIRES_AT_MILLIS)
            .remove(KEY_IDLE_SINCE_MILLIS)
            .apply()
    }

    /** IDLE_AWARE: reset the idle countdown after real user activity. */
    fun restartIdleCountdown() {
        if (getMode() != SleepTimerMode.IDLE_AWARE) return
        if (activeDurationMinutes() == null) return
        prefs.edit()
            .putLong(KEY_IDLE_SINCE_MILLIS, System.currentTimeMillis())
            .remove(KEY_EXPIRES_AT_MILLIS)
            .apply()
    }

    fun remainingMillis(): Long? {
        val durationMinutes = activeDurationMinutes() ?: return null
        val durationMillis = durationMinutes * MILLIS_PER_MINUTE
        return when (getMode()) {
            SleepTimerMode.STRICT -> remainingStrictMillis(durationMillis)
            SleepTimerMode.IDLE_AWARE -> remainingIdleMillis(durationMillis)
        }
    }

    /** Time left for display only. Unlike [remainingMillis] this never starts an armed, waiting timer. */
    fun displayRemainingMillis(nowMillis: Long = System.currentTimeMillis()): Long? {
        val durationMillis = (activeDurationMinutes() ?: return null) * MILLIS_PER_MINUTE
        val deadline = when (getMode()) {
            SleepTimerMode.STRICT -> prefs.getLong(KEY_EXPIRES_AT_MILLIS, 0L)
            SleepTimerMode.IDLE_AWARE ->
                prefs.getLong(KEY_IDLE_SINCE_MILLIS, 0L).let { if (it > 0L) it + durationMillis else 0L }
        }
        return if (deadline > nowMillis) deadline - nowMillis else durationMillis
    }

    /** Adds time to the running countdown without restarting it. */
    fun extendTimer(minutes: Int) {
        val durationMinutes = activeDurationMinutes() ?: return
        val expiresAt = prefs.getLong(KEY_EXPIRES_AT_MILLIS, 0L)
        if (getMode() == SleepTimerMode.STRICT && expiresAt > System.currentTimeMillis()) {
            prefs.edit().putLong(KEY_EXPIRES_AT_MILLIS, expiresAt + minutes * MILLIS_PER_MINUTE).apply()
        } else {
            prefs.edit().putInt(KEY_DURATION_MINUTES, durationMinutes + minutes).apply()
        }
    }

    private fun remainingStrictMillis(durationMillis: Long): Long {
        migrateLegacyTimerIfNeeded(durationMillis)
        var expiresAt = prefs.getLong(KEY_EXPIRES_AT_MILLIS, 0L)
        if (expiresAt <= 0L) {
            expiresAt = System.currentTimeMillis() + durationMillis
            prefs.edit().putLong(KEY_EXPIRES_AT_MILLIS, expiresAt).apply()
        }
        return (expiresAt - System.currentTimeMillis()).coerceAtLeast(0L)
    }

    private fun remainingIdleMillis(durationMillis: Long): Long {
        var idleSince = prefs.getLong(KEY_IDLE_SINCE_MILLIS, 0L)
        if (idleSince <= 0L) {
            idleSince = System.currentTimeMillis()
            prefs.edit().putLong(KEY_IDLE_SINCE_MILLIS, idleSince).apply()
        }
        return (idleSince + durationMillis - System.currentTimeMillis()).coerceAtLeast(0L)
    }

    private fun migrateLegacyTimerIfNeeded(durationMillis: Long) {
        if (prefs.contains(KEY_EXPIRES_AT_MILLIS)) return
        val idleSince = prefs.getLong(KEY_IDLE_SINCE_MILLIS, 0L)
        if (idleSince <= 0L) return
        prefs.edit()
            .putLong(KEY_EXPIRES_AT_MILLIS, idleSince + durationMillis)
            .remove(KEY_IDLE_SINCE_MILLIS)
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "soundnav_sleep_timer"
        const val KEY_MODE = "sleep_timer_mode"
        const val KEY_DURATION_MINUTES = "duration_minutes"
        const val KEY_LAST_DURATION_MINUTES = "last_duration_minutes"
        const val KEY_TIMER_ENABLED = "timer_enabled"
        const val KEY_IDLE_SINCE_MILLIS = "idle_since_millis"
        const val KEY_EXPIRES_AT_MILLIS = "expires_at_millis"
        const val DEFAULT_DURATION_MINUTES = 30
        const val DEFAULT_AUDIOBOOK_SLEEP_REWIND_MINUTES = 5
        const val KEY_AUDIOBOOK_SLEEP_REWIND_MINUTES = "audiobook_sleep_rewind_minutes"
        const val KEY_AUDIOBOOK_SLEEP_REWIND_ENABLED = "audiobook_sleep_rewind_enabled"
        const val KEY_SLEEP_FADE_OUT_ENABLED = "sleep_fade_out_enabled"
        const val KEY_AUTO_SLEEP_TIMER_ENABLED = "auto_sleep_timer_enabled"
        const val KEY_AUTO_SLEEP_TIMER_START = "auto_sleep_timer_start_minutes"
        const val KEY_AUTO_SLEEP_TIMER_END = "auto_sleep_timer_end_minutes"
        const val KEY_AUTO_SLEEP_TIMER_DURATION = "auto_sleep_timer_duration_minutes"
        const val KEY_AUTO_SCHEDULE_ACTIVE = "auto_sleep_schedule_active"
        const val DEFAULT_AUTO_SLEEP_START_MINUTES = 22 * 60
        const val DEFAULT_AUTO_SLEEP_END_MINUTES = 7 * 60
        const val DEFAULT_AUTO_SLEEP_DURATION_MINUTES = 30
        const val MINUTES_PER_DAY = 24 * 60
        const val MILLIS_PER_MINUTE = 60_000L

        private fun currentMinutesOfDay(): Int {
            val calendar = java.util.Calendar.getInstance()
            return calendar.get(java.util.Calendar.HOUR_OF_DAY) * 60 +
                calendar.get(java.util.Calendar.MINUTE)
        }
    }
}

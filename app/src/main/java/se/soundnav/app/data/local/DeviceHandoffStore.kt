package se.soundnav.app.data.local

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.provider.Settings
import java.util.UUID

/**
 * Identity of this install for "continue on another device", plus offers the user dismissed.
 *
 * Kept in its own preferences file on purpose: it is not part of the JSON backup, so restoring a
 * backup on another phone never makes two devices look like the same one.
 */
class DeviceHandoffStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Random per-install id; never derived from hardware identifiers. */
    val installId: String by lazy {
        prefs.getString(KEY_INSTALL_ID, null)?.takeIf { it.isNotBlank() }
            ?: UUID.randomUUID().toString().replace("-", "").take(12).also {
                prefs.edit().putString(KEY_INSTALL_ID, it).apply()
            }
    }

    /** User-visible device name (Android "Device name", else manufacturer + model). */
    fun deviceName(): String {
        val configured = runCatching {
            Settings.Global.getString(appContext.contentResolver, Settings.Global.DEVICE_NAME)
        }.getOrNull()?.trim()
        if (!configured.isNullOrBlank()) return configured
        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        return when {
            model.isBlank() -> manufacturer.ifBlank { "Android" }
            manufacturer.isBlank() || model.startsWith(manufacturer, ignoreCase = true) -> model
            else -> "${manufacturer.replaceFirstChar { it.uppercase() }} $model"
        }
    }

    /**
     * Subsonic client name used when saving the play queue. Navidrome stores it as `changedBy`,
     * which lets other devices show where the queue came from and lets this device ignore its own.
     */
    fun musicClientName(): String = "Soundnav (${deviceName()}) #${installId.take(4)}"

    /** Audiobookshelf device id for playback sessions on this install. */
    fun audiobookDeviceId(): String = "soundnav-$installId"

    var dismissedMusicOffer: String?
        get() = prefs.getString(KEY_DISMISSED_MUSIC, null)
        set(value) { prefs.edit().putString(KEY_DISMISSED_MUSIC, value).apply() }

    var dismissedAudiobookOffer: String?
        get() = prefs.getString(KEY_DISMISSED_AUDIOBOOK, null)
        set(value) { prefs.edit().putString(KEY_DISMISSED_AUDIOBOOK, value).apply() }

    companion object {
        const val PREFS_NAME = "soundnav_device_handoff"
        private const val KEY_INSTALL_ID = "install_id"
        private const val KEY_DISMISSED_MUSIC = "dismissed_music_offer"
        private const val KEY_DISMISSED_AUDIOBOOK = "dismissed_audiobook_offer"

        private val SOUNDNAV_CLIENT = Regex("""^Soundnav \((.+)\)(?: #\w+)?$""")

        /** Friendly name for a Subsonic `changedBy` value (other apps are shown as-is). */
        fun displayNameForClient(changedBy: String?): String? {
            val value = changedBy?.trim()?.takeIf { it.isNotBlank() } ?: return null
            return SOUNDNAV_CLIENT.matchEntire(value)?.groupValues?.get(1) ?: value
        }
    }
}

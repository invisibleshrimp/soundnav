package se.soundnav.app.data.local

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

private const val TAG = "EncryptedPrefs"

internal fun createEncryptedSharedPreferences(
    context: Context,
    fileName: String,
): SharedPreferences? {
    return try {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            fileName,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    } catch (t: Throwable) {
        Log.e(TAG, "Failed to create encrypted preferences: $fileName", t)
        null
    }
}

internal fun migratePlaintextSecrets(
    legacyPrefs: SharedPreferences,
    encryptedPrefs: SharedPreferences,
    secretKeys: Set<String>,
    migrationFlagKey: String,
    copyKeys: Set<String> = emptySet(),
) {
    if (legacyPrefs.getBoolean(migrationFlagKey, false)) return

    val hasLegacySecrets = secretKeys.any { key ->
        !legacyPrefs.getString(key, null).isNullOrEmpty()
    }
    val hasLegacyData = copyKeys.any { key -> legacyPrefs.contains(key) } || hasLegacySecrets
    if (!hasLegacyData) {
        legacyPrefs.edit().putBoolean(migrationFlagKey, true).apply()
        return
    }

    try {
        val editor = encryptedPrefs.edit()
        (secretKeys + copyKeys).forEach { key ->
            when {
                legacyPrefs.contains(key) -> {
                    val value = legacyPrefs.getString(key, null)
                    if (value != null) {
                        editor.putString(key, value)
                    } else if (legacyPrefs.getBoolean(key, false)) {
                        editor.putBoolean(key, true)
                    }
                }
            }
        }
        editor.apply()

        val legacyEditor = legacyPrefs.edit()
        secretKeys.forEach { key -> legacyEditor.remove(key) }
        legacyEditor.putBoolean(migrationFlagKey, true).apply()
    } catch (t: Throwable) {
        Log.w(TAG, "Secret migration failed; credentials may need to be re-entered", t)
    }
}

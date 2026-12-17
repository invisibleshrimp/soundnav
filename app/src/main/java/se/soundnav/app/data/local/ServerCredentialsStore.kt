package se.soundnav.app.data.local

import android.content.Context
import android.content.SharedPreferences
import se.soundnav.app.data.network.normalizeOptionalServerUrl
import se.soundnav.app.data.network.normalizeServerUrl

data class ServerCredentials(
    val serverUrl: String,
    val username: String,
    val password: String,
    val serverName: String? = null,
    val internalUrl: String? = null,
    val externalUrl: String? = null,
) {
    fun displayLabel(): String = serverName?.takeIf { it.isNotBlank() } ?: serverUrl
}

class ServerCredentialsStore(context: Context) {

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
                secretKeys = setOf(KEY_PASSWORD),
                migrationFlagKey = KEY_MIGRATION_DONE,
                copyKeys = setOf(
                    KEY_SERVER_URL,
                    KEY_SERVER_NAME,
                    KEY_USERNAME,
                    KEY_INTERNAL_URL,
                    KEY_EXTERNAL_URL,
                ),
            )
            if (legacyPrefs.getBoolean(KEY_ONBOARDING_DONE, false)) {
                encryptedPrefs.edit().putBoolean(KEY_ONBOARDING_DONE, true).apply()
            }
        }
    }

    fun hasCredentials(): Boolean {
        return getCredentials() != null
    }

    /** True after connect or skip — user should see the main app. */
    fun hasCompletedOnboarding(): Boolean {
        return prefs.getBoolean(KEY_ONBOARDING_DONE, false) ||
            legacyPrefs.getBoolean(KEY_ONBOARDING_DONE, false) ||
            hasCredentials()
    }

    fun markOnboardingCompleted() {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, true).apply()
        legacyPrefs.edit()
            .putBoolean(KEY_ONBOARDING_DONE, true)
            .remove(KEY_SERVER_URL)
            .remove(KEY_SERVER_NAME)
            .remove(KEY_USERNAME)
            .remove(KEY_PASSWORD)
            .apply()
    }

    fun getCredentials(): ServerCredentials? {
        val serverUrl = readString(KEY_SERVER_URL)?.trim().orEmpty()
        val username = readString(KEY_USERNAME)?.trim().orEmpty()
        val password = readString(KEY_PASSWORD).orEmpty()
        if (serverUrl.isBlank() || username.isBlank() || password.isBlank()) {
            return null
        }
        return ServerCredentials(
            serverUrl = normalizeServerUrl(serverUrl),
            username = username,
            password = password,
            serverName = readString(KEY_SERVER_NAME)?.trim()?.takeIf { it.isNotBlank() },
            internalUrl = normalizeOptionalServerUrl(readString(KEY_INTERNAL_URL)),
            externalUrl = normalizeOptionalServerUrl(readString(KEY_EXTERNAL_URL)),
        )
    }

    fun saveCredentials(
        serverUrl: String,
        username: String,
        password: String,
        serverName: String? = null,
        internalUrl: String? = null,
        externalUrl: String? = null,
    ) {
        prefs.edit()
            .putString(KEY_SERVER_URL, normalizeServerUrl(serverUrl))
            .putString(KEY_USERNAME, username.trim())
            .putString(KEY_PASSWORD, password)
            .putBoolean(KEY_ONBOARDING_DONE, true)
            .apply()
        putOptionalString(KEY_SERVER_NAME, serverName?.trim())
        putOptionalUrl(KEY_INTERNAL_URL, internalUrl)
        putOptionalUrl(KEY_EXTERNAL_URL, externalUrl)
        legacyPrefs.edit()
            .remove(KEY_SERVER_URL)
            .remove(KEY_SERVER_NAME)
            .remove(KEY_USERNAME)
            .remove(KEY_PASSWORD)
            .putBoolean(KEY_ONBOARDING_DONE, true)
            .putBoolean(KEY_MIGRATION_DONE, true)
            .apply()
    }

    fun clearCredentials() {
        prefs.edit()
            .remove(KEY_SERVER_URL)
            .remove(KEY_SERVER_NAME)
            .remove(KEY_USERNAME)
            .remove(KEY_PASSWORD)
            .remove(KEY_INTERNAL_URL)
            .remove(KEY_EXTERNAL_URL)
            .apply()
        legacyPrefs.edit()
            .remove(KEY_SERVER_URL)
            .remove(KEY_SERVER_NAME)
            .remove(KEY_USERNAME)
            .remove(KEY_PASSWORD)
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
        const val LEGACY_PREFS_NAME = "soundnav_server_credentials_v2"
        const val ENCRYPTED_PREFS_NAME = "soundnav_server_credentials_encrypted_v1"
        const val KEY_SERVER_URL = "server_url"
        const val KEY_SERVER_NAME = "server_name"
        const val KEY_INTERNAL_URL = "server_url_internal"
        const val KEY_EXTERNAL_URL = "server_url_external"
        const val KEY_USERNAME = "username"
        const val KEY_PASSWORD = "password"
        const val KEY_ONBOARDING_DONE = "onboarding_done"
        const val KEY_MIGRATION_DONE = "encrypted_migration_done"
    }
}

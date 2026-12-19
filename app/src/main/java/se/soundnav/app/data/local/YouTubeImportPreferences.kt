package se.soundnav.app.data.local

import android.content.Context

internal class YouTubeImportPreferences(context: Context) {
    private val prefs = createEncryptedSharedPreferences(context, "soundnav_youtube_import")
    private var sessionKey: String? = null

    fun apiKey(): String? = sessionKey ?: runCatching { prefs?.getString("api_key", null) }.getOrNull()

    fun saveApiKey(value: String) {
        sessionKey = value.trim().takeIf(String::isNotBlank)
        runCatching { prefs?.edit()?.putString("api_key", sessionKey)?.apply() }
    }
}

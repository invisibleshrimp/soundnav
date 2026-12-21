package se.soundnav.app.data.home

import android.content.Context
import android.content.SharedPreferences
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import se.soundnav.app.data.local.HomeSectionId
import se.soundnav.app.data.local.createEncryptedSharedPreferences

@Serializable
private data class CachedHomeFeed(
    val scope: String,
    val savedAt: Long,
    val feed: HomeFeed,
    val includesMusicTags: Boolean = false,
)

/** ABS cover URLs can contain tokens: never fall back to plaintext when encryption fails. */
class HomeFeedCacheStore internal constructor(
    private val prefs: SharedPreferences?,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    constructor(context: Context) : this(createEncryptedSharedPreferences(
        context.applicationContext, "soundnav_home_cache_encrypted_v1"))

    private val json = Json { ignoreUnknownKeys = true }
    private val lock = Any()

    fun load(scope: String): HomeFeed? = synchronized(lock) {
        runCatching {
            prefs?.getString("feed", null)?.let { json.decodeFromString<CachedHomeFeed>(it) }
        }.getOrNull()
            ?.takeIf { it.scope == scope && clock() - it.savedAt in 0..MAX_AGE_MS }
            ?.let {
                if (it.includesMusicTags) it.feed
                else it.feed.retainSections(HomeSectionId.entries.filter { id -> id.isAudiobookSection }.toSet())
            }
    }

    fun save(scope: String, feed: HomeFeed) = synchronized(lock) {
        runCatching { prefs?.edit()?.putString("feed", json.encodeToString(CachedHomeFeed(scope, clock(), feed.cachePreview(), includesMusicTags = true)))?.commit() }
        Unit
    }

    fun clear() = synchronized(lock) { prefs?.edit()?.remove("feed")?.commit(); Unit }

    private companion object { const val MAX_AGE_MS = 7 * 24 * 60 * 60 * 1_000L }
}

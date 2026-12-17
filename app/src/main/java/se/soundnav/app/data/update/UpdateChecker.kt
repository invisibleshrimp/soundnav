package se.soundnav.app.data.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request

/** A published release that is newer than the installed version. */
data class AvailableUpdate(
    val version: String,
    val releaseNotes: String,
    /** Direct APK download when the release has one, otherwise the release page. */
    val downloadUrl: String,
)

/**
 * Checks GitHub Releases for a newer Soundnav version. Only the public, unauthenticated
 * "latest release" endpoint is used; no device or account data is sent beyond a User-Agent.
 */
class UpdateChecker(
    private val currentVersion: String,
    private val userAgent: String,
    private val latestReleaseUrl: String = LATEST_RELEASE_URL,
    private val httpClient: OkHttpClient = OkHttpClient.Builder().build(),
) {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    /** Returns the newer release, null when up to date, and throws on network or parse errors. */
    suspend fun check(): AvailableUpdate? = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(latestReleaseUrl)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", userAgent)
            .get()
            .build()
        val release = httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code}")
            json.decodeFromString(GitHubRelease.serializer(), response.body?.string().orEmpty())
        }
        if (release.draft || release.prerelease) return@withContext null
        val version = release.tagName.removePrefix("v").trim()
        if (!isNewer(version, currentVersion)) return@withContext null
        val apk = release.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
        AvailableUpdate(
            version = version,
            releaseNotes = release.body.orEmpty().trim(),
            downloadUrl = apk?.downloadUrl ?: release.htmlUrl,
        )
    }

    @Serializable
    private data class GitHubRelease(
        @SerialName("tag_name") val tagName: String,
        @SerialName("html_url") val htmlUrl: String,
        val body: String? = null,
        val draft: Boolean = false,
        val prerelease: Boolean = false,
        val assets: List<GitHubAsset> = emptyList(),
    )

    @Serializable
    private data class GitHubAsset(
        val name: String,
        @SerialName("browser_download_url") val downloadUrl: String,
    )

    companion object {
        const val LATEST_RELEASE_URL =
            "https://api.github.com/repos/invisibleshrimp/soundnav/releases/latest"

        /**
         * Compares dotted numeric versions ("1.10.0" > "1.9.2"). Suffixes such as "-debug"
         * are ignored; anything unparsable is never treated as newer.
         */
        fun isNewer(candidate: String, current: String): Boolean {
            val a = parse(candidate) ?: return false
            val b = parse(current) ?: return true
            for (i in 0 until maxOf(a.size, b.size)) {
                val x = a.getOrElse(i) { 0 }
                val y = b.getOrElse(i) { 0 }
                if (x != y) return x > y
            }
            return false
        }

        private fun parse(version: String): List<Int>? {
            val core = version.trim().removePrefix("v").substringBefore('-').substringBefore('+')
            if (core.isEmpty()) return null
            return core.split('.').map { it.toIntOrNull() ?: return null }
        }
    }
}

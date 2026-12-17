package se.soundnav.app.data.network

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

enum class CastServerUrlPreference(val storageValue: String) {
    INTERNAL("internal"),
    EXTERNAL("external"),
    ;

    companion object {
        fun fromStorage(value: String?): CastServerUrlPreference {
            return entries.firstOrNull { it.storageValue == value } ?: INTERNAL
        }
    }
}

fun normalizeServerUrl(url: String): String {
    var normalized = url.trim().trimEnd('/')
    if (!normalized.startsWith("http://") && !normalized.startsWith("https://")) {
        normalized = "http://$normalized"
    }
    return normalized
}

fun normalizeOptionalServerUrl(url: String?): String? {
    val trimmed = url?.trim().orEmpty()
    if (trimmed.isBlank()) return null
    return normalizeServerUrl(trimmed)
}

fun resolveCastBaseUrl(
    primaryUrl: String,
    internalUrl: String?,
    externalUrl: String?,
    preference: CastServerUrlPreference,
): String {
    val preferred = when (preference) {
        CastServerUrlPreference.INTERNAL -> internalUrl
        CastServerUrlPreference.EXTERNAL -> externalUrl
    }
    return preferred?.takeIf { it.isNotBlank() } ?: primaryUrl
}

fun resolvePrimaryServerUrl(
    internalUrl: String?,
    externalUrl: String?,
    fallbackUrl: String? = null,
): String? {
    return normalizeOptionalServerUrl(internalUrl)
        ?: normalizeOptionalServerUrl(externalUrl)
        ?: normalizeOptionalServerUrl(fallbackUrl)
}

fun rewriteUrlBaseIfSameHost(
    originalUrl: String,
    primaryUrl: String,
    newBaseUrl: String,
): String {
    val original = originalUrl.toHttpUrlOrNull()
    val primary = primaryUrl.toHttpUrlOrNull()
    if (original == null || primary == null || original.host != primary.host) {
        return originalUrl
    }
    return rewriteUrlBase(originalUrl, newBaseUrl)
}

fun rewriteUrlBase(originalUrl: String, newBaseUrl: String): String {
    val original = originalUrl.toHttpUrlOrNull() ?: return originalUrl
    val newBase = normalizeServerUrl(newBaseUrl).toHttpUrlOrNull() ?: return originalUrl
    return original.newBuilder()
        .scheme(newBase.scheme)
        .host(newBase.host)
        .port(newBase.port)
        .build()
        .toString()
}

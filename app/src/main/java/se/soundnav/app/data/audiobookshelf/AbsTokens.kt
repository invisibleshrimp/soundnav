package se.soundnav.app.data.audiobookshelf

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.util.Base64

/**
 * Audiobookshelf authentication across server versions.
 *
 * - ABS 2.26+ and 3.x: `POST /login` with `x-return-tokens: true` returns a short-lived JWT
 *   `accessToken` (one hour by default) and a `refreshToken`; `POST /auth/refresh` with
 *   `x-refresh-token` renews both. ABS 3.0 rejects the old never-expiring user token.
 * - Older servers: `POST /login` returns only `user.token`, which never expires and has no `exp`.
 */
internal object AbsTokens {
    /** Renew this long before the access token expires, so a request never starts with a dying token. */
    const val RENEW_MARGIN_SECONDS = 120L

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    /** The `exp` claim (epoch seconds) of a JWT, or null for tokens without one (old ABS servers). */
    fun expiresAt(token: String): Long? {
        val parts = token.split('.')
        if (parts.size != 3) return null
        return runCatching {
            val payload = String(Base64.getUrlDecoder().decode(parts[1].padEnd((parts[1].length + 3) / 4 * 4, '=')))
            json.parseToJsonElement(payload).jsonObject["exp"]?.jsonPrimitive?.longOrNull
        }.getOrNull()
    }

    /** True when the token has an expiry that is past or within [RENEW_MARGIN_SECONDS]. */
    fun expiresSoon(token: String, nowSeconds: Long = System.currentTimeMillis() / 1000): Boolean {
        val exp = expiresAt(token) ?: return false
        return exp - nowSeconds <= RENEW_MARGIN_SECONDS
    }

    /** Access token and (when the server issues one) refresh token from a login or refresh response. */
    fun fromLoginResponse(root: JsonObject): Pair<String, String?>? {
        val user = root["user"]?.jsonObject ?: return null
        val access = user["accessToken"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: user["token"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: return null
        val refresh = user["refreshToken"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
        return access to refresh
    }
}

package se.soundnav.app.data.audiobookshelf

import java.util.Base64
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito
import se.soundnav.app.data.local.AudiobookshelfCredentials
import se.soundnav.app.data.local.AudiobookshelfCredentialsStore

/** Audiobookshelf 3.0 short-lived tokens, and older servers' never-expiring tokens. */
class AbsTokenRenewalTest {
    private fun jwt(exp: Long?): String {
        val enc = Base64.getUrlEncoder().withoutPadding()
        val payload = if (exp == null) """{"userId":"u1","username":"me"}""" else """{"userId":"u1","type":"access","exp":$exp}"""
        return enc.encodeToString("""{"alg":"HS256"}""".toByteArray()) + "." +
            enc.encodeToString(payload.toByteArray()) + ".sig"
    }

    private fun json(text: String) = Json.parseToJsonElement(text).jsonObject

    @Test
    fun readsTokensFromNewAndOldLoginResponses() {
        // ABS 2.26+/3.x
        assertEquals("access" to "refresh",
            AbsTokens.fromLoginResponse(json("""{"user":{"accessToken":"access","refreshToken":"refresh","token":"legacy"}}""")))
        // ABS 3.0 without x-return-tokens: access token only
        assertEquals("access" to null, AbsTokens.fromLoginResponse(json("""{"user":{"accessToken":"access","refreshToken":null}}""")))
        // Older servers
        assertEquals("legacy" to null, AbsTokens.fromLoginResponse(json("""{"user":{"token":"legacy"}}""")))
        assertNull(AbsTokens.fromLoginResponse(json("""{"user":{}}""")))
    }

    @Test
    fun onlyExpiringJwtsNeedRenewal() {
        val now = 1_000_000L
        assertTrue(AbsTokens.expiresSoon(jwt(now + 60), now))
        assertTrue(AbsTokens.expiresSoon(jwt(now - 10), now))
        assertFalse(AbsTokens.expiresSoon(jwt(now + 3600), now))
        // Old ABS tokens have no expiry; opaque test tokens are not JWTs.
        assertFalse(AbsTokens.expiresSoon(jwt(null), now))
        assertFalse(AbsTokens.expiresSoon("test-token", now))
        assertEquals(now + 3600, AbsTokens.expiresAt(jwt(now + 3600)))
    }

    @Test
    fun legacyTokenRejectedByAbs3SignsInAgainAndRetries() = runBlocking {
        val fresh = jwt(System.currentTimeMillis() / 1000 + 3600)
        MockWebServer().use { server ->
            server.dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse = when {
                    request.path == "/login" -> {
                        assertEquals("true", request.getHeader("x-return-tokens"))
                        jsonResponse("""{"user":{"accessToken":"$fresh","refreshToken":"refresh-1"}}""")
                    }
                    request.path == "/api/libraries" && request.getHeader("Authorization") == "Bearer $fresh" ->
                        jsonResponse("""{"libraries":[{"id":"lib","name":"Books","mediaType":"book"}]}""")
                    else -> MockResponse().setResponseCode(401)
                }
            }
            val store = store(server, token = "legacy-token")
            val libraries = AudiobookshelfRepository(store).getLibraries()
            assertEquals(listOf("lib"), libraries.map { it.id })
            assertEquals(listOf("/api/libraries", "/login", "/api/libraries"), (1..3).map { server.takeRequest().path })
            Mockito.verify(store).updateTokens(fresh, "refresh-1")
        }
    }

    @Test
    fun expiringTokenIsRefreshedBeforeTheRequest() = runBlocking {
        val expiring = jwt(System.currentTimeMillis() / 1000 + 30)
        val fresh = jwt(System.currentTimeMillis() / 1000 + 3600)
        MockWebServer().use { server ->
            server.dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse = when (request.path) {
                    "/auth/refresh" -> {
                        assertEquals("refresh-0", request.getHeader("x-refresh-token"))
                        jsonResponse("""{"user":{"accessToken":"$fresh","refreshToken":"refresh-1"}}""")
                    }
                    "/api/libraries" -> if (request.getHeader("Authorization") == "Bearer $fresh")
                        jsonResponse("""{"libraries":[]}""") else MockResponse().setResponseCode(401)
                    else -> MockResponse().setResponseCode(404)
                }
            }
            val store = store(server, token = expiring, refreshToken = "refresh-0")
            AudiobookshelfRepository(store).getLibraries()
            assertEquals(listOf("/auth/refresh", "/api/libraries"), (1..2).map { server.takeRequest().path })
            Mockito.verify(store).updateTokens(fresh, "refresh-1")
        }
    }

    @Test
    fun oldServerTokenWithoutExpiryIsUsedAsItIs() = runBlocking {
        val legacy = jwt(null)
        MockWebServer().use { server ->
            server.dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse =
                    if (request.getHeader("Authorization") == "Bearer $legacy") jsonResponse("""{"libraries":[]}""")
                    else MockResponse().setResponseCode(404)
            }
            AudiobookshelfRepository(store(server, token = legacy)).getLibraries()
            assertEquals(1, server.requestCount)
        }
    }

    private fun store(server: MockWebServer, token: String, refreshToken: String? = null): AudiobookshelfCredentialsStore {
        val store = Mockito.mock(AudiobookshelfCredentialsStore::class.java)
        Mockito.`when`(store.getCredentials()).thenReturn(
            AudiobookshelfCredentials(
                serverUrl = server.url("/").toString().trimEnd('/'),
                username = "test-user",
                password = "test-password",
                token = token,
                libraryId = "library-1",
                refreshToken = refreshToken,
            ),
        )
        return store
    }

    private fun jsonResponse(body: String) = MockResponse()
        .setHeader("Content-Type", "application/json")
        .setBody(body)
}

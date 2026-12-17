package se.soundnav.app.data.update

import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import se.soundnav.app.data.local.UpdatePreferenceStore
import se.soundnav.app.testing.MemoryPreferences
import se.soundnav.app.ui.update.plainReleaseNotes

class UpdateCheckerTest {

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer().apply { start() }
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun checker(current: String) = UpdateChecker(
        currentVersion = current,
        userAgent = "Soundnav/test",
        latestReleaseUrl = server.url("/releases/latest").toString(),
    )

    private fun release(tag: String, extra: String = "") = MockResponse().setBody(
        """
        {"tag_name":"$tag","html_url":"https://example.test/releases/$tag","body":"## What's Changed\n* Backup by @someone in https://example.test/pull/1",
         "assets":[{"name":"soundnav-x.apk.sha256","browser_download_url":"https://example.test/sha"},
                   {"name":"soundnav-x.apk","browser_download_url":"https://example.test/apk"}]$extra}
        """.trimIndent(),
    )

    @Test
    fun versionComparison() {
        assertTrue(UpdateChecker.isNewer("1.2.0", "1.1.0"))
        assertTrue(UpdateChecker.isNewer("1.10.0", "1.9.9"))
        assertTrue(UpdateChecker.isNewer("2.0", "1.99.99"))
        assertTrue(UpdateChecker.isNewer("v1.2.1", "1.2.0-debug"))
        assertFalse(UpdateChecker.isNewer("1.2.0", "1.2.0"))
        assertFalse(UpdateChecker.isNewer("1.2", "1.2.0"))
        assertFalse(UpdateChecker.isNewer("1.1.9", "1.2.0"))
        assertFalse(UpdateChecker.isNewer("nightly", "1.2.0"))
    }

    @Test
    fun newerReleasePrefersApkAsset() = runTest {
        server.enqueue(release("v1.3.0"))

        val update = checker("1.2.0").check()

        assertEquals("1.3.0", update?.version)
        assertEquals("https://example.test/apk", update?.downloadUrl)
        val request = server.takeRequest()
        assertEquals("Soundnav/test", request.getHeader("User-Agent"))
        assertEquals("/releases/latest", request.path)
    }

    @Test
    fun sameOrOlderReleaseMeansUpToDate() = runTest {
        server.enqueue(release("v1.2.0"))
        assertNull(checker("1.2.0").check())
    }

    @Test
    fun prereleaseIsIgnored() = runTest {
        server.enqueue(release("v9.0.0", extra = ""","prerelease":true"""))
        assertNull(checker("1.2.0").check())
    }

    @Test
    fun httpErrorFails() = runTest {
        server.enqueue(MockResponse().setResponseCode(403))
        assertTrue(runCatching { checker("1.2.0").check() }.isFailure)
    }

    @Test
    fun releaseNotesBecomePlainText() {
        val notes = plainReleaseNotes(
            "## What's Changed\n* **Backup** by @a in [#1](https://x/1)\n\n**Full Changelog**: https://x/compare",
        )
        assertEquals("What's Changed\n• Backup by @a in #1", notes)
    }

    @Test
    fun autoCheckRunsAtMostDailyAndCanBeDisabled() {
        val store = UpdatePreferenceStore(MemoryPreferences())
        val day = 24L * 60 * 60 * 1000
        assertTrue(store.isAutoCheckDue(nowMillis = 1_000L))
        store.markChecked(1_000L)
        assertFalse(store.isAutoCheckDue(nowMillis = 1_000L + day - 1))
        assertTrue(store.isAutoCheckDue(nowMillis = 1_000L + day))
        store.setAutoCheckEnabled(false)
        assertFalse(store.isAutoCheckDue(nowMillis = 1_000L + 2 * day))
    }
}

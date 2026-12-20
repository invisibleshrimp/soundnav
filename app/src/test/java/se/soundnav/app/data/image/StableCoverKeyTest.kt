package se.soundnav.app.data.image

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StableCoverKeyTest {
    private fun coverUrl(salt: String, token: String) =
        "https://music.example.com/rest/getCoverArt.view?id=al-1&u=me&t=$token&s=$salt&v=1.16.0&c=soundnav-android"

    @Test
    fun sameCoverWithDifferentSaltsGetsSameKey() {
        assertEquals(
            SoundnavImageLoader.stableCoverKey(coverUrl("aaa", "111")),
            SoundnavImageLoader.stableCoverKey(coverUrl("bbb", "222")),
        )
    }

    @Test
    fun keyDropsAuthParametersButKeepsIdentity() {
        val key = SoundnavImageLoader.stableCoverKey(coverUrl("aaa", "111"))!!
        assertEquals(
            "https://music.example.com/rest/getCoverArt.view?id=al-1&u=me&v=1.16.0&c=soundnav-android",
            key,
        )
    }

    @Test
    fun cacheBusterStillChangesKey() {
        val plain = SoundnavImageLoader.stableCoverKey(coverUrl("aaa", "111"))
        val busted = SoundnavImageLoader.stableCoverKey(coverUrl("aaa", "111") + "&cb=42")
        assertNotEquals(plain, busted)
    }

    @Test
    fun nonCoverUrlsAreLeftAlone() {
        assertNull(SoundnavImageLoader.stableCoverKey("https://example.com/image.jpg?t=1"))
    }
}

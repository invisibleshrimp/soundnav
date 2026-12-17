package se.soundnav.app.playback

import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SleepTimerFadeTest {
    @Test
    fun audiobookStillAudibleAfterOldFifteenSecondDeadline() = runTest {
        var volume = 1f
        val fade = launch { fadeSleepTimerVolume(isAudiobook = true) { volume = it } }
        advanceTimeBy(15_000)
        runCurrent()
        assertEquals(0.75f, volume, 0.001f)
        advanceTimeBy(15_000)
        runCurrent()
        assertEquals(0.5f, volume, 0.001f)
        fade.join()
        assertEquals(60_000L, currentTime)
        assertEquals(0f, volume, 0f)
    }

    @Test
    fun userCancellationPreventsFadeCompletionAndFurtherVolumeChanges() = runTest {
        var updates = 0
        var completed = false
        val fade = launch {
            fadeSleepTimerVolume(isAudiobook = true) { updates++ }
            completed = true // Service pauses/rewinds only after this call returns normally.
        }
        advanceTimeBy(20_000)
        runCurrent()
        fade.cancelAndJoin()
        val updatesOnCancel = updates
        advanceTimeBy(60_000)
        runCurrent()
        assertFalse(completed)
        assertEquals(updatesOnCancel, updates)
    }

    @Test
    fun musicRetainsFifteenSecondFade() = runTest {
        var volume = 1f
        fadeSleepTimerVolume(isAudiobook = false) { volume = it }
        assertEquals(15_000L, currentTime)
        assertEquals(0f, volume, 0f)
    }
}

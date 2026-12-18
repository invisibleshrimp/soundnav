package se.soundnav.app.playback

import android.content.Context
import android.media.audiofx.Equalizer
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import se.soundnav.app.data.local.EqualizerBandFrequencies
import se.soundnav.app.data.local.MusicPreferenceStore
import se.soundnav.app.data.local.ReplayGainMode
import se.soundnav.app.data.network.model.Song

/**
 * Applies a linear gain to 16-bit or float PCM. Used for ReplayGain so loudness levelling
 * does not interfere with the player volume that crossfade and the sleep timer animate.
 * The gain glides towards [targetGain] to avoid clicks when it changes between tracks.
 */
@OptIn(UnstableApi::class)
class GainAudioProcessor : BaseAudioProcessor() {
    @Volatile
    var targetGain: Float = 1f

    private var currentGain = 1f

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        return when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT, C.ENCODING_PCM_FLOAT -> inputAudioFormat
            // Other encodings pass through untouched (processor inactive).
            else -> AudioProcessor.AudioFormat.NOT_SET
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return
        val output = replaceOutputBuffer(remaining)
        val target = targetGain
        if (inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT) {
            while (inputBuffer.remaining() >= 4) {
                currentGain += (target - currentGain) * GLIDE
                output.putFloat((inputBuffer.float * currentGain).coerceIn(-1f, 1f))
            }
        } else {
            while (inputBuffer.remaining() >= 2) {
                currentGain += (target - currentGain) * GLIDE
                val sample = (inputBuffer.short * currentGain).roundToInt().coerceIn(-32_768, 32_767)
                output.putShort(sample.toShort())
            }
        }
        // Drop any trailing partial sample.
        inputBuffer.position(inputBuffer.limit())
        output.flip()
    }

    override fun onReset() {
        currentGain = targetGain
    }

    private companion object {
        /** Per-sample smoothing factor (~a few ms at 44.1 kHz). */
        const val GLIDE = 0.002f
    }
}

/** Renderers whose audio sink runs [gainProcessor] before the default processing chain. */
@OptIn(UnstableApi::class)
fun gainRenderersFactory(context: Context, gainProcessor: GainAudioProcessor): DefaultRenderersFactory =
    object : DefaultRenderersFactory(context) {
        override fun buildAudioSink(
            context: Context,
            enableFloatOutput: Boolean,
            enableAudioTrackPlaybackParams: Boolean,
        ): AudioSink = DefaultAudioSink.Builder(context)
            .setEnableFloatOutput(enableFloatOutput)
            .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
            .setAudioProcessors(arrayOf<AudioProcessor>(gainProcessor))
            .build()
    }

/**
 * Linear ReplayGain factor for [song] under the user's settings, or 1 when off / untagged.
 * [sameAlbumAsNeighbour] decides album vs track gain in [ReplayGainMode.AUTO].
 */
fun replayGainFactor(
    song: Song?,
    mode: ReplayGainMode,
    preampDb: Int,
    sameAlbumAsNeighbour: Boolean,
): Float {
    if (song == null || mode == ReplayGainMode.OFF) return 1f
    val useAlbum = when (mode) {
        ReplayGainMode.ALBUM -> true
        ReplayGainMode.AUTO -> sameAlbumAsNeighbour
        else -> false
    }
    val gainDb = (if (useAlbum) song.replayAlbumGain ?: song.replayTrackGain else song.replayTrackGain ?: song.replayAlbumGain)
        ?: return 1f
    val peak = if (useAlbum) song.replayAlbumPeak ?: song.replayTrackPeak else song.replayTrackPeak ?: song.replayAlbumPeak
    var factor = 10f.pow((gainDb + preampDb) / 20f)
    // Never push the loudest sample past full scale.
    if (peak != null && peak > 0f) factor = factor.coerceAtMost(1f / peak)
    return factor.coerceIn(0.05f, 4f)
}

/**
 * Drives Android's [Equalizer] effect on the player's audio session from the user's
 * five-band settings, mapping each device band to the nearest Soundnav band.
 */
class EqualizerController(private val preferences: MusicPreferenceStore) {
    private var equalizer: Equalizer? = null
    private var sessionId: Int = C.AUDIO_SESSION_ID_UNSET

    fun apply(audioSessionId: Int) {
        if (!preferences.isEqualizerEnabled() || audioSessionId == C.AUDIO_SESSION_ID_UNSET) {
            release()
            return
        }
        try {
            if (equalizer == null || sessionId != audioSessionId) {
                release()
                equalizer = Equalizer(0, audioSessionId)
                sessionId = audioSessionId
            }
            val eq = equalizer ?: return
            val bandsDb = preferences.getActiveEqualizerBands()
            val range = eq.bandLevelRange
            val minLevel = range[0].toInt()
            val maxLevel = range[1].toInt()
            for (band in 0 until eq.numberOfBands) {
                val centerHz = eq.getCenterFreq(band.toShort()) / 1000
                val db = bandsDb[nearestBand(centerHz)]
                val millibel = (db * 100).coerceIn(minLevel, maxLevel)
                eq.setBandLevel(band.toShort(), millibel.toShort())
            }
            eq.enabled = true
        } catch (error: Exception) {
            // Some devices refuse audio effects; playback must continue regardless.
            Log.w(TAG, "Equalizer unavailable", error)
            release()
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        equalizer = null
        sessionId = C.AUDIO_SESSION_ID_UNSET
    }

    private fun nearestBand(centerHz: Int): Int {
        if (centerHz <= 0) return 0
        val logHz = ln(centerHz.toDouble())
        return EqualizerBandFrequencies.indices.minBy { index ->
            abs(ln(EqualizerBandFrequencies[index].toDouble()) - logHz)
        }
    }

    private companion object {
        const val TAG = "EqualizerController"
    }
}

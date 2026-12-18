package se.soundnav.app.data.local

/** Which ReplayGain value to apply when playing music. */
enum class ReplayGainMode(val storageValue: String) {
    OFF("off"),
    TRACK("track"),
    ALBUM("album"),

    /** Album gain while consecutive songs come from the same album, track gain otherwise. */
    AUTO("auto"),
    ;

    companion object {
        fun fromStorage(value: String?): ReplayGainMode =
            entries.firstOrNull { it.storageValue == value } ?: OFF
    }
}

/** Centre frequencies (Hz) of Soundnav's five equalizer bands. */
val EqualizerBandFrequencies = intArrayOf(60, 230, 910, 3_600, 14_000)

/** Equalizer presets as gain in dB for each of [EqualizerBandFrequencies]. */
enum class EqualizerPreset(val storageValue: String, val bandsDb: IntArray) {
    FLAT("flat", intArrayOf(0, 0, 0, 0, 0)),
    BASS_BOOST("bass", intArrayOf(6, 4, 0, 0, 0)),
    TREBLE_BOOST("treble", intArrayOf(0, 0, 0, 3, 6)),
    VOCAL("vocal", intArrayOf(-2, 0, 3, 3, 0)),
    ROCK("rock", intArrayOf(4, 2, -1, 2, 4)),
    POP("pop", intArrayOf(-1, 2, 4, 2, -1)),
    JAZZ("jazz", intArrayOf(3, 1, 0, 1, 3)),
    CLASSICAL("classical", intArrayOf(3, 2, 0, 2, 4)),
    ELECTRONIC("electronic", intArrayOf(5, 3, 0, 2, 4)),
    CUSTOM("custom", intArrayOf(0, 0, 0, 0, 0)),
    ;

    companion object {
        fun fromStorage(value: String?): EqualizerPreset =
            entries.firstOrNull { it.storageValue == value } ?: FLAT
    }
}

const val EqualizerMaxBandDb = 12

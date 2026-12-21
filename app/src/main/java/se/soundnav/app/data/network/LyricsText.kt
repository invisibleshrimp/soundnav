package se.soundnav.app.data.network

/** One lyric line; [startMs] is null when the source has no timing. */
data class SongLyricsLine(val startMs: Long?, val text: String)

data class SongLyrics(val lines: List<SongLyricsLine>) {
    /** Timed lyrics can follow playback. */
    val isSynced: Boolean = lines.isNotEmpty() && lines.all { it.startMs != null }

    /** Index of the line being sung at [positionMs], or -1 before the first line. */
    fun lineIndexAt(positionMs: Long): Int =
        if (isSynced) lines.indexOfLast { (it.startMs ?: 0L) <= positionMs } else -1
}

/** Shared helpers for turning timed (LRC) or raw lyrics into display lines. */
object LyricsText {
    private val LRC_TIMESTAMP =
        Regex("""^\[(?:(\d{1,3}):)?(\d{1,2})(?:[.:](\d{1,3}))?\]\s*""")
    // Known LRC tags only, so a plain "[Chorus: Name]" heading stays visible.
    private val LRC_METADATA =
        Regex("""^\[(?:ar|ti|al|au|by|length|offset|re|ve|la|id|tool|#):.*\]\s*$""")

    fun parse(text: String): SongLyrics? {
        val timed = mutableListOf<SongLyricsLine>()
        val plain = mutableListOf<String>()
        text.lineSequence().forEach { raw ->
            var rest = raw.trim()
            if (LRC_METADATA.matches(rest)) return@forEach
            // A repeated chorus may carry several timestamps on one line.
            val starts = mutableListOf<Long>()
            while (true) {
                val match = LRC_TIMESTAMP.find(rest) ?: break
                val (minutes, seconds, fraction) = match.destructured
                val fractionMs = if (fraction.isEmpty()) 0L else fraction.padEnd(3, '0').toLong()
                starts += (minutes.ifEmpty { "0" }.toLong() * 60 + seconds.toLong()) * 1_000 + fractionMs
                rest = rest.substring(match.range.last + 1)
            }
            starts.forEach { timed += SongLyricsLine(it, rest) }
            plain += rest
        }
        if (timed.any { it.text.isNotBlank() }) return SongLyrics(timed.sortedBy { it.startMs })
        return plain(plain.joinToString("\n"))
    }

    fun plain(text: String): SongLyrics? =
        text.trim().takeIf { it.isNotBlank() }
            ?.let { value -> SongLyrics(value.lines().map { SongLyricsLine(null, it.trim()) }) }
}

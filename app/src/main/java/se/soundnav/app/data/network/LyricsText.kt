package se.soundnav.app.data.network

/** Shared helpers for turning timed or raw lyrics into plain display text. */
object LyricsText {
    private val LRC_TIMESTAMP_PREFIX =
        Regex("""^\[(?:\d{1,2}:)?\d{1,2}[.:]\d{2,3}\]\s*""")

    fun normalize(text: String): String {
        return text.lineSequence()
            .map { line -> LRC_TIMESTAMP_PREFIX.replace(line, "") }
            .joinToString("\n")
            .trim()
    }
}

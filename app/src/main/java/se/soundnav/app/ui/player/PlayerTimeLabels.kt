package se.soundnav.app.ui.player

import se.soundnav.app.data.audiobookshelf.AbsChapter
import se.soundnav.app.data.local.PlayerTimeDisplay
import se.soundnav.app.data.network.model.Song
import se.soundnav.app.ui.audiobooks.currentChapterAt

internal data class BookTrackTiming(val trackStartMs: Long, val bookDurationMs: Long?)

internal fun bookTrackTiming(
    tracks: List<Song>,
    trackId: String?,
    trackDurationMs: Long,
    bookDurationSeconds: Double?,
): BookTrackTiming? {
    val index = tracks.indexOfFirst { it.id == trackId }
    if (index < 0) return null
    var offset = 0L
    for (i in 0 until index) {
        val duration = tracks[i].duration?.takeIf { it > 0 } ?: return null
        offset += duration * 1_000L
    }
    val bookDuration = bookDurationSeconds.positiveMillis() ?: run {
        var total = offset
        for (i in index..tracks.lastIndex) {
            val duration = if (i == index && trackDurationMs > 0L) trackDurationMs
            else tracks[i].duration?.takeIf { it > 0 }?.times(1_000L)
            if (duration == null) return@run null
            total += duration
        }
        total
    }
    return BookTrackTiming(offset, bookDuration?.takeIf { it > offset })
}

internal data class PlayerTimeLabels(val elapsed: String, val end: String)

internal fun playerTimeLabels(
    display: PlayerTimeDisplay,
    trackPositionMs: Long,
    trackDurationMs: Long,
    bookTiming: BookTrackTiming? = null,
    chapters: List<AbsChapter> = emptyList(),
): PlayerTimeLabels {
    val trackPosition = trackPositionMs.coerceAtLeast(0L)
    val bookPosition = bookTiming?.let { it.trackStartMs + trackPosition }
    val bookDuration = bookTiming?.bookDurationMs
    return when (display) {
        PlayerTimeDisplay.ELAPSED_AND_TOTAL -> {
            val (elapsed, total) = if (bookPosition != null && bookDuration != null) {
                bookPosition.coerceAtMost(bookDuration) to bookDuration
            } else {
                trackPosition to trackDurationMs
            }
            PlayerTimeLabels(formatPlaybackTime(elapsed), formatPlaybackTime(total))
        }
        PlayerTimeDisplay.BOOK_REMAINING -> if (bookPosition != null && bookDuration != null) {
            remainingLabels(bookPosition.coerceAtMost(bookDuration), bookDuration)
        } else {
            remainingLabels(trackPosition, trackDurationMs)
        }
        PlayerTimeDisplay.CHAPTER_REMAINING -> {
            val chapter = currentChapterAt(chapters, bookPosition?.div(1_000.0))
            if (chapter != null && bookPosition != null) {
                val (index, current) = chapter
                val start = (current.startSeconds * 1_000).toLong().coerceAtLeast(0L)
                val end = current.endSeconds.positiveMillis()?.takeIf { it > start }
                    ?: chapters.getOrNull(index + 1)?.startSeconds.positiveMillis()?.takeIf { it > start }
                    ?: bookDuration?.takeIf { it > start }
                if (end != null && bookPosition <= end) {
                    return remainingLabels((bookPosition - start).coerceAtLeast(0L), end - start)
                }
            }
            remainingLabels(trackPosition, trackDurationMs)
        }
        PlayerTimeDisplay.TRACK_REMAINING -> remainingLabels(trackPosition, trackDurationMs)
    }
}

private fun remainingLabels(positionMs: Long, durationMs: Long): PlayerTimeLabels =
    PlayerTimeLabels(formatPlaybackTime(positionMs), "-${formatPlaybackTime((durationMs - positionMs).coerceAtLeast(0L))}")

private fun Double?.positiveMillis(): Long? =
    this?.takeIf { it.isFinite() && it > 0.0 }?.let { (it * 1_000).toLong() }

internal fun formatPlaybackTime(durationMs: Long): String {
    val totalSeconds = durationMs.coerceAtLeast(0L) / 1_000L
    val hours = totalSeconds / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) "%d:%02d:%02d".format(hours, minutes, seconds)
    else "%d:%02d".format(minutes, seconds)
}

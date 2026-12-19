package se.soundnav.app.playback

import se.soundnav.app.data.audiobookshelf.AbsChapter
import se.soundnav.app.data.network.model.Song

data class ChapterSleepTarget(
    val trackIds: List<String>,
    val startPositionMs: Long,
    val endPositionMs: Long,
) {
    val endTrackId: String get() = trackIds.last()

    fun contains(trackId: String?, positionMs: Long): Boolean =
        trackId in trackIds &&
            (trackId != trackIds.first() || positionMs >= startPositionMs) &&
            (trackId != endTrackId || positionMs < endPositionMs)
}

internal fun chapterSleepTarget(
    tracks: List<Song>,
    currentTrackId: String?,
    currentPositionMs: Long,
    currentDurationMs: Long,
    chapters: List<AbsChapter>,
    bookDurationSeconds: Double?,
): ChapterSleepTarget? {
    val currentIndex = tracks.indexOfFirst { it.id == currentTrackId }
    if (currentIndex < 0 || chapters.isEmpty()) return null
    fun durationAt(index: Int): Long? =
        if (index == currentIndex && currentDurationMs > 0) currentDurationMs
        else tracks[index].duration?.takeIf { it > 0 }?.times(1_000L)

    var offset = 0L
    for (index in 0 until currentIndex) offset += durationAt(index) ?: return null
    val currentMs = offset + currentPositionMs.coerceAtLeast(0L)
    val chapterIndex = chapters.indexOfLast { it.startSeconds * 1_000 <= currentMs }
    val chapter = chapters.getOrNull(chapterIndex) ?: return null
    val startMs = chapter.startSeconds.toMillisOrNull() ?: return null
    val endMs = chapter.endSeconds.toMillisOrNull()?.takeIf { it > startMs }
        ?: chapters.getOrNull(chapterIndex + 1)?.startSeconds.toMillisOrNull()?.takeIf { it > startMs }
        ?: bookDurationSeconds.toMillisOrNull()
        ?: tracks.indices.fold(0L) { total, index -> total + (durationAt(index) ?: return null) }
    if (endMs <= currentMs) return null

    var trackStart = 0L
    var firstIndex = -1
    var firstPosition = 0L
    for (index in tracks.indices) {
        val duration = durationAt(index)
        val trackEnd = duration?.let { trackStart + it }
        if (firstIndex < 0 && (trackEnd == null || startMs < trackEnd)) {
            firstIndex = index
            firstPosition = (startMs - trackStart).coerceAtLeast(0L)
        }
        if (trackEnd == null && index != tracks.lastIndex) return null
        if (trackEnd == null || endMs <= trackEnd || index == tracks.lastIndex) {
            val end = (endMs - trackStart).let { if (duration != null) it.coerceAtMost(duration) else it }
            if (firstIndex < 0 || end <= 0L) return null
            return ChapterSleepTarget(tracks.subList(firstIndex, index + 1).map { it.id }, firstPosition, end)
                .takeIf { it.contains(currentTrackId, currentPositionMs) }
        }
        trackStart = trackEnd
    }
    return null
}

private fun Double?.toMillisOrNull(): Long? =
    this?.takeIf { it.isFinite() && it >= 0.0 }?.let { (it * 1_000).toLong() }

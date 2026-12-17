package se.soundnav.app.playback

import androidx.media3.common.Player
import kotlin.math.abs
import se.soundnav.app.data.local.AudiobookSeekUndoStore
import se.soundnav.app.data.local.SavedAudiobookSeek
import se.soundnav.app.data.local.audiobookId

/** Called on release only. Read the real old position after audio has continued during preview. */
internal fun Player.seekFromTimeline(
    expectedTrackId: String,
    targetMs: Long,
    undoStore: AudiobookSeekUndoStore,
): SavedAudiobookSeek? {
    if (currentMediaItem?.mediaId != expectedTrackId || duration <= 0L) return null
    val target = targetMs.coerceIn(0L, duration)
    if (audiobookId(expectedTrackId) == null) {
        seekTo(target)
        return null
    }
    val origin = currentPosition.coerceIn(0L, duration)
    if (abs(target - origin) < 1_000L) return null
    val point = undoStore.remember(expectedTrackId, origin) ?: return null
    seekTo(target)
    return point
}

internal fun Player.canRestoreSeek(point: SavedAudiobookSeek, store: AudiobookSeekUndoStore): Boolean =
    store.isCurrent(point) && audiobookId(currentMediaItem?.mediaId) == point.bookId &&
        (0 until mediaItemCount).any { getMediaItemAt(it).mediaId == point.trackId }

/** Seek to the original file even after chapter/file transitions; retain playWhenReady unchanged. */
internal fun Player.restoreSeek(point: SavedAudiobookSeek, store: AudiobookSeekUndoStore): Boolean {
    if (!canRestoreSeek(point, store)) return false
    val index = (0 until mediaItemCount).first { getMediaItemAt(it).mediaId == point.trackId }
    seekTo(index, point.positionMs)
    store.consume(point)
    return true
}

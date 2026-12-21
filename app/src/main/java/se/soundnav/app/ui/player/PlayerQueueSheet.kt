package se.soundnav.app.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import se.soundnav.app.R
import se.soundnav.app.ui.common.CoverArtKind
import se.soundnav.app.ui.common.LocalSoundnavHaptics
import se.soundnav.app.ui.common.NowPlayingIndicator
import se.soundnav.app.ui.common.SoundnavCoverImage
import se.soundnav.app.ui.theme.SoundnavPurple
import se.soundnav.app.ui.theme.SoundnavPurpleLight

private const val UNDO_VISIBLE_MS = 6_000L

/** A queue row with a key that stays put when other rows move, also for repeated songs. */
internal data class QueueRow(val key: String, val track: QueueTrack)

internal fun queueRows(queue: List<QueueTrack>): List<QueueRow> {
    val seen = mutableMapOf<String, Int>()
    return queue.map { track ->
        val occurrence = seen.merge(track.id, 1, Int::plus)
        QueueRow("${track.id}#$occurrence", track)
    }
}

/**
 * Drag reordering for a list whose items are exactly the queue rows. The list is reordered locally
 * while dragging; the player gets one move when the finger lifts.
 */
@Stable
private class QueueReorderState(private val listState: LazyListState) {
    var rows by mutableStateOf<List<QueueRow>>(emptyList())
        private set
    var draggedKey by mutableStateOf<String?>(null)
        private set
    private var startIndex = -1
    /** Top edge of the dragged row in viewport coordinates. */
    private var draggedTop by mutableFloatStateOf(0f)
    /** The player's queue changed during a drag, so the drag's indices no longer apply. */
    private var changedWhileDragging: List<QueueTrack>? = null

    fun sync(queue: List<QueueTrack>) {
        if (draggedKey == null) rows = queueRows(queue) else changedWhileDragging = queue
    }

    fun start(key: String) {
        val info = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key } ?: return
        draggedKey = key
        draggedTop = info.offset.toFloat()
        startIndex = rows.indexOfFirst { it.key == key }
    }

    fun drag(deltaY: Float) {
        if (draggedKey == null) return
        draggedTop += deltaY
        swapIfNeeded()
    }

    /** Returns the move to apply, or null when the row ended where it started. */
    fun finish(): Pair<Int, Int>? {
        val from = startIndex
        val to = rows.indexOfFirst { it.key == draggedKey }
        draggedKey = null
        startIndex = -1
        changedWhileDragging?.let { queue ->
            changedWhileDragging = null
            rows = queueRows(queue)
            return null
        }
        return if (from >= 0 && to >= 0 && from != to) from to to else null
    }

    fun translationFor(key: String): Float {
        if (key != draggedKey) return 0f
        val info = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key } ?: return 0f
        return draggedTop - info.offset
    }

    /** Scroll distance per frame while the row is held against the top or bottom edge. */
    fun edgeScroll(): Float {
        val layout = listState.layoutInfo
        val size = layout.visibleItemsInfo.firstOrNull { it.key == draggedKey }?.size ?: return 0f
        val above = layout.viewportStartOffset - draggedTop
        val below = draggedTop + size - layout.viewportEndOffset
        return when {
            above > 0f -> -(above / 6f).coerceIn(2f, 24f)
            below > 0f -> (below / 6f).coerceIn(2f, 24f)
            else -> 0f
        }
    }

    fun swapIfNeeded() {
        val visible = listState.layoutInfo.visibleItemsInfo
        val dragged = visible.firstOrNull { it.key == draggedKey } ?: return
        val from = rows.indexOfFirst { it.key == draggedKey }
        // The previous swap has not been laid out yet; its offsets would swap it straight back.
        if (dragged.index != from) return
        val center = draggedTop + dragged.size / 2f
        val target = visible.firstOrNull {
            it.index != from && center >= it.offset && center <= it.offset + it.size
        } ?: return
        val first = listState.firstVisibleItemIndex
        if (from == first || target.index == first) {
            // Otherwise the list keeps the moved row as its anchor and jumps along with it.
            listState.requestScrollToItem(first, listState.firstVisibleItemScrollOffset)
        }
        rows = rows.toMutableList().apply { add(target.index, removeAt(from)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun PlayerQueueSheet(
    queue: List<QueueTrack>,
    currentIndex: Int,
    isPlaying: Boolean,
    onPlayIndex: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onRestore: (QueueTrack, Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onClearUpcoming: () -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = LocalSoundnavHaptics.current
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = currentIndex.coerceAtLeast(0))
    val reorder = remember(listState) { QueueReorderState(listState).also { it.sync(queue) } }
    LaunchedEffect(queue) { reorder.sync(queue) }
    LaunchedEffect(reorder.draggedKey) {
        while (reorder.draggedKey != null) {
            withFrameNanos { }
            val distance = reorder.edgeScroll()
            if (distance != 0f && listState.scrollBy(distance) != 0f) reorder.swapIfNeeded()
        }
    }
    var removed by remember { mutableStateOf<Pair<QueueTrack, Int>?>(null) }
    LaunchedEffect(removed) {
        if (removed != null) {
            delay(UNDO_VISIBLE_MS)
            removed = null
        }
    }
    val currentKey = remember(queue, currentIndex) { queueRows(queue).getOrNull(currentIndex)?.key }
    val currentQueue by rememberUpdatedState(queue)
    fun remove(key: String) {
        val index = queueRows(currentQueue).indexOfFirst { it.key == key }
        val track = currentQueue.getOrNull(index) ?: return
        removed = track to index
        onRemove(index)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "${stringResource(se.soundnav.app.data.local.PlayerShortcut.QUEUE.labelRes)} (${queue.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
                Row {
                    if (currentIndex in 0 until queue.lastIndex) {
                        TextButton(onClick = onClearUpcoming) {
                            Text(stringResource(R.string.player_queue_clear_upcoming))
                        }
                    }
                    TextButton(onClick = onClearAll) { Text(stringResource(R.string.player_queue_clear_all)) }
                }
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
            ) {
                itemsIndexed(reorder.rows, key = { _, row -> row.key }) { index, row ->
                    val dragged = reorder.draggedKey == row.key
                    QueueTrackRow(
                        row = row,
                        isCurrent = row.key == currentKey,
                        isPlaying = isPlaying,
                        canMoveUp = index > 0,
                        canMoveDown = index < reorder.rows.lastIndex,
                        onClick = { onPlayIndex(index) },
                        onRemove = { remove(row.key) },
                        onMoveBy = { step -> onMove(index, index + step) },
                        onDragStart = {
                            haptics.perform(HapticFeedbackType.LongPress)
                            reorder.start(row.key)
                        },
                        onDrag = reorder::drag,
                        onDragEnd = { reorder.finish()?.let { (from, to) -> onMove(from, to) } },
                        modifier = if (dragged) {
                            Modifier
                                .zIndex(1f)
                                .graphicsLayer {
                                    translationY = reorder.translationFor(row.key)
                                    shadowElevation = 8.dp.toPx()
                                }
                        } else {
                            Modifier.animateItem()
                        },
                    )
                }
            }
            removed?.let { (track, index) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                        .padding(start = 16.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.player_queue_removed),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = {
                            removed = null
                            onRestore(track, index)
                        },
                    ) { Text(stringResource(R.string.common_undo)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QueueTrackRow(
    row: QueueRow,
    isCurrent: Boolean,
    isPlaying: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    onMoveBy: (Int) -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = row.track
    val latestRemove by rememberUpdatedState(onRemove)
    val latestDragStart by rememberUpdatedState(onDragStart)
    val latestDrag by rememberUpdatedState(onDrag)
    val latestDragEnd by rememberUpdatedState(onDragEnd)
    var removing by remember { mutableStateOf(false) }
    // Never settles as dismissed: the row leaves with the queue, and Undo must get a fresh row.
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { target ->
            if (target != SwipeToDismissBoxValue.Settled) removing = true
            target == SwipeToDismissBoxValue.Settled
        },
        positionalThreshold = { distance -> distance * 0.4f },
    )
    LaunchedEffect(removing) {
        if (removing) {
            latestRemove()
            removing = false
        }
    }
    val removeLabel = stringResource(R.string.player_queue_remove)
    val upLabel = stringResource(R.string.player_queue_move_up)
    val downLabel = stringResource(R.string.player_queue_move_down)
    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.2f))
                    .padding(horizontal = 24.dp),
                contentAlignment = if (dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd) {
                    Alignment.CenterStart
                } else {
                    Alignment.CenterEnd
                },
            ) {
                Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            }
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .background(BottomSheetDefaults.ContainerColor)
                .background(if (isCurrent) SoundnavPurple.copy(alpha = 0.12f) else Color.Transparent)
                .clickable(onClick = onClick)
                .semantics {
                    selected = isCurrent
                    customActions = buildList {
                        add(CustomAccessibilityAction(removeLabel) { latestRemove(); true })
                        if (canMoveUp) add(CustomAccessibilityAction(upLabel) { onMoveBy(-1); true })
                        if (canMoveDown) add(CustomAccessibilityAction(downLabel) { onMoveBy(1); true })
                    }
                }
                .padding(start = 20.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SoundnavCoverImage(
                coverUrl = track.artworkUri,
                contentDescription = null,
                kind = if (track.id.startsWith("abs:")) CoverArtKind.Book else CoverArtKind.Music,
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(4.dp)),
            )
            Column(modifier = Modifier.weight(1f).padding(vertical = 8.dp)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (isCurrent) SoundnavPurpleLight else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (track.artist.isNotBlank()) {
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (isCurrent) NowPlayingIndicator(isPlaying = isPlaying)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .pointerInput(row.key) {
                        detectDragGestures(
                            onDragStart = { latestDragStart() },
                            onDragEnd = { latestDragEnd() },
                            onDragCancel = { latestDragEnd() },
                            onDrag = { change, amount ->
                                change.consume()
                                latestDrag(amount.y)
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.DragHandle,
                    contentDescription = stringResource(R.string.player_queue_reorder),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

package se.soundnav.app.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import se.soundnav.app.ui.theme.DarkGray
import se.soundnav.app.ui.theme.SoundnavPurple
import se.soundnav.app.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.roundToInt

private val ScrollLabelShape = RoundedCornerShape(8.dp)
private val ScrollHandleHeight = 28.dp
private val ScrollHandleWidth = 22.dp
private val ScrollLabelMinWidth = 36.dp
private val ScrollChromeWidth = 88.dp
private val ScrollTrackWidth = 3.dp

/** Right-edge drag handle shaped like a left-pointing arrow head (tip toward the list). */
private class ScrollArrowHandleShape : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val corner = with(density) { 5.dp.toPx() }
        val tipWidth = size.width * 0.42f
        val bodyLeft = tipWidth
        val path = Path().apply {
            // Tip points left (toward list / label); flat side against the screen edge.
            moveTo(0f, size.height / 2f)
            lineTo(bodyLeft, 0f)
            lineTo(size.width - corner, 0f)
            quadraticTo(size.width, 0f, size.width, corner)
            lineTo(size.width, size.height - corner)
            quadraticTo(size.width, size.height, size.width - corner, size.height)
            lineTo(bodyLeft, size.height)
            close()
        }
        return Outline.Generic(path)
    }
}

private val ScrollArrowHandleShapeInstance = ScrollArrowHandleShape()

data class AlphabetScrollbarSection(
    val itemLabels: List<String>,
    val itemIndexes: List<Int> = itemLabels.indices.toList(),
    val sectionLabel: String? = null,
    val bucketLabels: List<String>? = null,
    val trackLabelOrder: List<String>? = null,
)

private data class PreparedAlphabetScrollbarSection(
    val orderedIndexes: List<Int>,
    val labelByIndex: Map<Int, String>,
    val bucketByIndex: Map<Int, String>,
    val sectionLabel: String?,
)

private data class ScrollHandleSnapshot(
    val firstVisibleItemIndex: Int,
    val visibleItemIndexes: List<Int>,
    val isScrollInProgress: Boolean,
    val hasMeaningfulScroll: Boolean,
)

@Composable
fun AlphabetScrollbar(
    listState: LazyListState,
    sections: List<AlphabetScrollbarSection>,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val minOverflowPx = remember(density) {
        with(density) { MinScrollOverflowForHandle.toPx() }.roundToInt()
    }
    AlphabetScrollbar(
        sections = sections,
        modifier = modifier,
        scrollSnapshot = {
            ScrollHandleSnapshot(
                firstVisibleItemIndex = listState.firstVisibleItemIndex,
                visibleItemIndexes = listState.layoutInfo.visibleItemsInfo.map { it.index },
                isScrollInProgress = listState.isScrollInProgress,
                hasMeaningfulScroll = listState.hasMeaningfulScroll(minOverflowPx),
            )
        },
        scrollToItem = { index -> listState.scrollToItem(index) },
    )
}

@Composable
fun AlphabetScrollbar(
    gridState: LazyGridState,
    sections: List<AlphabetScrollbarSection>,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val minOverflowPx = remember(density) {
        with(density) { MinScrollOverflowForHandle.toPx() }.roundToInt()
    }
    AlphabetScrollbar(
        sections = sections,
        modifier = modifier,
        scrollSnapshot = {
            ScrollHandleSnapshot(
                firstVisibleItemIndex = gridState.firstVisibleItemIndex,
                visibleItemIndexes = gridState.layoutInfo.visibleItemsInfo.map { it.index },
                isScrollInProgress = gridState.isScrollInProgress,
                hasMeaningfulScroll = gridState.hasMeaningfulScroll(minOverflowPx),
            )
        },
        scrollToItem = { index -> gridState.scrollToItem(index) },
    )
}

@Composable
private fun AlphabetScrollbar(
    sections: List<AlphabetScrollbarSection>,
    modifier: Modifier = Modifier,
    scrollSnapshot: () -> ScrollHandleSnapshot,
    scrollToItem: suspend (Int) -> Unit,
) {
    val validSections = remember(sections) {
        sections.filter { it.itemLabels.isNotEmpty() && it.itemLabels.size == it.itemIndexes.size }
    }
    if (validSections.sumOf { it.itemLabels.size } < 2) return

    var isDragging by remember { mutableStateOf(false) }
    var isVisible by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(0f) }
    var draggedSection by remember { mutableStateOf<PreparedAlphabetScrollbarSection?>(null) }
    var lastTargetIndex by remember { mutableIntStateOf(-1) }
    val preparedSections = remember(validSections) {
        validSections.map { section ->
            val buckets = section.bucketLabels ?: section.itemLabels.map { it.alphabetBucket() }
            PreparedAlphabetScrollbarSection(
                orderedIndexes = section.itemIndexes,
                labelByIndex = section.itemIndexes.zip(section.itemLabels).toMap(),
                bucketByIndex = section.itemIndexes.zip(buckets).toMap(),
                sectionLabel = section.sectionLabel,
            )
        }
    }
    val snapshot by remember { derivedStateOf(scrollSnapshot) }
    val currentSection by remember(preparedSections, snapshot) {
        derivedStateOf {
            val visibleIndex = snapshot.visibleItemIndexes
                .firstOrNull { index -> preparedSections.any { index in it.labelByIndex } }
                ?: snapshot.firstVisibleItemIndex
            preparedSections.firstOrNull { visibleIndex in it.labelByIndex }
                ?: preparedSections.firstOrNull { section ->
                    section.labelByIndex.keys.maxOrNull()?.let { visibleIndex <= it } == true
                }
                ?: preparedSections.last()
        }
    }
    val currentIndex by remember(currentSection, snapshot) {
        derivedStateOf {
            snapshot.visibleItemIndexes
                .firstOrNull { it in currentSection.labelByIndex }
                ?: currentSection.orderedIndexes
                    .firstOrNull { it >= snapshot.firstVisibleItemIndex }
                ?: currentSection.orderedIndexes.last()
        }
    }
    val currentLetter by remember(currentIndex, currentSection) {
        derivedStateOf {
            currentSection.bucketByIndex[currentIndex]
                ?: currentSection.labelByIndex[currentIndex]?.alphabetBucket()
                ?: "#"
        }
    }
    val scrollProgress by remember(currentIndex, currentSection) {
        derivedStateOf {
            val indexes = currentSection.orderedIndexes
            val position = indexes.indexOf(currentIndex).coerceAtLeast(0)
            position.toFloat() / indexes.lastIndex.coerceAtLeast(1)
        }
    }

    LaunchedEffect(snapshot.isScrollInProgress, snapshot.hasMeaningfulScroll, isDragging) {
        if (!snapshot.hasMeaningfulScroll) {
            isVisible = false
            return@LaunchedEffect
        }
        if (snapshot.isScrollInProgress || isDragging) {
            isVisible = true
        } else {
            delay(ScrollIdleHideDelayMillis)
            isVisible = false
        }
    }

    val scope = rememberCoroutineScope()
    val currentSectionState = rememberUpdatedState(currentSection)
    val scrollToItemState = rememberUpdatedState(scrollToItem)
    val scrollProgressState = rememberUpdatedState(scrollProgress)
    val showChrome = snapshot.hasMeaningfulScroll && (isVisible || isDragging)
    val thumbProgress = if (isDragging) dragProgress else scrollProgress
    val density = LocalDensity.current

    fun scrollToProgress(progress: Float, section: PreparedAlphabetScrollbarSection) {
        val indexes = section.orderedIndexes
        if (indexes.isEmpty()) return
        val clamped = progress.coerceIn(0f, 1f)
        val slot = (clamped * indexes.lastIndex)
            .roundToInt()
            .coerceIn(0, indexes.lastIndex)
        val targetIndex = indexes[slot]
        if (targetIndex != lastTargetIndex) {
            lastTargetIndex = targetIndex
            scope.launch { scrollToItemState.value(targetIndex) }
        }
    }

    // Outer chrome is visual-only so empty edge space does not steal list touches.
    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(if (snapshot.hasMeaningfulScroll) ScrollChromeWidth else 0.dp),
    ) {
        AnimatedVisibility(
            visible = showChrome,
            modifier = Modifier.fillMaxSize(),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 8.dp, horizontal = 4.dp),
            ) {
                val trackHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
                val thumbOffset = (maxHeight - ScrollHandleHeight) * thumbProgress

                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(ScrollTrackWidth)
                        .fillMaxHeight()
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)),
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(y = thumbOffset)
                        .pointerInput(preparedSections, trackHeightPx) {
                            detectDragGestures(
                                onDragStart = {
                                    isDragging = true
                                    val section = currentSectionState.value
                                    draggedSection = section
                                    lastTargetIndex = -1
                                    dragProgress = scrollProgressState.value
                                    scrollToProgress(dragProgress, section)
                                },
                                onDragEnd = {
                                    isDragging = false
                                    draggedSection = null
                                },
                                onDragCancel = {
                                    isDragging = false
                                    draggedSection = null
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragProgress = (dragProgress + dragAmount.y / trackHeightPx)
                                        .coerceIn(0f, 1f)
                                    scrollToProgress(
                                        dragProgress,
                                        draggedSection ?: currentSectionState.value,
                                    )
                                },
                            )
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ScrollPositionLabel(
                        letter = currentLetter,
                        sectionLabel = currentSection.sectionLabel,
                    )
                    Box(
                        modifier = Modifier
                            .width(ScrollHandleWidth)
                            .height(ScrollHandleHeight)
                            .clip(ScrollArrowHandleShapeInstance)
                            .background(DarkGray.copy(alpha = 0.92f)),
                    )
                }
            }
        }
    }
}

@Composable
private fun ScrollPositionLabel(
    letter: String,
    sectionLabel: String?,
) {
    Box(
        modifier = Modifier
            .heightIn(min = ScrollHandleHeight)
            .widthIn(min = ScrollLabelMinWidth)
            .clip(ScrollLabelShape)
            .background(DarkGray.copy(alpha = 0.92f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (sectionLabel == null) {
            Text(
                text = letter,
                style = MaterialTheme.typography.labelLarge,
                color = SoundnavPurple,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = sectionLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                )
                Text(
                    text = letter,
                    style = MaterialTheme.typography.labelLarge,
                    color = SoundnavPurple,
                    maxLines = 1,
                )
            }
        }
    }
}

private fun String.alphabetBucket(): String {
    val first = trim().firstOrNull() ?: return "#"
    return if (Character.isLetter(first)) {
        first.toString().uppercase(Locale.getDefault())
    } else {
        "#"
    }
}

/** About 1.5 cm — ignore tiny overflow where a scrollbar is not useful. */
private val MinScrollOverflowForHandle = 56.dp

private fun LazyListState.hasMeaningfulScroll(minOverflowPx: Int): Boolean {
    val info = layoutInfo
    val visible = info.visibleItemsInfo
    if (visible.isEmpty()) return false
    if (!canScrollForward && !canScrollBackward) return false
    val viewport = (info.viewportEndOffset - info.viewportStartOffset).coerceAtLeast(1)
    val averageSize = visible.sumOf { it.size }.toFloat() / visible.size
    if (averageSize <= 0f) return false
    val estimatedContent = averageSize * info.totalItemsCount +
        info.beforeContentPadding +
        info.afterContentPadding
    return (estimatedContent - viewport) >= minOverflowPx
}

private fun LazyGridState.hasMeaningfulScroll(minOverflowPx: Int): Boolean {
    val info = layoutInfo
    val visible = info.visibleItemsInfo
    if (visible.isEmpty()) return false
    if (!canScrollForward && !canScrollBackward) return false
    val viewport = (info.viewportEndOffset - info.viewportStartOffset).coerceAtLeast(1)
    val averageHeight = visible.sumOf { it.size.height }.toFloat() / visible.size
    if (averageHeight <= 0f) return false
    val columns = info.visibleItemsInfo
        .map { it.column }
        .distinct()
        .size
        .coerceAtLeast(1)
    val estimatedRows = (info.totalItemsCount + columns - 1) / columns
    val estimatedContent = averageHeight * estimatedRows +
        info.beforeContentPadding +
        info.afterContentPadding
    return (estimatedContent - viewport) >= minOverflowPx
}

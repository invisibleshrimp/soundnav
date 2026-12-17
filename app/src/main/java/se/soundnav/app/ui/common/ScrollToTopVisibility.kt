package se.soundnav.app.ui.common

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal const val ScrollIdleHideDelayMillis = 1_000L

val LocalOnScrollToTopChanged = staticCompositionLocalOf<
    (visible: Boolean, onScrollToTop: (() -> Unit)?) -> Unit
> { { _, _ -> } }

@Composable
fun ProvideScrollToTopHandler(
    onScrollToTopChanged: (visible: Boolean, onScrollToTop: (() -> Unit)?) -> Unit,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalOnScrollToTopChanged provides onScrollToTopChanged) {
        content()
    }
}

@Composable
fun rememberIdleScrollToTopVisibility(
    listState: LazyListState,
    offsetThreshold: Int = 300,
): Boolean {
    val isAwayFromTop by remember(listState, offsetThreshold) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 ||
                listState.firstVisibleItemScrollOffset > offsetThreshold
        }
    }
    return rememberIdleScrollToTopVisibility(
        isAwayFromTop = isAwayFromTop,
        isScrollInProgress = listState.isScrollInProgress,
    )
}

@Composable
fun rememberIdleScrollToTopVisibility(
    gridState: LazyGridState,
    offsetThreshold: Int = 300,
): Boolean {
    val isAwayFromTop by remember(gridState, offsetThreshold) {
        derivedStateOf {
            gridState.firstVisibleItemIndex > 0 ||
                gridState.firstVisibleItemScrollOffset > offsetThreshold
        }
    }
    return rememberIdleScrollToTopVisibility(
        isAwayFromTop = isAwayFromTop,
        isScrollInProgress = gridState.isScrollInProgress,
    )
}

@Composable
fun rememberIdleScrollToTopVisibility(
    isAwayFromTop: Boolean,
    isScrollInProgress: Boolean,
): Boolean {
    val isVisible = remember { mutableStateOf(false) }

    LaunchedEffect(isScrollInProgress, isAwayFromTop) {
        when {
            !isAwayFromTop -> isVisible.value = false
            isScrollInProgress -> isVisible.value = true
            else -> {
                delay(ScrollIdleHideDelayMillis)
                isVisible.value = false
            }
        }
    }

    return isVisible.value && isAwayFromTop
}

@Composable
fun ReportScrollToTop(listState: LazyListState) {
    val onScrollToTopChanged = LocalOnScrollToTopChanged.current
    val showScrollToTop = rememberIdleScrollToTopVisibility(listState)
    val scrollScope = rememberCoroutineScope()
    val scrollToTop: () -> Unit = remember(listState, scrollScope) {
        {
            scrollScope.launch { listState.animateScrollToItem(0) }
            Unit
        }
    }
    LaunchedEffect(showScrollToTop, scrollToTop) {
        onScrollToTopChanged(showScrollToTop, scrollToTop)
    }
    DisposableEffect(Unit) {
        onDispose { onScrollToTopChanged(false, null) }
    }
}

@Composable
fun ReportScrollToTop(gridState: LazyGridState) {
    val onScrollToTopChanged = LocalOnScrollToTopChanged.current
    val showScrollToTop = rememberIdleScrollToTopVisibility(gridState)
    val scrollScope = rememberCoroutineScope()
    val scrollToTop: () -> Unit = remember(gridState, scrollScope) {
        {
            scrollScope.launch { gridState.animateScrollToItem(0) }
            Unit
        }
    }
    LaunchedEffect(showScrollToTop, scrollToTop) {
        onScrollToTopChanged(showScrollToTop, scrollToTop)
    }
    DisposableEffect(Unit) {
        onDispose { onScrollToTopChanged(false, null) }
    }
}

/**
 * Reports scroll-to-top for whichever scroll container is currently active
 * (list vs grid), so covers/banners/list views all drive the same FAB.
 */
@Composable
fun ReportActiveScrollToTop(
    useGrid: Boolean,
    listState: LazyListState,
    gridState: LazyGridState,
) {
    val onScrollToTopChanged = LocalOnScrollToTopChanged.current
    val listVisible = rememberIdleScrollToTopVisibility(listState)
    val gridVisible = rememberIdleScrollToTopVisibility(gridState)
    val showScrollToTop = if (useGrid) gridVisible else listVisible
    val scrollScope = rememberCoroutineScope()
    val scrollToTop: () -> Unit = remember(useGrid, listState, gridState, scrollScope) {
        {
            scrollScope.launch {
                if (useGrid) {
                    gridState.animateScrollToItem(0)
                } else {
                    listState.animateScrollToItem(0)
                }
            }
            Unit
        }
    }
    LaunchedEffect(showScrollToTop, scrollToTop) {
        onScrollToTopChanged(showScrollToTop, scrollToTop)
    }
    DisposableEffect(Unit) {
        onDispose { onScrollToTopChanged(false, null) }
    }
}

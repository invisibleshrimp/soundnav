package se.soundnav.app.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import se.soundnav.app.R
import se.soundnav.app.ui.theme.LocalAppearanceOptions
import se.soundnav.app.ui.theme.LocalSoundnavColors
import se.soundnav.app.ui.theme.motionTween
import androidx.compose.runtime.ReadOnlyComposable
import kotlin.math.roundToInt

/** Shared high-contrast backdrop used by every bottom sheet. */
val BottomMenuSheetScrim: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalSoundnavColors.current.scrim

/** Shared sheet surface, kept distinct from the backdrop and app chrome. */
val BottomMenuSheetContainer: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalSoundnavColors.current.sheetContainer

val BottomMenuBarContainer: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalSoundnavColors.current.bottomBar

private val BottomMenuSheetGlassBorder: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalSoundnavColors.current.sheetBorder

/** Shared inset around sheet body content (action lists, info blocks, forms). */
val BottomMenuSheetContentHorizontalPadding = 20.dp
val BottomMenuSheetContentVerticalPadding = 8.dp

/** Shared action-row metrics used by overflow menus, FAB create sheets, and pickers. */
val BottomMenuActionRowHorizontalPadding = 0.dp
val BottomMenuActionRowVerticalPadding = 12.dp
val BottomMenuActionRowIconSize = 24.dp
val BottomMenuActionRowIconSpacing = 16.dp
val BottomMenuActionIconContainerSize = 48.dp
val BottomMenuActionIconContainerRadius = 14.dp

val BottomMenuActionIconContainerMuted: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalSoundnavColors.current.mutedIconContainer

val BottomMenuSheetDividerColor: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalSoundnavColors.current.sheetDivider

val BottomMenuSheetDividerHorizontalPadding = 12.dp
val BottomMenuSheetDividerVerticalPadding = 8.dp

val BottomMenuBarHeight = 56.dp

/** True on wide screens, where the tabs sit at the side and nothing covers the bottom edge. */
val LocalSideNavigation = staticCompositionLocalOf { false }

internal val LocalSoundnavSheetDismiss= staticCompositionLocalOf<(() -> Unit)?> { null }

private const val SheetEnterDurationMs = 320
private const val SheetExitDurationMs = 240
private const val ScrimEnterDurationMs = 280
private const val ScrimExitDurationMs = 200

@Composable
fun rememberBottomChromeInset(bottomBarVisible: Boolean): Dp {
    val navigationBarsPadding =
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return if (bottomBarVisible && !LocalSideNavigation.current) {
        BottomMenuBarHeight + navigationBarsPadding
    } else {
        navigationBarsPadding
    }
}

/**
 * Shared bottom-sheet chrome. Hosts supply their rows while this component owns the backdrop,
 * rounded dark surface, grab handle, and closeable header.
 */
@Composable
fun BottomMenuSheet(
    onDismiss: () -> Unit,
    bottomBarVisible: Boolean,
    title: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val bottomChromeInset = rememberBottomChromeInset(bottomBarVisible)
    SoundnavModalBottomSheet(
        onDismissRequest = onDismiss,
        bottomChromeInset = bottomChromeInset,
        showDragHandle = false,
    ) {
        val dismissSheet = LocalSoundnavSheetDismiss.current ?: onDismiss
        Column(
            modifier = modifier.fillMaxWidth(),
        ) {
            if (LocalAppearanceOptions.current.menuDragHandle) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 12.dp, bottom = 4.dp)
                        .size(width = 40.dp, height = 4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)),
                )
            } else {
                Spacer(modifier = Modifier.height(12.dp))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 12.dp, top = 4.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (title != null) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                        .clickable(onClick = dismissSheet),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.drawer_close),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Box(
                modifier = Modifier.padding(bottom = bottomChromeInset),
            ) {
                content()
            }
        }
    }
}

/**
 * Scaffold-local bottom sheet that stays beneath sibling chrome such as the bottom navigation bar.
 * It shares the same visual system as [BottomMenuSheet].
 */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun SoundnavModalBottomSheet(
    onDismissRequest: () -> Unit,
    bottomChromeInset: Dp = 0.dp,
    showDragHandle: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val maxSheetHeight = configuration.screenHeightDp.dp * 0.92f
    val hiddenOffsetPx = with(density) { configuration.screenHeightDp.dp.toPx() }
    val sheetOffsetY = remember { Animatable(hiddenOffsetPx) }
    val scrimAlpha = remember { Animatable(0f) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val sheetEnter = motionTween<Float>(SheetEnterDurationMs)
    val sheetExit = motionTween<Float>(SheetExitDurationMs)
    val scrimEnter = motionTween<Float>(ScrimEnterDurationMs)
    val scrimExit = motionTween<Float>(ScrimExitDurationMs)
    val appearance = LocalAppearanceOptions.current
    val sheetShape = RoundedCornerShape(
        topStart = appearance.menuCorners.radiusDp.dp,
        topEnd = appearance.menuCorners.radiusDp.dp,
    )
    val baseScrim = BottomMenuSheetScrim
    val scrimColor = baseScrim.copy(alpha = (baseScrim.alpha * appearance.menuScrim.alpha).coerceIn(0f, 1f))

    fun dismissAnimated() {
        scope.launch {
            launch {
                scrimAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = scrimExit,
                )
            }
            sheetOffsetY.animateTo(
                targetValue = hiddenOffsetPx,
                animationSpec = sheetExit,
            )
            onDismissRequest()
        }
    }

    LaunchedEffect(Unit) {
        launch {
            scrimAlpha.animateTo(
                targetValue = 1f,
                animationSpec = scrimEnter,
            )
        }
        sheetOffsetY.animateTo(
            targetValue = 0f,
            animationSpec = sheetEnter,
        )
    }

    Dialog(
        onDismissRequest = ::dismissAnimated,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        ),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = bottomChromeInset)
                    .graphicsLayer { alpha = scrimAlpha.value }
                    .background(scrimColor)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = ::dismissAnimated,
                    ),
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .heightIn(max = maxSheetHeight)
                    .offset {
                        IntOffset(
                            x = 0,
                            y = (sheetOffsetY.value + dragOffset.coerceAtLeast(0f)).roundToInt(),
                        )
                    }
                    .clip(sheetShape)
                    .background(BottomMenuSheetContainer)
                    .border(
                        width = 1.dp,
                        color = BottomMenuSheetGlassBorder,
                        shape = sheetShape,
                    )
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (dragOffset > size.height * 0.18f) {
                                    dismissAnimated()
                                } else {
                                    dragOffset = 0f
                                }
                            },
                            onDragCancel = { dragOffset = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                dragOffset = (dragOffset + dragAmount).coerceAtLeast(0f)
                            },
                        )
                    },
            ) {
                CompositionLocalProvider(LocalSoundnavSheetDismiss provides ::dismissAnimated) {
                    if (showDragHandle) {
                        BottomSheetDefaults.DragHandle()
                    }
                    content()
                }
            }
        }
    }
}

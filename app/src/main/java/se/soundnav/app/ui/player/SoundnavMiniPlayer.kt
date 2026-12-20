package se.soundnav.app.ui.player

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import se.soundnav.app.ui.common.LocalSoundnavHaptics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import se.soundnav.app.R
import se.soundnav.app.data.audiobookshelf.AbsChapter
import se.soundnav.app.data.local.MiniPlayerPlayButtonStyle
import se.soundnav.app.data.local.MiniPlayerStyle
import se.soundnav.app.data.local.PlayerColorMode
import se.soundnav.app.ui.theme.LocalAnimationsEnabled
import se.soundnav.app.ui.theme.LocalMiniPlayerColorMode
import se.soundnav.app.ui.theme.LocalMiniPlayerPlayButtonStyle
import se.soundnav.app.ui.theme.LocalMiniPlayerSolidColor
import se.soundnav.app.ui.theme.LocalSoundnavColors
import se.soundnav.app.ui.theme.OnSoundnavPurple
import se.soundnav.app.ui.theme.SoundnavIconSize
import se.soundnav.app.ui.theme.SoundnavRadii
import se.soundnav.app.ui.theme.SoundnavSpacing
import se.soundnav.app.ui.theme.SoundnavPurple
import se.soundnav.app.ui.theme.motionSpring
import se.soundnav.app.ui.theme.motionTween
import se.soundnav.app.ui.theme.palette
import androidx.compose.ui.graphics.Shape
import kotlin.math.roundToInt

private val MiniPlayerShape = RoundedCornerShape(SoundnavRadii.Md)
private val AttachedMiniPlayerShape = RoundedCornerShape(0.dp)
val MiniPlayerDockedFabSize = 56.dp

@androidx.compose.material3.ExperimentalMaterial3Api
@Composable
fun SoundnavMiniPlayer(
    uiState: PlaybackUiState,
    onOpenFullScreen: () -> Unit,
    onPlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    chapters: List<AbsChapter> = emptyList(),
    onChapterSelected: (AbsChapter) -> Unit = {},
    docked: Boolean,
    onDockedChange: (Boolean) -> Unit,
    style: MiniPlayerStyle = MiniPlayerStyle.FLOATING,
    compact: Boolean = false,
    barHeight: Dp,
    joinedContentColor: Color? = null,
    hasFab: Boolean = false,
    onGestureHintDismissed: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    if (!uiState.hasActiveTrack) return
    var showChapters by remember { mutableStateOf(false) }

    val joined = joinedContentColor != null
    val canDock = style != MiniPlayerStyle.JOINED
    val isFloating = style == MiniPlayerStyle.FLOATING
    val isPillStyle = style == MiniPlayerStyle.PILL
    val playerShape = if (isFloating) MiniPlayerShape else AttachedMiniPlayerShape
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptics = LocalSoundnavHaptics.current
    val scope = rememberCoroutineScope()
    val screenWidthPx = with(density) {
        LocalConfiguration.current.screenWidthDp.dp.toPx()
    }
    val dockThresholdPx = with(density) { 72.dp.toPx() }
    val dragOffset = remember(canDock) { Animatable(0f) }
    var dragSnapJob by remember { mutableStateOf<Job?>(null) }
    val dockMorph = remember(canDock) { Animatable(if (docked) 1f else 0f) }
    var dragAccumulated by remember(canDock) { mutableFloatStateOf(0f) }
    var coverAccent by remember(uiState.artworkUri) { mutableStateOf(Color(0xFF3A3A3A)) }
    val colorMode = LocalMiniPlayerColorMode.current
    val solidPalette = LocalMiniPlayerSolidColor.current.palette()
    val needsCoverAccent = !joined && colorMode == PlayerColorMode.FROM_COVER

    val dockMorphSpring = motionSpring(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium,
    )
    val dragSnapSpring = motionSpring(stiffness = Spring.StiffnessMediumLow)

    LaunchedEffect(docked, canDock) {
        dockMorph.animateTo(
            targetValue = if (docked) 1f else 0f,
            animationSpec = dockMorphSpring,
        )
        if (docked) {
            dragOffset.snapTo(0f)
            dragAccumulated = 0f
        }
    }

    LaunchedEffect(uiState.artworkUri, needsCoverAccent) {
        if (!needsCoverAccent) {
            coverAccent = Color(0xFF3A3A3A)
            return@LaunchedEffect
        }
        val uri = uiState.artworkUri
        if (uri.isNullOrBlank()) {
            coverAccent = Color(0xFF3A3A3A)
            return@LaunchedEffect
        }
        coverAccent = withContext(Dispatchers.IO) {
            runCatching {
                val loader = context.imageLoader
                val request = ImageRequest.Builder(context)
                    .data(uri)
                    .size(se.soundnav.app.ui.theme.ACCENT_SAMPLE_SIZE_PX)
                    .allowHardware(false)
                    .build()
                val result = loader.execute(request)
                val bitmap = (result as? SuccessResult)?.drawable
                    .let { it as? BitmapDrawable }
                    ?.bitmap
                    ?: return@runCatching Color(0xFF3A3A3A)
                extractAccent(bitmap)
            }.getOrDefault(Color(0xFF3A3A3A))
        }
    }

    val tintColor = when (colorMode) {
        PlayerColorMode.FROM_COVER -> coverAccent
        PlayerColorMode.ACCENT -> SoundnavPurple
        PlayerColorMode.SOLID -> solidPalette.accent
    }
    val tintOnColor = when (colorMode) {
        PlayerColorMode.FROM_COVER -> if (coverAccent.luminance() > 0.55f) Color.Black else Color.White
        PlayerColorMode.ACCENT -> OnSoundnavPurple
        PlayerColorMode.SOLID -> solidPalette.onAccent
    }

    val swipeMorph = (-dragOffset.value / screenWidthPx).coerceIn(0f, 1f)
    val morph = (dockMorph.value + swipeMorph * (1f - dockMorph.value)).coerceIn(0f, 1f)
    val expandedAlpha = 1f - morph
    val fabAlpha = morph

    val progress = if (uiState.durationMs > 0L) {
        (uiState.positionMs.toFloat() / uiState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val minimizeDescription = stringResource(R.string.player_minimize)
    val expandDescription = stringResource(R.string.player_expand_mini)
    val playDescription = stringResource(R.string.common_play)
    val pauseDescription = stringResource(R.string.common_pause)
    val progressAccent = SoundnavPurple
    val fabSize = MiniPlayerDockedFabSize
    val triggerDockHaptic: () -> Unit = remember(haptics) {
        { haptics.perform(HapticFeedbackType.LongPress) }
    }
    val triggerTapHaptic: () -> Unit = remember(haptics) {
        { haptics.perform(HapticFeedbackType.TextHandleMove) }
    }

    val isFabShape = morph >= 0.95f
    val expandedShape = when {
        isFabShape -> CircleShape
        isPillStyle -> RoundedCornerShape(SoundnavRadii.Pill)
        morph < 0.001f -> playerShape
        isFloating -> RoundedCornerShape(SoundnavRadii.Md * (1f - morph) + (fabSize / 2) * morph)
        else -> RoundedCornerShape((fabSize / 2) * morph)
    }

    val isDarkTheme = LocalSoundnavColors.current.isDark
    val useSolidShell = isPillStyle || colorMode == PlayerColorMode.SOLID
    val shellBackground = when {
        joined -> Color.Transparent
        useSolidShell -> tintColor
        isDarkTheme -> Color(0xFF19171B)
        else -> Color(0xFFF7F5F9)
    }
    val shellBorder = when {
        useSolidShell -> tintOnColor.copy(alpha = 0.22f)
        isDarkTheme -> Color.White.copy(alpha = if (isFloating) 0.18f else 0.12f)
        else -> Color.Black.copy(alpha = if (isFloating) 0.1f else 0.08f)
    }
    val shellElevation = when {
        joined -> 0.dp
        useSolidShell -> if (hasFab) 6.dp else 4.dp
        isFloating -> 8.dp
        else -> 2.dp
    }

    Box(
        modifier = modifier
            .then(
                if (isFabShape) {
                    Modifier
                        .size(fabSize)
                        .clip(CircleShape)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .height(barHeight)
                },
            )
            .graphicsLayer {
                if (!isFabShape) {
                    if (isPillStyle) {
                        // Keep a continuous pill morph in-place instead of fading between surfaces.
                        transformOrigin = TransformOrigin(0f, 0.5f)
                        scaleX = 1f - (morph * 0.5f)
                        scaleY = 1f - (morph * 0.06f)
                    } else {
                        val uniformScale = 1f - (morph * 0.08f)
                        scaleX = uniformScale
                        scaleY = uniformScale
                    }
                    if (!docked) {
                        translationX = dragOffset.value
                    }
                }
            },
    ) {
        if (expandedAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .alpha(expandedAlpha)
                    .then(
                        if (canDock && !docked && morph < 0.98f) {
                            Modifier.pointerInput(dockThresholdPx) {
                                detectHorizontalDragGestures(
                                    onDragCancel = {
                                        scope.launch {
                                            dragOffset.animateTo(
                                                0f,
                                                dragSnapSpring,
                                            )
                                            dragAccumulated = 0f
                                        }
                                    },
                                    onDragEnd = {
                                        scope.launch {
                                            if (dragAccumulated <= -dockThresholdPx) {
                                                dragOffset.snapTo(0f)
                                                triggerDockHaptic()
                                                onDockedChange(true)
                                                onGestureHintDismissed()
                                            } else {
                                                dragOffset.animateTo(
                                                    0f,
                                                    dragSnapSpring,
                                                )
                                            }
                                            dragAccumulated = 0f
                                        }
                                    },
                                    onHorizontalDrag = { _, dragAmount ->
                                        if (dragAmount < 0 || dragOffset.value < 0f) {
                                            onGestureHintDismissed()
                                            dragAccumulated += dragAmount
                                            val next = (dragOffset.value + dragAmount)
                                                .coerceIn(-screenWidthPx * 0.45f, 0f)
                                            dragSnapJob?.cancel()
                                            dragSnapJob = scope.launch { dragOffset.snapTo(next) }
                                        }
                                    },
                                )
                            }
                        } else {
                            Modifier
                        },
                    )
                    .shadow(
                        elevation = shellElevation,
                        shape = expandedShape,
                        clip = false,
                    )
                    .clip(expandedShape)
                    .background(shellBackground)
                    .then(
                        if (joined) Modifier
                        else Modifier.border(width = 1.dp, color = shellBorder, shape = expandedShape),
                    )
                    .clickable(onClick = onOpenFullScreen)
                    .then(if (canDock) Modifier.semantics { contentDescription = minimizeDescription } else Modifier),
            ) {
                ExpandedMiniPlayerContent(
                    uiState = uiState,
                    accent = tintColor,
                    progress = progress,
                    progressAccent = progressAccent,
                    isPillStyle = isPillStyle,
                    compact = compact && !isPillStyle,
                    colorMode = colorMode,
                    onContentColor = joinedContentColor ?: tintOnColor,
                    joined = joined,
                    onPlayPause = onPlayPause,
                    onPlayPauseHaptic = triggerTapHaptic,
                    onSkipPrevious = onSkipPrevious,
                    onSkipNext = onSkipNext,
                    chaptersAvailable = chapters.isNotEmpty() && uiState.currentTrackId?.startsWith("abs:") == true,
                    onOpenChapters = { showChapters = true },
                    onGestureHintDismissed = onGestureHintDismissed,
                )
            }
        }

        if (fabAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .alpha(fabAlpha),
                contentAlignment = Alignment.Center,
            ) {
                DockedMiniPlayerFab(
                    isDocked = docked,
                    isPlaying = uiState.isPlaying,
                    onTogglePlayPause = {
                        triggerTapHaptic()
                        onGestureHintDismissed()
                        onPlayPause()
                    },
                    onExpand = {
                        triggerDockHaptic()
                        onGestureHintDismissed()
                        onDockedChange(false)
                    },
                    onOpenFullScreen = {
                        onGestureHintDismissed()
                        onOpenFullScreen()
                    },
                    expandDescription = expandDescription,
                    playPauseDescription = if (uiState.isPlaying) pauseDescription else playDescription,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

    }
    if (showChapters) {
        ModalBottomSheet(onDismissRequest = { showChapters = false }) {
            Text(
                stringResource(R.string.player_chapters),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
            androidx.compose.foundation.lazy.LazyColumn(modifier = Modifier.height(420.dp)) {
                items(chapters.size) { index ->
                    val chapter = chapters[index]
                    TextButton(onClick = {
                        onChapterSelected(chapter)
                        showChapters = false
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text(chapter.title.ifBlank { "${index + 1}" })
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandedMiniPlayerContent(
    uiState: PlaybackUiState,
    accent: Color,
    progress: Float,
    progressAccent: Color,
    isPillStyle: Boolean,
    compact: Boolean,
    colorMode: PlayerColorMode,
    onContentColor: Color,
    joined: Boolean,
    onPlayPause: () -> Unit,
    onPlayPauseHaptic: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    chaptersAvailable: Boolean,
    onOpenChapters: () -> Unit,
    onGestureHintDismissed: () -> Unit,
) {
    val isDarkTheme = LocalSoundnavColors.current.isDark
    val useTintedShell = joined || isPillStyle || colorMode == PlayerColorMode.SOLID
    val showCoverBackdrop = !useTintedShell
    val accentLuma = accent.luminance()
    val extraScrimAlpha = when {
        accentLuma > 0.75f -> 0.16f
        accentLuma > 0.55f -> 0.1f
        else -> 0f
    }
    val overlayColor = when {
        useTintedShell -> Color.Transparent
        isDarkTheme -> Color(0xDB141217).copy(alpha = (0.86f + extraScrimAlpha).coerceAtMost(0.95f))
        else -> Color(0xD9F7F6F9).copy(alpha = (0.85f + extraScrimAlpha).coerceAtMost(0.95f))
    }
    val accentWash = when {
        useTintedShell -> Color.Transparent
        isDarkTheme -> accent.copy(alpha = 0.18f)
        else -> lerp(accent, Color.White, 0.7f).copy(alpha = 0.56f)
    }
    val primaryContent = if (useTintedShell) {
        onContentColor
    } else if (isDarkTheme) {
        Color.White
    } else {
        Color(0xFF171419)
    }
    val secondaryContent = primaryContent.copy(alpha = if (useTintedShell) 0.84f else 0.72f)
    val playButtonBackground = if (useTintedShell) {
        onContentColor.copy(alpha = 0.2f)
    } else if (isDarkTheme) {
        Color.White
    } else {
        Color(0xFF171419)
    }
    val playButtonContent = if (useTintedShell) {
        onContentColor
    } else if (isDarkTheme) {
        Color(0xFF171419)
    } else {
        Color.White
    }
    val playButtonStyle = LocalMiniPlayerPlayButtonStyle.current
    val playButtonShape: Shape = when (playButtonStyle) {
        MiniPlayerPlayButtonStyle.SQUARE -> RoundedCornerShape(SoundnavRadii.Sm)
        MiniPlayerPlayButtonStyle.ROUND -> CircleShape
        MiniPlayerPlayButtonStyle.TRANSPARENT -> CircleShape
    }
    val playButtonFill = when (playButtonStyle) {
        MiniPlayerPlayButtonStyle.TRANSPARENT -> Color.Transparent
        else -> playButtonBackground
    }
    val playButtonIconTint = when (playButtonStyle) {
        MiniPlayerPlayButtonStyle.TRANSPARENT -> primaryContent
        else -> playButtonContent
    }
    val progressFill = if (useTintedShell) onContentColor else progressAccent
    val progressTrack = if (useTintedShell) {
        onContentColor.copy(alpha = 0.26f)
    } else if (isDarkTheme) {
        Color.Black.copy(alpha = 0.35f)
    } else {
        Color.Black.copy(alpha = 0.12f)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (showCoverBackdrop) {
            AsyncImage(
                model = uiState.artworkUri,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(28.dp),
                contentScale = ContentScale.Crop,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(overlayColor),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(accentWash),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SoundnavSpacing.Sm, vertical = SoundnavSpacing.Xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AsyncImage(
                model = uiState.artworkUri,
                contentDescription = uiState.title,
                modifier = Modifier
                    .size(if (compact) 40.dp else 44.dp)
                    .clip(if (isPillStyle) CircleShape else RoundedCornerShape(SoundnavRadii.Sm)),
                contentScale = ContentScale.Crop,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    // Compact bar: title and artist share one line, like a streaming-app mini player.
                    text = if (compact && uiState.artist.isNotBlank()) {
                        "${uiState.title} • ${uiState.artist}"
                    } else {
                        uiState.title
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .basicMarquee(repeatDelayMillis = 1_500),
                    style = if (compact) {
                        MaterialTheme.typography.bodyMedium
                    } else {
                        MaterialTheme.typography.bodyLarge
                    },
                    color = primaryContent,
                    maxLines = 1,
                )
                if (!compact) {
                    Text(
                        text = uiState.artist,
                        style = MaterialTheme.typography.labelMedium,
                        color = secondaryContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!isPillStyle) {
                    val outputTint = if (joined) secondaryContent else uiState.audioOutputKind.displayTint(
                        lightContent = isDarkTheme,
                        isCastConnected = uiState.isCastConnected,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = uiState.audioOutputKind.displayIcon(
                                isCastConnected = uiState.isCastConnected,
                            ),
                            contentDescription = null,
                            tint = outputTint,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = audioOutputDisplayLabel(
                                kind = uiState.audioOutputKind,
                                deviceLabel = uiState.audioOutputLabel,
                                localDeviceLabel = stringResource(R.string.player_local_device),
                                isCastConnected = uiState.isCastConnected,
                                castDeviceName = uiState.castDeviceName,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = outputTint,
                            modifier = Modifier.padding(start = 4.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (chaptersAvailable) {
                    IconButton(onClick = onOpenChapters, modifier = Modifier.size(SoundnavIconSize.Touch)) {
                        Icon(
                            Icons.Default.AutoStories,
                            contentDescription = stringResource(R.string.player_chapters),
                            tint = primaryContent,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                IconButton(onClick = onSkipPrevious, modifier = Modifier.size(SoundnavIconSize.Touch)) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = stringResource(R.string.player_skip_previous),
                        tint = primaryContent,
                        modifier = Modifier.size(24.dp),
                    )
                }
                IconButton(
                    onClick = {
                        onGestureHintDismissed()
                        onPlayPauseHaptic()
                        onPlayPause()
                    },
                    modifier = Modifier
                        .size(SoundnavIconSize.Touch)
                        .clip(playButtonShape)
                        .background(playButtonFill),
                ) {
                    Icon(
                        imageVector = if (uiState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (uiState.isPlaying) {
                            stringResource(R.string.common_pause)
                        } else {
                            stringResource(R.string.common_play)
                        },
                        tint = playButtonIconTint,
                        modifier = Modifier.size(28.dp),
                    )
                }
                IconButton(onClick = onSkipNext, modifier = Modifier.size(SoundnavIconSize.Touch)) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = stringResource(R.string.player_skip_next),
                        tint = primaryContent,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(2.dp)
                .background(progressTrack),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progress)
                    .background(progressFill),
            )
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun DockedMiniPlayerFab(
    isDocked: Boolean,
    isPlaying: Boolean,
    onTogglePlayPause: () -> Unit,
    onExpand: () -> Unit,
    onOpenFullScreen: () -> Unit,
    expandDescription: String,
    playPauseDescription: String,
    modifier: Modifier = Modifier,
) {
    val swipeExpandThresholdPx = with(LocalDensity.current) { 44.dp.toPx() }
    var dragAccumulated by remember { mutableFloatStateOf(0f) }
    Box(
        modifier = modifier
            .pointerInput(isDocked) {
                if (!isDocked) return@pointerInput
                detectHorizontalDragGestures(
                    onDragCancel = { dragAccumulated = 0f },
                    onDragEnd = {
                        if (dragAccumulated >= swipeExpandThresholdPx) {
                            onExpand()
                        }
                        dragAccumulated = 0f
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        if (dragAmount > 0f) {
                            dragAccumulated += dragAmount
                        }
                    },
                )
            },
        ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(SoundnavPurple)
                .combinedClickable(
                    onClick = onTogglePlayPause,
                    onLongClick = onOpenFullScreen,
                )
                .semantics {
                    contentDescription = "$playPauseDescription. $expandDescription"
                },
            contentAlignment = Alignment.Center,
        ) {
            if (isPlaying && LocalAnimationsEnabled.current) {
                PlayingCurvedWaveBackground(
                    color = OnSoundnavPurple.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = null,
                tint = OnSoundnavPurple,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

@Composable
private fun PlayingCurvedWaveBackground(
    color: Color,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "dockedFabWaves")
    val waveTween = motionTween<Float>(durationMillis = 2200, easing = LinearEasing)
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = waveTween,
        ),
        label = "wavePhase",
    )

    Canvas(modifier = modifier) {
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        val midY = size.height / 2f
        val amplitude = size.height * 0.14f
        val waveLength = size.width / 1.6f

        repeat(3) { index ->
            val path = Path()
            val phaseOffset = phase + index * 0.9f
            val yOffset = (index - 1) * 3.dp.toPx()
            var started = false
            var x = 0f
            while (x <= size.width) {
                val radians = (x / waveLength) * (PI * 2).toFloat() + phaseOffset
                val y = midY + yOffset + sin(radians) * amplitude
                if (!started) {
                    path.moveTo(x, y)
                    started = true
                } else {
                    path.lineTo(x, y)
                }
                x += 4f
            }
            drawPath(
                path = path,
                color = color.copy(alpha = color.alpha * (1f - index * 0.2f)),
                style = stroke,
            )
        }
    }
}

private fun extractAccent(bitmap: Bitmap): Color {
    val palette = Palette.from(bitmap).clearFilters().generate()
    val swatch = palette.vibrantSwatch
        ?: palette.lightVibrantSwatch
        ?: palette.mutedSwatch
        ?: palette.dominantSwatch
        ?: return Color(0xFF3A3A3A)
    return Color(swatch.rgb)
}

package se.soundnav.app.ui.player

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Forward30
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Replay30
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import androidx.palette.graphics.Palette
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import se.soundnav.app.R
import se.soundnav.app.data.audiobookshelf.AbsBookmark
import se.soundnav.app.data.audiobookshelf.AbsChapter
import se.soundnav.app.data.local.PlayerBackdrop
import se.soundnav.app.data.local.PlayerColorMode
import se.soundnav.app.data.local.PlayerLayout
import se.soundnav.app.data.local.PlayerShortcut
import se.soundnav.app.ui.audiobooks.currentChapterAt
import se.soundnav.app.ui.common.LocalSoundnavHaptics
import se.soundnav.app.ui.theme.LocalAnimationsEnabled
import se.soundnav.app.ui.theme.LocalAppearanceOptions
import se.soundnav.app.ui.theme.DownloadedGreen
import se.soundnav.app.ui.theme.LocalFullPlayerColorMode
import se.soundnav.app.ui.theme.LocalFullPlayerLook
import se.soundnav.app.ui.theme.LocalFullPlayerSolidColor
import se.soundnav.app.ui.theme.LocalSoundnavColors
import se.soundnav.app.ui.theme.OnSoundnavPurple
import se.soundnav.app.ui.theme.PitchBlack
import se.soundnav.app.ui.theme.SoundnavPurple
import se.soundnav.app.ui.theme.SoundnavPurpleLight
import se.soundnav.app.ui.theme.palette
import androidx.compose.ui.graphics.Shape

private val PlayButtonColorDark = Color(0xFF171419)

private fun skipBackIcon(seconds: Int) = when (seconds) {
    30 -> Icons.Default.Replay30
    else -> Icons.Default.Replay10
}

private fun skipForwardIcon(seconds: Int) = when (seconds) {
    30 -> Icons.Default.Forward30
    else -> Icons.Default.Forward10
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundnavFullScreenPlayer(
    uiState: PlaybackUiState,
    isLiked: Boolean,
    isDownloaded: Boolean,
    downloadProgress: Float?,
    sleepTimerMinutes: Int?,
    chapters: List<AbsChapter> = emptyList(),
    bookPositionSeconds: Double? = null,
    bookmarks: List<AbsBookmark> = emptyList(),
    bookmarkNotes: Map<Long, String> = emptyMap(),
    skipIntervalSeconds: Int = 10,
    lyricsEnabled: Boolean = false,
    onFetchLyrics: suspend (
        trackId: String,
        artist: String,
        title: String,
        durationSeconds: Int?,
    ) -> String? = { _, _, _, _ -> null },
    onDismiss: () -> Unit,
    onPlayPause: () -> Unit,
    onSeek: (String, Long) -> Unit,
    onSeekRelative: (Long) -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onCyclePlaybackSpeed: () -> Unit,
    onPlayQueueIndex: (Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onClearUpcomingQueue: () -> Unit,
    onClearAllQueue: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleDownload: () -> Unit,
    canUndoSeek: Boolean = false,
    onUndoSeek: () -> Unit = {},
    onRestartBook: () -> Unit = {},
    onMarkBookUnfinished: () -> Unit = {},
    onSleepTimerSelect: (Int?) -> Unit,
    onChapterSelected: (AbsChapter) -> Unit = {},
    onSkipPreviousChapter: () -> Unit = {},
    onSkipNextChapter: () -> Unit = {},
    onAddBookmark: (String, String) -> Unit = { _, _ -> },
    onSaveBookmarkNote: (AbsBookmark, String) -> Unit = { _, _ -> },
    onDeleteBookmark: (AbsBookmark) -> Unit = {},
    onJumpToBookmark: (AbsBookmark) -> Unit = {},
    onArtistClick: (() -> Unit)? = null,
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    val haptics = LocalSoundnavHaptics.current
    var queueExpanded by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var showChaptersSheet by remember { mutableStateOf(false) }
    var showBookmarksSheet by remember { mutableStateOf(false) }
    var showBookmarkEditor by remember { mutableStateOf(false) }
    var editingBookmark by remember { mutableStateOf<AbsBookmark?>(null) }
    var bookmarkTitle by remember { mutableStateOf("") }
    var bookmarkNote by remember { mutableStateOf("") }
    var showLyricsSheet by remember { mutableStateOf(false) }
    var showClearUpcomingConfirm by remember { mutableStateOf(false) }
    var showClearAllConfirm by remember { mutableStateOf(false) }
    val queueListState = rememberLazyListState()
    val isAudiobook = uiState.currentTrackId?.startsWith("abs:") == true
    val appearance = LocalAppearanceOptions.current
    val shortcuts = appearance.playerShortcuts(isAudiobook)
    val animationsEnabled = LocalAnimationsEnabled.current
    val layout = if (isAudiobook) appearance.audiobookPlayerLayout else appearance.musicPlayerLayout
    val chapterFocus = isAudiobook && layout == PlayerLayout.CHAPTER_FOCUS
    val screenHeight = LocalConfiguration.current.screenHeightDp
    val scrollPlayer = LocalDensity.current.fontScale > 1.15f ||
        screenHeight < 680 || queueExpanded || layout == PlayerLayout.LARGE_ARTWORK
    val coverMaxWidth = (screenHeight * 0.6f).dp
    val chaptersAvailable = isAudiobook && chapters.isNotEmpty()
    val lyricsAvailable = lyricsEnabled &&
        !isAudiobook &&
        !uiState.currentTrackId.isNullOrBlank()
    val currentChapterIndex = remember(chapters, bookPositionSeconds) {
        currentChapterAt(chapters, bookPositionSeconds)?.first ?: -1
    }
    val canSkipPreviousChapter = chaptersAvailable && currentChapterIndex > 0
    val canSkipNextChapter = chaptersAvailable && currentChapterIndex in 0 until chapters.lastIndex
    val artistClickable = !isAudiobook &&
        !uiState.artistId.isNullOrBlank() &&
        uiState.artist.isNotBlank() &&
        onArtistClick != null

    LaunchedEffect(queueExpanded, uiState.currentQueueIndex, animationsEnabled) {
        if (queueExpanded && uiState.currentQueueIndex >= 0) {
            if (animationsEnabled) queueListState.animateScrollToItem(uiState.currentQueueIndex)
            else queueListState.scrollToItem(uiState.currentQueueIndex)
        }
    }

    val fallbackAccent = SoundnavPurple.copy(alpha = 0.35f)
    val colorMode = LocalFullPlayerColorMode.current
    val solidPalette = LocalFullPlayerSolidColor.current.palette()
    val needsCoverAccent = colorMode == PlayerColorMode.FROM_COVER ||
        appearance.backdrop == PlayerBackdrop.COVER_TINT
    var coverAccent by remember(uiState.artworkUri) { mutableStateOf(fallbackAccent) }
    LaunchedEffect(uiState.artworkUri, fallbackAccent, needsCoverAccent) {
        if (!needsCoverAccent) {
            coverAccent = fallbackAccent
            return@LaunchedEffect
        }
        val uri = uiState.artworkUri
        if (uri.isNullOrBlank()) {
            coverAccent = fallbackAccent
            return@LaunchedEffect
        }
        coverAccent = withContext(Dispatchers.IO) {
            runCatching {
                val loader = ImageLoader(context)
                val request = ImageRequest.Builder(context)
                    .data(uri)
                    .allowHardware(false)
                    .build()
                val result = loader.execute(request)
                val bitmap = (result as? SuccessResult)?.drawable
                    .let { it as? BitmapDrawable }
                    ?.bitmap
                    ?: return@runCatching fallbackAccent
                extractAccent(bitmap, fallbackAccent)
            }.getOrDefault(fallbackAccent)
        }
    }
    val tintColor = when (colorMode) {
        PlayerColorMode.FROM_COVER -> coverAccent
        PlayerColorMode.ACCENT -> SoundnavPurple
        PlayerColorMode.SOLID -> solidPalette.accent
    }
    val soundnavColors = LocalSoundnavColors.current
    val lookPreset = LocalFullPlayerLook.current
    val coverShape: Shape = when {
        lookPreset.isCircleCover -> CircleShape
        else -> RoundedCornerShape(lookPreset.coverCornerRadiusDp.dp)
    }
    val backdrop = when (appearance.backdrop) {
        PlayerBackdrop.PRESET -> if (colorMode == PlayerColorMode.SOLID) {
            PlayerBackdrop.SOLID
        } else {
            PlayerBackdrop.BLURRED_COVER
        }
        else -> appearance.backdrop
    }
    val backdropTint = if (backdrop == PlayerBackdrop.COVER_TINT) coverAccent else tintColor
    val accentLuma = backdropTint.luminance()
    val extraScrimAlpha = when {
        accentLuma > 0.75f -> 0.2f
        accentLuma > 0.55f -> 0.12f
        else -> 0f
    }
    val useSolidBackdrop = backdrop == PlayerBackdrop.SOLID
    val useSolidColor = useSolidBackdrop && colorMode == PlayerColorMode.SOLID
    val solidOnColor = if (appearance.highContrast) {
        if (tintColor.luminance() >= 0.179f) Color.Black else Color.White
    } else solidPalette.onAccent
    val primaryText = if (useSolidColor) {
        solidOnColor
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val secondaryText = if (useSolidColor) {
        if (appearance.highContrast) solidOnColor else solidOnColor.copy(alpha = 0.78f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val surfaceTintOverlay = if (useSolidBackdrop) {
        Color.Transparent
    } else {
        soundnavColors.fullPlayerBaseScrim.copy(
            alpha = (soundnavColors.fullPlayerBaseScrim.alpha + extraScrimAlpha + lookPreset.baseScrimBoost)
                .coerceIn(0.35f, 0.97f),
        )
    }
    val accentWash = if (useSolidBackdrop) {
        Color.Transparent
    } else {
        backdropTint.copy(
            alpha = (soundnavColors.fullPlayerAccentScrim * lookPreset.accentScrimMultiplier)
                .coerceIn(0.04f, if (appearance.highContrast) 0.12f else 0.55f),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .background(if (useSolidColor) tintColor else PitchBlack),
    ) {
        if (backdrop == PlayerBackdrop.BLURRED_COVER) {
            AsyncImage(
                model = uiState.artworkUri,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(lookPreset.backdropBlurDp.dp),
                contentScale = ContentScale.Crop,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(surfaceTintOverlay),
            )
        }
        if (!useSolidBackdrop) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(accentWash),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .then(if (scrollPlayer) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(horizontal = 24.dp)
                .padding(top = 8.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PlayerHeader(
                playingFrom = uiState.playingFrom,
                onDismiss = onDismiss,
                showOverflowMenu = showOverflowMenu,
                onOverflowClick = { showOverflowMenu = true },
                onOverflowDismiss = { showOverflowMenu = false },
                isDownloaded = isDownloaded,
                downloadProgress = downloadProgress,
                canDownload = !uiState.currentTrackId.isNullOrBlank(),
                onToggleDownload = onToggleDownload,
                isAudiobook = isAudiobook,
                onRestartBook = onRestartBook,
                onMarkBookUnfinished = onMarkBookUnfinished,
                canUndoSeek = canUndoSeek,
                onUndoSeek = onUndoSeek,
            )

            Spacer(modifier = Modifier.height(20.dp))

            Box(
                modifier = Modifier.widthIn(max = coverMaxWidth).fillMaxWidth(
                    when {
                        chapterFocus -> 0.46f
                        queueExpanded -> 0.62f
                        layout == PlayerLayout.LARGE_ARTWORK -> 1f
                        else -> 0.88f
                    },
                ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .padding(12.dp)
                        .blur(32.dp)
                        .background(tintColor.copy(alpha = 0.45f), coverShape),
                )
                AsyncImage(
                    model = uiState.artworkUri,
                    contentDescription = uiState.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .shadow(
                            elevation = 24.dp,
                            shape = coverShape,
                            ambientColor = tintColor.copy(alpha = 0.6f),
                            spotColor = tintColor.copy(alpha = 0.8f),
                        )
                        .clip(coverShape),
                    contentScale = ContentScale.Crop,
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = uiState.title,
                style = MaterialTheme.typography.titleLarge,
                color = primaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            PlayerArtistSubtitle(
                artist = uiState.artist,
                isAudiobook = isAudiobook,
                artistClickable = artistClickable,
                subtitleColor = secondaryText,
                onArtistClick = onArtistClick,
            )

            Spacer(modifier = Modifier.height(20.dp))

            if (chapterFocus && chaptersAvailable) {
                val chapter = chapters.getOrNull(currentChapterIndex)
                val chapterTitle = chapter?.title?.takeIf { it.isNotBlank() } ?: if (chapter != null) {
                    stringResource(R.string.player_chapter_untitled, currentChapterIndex + 1)
                } else {
                    stringResource(R.string.player_chapters)
                }
                if (PlayerShortcut.CHAPTERS in shortcuts) {
                    TextButton(onClick = { showChaptersSheet = true }) {
                        Text(chapterTitle, style = MaterialTheme.typography.titleMedium, color = primaryText)
                    }
                } else {
                    Text(
                        text = chapterTitle,
                        modifier = Modifier.padding(vertical = 12.dp),
                        style = MaterialTheme.typography.titleMedium,
                        color = primaryText,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            key(uiState.currentTrackId) {
                PlayerSeekBar(
                    trackId = uiState.currentTrackId,
                    positionMs = uiState.positionMs,
                    durationMs = uiState.durationMs,
                    isAudiobook = isAudiobook,
                    emphasizeTime = chapterFocus,
                    textColor = secondaryText,
                    onSeek = onSeek,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            AnimatedVisibility(
                visible = queueExpanded && uiState.queue.isNotEmpty(),
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        val hasUpcoming = uiState.currentQueueIndex >= 0 &&
                            uiState.currentQueueIndex < uiState.queue.lastIndex
                        if (hasUpcoming) {
                            TextButton(onClick = { showClearUpcomingConfirm = true }) {
                                Text(
                                    stringResource(R.string.player_queue_clear_upcoming),
                                    color = secondaryText,
                                )
                            }
                        }
                        TextButton(onClick = { showClearAllConfirm = true }) {
                            Text(
                                stringResource(R.string.player_queue_clear_all),
                                color = secondaryText,
                            )
                        }
                    }
                    LazyColumn(
                        state = queueListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp),
                    ) {
                        itemsIndexed(uiState.queue, key = { index, track -> "${track.id}-$index" }) { index, track ->
                            val isCurrent = index == uiState.currentQueueIndex
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isCurrent) {
                                            SoundnavPurple.copy(alpha = 0.12f)
                                        } else {
                                            Color.Transparent
                                        },
                                    )
                                    .clickable { onPlayQueueIndex(index) }
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (isCurrent) SoundnavPurpleLight else primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (track.artist.isNotBlank()) {
                                        Text(
                                            text = track.artist,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isCurrent) {
                                                SoundnavPurpleLight.copy(alpha = 0.75f)
                                            } else {
                                                secondaryText
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (index > 0) {
                                    IconButton(
                                        onClick = { onMoveQueueItem(index, index - 1) },
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(
                                            Icons.Default.KeyboardArrowUp,
                                            contentDescription = stringResource(R.string.player_queue_move_up),
                                            tint = secondaryText,
                                        )
                                    }
                                }
                                if (index < uiState.queue.lastIndex) {
                                    IconButton(
                                        onClick = { onMoveQueueItem(index, index + 1) },
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(
                                            Icons.Default.KeyboardArrowDown,
                                            contentDescription = stringResource(R.string.player_queue_move_down),
                                            tint = secondaryText,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onRemoveQueueItem(index) },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = stringResource(R.string.player_queue_remove),
                                        tint = secondaryText,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = if (scrollPlayer) Modifier.height(12.dp) else Modifier.weight(1f))

            PlayerTransportRow(
                isPlaying = uiState.isPlaying,
                skipIntervalSeconds = if (isAudiobook) skipIntervalSeconds else 10,
                chaptersAvailable = chaptersAvailable,
                canSkipPreviousChapter = canSkipPreviousChapter,
                canSkipNextChapter = canSkipNextChapter,
                emphasizeSkip = chapterFocus,
                onSeekRelative = onSeekRelative,
                onSkipPrevious = onSkipPrevious,
                onSkipNext = onSkipNext,
                onSkipPreviousChapter = onSkipPreviousChapter,
                onSkipNextChapter = onSkipNextChapter,
                onPlayPause = {
                    haptics.perform(HapticFeedbackType.TextHandleMove)
                    onPlayPause()
                },
            )

            Spacer(modifier = if (scrollPlayer) Modifier.height(12.dp) else Modifier.weight(1f))

            PlayerUtilityRow(
                playbackSpeed = uiState.playbackSpeed,
                sleepTimerMinutes = sleepTimerMinutes,
                shuffleEnabled = uiState.shuffleEnabled,
                repeatMode = uiState.repeatMode,
                isAudiobook = isAudiobook,
                shortcuts = shortcuts,
                queueAvailable = uiState.queue.isNotEmpty(),
                queueExpanded = queueExpanded,
                chaptersAvailable = chaptersAvailable,
                lyricsAvailable = lyricsAvailable,
                onCyclePlaybackSpeed = onCyclePlaybackSpeed,
                onSleepClick = { showSleepTimerDialog = true },
                onToggleShuffle = onToggleShuffle,
                onCycleRepeat = onCycleRepeat,
                onToggleQueue = { queueExpanded = !queueExpanded },
                onChaptersClick = { showChaptersSheet = true },
                onBookmarksClick = { showBookmarksSheet = true },
                onLyricsClick = { showLyricsSheet = true },
            )

            Spacer(modifier = Modifier.height(20.dp))

            PlayerFooterRow(
                uiState = uiState,
                isLiked = isLiked,
                canLike = !uiState.currentTrackId.isNullOrBlank(),
                onToggleLike = onToggleLike,
            )
        }
    }

    if (showSleepTimerDialog) {
        PlayerSleepTimerDialog(
            selectedMinutes = sleepTimerMinutes,
            onDismiss = { showSleepTimerDialog = false },
            onSelect = { minutes ->
                onSleepTimerSelect(minutes)
                showSleepTimerDialog = false
            },
        )
    }

    if (showChaptersSheet && chaptersAvailable) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showChaptersSheet = false },
            sheetState = sheetState,
        ) {
            Text(
                text = stringResource(R.string.player_chapters),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .padding(bottom = 24.dp),
            ) {
                itemsIndexed(chapters, key = { index, chapter -> "$index-${chapter.title}" }) { index, chapter ->
                    val isCurrent = index == currentChapterIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onChapterSelected(chapter)
                                showChaptersSheet = false
                            }
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = formatChapterClock(chapter.startSeconds),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isCurrent) {
                                SoundnavPurpleLight
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.width(56.dp),
                        )
                        Text(
                            text = chapter.title.ifBlank {
                                stringResource(R.string.player_chapter_untitled, index + 1)
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isCurrent) {
                                SoundnavPurpleLight
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }

    if (showBookmarksSheet && isAudiobook) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showBookmarksSheet = false },
            sheetState = sheetState,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.player_bookmarks),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                TextButton(onClick = {
                    editingBookmark = null
                    bookmarkTitle = currentChapterAt(chapters, bookPositionSeconds)?.second?.title.orEmpty()
                    bookmarkNote = ""
                    showBookmarkEditor = true
                }) {
                    Icon(
                        imageVector = Icons.Default.Bookmark,
                        contentDescription = stringResource(R.string.player_add_bookmark),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.player_add_bookmark))
                }
            }
            if (bookmarks.isEmpty()) {
                Text(
                    text = stringResource(R.string.player_bookmarks_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .padding(bottom = 24.dp),
                ) {
                    itemsIndexed(
                        bookmarks,
                        key = { _, bookmark -> "${bookmark.libraryItemId}-${bookmark.timeSeconds}" },
                    ) { _, bookmark ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        onJumpToBookmark(bookmark)
                                        showBookmarksSheet = false
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = formatChapterClock(bookmark.timeSeconds),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(56.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = bookmark.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val note = bookmarkNotes[kotlin.math.round(bookmark.timeSeconds).toLong()]
                                    if (!note.isNullOrBlank()) {
                                        Text(note, style = MaterialTheme.typography.labelSmall, maxLines = 2)
                                    }
                                }
                            }
                            IconButton(onClick = {
                                editingBookmark = bookmark
                                bookmarkTitle = bookmark.title
                                bookmarkNote = bookmarkNotes[kotlin.math.round(bookmark.timeSeconds).toLong()].orEmpty()
                                showBookmarkEditor = true
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.player_edit_bookmark_note))
                            }
                            IconButton(onClick = { onDeleteBookmark(bookmark) }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.player_delete_bookmark),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBookmarkEditor) {
        AlertDialog(
            onDismissRequest = { showBookmarkEditor = false },
            title = { Text(stringResource(R.string.player_bookmark_note_title)) },
            text = {
                Column {
                    if (editingBookmark == null) {
                        OutlinedTextField(
                            value = bookmarkTitle,
                            onValueChange = { bookmarkTitle = it },
                            label = { Text(stringResource(R.string.player_bookmark_title)) },
                        )
                    }
                    OutlinedTextField(
                        value = bookmarkNote,
                        onValueChange = { bookmarkNote = it },
                        label = { Text(stringResource(R.string.player_bookmark_note)) },
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val editing = editingBookmark
                    if (editing == null) onAddBookmark(bookmarkTitle, bookmarkNote)
                    else onSaveBookmarkNote(editing, bookmarkNote)
                    showBookmarkEditor = false
                }) { Text(stringResource(R.string.common_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showBookmarkEditor = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    if (showLyricsSheet && lyricsAvailable) {
        PlayerLyricsSheet(
            trackId = uiState.currentTrackId.orEmpty(),
            artist = uiState.artist,
            title = uiState.title,
            durationSeconds = (uiState.durationMs / 1000L).toInt().takeIf { it > 0 },
            onFetchLyrics = onFetchLyrics,
            onDismiss = { showLyricsSheet = false },
        )
    }

    if (showClearUpcomingConfirm) {
        AlertDialog(
            onDismissRequest = { showClearUpcomingConfirm = false },
            title = { Text(stringResource(R.string.player_queue_clear_upcoming_title)) },
            text = { Text(stringResource(R.string.player_queue_clear_upcoming_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearUpcomingQueue()
                        showClearUpcomingConfirm = false
                    },
                ) {
                    Text(stringResource(R.string.player_queue_clear_upcoming))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearUpcomingConfirm = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    if (showClearAllConfirm) {
        AlertDialog(
            onDismissRequest = { showClearAllConfirm = false },
            title = { Text(stringResource(R.string.player_queue_clear_all_title)) },
            text = { Text(stringResource(R.string.player_queue_clear_all_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAllQueue()
                        showClearAllConfirm = false
                        queueExpanded = false
                    },
                ) {
                    Text(stringResource(R.string.player_queue_clear_all))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllConfirm = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

@Composable
private fun PlayerArtistSubtitle(
    artist: String,
    isAudiobook: Boolean,
    artistClickable: Boolean,
    subtitleColor: Color,
    onArtistClick: (() -> Unit)?,
) {
    val mediaType = stringResource(
        if (isAudiobook) {
            R.string.player_media_type_audiobook
        } else {
            R.string.player_media_type_song
        },
    )
    val subtitleStyle = MaterialTheme.typography.bodyMedium
    val openArtistDescription = stringResource(R.string.player_open_artist)

    if (artist.isBlank()) {
        Text(
            text = mediaType,
            style = subtitleStyle,
            color = subtitleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = artist,
            style = subtitleStyle,
            color = subtitleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = if (artistClickable && onArtistClick != null) {
                Modifier
                    .semantics { contentDescription = openArtistDescription }
                    .clickable(onClick = onArtistClick)
            } else {
                Modifier
            },
        )
        Text(
            text = " • $mediaType",
            style = subtitleStyle,
            color = subtitleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PlayerHeader(
    playingFrom: String,
    onDismiss: () -> Unit,
    showOverflowMenu: Boolean,
    onOverflowClick: () -> Unit,
    onOverflowDismiss: () -> Unit,
    isDownloaded: Boolean,
    downloadProgress: Float?,
    canDownload: Boolean,
    onToggleDownload: () -> Unit,
    isAudiobook: Boolean,
    onRestartBook: () -> Unit,
    onMarkBookUnfinished: () -> Unit,
    canUndoSeek: Boolean,
    onUndoSeek: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
    ) {
        PlayerCircleIconButton(
            onClick = onDismiss,
            modifier = Modifier.align(Alignment.CenterStart),
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = stringResource(R.string.player_minimize),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(28.dp),
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.56f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.player_playing_from),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Text(
                text = playingFrom.ifBlank { "Queue" },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }

        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Box {
                PlayerCircleIconButton(onClick = onOverflowClick) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.player_more_options),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp),
                    )
                }
                DropdownMenu(
                    expanded = showOverflowMenu,
                    onDismissRequest = onOverflowDismiss,
                ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(
                                if (isDownloaded) {
                                    R.string.item_action_remove_download
                                } else {
                                    R.string.item_action_download
                                },
                            ),
                        )
                    },
                    onClick = {
                        onOverflowDismiss()
                        onToggleDownload()
                    },
                    enabled = canDownload && downloadProgress == null,
                    leadingIcon = {
                        when {
                            downloadProgress != null -> {
                                CircularProgressIndicator(
                                    progress = { downloadProgress.coerceIn(0f, 1f) },
                                    modifier = Modifier.size(20.dp),
                                    color = SoundnavPurpleLight,
                                    strokeWidth = 2.dp,
                                )
                            }
                            isDownloaded -> {
                                Icon(
                                    Icons.Default.DownloadDone,
                                    contentDescription = null,
                                    tint = DownloadedGreen,
                                )
                            }
                            else -> {
                                Icon(Icons.Default.Download, contentDescription = null)
                            }
                        }
                    },
                )
                if (isAudiobook) {
                    if (canUndoSeek) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.player_seek_restore)) },
                            onClick = { onOverflowDismiss(); onUndoSeek() },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.player_restart_book)) },
                        onClick = { onOverflowDismiss(); onRestartBook() },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.abs_action_mark_unfinished)) },
                        onClick = { onOverflowDismiss(); onMarkBookUnfinished() },
                    )
                }
                }
            }
        }
    }
}

@Composable
private fun PlayerTransportRow(
    isPlaying: Boolean,
    skipIntervalSeconds: Int,
    chaptersAvailable: Boolean,
    canSkipPreviousChapter: Boolean,
    canSkipNextChapter: Boolean,
    emphasizeSkip: Boolean,
    onSeekRelative: (Long) -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPreviousChapter: () -> Unit,
    onSkipNextChapter: () -> Unit,
    onPlayPause: () -> Unit,
) {
    val skipIntervalMs = skipIntervalSeconds * 1_000L
    val skipBackDescription = stringResource(R.string.player_skip_back_seconds, skipIntervalSeconds)
    val skipForwardDescription = stringResource(R.string.player_skip_forward_seconds, skipIntervalSeconds)
    val playButtonTint = if (LocalSoundnavColors.current.isDark) {
        PlayButtonColorDark
    } else {
        Color.White
    }
    val skipButtonSize = if (emphasizeSkip) 56.dp else 48.dp
    val skipIconSize = if (emphasizeSkip) 38.dp else 30.dp
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButtonLite(onClick = { onSeekRelative(-skipIntervalMs) }, size = skipButtonSize) {
            Icon(
                imageVector = skipBackIcon(skipIntervalSeconds),
                contentDescription = skipBackDescription,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(skipIconSize),
            )
        }

        IconButtonLite(
            onClick = if (chaptersAvailable) onSkipPreviousChapter else onSkipPrevious,
            enabled = !chaptersAvailable || canSkipPreviousChapter,
        ) {
            Icon(
                imageVector = Icons.Default.SkipPrevious,
                contentDescription = stringResource(
                    if (chaptersAvailable) {
                        R.string.player_skip_previous_chapter
                    } else {
                        R.string.player_skip_previous
                    },
                ),
                tint = MaterialTheme.colorScheme.onSurface.copy(
                    alpha = if (!chaptersAvailable || canSkipPreviousChapter) 1f else 0.35f,
                ),
                modifier = Modifier.size(36.dp),
            )
        }

        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurface)
                .clickable(onClick = onPlayPause),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) {
                    stringResource(R.string.common_pause)
                } else {
                    stringResource(R.string.common_play)
                },
                tint = playButtonTint,
                modifier = Modifier.size(36.dp),
            )
        }

        IconButtonLite(
            onClick = if (chaptersAvailable) onSkipNextChapter else onSkipNext,
            enabled = !chaptersAvailable || canSkipNextChapter,
        ) {
            Icon(
                imageVector = Icons.Default.SkipNext,
                contentDescription = stringResource(
                    if (chaptersAvailable) {
                        R.string.player_skip_next_chapter
                    } else {
                        R.string.player_skip_next
                    },
                ),
                tint = MaterialTheme.colorScheme.onSurface.copy(
                    alpha = if (!chaptersAvailable || canSkipNextChapter) 1f else 0.35f,
                ),
                modifier = Modifier.size(36.dp),
            )
        }

        IconButtonLite(onClick = { onSeekRelative(skipIntervalMs) }, size = skipButtonSize) {
            Icon(
                imageVector = skipForwardIcon(skipIntervalSeconds),
                contentDescription = skipForwardDescription,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(skipIconSize),
            )
        }
    }
}

@Composable
private fun IconButtonLite(
    onClick: () -> Unit,
    enabled: Boolean = true,
    size: Dp = 48.dp,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun PlayerCircleIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun PlayerSeekBar(
    trackId: String?,
    positionMs: Long,
    durationMs: Long,
    isAudiobook: Boolean,
    emphasizeTime: Boolean,
    textColor: Color,
    onSeek: (String, Long) -> Unit,
) {
    var preview by remember { mutableStateOf<TimelineSeekPreview?>(null) }
    val interactionSource = remember { MutableInteractionSource() }
    val scope = rememberCoroutineScope()
    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Cancel) preview = null
        }
    }
    val displayedPositionMs = preview?.positionMs ?: positionMs
    val sliderPosition = (displayedPositionMs.toDouble() / durationMs.coerceAtLeast(1L)).toFloat()

    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = sliderPosition.coerceIn(0f, 1f),
            onValueChange = { preview = TimelineSeekPreview.at(trackId, durationMs, it) },
            onValueChangeFinished = {
                val selection = preview
                if (selection != null) scope.launch {
                    // Let a pending drag-cancel reset the preview before sending a seek.
                    yield()
                    if (preview === selection) {
                        preview = null
                        selection.release(trackId, durationMs)?.let { onSeek(selection.trackId, it) }
                    }
                }
            },
            enabled = trackId != null && durationMs > 0,
            interactionSource = interactionSource,
            modifier = Modifier.fillMaxWidth(),
            colors = SliderDefaults.colors(
                thumbColor = SoundnavPurple,
                activeTrackColor = SoundnavPurple,
                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f),
            ),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatPlaybackTime(displayedPositionMs), style = MaterialTheme.typography.labelMedium,
                color = textColor)
            if (isAudiobook) {
                // Reuse the time-label row: no extra height or movement underneath the finger.
                Text(stringResource(R.string.player_seek_preview),
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                        .alpha(if (preview != null) 1f else 0f)
                        .then(if (preview == null) Modifier.clearAndSetSemantics { } else Modifier),
                    style = MaterialTheme.typography.labelSmall,
                    color = textColor,
                    textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(formatRemainingTime(displayedPositionMs, durationMs),
                style = if (emphasizeTime) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelMedium,
                color = textColor)
        }
    }
}

internal val PlayerShortcut.icon: androidx.compose.ui.graphics.vector.ImageVector
    get() = when (this) {
        PlayerShortcut.SPEED -> Icons.Default.Speed
        PlayerShortcut.SLEEP -> Icons.Default.Timer
        PlayerShortcut.SHUFFLE -> Icons.Default.Shuffle
        PlayerShortcut.REPEAT -> Icons.Default.Repeat
        PlayerShortcut.CHAPTERS -> Icons.Default.AutoStories
        PlayerShortcut.BOOKMARKS -> Icons.Default.BookmarkBorder
        PlayerShortcut.LYRICS -> Icons.Default.Lyrics
        PlayerShortcut.QUEUE -> Icons.AutoMirrored.Filled.QueueMusic
    }

private data class PlayerUtilityAction(
    val label: String,
    val active: Boolean = false,
    val enabled: Boolean = true,
    val contentDescription: String = label,
    val onClick: () -> Unit,
)

@Composable
private fun PlayerUtilityRow(
    playbackSpeed: Float,
    sleepTimerMinutes: Int?,
    shuffleEnabled: Boolean,
    repeatMode: Int,
    isAudiobook: Boolean,
    shortcuts: List<PlayerShortcut>,
    queueAvailable: Boolean,
    queueExpanded: Boolean,
    chaptersAvailable: Boolean,
    lyricsAvailable: Boolean,
    onCyclePlaybackSpeed: () -> Unit,
    onSleepClick: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleQueue: () -> Unit,
    onChaptersClick: () -> Unit,
    onBookmarksClick: () -> Unit,
    onLyricsClick: () -> Unit,
) {
    var menuOpen by remember(isAudiobook) { mutableStateOf(false) }
    val available = PlayerShortcut.defaults(isAudiobook).filter {
        it != PlayerShortcut.LYRICS || lyricsAvailable
    }
    val action: @Composable (PlayerShortcut) -> PlayerUtilityAction = { shortcut ->
        val label = stringResource(shortcut.labelRes)
        when (shortcut) {
            PlayerShortcut.SPEED -> PlayerUtilityAction(
                formatPlaybackSpeed(playbackSpeed), active = playbackSpeed != 1f,
                contentDescription = label, onClick = onCyclePlaybackSpeed,
            )
            PlayerShortcut.SLEEP -> PlayerUtilityAction(label, sleepTimerMinutes != null, onClick = onSleepClick)
            PlayerShortcut.SHUFFLE -> PlayerUtilityAction(
                stringResource(if (shuffleEnabled) R.string.player_shuffle_on else R.string.player_shuffle_off),
                active = shuffleEnabled, contentDescription = label, onClick = onToggleShuffle,
            )
            PlayerShortcut.REPEAT -> PlayerUtilityAction(
                stringResource(
                    when (repeatMode) {
                        Player.REPEAT_MODE_ONE -> R.string.player_repeat_label_one
                        Player.REPEAT_MODE_ALL -> R.string.player_repeat_label_all
                        else -> R.string.player_repeat_label_off
                    },
                ),
                active = repeatMode != Player.REPEAT_MODE_OFF,
                contentDescription = stringResource(
                    when (repeatMode) {
                        Player.REPEAT_MODE_ONE -> R.string.player_repeat_one
                        Player.REPEAT_MODE_ALL -> R.string.player_repeat_all
                        else -> R.string.player_repeat_off
                    },
                ),
                onClick = onCycleRepeat,
            )
            PlayerShortcut.CHAPTERS -> PlayerUtilityAction(label, enabled = chaptersAvailable, onClick = onChaptersClick)
            PlayerShortcut.BOOKMARKS -> PlayerUtilityAction(label, onClick = onBookmarksClick)
            PlayerShortcut.LYRICS -> PlayerUtilityAction(label, onClick = onLyricsClick)
            PlayerShortcut.QUEUE -> PlayerUtilityAction(
                label, active = queueExpanded, enabled = queueAvailable, onClick = onToggleQueue,
            )
        }
    }
    val visible = shortcuts.filter { it in available }
    val overflow = available - visible.toSet()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        visible.forEach { shortcut ->
            val item = action(shortcut)
            PlayerUtilityButton(
                icon = if (shortcut == PlayerShortcut.REPEAT && repeatMode == Player.REPEAT_MODE_ONE) {
                    Icons.Default.RepeatOne
                } else shortcut.icon,
                label = item.label,
                active = item.active,
                enabled = item.enabled,
                contentDescription = item.contentDescription,
                onClick = item.onClick,
                modifier = Modifier.weight(1f),
            )
        }
        if (overflow.isNotEmpty()) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                PlayerUtilityButton(
                    icon = Icons.Default.MoreVert,
                    label = stringResource(R.string.appearance_shortcut_more),
                    active = false,
                    onClick = { menuOpen = true },
                )
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    overflow.forEach { shortcut ->
                        val item = action(shortcut)
                        DropdownMenuItem(
                            text = { Text(stringResource(shortcut.labelRes)) },
                            leadingIcon = { Icon(shortcut.icon, contentDescription = null) },
                            enabled = item.enabled,
                            onClick = {
                                menuOpen = false
                                item.onClick()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerUtilityButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String = label,
) {
    Column(
        modifier = modifier
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) SoundnavPurpleLight else MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 0.9f else 0.35f),
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = if (active) SoundnavPurpleLight else MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 0.85f else 0.35f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PlayerFooterRow(
    uiState: PlaybackUiState,
    isLiked: Boolean,
    canLike: Boolean,
    onToggleLike: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = uiState.audioOutputKind.displayIcon(
                isCastConnected = uiState.isCastConnected,
            ),
            contentDescription = stringResource(R.string.player_local_device),
            tint = if (uiState.isCastConnected) CastOutputColor else SoundnavPurpleLight,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = audioOutputDisplayLabel(
                kind = uiState.audioOutputKind,
                deviceLabel = uiState.audioOutputLabel,
                localDeviceLabel = stringResource(R.string.player_local_device),
                isCastConnected = uiState.isCastConnected,
                castDeviceName = uiState.castDeviceName,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = if (uiState.isCastConnected) CastOutputColor else SoundnavPurpleLight,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        SoundnavCastButton(size = 40.dp)
        Spacer(modifier = Modifier.width(4.dp))
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(enabled = canLike, onClick = onToggleLike),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = isLiked,
                transitionSpec = {
                    (fadeIn(tween(150)) +
                        scaleIn(initialScale = 0.8f, animationSpec = tween(150))) togetherWith
                        (fadeOut(tween(100)) +
                            scaleOut(targetScale = 0.8f, animationSpec = tween(100)))
                },
                label = "likeIcon",
            ) { liked ->
                Icon(
                    imageVector = if (liked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = stringResource(
                        if (liked) R.string.item_action_unlike else R.string.item_action_like,
                    ),
                    tint = if (liked) SoundnavPurpleLight else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerLyricsSheet(
    trackId: String,
    artist: String,
    title: String,
    durationSeconds: Int?,
    onFetchLyrics: suspend (
        trackId: String,
        artist: String,
        title: String,
        durationSeconds: Int?,
    ) -> String?,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isLoading by remember(trackId) { mutableStateOf(true) }
    var lyricsText by remember(trackId) { mutableStateOf<String?>(null) }
    var loadFailed by remember(trackId) { mutableStateOf(false) }

    LaunchedEffect(trackId, artist, title, durationSeconds) {
        isLoading = true
        loadFailed = false
        lyricsText = null
        val result = runCatching {
            onFetchLyrics(trackId, artist, title, durationSeconds)
        }
        lyricsText = result.getOrNull()?.takeIf { it.isNotBlank() }
        loadFailed = result.isFailure || lyricsText.isNullOrBlank()
        isLoading = false
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Text(
            text = stringResource(R.string.player_lyrics),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )
        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = SoundnavPurpleLight)
                }
            }
            loadFailed || lyricsText.isNullOrBlank() -> {
                Text(
                    text = stringResource(R.string.player_lyrics_unavailable),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 24.dp),
                )
            }
            else -> {
                Text(
                    text = lyricsText.orEmpty(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 480.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 28.dp),
                )
            }
        }
    }
}

@Composable
private fun PlayerSleepTimerDialog(
    selectedMinutes: Int?,
    onDismiss: () -> Unit,
    onSelect: (Int?) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_sleep_timer)) },
        text = {
            Column {
                SleepTimerOption(
                    label = stringResource(R.string.settings_sleep_timer_off),
                    selected = selectedMinutes == null,
                    onClick = { onSelect(null) },
                )
                listOf(15, 30, 45, 60).forEach { minutes ->
                    SleepTimerOption(
                        label = stringResource(R.string.settings_sleep_timer_duration, minutes),
                        selected = selectedMinutes == minutes,
                        onClick = { onSelect(minutes) },
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel))
            }
        },
    )
}

@Composable
private fun SleepTimerOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(
                selectedColor = SoundnavPurpleLight,
                unselectedColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
            ),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

private fun formatPlaybackTime(durationMs: Long): String {
    if (durationMs <= 0L) return "0:00"
    val totalSeconds = durationMs / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

private fun formatChapterClock(startSeconds: Double): String {
    return formatPlaybackTime((startSeconds.coerceAtLeast(0.0) * 1000.0).toLong())
}

private fun formatRemainingTime(positionMs: Long, durationMs: Long): String {
    val remaining = (durationMs - positionMs).coerceAtLeast(0L)
    return "-${formatPlaybackTime(remaining)}"
}

private fun formatPlaybackSpeed(speed: Float): String {
    val normalized = ((speed * 100).toInt()) / 100f
    val numeric = if (normalized == normalized.toLong().toFloat()) {
        normalized.toLong().toString()
    } else {
        "%.2f".format(normalized).trimEnd('0').trimEnd('.')
    }
    return "${numeric}x"
}

private fun extractAccent(bitmap: Bitmap, fallback: Color): Color {
    val palette = Palette.from(bitmap).clearFilters().generate()
    val swatch = palette.vibrantSwatch
        ?: palette.lightVibrantSwatch
        ?: palette.mutedSwatch
        ?: palette.dominantSwatch
        ?: return fallback
    return Color(swatch.rgb)
}

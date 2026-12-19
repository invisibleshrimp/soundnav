package se.soundnav.app.ui.common

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import se.soundnav.app.R
import se.soundnav.app.data.audiobookshelf.AbsBook
import se.soundnav.app.data.audiobookshelf.AbsCollection
import se.soundnav.app.data.audiobookshelf.AbsSeries
import se.soundnav.app.data.network.model.Album
import se.soundnav.app.data.network.model.Artist
import se.soundnav.app.data.network.model.Playlist
import se.soundnav.app.data.network.model.Song
import se.soundnav.app.data.local.MenuIconColor
import se.soundnav.app.data.local.MenuIconShape
import se.soundnav.app.ui.theme.DownloadedGreen
import se.soundnav.app.ui.theme.LocalAppearanceOptions
import se.soundnav.app.ui.theme.OnSoundnavPurple
import se.soundnav.app.ui.theme.SoundnavPurple
import se.soundnav.app.ui.theme.SoundnavPurpleLight
import se.soundnav.app.ui.theme.TextSecondary

sealed interface OverflowTarget {
    val title: String

    data class SongItem(
        val song: Song,
        val onRemoveFromPlaylist: (() -> Unit)? = null,
    ) : OverflowTarget {
        override val title: String get() = song.displayTitle
    }

    data class PlaylistItem(val playlist: Playlist) : OverflowTarget {
        override val title: String get() = playlist.name
    }

    data class AlbumItem(val album: Album) : OverflowTarget {
        override val title: String get() = album.displayTitle
    }

    data class ArtistItem(val artist: Artist) : OverflowTarget {
        override val title: String get() = artist.name
    }

    data class AbsBookItem(
        val book: AbsBook,
        /** When opened from a series detail screen, enables editing this book's series number. */
        val seriesId: String? = null,
        val seriesName: String? = null,
        /** When opened from a collection detail screen, enables remove-from-collection. */
        val collectionId: String? = null,
        val collectionName: String? = null,
    ) : OverflowTarget {
        override val title: String get() = book.title
    }

    data class AbsSeriesItem(val series: AbsSeries) : OverflowTarget {
        override val title: String get() = series.name
    }

    data class AbsCollectionItem(val collection: AbsCollection) : OverflowTarget {
        override val title: String get() = collection.name
    }
}

data class ItemAction(
    val label: String,
    val icon: ImageVector,
    val subtitle: String? = null,
    val highlighted: Boolean = false,
    val destructive: Boolean = false,
    val successIcon: ImageVector = Icons.Default.CheckCircle,
    val successTint: Color = DownloadedGreen,
    /** When true, runs [onClickAsync], animates the row icon, then dismisses the sheet. */
    val animateSuccess: Boolean = false,
    val onClick: () -> Unit = {},
    val onClickAsync: (suspend () -> Unit)? = null,
    val onError: (Exception) -> Unit = {},
)

@Composable
fun ItemOverflowButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.size(36.dp),
    ) {
        Icon(
            imageVector = Icons.Default.MoreVert,
            contentDescription = contentDescription
                ?: stringResource(R.string.item_actions_menu),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
fun ItemActionsSheet(
    title: String,
    actions: List<ItemAction>,
    bottomBarVisible: Boolean,
    onDismiss: () -> Unit,
) {
    var confirmingIndex by remember { mutableIntStateOf(-1) }
    var isProcessing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(confirmingIndex) {
        if (confirmingIndex >= 0) {
            delay(450)
            onDismiss()
        }
    }

    BottomMenuSheet(
        onDismiss = onDismiss,
        bottomBarVisible = bottomBarVisible,
        title = title,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = BottomMenuSheetContentHorizontalPadding,
                    vertical = BottomMenuSheetContentVerticalPadding,
                ),
        ) {
            actions.forEachIndexed { index, action ->
                ItemActionRow(
                    icon = action.icon,
                    label = action.label,
                    subtitle = action.subtitle,
                    highlighted = action.highlighted,
                    destructive = action.destructive,
                    showSuccess = confirmingIndex == index,
                    successIcon = action.successIcon,
                    successTint = action.successTint,
                    enabled = !isProcessing && confirmingIndex < 0,
                    firstInList = index == 0,
                    onClick = {
                        if (action.animateSuccess && action.onClickAsync != null) {
                            isProcessing = true
                            scope.launch {
                                try {
                                    action.onClickAsync.invoke()
                                    confirmingIndex = index
                                } catch (e: Exception) {
                                    action.onError(e)
                                } finally {
                                    isProcessing = false
                                }
                            }
                        } else {
                            action.onClick()
                            onDismiss()
                        }
                    },
                )
            }
        }
    }
}

@Composable
fun PlaylistPickerSheet(
    playlists: List<Playlist>,
    isLoading: Boolean,
    bottomBarVisible: Boolean,
    onDismiss: () -> Unit,
    onPlaylistChosen: (Playlist) -> Unit,
    onCreatePlaylist: (() -> Unit)? = null,
) {
    BottomMenuSheet(
        onDismiss = onDismiss,
        bottomBarVisible = bottomBarVisible,
        title = stringResource(R.string.item_action_add_to_playlist),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = BottomMenuSheetContentHorizontalPadding,
                    vertical = BottomMenuSheetContentVerticalPadding,
                )
                .verticalScroll(rememberScrollState()),
        ) {
            when {
                isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(24.dp),
                        color = SoundnavPurpleLight,
                    )
                }
                playlists.isEmpty() && onCreatePlaylist == null -> {
                    Text(
                        text = stringResource(R.string.item_action_no_playlists),
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                    )
                }
                else -> {
                    onCreatePlaylist?.let { createPlaylist ->
                        ItemActionRow(
                            icon = Icons.Default.Add,
                            label = stringResource(R.string.item_action_create_playlist),
                            subtitle = stringResource(R.string.item_action_create_playlist_hint),
                            firstInList = true,
                            onClick = {
                                createPlaylist()
                                onDismiss()
                            },
                        )
                    }
                    playlists.forEachIndexed { index, playlist ->
                        ItemActionRow(
                            icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                            label = playlist.name,
                            firstInList = index == 0 && onCreatePlaylist == null,
                            subtitle = stringResource(
                                R.string.playlist_song_count,
                                playlist.songCount,
                            ),
                            onClick = {
                                onPlaylistChosen(playlist)
                                onDismiss()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AnimatedActionIcon(
    showSuccess: Boolean,
    icon: ImageVector,
    successIcon: ImageVector,
    iconTint: Color,
    successTint: Color = DownloadedGreen,
    modifier: Modifier = Modifier,
    size: Dp = BottomMenuActionRowIconSize,
) {
    AnimatedContent(
        targetState = showSuccess,
        transitionSpec = {
            (fadeIn(tween(150)) + scaleIn(initialScale = 0.8f, animationSpec = tween(150))) togetherWith
                (fadeOut(tween(100)) + scaleOut(targetScale = 0.8f, animationSpec = tween(100)))
        },
        label = "actionIcon",
        modifier = modifier,
    ) { success ->
        Icon(
            imageVector = if (success) successIcon else icon,
            contentDescription = null,
            tint = if (success) successTint else iconTint,
            modifier = Modifier.size(size),
        )
    }
}

/** Hues used by [MenuIconColor.COLORFUL]; each action keeps the same hue via its label. */
private val ColorfulMenuIconHues = listOf(
    Color(0xFF7E8CF0),
    Color(0xFFE5739A),
    Color(0xFF4DB6AC),
    Color(0xFFF0A453),
    Color(0xFF9C7BE0),
    Color(0xFF5DA9E9),
    Color(0xFF8BC34A),
    Color(0xFFE57C5B),
)

@Composable
fun BottomMenuActionIconBox(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    destructive: Boolean = false,
    showSuccess: Boolean = false,
    successIcon: ImageVector = Icons.Default.CheckCircle,
    successTint: Color = DownloadedGreen,
    colorKey: String? = null,
) {
    val appearance = LocalAppearanceOptions.current
    val size = appearance.menuIconSize
    val accent = SoundnavPurple
    val hue = ColorfulMenuIconHues[((colorKey ?: icon.name).hashCode() and Int.MAX_VALUE) % ColorfulMenuIconHues.size]
    val (containerColor, iconTint) = when {
        destructive -> MaterialTheme.colorScheme.error.copy(alpha = 0.15f) to MaterialTheme.colorScheme.error
        highlighted -> OnSoundnavPurple to SoundnavPurple
        else -> when (appearance.menuIconColor) {
            MenuIconColor.MUTED -> BottomMenuActionIconContainerMuted to MaterialTheme.colorScheme.onSurface
            MenuIconColor.ACCENT_TINT -> accent.copy(alpha = 0.18f) to accent
            MenuIconColor.ACCENT -> accent to OnSoundnavPurple
            MenuIconColor.COLORFUL -> hue.copy(alpha = 0.2f) to hue
        }
    }
    val shape = when (appearance.menuIconShape) {
        MenuIconShape.ROUNDED, MenuIconShape.NONE -> RoundedCornerShape(BottomMenuActionIconContainerRadius * size.boxDp / 48)
        MenuIconShape.CIRCLE -> CircleShape
        MenuIconShape.SQUARE -> RoundedCornerShape(4.dp)
    }
    val bareIcon = appearance.menuIconShape == MenuIconShape.NONE
    // A bare icon on a solid accent box would be invisible, so it takes the box colour instead.
    val tint = if (bareIcon && !destructive && !highlighted && appearance.menuIconColor == MenuIconColor.ACCENT) {
        accent
    } else {
        iconTint
    }
    Box(
        modifier = modifier
            .size(if (bareIcon) size.iconDp.dp + 8.dp else size.boxDp.dp)
            .clip(shape)
            .then(if (bareIcon) Modifier else Modifier.background(containerColor)),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedActionIcon(
            showSuccess = showSuccess,
            icon = icon,
            successIcon = successIcon,
            iconTint = tint,
            successTint = successTint,
            size = size.iconDp.dp,
        )
    }
}

@Composable
fun ItemActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    destructive: Boolean = false,
    subtitle: String? = null,
    highlighted: Boolean = false,
    showSuccess: Boolean = false,
    successIcon: ImageVector = Icons.Default.CheckCircle,
    successTint: Color = DownloadedGreen,
    enabled: Boolean = true,
    /** The first row in a menu gets no divider above it when menu dividers are on. */
    firstInList: Boolean = false,
) {
    val textColor = if (destructive) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val appearance = LocalAppearanceOptions.current
    if (appearance.menuDividers && !firstInList) {
        HorizontalDivider(color = BottomMenuSheetDividerColor)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (enabled) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(
                horizontal = BottomMenuActionRowHorizontalPadding,
                vertical = appearance.menuRowSpacing.verticalDp.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BottomMenuActionRowIconSpacing),
    ) {
        BottomMenuActionIconBox(
            icon = icon,
            highlighted = highlighted,
            destructive = destructive,
            showSuccess = showSuccess,
            successIcon = successIcon,
            successTint = successTint,
            colorKey = label,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank() && appearance.menuShowSubtitles) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun OfflineDownloadedIcon(
    modifier: Modifier = Modifier,
) {
    Icon(
        imageVector = Icons.Default.DownloadDone,
        contentDescription = stringResource(R.string.item_downloaded),
        tint = DownloadedGreen,
        modifier = modifier.size(18.dp),
    )
}

/**
 * Shows download progress while active, otherwise the downloaded check icon.
 */
@Composable
fun OfflineStatusIndicator(
    downloaded: Boolean,
    progress: Float?,
    modifier: Modifier = Modifier,
) {
    when {
        progress != null -> {
            CircularProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = modifier.size(18.dp),
                color = SoundnavPurpleLight,
                trackColor = SoundnavPurpleLight.copy(alpha = 0.2f),
                strokeWidth = 2.dp,
            )
        }
        downloaded -> OfflineDownloadedIcon(modifier = modifier)
    }
}

object ItemActionIcons {
    val AddToQueue = Icons.AutoMirrored.Filled.QueueMusic
    val AddToPlaylist = Icons.AutoMirrored.Filled.PlaylistAdd
    val RemoveFromPlaylist = Icons.Default.RemoveCircleOutline
    val Like = Icons.Default.FavoriteBorder
    val Unlike = Icons.Default.Favorite
    val Download = Icons.Default.Download
    val RemoveDownload = Icons.Default.DownloadDone
    val Info = Icons.Default.Info
    val Edit = Icons.Default.Edit
    val Delete = Icons.Default.Delete
    val MarkFinished = Icons.Default.CheckCircle
    val MarkUnfinished = Icons.Default.Replay
    val Export = Icons.Default.Upload
    val InstantMix = Icons.Default.AutoAwesome
    val Rate = Icons.Default.StarBorder
}

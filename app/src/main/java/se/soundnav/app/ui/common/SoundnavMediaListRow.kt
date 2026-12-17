package se.soundnav.app.ui.common

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import se.soundnav.app.ui.theme.SoundnavPurple
import se.soundnav.app.ui.theme.SoundnavPurpleLight

enum class SoundnavListCoverStyle(val size: Dp, val cornerRadius: Dp) {
    Music(size = 56.dp, cornerRadius = 4.dp),
}

enum class SoundnavListRowDensity(
    val verticalPadding: Dp,
    val horizontalSpacing: Dp,
    val defaultContentPadding: PaddingValues,
) {
    Standard(
        verticalPadding = 10.dp,
        horizontalSpacing = 12.dp,
        defaultContentPadding = PaddingValues(vertical = 10.dp),
    ),
    Compact(
        verticalPadding = 4.dp,
        horizontalSpacing = 8.dp,
        defaultContentPadding = PaddingValues(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
    ),
    Search(
        verticalPadding = 10.dp,
        horizontalSpacing = 12.dp,
        defaultContentPadding = PaddingValues(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
    ),
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SoundnavMediaListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    titleStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    titleBold: Boolean = false,
    subtitleStyle: TextStyle = MaterialTheme.typography.labelMedium,
    subtitleMaxLines: Int = 1,
    titleColor: Color = Color.Unspecified,
    subtitleColor: Color = Color.Unspecified,
    coverUrl: String? = null,
    coverContentDescription: String? = null,
    coverStyle: SoundnavListCoverStyle = SoundnavListCoverStyle.Music,
    circularCover: Boolean = false,
    coverPlaceholder: ImageVector? = null,
    coverKind: CoverArtKind? = null,
    showFinishedBadge: Boolean = false,
    showCover: Boolean = true,
    customCover: (@Composable () -> Unit)? = null,
    titleLeading: (@Composable () -> Unit)? = null,
    belowSubtitle: (@Composable () -> Unit)? = null,
    extraLines: (@Composable ColumnScope.() -> Unit)? = null,
    density: SoundnavListRowDensity = SoundnavListRowDensity.Standard,
    contentPadding: PaddingValues? = null,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
    selected: Boolean = false,
    selectionMode: Boolean = false,
    showPlayingIndicator: Boolean = true,
    downloaded: Boolean = false,
    downloadProgress: Float? = null,
    showOfflineIndicator: Boolean = false,
    onOverflow: (() -> Unit)? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    marqueeTitle: Boolean = true,
    marqueeSubtitle: Boolean = true,
) {
    val resolvedTitleColor = when {
        titleColor != Color.Unspecified -> titleColor
        isCurrent -> SoundnavPurpleLight
        else -> Color.Unspecified
    }
    val resolvedSubtitleColor = when {
        subtitleColor != Color.Unspecified -> subtitleColor
        isCurrent -> SoundnavPurpleLight.copy(alpha = 0.75f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val padding = contentPadding ?: density.defaultContentPadding

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(
                        enabled = enabled,
                        onClick = onClick,
                        onLongClick = onLongClick,
                    )
                } else {
                    Modifier.clickable(enabled = enabled, onClick = onClick)
                },
            )
            .padding(padding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(density.horizontalSpacing),
    ) {
        if (selectionMode) {
            SoundnavListRowSelectionCheckmark(selected = selected)
        }

        if (customCover != null) {
            customCover()
        } else if (showCover) {
            SoundnavListRowCover(
                coverUrl = coverUrl,
                contentDescription = coverContentDescription,
                coverStyle = coverStyle,
                circular = circularCover,
                placeholder = coverPlaceholder,
                coverKind = coverKind,
                showFinishedBadge = showFinishedBadge,
                isCurrent = isCurrent,
                isPlaying = isPlaying,
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .then(
                    if (density == SoundnavListRowDensity.Compact) {
                        Modifier.padding(vertical = 6.dp)
                    } else {
                        Modifier
                    },
                ),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                titleLeading?.invoke()
                SoundnavListRowMarqueeText(
                    text = title,
                    style = titleStyle,
                    fontWeight = if (titleBold) FontWeight.Bold else null,
                    color = resolvedTitleColor,
                    marquee = marqueeTitle,
                    modifier = Modifier.weight(1f),
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                SoundnavListRowMarqueeText(
                    text = subtitle,
                    style = subtitleStyle,
                    color = resolvedSubtitleColor,
                    maxLines = subtitleMaxLines,
                    marquee = marqueeSubtitle && subtitleMaxLines == 1,
                )
            }
            extraLines?.invoke(this)
            belowSubtitle?.invoke()
        }

        if (isCurrent && showPlayingIndicator) {
            NowPlayingIndicator(isPlaying = isPlaying)
        }
        if (showOfflineIndicator) {
            OfflineStatusIndicator(
                downloaded = downloaded,
                progress = downloadProgress,
            )
        }
        if (!selectionMode && onOverflow != null) {
            ItemOverflowButton(onClick = onOverflow)
        }
    }
}

@Composable
internal fun SoundnavListRowMarqueeText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    fontWeight: FontWeight? = null,
    color: Color = Color.Unspecified,
    maxLines: Int = 1,
    marquee: Boolean = true,
) {
    val textModifier = modifier
        .fillMaxWidth()
        .then(
            if (marquee && maxLines == 1) {
                Modifier.basicMarquee(repeatDelayMillis = 1_500)
            } else {
                Modifier
            },
        )

    Text(
        text = text,
        modifier = textModifier,
        style = style,
        fontWeight = fontWeight,
        color = color,
        maxLines = maxLines,
        overflow = if (marquee && maxLines == 1) TextOverflow.Visible else TextOverflow.Ellipsis,
        softWrap = !(marquee && maxLines == 1),
    )
}

@Composable
internal fun SoundnavListRowCover(
    coverUrl: String?,
    contentDescription: String?,
    coverStyle: SoundnavListCoverStyle = SoundnavListCoverStyle.Music,
    circular: Boolean = false,
    placeholder: ImageVector? = null,
    coverKind: CoverArtKind? = null,
    showFinishedBadge: Boolean = false,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
) {
    val shape = if (circular) CircleShape else RoundedCornerShape(coverStyle.cornerRadius)
    val kind = coverKind ?: when {
        circular -> CoverArtKind.Person
        placeholder == Icons.Default.Headset -> CoverArtKind.Book
        else -> CoverArtKind.Music
    }

    Box(
        modifier = Modifier
            .size(coverStyle.size)
            .nowPlayingCoverBorder(
                isCurrent = isCurrent,
                isPlaying = isPlaying,
                shape = shape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        SoundnavCoverImage(
            coverUrl = coverUrl,
            contentDescription = contentDescription,
            kind = kind,
            placeholderIcon = placeholder,
            modifier = Modifier
                .fillMaxSize()
                .clip(shape),
        )
        if (showFinishedBadge) {
            FinishedAudiobookBadge(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = 2.dp),
            )
        }
    }
}

@Composable
internal fun SoundnavListRowSelectionCheckmark(selected: Boolean) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(
                if (selected) {
                    SoundnavPurpleLight
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
internal fun SoundnavListRowSeriesSequencePill(sequence: String) {
    Box(
        modifier = Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(SoundnavPurple)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = sequence,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimary,
            maxLines = 1,
        )
    }
    Spacer(modifier = Modifier.width(6.dp))
}

@Composable
internal fun SoundnavListRowDivider() {
    HorizontalDivider(
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
    )
}

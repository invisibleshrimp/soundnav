package se.soundnav.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import se.soundnav.app.R
import se.soundnav.app.data.local.LibraryDensityLevel
import se.soundnav.app.ui.audiobooks.AudiobookProgress
import se.soundnav.app.ui.common.AudiobookListeningProgressBar
import se.soundnav.app.ui.common.CoverArtKind
import se.soundnav.app.ui.common.NowPlayingIndicator
import se.soundnav.app.ui.common.SoundnavCoverImage
import se.soundnav.app.ui.common.nowPlayingCoverBorder
import se.soundnav.app.ui.theme.resolvedCoverCornerRadius

/*
 * Live previews for settings that change how library items look. They read the same
 * composition locals as the real screens, so they update the moment a setting changes.
 */

/** Soft frame that sets a preview apart from the setting rows around it. */
@Composable
private fun PreviewSurface(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
            .padding(12.dp),
    ) {
        content()
    }
}

/** Library covers: corner style, artwork treatment and how many covers fit per row. */
@Composable
internal fun LibraryLookPreview(density: LibraryDensityLevel) {
    val columns = when (density) {
        LibraryDensityLevel.COMFORTABLE -> 2
        LibraryDensityLevel.DEFAULT -> 3
        LibraryDensityLevel.COMPACT -> 4
    }
    val shape = RoundedCornerShape(resolvedCoverCornerRadius)
    PreviewSurface {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(columns) { index ->
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(shape),
                    ) {
                        SoundnavCoverImage(
                            coverUrl = null,
                            contentDescription = null,
                            kind = CoverArtKind.Music,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (index % 2 == 0) 0.85f else 0.65f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)),
                    )
                }
            }
        }
    }
}

/** Now-playing indicator on a cover and at the end of a song row. */
@Composable
internal fun NowPlayingIndicatorPreview() {
    val shape = RoundedCornerShape(resolvedCoverCornerRadius)
    PreviewSurface {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .nowPlayingCoverBorder(isCurrent = true, isPlaying = true, shape = shape)
                    .clip(shape),
            ) {
                SoundnavCoverImage(
                    coverUrl = null,
                    contentDescription = null,
                    kind = CoverArtKind.Music,
                    modifier = Modifier.fillMaxSize(),
                )
                NowPlayingIndicator(
                    isPlaying = true,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_mini_player_preview_title),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.settings_mini_player_preview_artist),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            NowPlayingIndicator(isPlaying = true)
        }
    }
}

/**
 * Audiobook cards as they appear in the library: a thin bar on the cover and the chosen
 * progress style under the title, for a book that is part-way through.
 */
@Composable
internal fun AudiobookProgressPreview() {
    val shape = RoundedCornerShape(resolvedCoverCornerRadius)
    val books = listOf(0.42f to 3 * 3_600.0 + 12 * 60.0, 0.78f to 52 * 60.0)
    PreviewSurface {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            books.forEach { (progress, remaining) ->
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(shape),
                    ) {
                        SoundnavCoverImage(
                            coverUrl = null,
                            contentDescription = null,
                            kind = CoverArtKind.Book,
                            modifier = Modifier.fillMaxSize(),
                        )
                        AudiobookListeningProgressBar(
                            progress = progress,
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.8f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)),
                    )
                    AudiobookProgress(
                        progress = progress,
                        isFinished = false,
                        remainingTimeSeconds = remaining,
                    )
                }
            }
        }
    }
}

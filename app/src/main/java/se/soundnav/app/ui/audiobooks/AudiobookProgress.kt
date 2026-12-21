package se.soundnav.app.ui.audiobooks

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import se.soundnav.app.R
import se.soundnav.app.data.audiobookshelf.AbsBook
import se.soundnav.app.data.audiobookshelf.AbsChapter
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.graphics.StrokeCap
import se.soundnav.app.data.local.AudiobookProgressColor
import se.soundnav.app.data.local.AudiobookProgressStyle
import se.soundnav.app.ui.theme.DarkGray
import se.soundnav.app.ui.theme.DownloadedGreen
import se.soundnav.app.ui.theme.LocalAppearanceOptions
import se.soundnav.app.ui.theme.SoundnavPurple
import kotlin.math.roundToInt

internal fun AbsBook.currentPlaybackSeconds(): Double? {
    val duration = durationSeconds?.takeIf { it > 0.0 } ?: return null
    return currentTimeSeconds?.coerceIn(0.0, duration)
        ?: playProgress?.let { duration * it.coerceIn(0f, 1f) }
}

internal fun currentChapterAt(
    chapters: List<AbsChapter>,
    positionSeconds: Double?,
): Pair<Int, AbsChapter>? {
    if (chapters.isEmpty() || positionSeconds == null) return null
    val index = chapters.indexOfLast { it.startSeconds <= positionSeconds }
    if (index < 0) return null
    return index to chapters[index]
}

private const val CompletedProgressThreshold = 0.995f

private val ProgressBarHeight = 15.dp
private val ProgressBarCornerRadius = 5.dp
private val ProgressBarHorizontalPadding = 8.dp

@Composable
internal fun BookListeningProgress(
    book: AbsBook,
    modifier: Modifier = Modifier,
) {
    AudiobookProgress(
        progress = book.playProgress,
        isFinished = book.isFinished,
        remainingTimeSeconds = book.remainingTimeSeconds(),
        modifier = modifier,
    )
}

@Composable
internal fun AudiobookProgress(
    progress: Float?,
    isFinished: Boolean,
    remainingTimeSeconds: Double?,
    modifier: Modifier = Modifier,
) {
    val played = progress?.coerceIn(0f, 1f) ?: return
    if (isFinished || played <= 0f || played >= CompletedProgressThreshold) return

    val options = LocalAppearanceOptions.current
    val fill = audiobookProgressFill(options.audiobookProgressColor)
    val percentLabel = "${(played * 100).roundToInt()}%"
    val timeLeftLabel = remainingTimeSeconds?.toTimeLeftLabel()
    when (options.audiobookProgressStyle) {
        AudiobookProgressStyle.HIDDEN -> return
        AudiobookProgressStyle.THIN_BAR -> {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(DarkGray),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(played)
                        .background(fill),
                )
            }
            return
        }
        AudiobookProgressStyle.PERCENT_BADGE -> {
            Row(
                modifier = modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = percentLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = audiobookProgressOnFill(options.audiobookProgressColor),
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(fill)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                timeLeftLabel?.let { timeLeft ->
                    Text(
                        text = timeLeft,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            return
        }
        AudiobookProgressStyle.RING -> {
            Row(
                modifier = modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(
                    progress = { played },
                    modifier = Modifier.size(18.dp),
                    color = fill,
                    strokeWidth = 3.dp,
                    trackColor = DarkGray,
                    strokeCap = StrokeCap.Round,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = listOfNotNull(percentLabel, timeLeftLabel).joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            return
        }
        AudiobookProgressStyle.LABELED_BAR -> Unit
    }
    val labelStyle = MaterialTheme.typography.labelSmall.copy(
        fontSize = 10.sp,
        lineHeight = 11.sp,
        platformStyle = PlatformTextStyle(includeFontPadding = false),
        fontWeight = FontWeight.SemiBold,
        color = Color.White,
        shadow = Shadow(
            color = Color.Black.copy(alpha = 0.75f),
            offset = Offset.Zero,
            blurRadius = 2f,
        ),
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(ProgressBarHeight)
            .clip(RoundedCornerShape(ProgressBarCornerRadius))
            .background(DarkGray),
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(played)
                .background(fill),
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = ProgressBarHorizontalPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = percentLabel,
                style = labelStyle,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.weight(1f))
            timeLeftLabel?.let { timeLeft ->
                Text(
                    text = timeLeft,
                    style = labelStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Fill colour for audiobook progress under the user's colour choice. */
@Composable
internal fun audiobookProgressFill(color: AudiobookProgressColor): Color = when (color) {
    AudiobookProgressColor.ACCENT -> SoundnavPurple
    AudiobookProgressColor.WHITE -> MaterialTheme.colorScheme.onSurface
    AudiobookProgressColor.GREEN -> DownloadedGreen
}

@Composable
private fun audiobookProgressOnFill(color: AudiobookProgressColor): Color = when (color) {
    AudiobookProgressColor.ACCENT -> MaterialTheme.colorScheme.onPrimary
    AudiobookProgressColor.WHITE -> MaterialTheme.colorScheme.surface
    AudiobookProgressColor.GREEN -> Color.Black
}

internal fun AbsBook.remainingTimeSeconds(): Double? {
    val duration = durationSeconds?.takeIf { it > 0.0 } ?: return null
    val elapsed = currentTimeSeconds?.coerceIn(0.0, duration)
        ?: playProgress?.let { duration * it.coerceIn(0f, 1f) }
        ?: return null
    return (duration - elapsed).coerceAtLeast(0.0)
}

@Composable
internal fun Double.toTimeLeftLabel(): String {
    val (hours, minutes) = toRemainingDurationParts()
    return if (hours > 0) {
        stringResource(R.string.home_continue_remaining_hours, hours, minutes)
    } else {
        stringResource(R.string.home_continue_remaining_minutes, minutes)
    }
}

internal fun Double.toRemainingDurationParts(): Pair<Int, Int> {
    val remainingMinutes = (this / 60.0).roundToInt().coerceAtLeast(0)
    return remainingMinutes / 60 to remainingMinutes % 60
}

package se.soundnav.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import se.soundnav.app.R
import se.soundnav.app.ui.theme.DownloadedGreen
import se.soundnav.app.ui.theme.SoundnavPurple

@Composable
fun AudiobookListeningProgressBar(
    progress: Float?,
    modifier: Modifier = Modifier,
    isFinished: Boolean = false,
) {
    val options = se.soundnav.app.ui.theme.LocalAppearanceOptions.current
    if (options.audiobookProgressStyle == se.soundnav.app.data.local.AudiobookProgressStyle.HIDDEN) return
    val fill = se.soundnav.app.ui.audiobooks.audiobookProgressFill(options.audiobookProgressColor)
    progress
        ?.takeIf { !isFinished && it > 0f }
        ?.let { played ->
            LinearProgressIndicator(
                progress = { played.coerceIn(0f, 1f) },
                modifier = modifier
                    .fillMaxWidth()
                    .height(3.dp),
                color = fill,
                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
            )
        }
}

@Composable
fun FinishedAudiobookBadge(
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(22.dp)
            .background(DownloadedGreen, CircleShape)
            .border(2.dp, Color.Black, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Default.Check,
            contentDescription = stringResource(R.string.library_filter_progress_finished),
            tint = Color.Black,
            modifier = Modifier.size(13.dp),
        )
    }
}

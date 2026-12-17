package se.soundnav.app.ui.common

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import se.soundnav.app.R
import se.soundnav.app.data.network.model.Song
import se.soundnav.app.ui.theme.TextSecondary

@Composable
fun SongInfoSheet(
    song: Song,
    bottomBarVisible: Boolean,
    onDismiss: () -> Unit,
) {
    BottomMenuSheet(
        onDismiss = onDismiss,
        bottomBarVisible = bottomBarVisible,
        title = stringResource(R.string.item_action_get_info),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = BottomMenuSheetContentHorizontalPadding,
                    vertical = BottomMenuSheetContentVerticalPadding,
                ),
        ) {
            InfoRow(stringResource(R.string.song_info_title), song.displayTitle)
            InfoRow(stringResource(R.string.song_info_artist), song.artist.orEmpty().ifBlank { "—" })
            InfoRow(stringResource(R.string.song_info_album), song.album.orEmpty().ifBlank { "—" })
            InfoRow(
                stringResource(R.string.song_info_duration),
                formatSongDuration(song.duration),
            )
            song.year?.let {
                InfoRow(stringResource(R.string.song_info_year), it.toString())
            }
            song.genre?.takeIf { it.isNotBlank() }?.let {
                InfoRow(stringResource(R.string.song_info_genre), it)
            }
            song.bitRate?.let {
                InfoRow(stringResource(R.string.song_info_bitrate), "$it kbps")
            }
            song.path?.takeIf { it.isNotBlank() }?.let {
                InfoRow(stringResource(R.string.song_info_path), it)
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun formatSongDuration(totalSeconds: Int?): String {
    if (totalSeconds == null || totalSeconds <= 0) return "—"
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}

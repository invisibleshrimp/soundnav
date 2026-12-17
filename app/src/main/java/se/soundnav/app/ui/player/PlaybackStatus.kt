package se.soundnav.app.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.media3.common.PlaybackException
import androidx.media3.datasource.HttpDataSource
import se.soundnav.app.R

enum class PlaybackFailure { Network, Authorization, Unsupported, OfflineMetadata, Generic }

internal fun requestFailure(error: Throwable?): PlaybackFailure = when {
    error is se.soundnav.app.data.offline.OfflineBookMetadataException -> PlaybackFailure.OfflineMetadata
    (error as? se.soundnav.app.data.audiobookshelf.AudiobookshelfException)?.statusCode in listOf(401, 403) -> PlaybackFailure.Authorization
    error is java.io.IOException -> PlaybackFailure.Network
    else -> PlaybackFailure.Generic
}

internal fun playbackFailure(error: PlaybackException): PlaybackFailure {
    val http = generateSequence<Throwable>(error) { it.cause }
        .filterIsInstance<HttpDataSource.InvalidResponseCodeException>().firstOrNull()
    return classifyPlaybackFailure(error.errorCode, http?.responseCode)
}

internal fun classifyPlaybackFailure(errorCode: Int, httpStatus: Int? = null): PlaybackFailure {
    if (httpStatus == 401 || httpStatus == 403) return PlaybackFailure.Authorization
    return when (errorCode) {
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
        PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS -> PlaybackFailure.Network
        PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED -> PlaybackFailure.Unsupported
        else -> PlaybackFailure.Generic
    }
}

@Composable
fun PlaybackStatusBanner(
    state: PlaybackUiState,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val error = state.requestError ?: state.playerError
    val message = when {
        error != null -> stringResource(when (error) {
            PlaybackFailure.Network -> R.string.playback_network_error
            PlaybackFailure.Authorization -> R.string.playback_auth_error
            PlaybackFailure.Unsupported -> R.string.playback_format_error
            PlaybackFailure.OfflineMetadata -> R.string.playback_offline_metadata_required
            PlaybackFailure.Generic -> R.string.playback_failed
        })
        state.loadingTitle != null -> stringResource(R.string.playback_loading, state.loadingTitle)
        state.isBuffering -> stringResource(R.string.playback_buffering)
        else -> return
    }
    Surface(modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.medium, tonalElevation = 6.dp, shadowElevation = 4.dp) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (error == null) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            Text(message, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
            if (error != null) {
                TextButton(onClick = onRetry) { Text(stringResource(R.string.common_retry)) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_close)) }
            }
        }
    }
}

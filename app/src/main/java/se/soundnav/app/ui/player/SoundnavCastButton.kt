package se.soundnav.app.ui.player

import android.content.Context
import android.util.Log
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.mediarouter.app.MediaRouteChooserDialog
import androidx.mediarouter.media.MediaRouter
import com.google.android.gms.cast.framework.CastContext
import se.soundnav.app.R
import se.soundnav.app.playback.CastState
import se.soundnav.app.playback.PlaybackCommands
import se.soundnav.app.playback.SoundnavCast
import se.soundnav.app.playback.findActivity

/**
 * Chromecast / Cast device picker button.
 * Opens MediaRouter chooser/controller dialogs with an async-warmed CastContext
 * so tapping Cast does not block the UI thread.
 */
@Composable
fun SoundnavCastButton(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    val context = LocalContext.current
    val isConnected by CastState.isConnected.collectAsState()
    val deviceName by CastState.deviceName.collectAsState()
    var showCastMenu by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        SoundnavCast.warmUp(context)
    }

    IconButton(
        onClick = {
            if (isConnected) {
                showCastMenu = true
            } else {
                openCastChooser(context)
            }
        },
        modifier = modifier.size(size),
    ) {
        Icon(
            imageVector = if (isConnected) Icons.Default.CastConnected else Icons.Default.Cast,
            contentDescription = stringResource(R.string.player_cast),
            tint = tint,
            modifier = Modifier.size((size.value * 0.55f).dp),
        )
    }

    if (showCastMenu) {
        val label = deviceName?.takeIf { it.isNotBlank() }
            ?: stringResource(R.string.player_cast)
        AlertDialog(
            onDismissRequest = { showCastMenu = false },
            title = { Text(stringResource(R.string.player_casting_to, label)) },
            text = { Text(stringResource(R.string.player_cast_menu_hint)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCastMenu = false
                        disconnectFromCast(context)
                    },
                ) {
                    Text(stringResource(R.string.player_cast_disconnect))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCastMenu = false
                        openCastChooser(context)
                    },
                ) {
                    Text(stringResource(R.string.player_cast_change_device))
                }
            },
        )
    }
}

private fun openCastChooser(context: Context) {
    val activity = context.findActivity() ?: run {
        Log.w(TAG, "No Activity for Cast dialog")
        CastState.reportFailure(context.getString(R.string.player_cast_unavailable))
        return
    }
    SoundnavCast.getAsync(
        context = activity,
        onReady = { castContext ->
            activity.runOnUiThread {
                showCastChooser(activity, castContext)
            }
        },
        onError = {
            activity.runOnUiThread {
                CastState.reportFailure(activity.getString(R.string.player_cast_unavailable))
            }
        },
    )
}

private fun showCastChooser(activity: Context, castContext: CastContext) {
    try {
        val selector = castContext.mergedSelector ?: return
        MediaRouteChooserDialog(activity).apply {
            routeSelector = selector
        }.show()
    } catch (error: Exception) {
        Log.e(TAG, "Failed to open Cast chooser", error)
        CastState.reportFailure(activity.getString(R.string.player_cast_unavailable))
    }
}

private fun disconnectFromCast(context: Context) {
    try {
        ContextCompat.startForegroundService(
            context,
            PlaybackCommands.disconnectCastIntent(context),
        )
    } catch (error: Exception) {
        Log.w(TAG, "Failed to start disconnect cast service", error)
    }
    try {
        val activity = context.findActivity() ?: return
        val router = MediaRouter.getInstance(activity)
        router.selectRoute(router.defaultRoute)
        SoundnavCast.getOrNull()
            ?.sessionManager
            ?.endCurrentSession(/* stopCasting= */ true)
    } catch (error: Exception) {
        Log.w(TAG, "Failed to disconnect cast route", error)
    }
}

fun castDeviceFriendlyName(context: Context): String? {
    return try {
        SoundnavCast.getOrNull()
            ?.sessionManager
            ?.currentCastSession
            ?.castDevice
            ?.friendlyName
    } catch (_: Exception) {
        null
    }
}

private const val TAG = "SoundnavCastButton"

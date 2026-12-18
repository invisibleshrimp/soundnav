package se.soundnav.app.playback

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.view.KeyEvent
import android.widget.RemoteViews
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import se.soundnav.app.R
import se.soundnav.app.ui.main.MainActivity

/**
 * Home-screen "now playing" widget: cover, title, artist and previous / play-pause / next.
 * Buttons send media-button events through Media3's MediaButtonReceiver, which starts the
 * playback service correctly even when the app is not running. The playback service pushes
 * new state with [push] whenever the track or play state changes.
 */
class SoundnavWidgetProvider : AppWidgetProvider() {

    data class State(
        val title: String,
        val subtitle: String,
        val isPlaying: Boolean,
        val artworkUri: String?,
    )

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        render(context, lastState, lastArtwork)
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private var artworkJob: Job? = null

        @Volatile
        private var lastState: State? = null

        @Volatile
        private var lastArtwork: Bitmap? = null

        @Volatile
        private var lastArtworkUri: String? = null

        /** Called by the playback service; [state] null means nothing is playing. */
        fun push(context: Context, state: State?) {
            val appContext = context.applicationContext
            if (!hasWidgets(appContext)) return
            lastState = state
            val uri = state?.artworkUri
            if (uri == null) {
                lastArtwork = null
                lastArtworkUri = null
            }
            render(appContext, state, lastArtwork.takeIf { uri != null && uri == lastArtworkUri })
            if (uri != null && uri != lastArtworkUri) {
                artworkJob?.cancel()
                artworkJob = scope.launch {
                    val bitmap = loadArtwork(appContext, uri)
                    lastArtwork = bitmap
                    lastArtworkUri = uri
                    if (lastState?.artworkUri == uri) render(appContext, lastState, bitmap)
                }
            }
        }

        private fun hasWidgets(context: Context): Boolean {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, SoundnavWidgetProvider::class.java))
            return ids.isNotEmpty()
        }

        private suspend fun loadArtwork(context: Context, uri: String): Bitmap? = runCatching {
            val request = ImageRequest.Builder(context)
                .data(uri)
                .size(256)
                .allowHardware(false)
                .build()
            val result = ImageLoader(context).execute(request) as? SuccessResult
            (result?.drawable as? BitmapDrawable)?.bitmap
        }.getOrNull()

        private fun render(context: Context, state: State?, artwork: Bitmap?) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, SoundnavWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val views = RemoteViews(context.packageName, R.layout.widget_now_playing)
            views.setTextViewText(
                R.id.widget_title,
                state?.title ?: context.getString(R.string.app_name),
            )
            views.setTextViewText(
                R.id.widget_subtitle,
                state?.subtitle?.takeIf { it.isNotBlank() } ?: context.getString(R.string.widget_nothing_playing),
            )
            if (artwork != null) {
                views.setImageViewBitmap(R.id.widget_cover, artwork)
            } else {
                views.setImageViewResource(R.id.widget_cover, R.drawable.ic_launcher_foreground)
            }
            val playing = state?.isPlaying == true
            views.setImageViewResource(
                R.id.widget_play_pause,
                if (playing) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
            )
            views.setContentDescription(
                R.id.widget_play_pause,
                context.getString(if (playing) R.string.common_pause else R.string.common_play),
            )
            views.setOnClickPendingIntent(
                R.id.widget_play_pause,
                mediaButtonIntent(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE),
            )
            views.setOnClickPendingIntent(R.id.widget_next, mediaButtonIntent(context, KeyEvent.KEYCODE_MEDIA_NEXT))
            views.setOnClickPendingIntent(
                R.id.widget_previous,
                mediaButtonIntent(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS),
            )
            val openApp = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, openApp)
            manager.updateAppWidget(ids, views)
        }

        private fun mediaButtonIntent(context: Context, keyCode: Int): PendingIntent {
            val intent = Intent(Intent.ACTION_MEDIA_BUTTON)
                .setComponent(ComponentName(context, "androidx.media3.session.MediaButtonReceiver"))
                .putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            return PendingIntent.getBroadcast(
                context,
                keyCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}

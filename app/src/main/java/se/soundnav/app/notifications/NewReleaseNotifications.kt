package se.soundnav.app.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import se.soundnav.app.R
import se.soundnav.app.data.local.SavedNotificationsStore
import se.soundnav.app.ui.main.MainActivity

object NewReleaseNotifications {
    const val CHANNEL_ID = "soundnav_new_releases"
    private const val NOTIFICATION_ID_BASE = 4200

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_new_releases),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.notification_channel_new_releases_desc)
        }
        manager.createNotificationChannel(channel)
    }

    fun showNewAlbum(
        context: Context,
        inbox: SavedNotificationsStore,
        artistName: String,
        albumName: String,
        notificationIndex: Int,
    ) {
        val title = context.getString(R.string.notification_new_album_title, artistName)
        val body = context.getString(R.string.notification_new_album_body, artistName, albumName)
        inbox.addAlbum(
            artistName = artistName,
            albumName = albumName,
            title = title,
            body = body,
        )
        showNewRelease(
            context = context,
            title = title,
            subtitle = albumName,
            body = body,
            notificationIndex = notificationIndex,
        )
    }

    fun showNewBook(
        context: Context,
        inbox: SavedNotificationsStore,
        authorName: String,
        bookTitle: String,
        notificationIndex: Int,
    ) {
        val title = context.getString(R.string.notification_new_book_title, authorName)
        val body = context.getString(R.string.notification_new_book_body, authorName, bookTitle)
        inbox.addBook(
            authorName = authorName,
            bookTitle = bookTitle,
            title = title,
            body = body,
        )
        showNewRelease(
            context = context,
            title = title,
            subtitle = bookTitle,
            body = body,
            notificationIndex = notificationIndex,
        )
    }

    private fun showNewRelease(
        context: Context,
        title: String,
        subtitle: String,
        body: String,
        notificationIndex: Int,
    ) {
        ensureChannel(context)
        // Informational only — open Soundnav; no store / catalog buy links.
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_BASE + notificationIndex,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        runCatching {
            NotificationManagerCompat.from(context)
                .notify(NOTIFICATION_ID_BASE + notificationIndex, notification)
        }
    }
}

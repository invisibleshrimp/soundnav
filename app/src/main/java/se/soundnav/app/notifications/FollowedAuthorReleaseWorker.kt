package se.soundnav.app.notifications

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import se.soundnav.app.SoundnavApplication
import java.util.concurrent.TimeUnit

/**
 * Polls Open Library for new works by followed audiobook authors.
 * Informational notifications only (no buy / catalog links).
 */
class FollowedAuthorReleaseWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? SoundnavApplication ?: return Result.success()
        val container = runCatching { app.container }.getOrNull() ?: return Result.success()
        if (!container.audiobooksPreferenceStore.isFollowedAuthorNotificationsEnabled()) {
            return Result.success()
        }
        val followed = container.followedAuthorsStore.getFollowed()
        if (followed.isEmpty()) return Result.success()

        val client = container.openLibraryAuthorClient
        return try {
            // Offset notification IDs so they don't collide with artist releases.
            var notifyIndex = 500
            followed.forEach { author ->
                val olKey = author.openLibraryKey?.takeIf { it.isNotBlank() }
                    ?: client.findAuthor(author.name)?.openLibraryKey?.also { resolved ->
                        container.followedAuthorsStore.updateOpenLibraryKey(author.id, resolved)
                    }
                if (olKey.isNullOrBlank()) {
                    Log.w(TAG, "No Open Library match for ${author.name}")
                    return@forEach
                }

                val works = client.recentWorks(olKey, limit = 40)
                val known = container.followedAuthorsStore.getKnownWorkIds(author.id)
                if (known.isEmpty()) {
                    container.followedAuthorsStore.setKnownWorkIds(
                        author.id,
                        works.map { it.id }.toSet(),
                    )
                    return@forEach
                }

                val fresh = client.filterRecentlyPublished(works, withinYears = 1)
                    .filter { it.id !in known }
                if (fresh.isEmpty()) {
                    container.followedAuthorsStore.addKnownWorkIds(author.id, works.map { it.id })
                    return@forEach
                }

                fresh.forEach { work ->
                    NewReleaseNotifications.showNewBook(
                        context = applicationContext,
                        inbox = container.savedNotificationsStore,
                        authorName = author.name,
                        bookTitle = work.title,
                        notificationIndex = notifyIndex++,
                    )
                }
                container.followedAuthorsStore.addKnownWorkIds(
                    author.id,
                    works.map { it.id } + fresh.map { it.id },
                )
            }
            Result.success()
        } catch (error: Exception) {
            Log.w(TAG, "Followed author online release check failed", error)
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "FollowedAuthorWorker"
        const val UNIQUE_WORK_NAME = "followed_author_releases"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<FollowedAuthorReleaseWorker>(
                12,
                TimeUnit.HOURS,
            ).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request,
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
        }

        fun rescheduleIfNeeded(context: Context) {
            val app = context.applicationContext as? SoundnavApplication ?: return
            val container = runCatching { app.container }.getOrNull() ?: return
            val enabled = container.audiobooksPreferenceStore.isFollowedAuthorNotificationsEnabled() &&
                container.followedAuthorsStore.getFollowed().isNotEmpty()
            if (enabled) {
                NewReleaseNotifications.ensureChannel(context)
                schedule(context)
            } else {
                cancel(context)
            }
        }
    }
}

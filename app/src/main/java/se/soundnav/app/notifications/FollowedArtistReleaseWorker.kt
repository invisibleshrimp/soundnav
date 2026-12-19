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
 * Polls MusicBrainz for new release groups by followed artists.
 * Intent: tip the user that something new exists online (buy/rip/add), not that
 * it already appeared on their self-hosted library.
 */
class FollowedArtistReleaseWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? SoundnavApplication ?: return Result.success()
        val container = runCatching { app.container }.getOrNull() ?: return Result.success()
        if (!container.musicPreferenceStore.isFollowedArtistNotificationsEnabled()) {
            return Result.success()
        }
        val followed = container.followedArtistsStore.getFollowed()
        if (followed.isEmpty()) return Result.success()

        val client = container.musicBrainzReleaseClient
        return try {
            var notifyIndex = 0
            followed.forEach { artist ->
                val mbid = artist.musicBrainzId?.takeIf { it.isNotBlank() }
                    ?: client.findArtist(artist.name)?.mbid?.also { resolved ->
                        container.followedArtistsStore.updateMusicBrainzId(artist.id, resolved)
                    }
                if (mbid.isNullOrBlank()) {
                    Log.w(TAG, "No MusicBrainz match for ${artist.name}")
                    return@forEach
                }

                val groups = client.recentReleaseGroups(mbid, limit = 40)
                val known = container.followedArtistsStore.getKnownReleaseGroupIds(artist.id)
                if (known.isEmpty()) {
                    // Baseline: remember current catalog so only future releases notify.
                    container.followedArtistsStore.setKnownReleaseGroupIds(
                        artist.id,
                        groups.map { it.id }.toSet(),
                    )
                    return@forEach
                }

                val fresh = client.filterRecentlyReleased(groups, withinDays = 45)
                    .filter { it.id !in known }
                if (fresh.isEmpty()) {
                    // Still learn older IDs we haven't seen to avoid re-notifying later.
                    container.followedArtistsStore.addKnownReleaseGroupIds(
                        artist.id,
                        groups.map { it.id },
                    )
                    return@forEach
                }

                fresh.forEach { release ->
                    NewReleaseNotifications.showNewAlbum(
                        context = applicationContext,
                        inbox = container.savedNotificationsStore,
                        artistName = artist.name,
                        albumName = release.title,
                        notificationIndex = notifyIndex++,
                    )
                }
                container.followedArtistsStore.addKnownReleaseGroupIds(
                    artist.id,
                    groups.map { it.id } + fresh.map { it.id },
                )
            }
            Result.success()
        } catch (error: Exception) {
            Log.w(TAG, "Followed artist online release check failed", error)
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "FollowedArtistWorker"
        const val UNIQUE_WORK_NAME = "followed_artist_releases"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<FollowedArtistReleaseWorker>(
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
            val enabled = container.musicPreferenceStore.isFollowedArtistNotificationsEnabled() &&
                container.followedArtistsStore.getFollowed().isNotEmpty()
            if (enabled) {
                NewReleaseNotifications.ensureChannel(context)
                schedule(context)
            } else {
                cancel(context)
            }
        }
    }
}

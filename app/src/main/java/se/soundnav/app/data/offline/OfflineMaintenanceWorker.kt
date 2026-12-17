package se.soundnav.app.data.offline

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import se.soundnav.app.SoundnavApplication
import se.soundnav.app.data.audiobookshelf.AbsBook
import java.util.concurrent.TimeUnit

/** Refreshes opted-in series and removes offline copies covered by cleanup rules. */
class OfflineMaintenanceWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as SoundnavApplication).container
        val prefs = container.downloadPreferenceStore
        val repository = container.audiobookshelfRepository
        val offline = container.offlineLibrary
        return try {
            if (repository.hasConfiguredBackend()) {
                val seriesBooks = prefs.getOfflineSeriesIds().map { repository.getSeriesBooks(it) }
                val nextBooks = seriesBooks.mapNotNull(::nextUnreadBook).distinctBy { it.id }
                val nextTracks = nextBooks.associate { it.id to repository.getBookTracks(it.id) }
                val keepIds = nextBooks.map { it.id }.toSet()
                val otherIds = seriesBooks.flatten().map { it.id }.toSet() - keepIds
                offline.removeAudiobooks(otherIds)
                nextBooks.forEach { book -> offline.downloadPlaylist(book.id, nextTracks.getValue(book.id)) }
            }
            val ageDays = prefs.getAutoCleanupDays()
            if (ageDays > 0) {
                val completedIds = if (repository.hasConfiguredBackend()) {
                    repository.getBooks().filter { it.isFinished }.map { it.id }.toSet()
                } else emptySet()
                offline.cleanOldDownloads(ageDays, completedIds)
            }
            Result.success()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val PERIODIC_NAME = "soundnav_offline_maintenance"
        private const val NOW_NAME = "soundnav_offline_maintenance_now"

        private fun constraints() = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.UNMETERED)
            .setRequiresCharging(true)
            .build()

        fun schedule(context: Context) {
            val manager = WorkManager.getInstance(context)
            manager.enqueueUniquePeriodicWork(
                PERIODIC_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<OfflineMaintenanceWorker>(12, TimeUnit.HOURS)
                    .setConstraints(constraints()).build(),
            )
        }

        fun runSoon(context: Context) {
            WorkManager.getInstance(context).enqueueUniqueWork(
                NOW_NAME,
                ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<OfflineMaintenanceWorker>()
                    .setConstraints(constraints()).build(),
            )
        }
    }
}

internal fun nextUnreadBook(books: List<AbsBook>): AbsBook? =
    books.firstOrNull { !it.isFinished && (it.playProgress ?: 0f) < 0.995f }

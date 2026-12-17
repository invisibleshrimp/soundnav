package se.soundnav.app.data.sync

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
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import se.soundnav.app.SoundnavApplication

class AudiobookProgressSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        (applicationContext as SoundnavApplication).container.audiobookProgressSync.flush()
        Result.success()
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        Result.retry()
    }

    companion object {
        private val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        fun schedule(context: Context) {
            WorkManager.getInstance(context).enqueueUniqueWork(
                "soundnav_progress_sync", ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<AudiobookProgressSyncWorker>().setConstraints(constraints).build(),
            )
        }
        fun schedulePeriodic(context: Context) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "soundnav_progress_sync_periodic", ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<AudiobookProgressSyncWorker>(15, TimeUnit.MINUTES)
                    .setConstraints(constraints).build(),
            )
            schedule(context)
        }
    }
}

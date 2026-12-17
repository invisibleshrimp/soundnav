package se.soundnav.app.data.offline

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import se.soundnav.app.SoundnavApplication

/** Legacy downloads lack original track order. Recover it from ABS once, never guess it. */
class OfflineBookMetadataWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        val container = (applicationContext as SoundnavApplication).container
        if (container.audiobookshelfRepository.hasConfiguredBackend()) for (id in container.offlineLibrary.downloadedAbsBookIds()) {
            if (container.offlineBookStore.get(id) == null) {
                val scope = container.audiobookProgressStore.currentScope()
                container.offlineBookStore.remember(id, container.audiobookshelfRepository.getBookTracks(id), scope)
            }
        }
        Result.success()
    } catch (error: CancellationException) { throw error }
    catch (_: Exception) { Result.retry() }

    companion object {
        fun schedule(context: Context) = WorkManager.getInstance(context).enqueueUniqueWork(
            "soundnav_offline_book_metadata", ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<OfflineBookMetadataWorker>().setConstraints(Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED).build()).build())
    }
}
class OfflineBookMetadataException : Exception("Offline book metadata needs a server refresh")

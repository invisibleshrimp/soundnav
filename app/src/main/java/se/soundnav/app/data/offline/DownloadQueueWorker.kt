package se.soundnav.app.data.offline

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import se.soundnav.app.SoundnavApplication

/** Runs durable queued downloads only when WorkManager's network and charging constraints hold. */
class DownloadQueueWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as SoundnavApplication).container
        val queue = container.downloadQueueStore
        try {
            while (!queue.paused.value) {
                currentCoroutineContext().ensureActive()
                val batch = queue.all().filter { it.lastError == null && !it.paused }
                    .take(container.downloadPreferenceStore.getConcurrentDownloads())
                if (batch.isEmpty()) break
                coroutineScope {
                    batch.map { entry -> async {
                        if (!queue.contains(entry.id) || queue.isItemPaused(entry.id)) return@async
                        try {
                            val song = if (entry.id.startsWith("abs:")) {
                                val bookId = container.audiobookshelfRepository.bookIdFromTrackId(entry.id)
                                    ?: throw IllegalStateException("Missing audiobook id")
                                val scope = container.audiobookProgressStore.currentScope()
                                container.audiobookshelfRepository.getBookTracks(bookId)
                                    .also { tracks ->
                                        if (container.offlineBookStore.get(bookId) == null) {
                                            container.offlineBookStore.remember(bookId, tracks, scope)
                                        }
                                    }
                                    .firstOrNull { it.id == entry.id }
                                    ?: throw IllegalStateException("Audiobook track unavailable")
                            } else entry.toSong()
                            container.offlineLibrary.downloadSongNow(song)
                            if (queue.contains(entry.id)) {
                                val completedGroups = queue.complete(
                                    entry.id,
                                    container.offlineLibrary::isSongDownloaded,
                                )
                                completedGroups.forEach { container.offlineLibrary.markPlaylistDownloaded(it) }
                            }
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: DownloadItemCancelledException) {
                            // The user removed this item; continue the rest of the queue.
                        } catch (error: DownloadItemPausedException) {
                            // Keep the item for an explicit resume.
                        } catch (error: DownloadBlockedException) {
                            throw error
                        } catch (error: Exception) {
                            queue.markFailed(entry.id, error)
                        }
                    } }.awaitAll()
                }
            }
            return Result.success()
        } catch (error: DownloadBlockedException) {
            return Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "soundnav_download_queue"

        fun schedule(context: Context) {
            val container = (context.applicationContext as? SoundnavApplication)?.container
            val store = container?.downloadQueueStore
            if (store?.paused?.value == true) return
            val prefs = container?.downloadPreferenceStore
            val networkType = if (prefs == null || prefs.isWifiOnly()) {
                NetworkType.UNMETERED
            } else {
                NetworkType.CONNECTED
            }
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(networkType)
                .setRequiresCharging(prefs?.isRequireCharging() != false)
                .build()
            val request = OneTimeWorkRequestBuilder<DownloadQueueWorker>()
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_WORK_NAME,
                // A request added as the current worker exits must not be lost.
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                request,
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
        }
    }
}

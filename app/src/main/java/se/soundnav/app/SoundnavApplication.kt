package se.soundnav.app

import android.app.Application
import android.util.Log
import coil.ImageLoader
import coil.ImageLoaderFactory
import se.soundnav.app.data.image.SoundnavImageLoader

class SoundnavApplication : Application(), ImageLoaderFactory {

    override fun newImageLoader(): ImageLoader = SoundnavImageLoader.create(this)

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        try {
            container = AppContainer(this)
            se.soundnav.app.data.offline.DownloadQueueWorker.schedule(this)
            se.soundnav.app.data.offline.OfflineMaintenanceWorker.schedule(this)
            se.soundnav.app.data.sync.AudiobookProgressSyncWorker.schedulePeriodic(this)
            se.soundnav.app.data.offline.OfflineBookMetadataWorker.schedule(this)
            container.localePreferenceStore.applyStoredLanguage()
            // Warm Cast off the main thread so later Cast taps don't ANR.
            se.soundnav.app.playback.SoundnavCast.warmUp(this)
            se.soundnav.app.notifications.FollowedArtistReleaseWorker.rescheduleIfNeeded(this)
            se.soundnav.app.notifications.FollowedAuthorReleaseWorker.rescheduleIfNeeded(this)
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to create AppContainer", t)
            throw t
        }
    }

    private companion object {
        const val TAG = "SoundnavApplication"
    }
}

package se.soundnav.app.playback

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import com.google.android.gms.cast.framework.CastContext
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Warms up CastContext off the main thread.
 * Synchronous [CastContext.getSharedInstance] is a known ANR/freeze source.
 */
object SoundnavCast {
    private const val TAG = "SoundnavCast"

    private val executor by lazy { Executors.newSingleThreadExecutor() }
    private val warmingUp = AtomicBoolean(false)
    @Volatile
    private var ready: CastContext? = null

    fun warmUp(context: Context) {
        if (ready != null || !warmingUp.compareAndSet(false, true)) {
            // Already ready or in progress — still poke the async API so late callers reconnect.
            if (ready == null) {
                requestAsync(context.applicationContext)
            }
            return
        }
        requestAsync(context.applicationContext)
    }

    fun getOrNull(): CastContext? = ready

    fun getAsync(
        context: Context,
        onReady: (CastContext) -> Unit,
        onError: (Exception) -> Unit = {},
    ) {
        ready?.let {
            onReady(it)
            return
        }
        CastContext.getSharedInstance(context.applicationContext, executor)
            .addOnSuccessListener(executor) { castContext ->
                ready = castContext
                warmingUp.set(false)
                // Deliver callback on main so UI/dialog code is safe.
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    onReady(castContext)
                }
            }
            .addOnFailureListener(executor) { error ->
                warmingUp.set(false)
                Log.w(TAG, "CastContext unavailable", error)
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    onError(error)
                }
            }
    }

    private fun requestAsync(appContext: Context) {
        CastContext.getSharedInstance(appContext, executor)
            .addOnSuccessListener { castContext ->
                ready = castContext
                warmingUp.set(false)
                Log.i(TAG, "CastContext ready")
            }
            .addOnFailureListener { error ->
                warmingUp.set(false)
                Log.w(TAG, "CastContext warmup failed", error)
            }
    }
}

fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

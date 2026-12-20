package se.soundnav.app.data.image

import android.content.Context
import android.net.Uri
import coil.ImageLoader
import coil.disk.DiskCache
import coil.intercept.Interceptor
import coil.memory.MemoryCache
import coil.request.ImageResult
import okhttp3.Dispatcher
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient

/**
 * App-wide Coil loader.
 *
 * Subsonic cover URLs carry a fresh random salt (`s`) and token (`t`) every time
 * they are built, so the raw URL is a poor cache key: after each app start every
 * cover would miss the disk cache and be downloaded again. [StableCoverKeyInterceptor]
 * gives those requests a disk cache key without the auth parameters.
 *
 * Requests per host are capped so a fast scroll does not flood the server
 * (Navidrome answers bursts of artwork requests with HTTP 429).
 */
object SoundnavImageLoader {

    private const val MAX_REQUESTS_PER_HOST = 6
    private const val DISK_CACHE_BYTES = 256L * 1024 * 1024

    fun create(context: Context): ImageLoader {
        val appContext = context.applicationContext
        return ImageLoader.Builder(appContext)
            .okHttpClient {
                OkHttpClient.Builder()
                    .dispatcher(Dispatcher().apply { maxRequestsPerHost = MAX_REQUESTS_PER_HOST })
                    .build()
            }
            .memoryCache {
                MemoryCache.Builder(appContext)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(appContext.cacheDir.resolve("image_cache"))
                    .maxSizeBytes(DISK_CACHE_BYTES)
                    .build()
            }
            .components { add(StableCoverKeyInterceptor) }
            .build()
    }

    /** Cache key for a Subsonic cover URL with the per-request auth parameters removed. */
    fun stableCoverKey(url: String): String? {
        if (!url.contains("getCoverArt", ignoreCase = true)) return null
        val parsed = url.toHttpUrlOrNull() ?: return null
        return parsed.newBuilder()
            .removeAllQueryParameters("t")
            .removeAllQueryParameters("s")
            .removeAllQueryParameters("p")
            .build()
            .toString()
    }

    private object StableCoverKeyInterceptor : Interceptor {
        override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
            val request = chain.request
            if (request.diskCacheKey != null) return chain.proceed(request)
            val url = when (val data = request.data) {
                is String -> data
                is Uri -> data.toString()
                else -> null
            } ?: return chain.proceed(request)
            val key = stableCoverKey(url) ?: return chain.proceed(request)
            return chain.proceed(request.newBuilder().diskCacheKey(key).build())
        }
    }
}

package se.soundnav.app.data.audiobookshelf

import android.net.Uri
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.ResolvingDataSource

/**
 * Puts a currently valid Audiobookshelf token into audiobook stream URLs each time the player opens them.
 *
 * ABS 2.26+/3.x access tokens expire after about an hour, but a queued or long-playing book keeps the URL
 * (with `?token=`) it was given. The resolver runs on the player's loading thread, so renewing the token
 * there is fine. URLs of other servers and URLs without a token are left unchanged.
 */
@UnstableApi
internal class AbsStreamTokenResolver(private val repository: AudiobookshelfRepository) : ResolvingDataSource.Resolver {
    override fun resolveDataSpec(dataSpec: DataSpec): DataSpec {
        val uri = dataSpec.uri
        val old = runCatching { uri.getQueryParameter("token") }.getOrNull() ?: return dataSpec
        val fresh = repository.streamToken(uri.toString()) ?: return dataSpec
        if (fresh == old) return dataSpec
        return dataSpec.withUri(withToken(uri, fresh))
    }

    private fun withToken(uri: Uri, token: String): Uri {
        val builder = uri.buildUpon().clearQuery()
        uri.queryParameterNames.forEach { name ->
            if (name == "token") builder.appendQueryParameter(name, token)
            else uri.getQueryParameters(name).forEach { builder.appendQueryParameter(name, it) }
        }
        return builder.build()
    }
}

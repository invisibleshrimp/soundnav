package se.soundnav.app.ui.theme

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Covers are decoded this small for colour sampling; Palette needs no more. */
const val ACCENT_SAMPLE_SIZE_PX = 128

/** Build an [AccentPalette] from a cover-extracted color. */
fun AccentPalette.Companion.fromCoverAccent(accent: Color): AccentPalette {
    val onAccent = if (accent.luminance() > 0.55f) {
        Color(0xFF171419)
    } else {
        Color(0xFFFFFFFF)
    }
    return AccentPalette(
        accent = accent,
        onAccent = onAccent,
        accentLight = accent,
    )
}

/**
 * Extract a vibrant accent from artwork. Returns null when the URI is blank or extraction fails.
 */
suspend fun extractCoverAccentColor(context: Context, artworkUri: String?): Color? {
    if (artworkUri.isNullOrBlank()) return null
    return withContext(Dispatchers.IO) {
        runCatching {
            val loader = context.imageLoader
            val request = ImageRequest.Builder(context)
                .data(artworkUri)
                .size(ACCENT_SAMPLE_SIZE_PX)
                .allowHardware(false)
                .build()
            val result = loader.execute(request)
            val bitmap = (result as? SuccessResult)?.drawable
                .let { it as? BitmapDrawable }
                ?.bitmap
                ?: return@runCatching null
            val palette = Palette.from(bitmap).clearFilters().generate()
            val swatch = palette.vibrantSwatch
                ?: palette.lightVibrantSwatch
                ?: palette.mutedSwatch
                ?: palette.dominantSwatch
                ?: return@runCatching null
            Color(swatch.rgb)
        }.getOrNull()
    }
}

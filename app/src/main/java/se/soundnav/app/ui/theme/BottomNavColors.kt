package se.soundnav.app.ui.theme

import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import se.soundnav.app.data.local.SoundnavAccentColor

internal data class BottomNavColors(
    val container: Color,
    val content: Color,
    val selected: Color,
    val unselected: Color,
)

internal val isBottomNavBlurSupported: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

internal fun bottomNavColors(
    colors: SoundnavColors,
    preference: SoundnavAccentColor?,
    opacity: Float,
    accent: Color,
    blurEnabled: Boolean = false,
): BottomNavColors {
    // Leave the blur visible even when the user has selected an opaque bar.
    val maxOpacity = if (blurEnabled) 0.88f else 1f
    val container = (preference?.palette()?.accent ?: colors.bottomBar)
        .copy(alpha = opacity.coerceIn(0f, maxOpacity))
    val luminance = container.compositeOver(colors.background).luminance()
    val content = if (luminance >= 0.179f) Color.Black else Color.White
    val accentLuminance = accent.luminance()
    val contrast = (maxOf(luminance, accentLuminance) + 0.05f) /
        (minOf(luminance, accentLuminance) + 0.05f)
    return BottomNavColors(
        container = container,
        content = content,
        selected = if (preference == null || contrast >= 4.5f) accent else content,
        unselected = if (preference == null) colors.onSurfaceVariant else content,
    )
}

package se.soundnav.app.ui.theme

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

internal fun bottomNavColors(
    colors: SoundnavColors,
    preference: SoundnavAccentColor?,
    opacity: Float,
    accent: Color,
): BottomNavColors {
    val container = (preference?.palette()?.accent ?: colors.bottomBar)
        .copy(alpha = opacity.coerceIn(0f, 1f))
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

package se.soundnav.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalAccentPalette = staticCompositionLocalOf { DefaultAccentPalette }

data class SoundnavColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val onBackground: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val bottomBar: Color,
    val sheetContainer: Color,
    val sheetBorder: Color,
    val sheetDivider: Color,
    /** Filled controls such as settings dropdowns; contrasts against [surface]. */
    val controlContainer: Color,
    val mutedIconContainer: Color,
    val scrim: Color,
    val fullPlayerBaseScrim: Color,
    val fullPlayerAccentScrim: Float,
)

val AmoledSoundnavColors = SoundnavColors(
    isDark = true,
    background = Color(0xFF000000),
    surface = Color(0xFF0A0A0A),
    onBackground = Color(0xFFFFFFFF),
    onSurface = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0xFFB3B3B3),
    bottomBar = Color(0xFF000000),
    sheetContainer = Color(0xFF0A0A0A),
    sheetBorder = Color.White.copy(alpha = 0.06f),
    sheetDivider = Color.White.copy(alpha = 0.1f),
    controlContainer = Color(0xFF141414),
    mutedIconContainer = Color.White.copy(alpha = 0.08f),
    scrim = Color.Black.copy(alpha = 0.88f),
    fullPlayerBaseScrim = Color(0xE6000000),
    fullPlayerAccentScrim = 0.22f,
)

val DarkSoundnavColors = SoundnavColors(
    isDark = true,
    background = Color(0xFF121212),
    surface = Color(0xFF1E1E1E),
    onBackground = Color(0xFFFFFFFF),
    onSurface = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0xFFB3B3B3),
    bottomBar = Color(0xFF121212),
    sheetContainer = Color(0xFF1E1E1E),
    sheetBorder = Color.White.copy(alpha = 0.06f),
    sheetDivider = Color.White.copy(alpha = 0.1f),
    controlContainer = Color(0xFF2C2C2C),
    mutedIconContainer = Color.White.copy(alpha = 0.08f),
    scrim = Color.Black.copy(alpha = 0.82f),
    fullPlayerBaseScrim = Color(0xE0121212),
    fullPlayerAccentScrim = 0.22f,
)

val LightSoundnavColors = SoundnavColors(
    isDark = false,
    // Warm off-white: calmer than a cool grey behind white cards.
    background = Color(0xFFF5F4F0),
    surface = Color(0xFFFFFFFF),
    onBackground = Color(0xFF121212),
    onSurface = Color(0xFF121212),
    onSurfaceVariant = Color(0xFF5C5C66),
    bottomBar = Color(0xFFFFFFFF),
    sheetContainer = Color(0xFFFFFFFF),
    sheetBorder = Color.Black.copy(alpha = 0.08f),
    sheetDivider = Color.Black.copy(alpha = 0.1f),
    controlContainer = Color(0xFFECEAE4),
    mutedIconContainer = Color.Black.copy(alpha = 0.06f),
    scrim = Color.Black.copy(alpha = 0.45f),
    fullPlayerBaseScrim = Color(0xEAF3F1F6),
    fullPlayerAccentScrim = 0.14f,
)

val LocalSoundnavColors = staticCompositionLocalOf { DarkSoundnavColors }

/** App chrome background (scaffold, drawer, top bars). */
val PitchBlack: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalSoundnavColors.current.background

/** Elevated surfaces such as cards and chips. */
val DarkGray: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalSoundnavColors.current.surface

/** Soundnav brand accent used by primary actions and interactive controls. */
val SoundnavPurple: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAccentPalette.current.accent

/** Text and icon color on accent backgrounds. */
val OnSoundnavPurple: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAccentPalette.current.onAccent

/** Tint for compact icons and text accents on surfaces. */
val SoundnavPurpleLight: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAccentPalette.current.accentLight

/** Kept green so downloaded/offline markers stay visually distinct from the accent. */
val DownloadedGreen = Color(0xFF22C55E)

val TextPrimary: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalSoundnavColors.current.onSurface

val TextSecondary: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalSoundnavColors.current.onSurfaceVariant

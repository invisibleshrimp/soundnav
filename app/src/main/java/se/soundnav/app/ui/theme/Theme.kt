package se.soundnav.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import se.soundnav.app.data.local.ArtworkTreatment
import se.soundnav.app.data.local.BottomNavSelectionStyle
import se.soundnav.app.data.local.CoverCornerStyle
import se.soundnav.app.data.local.FullPlayerLookPreset
import se.soundnav.app.data.local.LibraryDensityLevel
import se.soundnav.app.data.local.MiniPlayerPlayButtonStyle
import se.soundnav.app.data.local.MotionIntensityLevel
import se.soundnav.app.data.local.NowPlayingIndicatorStyle
import se.soundnav.app.data.local.PlayerColorMode
import se.soundnav.app.data.local.SoundnavAccentColor
import se.soundnav.app.data.local.SoundnavOnAccentColor
import se.soundnav.app.data.local.SoundnavThemeMode
import se.soundnav.app.data.local.StatsChartTheme

@Composable
fun SoundnavTheme(
    accentColor: SoundnavAccentColor = SoundnavAccentColor.BLUE,
    onAccentColor: SoundnavOnAccentColor = SoundnavOnAccentColor.AUTO,
    themeMode: SoundnavThemeMode = SoundnavThemeMode.DARK,
    bottomNavOpacity: Float = 1f,
    libraryDensity: LibraryDensityLevel = LibraryDensityLevel.DEFAULT,
    motionIntensity: MotionIntensityLevel = MotionIntensityLevel.NORMAL,
    coverCornerStyle: CoverCornerStyle = CoverCornerStyle.SOFT,
    bottomNavSelectionStyle: BottomNavSelectionStyle = BottomNavSelectionStyle.ICON_TINT,
    artworkTreatment: ArtworkTreatment = ArtworkTreatment.FLAT,
    nowPlayingIndicatorStyle: NowPlayingIndicatorStyle = NowPlayingIndicatorStyle.ANIMATED_BARS,
    fullPlayerLook: FullPlayerLookPreset = FullPlayerLookPreset.DEFAULT,
    statsChartTheme: StatsChartTheme = StatsChartTheme.ACCENT,
    miniPlayerColorMode: PlayerColorMode = PlayerColorMode.FROM_COVER,
    miniPlayerSolidColor: SoundnavAccentColor = SoundnavAccentColor.BLUE,
    miniPlayerPlayButtonStyle: MiniPlayerPlayButtonStyle = MiniPlayerPlayButtonStyle.SQUARE,
    fullPlayerColorMode: PlayerColorMode = PlayerColorMode.FROM_COVER,
    fullPlayerSolidColor: SoundnavAccentColor = SoundnavAccentColor.BLUE,
    /** When set (match accent to cover), replaces the preference accent palette. */
    coverAccentOverride: Color? = null,
    content: @Composable () -> Unit,
) {
    val preferencePalette = accentColor.palette(onAccentColor)
    val palette = coverAccentOverride?.let { AccentPalette.fromCoverAccent(it) } ?: preferencePalette
    val useDarkTheme = when (themeMode) {
        SoundnavThemeMode.DARK,
        SoundnavThemeMode.AMOLED,
        -> true
        SoundnavThemeMode.LIGHT -> false
        SoundnavThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colors = when (themeMode) {
        SoundnavThemeMode.AMOLED -> AmoledSoundnavColors
        SoundnavThemeMode.LIGHT -> LightSoundnavColors
        SoundnavThemeMode.SYSTEM -> if (isSystemInDarkTheme()) DarkSoundnavColors else LightSoundnavColors
        SoundnavThemeMode.DARK -> DarkSoundnavColors
    }
    val colorScheme = if (useDarkTheme) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = colors.background,
            onBackground = colors.onBackground,
            surface = colors.surface,
            onSurface = colors.onSurface,
            onSurfaceVariant = colors.onSurfaceVariant,
            secondary = colors.onSurfaceVariant,
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = colors.background,
            onBackground = colors.onBackground,
            surface = colors.surface,
            onSurface = colors.onSurface,
            onSurfaceVariant = colors.onSurfaceVariant,
            secondary = colors.onSurfaceVariant,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            window.statusBarColor = colors.background.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = colors.bottomBar
                .copy(alpha = bottomNavOpacity.coerceIn(0f, 1f))
                .toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !colors.isDark
                isAppearanceLightNavigationBars = !colors.isDark
            }
        }
    }

    CompositionLocalProvider(
        LocalAccentPalette provides palette,
        LocalSoundnavColors provides colors,
        LocalLibraryDensity provides libraryDensity,
        LocalMotionIntensity provides motionIntensity,
        LocalCoverCornerStyle provides coverCornerStyle,
        LocalBottomNavSelectionStyle provides bottomNavSelectionStyle,
        LocalArtworkTreatment provides artworkTreatment,
        LocalNowPlayingIndicatorStyle provides nowPlayingIndicatorStyle,
        LocalFullPlayerLook provides fullPlayerLook,
        LocalStatsChartTheme provides statsChartTheme,
        LocalMiniPlayerColorMode provides miniPlayerColorMode,
        LocalMiniPlayerSolidColor provides miniPlayerSolidColor,
        LocalMiniPlayerPlayButtonStyle provides miniPlayerPlayButtonStyle,
        LocalFullPlayerColorMode provides fullPlayerColorMode,
        LocalFullPlayerSolidColor provides fullPlayerSolidColor,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}

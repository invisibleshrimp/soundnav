package se.soundnav.app.ui.theme

import android.app.Activity
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import se.soundnav.app.data.local.AccentSource
import se.soundnav.app.data.local.AppearanceOptions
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

val LocalAppearanceOptions = staticCompositionLocalOf { AppearanceOptions() }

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
    appearance: AppearanceOptions = AppearanceOptions(),
    animationsEnabled: Boolean = true,
    drawHomeBehindStatusBar: Boolean = false,
    content: @Composable () -> Unit,
) {
    val preferencePalette = accentColor.palette(onAccentColor)
    val useDarkTheme = when (themeMode) {
        SoundnavThemeMode.DARK,
        SoundnavThemeMode.AMOLED,
        -> true
        SoundnavThemeMode.LIGHT -> false
        SoundnavThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val context = LocalContext.current
    val accentOverride = coverAccentOverride ?: when (appearance.accentSource) {
        AccentSource.PALETTE -> null
        AccentSource.CUSTOM -> AppearanceOptions.normalizeAccentHex(appearance.customAccent)
            ?.let { Color(0xFF000000L or it.toLong(16)) }
        AccentSource.ANDROID -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (useDarkTheme) dynamicDarkColorScheme(context).primary
            else dynamicLightColorScheme(context).primary
        } else {
            null
        }
    }
    val palette = when {
        accentOverride == null && !appearance.highContrast -> preferencePalette
        else -> {
            val accent = accentOverride ?: preferencePalette.accent
            val automatic = if (accent.luminance() >= 0.179f) Color.Black else Color.White
            val onAccent = if (appearance.highContrast) automatic else when (onAccentColor) {
                SoundnavOnAccentColor.AUTO -> automatic
                else -> preferencePalette.onAccent
            }
            AccentPalette(accent, onAccent)
        }
    }
    val baseColors = when (themeMode) {
        SoundnavThemeMode.AMOLED -> AmoledSoundnavColors
        SoundnavThemeMode.LIGHT -> LightSoundnavColors
        SoundnavThemeMode.SYSTEM -> if (isSystemInDarkTheme()) DarkSoundnavColors else LightSoundnavColors
        SoundnavThemeMode.DARK -> DarkSoundnavColors
    }
    val colors = if (appearance.highContrast) baseColors.copy(
        onSurfaceVariant = baseColors.onSurface,
        sheetBorder = baseColors.onSurface.copy(alpha = 0.65f),
        sheetDivider = baseColors.onSurface.copy(alpha = 0.55f),
    ) else baseColors
    val baseDensity = LocalDensity.current
    val density = if (appearance.textSizePercent == 100) baseDensity else Density(
        density = baseDensity.density,
        fontScale = baseDensity.fontScale * appearance.textSizePercent / 100f,
    )
    val baseColorScheme = if (useDarkTheme) {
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

    val colorScheme = if (appearance.highContrast) baseColorScheme.copy(outline = colors.onSurface)
    else baseColorScheme

    val bottomNav = bottomNavColors(
        colors,
        appearance.bottomNavColor,
        bottomNavOpacity,
        palette.accent,
        blurEnabled = isBottomNavBlurSupported && appearance.bottomNavBlur,
    )
    val view = LocalView.current
    val window = if (view.isInEditMode) null else (view.context as? Activity)?.window
    if (window != null) {
        val legacyEdgeToEdge = drawHomeBehindStatusBar && Build.VERSION.SDK_INT < 35
        if (legacyEdgeToEdge) {
            DisposableEffect(window) {
                val cutoutMode = if (Build.VERSION.SDK_INT >= 28) window.attributes.layoutInDisplayCutoutMode else null
                val enforceContrast = if (Build.VERSION.SDK_INT >= 29) window.isStatusBarContrastEnforced else null
                WindowCompat.setDecorFitsSystemWindows(window, false)
                if (Build.VERSION.SDK_INT >= 28) {
                    window.attributes = window.attributes.apply {
                        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                }
                if (Build.VERSION.SDK_INT >= 29) window.isStatusBarContrastEnforced = false
                onDispose {
                    WindowCompat.setDecorFitsSystemWindows(window, true)
                    if (Build.VERSION.SDK_INT >= 28 && cutoutMode != null) {
                        window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = cutoutMode }
                    }
                    if (Build.VERSION.SDK_INT >= 29 && enforceContrast != null) {
                        window.isStatusBarContrastEnforced = enforceContrast
                    }
                }
            }
        }
        SideEffect {
            @Suppress("DEPRECATION")
            window.statusBarColor = (if (drawHomeBehindStatusBar) Color.Transparent else colors.background).toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = (if (legacyEdgeToEdge) Color.Transparent else bottomNav.container).toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !colors.isDark
                isAppearanceLightNavigationBars = bottomNav.content == Color.Black
            }
        }
    }

    CompositionLocalProvider(
        LocalAppearanceOptions provides appearance,
        LocalDensity provides density,
        LocalAnimationsEnabled provides animationsEnabled,
        LocalAccentPalette provides palette,
        LocalSoundnavColors provides colors,
        LocalLibraryDensity provides libraryDensity,
        LocalMotionIntensity provides motionIntensity,
        LocalCoverCornerStyle provides coverCornerStyle,
        LocalBottomNavSelectionStyle provides bottomNavSelectionStyle,
        LocalArtworkTreatment provides artworkTreatment,
        LocalNowPlayingIndicatorStyle provides
            if (animationsEnabled) nowPlayingIndicatorStyle else NowPlayingIndicatorStyle.STATIC_DOT,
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
            typography = appearance.font.typography(),
            content = content,
        )
    }
}

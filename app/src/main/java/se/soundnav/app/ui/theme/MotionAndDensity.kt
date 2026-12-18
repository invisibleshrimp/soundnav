package se.soundnav.app.ui.theme

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
import se.soundnav.app.data.local.StatsChartTheme
import kotlin.math.roundToInt

val LocalLibraryDensity = staticCompositionLocalOf { LibraryDensityLevel.DEFAULT }

val LocalAnimationsEnabled = staticCompositionLocalOf { true }

val LocalMotionIntensity = staticCompositionLocalOf { MotionIntensityLevel.NORMAL }

val LocalCoverCornerStyle = staticCompositionLocalOf { CoverCornerStyle.SOFT }

val LocalBottomNavSelectionStyle =
    staticCompositionLocalOf { BottomNavSelectionStyle.ICON_TINT }

val LocalArtworkTreatment = staticCompositionLocalOf { ArtworkTreatment.FLAT }

val LocalNowPlayingIndicatorStyle =
    staticCompositionLocalOf { NowPlayingIndicatorStyle.ANIMATED_BARS }

val LocalFullPlayerLook = staticCompositionLocalOf { FullPlayerLookPreset.DEFAULT }

val LocalStatsChartTheme = staticCompositionLocalOf { StatsChartTheme.ACCENT }

val LocalMiniPlayerColorMode = staticCompositionLocalOf { PlayerColorMode.FROM_COVER }

val LocalMiniPlayerSolidColor = staticCompositionLocalOf { SoundnavAccentColor.BLUE }

val LocalMiniPlayerPlayButtonStyle =
    staticCompositionLocalOf { MiniPlayerPlayButtonStyle.SQUARE }

val LocalFullPlayerColorMode = staticCompositionLocalOf { PlayerColorMode.FROM_COVER }

val LocalFullPlayerSolidColor = staticCompositionLocalOf { SoundnavAccentColor.BLUE }

val LibraryDensityLevel.coverGridMinSize: Dp
    get() = coverGridMinSizeDp.dp

val LibraryDensityLevel.coverCornerRadius: Dp
    get() = coverCornerRadiusDp.dp

val LibraryDensityLevel.homeMediaCorner: Dp
    get() = homeMediaCornerDp.dp

val LibraryDensityLevel.continueCoverWidth: Dp
    get() = continueCoverWidthDp.dp

val LibraryDensityLevel.continueCoverHeight: Dp
    get() = continueCoverHeightDp.dp

/** Cover corner after applying Plus [CoverCornerStyle] override. */
val resolvedCoverCornerRadius: Dp
    @Composable
    @ReadOnlyComposable
    get() {
        val density = LocalLibraryDensity.current
        val style = LocalCoverCornerStyle.current
        return style.resolveRadiusDp(density).dp
    }

/** Home media corner: Plus style overrides density when not soft. */
val resolvedHomeMediaCorner: Dp
    @Composable
    @ReadOnlyComposable
    get() {
        val density = LocalLibraryDensity.current
        val style = LocalCoverCornerStyle.current
        return when (style) {
            CoverCornerStyle.SOFT -> density.homeMediaCorner
            CoverCornerStyle.SHARP -> style.fixedRadiusDp!!.dp
            CoverCornerStyle.ROUND -> style.fixedRadiusDp!!.dp
        }
    }

@Composable
@ReadOnlyComposable
fun motionDurationMillis(baseMillis: Int): Int {
    val scaled = (baseMillis * LocalMotionIntensity.current.durationScale).roundToInt()
    return scaled.coerceAtLeast(1)
}

@Composable
@ReadOnlyComposable
fun <T> motionTween(
    durationMillis: Int,
    delayMillis: Int = 0,
    easing: Easing = FastOutSlowInEasing,
): TweenSpec<T> {
    return tween(
        durationMillis = motionDurationMillis(durationMillis),
        delayMillis = delayMillis,
        easing = easing,
    )
}

@Composable
@ReadOnlyComposable
fun motionSpring(
    dampingRatio: Float = Spring.DampingRatioNoBouncy,
    stiffness: Float = Spring.StiffnessMedium,
): androidx.compose.animation.core.SpringSpec<Float> {
    val intensity = LocalMotionIntensity.current
    val effectiveDamping = when {
        !intensity.allowBounce -> Spring.DampingRatioNoBouncy
        intensity == MotionIntensityLevel.PLAYFUL &&
            dampingRatio > Spring.DampingRatioMediumBouncy -> Spring.DampingRatioMediumBouncy
        intensity == MotionIntensityLevel.PLAYFUL &&
            dampingRatio == Spring.DampingRatioNoBouncy -> Spring.DampingRatioLowBouncy
        else -> dampingRatio
    }
    val effectiveStiffness = when (intensity) {
        MotionIntensityLevel.REDUCED -> stiffness.coerceAtLeast(Spring.StiffnessMedium)
        MotionIntensityLevel.PLAYFUL -> stiffness * 0.85f
        MotionIntensityLevel.NORMAL, MotionIntensityLevel.SYSTEM, MotionIntensityLevel.OFF -> stiffness
    }
    return spring(dampingRatio = effectiveDamping, stiffness = effectiveStiffness)
}

/** Bottom-nav tap bounce: skipped when motion is reduced. */
@Composable
@ReadOnlyComposable
fun motionAllowsBounce(): Boolean = LocalAnimationsEnabled.current && LocalMotionIntensity.current.allowBounce

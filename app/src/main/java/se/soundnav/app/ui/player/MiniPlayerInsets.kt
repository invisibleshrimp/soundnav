package se.soundnav.app.ui.player

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import se.soundnav.app.data.local.MiniPlayerStyle
import se.soundnav.app.ui.theme.SoundnavSpacing

private val MiniPlayerHeight = 70.dp

private val MiniPlayerCompactHeight = 56.dp
val MiniPlayerFloatingMargin = 8.dp

@Composable
internal fun miniPlayerBarHeight(style: MiniPlayerStyle, compact: Boolean) = with(LocalDensity.current) {
    val typography = MaterialTheme.typography
    val isPill = style == MiniPlayerStyle.PILL
    val singleTitleLine = compact && !isPill
    val title = if (singleTitleLine) typography.bodyMedium else typography.bodyLarge
    val artistHeight = if (singleTitleLine) 0.dp else typography.labelMedium.lineHeight.toDp()
    val outputHeight = if (isPill) 0.dp else maxOf(12.dp, typography.labelSmall.lineHeight.toDp())
    val minimumHeight = when {
        isPill -> MiniPlayerDockedFabSize
        compact -> MiniPlayerCompactHeight
        else -> MiniPlayerHeight
    }
    val textHeight = title.lineHeight.toDp() + artistHeight + outputHeight
    maxOf(minimumHeight, textHeight + SoundnavSpacing.Xs * 2 + 2.dp)
}

/** Extra bottom inset so lists can scroll clear of the floating mini-player. */
val LocalMiniPlayerOverlap = staticCompositionLocalOf { 0.dp }

package se.soundnav.app.ui.player

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

val MiniPlayerHeight = 70.dp
val MiniPlayerFloatingMargin = 8.dp

/** Extra bottom inset so lists can scroll clear of the floating mini-player. */
val LocalMiniPlayerOverlap = staticCompositionLocalOf { 0.dp }

package se.soundnav.app.ui.player

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

val MiniPlayerHeight = 70.dp

/** Height of the compact mini-player (Settings → Players → Compact mini player). */
val MiniPlayerCompactHeight = 56.dp
val MiniPlayerFloatingMargin = 8.dp

/** Current mini-player bar height: [MiniPlayerHeight] or [MiniPlayerCompactHeight]. */
val LocalMiniPlayerHeight = staticCompositionLocalOf { MiniPlayerHeight }

/** Extra bottom inset so lists can scroll clear of the floating mini-player. */
val LocalMiniPlayerOverlap = staticCompositionLocalOf { 0.dp }

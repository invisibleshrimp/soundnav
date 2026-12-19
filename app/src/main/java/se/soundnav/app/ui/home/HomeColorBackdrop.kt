package se.soundnav.app.ui.home

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import se.soundnav.app.data.local.HomeBackdropStyle
import se.soundnav.app.ui.theme.SoundnavPurple

/** The three glow colours (top right, top left, lower left) of a backdrop style. */
internal fun HomeBackdropStyle.glowColors(accent: Color): List<Color> = when (this) {
    HomeBackdropStyle.AURORA -> listOf(
        lerp(Color(0xFF7D6EAF), SoundnavPurple, 0.24f),
        Color(0xFFC17A69),
        lerp(Color(0xFF2E8691), SoundnavPurple, 0.22f),
    )
    HomeBackdropStyle.SUNSET -> listOf(Color(0xFFC0577A), Color(0xFFE0955A), Color(0xFF8E5BB0))
    HomeBackdropStyle.OCEAN -> listOf(Color(0xFF3A6FC4), Color(0xFF5B4FB0), Color(0xFF2FA3B5))
    HomeBackdropStyle.FOREST -> listOf(Color(0xFF3F8F5E), Color(0xFF9AAE4A), Color(0xFF2E7F86))
    HomeBackdropStyle.BERRY -> listOf(Color(0xFFA0447E), Color(0xFFD06A8C), Color(0xFF5E4AB0))
    HomeBackdropStyle.EMBER -> listOf(Color(0xFFC2483E), Color(0xFFE0A040), Color(0xFFA0506A))
    HomeBackdropStyle.ACCENT -> listOf(
        accent,
        lerp(accent, Color.White, 0.28f),
        lerp(accent, Color.Black, 0.25f),
    )
}

/** Soft colour fields fade into the page background, independently of the scrolling feed. */
internal fun Modifier.homeColorBackdrop(
    background: Color,
    isDark: Boolean,
    style: HomeBackdropStyle = HomeBackdropStyle.AURORA,
    accent: Color = SoundnavPurple,
): Modifier {
    val (first, second, third) = style.glowColors(accent)
    return drawWithCache {
        if (size.width <= 0f || size.height <= 0f) {
            onDrawBehind { drawRect(background) }
        } else {
            val depth = minOf(size.height, 400.dp.toPx())
            val area = Size(size.width, depth)
            val strength = if (isDark) 1f else 0.62f
            val radius = maxOf(size.width * 0.56f, depth * 0.58f)
            fun glow(color: Color, alpha: Float, x: Float, y: Float, scale: Float = 1f): Brush {
                val peak = alpha * strength
                return Brush.radialGradient(
                    0f to color.copy(alpha = peak),
                    0.52f to color.copy(alpha = peak * 0.57f),
                    1f to color.copy(alpha = 0f),
                    center = Offset(size.width * x, depth * y),
                    radius = radius * scale,
                )
            }
            val topRight = glow(first, 0.57f, 0.66f, -0.07f, 1.22f)
            val topLeft = glow(second, 0.47f, 0.22f, 0.11f, 0.82f)
            val lower = glow(third, 0.52f, 0.21f, 0.58f)
            val fade = Brush.verticalGradient(
                0f to background.copy(alpha = 0f),
                0.37f to background.copy(alpha = 0f),
                0.74f to background.copy(alpha = 0.58f),
                1f to background,
                endY = depth,
            )
            onDrawBehind {
                drawRect(background)
                drawRect(topRight, size = area)
                drawRect(topLeft, size = area)
                drawRect(lower, size = area)
                drawRect(fade, size = area)
            }
        }
    }
}

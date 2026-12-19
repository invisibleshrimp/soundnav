package se.soundnav.app.ui.home

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

/** Soft colour fields fade into the page background, independently of the scrolling feed. */
internal fun Modifier.homeColorBackdrop(background: Color, accent: Color, isDark: Boolean): Modifier =
    drawWithCache {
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
            val violet = glow(lerp(Color(0xFF7D6EAF), accent, 0.24f), 0.57f, 0.66f, -0.07f, 1.22f)
            val warm = glow(Color(0xFFC17A69), 0.47f, 0.22f, 0.11f, 0.82f)
            val cyan = glow(lerp(Color(0xFF2E8691), accent, 0.22f), 0.52f, 0.21f, 0.58f)
            val fade = Brush.verticalGradient(
                0f to background.copy(alpha = 0f),
                0.37f to background.copy(alpha = 0f),
                0.74f to background.copy(alpha = 0.58f),
                1f to background,
                endY = depth,
            )
            onDrawBehind {
                drawRect(background)
                drawRect(violet, size = area)
                drawRect(warm, size = area)
                drawRect(cyan, size = area)
                drawRect(fade, size = area)
            }
        }
    }

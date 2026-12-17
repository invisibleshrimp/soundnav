package se.soundnav.app.ui.common

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

fun genreGradient(name: String): Pair<Color, Color> {
    val palette = listOf(
        Color(0xFFE91E63) to Color(0xFFC2185B), // deep magenta
        Color(0xFFAB47BC) to Color(0xFF8E24AA), // bright purple
        Color(0xFF66BB6A) to Color(0xFF43A047), // vibrant green
        Color(0xFF4FC3F7) to Color(0xFF29B6F6), // sky blue
        Color(0xFFFF7043) to Color(0xFFF4511E), // warm orange
        Color(0xFF7E57C2) to Color(0xFF5E35B1), // violet
    )
    return palette[(name.lowercase().hashCode() and Int.MAX_VALUE) % palette.size]
}

fun genreIcon(name: String): ImageVector = when {
    name.contains("podcast", ignoreCase = true) -> Icons.Default.Mic
    name.contains("jazz", ignoreCase = true) -> Icons.Default.Headset
    else -> Icons.Default.MusicNote
}

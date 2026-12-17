package se.soundnav.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import se.soundnav.app.data.local.StatsChartTheme

data class StatsChartPalette(
    val fill: Color,
    val peakFill: Color,
)

fun StatsChartTheme.toPalette(accentPeak: Color): StatsChartPalette {
    return when (this) {
        StatsChartTheme.ACCENT -> StatsChartPalette(
            fill = accentPeak.copy(alpha = 0.55f),
            peakFill = accentPeak,
        )
        StatsChartTheme.MONO -> StatsChartPalette(
            fill = Color(0xFF9A9AA3).copy(alpha = 0.55f),
            peakFill = Color(0xFFCFCFD6),
        )
        StatsChartTheme.SUNSET -> StatsChartPalette(
            fill = Color(0xFFFF8F7A).copy(alpha = 0.55f),
            peakFill = Color(0xFFFFB38A),
        )
        StatsChartTheme.OCEAN -> StatsChartPalette(
            fill = Color(0xFF5EEAD4).copy(alpha = 0.55f),
            peakFill = Color(0xFF67E8F9),
        )
    }
}

@Composable
@ReadOnlyComposable
fun statsChartPalette(): StatsChartPalette {
    return LocalStatsChartTheme.current.toPalette(accentPeak = SoundnavPurpleLight)
}

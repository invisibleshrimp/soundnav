package se.soundnav.app.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test
import se.soundnav.app.data.local.SoundnavAccentColor

class BottomNavColorsTest {
    @Test
    fun usesTheThemeDefaultAndKeepsTheOriginalTabColours() {
        val accent = Color.Blue
        val palette = bottomNavColors(DarkSoundnavColors, null, 0.6f, accent)
        assertEquals(DarkSoundnavColors.bottomBar.copy(alpha = 0.6f), palette.container)
        assertEquals(accent, palette.selected)
        assertEquals(DarkSoundnavColors.onSurfaceVariant, palette.unselected)
    }

    @Test
    fun choosesLegibleTabColoursWhenThePaletteColourMatchesTheAccent() {
        val light = SoundnavAccentColor.WHITE
        val palette = bottomNavColors(DarkSoundnavColors, light, 1f, light.palette().accent)
        assertEquals(light.palette().accent, palette.container)
        assertEquals(Color.Black, palette.content)
        assertEquals(Color.Black, palette.selected)
        assertEquals(Color.Black, palette.unselected)
    }

    @Test
    fun blurMakesAnOpaqueBarTranslucentAndRespectsLowerOpacity() {
        val opaque = bottomNavColors(DarkSoundnavColors, null, 1f, Color.Blue, blurEnabled = true)
        val translucent = bottomNavColors(DarkSoundnavColors, null, 0.52f, Color.Blue, blurEnabled = true)
        assertEquals(0.88f, opaque.container.alpha, 0.01f)
        assertEquals(0.52f, translucent.container.alpha, 0.01f)
    }

    @Test
    fun contrastAccountsForTheThemeBehindATranslucentBar() {
        val palette = bottomNavColors(LightSoundnavColors, SoundnavAccentColor.BLACK, 0.1f, Color.White)
        assertEquals(0.1f, palette.container.alpha, 0.01f)
        assertEquals(Color.Black, palette.content)
    }
}

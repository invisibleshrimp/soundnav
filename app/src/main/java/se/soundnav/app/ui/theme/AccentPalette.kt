package se.soundnav.app.ui.theme

import androidx.compose.ui.graphics.Color
import se.soundnav.app.data.local.SoundnavAccentColor
import se.soundnav.app.data.local.SoundnavOnAccentColor

data class AccentPalette(
    val accent: Color,
    val onAccent: Color,
    val accentLight: Color = accent,
) {
    companion object
}

fun SoundnavAccentColor.palette(
    onAccentOverride: SoundnavOnAccentColor = SoundnavOnAccentColor.AUTO,
): AccentPalette {
    val base = basePalette()
    return when (onAccentOverride) {
        SoundnavOnAccentColor.AUTO -> base
        SoundnavOnAccentColor.BLACK -> base.copy(onAccent = Color(0xFF171419))
        SoundnavOnAccentColor.WHITE -> base.copy(onAccent = Color(0xFFFFFFFF))
        SoundnavOnAccentColor.GREY -> base.copy(onAccent = Color(0xFF6E6E76))
    }
}

fun SoundnavOnAccentColor.swatchColor(
    accent: SoundnavAccentColor = SoundnavAccentColor.BLUE,
): Color {
    return when (this) {
        SoundnavOnAccentColor.AUTO -> accent.basePalette().onAccent
        SoundnavOnAccentColor.BLACK -> Color(0xFF171419)
        SoundnavOnAccentColor.WHITE -> Color(0xFFFFFFFF)
        SoundnavOnAccentColor.GREY -> Color(0xFF6E6E76)
    }
}

private fun SoundnavAccentColor.basePalette(): AccentPalette = when (this) {
    SoundnavAccentColor.PINK -> AccentPalette(
        accent = Color(0xFFFFABF3),
        onAccent = Color(0xFF5A005A),
    )
    SoundnavAccentColor.BLUE -> AccentPalette(
        accent = Color(0xFF7EC8FF),
        onAccent = Color(0xFF003D6B),
    )
    SoundnavAccentColor.MINT -> AccentPalette(
        accent = Color(0xFF7EFFC8),
        onAccent = Color(0xFF004D2E),
    )
    SoundnavAccentColor.ORANGE -> AccentPalette(
        accent = Color(0xFFFFB38A),
        onAccent = Color(0xFF5C2200),
    )
    SoundnavAccentColor.LAVENDER -> AccentPalette(
        accent = Color(0xFFC9A0FF),
        onAccent = Color(0xFF3B1068),
    )
    SoundnavAccentColor.GREEN -> AccentPalette(
        accent = Color(0xFF1DB954),
        onAccent = Color(0xFF052E16),
    )
    SoundnavAccentColor.RED -> AccentPalette(
        accent = Color(0xFFFF5C6C),
        onAccent = Color(0xFF4A0010),
    )
    SoundnavAccentColor.YELLOW -> AccentPalette(
        accent = Color(0xFFC99611),
        onAccent = Color(0xFFFFFFFF),
        accentLight = Color(0xFFB58508),
    )
    SoundnavAccentColor.TEAL -> AccentPalette(
        accent = Color(0xFF5EEAD4),
        onAccent = Color(0xFF003D36),
    )
    SoundnavAccentColor.CORAL -> AccentPalette(
        accent = Color(0xFFFF8F7A),
        onAccent = Color(0xFF4A1208),
    )
    SoundnavAccentColor.INDIGO -> AccentPalette(
        accent = Color(0xFF9BB0FF),
        onAccent = Color(0xFF1A2268),
    )
    SoundnavAccentColor.CYAN -> AccentPalette(
        accent = Color(0xFF67E8F9),
        onAccent = Color(0xFF083344),
    )
    SoundnavAccentColor.LIME -> AccentPalette(
        accent = Color(0xFFBEF264),
        onAccent = Color(0xFF1A2E05),
    )
    SoundnavAccentColor.WHITE -> AccentPalette(
        accent = Color(0xFFF5F5F7),
        onAccent = Color(0xFF171419),
        accentLight = Color(0xFFE8E8EC),
    )
    SoundnavAccentColor.GREY -> AccentPalette(
        accent = Color(0xFF9A9AA3),
        onAccent = Color(0xFF171419),
        accentLight = Color(0xFF8A8A94),
    )
    SoundnavAccentColor.BLACK -> AccentPalette(
        accent = Color(0xFF171419),
        onAccent = Color(0xFFFFFFFF),
        accentLight = Color(0xFF2A2730),
    )
}

val DefaultAccentPalette = SoundnavAccentColor.BLUE.palette()

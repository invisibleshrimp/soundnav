package se.soundnav.app.data.local

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class AccentSource { PALETTE, ANDROID, CUSTOM }

enum class PlayerBackdrop { PRESET, SOLID, COVER_TINT, BLURRED_COVER }

enum class PlayerLayout { STANDARD, LARGE_ARTWORK, CHAPTER_FOCUS }

/** Typeface used across the whole app. All three are bundled under the SIL Open Font License. */
enum class AppFont { PLUS_JAKARTA_SANS, INTER, MANROPE }

/** How listening progress is drawn on audiobook cards and rows. */
enum class AudiobookProgressStyle { LABELED_BAR, THIN_BAR, PERCENT_BADGE, RING, HIDDEN }

/** Fill colour of audiobook progress indicators. */
enum class AudiobookProgressColor { ACCENT, WHITE, GREEN }

/** Height of the bottom navigation bar, in dp. */
enum class BottomNavHeight(val heightDp: Int) { LOW(48), MEDIUM(56), HIGH(68) }

@Serializable
data class AppearanceOptions(
    val textSizePercent: Int = 100,
    val highContrast: Boolean = false,
    val accentSource: AccentSource = AccentSource.PALETTE,
    val customAccent: String = "7EC8FF",
    val backdrop: PlayerBackdrop = PlayerBackdrop.PRESET,
    val musicPlayerLayout: PlayerLayout = PlayerLayout.STANDARD,
    val audiobookPlayerLayout: PlayerLayout = PlayerLayout.STANDARD,
    val musicDensity: LibraryDensityLevel? = null,
    val audiobookDensity: LibraryDensityLevel? = null,
    val font: AppFont = AppFont.PLUS_JAKARTA_SANS,
    val bottomNavHeight: BottomNavHeight = BottomNavHeight.MEDIUM,
    val audiobookProgressStyle: AudiobookProgressStyle = AudiobookProgressStyle.LABELED_BAR,
    val audiobookProgressColor: AudiobookProgressColor = AudiobookProgressColor.ACCENT,
    /** Draw the white rounded box behind the now-playing indicator (bars, dots, paused icon). */
    val nowPlayingIndicatorBackground: Boolean = true,
) {
    internal fun encode(): String = json.encodeToString(this)

    companion object {
        val textSizes = listOf(100, 115, 130, 150)
        private val hexColor = Regex("[0-9A-F]{6}")
        private val json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
        }

        internal fun decode(raw: String?): AppearanceOptions {
            val options = raw?.let { runCatching { json.decodeFromString<AppearanceOptions>(it) }.getOrNull() }
                ?: return AppearanceOptions()
            return options.copy(
                textSizePercent = options.textSizePercent.takeIf { it in textSizes } ?: 100,
                customAccent = normalizeAccentHex(options.customAccent) ?: "7EC8FF",
            )
        }

        fun normalizeAccentHex(input: String): String? =
            input.trim().removePrefix("#").uppercase().takeIf(hexColor::matches)
    }
}

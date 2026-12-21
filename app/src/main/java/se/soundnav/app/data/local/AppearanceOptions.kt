package se.soundnav.app.data.local

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import se.soundnav.app.R

enum class AccentSource { PALETTE, ANDROID, CUSTOM }

enum class PlayerBackdrop { PRESET, SOLID, COVER_TINT, BLURRED_COVER }

enum class PlayerLayout { STANDARD, LARGE_ARTWORK, CHAPTER_FOCUS }

enum class PlayerTimeDisplay(val labelRes: Int) {
    TRACK_REMAINING(R.string.player_time_track_remaining),
    ELAPSED_AND_TOTAL(R.string.player_time_elapsed_total),
    CHAPTER_REMAINING(R.string.player_time_chapter_remaining),
    BOOK_REMAINING(R.string.player_time_book_remaining),
    ;

    companion object {
        fun options(isAudiobook: Boolean): List<PlayerTimeDisplay> =
            if (isAudiobook) entries else listOf(TRACK_REMAINING, ELAPSED_AND_TOTAL)
    }
}

enum class PlayerShortcut(val labelRes: Int) {
    SPEED(R.string.player_speed),
    SLEEP(R.string.player_sleep),
    SHUFFLE(R.string.appearance_shortcut_shuffle),
    REPEAT(R.string.player_repeat_label_off),
    CHAPTERS(R.string.player_chapters),
    BOOKMARKS(R.string.player_bookmarks),
    LYRICS(R.string.player_lyrics),
    QUEUE(R.string.player_up_next),
    ;

    companion object {
        fun defaults(isAudiobook: Boolean): List<PlayerShortcut> = if (isAudiobook) {
            listOf(SPEED, SLEEP, CHAPTERS, BOOKMARKS, QUEUE)
        } else {
            listOf(SPEED, SLEEP, SHUFFLE, REPEAT, LYRICS, QUEUE)
        }
    }
}

/** Typeface used across the whole app. All three are bundled under the SIL Open Font License. */
enum class AppFont { PLUS_JAKARTA_SANS, INTER, MANROPE }

/** How listening progress is drawn on audiobook cards and rows. */
enum class AudiobookProgressStyle { LABELED_BAR, THIN_BAR, PERCENT_BADGE, RING, HIDDEN }

/** Fill colour of audiobook progress indicators. */
enum class AudiobookProgressColor { ACCENT, WHITE, GREEN }

/** Colour set of the soft colour backdrop on Home. ACCENT follows the app's accent colour. */
enum class HomeBackdropStyle { AURORA, SUNSET, OCEAN, FOREST, BERRY, EMBER, ACCENT }

/** Bottom menus (item actions, pickers): shape behind each row icon. NONE draws the bare icon. */
enum class MenuIconShape { ROUNDED, CIRCLE, SQUARE, NONE }

/** Bottom menus: colour of row icons and their backgrounds. COLORFUL gives each action its own hue. */
enum class MenuIconColor { MUTED, ACCENT_TINT, ACCENT, COLORFUL }

/** Bottom menus: icon size and its background box, in dp. */
enum class MenuIconSize(val iconDp: Int, val boxDp: Int) { SMALL(20, 40), MEDIUM(24, 48), LARGE(28, 56) }

/** Bottom menus: vertical padding of each row, in dp. */
enum class MenuRowSpacing(val verticalDp: Int) { COMPACT(6), DEFAULT(12), SPACIOUS(18) }

/** Bottom menus: top corner radius of the sheet, in dp. */
enum class MenuCorners(val radiusDp: Int) { SMALL(16), MEDIUM(32), LARGE(44) }

/** Bottom menus: strength of the dimmed backdrop behind the sheet. */
enum class MenuScrim(val alpha: Float) { LIGHT(0.55f), DEFAULT(1f), DARK(1.25f) }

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
    val bottomNavColor: SoundnavAccentColor? = null,
    val homeColorBackdrop: Boolean = false,
    val homeBackdropStyle: HomeBackdropStyle = HomeBackdropStyle.AURORA,
    val menuIconShape: MenuIconShape = MenuIconShape.ROUNDED,
    val menuIconColor: MenuIconColor = MenuIconColor.MUTED,
    val menuIconSize: MenuIconSize = MenuIconSize.MEDIUM,
    val menuRowSpacing: MenuRowSpacing = MenuRowSpacing.DEFAULT,
    val menuCorners: MenuCorners = MenuCorners.MEDIUM,
    val menuShowSubtitles: Boolean = true,
    val menuDividers: Boolean = false,
    val menuDragHandle: Boolean = true,
    val menuScrim: MenuScrim = MenuScrim.DEFAULT,
    val audiobookProgressStyle: AudiobookProgressStyle = AudiobookProgressStyle.LABELED_BAR,
    val audiobookProgressColor: AudiobookProgressColor = AudiobookProgressColor.ACCENT,
    /** Draw the white rounded box behind the now-playing indicator (bars, dots, paused icon). */
    val nowPlayingIndicatorBackground: Boolean = true,
    val musicPlayerShortcuts: List<String>? = null,
    val audiobookPlayerShortcuts: List<String>? = null,
    val musicPlayerTimeDisplay: PlayerTimeDisplay = PlayerTimeDisplay.TRACK_REMAINING,
    val audiobookPlayerTimeDisplay: PlayerTimeDisplay = PlayerTimeDisplay.TRACK_REMAINING,
    val bottomNavBlur: Boolean = false,
) {
    fun playerTimeDisplay(isAudiobook: Boolean): PlayerTimeDisplay {
        val saved = if (isAudiobook) audiobookPlayerTimeDisplay else musicPlayerTimeDisplay
        return saved.takeIf { it in PlayerTimeDisplay.options(isAudiobook) } ?: PlayerTimeDisplay.TRACK_REMAINING
    }

    fun withPlayerTimeDisplay(isAudiobook: Boolean, display: PlayerTimeDisplay): AppearanceOptions =
        if (isAudiobook) copy(audiobookPlayerTimeDisplay = display) else copy(musicPlayerTimeDisplay = display)

    fun playerShortcuts(isAudiobook: Boolean): List<PlayerShortcut> {
        val saved = if (isAudiobook) audiobookPlayerShortcuts else musicPlayerShortcuts
        val available = PlayerShortcut.defaults(isAudiobook)
        return saved?.mapNotNull { name -> available.firstOrNull { it.name == name } }
            ?.distinct() ?: available
    }

    fun withPlayerShortcuts(isAudiobook: Boolean, shortcuts: List<PlayerShortcut>): AppearanceOptions {
        val names = shortcuts.map { it.name }
        return if (isAudiobook) copy(audiobookPlayerShortcuts = names)
        else copy(musicPlayerShortcuts = names)
    }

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

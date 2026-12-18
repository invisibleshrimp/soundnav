package se.soundnav.app.data.local

enum class ScreenOrientationLock(val storageValue: String) {
    SYSTEM("system"),
    PORTRAIT("portrait"),
    LANDSCAPE("landscape"),
    ;

    companion object {
        fun fromStorage(value: String?): ScreenOrientationLock {
            return entries.firstOrNull { it.storageValue == value } ?: SYSTEM
        }
    }
}

enum class HapticFeedbackLevel(val storageValue: String) {
    OFF("off"),
    LIGHT("light"),
    HEAVY("heavy"),
    ;

    companion object {
        fun fromStorage(value: String?): HapticFeedbackLevel {
            return entries.firstOrNull { it.storageValue == value } ?: LIGHT
        }
    }
}

/**
 * Plus bottom-menu glass strength. [alpha] is the bar fill opacity (lower = more see-through).
 */
enum class BottomNavOpacityLevel(
    val storageValue: String,
    val alpha: Float,
) {
    OFF("off", 1f),
    LIGHT("light", 0.88f),
    MEDIUM("medium", 0.72f),
    HEAVY("heavy", 0.52f),
    ;

    val isTransparent: Boolean
        get() = this != OFF

    companion object {
        fun fromStorage(value: String?): BottomNavOpacityLevel {
            return entries.firstOrNull { it.storageValue == value } ?: OFF
        }
    }
}

/** Plus treatment for the currently selected bottom-navigation destination. */
enum class BottomNavSelectionStyle(val storageValue: String) {
    FILLED_PILL("filled_pill"),
    UNDERLINE("underline"),
    ACCENT_GLOW("accent_glow"),
    ICON_TINT("icon_tint"),
    ;

    companion object {
        fun fromStorage(value: String?): BottomNavSelectionStyle {
            return entries.firstOrNull { it.storageValue == value } ?: ICON_TINT
        }
    }
}

/** Plus visual treatment applied to cover artwork throughout the app. */
enum class ArtworkTreatment(val storageValue: String) {
    FLAT("flat"),
    SOFT_SHADOW("soft_shadow"),
    ACCENT_GLOW("accent_glow"),
    AMBIENT_HALO("ambient_halo"),
    ;

    companion object {
        fun fromStorage(value: String?): ArtworkTreatment {
            return entries.firstOrNull { it.storageValue == value } ?: FLAT
        }
    }
}

/** Plus playback-state marker used by cards and list rows. */
enum class NowPlayingIndicatorStyle(val storageValue: String) {
    ANIMATED_BARS("animated_bars"),
    PULSING_DOT("pulsing_dot"),
    STATIC_DOT("static_dot"),
    COVER_BORDER("cover_border"),
    ;

    companion object {
        fun fromStorage(value: String?): NowPlayingIndicatorStyle {
            return entries.firstOrNull { it.storageValue == value } ?: ANIMATED_BARS
        }
    }
}

/**
 * Plus library / home cover density. Values are dp / visible-card counts applied in UI.
 */
enum class LibraryDensityLevel(
    val storageValue: String,
    val coverGridMinSizeDp: Int,
    val coverCornerRadiusDp: Int,
    val carouselVisibleCount: Int,
    val homeMediaCornerDp: Int,
    val continueCoverWidthDp: Int,
    val continueCoverHeightDp: Int,
) {
    COMFORTABLE(
        storageValue = "comfortable",
        coverGridMinSizeDp = 128,
        coverCornerRadiusDp = 12,
        carouselVisibleCount = 2,
        homeMediaCornerDp = 12,
        continueCoverWidthDp = 112,
        continueCoverHeightDp = 140,
    ),
    DEFAULT(
        storageValue = "default",
        coverGridMinSizeDp = 112,
        coverCornerRadiusDp = 8,
        carouselVisibleCount = 3,
        homeMediaCornerDp = 10,
        continueCoverWidthDp = 96,
        continueCoverHeightDp = 120,
    ),
    COMPACT(
        storageValue = "compact",
        coverGridMinSizeDp = 96,
        coverCornerRadiusDp = 6,
        carouselVisibleCount = 4,
        homeMediaCornerDp = 6,
        continueCoverWidthDp = 80,
        continueCoverHeightDp = 100,
    ),
    ;

    companion object {
        fun fromStorage(value: String?): LibraryDensityLevel {
            return entries.firstOrNull { it.storageValue == value } ?: DEFAULT
        }
    }
}

/**
 * Plus motion intensity for springs / enter-exit tweens.
 */
enum class MotionIntensityLevel(
    val storageValue: String,
    /** Multiplier applied to tween durations (lower = snappier / reduced). */
    val durationScale: Float,
    /** Whether playful overshoot / bounce is allowed. */
    val allowBounce: Boolean,
) {
    OFF("off", durationScale = 0f, allowBounce = false),
    SYSTEM("system", durationScale = 1f, allowBounce = false),
    REDUCED("reduced", durationScale = 0.55f, allowBounce = false),
    NORMAL("normal", durationScale = 1f, allowBounce = true),
    PLAYFUL("playful", durationScale = 1.2f, allowBounce = true),
    ;

    companion object {
        fun fromStorage(value: String?): MotionIntensityLevel {
            return entries.firstOrNull { it.storageValue == value } ?: NORMAL
        }
    }
}

/**
 * Plus cover-corner override, independent of [LibraryDensityLevel] spacing.
 * [SOFT] follows the active density corner radius (free default).
 */
enum class CoverCornerStyle(
    val storageValue: String,
    /** Fixed corner radius in dp, or null to follow density. */
    val fixedRadiusDp: Int?,
) {
    SOFT("soft", fixedRadiusDp = null),
    SHARP("sharp", fixedRadiusDp = 2),
    ROUND("round", fixedRadiusDp = 20),
    ;

    fun resolveRadiusDp(density: LibraryDensityLevel): Int =
        fixedRadiusDp ?: density.coverCornerRadiusDp

    companion object {
        fun fromStorage(value: String?): CoverCornerStyle {
            return entries.firstOrNull { it.storageValue == value } ?: SOFT
        }
    }
}

/** Plus full-player backdrop / cover look presets. */
enum class FullPlayerLookPreset(
    val storageValue: String,
    val isCircleCover: Boolean,
    /** Cover corner radius when not circular. */
    val coverCornerRadiusDp: Int,
    val backdropBlurDp: Int,
    /** Multiplier applied to theme [fullPlayerAccentScrim]. */
    val accentScrimMultiplier: Float,
    /** Added to base scrim alpha (can be negative for lighter looks). */
    val baseScrimBoost: Float,
) {
    DEFAULT(
        storageValue = "default",
        isCircleCover = false,
        coverCornerRadiusDp = 24,
        backdropBlurDp = 48,
        accentScrimMultiplier = 1f,
        baseScrimBoost = 0f,
    ),
    VIVID(
        storageValue = "vivid",
        isCircleCover = true,
        coverCornerRadiusDp = 24,
        backdropBlurDp = 72,
        accentScrimMultiplier = 1.45f,
        baseScrimBoost = 0.04f,
    ),
    MINIMAL(
        storageValue = "minimal",
        isCircleCover = false,
        coverCornerRadiusDp = 4,
        backdropBlurDp = 16,
        accentScrimMultiplier = 0.55f,
        baseScrimBoost = -0.1f,
    ),
    ;

    companion object {
        fun fromStorage(value: String?): FullPlayerLookPreset {
            return entries.firstOrNull { it.storageValue == value } ?: DEFAULT
        }
    }
}

/** Plus bottom-nav label visibility. */
enum class BottomNavLabelMode(val storageValue: String) {
    LABELS("labels"),
    ICONS_ONLY("icons_only"),
    ;

    val showLabels: Boolean
        get() = this == LABELS

    companion object {
        fun fromStorage(value: String?): BottomNavLabelMode {
            return entries.firstOrNull { it.storageValue == value } ?: LABELS
        }
    }
}

/**
 * Plus stats chart palette. [ACCENT] follows the app accent (free default).
 */
enum class StatsChartTheme(val storageValue: String) {
    ACCENT("accent"),
    MONO("mono"),
    SUNSET("sunset"),
    OCEAN("ocean"),
    ;

    companion object {
        fun fromStorage(value: String?): StatsChartTheme {
            return entries.firstOrNull { it.storageValue == value } ?: ACCENT
        }
    }
}

enum class LibraryViewMode(val storageValue: String) {
    LIST("list"),
    COVERS("covers"),
    BANNERS("banners"),
    ;

    companion object {
        fun fromStorage(value: String?): LibraryViewMode {
            return entries.firstOrNull { it.storageValue == value } ?: LIST
        }
    }
}

enum class LibrarySortOrder(val storageValue: String) {
    NAME("name"),
    AUTHOR("author"),
    ADDED("added"),
    YEAR("year"),
    SIZE("size"),
    DURATION("duration"),
    PROGRESS("progress"),
    ;

    companion object {
        fun fromStorage(value: String?): LibrarySortOrder {
            return entries.firstOrNull { it.storageValue == value } ?: NAME
        }
    }
}

enum class LibrarySecondaryFilterType(val storageValue: String) {
    ARTIST("artist"),
    ALBUM("album"),
    GENRE("genre"),
    AUTHOR("author"),
    NARRATOR("narrator"),
    SERIES("series"),
    TAG("tag"),
    LANGUAGE("language"),
    PROGRESS("progress"),
    EXPLICIT("explicit"),
    ;

    companion object {
        fun fromStorage(value: String?): LibrarySecondaryFilterType? {
            if (value.isNullOrBlank()) return null
            return entries.firstOrNull { it.storageValue == value }
        }
    }
}

package se.soundnav.app.data.local

/** Corner shape of filter pills (Home, Music, Audiobooks, Search). */
enum class PillShapeStyle(val storageValue: String) {
    /** Slightly rounded rectangle (the original look). */
    SOFT("soft"),

    /** Fully rounded capsule. */
    ROUND("round"),
    ;

    companion object {
        fun fromStorage(value: String?): PillShapeStyle =
            entries.firstOrNull { it.storageValue == value } ?: SOFT
    }
}

/** How filter pills are painted. */
enum class PillFillStyle(val storageValue: String) {
    /** Unselected pills have a border only; the selected pill gets a tinted wash. */
    OUTLINED("outlined"),

    /** Unselected pills are filled with a surface tone; the selected pill is solid accent. */
    FILLED("filled"),
    ;

    companion object {
        fun fromStorage(value: String?): PillFillStyle =
            entries.firstOrNull { it.storageValue == value } ?: OUTLINED
    }
}

data class FilterPillStyle(
    val shape: PillShapeStyle = PillShapeStyle.SOFT,
    val fill: PillFillStyle = PillFillStyle.OUTLINED,
)

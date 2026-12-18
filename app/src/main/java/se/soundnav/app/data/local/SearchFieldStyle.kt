package se.soundnav.app.data.local

/** Fill of the search field on the Search page. */
enum class SearchFieldColor(val storageValue: String) {
    SURFACE("surface"),
    ACCENT("accent"),
    CONTRAST("contrast"),
    OUTLINE("outline"),
    ;

    companion object {
        fun fromStorage(value: String?): SearchFieldColor =
            entries.firstOrNull { it.storageValue == value } ?: SURFACE
    }
}

/** Corner rounding of the search field. [PILL] uses fully rounded ends. */
enum class SearchFieldShape(val storageValue: String, val cornerRadiusDp: Int) {
    SQUARE("square", 8),
    ROUNDED("rounded", 16),
    PILL("pill", 50),
    ;

    companion object {
        fun fromStorage(value: String?): SearchFieldShape =
            entries.firstOrNull { it.storageValue == value } ?: SQUARE
    }
}

/** Drop shadow under the search field. */
enum class SearchFieldShadow(val storageValue: String, val elevationDp: Int) {
    NONE("none", 0),
    SOFT("soft", 4),
    STRONG("strong", 10),
    ;

    companion object {
        fun fromStorage(value: String?): SearchFieldShadow =
            entries.firstOrNull { it.storageValue == value } ?: NONE
    }
}

data class SearchFieldStyle(
    val color: SearchFieldColor = SearchFieldColor.SURFACE,
    val shape: SearchFieldShape = SearchFieldShape.SQUARE,
    val shadow: SearchFieldShadow = SearchFieldShadow.NONE,
)

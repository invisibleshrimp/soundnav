package se.soundnav.app.data.local

import android.content.SharedPreferences

internal class LibraryPresentationPreferences(
    private val prefs: SharedPreferences,
    private val viewKey: String,
    private val sortKey: String,
) {
    fun isPerType(): Boolean = prefs.getBoolean(PER_TYPE, false)

    fun setPerType(enabled: Boolean) {
        prefs.edit().putBoolean(PER_TYPE, enabled).apply()
    }

    fun viewMode(type: String?): LibraryViewMode = LibraryViewMode.fromStorage(read(viewKey, type))

    fun sortOrder(type: String?): LibrarySortOrder = LibrarySortOrder.fromStorage(read(sortKey, type))

    fun setViewMode(type: String?, mode: LibraryViewMode) = write(viewKey, type, mode.storageValue)

    fun setSortOrder(type: String?, order: LibrarySortOrder) = write(sortKey, type, order.storageValue)

    private fun read(key: String, type: String?): String? =
        prefs.getString(keyFor(key, type), null) ?: prefs.getString(key, null)

    private fun write(key: String, type: String?, value: String) {
        prefs.edit().putString(keyFor(key, type), value).apply()
    }

    private fun keyFor(key: String, type: String?): String =
        if (isPerType()) "${key}_${type ?: "all"}" else key

    private companion object {
        const val PER_TYPE = "remember_library_presentation_per_type"
    }
}

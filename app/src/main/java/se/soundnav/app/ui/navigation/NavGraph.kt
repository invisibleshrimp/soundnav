package se.soundnav.app.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.automirrored.filled.ManageSearch
import androidx.compose.material.icons.automirrored.outlined.ManageSearch
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import se.soundnav.app.R

sealed class SoundnavDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val filledIcon: ImageVector,
    val outlinedIcon: ImageVector,
) {
    data object Home : SoundnavDestination("home", R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home)
    data object Search : SoundnavDestination(
        "search",
        R.string.nav_search,
        Icons.AutoMirrored.Filled.ManageSearch,
        Icons.AutoMirrored.Outlined.ManageSearch,
    )
    data object Music : SoundnavDestination("music", R.string.nav_music, Icons.Filled.MusicNote, Icons.Outlined.MusicNote)
    data object Audiobooks : SoundnavDestination("audiobooks", R.string.nav_audiobooks, Icons.Filled.AutoStories, Icons.Outlined.AutoStories)
    data object Stats : SoundnavDestination("stats", R.string.nav_stats, Icons.Filled.Insights, Icons.Outlined.Insights)
    data object Settings : SoundnavDestination("settings", R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings)

    companion object {
        const val PLAYLIST_DETAIL = "playlist/{playlistId}?name={name}"
        const val ALBUM_DETAIL = "album/{albumId}?name={name}"
        const val ARTIST_DETAIL = "artist/{artistId}?name={name}"
        const val NOTIFICATION_INBOX = "notification-inbox"
        const val DEVICE_MUSIC = "device-music"
        const val HOME_SECTION = "home-section/{section}"

        fun homeSection(sectionId: String): String = "home-section/$sectionId"

        const val GENRE_DETAIL = "genre/{genre}"
        const val SERIES_DETAIL = "series/{seriesId}?name={name}"
        const val COLLECTION_DETAIL = "audiobook-collection/{collectionId}?name={name}"
        const val AUTHOR_DETAIL = "audiobook-author/{authorId}?name={name}"
        const val AUDIOBOOK_DETAIL = "audiobook/{bookId}?name={name}"
        const val SETTINGS = "settings/{category}"

        fun playlistDetail(playlistId: String, name: String): String {
            return "playlist/${android.net.Uri.encode(playlistId)}?name=${android.net.Uri.encode(name)}"
        }

        fun albumDetail(albumId: String, name: String): String {
            return "album/${android.net.Uri.encode(albumId)}?name=${android.net.Uri.encode(name)}"
        }

        fun artistDetail(artistId: String, name: String): String {
            return "artist/${android.net.Uri.encode(artistId)}?name=${android.net.Uri.encode(name)}"
        }

        fun genreDetail(genre: String): String = "genre/${android.net.Uri.encode(genre)}"

        fun seriesDetail(seriesId: String, name: String): String {
            return "series/${android.net.Uri.encode(seriesId)}?name=${android.net.Uri.encode(name)}"
        }

        fun collectionDetail(collectionId: String, name: String): String {
            return "audiobook-collection/${android.net.Uri.encode(collectionId)}?name=${android.net.Uri.encode(name)}"
        }

        fun authorDetail(authorId: String, name: String): String {
            return "audiobook-author/${android.net.Uri.encode(authorId)}?name=${android.net.Uri.encode(name)}"
        }

        fun audiobookDetail(bookId: String, name: String): String {
            return "audiobook/${android.net.Uri.encode(bookId)}?name=${android.net.Uri.encode(name)}"
        }

        fun settings(category: String): String = "settings/$category"

        const val SETTINGS_APP = "app"
        const val SETTINGS_MUSIC = "music"
        const val SETTINGS_AUDIOBOOKS = "audiobooks"
        const val SETTINGS_DOWNLOADED = "downloaded"
    }
}

/** Built as a function so nested objects are fully initialized (companion listOf can be null). */
fun soundnavBottomTabs(
    includeMusic: Boolean = true,
    includeAudiobooks: Boolean = false,
    includeStats: Boolean = true,
    order: List<se.soundnav.app.data.local.BottomNavTabId> =
        se.soundnav.app.data.local.BottomNavTabId.DEFAULT_ORDER,
): List<SoundnavDestination> {
    val available = buildSet {
        add(se.soundnav.app.data.local.BottomNavTabId.Home)
        add(se.soundnav.app.data.local.BottomNavTabId.Search)
        if (includeMusic) add(se.soundnav.app.data.local.BottomNavTabId.Music)
        if (includeAudiobooks) add(se.soundnav.app.data.local.BottomNavTabId.Audiobooks)
        if (includeStats) add(se.soundnav.app.data.local.BottomNavTabId.Stats)
    }
    val ordered = order.filter { it in available }
    val missing = available.filter { it !in ordered }
    return (ordered + missing).map { it.toDestination() }
}

private val bottomTabRoutes = setOf(
    SoundnavDestination.Home.route,
    SoundnavDestination.Search.route,
    SoundnavDestination.Music.route,
    SoundnavDestination.Audiobooks.route,
    SoundnavDestination.Stats.route,
)

private val nestedDetailRoutePrefixes = listOf(
    "playlist/",
    "album/",
    "artist/",
    "genre/",
    "series/",
    "audiobook-collection/",
    "audiobook-author/",
    "audiobook/",
    "home-section/",
)

/** Routes where the bottom bar stays visible on nested detail screens. */
fun isNestedDetailRoute(route: String?): Boolean {
    if (route == null) return false
    return route == SoundnavDestination.DEVICE_MUSIC || route == SoundnavDestination.NOTIFICATION_INBOX ||
        nestedDetailRoutePrefixes.any(route::startsWith)
}

fun isBottomTabRoute(route: String?): Boolean {
    return route?.substringBefore('?') in bottomTabRoutes
}

/** Bottom tab that should appear selected for the current navigation stack. */
fun selectedBottomTabRoute(backStackRoutes: List<String?>, currentRoute: String? = null): String? {
    backStackRoutes
        .mapNotNull { it?.substringBefore('?') }
        .lastOrNull { it in bottomTabRoutes }
        ?.let { return it }

    val normalizedCurrent = currentRoute?.substringBefore('?')
    return if (normalizedCurrent in bottomTabRoutes) normalizedCurrent else null
}

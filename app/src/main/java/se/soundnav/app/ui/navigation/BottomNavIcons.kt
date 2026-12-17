package se.soundnav.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Cottage
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.LocalLibrary
import androidx.compose.material.icons.automirrored.filled.ManageSearch
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pageview
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Piano
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.SpeakerNotes
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Cottage
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Headset
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.LocalLibrary
import androidx.compose.material.icons.automirrored.outlined.ManageSearch
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pageview
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.icons.outlined.Piano
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.SpeakerNotes
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.ui.graphics.vector.ImageVector
import se.soundnav.app.data.local.AudiobooksBottomNavIcon
import se.soundnav.app.data.local.BottomNavIconPreferences
import se.soundnav.app.data.local.BottomNavTabId
import se.soundnav.app.data.local.HomeBottomNavIcon
import se.soundnav.app.data.local.MusicBottomNavIcon
import se.soundnav.app.data.local.SearchBottomNavIcon
import se.soundnav.app.data.local.StatsBottomNavIcon

data class BottomNavIconPair(
    val filled: ImageVector,
    val outlined: ImageVector,
)

fun HomeBottomNavIcon.iconPair(): BottomNavIconPair = when (this) {
    HomeBottomNavIcon.Home -> BottomNavIconPair(Icons.Filled.Home, Icons.Outlined.Home)
    HomeBottomNavIcon.Cottage -> BottomNavIconPair(Icons.Filled.Cottage, Icons.Outlined.Cottage)
    HomeBottomNavIcon.Dashboard -> BottomNavIconPair(Icons.Filled.Dashboard, Icons.Outlined.Dashboard)
    HomeBottomNavIcon.Apps -> BottomNavIconPair(Icons.Filled.Apps, Icons.Outlined.Apps)
    HomeBottomNavIcon.Explore -> BottomNavIconPair(Icons.Filled.Explore, Icons.Outlined.Explore)
    HomeBottomNavIcon.Star -> BottomNavIconPair(Icons.Filled.Star, Icons.Outlined.StarBorder)
    HomeBottomNavIcon.Favorite -> BottomNavIconPair(Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder)
    HomeBottomNavIcon.Widgets -> BottomNavIconPair(Icons.Filled.Widgets, Icons.Outlined.Widgets)
}

fun SearchBottomNavIcon.iconPair(): BottomNavIconPair = when (this) {
    SearchBottomNavIcon.Search -> BottomNavIconPair(Icons.Filled.Search, Icons.Outlined.Search)
    SearchBottomNavIcon.ManageSearch ->
        BottomNavIconPair(
            Icons.AutoMirrored.Filled.ManageSearch,
            Icons.AutoMirrored.Outlined.ManageSearch,
        )
    SearchBottomNavIcon.TravelExplore ->
        BottomNavIconPair(Icons.Filled.TravelExplore, Icons.Outlined.TravelExplore)
    SearchBottomNavIcon.Pageview -> BottomNavIconPair(Icons.Filled.Pageview, Icons.Outlined.Pageview)
    SearchBottomNavIcon.GridView -> BottomNavIconPair(Icons.Filled.GridView, Icons.Outlined.GridView)
    SearchBottomNavIcon.Category -> BottomNavIconPair(Icons.Filled.Category, Icons.Outlined.Category)
    SearchBottomNavIcon.Hub -> BottomNavIconPair(Icons.Filled.Hub, Icons.Outlined.Hub)
    SearchBottomNavIcon.PersonSearch ->
        BottomNavIconPair(Icons.Filled.PersonSearch, Icons.Outlined.PersonSearch)
}

fun MusicBottomNavIcon.iconPair(): BottomNavIconPair = when (this) {
    MusicBottomNavIcon.LibraryMusic ->
        BottomNavIconPair(Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic)
    MusicBottomNavIcon.MusicNote -> BottomNavIconPair(Icons.Filled.MusicNote, Icons.Outlined.MusicNote)
    MusicBottomNavIcon.Album -> BottomNavIconPair(Icons.Filled.Album, Icons.Outlined.Album)
    MusicBottomNavIcon.QueueMusic ->
        BottomNavIconPair(Icons.AutoMirrored.Filled.QueueMusic, Icons.AutoMirrored.Outlined.QueueMusic)
    MusicBottomNavIcon.Audiotrack ->
        BottomNavIconPair(Icons.Filled.Audiotrack, Icons.Outlined.Audiotrack)
    MusicBottomNavIcon.Radio -> BottomNavIconPair(Icons.Filled.Radio, Icons.Outlined.Radio)
    MusicBottomNavIcon.Equalizer -> BottomNavIconPair(Icons.Filled.Equalizer, Icons.Outlined.Equalizer)
    MusicBottomNavIcon.Piano -> BottomNavIconPair(Icons.Filled.Piano, Icons.Outlined.Piano)
}

fun AudiobooksBottomNavIcon.iconPair(): BottomNavIconPair = when (this) {
    AudiobooksBottomNavIcon.Headset ->
        BottomNavIconPair(Icons.Filled.Headset, Icons.Outlined.Headset)
    AudiobooksBottomNavIcon.MenuBook ->
        BottomNavIconPair(Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook)
    AudiobooksBottomNavIcon.AutoStories ->
        BottomNavIconPair(Icons.Filled.AutoStories, Icons.Outlined.AutoStories)
    AudiobooksBottomNavIcon.Headphones ->
        BottomNavIconPair(Icons.Filled.Headphones, Icons.Outlined.Headphones)
    AudiobooksBottomNavIcon.RecordVoiceOver ->
        BottomNavIconPair(Icons.Filled.RecordVoiceOver, Icons.Outlined.RecordVoiceOver)
    AudiobooksBottomNavIcon.Book -> BottomNavIconPair(Icons.Filled.Book, Icons.Outlined.Book)
    AudiobooksBottomNavIcon.LocalLibrary ->
        BottomNavIconPair(Icons.Filled.LocalLibrary, Icons.Outlined.LocalLibrary)
    AudiobooksBottomNavIcon.SpeakerNotes ->
        BottomNavIconPair(Icons.Filled.SpeakerNotes, Icons.Outlined.SpeakerNotes)
}

fun StatsBottomNavIcon.iconPair(): BottomNavIconPair = when (this) {
    StatsBottomNavIcon.Insights -> BottomNavIconPair(Icons.Filled.Insights, Icons.Outlined.Insights)
    StatsBottomNavIcon.Equalizer -> BottomNavIconPair(Icons.Filled.Equalizer, Icons.Outlined.Equalizer)
    StatsBottomNavIcon.Analytics -> BottomNavIconPair(Icons.Filled.Analytics, Icons.Outlined.Analytics)
    StatsBottomNavIcon.BarChart -> BottomNavIconPair(Icons.Filled.BarChart, Icons.Outlined.BarChart)
    StatsBottomNavIcon.ShowChart -> BottomNavIconPair(Icons.Filled.ShowChart, Icons.Outlined.ShowChart)
    StatsBottomNavIcon.Timeline -> BottomNavIconPair(Icons.Filled.Timeline, Icons.Outlined.Timeline)
    StatsBottomNavIcon.Assessment ->
        BottomNavIconPair(Icons.Filled.Assessment, Icons.Outlined.Assessment)
    StatsBottomNavIcon.QueryStats ->
        BottomNavIconPair(Icons.Filled.QueryStats, Icons.Outlined.QueryStats)
}

fun BottomNavTabId.toDestination(): SoundnavDestination = when (this) {
    BottomNavTabId.Home -> SoundnavDestination.Home
    BottomNavTabId.Search -> SoundnavDestination.Search
    BottomNavTabId.Music -> SoundnavDestination.Music
    BottomNavTabId.Audiobooks -> SoundnavDestination.Audiobooks
    BottomNavTabId.Stats -> SoundnavDestination.Stats
}

fun SoundnavDestination.toBottomNavTabId(): BottomNavTabId? = when (this) {
    SoundnavDestination.Home -> BottomNavTabId.Home
    SoundnavDestination.Search -> BottomNavTabId.Search
    SoundnavDestination.Music -> BottomNavTabId.Music
    SoundnavDestination.Audiobooks -> BottomNavTabId.Audiobooks
    SoundnavDestination.Stats -> BottomNavTabId.Stats
    SoundnavDestination.Settings -> null
}

fun BottomNavIconPreferences.iconPairFor(destination: SoundnavDestination): BottomNavIconPair {
    return when (destination) {
        SoundnavDestination.Home -> home.iconPair()
        SoundnavDestination.Search -> search.iconPair()
        SoundnavDestination.Music -> music.iconPair()
        SoundnavDestination.Audiobooks -> audiobooks.iconPair()
        SoundnavDestination.Stats -> stats.iconPair()
        SoundnavDestination.Settings -> BottomNavIconPair(destination.filledIcon, destination.outlinedIcon)
    }
}

fun BottomNavIconPreferences.iconPairFor(tab: BottomNavTabId): BottomNavIconPair =
    iconPairFor(tab.toDestination())

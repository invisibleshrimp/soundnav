package se.soundnav.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.House
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.ImportContacts
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Lens
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MultilineChart
import androidx.compose.material.icons.filled.MusicVideo
import androidx.compose.material.icons.filled.Nightlife
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.SpaceDashboard
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.StackedBarChart
import androidx.compose.material.icons.filled.StackedLineChart
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Villa
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.Class
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.DataUsage
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Hearing
import androidx.compose.material.icons.outlined.House
import androidx.compose.material.icons.outlined.ImageSearch
import androidx.compose.material.icons.outlined.ImportContacts
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.Lens
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MultilineChart
import androidx.compose.material.icons.outlined.MusicVideo
import androidx.compose.material.icons.outlined.Nightlife
import androidx.compose.material.icons.outlined.Nightlight
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Podcasts
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.SpaceDashboard
import androidx.compose.material.icons.outlined.Speaker
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.StackedBarChart
import androidx.compose.material.icons.outlined.StackedLineChart
import androidx.compose.material.icons.outlined.SurroundSound
import androidx.compose.material.icons.outlined.TheaterComedy
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Villa
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Weekend
import androidx.compose.material.icons.outlined.ZoomIn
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
    HomeBottomNavIcon.House -> BottomNavIconPair(Icons.Filled.House, Icons.Outlined.House)
    HomeBottomNavIcon.Villa -> BottomNavIconPair(Icons.Filled.Villa, Icons.Outlined.Villa)
    HomeBottomNavIcon.Apartment -> BottomNavIconPair(Icons.Filled.Apartment, Icons.Outlined.Apartment)
    HomeBottomNavIcon.SpaceDashboard ->
        BottomNavIconPair(Icons.Filled.SpaceDashboard, Icons.Outlined.SpaceDashboard)
    HomeBottomNavIcon.Weekend -> BottomNavIconPair(Icons.Filled.Weekend, Icons.Outlined.Weekend)
    HomeBottomNavIcon.Spa -> BottomNavIconPair(Icons.Filled.Spa, Icons.Outlined.Spa)
    HomeBottomNavIcon.AutoAwesome -> BottomNavIconPair(Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome)
    HomeBottomNavIcon.Bolt -> BottomNavIconPair(Icons.Filled.Bolt, Icons.Outlined.Bolt)
    HomeBottomNavIcon.Lightbulb -> BottomNavIconPair(Icons.Filled.Lightbulb, Icons.Outlined.Lightbulb)
    HomeBottomNavIcon.Pets -> BottomNavIconPair(Icons.Filled.Pets, Icons.Outlined.Pets)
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
    SearchBottomNavIcon.ZoomIn -> BottomNavIconPair(Icons.Filled.ZoomIn, Icons.Outlined.ZoomIn)
    SearchBottomNavIcon.Radar -> BottomNavIconPair(Icons.Filled.Radar, Icons.Outlined.Radar)
    SearchBottomNavIcon.FindInPage -> BottomNavIconPair(Icons.Filled.FindInPage, Icons.Outlined.FindInPage)
    SearchBottomNavIcon.ImageSearch -> BottomNavIconPair(Icons.Filled.ImageSearch, Icons.Outlined.ImageSearch)
    SearchBottomNavIcon.Policy -> BottomNavIconPair(Icons.Filled.Policy, Icons.Outlined.Policy)
    SearchBottomNavIcon.Map -> BottomNavIconPair(Icons.Filled.Map, Icons.Outlined.Map)
    SearchBottomNavIcon.Language -> BottomNavIconPair(Icons.Filled.Language, Icons.Outlined.Language)
    SearchBottomNavIcon.Lens -> BottomNavIconPair(Icons.Filled.Lens, Icons.Outlined.Lens)
    SearchBottomNavIcon.Visibility -> BottomNavIconPair(Icons.Filled.Visibility, Icons.Outlined.Visibility)
    SearchBottomNavIcon.FilterList -> BottomNavIconPair(Icons.Filled.FilterList, Icons.Outlined.FilterList)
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
    MusicBottomNavIcon.MusicVideo -> BottomNavIconPair(Icons.Filled.MusicVideo, Icons.Outlined.MusicVideo)
    MusicBottomNavIcon.Speaker -> BottomNavIconPair(Icons.Filled.Speaker, Icons.Outlined.Speaker)
    MusicBottomNavIcon.Headphones -> BottomNavIconPair(Icons.Filled.Headphones, Icons.Outlined.Headphones)
    MusicBottomNavIcon.Mic -> BottomNavIconPair(Icons.Filled.Mic, Icons.Outlined.Mic)
    MusicBottomNavIcon.Nightlife -> BottomNavIconPair(Icons.Filled.Nightlife, Icons.Outlined.Nightlife)
    MusicBottomNavIcon.GraphicEq -> BottomNavIconPair(Icons.Filled.GraphicEq, Icons.Outlined.GraphicEq)
    MusicBottomNavIcon.Podcasts -> BottomNavIconPair(Icons.Filled.Podcasts, Icons.Outlined.Podcasts)
    MusicBottomNavIcon.SurroundSound ->
        BottomNavIconPair(Icons.Filled.SurroundSound, Icons.Outlined.SurroundSound)
    MusicBottomNavIcon.Lyrics -> BottomNavIconPair(Icons.Filled.Lyrics, Icons.Outlined.Lyrics)
    MusicBottomNavIcon.Celebration -> BottomNavIconPair(Icons.Filled.Celebration, Icons.Outlined.Celebration)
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
    AudiobooksBottomNavIcon.Bookmarks -> BottomNavIconPair(Icons.Filled.Bookmarks, Icons.Outlined.Bookmarks)
    AudiobooksBottomNavIcon.ImportContacts ->
        BottomNavIconPair(Icons.Filled.ImportContacts, Icons.Outlined.ImportContacts)
    AudiobooksBottomNavIcon.LibraryBooks ->
        BottomNavIconPair(Icons.AutoMirrored.Filled.LibraryBooks, Icons.AutoMirrored.Outlined.LibraryBooks)
    AudiobooksBottomNavIcon.Class -> BottomNavIconPair(Icons.Filled.Class, Icons.Outlined.Class)
    AudiobooksBottomNavIcon.CollectionsBookmark ->
        BottomNavIconPair(Icons.Filled.CollectionsBookmark, Icons.Outlined.CollectionsBookmark)
    AudiobooksBottomNavIcon.School -> BottomNavIconPair(Icons.Filled.School, Icons.Outlined.School)
    AudiobooksBottomNavIcon.Psychology -> BottomNavIconPair(Icons.Filled.Psychology, Icons.Outlined.Psychology)
    AudiobooksBottomNavIcon.Nightlight -> BottomNavIconPair(Icons.Filled.Nightlight, Icons.Outlined.Nightlight)
    AudiobooksBottomNavIcon.Hearing -> BottomNavIconPair(Icons.Filled.Hearing, Icons.Outlined.Hearing)
    AudiobooksBottomNavIcon.TheaterComedy ->
        BottomNavIconPair(Icons.Filled.TheaterComedy, Icons.Outlined.TheaterComedy)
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
    StatsBottomNavIcon.PieChart -> BottomNavIconPair(Icons.Filled.PieChart, Icons.Outlined.PieChart)
    StatsBottomNavIcon.Leaderboard -> BottomNavIconPair(Icons.Filled.Leaderboard, Icons.Outlined.Leaderboard)
    StatsBottomNavIcon.DonutLarge -> BottomNavIconPair(Icons.Filled.DonutLarge, Icons.Outlined.DonutLarge)
    StatsBottomNavIcon.StackedBarChart ->
        BottomNavIconPair(Icons.Filled.StackedBarChart, Icons.Outlined.StackedBarChart)
    StatsBottomNavIcon.StackedLineChart ->
        BottomNavIconPair(Icons.Filled.StackedLineChart, Icons.Outlined.StackedLineChart)
    StatsBottomNavIcon.TrendingUp ->
        BottomNavIconPair(Icons.AutoMirrored.Filled.TrendingUp, Icons.AutoMirrored.Outlined.TrendingUp)
    StatsBottomNavIcon.MultilineChart ->
        BottomNavIconPair(Icons.Filled.MultilineChart, Icons.Outlined.MultilineChart)
    StatsBottomNavIcon.DataUsage -> BottomNavIconPair(Icons.Filled.DataUsage, Icons.Outlined.DataUsage)
    StatsBottomNavIcon.Speed -> BottomNavIconPair(Icons.Filled.Speed, Icons.Outlined.Speed)
    StatsBottomNavIcon.EmojiEvents -> BottomNavIconPair(Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents)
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

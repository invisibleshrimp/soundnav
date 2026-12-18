package se.soundnav.app.data.local

enum class BottomNavTabId(val storageValue: String) {
    Home("home"),
    Search("search"),
    Music("music"),
    Audiobooks("audiobooks"),
    Stats("stats"),
    ;

    companion object {
        val DEFAULT_ORDER: List<BottomNavTabId> = listOf(Home, Search, Music, Audiobooks, Stats)

        fun fromStorage(value: String?): BottomNavTabId? =
            entries.firstOrNull { it.storageValue == value }

        fun orderFromStorage(value: String?): List<BottomNavTabId> {
            if (value.isNullOrBlank()) return DEFAULT_ORDER
            val parsed = value.split(',')
                .mapNotNull { fromStorage(it.trim()) }
                .distinct()
            return DEFAULT_ORDER.map { tab ->
                parsed.firstOrNull { it == tab }
            }.filterNotNull().ifEmpty { DEFAULT_ORDER }.let { ordered ->
                ordered + DEFAULT_ORDER.filter { it !in ordered }
            }
        }

        fun orderToStorage(order: List<BottomNavTabId>): String =
            (order.distinct() + DEFAULT_ORDER.filter { it !in order }).joinToString(",") { it.storageValue }
    }
}

enum class HomeBottomNavIcon(val storageValue: String) {
    Home("home"),
    Cottage("cottage"),
    Dashboard("dashboard"),
    Apps("apps"),
    Explore("explore"),
    Star("star"),
    Favorite("favorite"),
    Widgets("widgets"),
    House("house"),
    Villa("villa"),
    Apartment("apartment"),
    SpaceDashboard("space_dashboard"),
    Weekend("weekend"),
    Spa("spa"),
    AutoAwesome("auto_awesome"),
    Bolt("bolt"),
    Lightbulb("lightbulb"),
    Pets("pets"),
    ;

    companion object {
        fun fromStorage(value: String?): HomeBottomNavIcon =
            entries.firstOrNull { it.storageValue == value } ?: Home
    }
}

enum class SearchBottomNavIcon(val storageValue: String) {
    Search("search"),
    ManageSearch("manage_search"),
    TravelExplore("travel_explore"),
    Pageview("pageview"),
    GridView("grid_view"),
    Category("category"),
    Hub("hub"),
    PersonSearch("person_search"),
    ZoomIn("zoom_in"),
    Radar("radar"),
    FindInPage("find_in_page"),
    ImageSearch("image_search"),
    Policy("policy"),
    Map("map"),
    Language("language"),
    Lens("lens"),
    Visibility("visibility"),
    FilterList("filter_list"),
    ;

    companion object {
        fun fromStorage(value: String?): SearchBottomNavIcon =
            entries.firstOrNull { it.storageValue == value } ?: ManageSearch
    }
}

enum class MusicBottomNavIcon(val storageValue: String) {
    LibraryMusic("library_music"),
    MusicNote("music_note"),
    Album("album"),
    QueueMusic("queue_music"),
    Audiotrack("audiotrack"),
    Radio("radio"),
    Equalizer("equalizer"),
    Piano("piano"),
    MusicVideo("music_video"),
    Speaker("speaker"),
    Headphones("headphones"),
    Mic("mic"),
    Nightlife("nightlife"),
    GraphicEq("graphic_eq"),
    Podcasts("podcasts"),
    SurroundSound("surround_sound"),
    Lyrics("lyrics"),
    Celebration("celebration"),
    ;

    companion object {
        fun fromStorage(value: String?): MusicBottomNavIcon =
            entries.firstOrNull { it.storageValue == value } ?: MusicNote
    }
}

enum class AudiobooksBottomNavIcon(val storageValue: String) {
    Headset("headset"),
    MenuBook("menu_book"),
    AutoStories("auto_stories"),
    Headphones("headphones"),
    RecordVoiceOver("record_voice_over"),
    Book("book"),
    LocalLibrary("local_library"),
    SpeakerNotes("speaker_notes"),
    Bookmarks("bookmarks"),
    ImportContacts("import_contacts"),
    LibraryBooks("library_books"),
    Class("class"),
    CollectionsBookmark("collections_bookmark"),
    School("school"),
    Psychology("psychology"),
    Nightlight("nightlight"),
    Hearing("hearing"),
    TheaterComedy("theater_comedy"),
    ;

    companion object {
        fun fromStorage(value: String?): AudiobooksBottomNavIcon =
            entries.firstOrNull { it.storageValue == value } ?: AutoStories
    }
}

enum class StatsBottomNavIcon(val storageValue: String) {
    Insights("insights"),
    Equalizer("equalizer"),
    Analytics("analytics"),
    BarChart("bar_chart"),
    ShowChart("show_chart"),
    Timeline("timeline"),
    Assessment("assessment"),
    QueryStats("query_stats"),
    PieChart("pie_chart"),
    Leaderboard("leaderboard"),
    DonutLarge("donut_large"),
    StackedBarChart("stacked_bar_chart"),
    StackedLineChart("stacked_line_chart"),
    TrendingUp("trending_up"),
    MultilineChart("multiline_chart"),
    DataUsage("data_usage"),
    Speed("speed"),
    EmojiEvents("emoji_events"),
    ;

    companion object {
        fun fromStorage(value: String?): StatsBottomNavIcon =
            entries.firstOrNull { it.storageValue == value } ?: Insights
    }
}

data class BottomNavIconPreferences(
    val home: HomeBottomNavIcon = HomeBottomNavIcon.Home,
    val search: SearchBottomNavIcon = SearchBottomNavIcon.ManageSearch,
    val music: MusicBottomNavIcon = MusicBottomNavIcon.MusicNote,
    val audiobooks: AudiobooksBottomNavIcon = AudiobooksBottomNavIcon.AutoStories,
    val stats: StatsBottomNavIcon = StatsBottomNavIcon.Insights,
)

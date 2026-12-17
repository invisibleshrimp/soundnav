package se.soundnav.app.ui.search

import androidx.annotation.StringRes
import se.soundnav.app.R
import se.soundnav.app.data.audiobookshelf.AbsAuthor
import se.soundnav.app.data.audiobookshelf.AbsBook
import se.soundnav.app.data.audiobookshelf.AbsSeries
import se.soundnav.app.data.network.model.Album
import se.soundnav.app.data.network.model.Artist
import se.soundnav.app.data.network.model.Playlist
import se.soundnav.app.data.network.model.Song

sealed class ExploreLibraryItem {
    abstract val id: String
    abstract val title: String
    abstract val imageUrl: String?

    data class AlbumItem(
        val album: Album,
        override val imageUrl: String?,
    ) : ExploreLibraryItem() {
        override val id: String get() = album.id
        override val title: String get() = album.displayTitle
    }

    data class ArtistItem(
        val artist: Artist,
        override val imageUrl: String?,
    ) : ExploreLibraryItem() {
        override val id: String get() = artist.id
        override val title: String get() = artist.name
    }

    data class SongItem(
        val song: Song,
        override val imageUrl: String?,
    ) : ExploreLibraryItem() {
        override val id: String get() = song.id
        override val title: String get() = song.displayTitle
    }

    data class PlaylistItem(
        val playlist: Playlist,
        override val imageUrl: String?,
    ) : ExploreLibraryItem() {
        override val id: String get() = playlist.id
        override val title: String get() = playlist.name
    }

    data class AudiobookItem(
        val book: AbsBook,
        override val imageUrl: String?,
    ) : ExploreLibraryItem() {
        override val id: String get() = book.id
        override val title: String get() = book.title
    }

    data class AuthorItem(
        val author: AbsAuthor,
        override val imageUrl: String?,
    ) : ExploreLibraryItem() {
        override val id: String get() = author.id
        override val title: String get() = author.name
    }

    data class SeriesItem(
        val series: AbsSeries,
        override val imageUrl: String?,
    ) : ExploreLibraryItem() {
        override val id: String get() = series.id
        override val title: String get() = series.name
    }
}

@StringRes
fun ExploreLibraryItem.typeLabelRes(): Int = when (this) {
    is ExploreLibraryItem.AlbumItem -> R.string.search_explore_type_album
    is ExploreLibraryItem.SongItem -> R.string.search_explore_type_song
    is ExploreLibraryItem.ArtistItem -> R.string.search_explore_type_artist
    is ExploreLibraryItem.PlaylistItem -> R.string.search_explore_type_playlist
    is ExploreLibraryItem.AudiobookItem -> R.string.search_explore_type_book
    is ExploreLibraryItem.AuthorItem -> R.string.search_explore_type_author
    is ExploreLibraryItem.SeriesItem -> R.string.search_explore_type_series
}

package se.soundnav.app.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import se.soundnav.app.R

@Composable
internal fun songsCountLabel(count: Int): String = pluralStringResource(R.plurals.songs_count, count, count)

@Composable
internal fun albumsCountLabel(count: Int): String = pluralStringResource(R.plurals.albums_count, count, count)

@Composable
internal fun booksCountLabel(count: Int): String = pluralStringResource(R.plurals.books_count, count, count)

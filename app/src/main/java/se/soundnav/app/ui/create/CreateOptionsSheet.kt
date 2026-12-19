package se.soundnav.app.ui.create

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Upload
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import se.soundnav.app.R
import se.soundnav.app.ui.common.BottomMenuSheet
import se.soundnav.app.ui.common.BottomMenuSheetContentHorizontalPadding
import se.soundnav.app.ui.common.BottomMenuSheetContentVerticalPadding
import se.soundnav.app.ui.common.ItemActionRow

enum class CreateOptionsContext {
    Music,
    Audiobooks,
}

@Composable
fun CreateOptionsSheet(
    title: String,
    context: CreateOptionsContext,
    bottomBarVisible: Boolean,
    onDismiss: () -> Unit,
    onCreatePlaylist: () -> Unit,
    onImportPlaylist: () -> Unit,
    showCreateSeries: Boolean,
    onCreateSeries: () -> Unit,
    onImportSeries: () -> Unit,
    showCreateCollection: Boolean = false,
    onCreateCollection: () -> Unit = {},
    onShufflePlay: () -> Unit,
    onBuildRadio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BottomMenuSheet(
        onDismiss = onDismiss,
        bottomBarVisible = bottomBarVisible,
        title = title,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = BottomMenuSheetContentHorizontalPadding,
                    vertical = BottomMenuSheetContentVerticalPadding,
                ),
        ) {
            if (context == CreateOptionsContext.Music) {
                ItemActionRow(
                    icon = Icons.Default.Shuffle,
                    label = stringResource(R.string.create_option_shuffle_play),
                    subtitle = stringResource(R.string.create_option_shuffle_play_hint),
                    onClick = onShufflePlay,
                )
                ItemActionRow(
                    icon = Icons.Default.Radio,
                    label = stringResource(R.string.radio_builder_title),
                    subtitle = stringResource(R.string.radio_builder_hint),
                    onClick = onBuildRadio,
                )
                ItemActionRow(
                    icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                    label = stringResource(R.string.create_option_playlist),
                    subtitle = stringResource(R.string.create_option_playlist_hint),
                    onClick = onCreatePlaylist,
                )
                ItemActionRow(
                    icon = Icons.Default.Upload,
                    label = stringResource(R.string.create_option_import_playlist),
                    onClick = onImportPlaylist,
                )
            }
            if (context == CreateOptionsContext.Audiobooks && showCreateSeries) {
                ItemActionRow(
                    icon = Icons.Default.LibraryMusic,
                    label = stringResource(R.string.create_option_series),
                    subtitle = stringResource(R.string.create_option_series_hint),
                    onClick = onCreateSeries,
                )
                ItemActionRow(
                    icon = Icons.Default.Upload,
                    label = stringResource(R.string.create_option_import_series),
                    subtitle = stringResource(R.string.create_option_import_series_hint),
                    onClick = onImportSeries,
                )
            }
            if (context == CreateOptionsContext.Audiobooks && showCreateCollection) {
                ItemActionRow(
                    icon = Icons.Default.LibraryMusic,
                    label = stringResource(R.string.create_option_collection),
                    subtitle = stringResource(R.string.create_option_collection_hint),
                    onClick = onCreateCollection,
                )
            }
        }
    }
}

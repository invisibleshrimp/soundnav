package se.soundnav.app.ui.common

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import se.soundnav.app.ui.theme.LocalLibraryDensity
import se.soundnav.app.ui.theme.SoundnavSpacing
import se.soundnav.app.ui.theme.coverGridMinSize
import se.soundnav.app.ui.theme.resolvedCoverCornerRadius

@Composable
fun LibraryCoverGrid(
    items: List<LibraryCoverItem>,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    state: LazyGridState = rememberLazyGridState(),
) {
    val density = LocalLibraryDensity.current
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = density.coverGridMinSize),
        state = state,
        modifier = modifier,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(SoundnavSpacing.Sm),
        verticalArrangement = Arrangement.spacedBy(SoundnavSpacing.Md),
    ) {
        items(items, key = { it.key }) { item ->
            LibraryCoverCell(item = item, cornerRadius = resolvedCoverCornerRadius)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryCoverCell(
    item: LibraryCoverItem,
    cornerRadius: Dp,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = item.onClick,
                onLongClick = item.onLongClick,
            ),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(cornerRadius)),
        ) {
            SoundnavCoverImage(
                coverUrl = item.coverUrl,
                contentDescription = item.title,
                kind = item.coverKind,
                modifier = Modifier.fillMaxSize(),
            )
            AudiobookListeningProgressBar(
                progress = item.playProgress,
                isFinished = item.isFinished,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
        Text(
            text = item.title,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        item.subtitle?.let { subtitle ->
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

data class LibraryCoverItem(
    val key: String,
    val title: String,
    val subtitle: String? = null,
    val coverUrl: String?,
    val onClick: () -> Unit,
    val onLongClick: (() -> Unit)? = null,
    val playProgress: Float? = null,
    val isFinished: Boolean = false,
    val coverKind: CoverArtKind = CoverArtKind.Music,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryBannerRow(
    item: LibraryCoverItem,
    modifier: Modifier = Modifier,
) {
    SoundnavMediaListRow(
        title = item.title,
        subtitle = item.subtitle.orEmpty(),
        coverUrl = item.coverUrl,
        coverContentDescription = item.title,
        coverKind = item.coverKind,
        circularCover = item.coverKind == CoverArtKind.Person,
        onClick = item.onClick,
        onLongClick = item.onLongClick,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    )
}

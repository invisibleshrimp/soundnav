package se.soundnav.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import se.soundnav.app.R
import se.soundnav.app.data.local.LibrarySecondaryFilterType
import se.soundnav.app.data.local.LibrarySortOrder
import se.soundnav.app.data.local.LibraryViewMode
import se.soundnav.app.ui.theme.SoundnavPurple

private val LibraryToolbarTouchSize = 48.dp
private val LibraryToolbarIconSize = 22.dp

private enum class LibraryToolbarSheet {
    Sort,
    FilterType,
    FilterValue,
}

private fun nextViewMode(current: LibraryViewMode): LibraryViewMode {
    val modes = LibraryViewMode.entries
    return modes[(modes.indexOf(current) + 1) % modes.size]
}

@Composable
fun LibraryToolbarRow(
    viewMode: LibraryViewMode,
    sortOrder: LibrarySortOrder,
    availableSortOrders: List<LibrarySortOrder>,
    secondaryFilterType: LibrarySecondaryFilterType?,
    secondaryFilterValue: String?,
    availableSecondaryFilters: List<LibrarySecondaryFilterType>,
    secondaryFilterValuesFor: (LibrarySecondaryFilterType) -> List<String>,
    onViewModeChange: (LibraryViewMode) -> Unit,
    onSortOrderChange: (LibrarySortOrder) -> Unit,
    onSecondaryFilterChange: (LibrarySecondaryFilterType?, String?) -> Unit,
    modifier: Modifier = Modifier,
    bottomBarVisible: Boolean = true,
) {
    var openSheet by remember { mutableStateOf<LibraryToolbarSheet?>(null) }
    var pendingFilterType by remember { mutableStateOf<LibrarySecondaryFilterType?>(null) }
    val haptics = LocalSoundnavHaptics.current
    val pendingFilterValues = pendingFilterType?.let(secondaryFilterValuesFor).orEmpty()

    Row(
        modifier = modifier
            .fillMaxWidth()
            // The 48 dp touch targets have their own inner margin; 4 dp keeps the icons on the 16 dp grid.
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LibraryToolbarIcon(
            imageVector = viewModeIcon(viewMode),
            contentDescription = stringResource(R.string.library_toolbar_view),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            onClick = {
                haptics.perform(HapticFeedbackType.TextHandleMove)
                onViewModeChange(nextViewMode(viewMode))
            },
        )

        val sortDescription = stringResource(R.string.library_toolbar_sort)
        val sortLabel = stringResource(sortOrderLabel(sortOrder))
        Row(
            modifier = Modifier
                .heightIn(min = LibraryToolbarTouchSize)
                .clip(RoundedCornerShape(8.dp))
                .clickable(role = Role.Button) {
                    haptics.perform(HapticFeedbackType.TextHandleMove)
                    openSheet = LibraryToolbarSheet.Sort
                }
                .clearAndSetSemantics {
                    contentDescription = "$sortDescription: $sortLabel"
                    role = Role.Button
                }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Sort,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(LibraryToolbarIconSize),
            )
            Text(
                text = sortLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Box(modifier = Modifier.weight(1f)) {
            if (secondaryFilterType != null && secondaryFilterValue != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .heightIn(min = LibraryToolbarTouchSize)
                        .clickable(
                            onClickLabel = stringResource(R.string.library_toolbar_filter_clear),
                            role = Role.Button,
                        ) {
                            onSecondaryFilterChange(null, null)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(SoundnavPurple.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = secondaryFilterDisplayLabel(secondaryFilterType, secondaryFilterValue),
                            style = MaterialTheme.typography.labelMedium,
                            color = SoundnavPurple,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = null,
                            tint = SoundnavPurple,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }

        LibraryToolbarIcon(
            imageVector = Icons.Default.FilterList,
            contentDescription = stringResource(R.string.library_toolbar_filter),
            tint = if (secondaryFilterType != null) {
                SoundnavPurple
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            enabled = availableSecondaryFilters.isNotEmpty(),
            onClick = {
                haptics.perform(HapticFeedbackType.TextHandleMove)
                openSheet = LibraryToolbarSheet.FilterType
            },
        )
    }

    when (openSheet) {
        LibraryToolbarSheet.Sort -> {
            LibraryToolbarOptionsSheet(
                title = stringResource(R.string.library_toolbar_sort),
                bottomBarVisible = bottomBarVisible,
                onDismiss = { openSheet = null },
            ) {
                availableSortOrders.forEach { order ->
                    ItemActionRow(
                        icon = sortOrderIcon(order),
                        label = stringResource(sortOrderLabel(order)),
                        highlighted = order == sortOrder,
                        onClick = {
                            openSheet = null
                            onSortOrderChange(order)
                        },
                    )
                }
            }
        }
        LibraryToolbarSheet.FilterType -> {
            LibraryToolbarOptionsSheet(
                title = stringResource(R.string.library_toolbar_filter),
                bottomBarVisible = bottomBarVisible,
                onDismiss = { openSheet = null },
            ) {
                if (secondaryFilterType != null) {
                    ItemActionRow(
                        icon = Icons.Default.Clear,
                        label = stringResource(R.string.library_toolbar_filter_clear),
                        onClick = {
                            openSheet = null
                            pendingFilterType = null
                            onSecondaryFilterChange(null, null)
                        },
                    )
                }
                availableSecondaryFilters.forEach { type ->
                    ItemActionRow(
                        icon = secondaryFilterIcon(type),
                        label = stringResource(secondaryFilterLabel(type)),
                        highlighted = type == secondaryFilterType,
                        onClick = {
                            pendingFilterType = type
                            openSheet = LibraryToolbarSheet.FilterValue
                        },
                    )
                }
            }
        }
        LibraryToolbarSheet.FilterValue -> {
            val type = pendingFilterType
            if (type != null) {
                LibraryToolbarOptionsSheet(
                    title = stringResource(secondaryFilterLabel(type)),
                    bottomBarVisible = bottomBarVisible,
                    onDismiss = {
                        openSheet = null
                        pendingFilterType = null
                    },
                    scrollable = true,
                ) {
                    pendingFilterValues.forEach { value ->
                        ItemActionRow(
                            icon = if (type == secondaryFilterType && value == secondaryFilterValue) {
                                Icons.Default.Check
                            } else {
                                secondaryFilterIcon(type)
                            },
                            label = secondaryFilterDisplayLabel(type, value),
                            highlighted = type == secondaryFilterType && value == secondaryFilterValue,
                            onClick = {
                                openSheet = null
                                onSecondaryFilterChange(type, value)
                                pendingFilterType = null
                            },
                        )
                    }
                }
            }
        }
        null -> Unit
    }
}

@Composable
private fun LibraryToolbarIcon(
    imageVector: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    Box(
        modifier = Modifier
            .size(LibraryToolbarTouchSize)
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics {
                this.contentDescription = contentDescription
                this.role = Role.Button
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = imageVector,
            contentDescription = null,
            tint = if (enabled) tint else tint.copy(alpha = 0.38f),
            modifier = Modifier.size(LibraryToolbarIconSize),
        )
    }
}

@Composable
private fun LibraryToolbarOptionsSheet(
    title: String,
    bottomBarVisible: Boolean,
    onDismiss: () -> Unit,
    scrollable: Boolean = false,
    content: @Composable () -> Unit,
) {
    BottomMenuSheet(
        onDismiss = onDismiss,
        bottomBarVisible = bottomBarVisible,
        title = title,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (scrollable) {
                        Modifier
                            .heightIn(max = 420.dp)
                            .verticalScroll(rememberScrollState())
                    } else {
                        Modifier
                    },
                )
                .padding(
                    horizontal = BottomMenuSheetContentHorizontalPadding,
                    vertical = BottomMenuSheetContentVerticalPadding,
                ),
        ) {
            content()
        }
    }
}

private fun viewModeIcon(mode: LibraryViewMode): ImageVector = when (mode) {
    LibraryViewMode.LIST -> Icons.AutoMirrored.Filled.ViewList
    LibraryViewMode.COVERS -> Icons.Default.GridView
    LibraryViewMode.BANNERS -> Icons.Default.ViewCarousel
}

private fun sortOrderIcon(order: LibrarySortOrder): ImageVector = when (order) {
    LibrarySortOrder.NAME -> Icons.AutoMirrored.Filled.Sort
    LibrarySortOrder.AUTHOR -> Icons.Default.Person
    LibrarySortOrder.ADDED -> Icons.Default.Schedule
    LibrarySortOrder.YEAR -> Icons.Default.DateRange
    LibrarySortOrder.SIZE -> Icons.Default.Storage
    LibrarySortOrder.DURATION -> Icons.Default.AccessTime
    LibrarySortOrder.PROGRESS -> Icons.Default.Percent
}

private fun secondaryFilterIcon(type: LibrarySecondaryFilterType): ImageVector = when (type) {
    LibrarySecondaryFilterType.ARTIST -> Icons.Default.Person
    LibrarySecondaryFilterType.ALBUM -> Icons.Default.Album
    LibrarySecondaryFilterType.GENRE -> Icons.Default.Category
    LibrarySecondaryFilterType.AUTHOR -> Icons.Default.Person
    LibrarySecondaryFilterType.NARRATOR -> Icons.Default.Headset
    LibrarySecondaryFilterType.SERIES -> Icons.Default.AutoStories
    LibrarySecondaryFilterType.TAG -> Icons.Default.Label
    LibrarySecondaryFilterType.LANGUAGE -> Icons.Default.Language
    LibrarySecondaryFilterType.PROGRESS -> Icons.Default.Percent
    LibrarySecondaryFilterType.EXPLICIT -> Icons.Default.WarningAmber
}

private fun sortOrderLabel(order: LibrarySortOrder): Int = when (order) {
    LibrarySortOrder.NAME -> R.string.library_sort_title
    LibrarySortOrder.AUTHOR -> R.string.library_sort_author
    LibrarySortOrder.ADDED -> R.string.library_sort_added
    LibrarySortOrder.YEAR -> R.string.library_sort_year
    LibrarySortOrder.SIZE -> R.string.library_sort_size
    LibrarySortOrder.DURATION -> R.string.library_sort_duration
    LibrarySortOrder.PROGRESS -> R.string.library_sort_progress
}

private fun secondaryFilterLabel(type: LibrarySecondaryFilterType): Int = when (type) {
    LibrarySecondaryFilterType.ARTIST -> R.string.library_filter_artist
    LibrarySecondaryFilterType.ALBUM -> R.string.library_filter_album
    LibrarySecondaryFilterType.GENRE -> R.string.library_filter_genre
    LibrarySecondaryFilterType.AUTHOR -> R.string.library_filter_author
    LibrarySecondaryFilterType.NARRATOR -> R.string.library_filter_narrator
    LibrarySecondaryFilterType.SERIES -> R.string.library_filter_series
    LibrarySecondaryFilterType.TAG -> R.string.library_filter_tag
    LibrarySecondaryFilterType.LANGUAGE -> R.string.library_filter_language
    LibrarySecondaryFilterType.PROGRESS -> R.string.library_filter_progress
    LibrarySecondaryFilterType.EXPLICIT -> R.string.library_filter_explicit
}

@Composable
private fun secondaryFilterDisplayLabel(
    type: LibrarySecondaryFilterType,
    value: String,
): String = when (type) {
    LibrarySecondaryFilterType.PROGRESS -> when (value) {
        LibraryProgressFilter.NOT_STARTED -> stringResource(R.string.library_filter_progress_not_started)
        LibraryProgressFilter.IN_PROGRESS -> stringResource(R.string.library_filter_progress_in_progress)
        LibraryProgressFilter.FINISHED -> stringResource(R.string.library_filter_progress_finished)
        else -> value
    }
    LibrarySecondaryFilterType.EXPLICIT -> when (value) {
        LibraryExplicitFilter.EXPLICIT -> stringResource(R.string.library_filter_explicit_yes)
        LibraryExplicitFilter.NOT_EXPLICIT -> stringResource(R.string.library_filter_explicit_no)
        else -> value
    }
    else -> value
}

fun musicSortOrdersForFilter(filter: se.soundnav.app.ui.library.LibraryFilter?): List<LibrarySortOrder> {
    return when (filter) {
        null,
        se.soundnav.app.ui.library.LibraryFilter.Songs,
        -> listOf(
            LibrarySortOrder.NAME,
            LibrarySortOrder.AUTHOR,
            LibrarySortOrder.SIZE,
            LibrarySortOrder.DURATION,
            LibrarySortOrder.ADDED,
            LibrarySortOrder.YEAR,
        )
        se.soundnav.app.ui.library.LibraryFilter.Albums ->
            listOf(
                LibrarySortOrder.NAME,
                LibrarySortOrder.AUTHOR,
                LibrarySortOrder.ADDED,
                LibrarySortOrder.YEAR,
            )
        se.soundnav.app.ui.library.LibraryFilter.Playlists ->
            listOf(LibrarySortOrder.NAME, LibrarySortOrder.ADDED)
        else -> listOf(LibrarySortOrder.NAME)
    }
}

fun musicSecondaryFiltersForFilter(filter: se.soundnav.app.ui.library.LibraryFilter?): List<LibrarySecondaryFilterType> {
    return when (filter) {
        null,
        se.soundnav.app.ui.library.LibraryFilter.Songs,
        -> listOf(
            LibrarySecondaryFilterType.ARTIST,
            LibrarySecondaryFilterType.ALBUM,
            LibrarySecondaryFilterType.GENRE,
            LibrarySecondaryFilterType.TAG,
        )
        se.soundnav.app.ui.library.LibraryFilter.Albums ->
            listOf(LibrarySecondaryFilterType.ARTIST)
        else -> emptyList()
    }
}

fun audiobooksSortOrdersForFilter(filter: se.soundnav.app.ui.audiobooks.AudiobooksFilter?): List<LibrarySortOrder> {
    return when (filter) {
        null,
        se.soundnav.app.ui.audiobooks.AudiobooksFilter.Books,
        -> listOf(
            LibrarySortOrder.NAME,
            LibrarySortOrder.AUTHOR,
            LibrarySortOrder.SIZE,
            LibrarySortOrder.DURATION,
            LibrarySortOrder.PROGRESS,
            LibrarySortOrder.ADDED,
            LibrarySortOrder.YEAR,
        )
        se.soundnav.app.ui.audiobooks.AudiobooksFilter.Series ->
            listOf(LibrarySortOrder.NAME, LibrarySortOrder.PROGRESS)
        else -> listOf(LibrarySortOrder.NAME)
    }
}

fun audiobooksSecondaryFiltersForFilter(
    filter: se.soundnav.app.ui.audiobooks.AudiobooksFilter?,
): List<LibrarySecondaryFilterType> {
    return when (filter) {
        null,
        se.soundnav.app.ui.audiobooks.AudiobooksFilter.Books,
        -> listOf(
            LibrarySecondaryFilterType.AUTHOR,
            LibrarySecondaryFilterType.NARRATOR,
            LibrarySecondaryFilterType.SERIES,
            LibrarySecondaryFilterType.TAG,
            LibrarySecondaryFilterType.LANGUAGE,
            LibrarySecondaryFilterType.PROGRESS,
            LibrarySecondaryFilterType.EXPLICIT,
        )
        else -> emptyList()
    }
}

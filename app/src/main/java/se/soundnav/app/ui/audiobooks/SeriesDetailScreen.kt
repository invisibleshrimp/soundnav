package se.soundnav.app.ui.audiobooks

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import se.soundnav.app.AppContainer
import se.soundnav.app.R
import se.soundnav.app.ui.common.LocalSoundnavToastHostState
import se.soundnav.app.ui.common.showMessage
import se.soundnav.app.data.audiobookshelf.AbsBook
import se.soundnav.app.data.export.SoundnavExportType
import se.soundnav.app.data.export.buildSeriesExport
import se.soundnav.app.data.export.encodeSoundnavExport
import se.soundnav.app.data.export.suggestedExportFilename
import se.soundnav.app.ui.create.AddBooksToSeriesDialog
import se.soundnav.app.ui.common.CollapsingCollectionHeroScaffold
import se.soundnav.app.ui.common.CoverArtKind
import se.soundnav.app.ui.common.ErrorStateContent
import se.soundnav.app.ui.common.HeroGlassIconButton
import se.soundnav.app.ui.common.OverflowTarget
import se.soundnav.app.ui.common.SoundnavListRowDensity
import se.soundnav.app.ui.common.booksCountLabel
import se.soundnav.app.ui.common.isAudiobookTrackForBook
import se.soundnav.app.ui.player.LocalMiniPlayerOverlap
import se.soundnav.app.ui.theme.LocalSoundnavColors
import se.soundnav.app.ui.theme.PitchBlack
import se.soundnav.app.ui.theme.SoundnavPurpleLight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeriesDetailScreen(
    container: AppContainer,
    seriesId: String,
    initialName: String,
    onBack: () -> Unit,
    onDeleted: () -> Unit,
    onPlayBook: (AbsBook) -> Unit,
    onBookSelected: (AbsBook) -> Unit,
    onOverflow: (OverflowTarget) -> Unit = {},
    currentTrackId: String? = null,
    isPlaying: Boolean = false,
    refreshToken: Int = 0,
    viewModel: SeriesDetailViewModel = viewModel(
        factory = SeriesDetailViewModelFactory(container, seriesId, initialName),
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val offlineState by container.offlineLibrary.state.collectAsStateWithLifecycle()
    val miniPlayerOverlap = LocalMiniPlayerOverlap.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var menuExpanded by remember { mutableStateOf(false) }
    var showMissingSearchDialog by remember { mutableStateOf(false) }
    var missingSeriesQuery by remember(uiState.name) { mutableStateOf(uiState.name) }
    val missingSeriesSearchEnabled = container.audiobooksPreferenceStore.showMissingSeriesBooks()
    val toastHostState = LocalSoundnavToastHostState.current
    LaunchedEffect(uiState.deleteErrorMessage) {
        uiState.deleteErrorMessage?.let { message ->
            toastHostState.showMessage(message)
            viewModel.consumeDeleteError()
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.missingLookupToasts.collect { toast ->
            val message = when (toast.formatArgs.size) {
                0 -> context.getString(toast.messageRes)
                1 -> context.getString(toast.messageRes, toast.formatArgs[0])
                else -> context.getString(
                    toast.messageRes,
                    toast.formatArgs[0],
                    toast.formatArgs[1],
                )
            }
            when (toast.kind) {
                SeriesMissingLookupToastKind.Success ->
                    toastHostState.showSuccess(message, title = "")
                SeriesMissingLookupToastKind.Info ->
                    toastHostState.showInfo(message, title = "")
                SeriesMissingLookupToastKind.Warning ->
                    toastHostState.showWarning(message, title = "")
            }
        }
    }
    LaunchedEffect(refreshToken) {
        if (refreshToken > 0) {
            viewModel.refresh()
        }
    }

    var pendingExportJson by remember { mutableStateOf<String?>(null) }
    val exportSeries = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        val json = pendingExportJson
        pendingExportJson = null
        if (uri == null || json == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(json.toByteArray(Charsets.UTF_8))
            } ?: error("Could not open output stream")
            scope.launch {
                toastHostState.showMessage(context.getString(R.string.series_export_saved))
            }
        }.onFailure {
            scope.launch {
                toastHostState.showMessage(context.getString(R.string.series_export_failed))
            }
        }
    }

    fun launchExport() {
        val document = buildSeriesExport(uiState.name, uiState.books)
        pendingExportJson = encodeSoundnavExport(document)
        exportSeries.launch(suggestedExportFilename(uiState.name, SoundnavExportType.Series))
    }

    fun playBook(book: AbsBook) {
        onPlayBook(book)
    }

    Scaffold(
        containerColor = PitchBlack,
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding()),
        ) {
            when {
                uiState.isLoading && uiState.books.isEmpty() -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = SoundnavPurpleLight,
                    )
                }
                uiState.errorMessage != null && uiState.books.isEmpty() -> {
                    ErrorStateContent(
                        message = uiState.errorMessage.orEmpty(),
                        onRetry = viewModel::refresh,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                else -> {
                    val coverImageUrl = uiState.books.firstOrNull()?.coverUrl
                    CollapsingCollectionHeroScaffold(
                        modifier = Modifier.fillMaxSize(),
                        title = uiState.name.ifBlank {
                            stringResource(R.string.audiobooks_filter_series)
                        },
                        coverImageUrl = coverImageUrl,
                        subtitle = when {
                            uiState.books.isEmpty() -> null
                            uiState.missingBookCount > 0 -> stringResource(
                                R.string.series_books_owned_and_missing,
                                uiState.books.size,
                                uiState.missingBookCount,
                            )
                            else -> booksCountLabel(uiState.books.size)
                        },
                        showPlay = uiState.books.isNotEmpty(),
                        showShuffle = uiState.books.isNotEmpty(),
                        coverKind = CoverArtKind.Book,
                        onBack = onBack,
                        onPlay = { playBook(uiState.books.first()) },
                        onShuffle = { playBook(uiState.books.shuffled().first()) },
                        topActions = {
                            val topActionTint = if (!coverImageUrl.isNullOrBlank() || LocalSoundnavColors.current.isDark) {
                                Color.White
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                            Box {
                                HeroGlassIconButton(
                                    onClick = { menuExpanded = true },
                                    contentDescription = stringResource(R.string.series_menu),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = null,
                                        tint = topActionTint,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                DropdownMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.series_add_books)) },
                                        onClick = {
                                            menuExpanded = false
                                            viewModel.openAddBooksDialog()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.series_export)) },
                                        onClick = {
                                            menuExpanded = false
                                            launchExport()
                                        },
                                    )
                                    if (missingSeriesSearchEnabled) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.series_search_missing_books)) },
                                            onClick = {
                                                menuExpanded = false
                                                missingSeriesQuery = uiState.name
                                                showMissingSearchDialog = true
                                            },
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.series_delete)) },
                                        onClick = {
                                            menuExpanded = false
                                            viewModel.showDeleteConfirmation()
                                        },
                                    )
                                }
                            }
                        },
                    ) {
                        itemsIndexed(
                            uiState.listEntries,
                            key = { _, entry -> entry.stableKey },
                        ) { index, entry ->
                            when (entry) {
                                is SeriesBookListEntry.Owned -> {
                                    val book = entry.book
                                    AbsBookListRow(
                                        book = book,
                                        downloaded = book.id in uiState.downloadedBookIds,
                                        offlineProgress = offlineState.playlistProgress[book.id],
                                        isCurrent = isAudiobookTrackForBook(currentTrackId, book.id),
                                        isPlaying = isPlaying,
                                        showSeriesSequence = true,
                                        density = SoundnavListRowDensity.Compact,
                                        onClick = { onBookSelected(book) },
                                        onOverflow = {
                                            onOverflow(
                                                OverflowTarget.AbsBookItem(
                                                    book = book,
                                                    seriesId = seriesId,
                                                    seriesName = uiState.name,
                                                ),
                                            )
                                        },
                                    )
                                }
                                is SeriesBookListEntry.Missing -> {
                                    MissingSeriesBookListRow(remote = entry.remote)
                                }
                            }
                            if (index < uiState.listEntries.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                                )
                            }
                        }
                        item { Spacer(modifier = Modifier.height(24.dp + miniPlayerOverlap)) }
                    }
                }
            }
        }
    }

    if (uiState.showAddBooksDialog) {
        AddBooksToSeriesDialog(
            books = uiState.availableBooks,
            isLoading = uiState.isLoadingAvailableBooks,
            isSaving = uiState.isAddingBooks,
            errorMessage = uiState.errorMessage,
            onDismiss = viewModel::dismissAddBooksDialog,
            onAdd = viewModel::addBooksToSeries,
        )
    }

    if (uiState.showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = viewModel::dismissDeleteConfirmation,
            title = { Text(stringResource(R.string.series_delete)) },
            text = {
                Text(
                    stringResource(
                        R.string.series_delete_message,
                        uiState.name,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.deleteSeries(onDeleted) },
                    enabled = !uiState.isDeleting,
                ) {
                    Text(
                        stringResource(
                            if (uiState.isDeleting) R.string.series_delete_deleting
                            else R.string.series_delete,
                        ),
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissDeleteConfirmation,
                    enabled = !uiState.isDeleting,
                ) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    if (showMissingSearchDialog) {
        AlertDialog(
            onDismissRequest = { showMissingSearchDialog = false },
            title = { Text(stringResource(R.string.series_search_missing_books)) },
            text = {
                Column {
                    OutlinedTextField(
                        value = missingSeriesQuery,
                        onValueChange = { missingSeriesQuery = it },
                        label = { Text(stringResource(R.string.series_search_missing_books_series_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = missingSeriesQuery.isNotBlank(),
                    onClick = {
                        val query = missingSeriesQuery.trim()
                        showMissingSearchDialog = false
                        scope.launch {
                            toastHostState.showInfo(
                                message = context.getString(
                                    R.string.series_search_missing_books_toast_started,
                                    query,
                                ),
                                title = "",
                            )
                        }
                        viewModel.searchMissingBooksForSeries(query)
                    },
                ) {
                    Text(stringResource(R.string.common_search))
                }
            },
            dismissButton = {
                TextButton(onClick = { showMissingSearchDialog = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

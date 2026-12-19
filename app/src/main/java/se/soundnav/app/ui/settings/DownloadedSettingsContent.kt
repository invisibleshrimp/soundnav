package se.soundnav.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import se.soundnav.app.AppContainer
import se.soundnav.app.R
import se.soundnav.app.data.network.NavidromeRepository
import se.soundnav.app.data.offline.OfflineDownloadItem
import se.soundnav.app.data.offline.OfflineDownloadKind
import se.soundnav.app.data.offline.DownloadQueueWorker
import se.soundnav.app.data.offline.OfflineMaintenanceWorker
import se.soundnav.app.data.audiobookshelf.AbsSeries
import se.soundnav.app.ui.theme.SoundnavPurpleLight
import java.util.Locale

@Composable
fun DownloadedSettingsContent(
    container: AppContainer,
    contentPadding: PaddingValues,
    manageContent: Boolean,
    onOpenManager: () -> Unit,
    downloadStorageLimitBytes: Long,
    onDownloadStorageLimitChanged: (Long) -> Unit,
    concurrentDownloads: Int,
    onConcurrentDownloadsChanged: (Int) -> Unit,
    autoDownloadNextAudiobook: Boolean,
    onAutoDownloadNextAudiobookChanged: (Boolean) -> Unit,
    wifiOnlyDownloads: Boolean,
    onWifiOnlyDownloadsChanged: (Boolean) -> Unit,
    requireChargingDownloads: Boolean,
    onRequireChargingDownloadsChanged: (Boolean) -> Unit,
    onRegisterDrawerBackIntercept: ((() -> Boolean)?) -> Unit = {},
) {
    val offlineLibrary = container.offlineLibrary
    val offlineState by offlineLibrary.state.collectAsStateWithLifecycle()
    val queuedDownloads by container.downloadQueueStore.queue.collectAsStateWithLifecycle()
    val queuePaused by container.downloadQueueStore.paused.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val items = remember(offlineState) { offlineLibrary.listDownloadItems() }
    val songs = remember(items) { items.filter { it.kind == OfflineDownloadKind.Song } }
    val books = remember(items) { items.filter { it.kind == OfflineDownloadKind.Book } }
    val totalBytes = remember(items) { items.sumOf { it.bytes } }
    val downloadPrefs = container.downloadPreferenceStore
    val autoOffline by downloadPrefs.autoOfflineLibrary.collectAsStateWithLifecycle()
    var series by remember { mutableStateOf<List<AbsSeries>>(emptyList()) }
    var offlineSeriesIds by remember { mutableStateOf(downloadPrefs.getOfflineSeriesIds()) }
    var cleanupDays by remember { mutableStateOf(downloadPrefs.getAutoCleanupDays()) }

    LaunchedEffect(container) {
        if (container.audiobookshelfRepository.hasConfiguredBackend()) {
            series = runCatching { container.audiobookshelfRepository.getSeries() }.getOrDefault(emptyList())
        }
    }

    var pendingDelete by remember { mutableStateOf<OfflineDownloadItem?>(null) }
    var showClearAll by remember { mutableStateOf(false) }
    var showSeriesPicker by remember { mutableStateOf(false) }
    var isBusy by remember { mutableStateOf(false) }
    val hasDownloadDialog = pendingDelete != null || showClearAll || showSeriesPicker

    SideEffect {
        onRegisterDrawerBackIntercept(
            if (hasDownloadDialog) {
                {
                    when {
                        pendingDelete != null && !isBusy -> {
                            pendingDelete = null
                            true
                        }
                        showClearAll && !isBusy -> {
                            showClearAll = false
                            true
                        }
                        showSeriesPicker -> {
                            showSeriesPicker = false
                            true
                        }
                        else -> false
                    }
                }
            } else {
                null
            },
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        if (!manageContent) {
        item {
            SettingsHubGroup {
                SettingsClickRow(
                    title = stringResource(R.string.settings_download_manage),
                    subtitle = if (queuedDownloads.isNotEmpty()) {
                        stringResource(R.string.settings_download_queue_active, queuedDownloads.size)
                    } else {
                        stringResource(R.string.settings_downloaded_total, formatBytes(totalBytes))
                    },
                    icon = Icons.Default.DownloadDone,
                    onClick = onOpenManager,
                )
            }
        }
        item {
            SettingsHubSection(title = stringResource(R.string.settings_section_downloads)) {
                SettingsToggleRow(
                    title = stringResource(R.string.settings_wifi_only_downloads),
                    subtitle = stringResource(R.string.settings_wifi_only_downloads_hint),
                    icon = Icons.Default.Wifi,
                    checked = wifiOnlyDownloads,
                    onCheckedChange = onWifiOnlyDownloadsChanged,
                )
                SettingsToggleRow(
                    title = stringResource(R.string.settings_require_charging_downloads),
                    subtitle = stringResource(R.string.settings_require_charging_downloads_hint),
                    icon = Icons.Default.Power,
                    checked = requireChargingDownloads,
                    onCheckedChange = onRequireChargingDownloadsChanged,
                )
                SettingsToggleRow(
                    title = stringResource(R.string.settings_download_auto_next_audiobook),
                    subtitle = stringResource(R.string.settings_download_auto_next_audiobook_hint),
                    icon = Icons.Default.Headset,
                    checked = autoDownloadNextAudiobook,
                    onCheckedChange = onAutoDownloadNextAudiobookChanged,
                )
                SettingsFieldBlock(
                    title = stringResource(R.string.settings_download_concurrency),
                    subtitle = stringResource(R.string.settings_download_concurrency_hint),
                ) {
                    SettingsDropdown(
                        selectedLabel = concurrentDownloads.toString(),
                        options = (1..4).map { it.toString() to it.toString() },
                        onOptionSelected = { onConcurrentDownloadsChanged(it.toInt()) },
                    )
                }
                SettingsFieldBlock(
                    title = stringResource(R.string.settings_download_storage_limit),
                    subtitle = stringResource(R.string.settings_download_storage_limit_hint),
                ) {
                    val limits = listOf(0L, 512L * 1024 * 1024, 1L * 1024 * 1024 * 1024,
                        5L * 1024 * 1024 * 1024, 10L * 1024 * 1024 * 1024)
                    SettingsDropdown(
                        selectedLabel = if (downloadStorageLimitBytes == 0L) {
                            stringResource(R.string.settings_download_storage_unlimited)
                        } else {
                            formatBytes(downloadStorageLimitBytes)
                        },
                        options = limits.map { bytes ->
                            bytes.toString() to if (bytes == 0L) {
                                stringResource(R.string.settings_download_storage_unlimited)
                            } else {
                                formatBytes(bytes)
                            }
                        },
                        onOptionSelected = { onDownloadStorageLimitChanged(it.toLong()) },
                    )
                }
            }
        }
        item {
            SettingsHubSection(title = stringResource(R.string.settings_download_automation)) {
                SettingsToggleRow(
                    title = stringResource(R.string.settings_offline_music_library),
                    checked = autoOffline.music,
                    onCheckedChange = downloadPrefs::setAutoOfflineMusic,
                    showDivider = true,
                )
                SettingsToggleRow(
                    title = stringResource(R.string.settings_offline_audiobook_library),
                    checked = autoOffline.audiobooks,
                    onCheckedChange = downloadPrefs::setAutoOfflineAudiobooks,
                    showDivider = true,
                )
                SettingsFieldBlock(
                    title = stringResource(R.string.settings_download_cleanup),
                    subtitle = stringResource(R.string.settings_download_cleanup_hint),
                ) {
                    val choices = listOf(0, 30, 90)
                    SettingsDropdown(
                        selectedLabel = if (cleanupDays == 0) stringResource(R.string.settings_download_cleanup_off)
                            else stringResource(R.string.settings_download_cleanup_days, cleanupDays),
                        options = choices.map { days ->
                            days.toString() to if (days == 0) stringResource(R.string.settings_download_cleanup_off)
                                else stringResource(R.string.settings_download_cleanup_days, days)
                        },
                        onOptionSelected = { value ->
                            cleanupDays = value.toInt()
                            downloadPrefs.setAutoCleanupDays(cleanupDays)
                            OfflineMaintenanceWorker.runSoon(container.applicationContext)
                        },
                    )
                }
                if (container.audiobookshelfRepository.hasConfiguredBackend()) {
                    SettingsClickRow(
                        title = stringResource(R.string.settings_download_series_automation_title),
                        subtitle = stringResource(R.string.settings_download_series_automation_hint),
                        icon = Icons.Default.Headset,
                        trailingText = stringResource(
                            R.string.settings_download_series_selected_count,
                            offlineSeriesIds.size,
                        ),
                        onClick = { showSeriesPicker = true },
                    )
                }
            }
        }
        }
        if (manageContent) {
        if (offlineState.songProgress.isNotEmpty() || offlineState.retryStatus.isNotEmpty()) {
            item {
                SettingsHubSection(title = stringResource(R.string.settings_download_status)) {
                    SettingsGroupContent {
                        val active = offlineState.songProgress.size
                        if (active > 0) {
                            Text(
                                stringResource(R.string.settings_download_active, active),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        offlineState.retryStatus.values.forEach { retry ->
                            Text(
                                stringResource(
                                    R.string.settings_download_retry_status,
                                    retry.title,
                                    retry.attempt,
                                    retry.maxAttempts,
                                    retry.message.orEmpty(),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        if (queuedDownloads.isNotEmpty()) {
            item {
                SettingsHubSection(title = stringResource(R.string.settings_download_queue)) {
                    SettingsGroupContent(showDivider = true) {
                        Text(
                            if (queuePaused) stringResource(R.string.settings_download_queue_paused)
                            else if (offlineState.songProgress.isNotEmpty()) {
                                stringResource(R.string.settings_download_queue_active, queuedDownloads.size)
                            } else {
                                stringResource(
                                    when {
                                        wifiOnlyDownloads && requireChargingDownloads ->
                                            R.string.settings_download_queue_waiting_wifi_charging
                                        wifiOnlyDownloads ->
                                            R.string.settings_download_queue_waiting_wifi
                                        requireChargingDownloads ->
                                            R.string.settings_download_queue_waiting_charging
                                        else ->
                                            R.string.settings_download_queue_waiting_network
                                    },
                                    queuedDownloads.size,
                                )
                            },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        queuedDownloads.groupBy { it.groupId ?: it.id }.values.forEach { group ->
                        if (group.size > 1) {
                            Text(
                                stringResource(
                                    R.string.settings_download_queue_group,
                                    group.first().groupTitle ?: group.first().groupId.orEmpty(),
                                    group.size,
                                ),
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                        group.forEach { queued ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(queued.title, style = MaterialTheme.typography.bodySmall)
                                    val progress = offlineState.songProgress[queued.id]
                                    if (progress != null) {
                                        LinearProgressIndicator(
                                            progress = { progress },
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        )
                                        val downloaded = offlineState.transferredBytes[queued.id] ?: 0L
                                        val expected = offlineState.expectedBytes[queued.id] ?: 0L
                                        val speed = offlineState.bytesPerSecond[queued.id] ?: 0L
                                        Text(
                                            if (expected > 0L) {
                                                val remaining = (expected - downloaded).coerceAtLeast(0L)
                                                val seconds = if (speed > 0) remaining / speed else 0L
                                                stringResource(
                                                    R.string.settings_download_queue_progress,
                                                    (progress * 100).toInt(),
                                                    formatBytes(remaining),
                                                    seconds,
                                                )
                                            } else {
                                                stringResource(R.string.settings_download_queue_downloading)
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    } else if (queued.lastError == null && queued.estimatedBytes != null) {
                                        Text(
                                            stringResource(
                                                R.string.settings_download_queue_estimated,
                                                formatBytes(queued.estimatedBytes),
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    }
                                    queued.lastError?.let { error ->
                                        Text(
                                            error,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                    if (queued.paused) {
                                        Text(
                                            stringResource(R.string.settings_download_queue_paused),
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    }
                                }
                                TextButton(onClick = {
                                    container.downloadQueueStore.setItemPaused(queued.id, !queued.paused)
                                    if (queued.paused) DownloadQueueWorker.schedule(container.applicationContext)
                                }) {
                                    Text(stringResource(
                                        if (queued.paused) R.string.settings_download_queue_resume
                                        else R.string.settings_download_queue_pause,
                                    ))
                                }
                                if (queued.lastError != null) {
                                    TextButton(onClick = {
                                        container.downloadQueueStore.retry(queued.id)
                                        DownloadQueueWorker.schedule(container.applicationContext)
                                    }) { Text(stringResource(R.string.settings_download_queue_retry)) }
                                }
                                TextButton(onClick = {
                                    offlineLibrary.cancelQueuedSong(queued.id)
                                }) { Text(stringResource(R.string.common_cancel)) }
                            }
                        }
                        }
                    }
                    SettingsGroupContent {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (queuePaused) {
                            SettingsOutlineButton(onClick = {
                                container.downloadQueueStore.setPaused(false)
                                DownloadQueueWorker.schedule(container.applicationContext)
                            }) { Text(stringResource(R.string.settings_download_queue_resume)) }
                            } else {
                            SettingsOutlineButton(onClick = {
                                container.downloadQueueStore.setPaused(true)
                                DownloadQueueWorker.cancel(container.applicationContext)
                            }) { Text(stringResource(R.string.settings_download_queue_pause)) }
                            }
                            SettingsOutlineButton(onClick = {
                                queuedDownloads.forEach { offlineLibrary.cancelQueuedSong(it.id) }
                                container.downloadQueueStore.clear()
                                DownloadQueueWorker.cancel(container.applicationContext)
                            }) { Text(stringResource(R.string.settings_download_queue_clear)) }
                        }
                    }
                }
            }
        }
        item {
            SettingsHubSection(title = stringResource(R.string.settings_section_storage)) {
                SettingsGroupContent(showDivider = items.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.settings_downloaded_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(
                            R.string.settings_downloaded_total,
                            formatBytes(totalBytes),
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = SoundnavPurpleLight,
                    )
                }
                if (items.isNotEmpty()) {
                    SettingsClickRow(
                        title = stringResource(R.string.settings_downloaded_clear_all),
                        icon = Icons.Default.Delete,
                        showChevron = false,
                        destructive = true,
                        enabled = !isBusy,
                        onClick = { showClearAll = true },
                    )
                }
            }
        }

        if (items.isEmpty()) {
            item {
                SettingsEmptyState(
                    icon = Icons.Default.DownloadDone,
                    title = stringResource(R.string.settings_title_downloaded),
                    message = stringResource(R.string.settings_downloaded_empty),
                )
            }
        } else {
            if (songs.isNotEmpty()) {
                item {
                    DownloadSectionCard(
                        title = stringResource(R.string.settings_downloaded_songs),
                        items = songs,
                        enabled = !isBusy,
                        coverUrl = { musicCoverUrl(container.repository, it.coverArt) },
                        onDelete = { pendingDelete = it },
                    )
                }
            }
            if (books.isNotEmpty()) {
                item {
                    DownloadSectionCard(
                        title = stringResource(R.string.settings_downloaded_books),
                        items = books,
                        enabled = !isBusy,
                        coverUrl = { it.coverArt },
                        onDelete = { pendingDelete = it },
                    )
                }
            }
        }
        }
    }

    if (showSeriesPicker) {
        AlertDialog(
            onDismissRequest = { showSeriesPicker = false },
            title = {
                Text(stringResource(R.string.settings_download_series_picker_title))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.settings_download_series_picker_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (series.isEmpty()) {
                        Text(
                            text = stringResource(R.string.settings_download_series_none),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(vertical = 16.dp),
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 420.dp),
                        ) {
                            items(series, key = { it.id }) { item ->
                                SettingsToggleRow(
                                    title = item.name,
                                    checked = item.id in offlineSeriesIds,
                                    onCheckedChange = { enabled ->
                                        downloadPrefs.setSeriesOffline(item.id, enabled)
                                        offlineSeriesIds = downloadPrefs.getOfflineSeriesIds()
                                        OfflineMaintenanceWorker.runSoon(container.applicationContext)
                                    },
                                    showDivider = item != series.last(),
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSeriesPicker = false }) {
                    Text(stringResource(R.string.common_close))
                }
            },
        )
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { if (!isBusy) pendingDelete = null },
            title = { Text(stringResource(R.string.settings_downloaded_delete_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.settings_downloaded_delete_message,
                        item.title,
                        formatBytes(item.bytes),
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            isBusy = true
                            try {
                                offlineLibrary.removeDownloadItem(item)
                            } finally {
                                isBusy = false
                                pendingDelete = null
                            }
                        }
                    },
                    enabled = !isBusy,
                ) {
                    Text(stringResource(R.string.settings_downloaded_delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDelete = null },
                    enabled = !isBusy,
                ) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    if (showClearAll) {
        AlertDialog(
            onDismissRequest = { if (!isBusy) showClearAll = false },
            title = { Text(stringResource(R.string.settings_downloaded_clear_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.settings_downloaded_clear_message,
                        formatBytes(totalBytes),
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            isBusy = true
                            try {
                                offlineLibrary.removeAllDownloads()
                            } finally {
                                isBusy = false
                                showClearAll = false
                            }
                        }
                    },
                    enabled = !isBusy,
                ) {
                    Text(stringResource(R.string.settings_downloaded_clear_all))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearAll = false },
                    enabled = !isBusy,
                ) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

@Composable
private fun DownloadSectionCard(
    title: String,
    items: List<OfflineDownloadItem>,
    enabled: Boolean,
    coverUrl: (OfflineDownloadItem) -> String?,
    onDelete: (OfflineDownloadItem) -> Unit,
) {
    SettingsHubSection(title = title) {
        items.forEachIndexed { index, item ->
            Column(modifier = Modifier.fillMaxWidth()) {
                DownloadRow(
                    item = item,
                    coverUrl = coverUrl(item),
                    enabled = enabled,
                    onDelete = { onDelete(item) },
                )
                if (index != items.lastIndex) {
                    SettingsItemDivider()
                }
            }
        }
    }
}

@Composable
private fun DownloadRow(
    item: OfflineDownloadItem,
    coverUrl: String?,
    enabled: Boolean,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center,
        ) {
            if (!coverUrl.isNullOrBlank()) {
                AsyncImage(
                    model = coverUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Icon(
                    imageVector = if (item.kind == OfflineDownloadKind.Book) {
                        Icons.Default.Headset
                    } else {
                        Icons.Default.MusicNote
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = buildString {
                    item.subtitle?.takeIf { it.isNotBlank() }?.let {
                        append(it)
                        append(" · ")
                    }
                    append(formatBytes(item.bytes))
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onDelete, enabled = enabled) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = stringResource(R.string.settings_downloaded_delete),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun musicCoverUrl(repository: NavidromeRepository, coverArt: String?): String? {
    if (coverArt.isNullOrBlank()) return null
    if (coverArt.startsWith("http://") || coverArt.startsWith("https://")) return coverArt
    return repository.getCoverArtUrl(coverArt)
}

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.2f GB", gb)
}

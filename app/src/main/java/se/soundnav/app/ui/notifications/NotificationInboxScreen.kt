package se.soundnav.app.ui.notifications

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import se.soundnav.app.R
import se.soundnav.app.data.local.SavedNotification
import se.soundnav.app.data.local.SavedNotificationKind
import se.soundnav.app.data.local.SavedNotificationsStore
import se.soundnav.app.ui.common.ReportScrollToTop
import se.soundnav.app.ui.player.LocalMiniPlayerOverlap
import se.soundnav.app.ui.settings.SettingsEmptyState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NotificationInboxButton(hasUnread: Boolean, onClick: () -> Unit) {
    val unreadLabel = stringResource(R.string.notifications_inbox_new)
    val modifier = if (hasUnread) Modifier.semantics { stateDescription = unreadLabel } else Modifier
    IconButton(onClick = onClick, modifier = modifier) {
        Box(Modifier.size(24.dp)) {
            Icon(Icons.Outlined.Notifications, stringResource(R.string.settings_title_notifications))
            if (hasUnread) {
                Badge(
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = 2.dp, y = (-1).dp).size(8.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NotificationInboxScreen(
    store: SavedNotificationsStore,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val notifications by store.items.collectAsStateWithLifecycle(minActiveState = Lifecycle.State.RESUMED)
    var newIds by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var selectedForRemoval by rememberSaveable { mutableStateOf<String?>(null) }
    var showClearMenu by remember { mutableStateOf(false) }
    var showClearConfirmation by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(notifications) {
        val unread = notifications.filter { it.isUnread }.mapTo(mutableSetOf()) { it.id }
        if (unread.isNotEmpty()) {
            val seenOnThisVisit = newIds.toSet() + unread
            newIds = ArrayList(notifications.map { it.id }.filter { it in seenOnThisVisit })
            store.markSeen(unread)
        }
    }
    val (new, earlier) = remember(notifications, newIds) {
        val ids = newIds.toSet()
        notifications.partition { it.isUnread || it.id in ids }
    }

    val listState = rememberLazyListState()
    ReportScrollToTop(listState)
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.settings_title_notifications)) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.settings_back))
                }
            },
            actions = {
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Outlined.Settings, stringResource(R.string.nav_settings))
                }
                if (notifications.isNotEmpty()) {
                    Box {
                        IconButton(onClick = { showClearMenu = true }) {
                            Icon(Icons.Default.MoreVert, stringResource(R.string.player_more_options))
                        }
                        DropdownMenu(expanded = showClearMenu, onDismissRequest = { showClearMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.settings_notifications_clear)) },
                                onClick = {
                                    showClearMenu = false
                                    showClearConfirmation = true
                                },
                            )
                        }
                    }
                }
            },
        )

        val bottomInset = LocalMiniPlayerOverlap.current
        if (notifications.isEmpty()) {
            Box(
                Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, bottom = bottomInset),
                contentAlignment = Alignment.Center,
            ) {
                SettingsEmptyState(
                    icon = Icons.Outlined.Notifications,
                    title = stringResource(R.string.settings_notifications_history),
                    message = stringResource(R.string.settings_notifications_empty),
                    actionLabel = stringResource(R.string.nav_settings),
                    onAction = onOpenSettings,
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomInset + 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (new.isNotEmpty()) {
                    item(key = "new-heading") {
                        InboxHeading(stringResource(R.string.notifications_inbox_new))
                    }
                    items(new, key = SavedNotification::id) { notification ->
                        NotificationCard(notification) { selectedForRemoval = notification.id }
                    }
                }
                if (earlier.isNotEmpty()) {
                    item(key = "earlier-heading") {
                        InboxHeading(stringResource(R.string.notifications_inbox_earlier))
                    }
                    items(earlier, key = SavedNotification::id) { notification ->
                        NotificationCard(notification) { selectedForRemoval = notification.id }
                    }
                }
            }
        }
    }

    val toRemove = notifications.firstOrNull { it.id == selectedForRemoval }
    if (toRemove != null) {
        NotificationConfirmation(
            title = stringResource(R.string.settings_notifications_delete_title),
            message = stringResource(R.string.settings_notifications_delete_message, toRemove.displayTitle),
            action = stringResource(R.string.settings_notifications_delete_confirm),
            onDismiss = { selectedForRemoval = null },
            onConfirm = {
                store.remove(toRemove.id)
                selectedForRemoval = null
            },
        )
    }

    if (showClearConfirmation && notifications.isNotEmpty()) {
        NotificationConfirmation(
            title = stringResource(R.string.settings_notifications_clear_title),
            message = stringResource(R.string.settings_notifications_clear_message, notifications.size),
            action = stringResource(R.string.settings_notifications_clear),
            onDismiss = { showClearConfirmation = false },
            onConfirm = {
                store.clear()
                showClearConfirmation = false
            },
        )
    }
}

private val SavedNotification.displayTitle: String
    get() = releaseTitle.ifBlank { title }

@Composable
private fun InboxHeading(title: String) {
    Text(
        title,
        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
        style = MaterialTheme.typography.titleMedium,
    )
}

@Composable
private fun NotificationCard(notification: SavedNotification, onRemove: () -> Unit) {
    val isAlbum = notification.kind == SavedNotificationKind.Album
    val kindLabel = stringResource(
        if (isAlbum) R.string.settings_notifications_type_album else R.string.settings_notifications_type_book,
    )
    val date = remember(notification.createdAtEpochMs) {
        DateUtils.getRelativeTimeSpanString(
            notification.createdAtEpochMs,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS,
        ).toString()
    }
    var showMenu by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                modifier = Modifier.size(42.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(if (isAlbum) Icons.Outlined.Album else Icons.AutoMirrored.Outlined.MenuBook, kindLabel)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(notification.displayTitle, style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(R.string.settings_notifications_item_subtitle, kindLabel, notification.creatorName, date),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(Icons.Default.MoreVert, stringResource(R.string.item_actions_menu))
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.settings_notifications_delete_confirm)) },
                        onClick = {
                            showMenu = false
                            onRemove()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationConfirmation(
    title: String,
    message: String,
    action: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(action, color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        },
    )
}

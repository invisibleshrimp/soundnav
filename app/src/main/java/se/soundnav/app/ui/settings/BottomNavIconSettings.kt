package se.soundnav.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import se.soundnav.app.R
import se.soundnav.app.data.local.AudiobooksBottomNavIcon
import se.soundnav.app.data.local.BottomNavIconPreferences
import se.soundnav.app.data.local.BottomNavSelectionStyle
import se.soundnav.app.data.local.BottomNavTabId
import se.soundnav.app.data.local.HomeBottomNavIcon
import se.soundnav.app.data.local.MusicBottomNavIcon
import se.soundnav.app.data.local.SearchBottomNavIcon
import se.soundnav.app.data.local.StatsBottomNavIcon
import se.soundnav.app.data.local.SoundnavAccentColor
import se.soundnav.app.ui.theme.bottomNavColors
import se.soundnav.app.ui.common.BottomMenuBarHeight
import se.soundnav.app.ui.navigation.BottomNavSelectedUnderline
import se.soundnav.app.ui.navigation.bottomNavSelectedTreatment
import se.soundnav.app.ui.navigation.iconPair
import se.soundnav.app.ui.navigation.iconPairFor
import se.soundnav.app.ui.navigation.toDestination
import se.soundnav.app.ui.theme.LocalSoundnavColors
import se.soundnav.app.ui.theme.SoundnavColors
import se.soundnav.app.ui.theme.SoundnavPurple
import kotlin.math.roundToInt

@Composable
fun BottomNavIconSettings(
    preferences: BottomNavIconPreferences,
    tabOrder: List<BottomNavTabId>,
    onHomeSelected: (HomeBottomNavIcon) -> Unit,
    onSearchSelected: (SearchBottomNavIcon) -> Unit,
    onMusicSelected: (MusicBottomNavIcon) -> Unit,
    onAudiobooksSelected: (AudiobooksBottomNavIcon) -> Unit,
    onStatsSelected: (StatsBottomNavIcon) -> Unit,
    onTabOrderChanged: (List<BottomNavTabId>) -> Unit,
    modifier: Modifier = Modifier,
    bottomNavOpacity: Float = 1f,
    bottomNavColor: SoundnavAccentColor? = null,
    showJoinedPlayer: Boolean = false,
    showLabels: Boolean = true,
    barHeight: Dp = BottomMenuBarHeight,
    selectionStyle: BottomNavSelectionStyle = BottomNavSelectionStyle.ICON_TINT,
) {
    var editingTab by remember { mutableStateOf<BottomNavTabId?>(null) }
    val previewColors = LocalSoundnavColors.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.settings_bottom_nav_preview),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.settings_bottom_nav_interaction_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ReorderableBottomNavPreview(
            preferences = preferences,
            tabOrder = tabOrder,
            colors = previewColors,
            bottomNavOpacity = bottomNavOpacity,
            bottomNavColor = bottomNavColor,
            showJoinedPlayer = showJoinedPlayer,
            showLabels = showLabels,
            barHeight = barHeight,
            selectionStyle = selectionStyle,
            onTabClick = { editingTab = it },
            onReorder = { from, to ->
                if (from == to) return@ReorderableBottomNavPreview
                val updated = tabOrder.toMutableList()
                val item = updated.removeAt(from)
                updated.add(to, item)
                onTabOrderChanged(updated)
            },
        )
    }

    editingTab?.let { tab ->
        BottomNavIconPickerDialog(
            tab = tab,
            preferences = preferences,
            onDismiss = { editingTab = null },
            onHomeSelected = {
                onHomeSelected(it)
                editingTab = null
            },
            onSearchSelected = {
                onSearchSelected(it)
                editingTab = null
            },
            onMusicSelected = {
                onMusicSelected(it)
                editingTab = null
            },
            onAudiobooksSelected = {
                onAudiobooksSelected(it)
                editingTab = null
            },
            onStatsSelected = {
                onStatsSelected(it)
                editingTab = null
            },
        )
    }
}

@Composable
private fun ReorderableBottomNavPreview(
    preferences: BottomNavIconPreferences,
    tabOrder: List<BottomNavTabId>,
    colors: SoundnavColors,
    bottomNavOpacity: Float,
    bottomNavColor: SoundnavAccentColor?,
    showJoinedPlayer: Boolean,
    showLabels: Boolean,
    barHeight: Dp,
    selectionStyle: BottomNavSelectionStyle,
    onTabClick: (BottomNavTabId) -> Unit,
    onReorder: (from: Int, to: Int) -> Unit,
) {
    var rowWidthPx by remember { mutableFloatStateOf(0f) }
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    val tabs = tabOrder
    val palette = bottomNavColors(colors, bottomNavColor, bottomNavOpacity, SoundnavPurple)

    CompositionLocalProvider(LocalSoundnavColors provides colors) {
        val shape = RoundedCornerShape(12.dp)
        Column(
            modifier = Modifier.fillMaxWidth()
                .clip(shape)
                .border(width = 1.dp, color = colors.sheetBorder, shape = shape)
                .background(colors.background)
                .background(palette.container),
        ) {
            if (showJoinedPlayer) JoinedMiniPlayerPreview(palette.content)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { rowWidthPx = it.width.toFloat() }
                    .height(barHeight)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val slotWidth = if (tabs.isEmpty()) 0f else rowWidthPx / tabs.size
                tabs.forEachIndexed { index, tab ->
                    val icons = preferences.iconPairFor(tab)
                    val label = stringResource(tab.toDestination().labelRes)
                    val isDragging = draggingIndex == index
                    val selected = index == 0
                    val tint = if (selected) palette.selected else palette.unselected
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                alpha = if (draggingIndex != null && !isDragging) 0.55f else 1f
                                scaleX = if (isDragging) 1.08f else 1f
                                scaleY = if (isDragging) 1.08f else 1f
                            }
                            .offset {
                                IntOffset(
                                    x = if (isDragging) dragOffsetX.roundToInt() else 0,
                                    y = 0,
                                )
                            }
                            .pointerInput(tabs, slotWidth) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        draggingIndex = index
                                        dragOffsetX = 0f
                                    },
                                    onDragCancel = {
                                        draggingIndex = null
                                        dragOffsetX = 0f
                                    },
                                    onDragEnd = {
                                        val from = draggingIndex
                                        draggingIndex = null
                                        if (from != null && slotWidth > 0f) {
                                            val shift = (dragOffsetX / slotWidth).roundToInt()
                                            val to = (from + shift).coerceIn(0, tabs.lastIndex)
                                            if (to != from) onReorder(from, to)
                                        }
                                        dragOffsetX = 0f
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffsetX += dragAmount.x
                                    },
                                )
                            }
                            .clickable { onTabClick(tab) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Column(
                            modifier = Modifier.bottomNavSelectedTreatment(selected, selectionStyle, tint),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = if (selected) icons.filled else icons.outlined,
                                contentDescription = label,
                                tint = tint,
                                modifier = Modifier.size(if (showLabels) 28.dp else 30.dp),
                            )
                            if (showLabels) {
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = label,
                                    color = tint,
                                    fontSize = 10.sp,
                                    lineHeight = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        BottomNavSelectedUnderline(selected, selectionStyle, tint)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BottomNavIconPickerDialog(
    tab: BottomNavTabId,
    preferences: BottomNavIconPreferences,
    onDismiss: () -> Unit,
    onHomeSelected: (HomeBottomNavIcon) -> Unit,
    onSearchSelected: (SearchBottomNavIcon) -> Unit,
    onMusicSelected: (MusicBottomNavIcon) -> Unit,
    onAudiobooksSelected: (AudiobooksBottomNavIcon) -> Unit,
    onStatsSelected: (StatsBottomNavIcon) -> Unit,
) {
    val title = stringResource(tab.toDestination().labelRes)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(R.string.settings_bottom_nav_choose_icon, title))
        },
        text = {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (tab) {
                    BottomNavTabId.Home -> {
                        HomeBottomNavIcon.entries.forEach { option ->
                            BottomNavIconChoice(
                                icon = option.iconPair().filled,
                                selected = option == preferences.home,
                                contentDescription = title,
                                onClick = { onHomeSelected(option) },
                            )
                        }
                    }
                    BottomNavTabId.Search -> {
                        SearchBottomNavIcon.entries.forEach { option ->
                            BottomNavIconChoice(
                                icon = option.iconPair().filled,
                                selected = option == preferences.search,
                                contentDescription = title,
                                onClick = { onSearchSelected(option) },
                            )
                        }
                    }
                    BottomNavTabId.Music -> {
                        MusicBottomNavIcon.entries.forEach { option ->
                            BottomNavIconChoice(
                                icon = option.iconPair().filled,
                                selected = option == preferences.music,
                                contentDescription = title,
                                onClick = { onMusicSelected(option) },
                            )
                        }
                    }
                    BottomNavTabId.Audiobooks -> {
                        AudiobooksBottomNavIcon.entries.forEach { option ->
                            BottomNavIconChoice(
                                icon = option.iconPair().filled,
                                selected = option == preferences.audiobooks,
                                contentDescription = title,
                                onClick = { onAudiobooksSelected(option) },
                            )
                        }
                    }
                    BottomNavTabId.Stats -> {
                        StatsBottomNavIcon.entries.forEach { option ->
                            BottomNavIconChoice(
                                icon = option.iconPair().filled,
                                selected = option == preferences.stats,
                                contentDescription = title,
                                onClick = { onStatsSelected(option) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel))
            }
        },
    )
}

@Composable
private fun BottomNavIconChoice(
    icon: ImageVector,
    selected: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(shape)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) {
                    SoundnavPurple
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)
                },
                shape = shape,
            )
            .clickable(onClick = onClick)
            .semantics {
                role = Role.RadioButton
                this.selected = selected
                this.contentDescription = contentDescription
            }
            .padding(10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) SoundnavPurple else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
    }
}

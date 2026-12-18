package se.soundnav.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import se.soundnav.app.R
import se.soundnav.app.ui.theme.SoundnavSpacing

/** Minimum height of every settings row, so pages share one rhythm. */
internal val SettingsRowMinHeight = 56.dp

private val SettingsTileSize = 36.dp

/** Divider inset that lines dividers up with the text after an icon tile. */
internal val SettingsTileDividerInset = SoundnavSpacing.Md + SettingsTileSize + SoundnavSpacing.Md

/** Muted colours for the icon tiles in the settings hub. */
object SettingsTileColors {
    val Blue = Color(0xFF3B78D8)
    val Teal = Color(0xFF168F83)
    val Indigo = Color(0xFF5A5FD1)
    val Orange = Color(0xFFD9772B)
    val Green = Color(0xFF2E9A59)
    val Pink = Color(0xFFC9477A)
    val Purple = Color(0xFF8655D1)
    val Slate = Color(0xFF5B6878)
    val Amber = Color(0xFFBF8C17)
    val Red = Color(0xFFC94C47)
}

/**
 * Tonal icon tile: a soft tint of [color] behind an icon drawn in [color].
 * Calmer than a solid fill while keeping categories easy to tell apart.
 */
@Composable
fun SettingsIconTile(
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(SettingsTileSize)
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** Width of the coloured strip at the left edge of hub rows. */
internal val SettingsColorStripWidth = 48.dp

/** Fixed height of every row in the settings menu (title + one-line description). */
internal val SettingsHubRowHeight = 68.dp

/**
 * Full-height coloured strip with a white icon, placed at the left edge of a hub row.
 * The surrounding card's rounded clip shapes the strip on the first and last rows.
 */
@Composable
fun SettingsColorStrip(
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .width(SettingsColorStripWidth)
            .fillMaxHeight()
            .background(color),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(22.dp),
        )
    }
}

/** Small pill that highlights a count or status next to a hub row. */
@Composable
fun SettingsBadge(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onPrimary,
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.primary)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

data class SettingsStatusItem(
    val title: String,
    val status: String,
    val ok: Boolean,
    val icon: ImageVector? = null,
    /** Server address shown under the name, when connected. */
    val detail: String? = null,
)

/**
 * Card at the top of the hub: one tile per server, side by side, with an icon, the
 * server name, its address and a coloured connection status. Tapping opens Servers.
 */
@Composable
fun SettingsStatusCard(
    items: List<SettingsStatusItem>,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(androidx.compose.foundation.layout.IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(SoundnavSpacing.Sm),
    ) {
        items.forEach { item ->
            SettingsStatusTile(
                item = item,
                onClick = onClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun SettingsStatusTile(
    item: SettingsStatusItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val statusColor = if (item.ok) {
        SettingsTileColors.Green
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val tileShape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .clip(tileShape)
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(
                        statusColor.copy(alpha = if (item.ok) 0.16f else 0.08f),
                        MaterialTheme.colorScheme.surface,
                    ),
                ),
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            item.icon?.let { icon ->
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(statusColor.copy(alpha = if (item.ok) 1f else 0.25f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(statusColor.copy(alpha = if (item.ok) 1f else 0.45f)),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.detail?.takeIf { item.ok && it.isNotBlank() } ?: item.status,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = item.status,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
            color = statusColor,
            maxLines = 1,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(statusColor.copy(alpha = 0.14f))
                .padding(horizontal = 10.dp, vertical = 3.dp),
        )
    }
}

/** Friendly empty state with an icon, a short message and an optional action. */
@Composable
fun SettingsEmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    SettingsHubGroup {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SoundnavSpacing.Lg, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(modifier = Modifier.height(SoundnavSpacing.Md))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(20.dp))
                SettingsPrimaryButton(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

/**
 * Live preview for the theme page: a now-playing row and covers drawn with the
 * current accent colour, so colour changes are visible straight away.
 */
@Composable
fun SettingsThemePreviewCard() {
    val accent = MaterialTheme.colorScheme.primary
    val onAccent = MaterialTheme.colorScheme.onPrimary
    SettingsHubGroup {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(SoundnavSpacing.Md),
            verticalArrangement = Arrangement.spacedBy(SoundnavSpacing.Md),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(0.85f, 0.55f, 0.3f).forEach { alpha ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accent.copy(alpha = alpha)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.35f)),
                )
                Spacer(modifier = Modifier.size(SoundnavSpacing.Sm))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_mini_player_preview_title),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.settings_mini_player_preview_artist),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Pause,
                        contentDescription = null,
                        tint = onAccent,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.4f)
                        .height(4.dp)
                        .background(accent),
                )
            }
        }
    }
}

/** Current value and options of a dropdown that lives inside a [SettingsFieldBlock]. */
data class SettingsSelectSpec(
    val selectedLabel: String,
    val options: List<Pair<String, String>>,
    val enabled: Boolean,
)

/**
 * Lets a [SettingsDropdown] hand its value to the surrounding [SettingsFieldBlock].
 * [spec] uses structural equality, so re-registering an unchanged value does not
 * trigger another recomposition.
 */
@Stable
internal class SettingsInlineSelectHost {
    var spec by mutableStateOf<SettingsSelectSpec?>(null)
    var onSelected: (String) -> Unit = {}
}

internal val LocalSettingsInlineSelectHost = compositionLocalOf<SettingsInlineSelectHost?> { null }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsSelectSheet(
    title: String,
    spec: SettingsSelectSpec,
    onSelected: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(
                start = SoundnavSpacing.Lg,
                end = SoundnavSpacing.Lg,
                bottom = SoundnavSpacing.Sm,
            ),
        )
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = SoundnavSpacing.Lg),
        ) {
            items(spec.options) { (value, label) ->
                val selected = label == spec.selectedLabel
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = SettingsRowMinHeight)
                        .clickable { onSelected(value) }
                        .padding(horizontal = SoundnavSpacing.Md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = selected,
                        onClick = { onSelected(value) },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
                    Spacer(modifier = Modifier.size(SoundnavSpacing.Sm))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

package se.soundnav.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import se.soundnav.app.data.local.FilterPillStyle
import se.soundnav.app.data.local.PillFillStyle
import se.soundnav.app.data.local.PillShapeStyle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import se.soundnav.app.R
import se.soundnav.app.ui.theme.LocalSoundnavColors
import se.soundnav.app.ui.theme.OnSoundnavPurple
import se.soundnav.app.ui.theme.SoundnavPurple
import se.soundnav.app.ui.theme.SoundnavPurpleLight
import se.soundnav.app.ui.theme.SoundnavRadii

private val FilterPillSoftShape = RoundedCornerShape(SoundnavRadii.Sm)
private val FilterPillRoundShape = RoundedCornerShape(percent = 50)
private val FilterPillMinHeight = 32.dp
private val FilterPillHorizontalPadding = 10.dp

/** User-chosen pill look (Settings → Layout & navigation → Filter buttons). */
val LocalFilterPillStyle = staticCompositionLocalOf { FilterPillStyle() }

@Composable
@ReadOnlyComposable
private fun filterPillShape(): Shape = when (LocalFilterPillStyle.current.shape) {
    PillShapeStyle.SOFT -> FilterPillSoftShape
    PillShapeStyle.ROUND -> FilterPillRoundShape
}

@Immutable
private data class FilterPillColors(
    val background: Color,
    val content: Color,
    val border: Color,
)

@Composable
@ReadOnlyComposable
private fun filterPillColors(selected: Boolean): FilterPillColors {
    val isDark = LocalSoundnavColors.current.isDark
    if (LocalFilterPillStyle.current.fill == PillFillStyle.FILLED) {
        return if (selected) {
            FilterPillColors(
                background = SoundnavPurple,
                content = OnSoundnavPurple,
                border = Color.Transparent,
            )
        } else {
            FilterPillColors(
                background = LocalSoundnavColors.current.controlContainer,
                content = MaterialTheme.colorScheme.onSurface,
                border = Color.Transparent,
            )
        }
    }
    return if (selected) {
        FilterPillColors(
            background = if (isDark) {
                SoundnavPurple.copy(alpha = 0.28f)
            } else {
                SoundnavPurple.copy(alpha = 0.20f)
            },
            content = if (isDark) SoundnavPurpleLight else OnSoundnavPurple,
            border = Color.Transparent,
        )
    } else {
        FilterPillColors(
            background = Color.Transparent,
            content = MaterialTheme.colorScheme.onSurface,
            border = MaterialTheme.colorScheme.onSurface.copy(
                alpha = if (isDark) 0.35f else 0.28f,
            ),
        )
    }
}

/**
 * Accent-tinted filter chip: filled wash + check when [selected], outline only when not.
 */
@Composable
fun FilterSelectionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDropdownIndicator: Boolean = false,
) {
    val colors = filterPillColors(selected)
    val shape = filterPillShape()
    val roundPadding = if (LocalFilterPillStyle.current.shape == PillShapeStyle.ROUND) 4.dp else 0.dp
    Box(
        modifier = modifier
            .heightIn(min = FilterPillMinHeight)
            .clip(shape)
            .background(colors.background)
            .border(width = 1.dp, color = colors.border, shape = shape)
            .clickable(onClick = onClick)
            .padding(horizontal = roundPadding)
            .semantics {
                role = Role.RadioButton
                this.selected = selected
                contentDescription = label
            }
            .padding(horizontal = FilterPillHorizontalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = colors.content,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = colors.content,
            )
            if (showDropdownIndicator) {
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = colors.content,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/** Clears the active library filter (border-only chip with close icon). */
@Composable
fun FilterClearPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = filterPillColors(selected = false)
    val shape = filterPillShape()
    val clearFilterLabel = stringResource(R.string.library_clear_filter)
    Box(
        modifier = modifier
            .heightIn(min = FilterPillMinHeight)
            .clip(shape)
            .background(colors.background)
            .border(width = 1.dp, color = colors.border, shape = shape)
            .clickable(onClick = onClick)
            .semantics {
                role = Role.Button
                contentDescription = clearFilterLabel
            }
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = null,
            tint = colors.content,
            modifier = Modifier.size(16.dp),
        )
    }
}

/** Selected pill styling for compound labels (e.g. Books + Not completed). */
@Composable
fun FilterSelectionPillSurface(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = filterPillColors(selected = true)
    Box(
        modifier = modifier
            .heightIn(min = FilterPillMinHeight)
            .clip(filterPillShape())
            .background(colors.background)
            .padding(horizontal = FilterPillHorizontalPadding),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
@ReadOnlyComposable
fun filterPillSelectedContentColor(): Color = filterPillColors(selected = true).content

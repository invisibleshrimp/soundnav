package se.soundnav.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import se.soundnav.app.R
import se.soundnav.app.data.local.SoundnavAccentColor
import se.soundnav.app.data.local.SoundnavOnAccentColor
import se.soundnav.app.ui.theme.LocalSoundnavColors
import se.soundnav.app.ui.theme.palette
import se.soundnav.app.ui.theme.swatchColor

@Composable
fun AccentColorPicker(
    selectedAccent: SoundnavAccentColor,
    onSelected: (SoundnavAccentColor) -> Unit,
    modifier: Modifier = Modifier,
    onAccentOverride: SoundnavOnAccentColor = SoundnavOnAccentColor.AUTO,
) {
    val rows = SoundnavAccentColor.entries.chunked(4)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        rows.forEach { rowColors ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                rowColors.forEach { color ->
                    AccentColorSwatch(
                        color = color,
                        onAccentOverride = onAccentOverride,
                        selected = color == selectedAccent,
                        onClick = { onSelected(color) },
                    )
                }
            }
        }
    }
}

/**
 * Swatch grid for the bottom navigation colour. `null` means "follow the theme",
 * shown as a separate row above the accent swatches.
 */
@Composable
fun BottomNavColorPicker(
    selectedColor: SoundnavAccentColor?,
    onSelected: (SoundnavAccentColor?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val themeLabel = stringResource(R.string.settings_library_density_default)
    val themeSelected = selectedColor == null
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { onSelected(null) }
                .semantics {
                    role = Role.RadioButton
                    selected = themeSelected
                    contentDescription = themeLabel
                }
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(LocalSoundnavColors.current.bottomBar)
                    .border(
                        width = if (themeSelected) 2.dp else 1.dp,
                        color = if (themeSelected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        shape = CircleShape,
                    ),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = themeLabel,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (themeSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        SoundnavAccentColor.entries.chunked(4).forEach { rowColors ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                rowColors.forEach { color ->
                    AccentColorSwatch(
                        color = color,
                        onAccentOverride = SoundnavOnAccentColor.AUTO,
                        selected = color == selectedColor,
                        onClick = { onSelected(color) },
                    )
                }
            }
        }
    }
}

@Composable
fun OnAccentColorPicker(
    selectedAccent: SoundnavAccentColor,
    selectedOnAccent: SoundnavOnAccentColor,
    onSelected: (SoundnavOnAccentColor) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SoundnavOnAccentColor.entries.forEach { option ->
            OnAccentColorSwatch(
                accent = selectedAccent,
                option = option,
                selected = option == selectedOnAccent,
                onClick = { onSelected(option) },
            )
        }
    }
}

@Composable
private fun AccentColorSwatch(
    color: SoundnavAccentColor,
    onAccentOverride: SoundnavOnAccentColor,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = color.palette(onAccentOverride)
    val label = accentColorLabel(color)
    val isLightAccent = color == SoundnavAccentColor.WHITE || color == SoundnavAccentColor.GREY
    val isDarkAccent = color == SoundnavAccentColor.BLACK
    val borderColor = when {
        selected && isLightAccent -> Color.Black.copy(alpha = 0.55f)
        selected -> Color.White
        isLightAccent -> Color.Black.copy(alpha = 0.22f)
        isDarkAccent -> Color.White.copy(alpha = 0.35f)
        else -> Color.White.copy(alpha = 0.25f)
    }
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(palette.accent)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = borderColor,
                shape = CircleShape,
            )
            .clickable(onClick = onClick)
            .semantics {
                role = Role.RadioButton
                this.selected = selected
                contentDescription = label
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(palette.onAccent),
        )
    }
}

@Composable
private fun OnAccentColorSwatch(
    accent: SoundnavAccentColor,
    option: SoundnavOnAccentColor,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val accentPalette = accent.palette(option)
    val label = onAccentColorLabel(option)
    val swatch = option.swatchColor(accent)
    val isLightSwatch = swatch.luminance() > 0.6f
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(accentPalette.accent)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    },
                    shape = CircleShape,
                )
                .clickable(onClick = onClick)
                .semantics {
                    role = Role.RadioButton
                    this.selected = selected
                    contentDescription = label
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(swatch)
                    .border(
                        width = 1.dp,
                        color = if (isLightSwatch) {
                            Color.Black.copy(alpha = 0.2f)
                        } else {
                            Color.White.copy(alpha = 0.2f)
                        },
                        shape = CircleShape,
                    ),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun accentColorLabel(color: SoundnavAccentColor): String {
    return when (color) {
        SoundnavAccentColor.PINK -> stringResource(R.string.settings_accent_pink)
        SoundnavAccentColor.BLUE -> stringResource(R.string.settings_accent_blue)
        SoundnavAccentColor.MINT -> stringResource(R.string.settings_accent_mint)
        SoundnavAccentColor.ORANGE -> stringResource(R.string.settings_accent_orange)
        SoundnavAccentColor.LAVENDER -> stringResource(R.string.settings_accent_lavender)
        SoundnavAccentColor.GREEN -> stringResource(R.string.settings_accent_green)
        SoundnavAccentColor.RED -> stringResource(R.string.settings_accent_red)
        SoundnavAccentColor.YELLOW -> stringResource(R.string.settings_accent_yellow)
        SoundnavAccentColor.TEAL -> stringResource(R.string.settings_accent_teal)
        SoundnavAccentColor.CORAL -> stringResource(R.string.settings_accent_coral)
        SoundnavAccentColor.INDIGO -> stringResource(R.string.settings_accent_indigo)
        SoundnavAccentColor.CYAN -> stringResource(R.string.settings_accent_cyan)
        SoundnavAccentColor.LIME -> stringResource(R.string.settings_accent_lime)
        SoundnavAccentColor.WHITE -> stringResource(R.string.settings_accent_white)
        SoundnavAccentColor.GREY -> stringResource(R.string.settings_accent_grey)
        SoundnavAccentColor.BLACK -> stringResource(R.string.settings_accent_black)
    }
}

@Composable
private fun onAccentColorLabel(color: SoundnavOnAccentColor): String {
    return when (color) {
        SoundnavOnAccentColor.AUTO -> stringResource(R.string.settings_on_accent_auto)
        SoundnavOnAccentColor.BLACK -> stringResource(R.string.settings_on_accent_black)
        SoundnavOnAccentColor.WHITE -> stringResource(R.string.settings_on_accent_white)
        SoundnavOnAccentColor.GREY -> stringResource(R.string.settings_on_accent_grey)
    }
}

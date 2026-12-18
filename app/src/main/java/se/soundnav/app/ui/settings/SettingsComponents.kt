package se.soundnav.app.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import se.soundnav.app.ui.common.LocalSoundnavHaptics
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import se.soundnav.app.ui.theme.DarkGray
import se.soundnav.app.ui.theme.LocalSoundnavColors
import se.soundnav.app.ui.theme.SoundnavRadii
import se.soundnav.app.ui.theme.SoundnavSpacing
import se.soundnav.app.ui.theme.SoundnavIconSize
import se.soundnav.app.ui.theme.SoundnavPurple
import se.soundnav.app.ui.theme.SoundnavPurpleLight

private val SettingsCardShape = RoundedCornerShape(SoundnavRadii.Lg)
private val SettingsHubGroupShape = RoundedCornerShape(24.dp)

/** Subtle divider colour: rows are mostly separated by whitespace. */
private val SettingsDividerAlpha = 0.18f
private val SettingsHubRowShape = RoundedCornerShape(SoundnavRadii.Md)
private val SettingsInsetShape = RoundedCornerShape(SoundnavRadii.Md)
private val SettingsDropdownShape = RoundedCornerShape(14.dp)
private val SettingsDropdownMenuGap = 6.dp

@Composable
fun SettingsHubSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(
                start = SoundnavSpacing.Md,
                end = SoundnavSpacing.Md,
                bottom = SoundnavSpacing.Sm,
            ),
        )
        SettingsHubGroup(content = content)
    }
}

@Composable
fun SettingsHubGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    // No border: cards are separated by surface tone and spacing only.
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = SettingsHubGroupShape,
        color = DarkGray,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(content = content)
    }
}

/**
 * Navigation row for the settings hub. Prefer placing these inside [SettingsHubGroup]
 * so items share one card with dividers.
 */
@Composable
fun SettingsHubRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDivider: Boolean = false,
    standalone: Boolean = false,
    tileColor: Color? = null,
    badge: String? = null,
) {
    val rowContent: @Composable () -> Unit = {
        Column(modifier = modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    // Intrinsic height lets the colour strip fill the whole row.
                    .height(IntrinsicSize.Min)
                    .heightIn(min = SettingsRowMinHeight)
                    .clickable(onClick = onClick),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (tileColor != null) {
                    // Coloured strip flush with the card's left edge; the card's clip
                    // rounds it on the first and last rows.
                    SettingsColorStrip(icon = icon, color = tileColor)
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = SoundnavSpacing.Md, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                if (tileColor == null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(SoundnavIconSize.Md),
                    )
                    Spacer(modifier = Modifier.size(SoundnavSpacing.Md))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (subtitle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(SoundnavSpacing.Xs))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            // Two lines rather than an ellipsis: clipped text looks unfinished.
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (badge != null) {
                    SettingsBadge(text = badge)
                    Spacer(modifier = Modifier.size(SoundnavSpacing.Sm))
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(SoundnavIconSize.Md),
                )
                }
            }
            if (showDivider) {
                HorizontalDivider(
                    modifier = Modifier
                        .fillMaxWidth()
                        // Start after the strip so the colour column stays unbroken.
                        .padding(start = if (tileColor != null) SettingsColorStripWidth else 0.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = SettingsDividerAlpha),
                )
            }
        }
    }
    if (standalone) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = SettingsHubRowShape,
            color = DarkGray,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            rowContent()
        }
    } else {
        rowContent()
    }
}

@Composable
fun SettingsHubFooterRow(
    title: String,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    showDivider: Boolean = false,
    trailingText: String? = null,
    trailingIcon: ImageVector? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (onClick != null) {
                        Modifier.clickable(onClick = onClick)
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = SoundnavSpacing.Md, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(SoundnavIconSize.Md),
                )
                Spacer(modifier = Modifier.size(SoundnavSpacing.Md))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            when {
                trailingText != null -> {
                    Text(
                        text = trailingText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.Monospace,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                trailingIcon != null -> {
                    Icon(
                        imageVector = trailingIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(SoundnavIconSize.Sm),
                    )
                }
                onClick != null -> {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(SoundnavIconSize.Md),
                    )
                }
            }
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (icon != null) {
                            SoundnavSpacing.Md + SoundnavIconSize.Md + SoundnavSpacing.Md
                        } else {
                            SoundnavSpacing.Md
                        },
                    ),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = SettingsDividerAlpha),
            )
        }
    }
}

@Composable
fun SettingsItemDivider(
    modifier: Modifier = Modifier,
) {
    // Inset on both sides so dividers read as gentle separators, not table lines.
    HorizontalDivider(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SoundnavSpacing.Md),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = SettingsDividerAlpha),
    )
}

@Composable
fun SettingsToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    showDivider: Boolean = false,
) {
    // [icon] is accepted for source compatibility but not drawn: icons are reserved
    // for the settings hub so sub-pages read as clean, aligned text rows.
    val haptics = LocalSoundnavHaptics.current
    val toggle: (Boolean) -> Unit = { value ->
        haptics.perform(HapticFeedbackType.LongPress)
        onCheckedChange(value)
    }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = SettingsRowMinHeight)
                .clickable(enabled = enabled) { toggle(!checked) }
                .padding(horizontal = SoundnavSpacing.Md, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsRowText(
                title = title,
                subtitle = subtitle,
                enabled = enabled,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.size(SoundnavSpacing.Sm))
            Switch(
                checked = checked,
                onCheckedChange = toggle,
                enabled = enabled,
            )
        }
        if (showDivider) {
            SettingsItemDivider()
        }
    }
}

@Composable
fun SettingsClickRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    trailingText: String? = null,
    enabled: Boolean = true,
    showChevron: Boolean = true,
    showDivider: Boolean = false,
    destructive: Boolean = false,
) {
    val accentColor = if (destructive) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = SettingsRowMinHeight)
                .clickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = SoundnavSpacing.Md, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) accentColor else accentColor.copy(alpha = 0.45f),
                    modifier = Modifier.size(SoundnavIconSize.Md),
                )
                Spacer(modifier = Modifier.size(SoundnavSpacing.Md))
            }
            SettingsRowText(
                title = title,
                subtitle = subtitle,
                enabled = enabled,
                titleColor = if (destructive) MaterialTheme.colorScheme.error else null,
                modifier = Modifier.weight(1f),
            )
            if (trailingText != null) {
                Text(
                    text = trailingText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = SoundnavSpacing.Sm),
                )
            }
            if (showChevron) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(SoundnavIconSize.Md),
                )
            }
        }
        if (showDivider) {
            SettingsItemDivider()
        }
    }
}

@Composable
fun SettingsRadioRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    showDivider: Boolean = false,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = SoundnavSpacing.Md, vertical = 12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(selectedColor = SoundnavPurpleLight),
            )
            Spacer(modifier = Modifier.size(SoundnavSpacing.Sm))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(SoundnavSpacing.Xs))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (showDivider) {
            SettingsItemDivider()
        }
    }
}

/**
 * Title + optional subtitle with custom content below (pickers, previews).
 *
 * When the content is a single [SettingsDropdown], the block turns into a compact
 * row that shows the selected value on the right and opens a bottom sheet with the
 * options. Other content keeps rendering below the title.
 */
@Composable
fun SettingsFieldBlock(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    showDivider: Boolean = false,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    // [icon] is accepted for source compatibility but not drawn on sub-pages.
    val host = remember { SettingsInlineSelectHost() }
    val spec = host.spec
    var showSheet by remember { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (spec != null) {
                        Modifier.clickable(enabled = spec.enabled) { showSheet = true }
                    } else {
                        Modifier
                    },
                )
                .heightIn(min = SettingsRowMinHeight)
                .padding(horizontal = SoundnavSpacing.Md, vertical = 12.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SettingsRowText(
                    title = title,
                    subtitle = subtitle,
                    enabled = spec?.enabled ?: true,
                    modifier = Modifier.weight(1f),
                )
                if (spec != null) {
                    Spacer(modifier = Modifier.size(SoundnavSpacing.Sm))
                    Text(
                        text = spec.selectedLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (spec.enabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        modifier = Modifier.widthIn(max = 150.dp),
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(SoundnavIconSize.Md),
                    )
                }
            }
            if (content != null) {
                CompositionLocalProvider(LocalSettingsInlineSelectHost provides host) {
                    if (spec == null) {
                        Spacer(modifier = Modifier.height(SoundnavSpacing.Md))
                    }
                    content()
                }
            }
        }
        if (showDivider) {
            SettingsItemDivider()
        }
    }
    if (showSheet && spec != null) {
        SettingsSelectSheet(
            title = title,
            spec = spec,
            onSelected = { value ->
                showSheet = false
                host.onSelected(value)
            },
            onDismiss = { showSheet = false },
        )
    }
}

/** Shared title/subtitle column used by every settings row. */
@Composable
internal fun SettingsRowText(
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    titleColor: Color? = null,
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = titleColor ?: if (enabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun SettingsGroupContent(
    modifier: Modifier = Modifier,
    showDivider: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(SoundnavSpacing.Md),
            content = content,
        )
        if (showDivider) {
            SettingsItemDivider()
        }
    }
}

@Composable
fun SettingsCard(
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = SettingsCardShape,
        color = DarkGray,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(SoundnavSpacing.Md)) {
            if (icon != null && title != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = SoundnavPurpleLight,
                        modifier = Modifier.size(SoundnavIconSize.Md),
                    )
                    Spacer(modifier = Modifier.size(SoundnavSpacing.Sm))
                    Text(text = title, style = MaterialTheme.typography.titleLarge)
                }
                Spacer(modifier = Modifier.height(SoundnavSpacing.Md))
            } else if (title != null) {
                Text(text = title, style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(SoundnavSpacing.Sm))
            }
            content()
        }
    }
}

@Composable
fun SettingsConnectionInfo(
    serverUrl: String,
    signedInAs: String,
    linkIcon: ImageVector,
    personIcon: ImageVector,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                SettingsInsetShape,
            )
            .padding(SoundnavSpacing.Md),
    ) {
        SettingsInfoRow(icon = linkIcon, text = serverUrl)
        Spacer(modifier = Modifier.height(SoundnavSpacing.Sm))
        SettingsInfoRow(icon = personIcon, text = signedInAs)
    }
}

@Composable
private fun SettingsInfoRow(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = SoundnavPurpleLight,
            modifier = Modifier.size(SoundnavIconSize.Sm),
        )
        Spacer(modifier = Modifier.size(SoundnavSpacing.Sm))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = SoundnavPurpleLight,
        )
    }
}

@Composable
fun SettingsPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    text: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
        enabled = enabled,
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = SoundnavPurple,
        ),
    ) {
        text()
    }
}

@Composable
fun SettingsOutlineButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    text: @Composable RowScope.() -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        enabled = enabled,
        shape = RoundedCornerShape(SoundnavRadii.Pill),
        border = BorderStroke(1.dp, SoundnavPurpleLight.copy(alpha = 0.65f)),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = SoundnavPurpleLight,
        ),
    ) {
        text()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsDropdown(
    selectedLabel: String,
    options: List<Pair<String, String>>,
    onOptionSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val inlineHost = LocalSettingsInlineSelectHost.current
    if (inlineHost != null) {
        // Inside a SettingsFieldBlock: the block shows the value and the bottom sheet.
        val spec = SettingsSelectSpec(selectedLabel, options, enabled)
        SideEffect {
            inlineHost.spec = spec
            inlineHost.onSelected = onOptionSelected
        }
        DisposableEffect(inlineHost) {
            onDispose { inlineHost.spec = null }
        }
    } else {
        SettingsDropdownField(selectedLabel, options, onOptionSelected, modifier, enabled)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsDropdownField(
    selectedLabel: String,
    options: List<Pair<String, String>>,
    onOptionSelected: (String) -> Unit,
    modifier: Modifier,
    enabled: Boolean,
) {
    var expanded by remember { mutableStateOf(false) }
    var menuWidth by remember { mutableStateOf(0.dp) }
    val density = LocalDensity.current
    val colors = LocalSoundnavColors.current
    val fieldColors = TextFieldDefaults.colors(
        focusedContainerColor = colors.controlContainer,
        unfocusedContainerColor = colors.controlContainer,
        disabledContainerColor = colors.controlContainer.copy(alpha = 0.55f),
        errorContainerColor = colors.controlContainer,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent,
        errorIndicatorColor = Color.Transparent,
        focusedTextColor = colors.onSurface,
        unfocusedTextColor = colors.onSurface,
        disabledTextColor = colors.onSurface.copy(alpha = 0.5f),
        focusedTrailingIconColor = colors.onSurfaceVariant,
        unfocusedTrailingIconColor = colors.onSurfaceVariant,
        disabledTrailingIconColor = colors.onSurfaceVariant.copy(alpha = 0.45f),
        cursorColor = Color.Transparent,
    )

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (enabled) expanded = it },
        modifier = modifier.fillMaxWidth(),
    ) {
        TextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            singleLine = true,
            shape = SettingsDropdownShape,
            textStyle = MaterialTheme.typography.bodyLarge,
            trailingIcon = {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = if (enabled) colors.onSurfaceVariant else colors.onSurfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer { rotationZ = if (expanded) 180f else 0f },
                )
            },
            colors = fieldColors,
            modifier = Modifier
                .menuAnchor(type = MenuAnchorType.PrimaryNotEditable, enabled = enabled)
                .fillMaxWidth()
                .onSizeChanged { size ->
                    menuWidth = with(density) { size.width.toDp() }
                },
        )
        // DropdownMenu (not ExposedDropdownMenu) so we can offset it away from the field.
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            offset = DpOffset(x = 0.dp, y = SettingsDropdownMenuGap),
            modifier = Modifier.width(menuWidth),
            shape = SettingsDropdownShape,
            containerColor = colors.controlContainer,
        ) {
            options.forEach { (value, label) ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = label,
                            color = colors.onSurface,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    onClick = {
                        expanded = false
                        onOptionSelected(value)
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

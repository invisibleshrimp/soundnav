package se.soundnav.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.fillMaxHeight
import se.soundnav.app.R
import se.soundnav.app.data.local.MiniPlayerPlayButtonStyle
import se.soundnav.app.data.local.MiniPlayerStyle
import se.soundnav.app.data.local.PlayerColorMode
import se.soundnav.app.data.local.SoundnavAccentColor
import se.soundnav.app.data.local.StatsChartTheme
import se.soundnav.app.ui.common.genreGradient
import se.soundnav.app.ui.common.genreIcon
import se.soundnav.app.ui.navigation.SoundnavDestination
import se.soundnav.app.ui.player.MiniPlayerDockedFabSize
import se.soundnav.app.ui.theme.bottomNavColors
import se.soundnav.app.ui.player.MiniPlayerHeight
import se.soundnav.app.ui.theme.DarkGray
import se.soundnav.app.ui.theme.DarkSoundnavColors
import se.soundnav.app.ui.theme.LightSoundnavColors
import se.soundnav.app.ui.theme.LocalMiniPlayerColorMode
import se.soundnav.app.ui.theme.LocalMiniPlayerPlayButtonStyle
import se.soundnav.app.ui.theme.LocalMiniPlayerSolidColor
import se.soundnav.app.ui.theme.LocalSoundnavColors
import se.soundnav.app.ui.theme.palette
import se.soundnav.app.ui.theme.OnSoundnavPurple
import se.soundnav.app.ui.theme.SoundnavColors
import se.soundnav.app.ui.theme.SoundnavPurple
import se.soundnav.app.ui.theme.SoundnavPurpleLight
import se.soundnav.app.ui.theme.SoundnavRadii
import se.soundnav.app.ui.theme.SoundnavSpacing
import se.soundnav.app.ui.theme.toPalette

private val PreviewGenreNames = listOf("Rock", "Jazz", "Electronic", "Podcast")
private val CompactGenreCellHeight = 56.dp
private val CompactGenreDividerThickness = 2.dp
private val GenreCardPreviewHeight = 72.dp
/** Stand-in for a colour sampled from cover art in the mini player preview. */
private val PreviewCoverAccent = Color(0xFFD9774B)

@Composable
fun MiniPlayerStylePicker(
    selected: MiniPlayerStyle,
    onSelected: (MiniPlayerStyle) -> Unit,
    modifier: Modifier = Modifier,
    bottomNavColor: SoundnavAccentColor? = null,
    bottomNavOpacity: Float = 1f,
) {
    // One live preview of the chosen style plus a menu, instead of a preview per option.
    val options = MiniPlayerStyle.entries.map { style ->
        style to when (style) {
            MiniPlayerStyle.FLOATING -> stringResource(R.string.settings_mini_player_floating)
            MiniPlayerStyle.ATTACHED -> stringResource(R.string.settings_mini_player_attached)
            MiniPlayerStyle.JOINED -> stringResource(R.string.settings_mini_player_joined)
            MiniPlayerStyle.PILL -> stringResource(R.string.settings_mini_player_pill)
        }
    }
    val hint = when (selected) {
        MiniPlayerStyle.FLOATING -> stringResource(R.string.settings_mini_player_floating_hint)
        MiniPlayerStyle.ATTACHED -> stringResource(R.string.settings_mini_player_attached_hint)
        MiniPlayerStyle.JOINED -> stringResource(R.string.settings_mini_player_joined_hint)
        MiniPlayerStyle.PILL -> stringResource(R.string.settings_mini_player_pill_hint)
    }
    Column(
        modifier = modifier.fillMaxWidth().padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ThemePreviewFrame(colors = currentThemePreviewColors()) {
            if (selected == MiniPlayerStyle.JOINED) {
                val palette = bottomNavColors(LocalSoundnavColors.current, bottomNavColor, bottomNavOpacity, SoundnavPurple)
                Column(modifier = Modifier.fillMaxWidth().background(palette.container)) {
                    JoinedMiniPlayerPreview(palette.content)
                    val destinations = listOf(
                        SoundnavDestination.Home, SoundnavDestination.Search,
                        SoundnavDestination.Music, SoundnavDestination.Audiobooks,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        destinations.forEachIndexed { index, destination ->
                            val tint = if (index == 0) palette.selected else palette.unselected
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = if (index == 0) destination.filledIcon else destination.outlinedIcon,
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(22.dp),
                                )
                                Text(
                                    text = stringResource(destination.labelRes),
                                    color = tint,
                                    style = MaterialTheme.typography.labelSmall,
                                    overflow = TextOverflow.Ellipsis,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            } else {
                MiniPlayerPreviewBar(style = selected)
            }
        }
        Text(
            text = hint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SettingsDropdown(
            selectedLabel = options.first { it.first == selected }.second,
            options = options.map { (style, label) -> style.name to label },
            onOptionSelected = { value -> onSelected(MiniPlayerStyle.valueOf(value)) },
        )
    }
}

@Composable
fun GenreLayoutPicker(
    compactGridEnabled: Boolean,
    onSelected: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    showCovers: Boolean = false,
) {
    val cardsLabel = stringResource(R.string.settings_genre_layout_cards)
    val gridLabel = stringResource(R.string.settings_compact_genre_grid)
    Column(
        modifier = modifier.fillMaxWidth().padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ThemePreviewFrame(colors = currentThemePreviewColors()) {
            GenreLayoutPreviewContent(compactGridEnabled = compactGridEnabled, showCovers = showCovers)
        }
        Text(
            text = stringResource(
                if (compactGridEnabled) {
                    R.string.settings_compact_genre_grid_hint
                } else {
                    R.string.settings_genre_layout_cards_hint
                },
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SettingsDropdown(
            selectedLabel = if (compactGridEnabled) gridLabel else cardsLabel,
            options = listOf("cards" to cardsLabel, "grid" to gridLabel),
            onOptionSelected = { value -> onSelected(value == "grid") },
        )
    }
}

@Composable
fun StatsChartThemePicker(
    selected: StatsChartTheme,
    onSelected: (StatsChartTheme) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = StatsChartTheme.entries.map { theme ->
        theme to when (theme) {
            StatsChartTheme.ACCENT -> stringResource(R.string.settings_stats_chart_theme_accent)
            StatsChartTheme.MONO -> stringResource(R.string.settings_stats_chart_theme_mono)
            StatsChartTheme.SUNSET -> stringResource(R.string.settings_stats_chart_theme_sunset)
            StatsChartTheme.OCEAN -> stringResource(R.string.settings_stats_chart_theme_ocean)
        }
    }
    val hint = when (selected) {
        StatsChartTheme.ACCENT -> stringResource(R.string.settings_stats_chart_theme_accent_hint)
        StatsChartTheme.MONO -> stringResource(R.string.settings_stats_chart_theme_mono_hint)
        StatsChartTheme.SUNSET -> stringResource(R.string.settings_stats_chart_theme_sunset_hint)
        StatsChartTheme.OCEAN -> stringResource(R.string.settings_stats_chart_theme_ocean_hint)
    }
    Column(
        modifier = modifier.fillMaxWidth().padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ThemePreviewFrame(colors = currentThemePreviewColors()) {
            StatsChartThemePreviewContent(theme = selected)
        }
        Text(
            text = hint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SettingsDropdown(
            selectedLabel = options.first { it.first == selected }.second,
            options = options.map { (theme, label) -> theme.name to label },
            onOptionSelected = { value -> onSelected(StatsChartTheme.valueOf(value)) },
        )
    }
}

/** Kept for any callers that still want a non-interactive dual-theme preview. */
@Composable
fun MiniPlayerStylePreview(
    style: MiniPlayerStyle,
    modifier: Modifier = Modifier,
) {
    ThemePreviewFrame(
        colors = currentThemePreviewColors(),
        modifier = modifier,
    ) {
        MiniPlayerPreviewBar(style = style)
    }
}

/** Kept for any callers that still want a non-interactive dual-theme preview. */
@Composable
fun GenreLayoutPreview(
    compactGridEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    ThemePreviewFrame(
        colors = currentThemePreviewColors(),
        modifier = modifier,
    ) {
        GenreLayoutPreviewContent(compactGridEnabled = compactGridEnabled)
    }
}

@Composable
private fun currentThemePreviewColors(): SoundnavColors {
    return if (LocalSoundnavColors.current.isDark) {
        DarkSoundnavColors
    } else {
        LightSoundnavColors
    }
}

@Composable
private fun SelectableAppearanceOption(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    preview: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(SoundnavRadii.Md)
    val borderColor = when {
        selected -> SoundnavPurpleLight
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(width = if (selected) 2.dp else 1.dp, color = borderColor, shape = shape)
            .clickable(onClick = onClick)
            .semantics {
                role = Role.RadioButton
                this.selected = selected
                contentDescription = title
            }
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        preview()
    }
}

@Composable
private fun ThemePreviewFrame(
    colors: SoundnavColors,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalSoundnavColors provides colors) {
        val shape = RoundedCornerShape(12.dp)
        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(shape)
                .border(width = 1.dp, color = colors.sheetBorder, shape = shape)
                .background(colors.background)
                .padding(10.dp),
        ) {
            content()
        }
    }
}

@Composable
internal fun JoinedMiniPlayerPreview(contentColor: Color) {
    MiniPlayerPreviewBar(style = MiniPlayerStyle.JOINED, joinedContentColor = contentColor)
    Box(
        modifier = Modifier.fillMaxWidth().height(2.dp).background(contentColor.copy(alpha = 0.26f)),
    ) {
        Box(modifier = Modifier.fillMaxWidth(0.32f).fillMaxHeight().background(contentColor))
    }
}

@Composable
private fun MiniPlayerPreviewBar(
    style: MiniPlayerStyle,
    joinedContentColor: Color? = null,
) {
    val isFloating = style == MiniPlayerStyle.FLOATING
    val isPill = style == MiniPlayerStyle.PILL
    val isDark = LocalSoundnavColors.current.isDark
    // Mirror the real mini player's colour mode and play button style so the preview follows
    // every mini player setting, not only the shell style.
    val colorMode = LocalMiniPlayerColorMode.current
    val solidPalette = LocalMiniPlayerSolidColor.current.palette()
    val tintColor = when (colorMode) {
        PlayerColorMode.FROM_COVER -> PreviewCoverAccent
        PlayerColorMode.ACCENT -> SoundnavPurple
        PlayerColorMode.SOLID -> solidPalette.accent
    }
    val tintOnColor = when (colorMode) {
        PlayerColorMode.FROM_COVER -> Color.White
        PlayerColorMode.ACCENT -> OnSoundnavPurple
        PlayerColorMode.SOLID -> solidPalette.onAccent
    }
    val tinted = joinedContentColor != null || isPill || colorMode == PlayerColorMode.SOLID
    val contentTint = joinedContentColor ?: tintOnColor
    val shellBackground = when {
        joinedContentColor != null -> Color.Transparent
        tinted -> tintColor
        isDark -> Color(0xFF19171B)
        else -> Color(0xFFF7F5F9)
    }
    val shellBorder = when {
        tinted -> contentTint.copy(alpha = 0.22f)
        isDark -> Color.White.copy(alpha = if (isFloating) 0.18f else 0.12f)
        else -> Color.Black.copy(alpha = if (isFloating) 0.1f else 0.08f)
    }
    val shape = when {
        isPill -> RoundedCornerShape(SoundnavRadii.Pill)
        isFloating -> RoundedCornerShape(SoundnavRadii.Md)
        else -> RoundedCornerShape(0.dp)
    }
    val primaryContent = if (tinted) {
        contentTint
    } else if (isDark) {
        Color.White
    } else {
        Color(0xFF171419)
    }
    val secondaryContent = primaryContent.copy(alpha = if (tinted) 0.84f else 0.72f)
    val playButtonStyle = LocalMiniPlayerPlayButtonStyle.current
    val playBackground = when {
        playButtonStyle == MiniPlayerPlayButtonStyle.TRANSPARENT -> Color.Transparent
        tinted -> contentTint.copy(alpha = 0.2f)
        isDark -> Color.White
        else -> Color(0xFF171419)
    }
    val playContent = when {
        playButtonStyle == MiniPlayerPlayButtonStyle.TRANSPARENT -> primaryContent
        tinted -> contentTint
        isDark -> Color(0xFF171419)
        else -> Color.White
    }
    val playShape = if (playButtonStyle == MiniPlayerPlayButtonStyle.SQUARE) {
        RoundedCornerShape(SoundnavRadii.Sm)
    } else {
        CircleShape
    }
    val height = if (isPill) MiniPlayerDockedFabSize else se.soundnav.app.ui.player.LocalMiniPlayerHeight.current
    val elevation = when {
        joinedContentColor != null -> 0.dp
        isPill -> 4.dp
        isFloating -> 8.dp
        else -> 2.dp
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isFloating) Modifier.padding(horizontal = 4.dp) else Modifier)
            .shadow(elevation = elevation, shape = shape, clip = false)
            .clip(shape)
            .background(shellBackground)
            .then(if (joinedContentColor == null) Modifier.border(1.dp, shellBorder, shape) else Modifier)
            .height(height)
            .padding(horizontal = SoundnavSpacing.Sm),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(if (isPill) 40.dp else 44.dp)
                    .clip(if (isPill) CircleShape else RoundedCornerShape(SoundnavRadii.Sm))
                    .background(
                        if (tinted) {
                            contentTint.copy(alpha = 0.18f)
                        } else {
                            tintColor.copy(alpha = 0.35f)
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = primaryContent.copy(alpha = 0.9f),
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_mini_player_preview_title),
                    style = MaterialTheme.typography.bodyMedium,
                    color = primaryContent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.settings_mini_player_preview_artist),
                    style = MaterialTheme.typography.labelMedium,
                    color = secondaryContent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Default.SkipPrevious,
                contentDescription = null,
                tint = primaryContent.copy(alpha = 0.85f),
                modifier = Modifier.size(20.dp),
            )
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(playShape)
                    .background(playBackground),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Pause,
                    contentDescription = null,
                    tint = playContent,
                    modifier = Modifier.size(18.dp),
                )
            }
            Icon(
                imageVector = Icons.Default.SkipNext,
                contentDescription = null,
                tint = primaryContent.copy(alpha = 0.85f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun GenreLayoutPreviewContent(
    compactGridEnabled: Boolean,
    showCovers: Boolean = false,
) {
    if (compactGridEnabled) {
        CompactGenrePreviewGrid(showCovers)
    } else {
        GenreCardsPreviewRow(showCovers)
    }
}

/** Stand-in album art for previews: a two-tone square with a note, tilted like real covers. */
@Composable
private fun PreviewCoverArt(
    seed: String,
    rotation: Float,
    modifier: Modifier = Modifier,
) {
    val (start, end) = genreGradient(seed)
    Box(
        modifier = modifier
            .graphicsLayer { rotationZ = rotation }
            .shadow(4.dp, RoundedCornerShape(4.dp))
            .clip(RoundedCornerShape(4.dp))
            .background(Brush.linearGradient(listOf(end, start))),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Default.MusicNote,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.fillMaxSize(0.45f),
        )
    }
}

private val PreviewCoverSeeds = listOf("Jazz", "Electronic", "Hip-Hop", "Metal", "Pop", "Folk")

@Composable
private fun CompactGenrePreviewGrid(showCovers: Boolean = false) {
    val dividerColor = LocalSoundnavColors.current.background
    val cardBackground = DarkGray
    val rows = PreviewGenreNames.chunked(2)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SoundnavRadii.Md))
            .background(cardBackground),
    ) {
        rows.forEachIndexed { rowIndex, rowNames ->
            Row(modifier = Modifier.fillMaxWidth()) {
                rowNames.forEachIndexed { columnIndex, name ->
                    if (columnIndex > 0) {
                        Box(
                            modifier = Modifier
                                .width(CompactGenreDividerThickness)
                                .height(CompactGenreCellHeight)
                                .background(dividerColor),
                        )
                    }
                    CompactGenrePreviewCell(
                        name = name,
                        showCover = showCovers,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            if (rowIndex < rows.lastIndex) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(CompactGenreDividerThickness)
                        .background(dividerColor),
                )
            }
        }
    }
}

@Composable
private fun CompactGenrePreviewCell(
    name: String,
    modifier: Modifier = Modifier,
    showCover: Boolean = false,
) {
    val (genreColor, _) = genreGradient(name)
    Row(
        modifier = modifier
            .height(CompactGenreCellHeight)
            .padding(horizontal = SoundnavSpacing.Md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = LocalSoundnavColors.current.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (showCover) {
            PreviewCoverArt(
                seed = PreviewCoverSeeds[(name.hashCode() and 0x7fffffff) % PreviewCoverSeeds.size],
                rotation = 12f,
                modifier = Modifier.size(26.dp),
            )
        } else {
            Icon(
                imageVector = genreIcon(name),
                contentDescription = null,
                tint = genreColor,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun GenreCardsPreviewRow(showCovers: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(SoundnavSpacing.Sm),
    ) {
        PreviewGenreNames.take(2).forEachIndexed { cardIndex, name ->
            val (start, end) = genreGradient(name)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(GenreCardPreviewHeight)
                    .clip(RoundedCornerShape(SoundnavRadii.Md))
                    .background(Brush.linearGradient(listOf(start, end)))
                    .padding(SoundnavSpacing.Sm),
            ) {
                if (showCovers) {
                    // Same arrangement as the real genre card: two covers peeking out of the corner.
                    PreviewCoverArt(
                        seed = PreviewCoverSeeds[(cardIndex * 2 + 1) % PreviewCoverSeeds.size],
                        rotation = 12f,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = (-2).dp, y = 6.dp)
                            .size(40.dp)
                            .graphicsLayer { alpha = 0.7f },
                    )
                    PreviewCoverArt(
                        seed = PreviewCoverSeeds[(cardIndex * 2) % PreviewCoverSeeds.size],
                        rotation = 25f,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 16.dp, y = 14.dp)
                            .size(40.dp),
                    )
                }
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.TopStart),
                )
                if (!showCovers) {
                    Icon(
                        imageVector = genreIcon(name),
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.28f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(36.dp),
                    )
                }
            }
        }
    }
}

private val PreviewDayFractions = listOf(0.35f, 0.55f, 0.25f, 0.8f, 0.45f, 0.2f, 0.6f)
private val PreviewHourFractions = listOf(
    0.1f, 0.05f, 0.08f, 0.12f, 0.2f, 0.35f, 0.5f, 0.7f,
    0.85f, 0.95f, 0.75f, 0.55f, 0.4f, 0.3f, 0.25f, 0.35f,
    0.5f, 0.65f, 0.8f, 1f, 0.7f, 0.45f, 0.25f, 0.15f,
)

@Composable
private fun StatsChartThemePreviewContent(theme: StatsChartTheme) {
    val palette = theme.toPalette(accentPeak = SoundnavPurpleLight)
    val track = LocalSoundnavColors.current.onSurface.copy(alpha = 0.08f)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            PreviewDayFractions.forEach { fraction ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(track),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction.coerceIn(0.08f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.peakFill),
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            val peakIndex = PreviewHourFractions.indices.maxByOrNull { PreviewHourFractions[it] } ?: 0
            PreviewHourFractions.forEachIndexed { index, fraction ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(fraction.coerceIn(0.06f, 1f))
                        .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                        .background(
                            if (index == peakIndex) palette.peakFill else palette.fill,
                        ),
                )
            }
        }
    }
}

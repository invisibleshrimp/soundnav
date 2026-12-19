package se.soundnav.app.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import se.soundnav.app.R
import se.soundnav.app.data.local.AppearanceOptions
import se.soundnav.app.data.local.FullPlayerLookPreset
import se.soundnav.app.data.local.PlayerBackdrop
import se.soundnav.app.data.local.PlayerColorMode
import se.soundnav.app.data.local.PlayerLayout
import se.soundnav.app.data.audiobookshelf.AbsChapter
import se.soundnav.app.data.local.PlayerShortcut
import se.soundnav.app.ui.player.BookTrackTiming
import se.soundnav.app.ui.player.playerTimeLabels
import se.soundnav.app.ui.player.icon
import se.soundnav.app.data.local.SoundnavAccentColor
import se.soundnav.app.ui.theme.LocalSoundnavColors
import se.soundnav.app.ui.theme.SoundnavPurple
import se.soundnav.app.ui.theme.palette

/** Roughly how much smaller the preview phone is than a real screen. */
private const val PreviewScale = 0.35f

private enum class FullPlayerPreviewSample(
    @StringRes val labelRes: Int,
    val coverTop: Color,
    val coverBottom: Color,
    val isAudiobook: Boolean,
) {
    MUSIC(R.string.settings_title_music, Color(0xFFE0894F), Color(0xFF7A3B8F), isAudiobook = false),
    AUDIOBOOK(R.string.settings_title_audiobooks, Color(0xFF3FA7A0), Color(0xFF1F3B63), isAudiobook = true),
}

/**
 * Live preview of the full-screen player: one music and one audiobook phone, so both layout
 * settings are visible. Mirrors the colour logic in SoundnavFullScreenPlayer (look preset,
 * backdrop, colour mode, solid colour, high contrast and layout).
 */
@Composable
internal fun FullPlayerPreview(
    look: FullPlayerLookPreset,
    colorMode: PlayerColorMode,
    solidColor: SoundnavAccentColor,
    appearance: AppearanceOptions,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FullPlayerPreviewSample.entries.forEach { sample ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FullPlayerPreviewPhone(
                    sample = sample,
                    look = look,
                    colorMode = colorMode,
                    solidColor = solidColor,
                    appearance = appearance,
                )
                Text(
                    text = stringResource(sample.labelRes),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun FullPlayerPreviewPhone(
    sample: FullPlayerPreviewSample,
    look: FullPlayerLookPreset,
    colorMode: PlayerColorMode,
    solidColor: SoundnavAccentColor,
    appearance: AppearanceOptions,
) {
    val colors = LocalSoundnavColors.current
    val solidPalette = solidColor.palette()
    val coverAccent = sample.coverTop
    val tintColor = when (colorMode) {
        PlayerColorMode.FROM_COVER -> coverAccent
        PlayerColorMode.ACCENT -> SoundnavPurple
        PlayerColorMode.SOLID -> solidPalette.accent
    }
    val backdrop = when (appearance.backdrop) {
        PlayerBackdrop.PRESET -> if (colorMode == PlayerColorMode.SOLID) {
            PlayerBackdrop.SOLID
        } else {
            PlayerBackdrop.BLURRED_COVER
        }
        else -> appearance.backdrop
    }
    val backdropTint = if (backdrop == PlayerBackdrop.COVER_TINT) coverAccent else tintColor
    val accentLuma = backdropTint.luminance()
    val extraScrimAlpha = when {
        accentLuma > 0.75f -> 0.2f
        accentLuma > 0.55f -> 0.12f
        else -> 0f
    }
    val useSolidBackdrop = backdrop == PlayerBackdrop.SOLID
    val useSolidColor = useSolidBackdrop && colorMode == PlayerColorMode.SOLID
    val solidOnColor = if (appearance.highContrast) {
        if (tintColor.luminance() >= 0.179f) Color.Black else Color.White
    } else {
        solidPalette.onAccent
    }
    val primary = if (useSolidColor) solidOnColor else MaterialTheme.colorScheme.onSurface
    val secondary = if (useSolidColor) {
        if (appearance.highContrast) solidOnColor else solidOnColor.copy(alpha = 0.78f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val baseScrim = colors.fullPlayerBaseScrim.copy(
        alpha = (colors.fullPlayerBaseScrim.alpha + extraScrimAlpha + look.baseScrimBoost)
            .coerceIn(0.35f, 0.97f),
    )
    val accentWash = backdropTint.copy(
        alpha = (colors.fullPlayerAccentScrim * look.accentScrimMultiplier)
            .coerceIn(0.04f, if (appearance.highContrast) 0.12f else 0.55f),
    )
    val layout = if (sample.isAudiobook) appearance.audiobookPlayerLayout else appearance.musicPlayerLayout
    val chapterFocus = sample.isAudiobook && layout == PlayerLayout.CHAPTER_FOCUS
    val coverFraction = when {
        chapterFocus -> 0.46f
        layout == PlayerLayout.LARGE_ARTWORK -> 1f
        else -> 0.88f
    }
    val coverShape = if (look.isCircleCover) {
        CircleShape
    } else {
        RoundedCornerShape((look.coverCornerRadiusDp * PreviewScale).dp)
    }
    val frameShape = RoundedCornerShape(18.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.51f)
            .clip(frameShape)
            .border(width = 1.dp, color = colors.sheetBorder, shape = frameShape)
            .background(if (useSolidColor) tintColor else colors.background),
    ) {
        if (backdrop == PlayerBackdrop.BLURRED_COVER) {
            // A soft gradient of the cover colours stands in for the blurred artwork.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(sample.coverTop, sample.coverBottom))),
            )
            Box(modifier = Modifier.fillMaxSize().background(baseScrim))
        }
        if (!useSolidBackdrop) {
            Box(modifier = Modifier.fillMaxSize().background(accentWash))
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = primary,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(coverFraction)
                    .aspectRatio(1f)
                    .shadow(
                        elevation = 8.dp,
                        shape = coverShape,
                        ambientColor = tintColor.copy(alpha = 0.6f),
                        spotColor = tintColor.copy(alpha = 0.8f),
                    )
                    .clip(coverShape)
                    .background(Brush.linearGradient(listOf(sample.coverTop, sample.coverBottom))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (sample.isAudiobook) Icons.Default.Headset else Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.fillMaxSize(0.32f),
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            PreviewTextLine(widthFraction = 0.7f, height = 6.dp, color = primary)
            Spacer(modifier = Modifier.height(4.dp))
            PreviewTextLine(widthFraction = 0.45f, height = 4.dp, color = secondary.copy(alpha = 0.7f))
            if (chapterFocus) {
                Spacer(modifier = Modifier.height(6.dp))
                PreviewTextLine(widthFraction = 0.6f, height = 8.dp, color = primary.copy(alpha = 0.85f))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(primary.copy(alpha = 0.22f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.38f)
                        .fillMaxHeight()
                        .background(primary),
                )
            }
            val durationMs = if (sample.isAudiobook) 38 * 60_000L else 4 * 60_000L
            val time = playerTimeLabels(
                display = appearance.playerTimeDisplay(sample.isAudiobook),
                trackPositionMs = (durationMs * 0.38).toLong(),
                trackDurationMs = durationMs,
                bookTiming = if (sample.isAudiobook) BookTrackTiming(2_400_000L, 19_200_000L) else null,
                chapters = if (sample.isAudiobook) listOf(AbsChapter("", 2_400.0, 3_600.0)) else emptyList(),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(time.elapsed, color = secondary, fontSize = 9.sp, maxLines = 1)
                Text(time.end, color = secondary, fontSize = 9.sp, maxLines = 1)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.SkipPrevious,
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(if (chapterFocus) 18.dp else 16.dp),
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Pause,
                        contentDescription = null,
                        tint = if (useSolidColor) tintColor else colors.background,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(if (chapterFocus) 18.dp else 16.dp),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            val shortcuts = appearance.playerShortcuts(sample.isAudiobook)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                shortcuts.forEach { shortcut ->
                    Icon(
                        imageVector = shortcut.icon,
                        contentDescription = stringResource(shortcut.labelRes),
                        tint = primary,
                        modifier = Modifier.size(12.dp),
                    )
                }
                if (shortcuts.size < PlayerShortcut.defaults(sample.isAudiobook).size) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.appearance_shortcut_more),
                        tint = primary,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewTextLine(widthFraction: Float, height: Dp, color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth(widthFraction)
            .height(height)
            .clip(CircleShape)
            .background(color),
    )
}

package se.soundnav.app.ui.common

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import se.soundnav.app.R
import se.soundnav.app.data.local.NowPlayingIndicatorStyle
import se.soundnav.app.ui.theme.LocalAppearanceOptions
import se.soundnav.app.ui.theme.LocalNowPlayingIndicatorStyle
import se.soundnav.app.ui.theme.SoundnavPurpleLight

private val IndicatorSize = 22.dp
private val IndicatorShape = RoundedCornerShape(4.dp)
private val BarWidth = 3.dp
private val BarGap = 2.dp
private val MaxBarHeight = 12.dp
private val BarCornerRadius = 1.dp

/**
 * Playback-state indicator shared by music and audiobook cards.
 *
 * A paused current item retains the music UI's green play icon; active playback shows animated
 * equalizer bars.
 */
@Composable
fun NowPlayingIndicator(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    color: Color = SoundnavPurpleLight,
) {
    val style = LocalNowPlayingIndicatorStyle.current
    if (style == NowPlayingIndicatorStyle.COVER_BORDER) return

    val showBackground = LocalAppearanceOptions.current.nowPlayingIndicatorBackground
    val borderedModifier = if (showBackground) {
        modifier
            .size(IndicatorSize)
            .background(Color.White, IndicatorShape)
            .border(1.dp, Color.White, IndicatorShape)
    } else {
        modifier.size(IndicatorSize)
    }

    when (style) {
        NowPlayingIndicatorStyle.PULSING_DOT -> {
            val transition = rememberInfiniteTransition(label = "nowPlayingPulse")
            val dotScale by transition.animateFloat(
                initialValue = 0.55f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(850, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "dotScale",
            )
            Canvas(modifier = borderedModifier) {
                drawCircle(
                    color = color.copy(alpha = if (isPlaying) 1f else 0.7f),
                    radius = 5.dp.toPx() * if (isPlaying) dotScale else 0.7f,
                )
            }
            return
        }
        NowPlayingIndicatorStyle.STATIC_DOT -> {
            Canvas(modifier = borderedModifier) {
                drawCircle(
                    color = color.copy(alpha = if (isPlaying) 1f else 0.7f),
                    radius = 4.dp.toPx(),
                )
            }
            return
        }
        NowPlayingIndicatorStyle.ANIMATED_BARS -> Unit
        NowPlayingIndicatorStyle.COVER_BORDER -> return
    }

    if (!isPlaying) {
        Box(modifier = borderedModifier, contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = stringResource(R.string.player_paused),
                tint = color,
                modifier = Modifier.size(14.dp),
            )
        }
        return
    }

    val transition = rememberInfiniteTransition(label = "nowPlayingEqualizer")
    val leftHeight by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 1200
                0.35f at 0 using LinearEasing
                1f at 400 using LinearEasing
                0.5f at 800 using LinearEasing
            },
        ),
        label = "leftBar",
    )
    val middleHeight by transition.animateFloat(
        initialValue = 0.8f,
        targetValue = 0.4f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 1200
                0.8f at 0 using LinearEasing
                0.35f at 400 using LinearEasing
                1f at 800 using LinearEasing
            },
        ),
        label = "middleBar",
    )
    val rightHeight by transition.animateFloat(
        initialValue = 0.5f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 1200
                0.5f at 0 using LinearEasing
                0.9f at 400 using LinearEasing
                0.35f at 800 using LinearEasing
            },
        ),
        label = "rightBar",
    )

    Canvas(modifier = borderedModifier) {
        val barWidthPx = BarWidth.toPx()
        val gapPx = BarGap.toPx()
        val maxHeightPx = MaxBarHeight.toPx()
        val cornerPx = BarCornerRadius.toPx()

        val fractions = floatArrayOf(leftHeight, middleHeight, rightHeight)
        val totalBarsWidth = barWidthPx * 3 + gapPx * 2
        val startX = (size.width - totalBarsWidth) / 2f
        val bottomY = size.height / 2f + maxHeightPx / 2f

        fractions.forEachIndexed { index, fraction ->
            val barHeight = maxHeightPx * fraction
            val x = startX + index * (barWidthPx + gapPx)
            val top = bottomY - barHeight

            drawRoundRect(
                color = color,
                topLeft = Offset(x, top),
                size = Size(barWidthPx, barHeight),
                cornerRadius = CornerRadius(cornerPx),
            )
        }
    }
}

@Composable
fun Modifier.nowPlayingCoverBorder(
    isCurrent: Boolean,
    isPlaying: Boolean,
    shape: Shape,
    color: Color = SoundnavPurpleLight,
): Modifier {
    if (!isCurrent || LocalNowPlayingIndicatorStyle.current != NowPlayingIndicatorStyle.COVER_BORDER) {
        return this
    }
    val transition = rememberInfiniteTransition(label = "nowPlayingCoverBorder")
    val alpha by transition.animateFloat(
        initialValue = 0.38f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "coverBorderAlpha",
    )
    return border(
        width = if (isPlaying) 2.dp else 1.5.dp,
        color = color.copy(alpha = if (isPlaying) alpha else 0.7f),
        shape = shape,
    )
}

fun isAudiobookTrackForBook(trackId: String?, bookId: String): Boolean =
    trackId?.startsWith("abs:$bookId:") == true

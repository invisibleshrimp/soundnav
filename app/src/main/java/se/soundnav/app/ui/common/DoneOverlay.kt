package se.soundnav.app.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import se.soundnav.app.R
import se.soundnav.app.ui.theme.SoundnavPurpleLight

private const val CircleDrawDurationMs = 500
private const val CheckDrawDurationMs = 250

@Composable
fun DoneOverlay(
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    val circleProgress = remember { Animatable(0f) }
    val checkProgress = remember { Animatable(0f) }
    var showText by remember { mutableStateOf(false) }

    LaunchedEffect(visible) {
        if (visible) {
            circleProgress.snapTo(0f)
            checkProgress.snapTo(0f)
            showText = false
            circleProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(CircleDrawDurationMs, easing = FastOutSlowInEasing),
            )
            checkProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(CheckDrawDurationMs, easing = FastOutSlowInEasing),
            )
            showText = true
        } else {
            circleProgress.snapTo(0f)
            checkProgress.snapTo(0f)
            showText = false
        }
    }

    AnimatedVisibility(
        visible = visible,
        modifier = modifier.fillMaxSize(),
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(150)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.25f))
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = {},
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AnimatedCheckIcon(
                    circleProgress = circleProgress.value,
                    checkProgress = checkProgress.value,
                    modifier = Modifier.size(56.dp),
                )
                AnimatedVisibility(
                    visible = showText,
                    enter = fadeIn(tween(200)) + slideInVertically(
                        initialOffsetY = { it / 4 },
                        animationSpec = tween(200),
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.done),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimatedCheckIcon(
    circleProgress: Float,
    checkProgress: Float,
    modifier: Modifier = Modifier,
) {
    val circlePath = remember {
        Path().apply {
            addOval(Rect(5f, 5f, 95f, 95f))
        }
    }
    val checkPath = remember {
        Path().apply {
            moveTo(28f, 52f)
            lineTo(44f, 68f)
            lineTo(72f, 38f)
        }
    }

    val strokeColor = SoundnavPurpleLight
    Canvas(modifier = modifier) {
        val scaleFactor = size.minDimension / 100f
        val stroke = Stroke(
            width = 3.dp.toPx() / scaleFactor,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )
        scale(scaleFactor, scaleFactor) {
            drawAnimatedStroke(circlePath, circleProgress, stroke, strokeColor)
            if (checkProgress > 0f) {
                drawAnimatedStroke(checkPath, checkProgress, stroke, strokeColor)
            }
        }
    }
}

private fun DrawScope.drawAnimatedStroke(
    path: Path,
    progress: Float,
    stroke: Stroke,
    color: Color,
) {
    if (progress <= 0f) return
    val measure = PathMeasure()
    measure.setPath(path, false)
    val length = measure.length
    if (length <= 0f) return
    val segment = Path()
    measure.getSegment(0f, length * progress.coerceIn(0f, 1f), segment, true)
    drawPath(path = segment, color = color, style = stroke)
}

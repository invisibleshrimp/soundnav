package se.soundnav.app.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import se.soundnav.app.ui.theme.OnSoundnavPurple
import se.soundnav.app.ui.theme.SoundnavPurple

enum class HintCalloutPointerDirection {
    Up,
    Down,
}

@Composable
fun HintCalloutOverlay(
    visible: Boolean,
    text: String,
    onDismiss: () -> Unit,
    pointerDirection: HintCalloutPointerDirection,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        HintCallout(
            text = text,
            onDismiss = onDismiss,
            pointerDirection = pointerDirection,
        )
    }
}

@Composable
fun PullSearchHintOverlay(
    visible: Boolean,
    text: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HintCalloutOverlay(
        visible = visible,
        text = text,
        onDismiss = onDismiss,
        pointerDirection = HintCalloutPointerDirection.Up,
        modifier = modifier,
    )
}

@Composable
fun HintCallout(
    text: String,
    onDismiss: () -> Unit,
    pointerDirection: HintCalloutPointerDirection,
    modifier: Modifier = Modifier,
) {
    val accent = SoundnavPurple
    val onAccent = OnSoundnavPurple
    Column(
        modifier = modifier.clickable(onClick = onDismiss),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (pointerDirection == HintCalloutPointerDirection.Up) {
            HintCalloutPointer(accent = accent, pointsUp = true)
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(accent)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = onAccent,
                textAlign = TextAlign.Center,
                maxLines = 3,
            )
        }
        if (pointerDirection == HintCalloutPointerDirection.Down) {
            HintCalloutPointer(accent = accent, pointsUp = false)
        }
    }
}

@Composable
private fun HintCalloutPointer(
    accent: androidx.compose.ui.graphics.Color,
    pointsUp: Boolean,
) {
    Canvas(
        modifier = Modifier
            .width(18.dp)
            .height(10.dp),
    ) {
        val path = Path().apply {
            if (pointsUp) {
                moveTo(size.width / 2f, 0f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
            } else {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width / 2f, size.height)
            }
            close()
        }
        drawPath(path, accent)
    }
}

@Composable
fun PullSearchHintCallout(
    text: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HintCallout(
        text = text,
        onDismiss = onDismiss,
        pointerDirection = HintCalloutPointerDirection.Up,
        modifier = modifier,
    )
}

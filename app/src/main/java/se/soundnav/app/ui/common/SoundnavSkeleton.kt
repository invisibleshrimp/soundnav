package se.soundnav.app.ui.common

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import se.soundnav.app.ui.theme.LocalAnimationsEnabled
import se.soundnav.app.ui.theme.SoundnavRadii
import se.soundnav.app.ui.theme.SoundnavSpacing

@Composable
private fun shimmerBrush(): Brush {
    if (!LocalAnimationsEnabled.current) return SolidColor(Color.Gray.copy(alpha = 0.2f))

    val transition = rememberInfiniteTransition(label = "skeleton")
    val x by transition.animateFloat(
        initialValue = -200f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "skeletonX",
    )
    return Brush.linearGradient(
        colors = listOf(
            Color.Gray.copy(alpha = 0.14f),
            Color.Gray.copy(alpha = 0.24f),
            Color.Gray.copy(alpha = 0.14f),
        ),
        start = Offset(x, 0f),
        end = Offset(x + 260f, 180f),
    )
}

@Composable
fun LibrarySkeletonListPlaceholder(
    modifier: Modifier = Modifier,
    rows: Int = 8,
) {
    val brush = shimmerBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SoundnavSpacing.Md, vertical = SoundnavSpacing.Sm),
        verticalArrangement = Arrangement.spacedBy(SoundnavSpacing.Sm),
    ) {
        repeat(rows) {
            Row(horizontalArrangement = Arrangement.spacedBy(SoundnavSpacing.Sm)) {
                Spacer(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(SoundnavRadii.Sm))
                        .background(brush),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(SoundnavSpacing.Xs),
                ) {
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .height(16.dp)
                            .clip(RoundedCornerShape(SoundnavRadii.Sm))
                            .background(brush),
                    )
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth(0.46f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(SoundnavRadii.Sm))
                            .background(brush),
                    )
                }
                Spacer(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(brush),
                )
            }
        }
    }
}

@Composable
fun HomeSkeletonPlaceholder(modifier: Modifier = Modifier) {
    val brush = shimmerBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SoundnavSpacing.Md, vertical = SoundnavSpacing.Sm),
        verticalArrangement = Arrangement.spacedBy(SoundnavSpacing.Md),
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxWidth(0.42f)
                .height(24.dp)
                .clip(RoundedCornerShape(SoundnavRadii.Sm))
                .background(brush),
        )
        repeat(2) {
            Row(horizontalArrangement = Arrangement.spacedBy(SoundnavSpacing.Sm)) {
                repeat(3) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(SoundnavSpacing.Sm),
                    ) {
                        Spacer(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(112.dp)
                                .clip(RoundedCornerShape(SoundnavRadii.Md))
                                .background(brush),
                        )
                        Spacer(
                            modifier = Modifier
                                .fillMaxWidth(0.8f)
                                .height(14.dp)
                                .clip(RoundedCornerShape(SoundnavRadii.Sm))
                                .background(brush),
                        )
                    }
                }
            }
        }
    }
}

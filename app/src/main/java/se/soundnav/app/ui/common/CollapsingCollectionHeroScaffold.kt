package se.soundnav.app.ui.common

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import se.soundnav.app.R
import se.soundnav.app.ui.theme.LocalSoundnavColors
import se.soundnav.app.ui.theme.OnSoundnavPurple
import se.soundnav.app.ui.theme.PitchBlack
import se.soundnav.app.ui.theme.SoundnavIconSize
import se.soundnav.app.ui.theme.SoundnavRadii
import se.soundnav.app.ui.theme.SoundnavSpacing
import se.soundnav.app.ui.theme.SoundnavPurple
import kotlin.math.abs

private val HeroExpandedHeight = 340.dp
private val HeroToolbarContentHeight = 56.dp

/**
 * Shared collapsing hero + scrollable list for collection detail pages
 * (album, artist, author, playlist, series, audiobook book).
 *
 * Layout: a [Column] with a height-animating hero header followed by a
 * [LazyColumn] that owns all list scrolling. Nested scroll on the list
 * collapses/expands the header before the list itself scrolls.
 */
@Composable
fun CollapsingCollectionHeroScaffold(
    title: String,
    coverImageUrl: String?,
    subtitle: String?,
    showPlay: Boolean,
    showShuffle: Boolean = false,
    onBack: () -> Unit,
    onPlay: () -> Unit,
    onShuffle: () -> Unit = {},
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    coverKind: CoverArtKind = CoverArtKind.Music,
    topActions: @Composable RowScope.() -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    ReportScrollToTop(listState = listState)

    val density = LocalDensity.current
    val statusBarHeightPx = WindowInsets.statusBars.getTop(density).toFloat()
    val expandedHeightPx = with(density) { HeroExpandedHeight.toPx() }
    val collapsedHeightPx = statusBarHeightPx + with(density) { HeroToolbarContentHeight.toPx() }
    val scrollRangePx = (expandedHeightPx - collapsedHeightPx).coerceAtLeast(1f)

    val headerOffsetPx = remember { mutableFloatStateOf(0f) }
    val flingSpec = remember { exponentialDecay<Float>() }
    val snapSpec = remember { spring<Float>() }

    val nestedScrollConnection = remember(scrollRangePx, flingSpec, snapSpec) {
        object : NestedScrollConnection {
            private fun consumeHeaderScroll(delta: Float): Offset {
                val old = headerOffsetPx.floatValue
                val newOffset = (old - delta).coerceIn(0f, scrollRangePx)
                headerOffsetPx.floatValue = newOffset
                // Consumed Y must keep the same sign as the available delta.
                return Offset(0f, old - newOffset)
            }

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                val old = headerOffsetPx.floatValue
                // Scroll up: collapse header first (exit-until-collapsed).
                if (delta < 0f && old < scrollRangePx) return consumeHeaderScroll(delta)
                // Scroll down: expand header first (enter-always).
                if (delta > 0f && old > 0f) return consumeHeaderScroll(delta)
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                // Short lists often leave leftover scroll after the child consumes nothing —
                // keep driving the header with that remainder so it can fully collapse.
                val delta = available.y
                val old = headerOffsetPx.floatValue
                if (delta < 0f && old < scrollRangePx) return consumeHeaderScroll(delta)
                if (delta > 0f && old > 0f) return consumeHeaderScroll(delta)
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                settleHeroHeader(
                    headerOffsetPx = headerOffsetPx,
                    scrollRangePx = scrollRangePx,
                    velocityY = available.y,
                    flingSpec = flingSpec,
                    snapSpec = snapSpec,
                )
                return Velocity.Zero
            }
        }
    }

    val collapseFraction = (headerOffsetPx.floatValue / scrollRangePx).coerceIn(0f, 1f)
    val headerHeightPx = (expandedHeightPx - headerOffsetPx.floatValue).coerceAtLeast(collapsedHeightPx)
    val headerHeight = with(density) { headerHeightPx.toDp() }
    // Extra bottom room so short lists still have enough scroll range to fully collapse.
    val collapseScrollPadding = with(density) { scrollRangePx.toDp() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection),
    ) {
        CollapsingHeroHeader(
            title = title,
            coverImageUrl = coverImageUrl,
            subtitle = subtitle,
            showPlay = showPlay,
            showShuffle = showShuffle,
            collapseFraction = collapseFraction,
            onBack = onBack,
            onPlay = onPlay,
            onShuffle = onShuffle,
            coverKind = coverKind,
            topActions = topActions,
            modifier = Modifier
                .fillMaxWidth()
                .height(headerHeight),
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .fillMaxHeight(),
            contentPadding = PaddingValues(bottom = collapseScrollPadding),
        ) {
            content()
        }
    }
}

private suspend fun settleHeroHeader(
    headerOffsetPx: MutableFloatState,
    scrollRangePx: Float,
    velocityY: Float,
    flingSpec: DecayAnimationSpec<Float>,
    snapSpec: AnimationSpec<Float>,
) {
    val collapseFraction = (headerOffsetPx.floatValue / scrollRangePx).coerceIn(0f, 1f)
    if (collapseFraction < 0.01f || collapseFraction > 0.99f) return

    if (abs(velocityY) > 1f) {
        var lastValue = 0f
        // Nested-scroll velocity: negative Y means fling upward (collapse).
        AnimationState(initialValue = 0f, initialVelocity = velocityY).animateDecay(flingSpec) {
            val delta = value - lastValue
            val old = headerOffsetPx.floatValue
            val coerced = (old - delta).coerceIn(0f, scrollRangePx)
            headerOffsetPx.floatValue = coerced
            lastValue = value
            if (abs(delta) - abs(old - coerced) > 0.5f) cancelAnimation()
        }
    }

    val settledFraction = (headerOffsetPx.floatValue / scrollRangePx).coerceIn(0f, 1f)
    if (settledFraction in 0.01f..0.99f) {
        val target = if (settledFraction < 0.5f) 0f else scrollRangePx
        AnimationState(initialValue = headerOffsetPx.floatValue).animateTo(
            targetValue = target,
            animationSpec = snapSpec,
        ) {
            headerOffsetPx.floatValue = value
        }
    }
}

@Composable
private fun CollapsingHeroHeader(
    title: String,
    coverImageUrl: String?,
    subtitle: String?,
    showPlay: Boolean,
    showShuffle: Boolean,
    collapseFraction: Float,
    onBack: () -> Unit,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    coverKind: CoverArtKind,
    topActions: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
) {
    val expandedAlpha = (1f - collapseFraction).coerceIn(0f, 1f)
    val collapsedAlpha = collapseFraction.coerceIn(0f, 1f)
    val cornerRadius = (SoundnavRadii.Md.value * collapseFraction).dp
    val collapsedContentColor = MaterialTheme.colorScheme.onSurface
    val isDarkTheme = LocalSoundnavColors.current.isDark
    val hasCoverImage = !coverImageUrl.isNullOrBlank()
    val expandedContentColor = if (hasCoverImage || isDarkTheme) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = modifier.clip(
            RoundedCornerShape(
                bottomStart = cornerRadius,
                bottomEnd = cornerRadius,
            ),
        ),
    ) {
        HeroCoverImage(
            coverImageUrl = coverImageUrl,
            title = title,
            kind = coverKind,
            modifier = Modifier
                .fillMaxSize()
                .alpha(expandedAlpha),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .alpha(collapsedAlpha)
                .background(PitchBlack),
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxSize(fraction = 0.65f)
                .alpha(expandedAlpha)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = if (isDarkTheme) 0.35f else 0.18f),
                            Color.Black.copy(alpha = if (isDarkTheme) 0.82f else 0.42f),
                        ),
                    ),
                ),
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .alpha(expandedAlpha)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(
                    start = SoundnavSpacing.Sm,
                    end = SoundnavSpacing.Md,
                    top = SoundnavSpacing.Xs,
                    bottom = SoundnavSpacing.Xs,
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HeroGlassIconButton(
                onClick = onBack,
                contentDescription = stringResource(R.string.settings_back),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    tint = expandedContentColor,
                    modifier = Modifier.size(SoundnavIconSize.Md),
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(SoundnavSpacing.Sm),
                verticalAlignment = Alignment.CenterVertically,
                content = topActions,
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .alpha(expandedAlpha)
                .padding(start = SoundnavSpacing.Md, end = SoundnavSpacing.Md, bottom = SoundnavSpacing.Lg),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = expandedContentColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(SoundnavSpacing.Xs))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = expandedContentColor.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (showPlay || showShuffle) {
                Spacer(modifier = Modifier.height(SoundnavSpacing.Md))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(SoundnavSpacing.Md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (showPlay) {
                        HeroExpandedPlayButton(onClick = onPlay)
                    }
                    if (showShuffle) {
                        HeroExpandedShuffleButton(
                            onClick = onShuffle,
                            contentColor = expandedContentColor,
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .alpha(collapsedAlpha)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(
                    start = SoundnavSpacing.Xs,
                    end = SoundnavSpacing.Md,
                    top = SoundnavSpacing.Xs,
                    bottom = SoundnavSpacing.Xs,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SoundnavSpacing.Xs),
        ) {
            HeroToolbarIconButton(
                onClick = onBack,
                contentDescription = stringResource(R.string.settings_back),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    tint = collapsedContentColor,
                    modifier = Modifier.size(24.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = collapsedContentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(SoundnavSpacing.Md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showPlay) {
                    HeroCompactPlayButton(onClick = onPlay)
                }
                if (showShuffle) {
                    HeroCompactShuffleButton(
                        onClick = onShuffle,
                        tint = if (isDarkTheme) Color.White else collapsedContentColor,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(SoundnavSpacing.Xs),
                    verticalAlignment = Alignment.CenterVertically,
                    content = topActions,
                )
            }
        }
    }
}

@Composable
private fun HeroToolbarIconButton(
    onClick: () -> Unit,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .size(SoundnavIconSize.Touch)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun HeroCoverImage(
    coverImageUrl: String?,
    title: String,
    kind: CoverArtKind,
    modifier: Modifier = Modifier,
) {
    SoundnavCoverImage(
        coverUrl = coverImageUrl,
        contentDescription = title,
        kind = kind,
        modifier = modifier,
    )
}

@Composable
private fun HeroExpandedPlayButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(SoundnavPurple)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Default.PlayArrow,
            contentDescription = stringResource(R.string.common_play),
            tint = OnSoundnavPurple,
            modifier = Modifier.size(32.dp),
        )
    }
}

@Composable
private fun HeroExpandedShuffleButton(
    onClick: () -> Unit,
    contentColor: Color,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(SoundnavRadii.Pill))
            .border(1.dp, SoundnavPurple, RoundedCornerShape(SoundnavRadii.Pill))
            .clickable(onClick = onClick)
            .padding(horizontal = SoundnavSpacing.Md, vertical = SoundnavSpacing.Sm),
        horizontalArrangement = Arrangement.spacedBy(SoundnavSpacing.Sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Default.Shuffle,
            contentDescription = stringResource(R.string.common_shuffle),
            tint = contentColor,
            modifier = Modifier.size(SoundnavIconSize.Sm),
        )
        Text(
            text = stringResource(R.string.common_shuffle).uppercase(),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = contentColor,
        )
    }
}

@Composable
private fun HeroCompactPlayButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(SoundnavIconSize.Touch)
            .clip(CircleShape)
            .background(SoundnavPurple)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Default.PlayArrow,
            contentDescription = stringResource(R.string.common_play),
            tint = OnSoundnavPurple,
            modifier = Modifier.size(SoundnavIconSize.Md),
        )
    }
}

@Composable
private fun HeroCompactShuffleButton(
    onClick: () -> Unit,
    tint: Color = Color.White,
) {
    Box(
        modifier = Modifier
            .size(SoundnavIconSize.Touch)
            .clip(CircleShape)
            .border(1.dp, SoundnavPurple, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Default.Shuffle,
            contentDescription = stringResource(R.string.common_shuffle),
            tint = tint,
            modifier = Modifier.size(SoundnavIconSize.Sm),
        )
    }
}

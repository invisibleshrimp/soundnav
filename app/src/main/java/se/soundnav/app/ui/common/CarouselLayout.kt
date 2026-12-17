package se.soundnav.app.ui.common

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import se.soundnav.app.ui.theme.LocalLibraryDensity

object CarouselLayout {
    val HorizontalContentPadding = 16.dp
    val ItemSpacing = 12.dp
    const val DefaultVisibleCardCount = 3

    /** Width for one card so [visibleCount] cards + gaps fill the viewport with outer padding. */
    fun cardWidth(viewportWidth: Dp, visibleCount: Int = DefaultVisibleCardCount): Dp {
        val count = visibleCount.coerceAtLeast(1)
        val totalPadding = HorizontalContentPadding * 2
        val totalSpacing = ItemSpacing * (count - 1)
        return (viewportWidth - totalPadding - totalSpacing) / count
    }

    val lazyRowContentPadding: PaddingValues
        get() = PaddingValues(horizontal = HorizontalContentPadding)
}

val LocalCarouselCardWidth = compositionLocalOf { 132.dp }

@Composable
fun CarouselWidthScope(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val visibleCount = LocalLibraryDensity.current.carouselVisibleCount
    BoxWithConstraints(modifier = modifier) {
        val cardWidth = CarouselLayout.cardWidth(maxWidth, visibleCount)
        CompositionLocalProvider(LocalCarouselCardWidth provides cardWidth) {
            content()
        }
    }
}

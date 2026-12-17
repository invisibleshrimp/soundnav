package se.soundnav.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import se.soundnav.app.data.local.ArtworkTreatment
import se.soundnav.app.ui.theme.LocalArtworkTreatment

enum class CoverArtKind {
    Book,
    Music,
    Person,
}

@Composable
fun CoverArtPlaceholder(
    modifier: Modifier = Modifier,
    kind: CoverArtKind = CoverArtKind.Book,
    icon: ImageVector? = null,
) {
    val colors = MaterialTheme.colorScheme
    val resolvedIcon = icon ?: when (kind) {
        CoverArtKind.Book -> Icons.AutoMirrored.Filled.MenuBook
        CoverArtKind.Music -> Icons.Default.LibraryMusic
        CoverArtKind.Person -> Icons.Default.Person
    }
    BoxWithConstraints(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = listOf(
                    colors.surfaceVariant,
                    colors.surfaceVariant.copy(alpha = 0.72f),
                    colors.outlineVariant.copy(alpha = 0.35f),
                ),
            ),
        ),
        contentAlignment = Alignment.Center,
    ) {
        val side = minOf(maxWidth, maxHeight)
        val iconSize = (side * 0.42f).coerceIn(18.dp, 48.dp)
        Icon(
            imageVector = resolvedIcon,
            contentDescription = null,
            tint = colors.onSurfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Cover image that falls back to a soft placeholder when the URL is missing or Coil fails.
 */
@Composable
fun SoundnavCoverImage(
    coverUrl: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    kind: CoverArtKind = CoverArtKind.Book,
    placeholderIcon: ImageVector? = null,
) {
    val treatment = LocalArtworkTreatment.current
    val accent = MaterialTheme.colorScheme.primary
    val treatedModifier = modifier.drawWithContent {
        drawContent()
        when (treatment) {
            ArtworkTreatment.FLAT -> Unit
            ArtworkTreatment.SOFT_SHADOW -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.68f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.32f),
                    ),
                )
            }
            ArtworkTreatment.ACCENT_GLOW -> {
                drawRect(accent.copy(alpha = 0.1f))
                drawRect(
                    color = accent.copy(alpha = 0.9f),
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
            ArtworkTreatment.AMBIENT_HALO -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.36f),
                            accent.copy(alpha = 0.12f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width / 2f, size.height * 0.82f),
                        radius = size.maxDimension * 0.8f,
                    ),
                    radius = size.maxDimension * 0.8f,
                    center = Offset(size.width / 2f, size.height * 0.82f),
                )
            }
        }
    }
    if (coverUrl.isNullOrBlank()) {
        CoverArtPlaceholder(
            modifier = treatedModifier,
            kind = kind,
            icon = placeholderIcon,
        )
        return
    }
    SubcomposeAsyncImage(
        model = coverUrl,
        contentDescription = contentDescription,
        modifier = treatedModifier,
        contentScale = contentScale,
    ) {
        when (painter.state) {
            is AsyncImagePainter.State.Success -> SubcomposeAsyncImageContent()
            else -> CoverArtPlaceholder(
                modifier = Modifier.fillMaxSize(),
                kind = kind,
                icon = placeholderIcon,
            )
        }
    }
}

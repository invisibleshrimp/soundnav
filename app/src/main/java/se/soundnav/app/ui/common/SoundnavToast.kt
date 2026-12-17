package se.soundnav.app.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import se.soundnav.app.R
import se.soundnav.app.ui.theme.LocalSoundnavColors
import se.soundnav.app.ui.theme.SoundnavRadii
import se.soundnav.app.ui.theme.motionTween
import se.soundnav.app.ui.theme.SoundnavSpacing

enum class SoundnavToastKind {
    Info,
    Warning,
    Success,
}

data class SoundnavToastVisuals(
    val kind: SoundnavToastKind,
    /** Null uses the kind default title; blank hides the title row. */
    val title: String? = null,
    val message: String,
    val durationMs: Long = DEFAULT_TOAST_DURATION_MS,
)

private const val DEFAULT_TOAST_DURATION_MS = 4_000L

@Stable
class SoundnavToastHostState {
    private val mutex = Mutex()
    var current by mutableStateOf<SoundnavToastVisuals?>(null)
        private set

    suspend fun show(
        message: String,
        kind: SoundnavToastKind = SoundnavToastKind.Info,
        title: String? = null,
        durationMs: Long = DEFAULT_TOAST_DURATION_MS,
    ) {
        mutex.withLock {
            current = null
            // Allow exit animation to settle before showing the next toast.
            delay(40)
            current = SoundnavToastVisuals(
                kind = kind,
                title = title,
                message = message,
                durationMs = durationMs,
            )
            delay(durationMs)
            current = null
        }
    }

    suspend fun showInfo(message: String, title: String? = null) =
        show(message = message, kind = SoundnavToastKind.Info, title = title)

    suspend fun showWarning(message: String, title: String? = null) =
        show(message = message, kind = SoundnavToastKind.Warning, title = title)

    suspend fun showSuccess(message: String, title: String? = null) =
        show(message = message, kind = SoundnavToastKind.Success, title = title)

    fun dismiss() {
        current = null
    }
}

val LocalSoundnavToastHostState = staticCompositionLocalOf<SoundnavToastHostState> {
    error("SoundnavToastHostState not provided")
}

private data class ToastPalette(
    val accent: Color,
    val icon: ImageVector,
)

@Composable
private fun toastPalette(kind: SoundnavToastKind): ToastPalette {
    return when (kind) {
        SoundnavToastKind.Info -> ToastPalette(
            accent = Color(0xFF2F80ED),
            icon = Icons.Filled.Info,
        )
        SoundnavToastKind.Warning -> ToastPalette(
            accent = Color(0xFFF2994A),
            icon = Icons.Filled.PriorityHigh,
        )
        SoundnavToastKind.Success -> ToastPalette(
            accent = Color(0xFF27AE60),
            icon = Icons.Filled.Check,
        )
    }
}

@Composable
fun SoundnavToastHost(
    hostState: SoundnavToastHostState,
    modifier: Modifier = Modifier,
) {
    val current = hostState.current
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visible = current != null,
            enter = slideInVertically(
                animationSpec = motionTween(280),
                initialOffsetY = { it },
            ) + fadeIn(animationSpec = motionTween(220)),
            exit = slideOutVertically(
                animationSpec = motionTween(220),
                targetOffsetY = { it },
            ) + fadeOut(animationSpec = motionTween(180)),
        ) {
            current?.let { toast ->
                SoundnavToastCard(
                    visuals = toast,
                    onDismiss = { hostState.dismiss() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SoundnavSpacing.Md),
                )
            }
        }
    }
}

@Composable
fun SoundnavToastCard(
    visuals: SoundnavToastVisuals,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalSoundnavColors.current
    val palette = toastPalette(visuals.kind)
    val shape = RoundedCornerShape(SoundnavRadii.Md)
    val defaultTitle = when (visuals.kind) {
        SoundnavToastKind.Info -> stringResource(R.string.toast_info_title)
        SoundnavToastKind.Warning -> stringResource(R.string.toast_warning_title)
        SoundnavToastKind.Success -> stringResource(R.string.toast_success_title)
    }
    // null → kind default; explicit blank → no title
    val title = visuals.title ?: defaultTitle
    // Slightly lifted surface so the card reads above the page background.
    val containerColor = if (colors.isDark) {
        Color(0xFF2A2A2E)
    } else {
        Color.White
    }
    val titleColor = colors.onSurface
    val bodyColor = colors.onSurfaceVariant
    val closeColor = colors.onSurfaceVariant.copy(alpha = 0.7f)
    val borderColor = if (colors.isDark) {
        Color.White.copy(alpha = 0.12f)
    } else {
        Color.Black.copy(alpha = 0.08f)
    }

    Row(
        modifier = modifier
            .shadow(
                elevation = if (colors.isDark) 18.dp else 14.dp,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.65f else 0.28f),
                spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.8f else 0.35f),
            )
            .background(containerColor, shape)
            .border(width = 1.dp, color = borderColor, shape = shape)
            .padding(end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .padding(start = 10.dp, top = 14.dp, bottom = 14.dp)
                .width(4.dp)
                .height(44.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(palette.accent),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(palette.accent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = palette.icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (title.isNotBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (visuals.message.isNotBlank()) {
                Text(
                    text = visuals.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = bodyColor,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        IconButton(onClick = onDismiss) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(R.string.common_close),
                tint = closeColor,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** Heuristic used when migrating untyped snackbar strings. */
fun inferToastKind(message: String): SoundnavToastKind {
    val lower = message.lowercase()
    val warningHints = listOf(
        "fail", "error", "unable", "could not", "couldn't", "invalid", "blocked",
        "unavailable", "wrong", "problem", "misslyck", "fel", "kunde inte", "ogiltig",
    )
    val successHints = listOf(
        "saved", "restored", "connected", "success", "cleared", "deleted", "done",
        "unlocked", "copied", "exported", "imported", "skapad", "sparad", "ansluten",
        "raderad", "återställd",
    )
    return when {
        warningHints.any { it in lower } -> SoundnavToastKind.Warning
        successHints.any { it in lower } -> SoundnavToastKind.Success
        else -> SoundnavToastKind.Info
    }
}

suspend fun SoundnavToastHostState.showMessage(message: String) {
    show(message = message, kind = inferToastKind(message))
}

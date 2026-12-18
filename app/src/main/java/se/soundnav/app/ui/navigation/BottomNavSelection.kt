package se.soundnav.app.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import se.soundnav.app.data.local.BottomNavSelectionStyle

/**
 * Background treatment for the selected bottom-nav tab. Shared by the real bottom bar and the
 * settings preview so both always look the same.
 */
internal fun Modifier.bottomNavSelectedTreatment(
    selected: Boolean,
    style: BottomNavSelectionStyle,
    tint: Color,
): Modifier = when {
    !selected -> this
    style == BottomNavSelectionStyle.FILLED_PILL -> this
        .background(
            color = tint.copy(alpha = 0.16f),
            shape = RoundedCornerShape(18.dp),
        )
        .padding(horizontal = 14.dp, vertical = 2.dp)
    style == BottomNavSelectionStyle.ACCENT_GLOW -> this
        .shadow(
            elevation = 12.dp,
            shape = CircleShape,
            ambientColor = tint,
            spotColor = tint,
        )
        .background(tint.copy(alpha = 0.12f), CircleShape)
        .padding(horizontal = 12.dp, vertical = 2.dp)
    else -> this
}

/** Underline shown below the selected tab for [BottomNavSelectionStyle.UNDERLINE]. */
@Composable
internal fun BottomNavSelectedUnderline(
    selected: Boolean,
    style: BottomNavSelectionStyle,
    tint: Color,
) {
    if (!selected || style != BottomNavSelectionStyle.UNDERLINE) return
    Spacer(modifier = Modifier.height(2.dp))
    Box(
        modifier = Modifier
            .width(22.dp)
            .height(2.dp)
            .clip(CircleShape)
            .background(tint),
    )
}

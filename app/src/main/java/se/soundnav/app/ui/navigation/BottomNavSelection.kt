package se.soundnav.app.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import se.soundnav.app.data.local.BottomNavSelectionStyle

private val TabPadding = 4.dp
private val LabeledIconSize = 28.dp
private val IconOnlySize = 30.dp
private val LabelGap = 1.dp
private val LabelLineHeight = 14.sp
private val SelectionInset = 2.dp

@Composable
internal fun bottomNavBarHeight(
    preferredHeight: Dp,
    showLabels: Boolean,
    selectionStyle: BottomNavSelectionStyle,
): Dp {
    val labelHeight = with(LocalDensity.current) { LabelLineHeight.toDp() }
    val contentHeight = if (showLabels) LabeledIconSize + LabelGap + labelHeight else IconOnlySize
    val selectionHeight = when (selectionStyle) {
        BottomNavSelectionStyle.FILLED_PILL, BottomNavSelectionStyle.ACCENT_GLOW, BottomNavSelectionStyle.UNDERLINE ->
            SelectionInset * 2
        else -> 0.dp
    }
    return maxOf(preferredHeight, contentHeight + TabPadding * 2 + selectionHeight + 1.dp)
}

@Composable
internal fun BottomNavTabContent(
    icon: ImageVector,
    label: String,
    tint: Color,
    selected: Boolean,
    selectionStyle: BottomNavSelectionStyle,
    showLabel: Boolean,
    modifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(vertical = TabPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Column(
            modifier = Modifier.bottomNavSelectedTreatment(selected, selectionStyle, tint),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = iconModifier.size(if (showLabel) LabeledIconSize else IconOnlySize),
            )
            if (showLabel) {
                Spacer(modifier = Modifier.height(LabelGap))
                Text(
                    text = label,
                    color = tint,
                    fontSize = 10.sp,
                    lineHeight = LabelLineHeight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        BottomNavSelectedUnderline(selected, selectionStyle, tint)
    }
}

/**
 * Background treatment for the selected bottom-nav tab. Shared by the real bottom bar and the
 * settings preview so both always look the same.
 */
private fun Modifier.bottomNavSelectedTreatment(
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
        .padding(horizontal = 14.dp, vertical = SelectionInset)
    style == BottomNavSelectionStyle.ACCENT_GLOW -> this
        .shadow(
            elevation = 12.dp,
            shape = CircleShape,
            ambientColor = tint,
            spotColor = tint,
        )
        .background(tint.copy(alpha = 0.12f), CircleShape)
        .padding(horizontal = 12.dp, vertical = SelectionInset)
    else -> this
}

/** Underline shown below the selected tab for [BottomNavSelectionStyle.UNDERLINE]. */
@Composable
private fun BottomNavSelectedUnderline(
    selected: Boolean,
    style: BottomNavSelectionStyle,
    tint: Color,
) {
    if (!selected || style != BottomNavSelectionStyle.UNDERLINE) return
    Spacer(modifier = Modifier.height(SelectionInset))
    Box(
        modifier = Modifier
            .width(22.dp)
            .height(SelectionInset)
            .clip(CircleShape)
            .background(tint),
    )
}

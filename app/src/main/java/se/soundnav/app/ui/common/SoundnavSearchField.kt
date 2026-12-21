package se.soundnav.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import se.soundnav.app.R
import androidx.compose.foundation.border
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import se.soundnav.app.data.local.SearchFieldColor
import se.soundnav.app.data.local.SearchFieldShape
import se.soundnav.app.data.local.SearchFieldStyle
import se.soundnav.app.ui.theme.DarkGray
import se.soundnav.app.ui.theme.LocalSoundnavColors
import se.soundnav.app.ui.theme.SoundnavPurpleLight

private val SoundnavSearchFieldCornerRadius = 8.dp
private val SoundnavSearchFieldOuterVerticalPadding = 4.dp
private val SoundnavSearchFieldInnerHorizontalPadding = 12.dp
private val SoundnavSearchFieldIconSize = 20.dp
private val SoundnavSearchFieldClearIconSize = 18.dp
private val SoundnavSearchFieldClearButtonSize = 32.dp
private val SoundnavSearchFieldElementSpacing = 8.dp

@Composable
internal fun soundnavSearchFieldHeight() = with(LocalDensity.current) {
    val lineHeight = MaterialTheme.typography.bodyMedium.lineHeight.toDp()
    maxOf(48.dp, lineHeight + SoundnavSearchFieldOuterVerticalPadding * 2 + 8.dp)
}

@Composable
fun SoundnavSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester = remember { FocusRequester() },
    onFocusChanged: (Boolean) -> Unit = {},
    onClear: (() -> Unit)? = null,
    style: SearchFieldStyle? = null,
    onSearch: (() -> Unit)? = null,
) {
    val clearQuery = onClear ?: { onQueryChange("") }
    val shape = when (style?.shape) {
        null -> RoundedCornerShape(SoundnavSearchFieldCornerRadius)
        SearchFieldShape.PILL -> RoundedCornerShape(percent = 50)
        else -> RoundedCornerShape((style?.shape?.cornerRadiusDp ?: 8).dp)
    }
    val colors = LocalSoundnavColors.current
    val container = when (style?.color) {
        SearchFieldColor.ACCENT -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
        SearchFieldColor.CONTRAST -> colors.onBackground
        SearchFieldColor.OUTLINE -> Color.Transparent
        else -> DarkGray
    }
    val textColor = if (style?.color == SearchFieldColor.CONTRAST) colors.background else colors.onSurface
    val hintColor = if (style?.color == SearchFieldColor.CONTRAST) {
        colors.background.copy(alpha = 0.7f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val elevation = (style?.shadow?.elevationDp ?: 0).dp
    val textStyle = MaterialTheme.typography.bodyMedium

    Row(
        modifier = modifier
            .height(soundnavSearchFieldHeight())
            .padding(vertical = SoundnavSearchFieldOuterVerticalPadding)
            .then(if (elevation > 0.dp) Modifier.shadow(elevation, shape, clip = false) else Modifier)
            .clip(shape)
            .background(container)
            .then(
                if (style?.color == SearchFieldColor.OUTLINE) {
                    Modifier.border(1.5.dp, colors.onSurfaceVariant.copy(alpha = 0.6f), shape)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = SoundnavSearchFieldInnerHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SoundnavSearchFieldElementSpacing),
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = hintColor,
            modifier = Modifier.size(SoundnavSearchFieldIconSize),
        )
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester)
                .onFocusChanged { onFocusChanged(it.isFocused) },
            singleLine = true,
            keyboardOptions = if (onSearch != null) {
                KeyboardOptions(imeAction = ImeAction.Search)
            } else {
                KeyboardOptions.Default
            },
            keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke() }),
            textStyle = textStyle.copy(color = textColor),
            cursorBrush = SolidColor(SoundnavPurpleLight),
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = placeholder,
                            color = hintColor,
                            style = textStyle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    innerTextField()
                }
            },
        )
        if (query.isNotEmpty()) {
            IconButton(
                onClick = clearQuery,
                modifier = Modifier.size(SoundnavSearchFieldClearButtonSize),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.search_clear),
                    tint = hintColor,
                    modifier = Modifier.size(SoundnavSearchFieldClearIconSize),
                )
            }
        }
    }
}

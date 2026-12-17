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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import se.soundnav.app.R
import se.soundnav.app.ui.theme.DarkGray
import se.soundnav.app.ui.theme.SoundnavPurpleLight

val SoundnavSearchFieldHeight = 48.dp

private val SoundnavSearchFieldCornerRadius = 8.dp
private val SoundnavSearchFieldOuterVerticalPadding = 4.dp
private val SoundnavSearchFieldInnerHorizontalPadding = 12.dp
private val SoundnavSearchFieldIconSize = 20.dp
private val SoundnavSearchFieldClearIconSize = 18.dp
private val SoundnavSearchFieldClearButtonSize = 32.dp
private val SoundnavSearchFieldTextSize = 16.sp
private val SoundnavSearchFieldElementSpacing = 8.dp

@Composable
fun SoundnavSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester = remember { FocusRequester() },
    onFocusChanged: (Boolean) -> Unit = {},
    onClear: (() -> Unit)? = null,
) {
    val clearQuery = onClear ?: { onQueryChange("") }

    Row(
        modifier = modifier
            .height(SoundnavSearchFieldHeight)
            .padding(vertical = SoundnavSearchFieldOuterVerticalPadding)
            .clip(RoundedCornerShape(SoundnavSearchFieldCornerRadius))
            .background(DarkGray)
            .padding(horizontal = SoundnavSearchFieldInnerHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SoundnavSearchFieldElementSpacing),
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(SoundnavSearchFieldIconSize),
        )
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onFocusChanged { onFocusChanged(it.isFocused) },
                singleLine = true,
                textStyle = TextStyle(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = SoundnavSearchFieldTextSize,
                ),
                cursorBrush = SolidColor(SoundnavPurpleLight),
            )
        }
        if (query.isNotEmpty()) {
            IconButton(
                onClick = clearQuery,
                modifier = Modifier.size(SoundnavSearchFieldClearButtonSize),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.search_clear),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(SoundnavSearchFieldClearIconSize),
                )
            }
        }
    }
}

package se.soundnav.app.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController

@Composable
fun rememberDismissKeyboard(): () -> Unit {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    return remember(focusManager, keyboardController) {
        {
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }
}

@Composable
fun rememberDismissKeyboardAction(action: () -> Unit): () -> Unit {
    val dismissKeyboard = rememberDismissKeyboard()
    val currentAction = rememberUpdatedState(action)
    return remember(dismissKeyboard) {
        {
            dismissKeyboard()
            currentAction.value()
        }
    }
}

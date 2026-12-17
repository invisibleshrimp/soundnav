package se.soundnav.app.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import se.soundnav.app.data.local.HapticFeedbackLevel

class SoundnavHapticFeedback(
    private val delegate: HapticFeedback,
    private val level: HapticFeedbackLevel,
) {
    fun perform(type: HapticFeedbackType) {
        when (level) {
            HapticFeedbackLevel.OFF -> Unit
            HapticFeedbackLevel.LIGHT -> delegate.performHapticFeedback(type)
            HapticFeedbackLevel.HEAVY -> delegate.performHapticFeedback(
                when (type) {
                    HapticFeedbackType.TextHandleMove -> HapticFeedbackType.LongPress
                    HapticFeedbackType.LongPress -> HapticFeedbackType.LongPress
                    else -> type
                },
            )
        }
    }
}

val LocalSoundnavHaptics = staticCompositionLocalOf<SoundnavHapticFeedback> {
    error("SoundnavHaptics not provided")
}

@Composable
fun ProvideSoundnavHaptics(
    level: HapticFeedbackLevel,
    content: @Composable () -> Unit,
) {
    val delegate = androidx.compose.ui.platform.LocalHapticFeedback.current
    val haptics = SoundnavHapticFeedback(delegate, level)
    CompositionLocalProvider(LocalSoundnavHaptics provides haptics, content = content)
}

package se.soundnav.app.ui.player

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Usb
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import se.soundnav.app.playback.AudioOutputKind

internal val BluetoothOutputColor = Color(0xFF2196F3)
internal val CastOutputColor = Color(0xFF4285F4)

internal fun AudioOutputKind.isExternal(): Boolean {
    return this != AudioOutputKind.PHONE && this != AudioOutputKind.SPEAKER
}

internal fun AudioOutputKind.displayTint(
    lightContent: Boolean = true,
    isCastConnected: Boolean = false,
): Color {
    if (isCastConnected) return CastOutputColor
    return when {
        this == AudioOutputKind.BLUETOOTH -> BluetoothOutputColor
        isExternal() -> if (lightContent) {
            Color.White.copy(alpha = 0.6f)
        } else {
            Color.Black.copy(alpha = 0.55f)
        }
        else -> if (lightContent) Color.White else Color(0xFF1A181C)
    }
}

internal fun AudioOutputKind.displayIcon(isCastConnected: Boolean = false): ImageVector {
    if (isCastConnected) return Icons.Default.CastConnected
    return if (isExternal()) {
        externalAudioOutputIcon()
    } else {
        Icons.Default.Speaker
    }
}

internal fun audioOutputDisplayLabel(
    kind: AudioOutputKind,
    deviceLabel: String,
    localDeviceLabel: String,
    isCastConnected: Boolean = false,
    castDeviceName: String? = null,
): String {
    if (isCastConnected) {
        return castDeviceName?.takeIf { it.isNotBlank() } ?: "Chromecast"
    }
    return if (kind.isExternal()) deviceLabel else localDeviceLabel
}

private fun AudioOutputKind.externalAudioOutputIcon(): ImageVector {
    return when (this) {
        AudioOutputKind.BLUETOOTH -> Icons.Default.Bluetooth
        AudioOutputKind.HEADPHONES -> Icons.Default.Headphones
        AudioOutputKind.USB -> Icons.Default.Usb
        AudioOutputKind.OTHER -> Icons.Default.Speaker
        AudioOutputKind.PHONE,
        AudioOutputKind.SPEAKER,
        -> Icons.Default.Headphones
    }
}

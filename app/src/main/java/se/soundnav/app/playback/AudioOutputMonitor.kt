package se.soundnav.app.playback

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaRouter
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AudioOutputInfo(
    val label: String = "This phone",
    val kind: AudioOutputKind = AudioOutputKind.PHONE,
)

enum class AudioOutputKind {
    PHONE,
    SPEAKER,
    BLUETOOTH,
    HEADPHONES,
    USB,
    OTHER,
}

/**
 * Tracks the current media audio route (phone speaker, Bluetooth headset, wired, etc.).
 */
class AudioOutputMonitor(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager =
        appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val mediaRouter =
        appContext.getSystemService(Context.MEDIA_ROUTER_SERVICE) as MediaRouter
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _output = MutableStateFlow(resolve())
    val output: StateFlow<AudioOutputInfo> = _output.asStateFlow()

    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
            refresh()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
            refresh()
        }
    }

    private val routeCallback = object : MediaRouter.SimpleCallback() {
        override fun onRouteSelected(
            router: MediaRouter?,
            type: Int,
            info: MediaRouter.RouteInfo?,
        ) {
            refresh()
        }

        override fun onRouteChanged(router: MediaRouter?, info: MediaRouter.RouteInfo?) {
            refresh()
        }

        override fun onRouteUnselected(
            router: MediaRouter?,
            type: Int,
            info: MediaRouter.RouteInfo?,
        ) {
            refresh()
        }
    }

    fun start() {
        audioManager.registerAudioDeviceCallback(deviceCallback, mainHandler)
        mediaRouter.addCallback(
            MediaRouter.ROUTE_TYPE_LIVE_AUDIO,
            routeCallback,
            MediaRouter.CALLBACK_FLAG_UNFILTERED_EVENTS,
        )
        refresh()
    }

    fun stop() {
        runCatching { audioManager.unregisterAudioDeviceCallback(deviceCallback) }
        runCatching { mediaRouter.removeCallback(routeCallback) }
    }

    fun refresh() {
        _output.value = resolve()
    }

    private fun resolve(): AudioOutputInfo {
        val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList()
        val route = mediaRouter.getSelectedRoute(MediaRouter.ROUTE_TYPE_LIVE_AUDIO)
        val routeName = route.name?.toString()?.trim().orEmpty()
        val isDefaultRoute = route == mediaRouter.defaultRoute

        // Selected non-default route (Bluetooth, cast-like sinks, etc.)
        if (!isDefaultRoute && routeName.isNotBlank()) {
            val matched = matchDeviceToRoute(outputs, routeName)
            if (matched != null) return infoForDevice(matched)
            return AudioOutputInfo(
                label = routeName,
                kind = kindFromRouteName(routeName),
            )
        }

        // Wired / USB are usually exclusive even when the router still reports default.
        EXTERNAL_EXCLUSIVE_TYPES.forEach { type ->
            outputs.firstOrNull { it.type == type }?.let { return infoForDevice(it) }
        }

        outputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
            ?.let { return infoForDevice(it) }

        if (routeName.isNotBlank()) {
            return AudioOutputInfo(label = routeName, kind = AudioOutputKind.PHONE)
        }

        return AudioOutputInfo(label = "This phone", kind = AudioOutputKind.PHONE)
    }

    private fun matchDeviceToRoute(
        outputs: List<AudioDeviceInfo>,
        routeName: String,
    ): AudioDeviceInfo? {
        val lower = routeName.lowercase()
        val byProduct = outputs.firstOrNull { device ->
            val product = device.productName?.toString()?.trim().orEmpty()
            product.isNotBlank() && (
                product.equals(routeName, ignoreCase = true) ||
                    lower.contains(product.lowercase()) ||
                    product.lowercase().contains(lower)
                )
        }
        if (byProduct != null) return byProduct

        return when {
            kindFromRouteName(routeName) == AudioOutputKind.BLUETOOTH ->
                outputs.firstOrNull { it.type in BLUETOOTH_TYPES }
            kindFromRouteName(routeName) == AudioOutputKind.HEADPHONES ->
                outputs.firstOrNull { it.type in WIRED_TYPES }
            kindFromRouteName(routeName) == AudioOutputKind.USB ->
                outputs.firstOrNull { it.type in USB_TYPES }
            else -> null
        }
    }

    private fun infoForDevice(device: AudioDeviceInfo): AudioOutputInfo {
        val product = device.productName?.toString()?.trim().orEmpty()
        return when (device.type) {
            in BLUETOOTH_TYPES -> AudioOutputInfo(
                label = product.ifBlank { "Bluetooth" },
                kind = AudioOutputKind.BLUETOOTH,
            )

            in WIRED_TYPES -> AudioOutputInfo(
                label = product.ifBlank { "Headphones" },
                kind = AudioOutputKind.HEADPHONES,
            )

            in USB_TYPES -> AudioOutputInfo(
                label = product.ifBlank { "USB audio" },
                kind = AudioOutputKind.USB,
            )

            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> AudioOutputInfo(
                label = "Phone speaker",
                kind = AudioOutputKind.SPEAKER,
            )

            AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> AudioOutputInfo(
                label = "This phone",
                kind = AudioOutputKind.PHONE,
            )

            AudioDeviceInfo.TYPE_HDMI,
            AudioDeviceInfo.TYPE_HDMI_ARC,
            -> AudioOutputInfo(
                label = product.ifBlank { "HDMI" },
                kind = AudioOutputKind.OTHER,
            )

            else -> AudioOutputInfo(
                label = product.ifBlank { "This phone" },
                kind = AudioOutputKind.OTHER,
            )
        }
    }

    private fun kindFromRouteName(name: String): AudioOutputKind {
        val lower = name.lowercase()
        return when {
            "bluetooth" in lower || "buds" in lower || "airpods" in lower ->
                AudioOutputKind.BLUETOOTH
            "headphone" in lower || "headset" in lower || "wired" in lower ->
                AudioOutputKind.HEADPHONES
            "speaker" in lower -> AudioOutputKind.SPEAKER
            "usb" in lower -> AudioOutputKind.USB
            else -> AudioOutputKind.OTHER
        }
    }

    private companion object {
        val BLUETOOTH_TYPES = setOf(
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_BLE_SPEAKER,
            AudioDeviceInfo.TYPE_HEARING_AID,
        )
        val WIRED_TYPES = setOf(
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
        )
        val USB_TYPES = setOf(
            AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_USB_DEVICE,
            AudioDeviceInfo.TYPE_USB_ACCESSORY,
        )
        val EXTERNAL_EXCLUSIVE_TYPES =
            WIRED_TYPES + USB_TYPES + setOf(
                AudioDeviceInfo.TYPE_HDMI,
                AudioDeviceInfo.TYPE_HDMI_ARC,
                AudioDeviceInfo.TYPE_LINE_ANALOG,
                AudioDeviceInfo.TYPE_LINE_DIGITAL,
            )
    }
}

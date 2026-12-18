package se.soundnav.app.ui.main

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import se.soundnav.app.data.local.MotionIntensityLevel

internal class SoundnavMotionScale : MotionDurationScale {
    val systemScale = mutableFloatStateOf(1f)
    var intensity by mutableStateOf(MotionIntensityLevel.NORMAL)

    override val scaleFactor: Float
        get() = if (intensity == MotionIntensityLevel.OFF) 0f else systemScale.floatValue
}

@OptIn(ExperimentalComposeUiApi::class)
internal fun ComponentActivity.setSoundnavContent(
    motionScale: SoundnavMotionScale,
    content: @Composable () -> Unit,
) {
    val resolver = contentResolver
    val setting = Settings.Global.ANIMATOR_DURATION_SCALE
    fun updateScale() {
        motionScale.systemScale.floatValue = Settings.Global.getFloat(resolver, setting, 1f)
            .takeIf { it.isFinite() && it >= 0f } ?: 1f
    }
    updateScale()
    val view = ComposeView(this)
    view.setParentCompositionContext(
        view.createLifecycleAwareWindowRecomposer(motionScale, lifecycle),
    )
    view.setContent {
        DisposableEffect(Unit) {
            val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) = updateScale()
            }
            resolver.registerContentObserver(Settings.Global.getUriFor(setting), false, observer)
            updateScale()
            onDispose { resolver.unregisterContentObserver(observer) }
        }
        content()
    }
    setContentView(view)
}

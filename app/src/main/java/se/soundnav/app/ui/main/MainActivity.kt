package se.soundnav.app.ui.main

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.util.Log
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import java.time.LocalTime
import se.soundnav.app.R
import se.soundnav.app.SoundnavApplication
import se.soundnav.app.ui.onboarding.OnboardingScreen
import se.soundnav.app.playback.PlaybackCommands
import se.soundnav.app.data.local.MotionIntensityLevel
import se.soundnav.app.data.local.ScreenOrientationLock
import se.soundnav.app.ui.common.ProvideSoundnavHaptics
import se.soundnav.app.ui.theme.SoundnavTheme

class MainActivity : AppCompatActivity() {

    private var appearanceMinute by mutableIntStateOf(localMinuteOfDay())
    private val appearanceClockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            appearanceMinute = localMinuteOfDay()
        }
    }

    override fun onStart() {
        super.onStart()
        ContextCompat.registerReceiver(
            this,
            appearanceClockReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_TIME_TICK)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        appearanceMinute = localMinuteOfDay()
    }

    override fun onStop() {
        unregisterReceiver(appearanceClockReceiver)
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        notifyPlaybackOfPhoneInteraction()
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        notifyPlaybackOfPhoneInteraction()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val startupError = runCatching {
            (application as SoundnavApplication).container
        }.exceptionOrNull()

        if (startupError != null) {
            Log.e(TAG, "Startup failed", startupError)
            setContent {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.error_startup_failed),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
            return
        }

        val container = (application as SoundnavApplication).container
        applyOrientationLock(container)
        // Activity-scoped Cast warmup as recommended by the Cast SDK.
        se.soundnav.app.playback.SoundnavCast.warmUp(this)

        val motionScale = SoundnavMotionScale().apply {
            intensity = container.appPreferenceStore.getMotionIntensityLevel()
        }
        setSoundnavContent(motionScale) {
            val preferences = container.appPreferenceStore
            val appearance by preferences.appearanceOptions.collectAsState()
            val schedule by preferences.appearanceProfileSchedule.collectAsState()
            val profileRevision by preferences.appearanceProfileRevision.collectAsState()
            val scheduledProfileName = schedule.activeProfileAt(appearanceMinute)
            // A manual shuffle takes precedence for the current scheduled window.
            var shuffledDuringSchedule by remember(schedule, scheduledProfileName) { mutableStateOf(false) }
            val effectiveProfileName = scheduledProfileName.takeUnless { shuffledDuringSchedule }
            val scheduledAppearance = remember(preferences, effectiveProfileName, profileRevision) {
                effectiveProfileName?.let(preferences::scheduledAppearance)
            }
            var accentColor by remember {
                mutableStateOf(container.appPreferenceStore.getAccentColor())
            }
            var onAccentColor by remember {
                mutableStateOf(container.appPreferenceStore.getOnAccentColor())
            }
            var themeMode by remember {
                mutableStateOf(container.appPreferenceStore.getThemeMode())
            }
            var hapticLevel by remember {
                mutableStateOf(container.appPreferenceStore.getHapticFeedbackLevel())
            }
            var bottomNavOpacityLevel by remember {
                mutableStateOf(container.appPreferenceStore.getBottomNavOpacityLevel())
            }
            var bottomNavSelectionStyle by remember {
                mutableStateOf(container.appPreferenceStore.getBottomNavSelectionStyle())
            }
            var artworkTreatment by remember {
                mutableStateOf(container.appPreferenceStore.getArtworkTreatment())
            }
            var nowPlayingIndicatorStyle by remember {
                mutableStateOf(container.appPreferenceStore.getNowPlayingIndicatorStyle())
            }
            var libraryDensityLevel by remember {
                mutableStateOf(container.appPreferenceStore.getLibraryDensityLevel())
            }
            var motionIntensityLevel by remember {
                mutableStateOf(container.appPreferenceStore.getMotionIntensityLevel())
            }
            var coverCornerStyle by remember {
                mutableStateOf(container.appPreferenceStore.getCoverCornerStyle())
            }
            var fullPlayerLook by remember {
                mutableStateOf(container.appPreferenceStore.getFullPlayerLookPreset())
            }
            var miniPlayerColorMode by remember {
                mutableStateOf(container.appPreferenceStore.getMiniPlayerColorMode())
            }
            var miniPlayerSolidColor by remember {
                mutableStateOf(container.appPreferenceStore.getMiniPlayerSolidColor())
            }
            var miniPlayerPlayButtonStyle by remember {
                mutableStateOf(container.appPreferenceStore.getMiniPlayerPlayButtonStyle())
            }
            var fullPlayerColorMode by remember {
                mutableStateOf(container.appPreferenceStore.getFullPlayerColorMode())
            }
            var fullPlayerSolidColor by remember {
                mutableStateOf(container.appPreferenceStore.getFullPlayerSolidColor())
            }
            var statsChartTheme by remember {
                mutableStateOf(container.appPreferenceStore.getStatsChartTheme())
            }
            var matchAccentToCover by remember {
                mutableStateOf(container.appPreferenceStore.isMatchAccentToCoverEnabled())
            }
            var coverAccentOverride by remember { mutableStateOf<Color?>(null) }
            val useCoverAccent = scheduledAppearance?.matchAccentToCover ?: matchAccentToCover
            val effectiveCoverAccent = if (useCoverAccent) coverAccentOverride else null
            val effectiveMotion = scheduledAppearance?.motionIntensity ?: motionIntensityLevel
            val animationsEnabled = effectiveMotion != MotionIntensityLevel.OFF &&
                motionScale.systemScale.floatValue > 0f
            var homeStatusBackdrop by remember { mutableStateOf(false) }
            SideEffect { motionScale.intensity = effectiveMotion }
            SoundnavTheme(
                appearance = scheduledAppearance?.options ?: appearance,
                drawHomeBehindStatusBar = homeStatusBackdrop,
                animationsEnabled = animationsEnabled,
                accentColor = scheduledAppearance?.accentColor ?: accentColor,
                onAccentColor = scheduledAppearance?.onAccentColor ?: onAccentColor,
                themeMode = scheduledAppearance?.themeMode ?: themeMode,
                bottomNavOpacity = scheduledAppearance?.bottomNavOpacity?.alpha ?: bottomNavOpacityLevel.alpha,
                libraryDensity = scheduledAppearance?.libraryDensity ?: libraryDensityLevel,
                motionIntensity = effectiveMotion,
                coverCornerStyle = scheduledAppearance?.coverCornerStyle ?: coverCornerStyle,
                bottomNavSelectionStyle = scheduledAppearance?.bottomNavSelectionStyle ?: bottomNavSelectionStyle,
                artworkTreatment = scheduledAppearance?.artworkTreatment ?: artworkTreatment,
                nowPlayingIndicatorStyle = scheduledAppearance?.nowPlayingIndicatorStyle ?: nowPlayingIndicatorStyle,
                fullPlayerLook = scheduledAppearance?.fullPlayerLook ?: fullPlayerLook,
                statsChartTheme = scheduledAppearance?.statsChartTheme ?: statsChartTheme,
                miniPlayerColorMode = scheduledAppearance?.miniPlayerColorMode ?: miniPlayerColorMode,
                miniPlayerSolidColor = scheduledAppearance?.miniPlayerSolidColor ?: miniPlayerSolidColor,
                miniPlayerPlayButtonStyle = scheduledAppearance?.miniPlayerPlayButtonStyle ?: miniPlayerPlayButtonStyle,
                fullPlayerColorMode = scheduledAppearance?.fullPlayerColorMode ?: fullPlayerColorMode,
                fullPlayerSolidColor = scheduledAppearance?.fullPlayerSolidColor ?: fullPlayerSolidColor,
                coverAccentOverride = effectiveCoverAccent,
            ) {
                ProvideSoundnavHaptics(level = hapticLevel) {
                var showMain by rememberSaveable {
                    mutableStateOf(container.credentialsStore.hasCompletedOnboarding())
                }

                if (showMain) {
                    MainScreen(
                        container = container,
                        context = this@MainActivity,
                        scheduledAppearance = scheduledAppearance,
                        scheduledProfileName = effectiveProfileName?.takeIf { scheduledAppearance != null },
                        onAppearanceRandomized = { shuffledDuringSchedule = scheduledProfileName != null },
                        onAccentColorChanged = { accentColor = it },
                        onOnAccentColorChanged = { onAccentColor = it },
                        onThemeModeChanged = { themeMode = it },
                        onHapticLevelChanged = { hapticLevel = it },
                        onBottomNavOpacityChanged = { level ->
                            bottomNavOpacityLevel = level
                        },
                        onBottomNavSelectionStyleChanged = { style ->
                            bottomNavSelectionStyle = style
                        },
                        onArtworkTreatmentChanged = { treatment ->
                            artworkTreatment = treatment
                        },
                        onNowPlayingIndicatorStyleChanged = { style ->
                            nowPlayingIndicatorStyle = style
                        },
                        onLibraryDensityChanged = { level ->
                            libraryDensityLevel = level
                        },
                        onMotionIntensityChanged = { level ->
                            motionIntensityLevel = level
                        },
                        onCoverCornerStyleChanged = { style ->
                            coverCornerStyle = style
                        },
                        onFullPlayerLookChanged = { preset ->
                            fullPlayerLook = preset
                        },
                        onMiniPlayerColorModeChanged = { mode ->
                            miniPlayerColorMode = mode
                        },
                        onMiniPlayerSolidColorChanged = { color ->
                            miniPlayerSolidColor = color
                        },
                        onMiniPlayerPlayButtonStyleChanged = { style ->
                            miniPlayerPlayButtonStyle = style
                        },
                        onFullPlayerColorModeChanged = { mode ->
                            fullPlayerColorMode = mode
                        },
                        onFullPlayerSolidColorChanged = { color ->
                            fullPlayerSolidColor = color
                        },
                        onStatsChartThemeChanged = { theme ->
                            statsChartTheme = theme
                        },
                        onMatchAccentToCoverChanged = { enabled -> matchAccentToCover = enabled },
                        onCoverAccentOverrideChanged = { color ->
                            coverAccentOverride = color
                        },
                        onOrientationLockChanged = { applyOrientationLock(container) },
                        onHomeStatusBackdropChanged = { homeStatusBackdrop = it },
                    )
                } else {
                    OnboardingScreen(
                        container = container,
                        onConnected = { showMain = true },
                    )
                }
                }
            }
        }
    }

    private fun applyOrientationLock(container: se.soundnav.app.AppContainer) {
        requestedOrientation = when (container.appPreferenceStore.getScreenOrientationLock()) {
            ScreenOrientationLock.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            ScreenOrientationLock.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            ScreenOrientationLock.SYSTEM -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    private companion object {
        const val TAG = "MainActivity"

        fun localMinuteOfDay(): Int = LocalTime.now().let { it.hour * 60 + it.minute }
    }

    private fun notifyPlaybackOfPhoneInteraction() {
        startService(PlaybackCommands.phoneInteractionIntent(this))
    }
}

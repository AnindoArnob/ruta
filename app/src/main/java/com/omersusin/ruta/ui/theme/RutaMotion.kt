package com.omersusin.ruta.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * The seven approved motions. One easing curve, all interruptible.
 * Durations live here so a screen or component cannot invent its own.
 */
object RutaMotion {
    val Ease = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    const val PressDownMs = 90
    const val PressUpMs = 160
    const val PressScale = 0.97f

    const val SwitchMs = 160
    const val SwitchThumbTravelDp = 22

    const val ScreenInMs = 220
    const val ScreenOutMs = 160
    const val ScreenRiseDp = 8

    const val RouteMs = 320
    const val StampMs = 120
    const val ChartMs = 240

    const val TickMs = 120
    const val TickIntervalMs = 1000
    const val TickRiseDp = 2

    const val LiveDotMs = 2400
    const val LiveDotMinAlpha = 0.55f
}

/**
 * System animator scale 0 means reduced motion. Read once per composition;
 * a change while the app is open is rare and the next recreation picks it up.
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }
}

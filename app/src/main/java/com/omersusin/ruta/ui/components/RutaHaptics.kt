package com.omersusin.ruta.ui.components

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/** Three haptic patterns, no UI sounds. */
enum class RutaHaptic {
    /** Start, pause, switch, tab change. */
    Light,

    /** Goal reached, auto pause, record start. */
    Double,

    /** Finish and save. */
    Heavy,
}

object RutaHaptics {
    fun play(view: View, haptic: RutaHaptic) {
        when (haptic) {
            RutaHaptic.Light -> view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            RutaHaptic.Double -> {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                view.postDelayed(
                    { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) },
                    90L,
                )
            }
            RutaHaptic.Heavy ->
                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }
}

@Composable
fun rememberRutaHaptics(): (RutaHaptic) -> Unit {
    val view = LocalView.current
    return remember(view) {
        { haptic -> RutaHaptics.play(view, haptic) }
    }
}

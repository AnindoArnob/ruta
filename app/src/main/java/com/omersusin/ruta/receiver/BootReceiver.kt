package com.omersusin.ruta.receiver

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.omersusin.ruta.service.StepService

/**
 * Restarts step counting after reboot. Health-type foreground services may
 * be started from BOOT_COMPLETED (research note, Android 17 rules), but
 * only while ACTIVITY_RECOGNITION is granted — the health FGS type requires
 * it. Without the permission we stay off; opening the app re-requests it.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACTIVITY_RECOGNITION,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return
        try {
            StepService.start(context)
        } catch (e: RuntimeException) {
            // TODO(boot): FGS-from-background races across OEMs; never crash
            // the receiver. Opening the app restarts counting as fallback.
        }
    }
}

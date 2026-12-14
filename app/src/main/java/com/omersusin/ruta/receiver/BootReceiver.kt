package com.omersusin.ruta.receiver

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.omersusin.ruta.RutaApp
import com.omersusin.ruta.service.StepService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Restarts step counting after reboot. Health-type foreground services may
 * be started from BOOT_COMPLETED (research note, Android 17 rules), but
 * only while ACTIVITY_RECOGNITION is granted and tracking is enabled in
 * Settings. The settings read happens async via goAsync so the receiver
 * decides correctly instead of start-then-self-stop.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val activityGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACTIVITY_RECOGNITION,
        ) == PackageManager.PERMISSION_GRANTED
        if (!activityGranted) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = (context.applicationContext as RutaApp).container
                    .settingsRepository.settings.first()
                if (settings.trackingEnabled) StepService.start(context)
                if (settings.hourlyReminderEnabled) {
                    com.omersusin.ruta.service.HourlyReminderScheduler.schedule(context)
                }
            } catch (e: Exception) {
                // Device protection state unknown; opening the app retries.
            } finally {
                pendingResult.finish()
            }
        }
    }
}

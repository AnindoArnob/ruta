package com.omersusin.ruta.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.omersusin.ruta.RutaApp
import java.time.LocalDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Always-on step counting from the hardware TYPE_STEP_COUNTER sensor.
 *
 * One service, two jobs (project decision): in daily mode it runs with the
 * `health` foreground-service type only and counts steps without GPS;
 * during an active workout the same service will additionally switch to
 * `health|location` (TODO(workout)) — one silent notification either way.
 *
 * Battery: the step-counter sensor is low-power and batching-friendly;
 * GPS is never touched here.
 */
class StepService : Service(), SensorEventListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var sensorManager: SensorManager

    override fun onCreate() {
        super.onCreate()
        startForegroundCompat()
        sensorManager = getSystemService(SensorManager::class.java)
        val stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        if (stepSensor == null) {
            // TODO(ui): devices without the sensor must be told clearly in
            // the app; for now just stop quietly instead of crashing.
            stopSelf()
            return
        }
        sensorManager.registerListener(this, stepSensor, SensorManager.SENSOR_DELAY_NORMAL)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // START_STICKY: OEM battery savers may kill us; come back if recreated.
        return START_STICKY
    }

    override fun onDestroy() {
        sensorManager.unregisterListener(this)
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_STEP_COUNTER) return
        val rawValue = event.values.firstOrNull()?.toLong() ?: return
        val repository = (application as RutaApp).container.stepRepository
        val now = LocalDateTime.now()
        scope.launch {
            repository.recordSensorReading(
                rawValue = rawValue,
                epochDay = now.toLocalDate().toEpochDay(),
                hourOfDay = now.hour,
                nowMillis = System.currentTimeMillis(),
            )
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun startForegroundCompat() {
        val channelId = CHANNEL_ID
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(channelId, "Adım sayımı", NotificationManager.IMPORTANCE_LOW),
        )
        val notification: Notification = NotificationCompat.Builder(this, channelId)
            // TODO(icon): replace the placeholder icon with the Ruta app icon.
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Ruta adım sayıyor")
            .setContentText("Bugünkü adımlar arka planda sayılıyor")
            .setOngoing(true)
            .setSilent(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH,
            )
        } else {
            @Suppress("DEPRECATION")
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        private const val CHANNEL_ID = "step-tracking"
        private const val NOTIFICATION_ID = 1001

        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, StepService::class.java),
            )
        }
    }
}

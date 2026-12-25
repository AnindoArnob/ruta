package com.omersusin.ruta.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.omersusin.ruta.EXTRA_AUTO_START_WORKOUT
import com.omersusin.ruta.AutoStartActivity
import com.omersusin.ruta.R
import com.omersusin.ruta.RutaApp
import com.omersusin.ruta.data.AutoResumeDetector
import com.omersusin.ruta.data.GeoMath
import com.omersusin.ruta.data.StationaryTracker
import com.omersusin.ruta.data.StepDeltaCalculator
import com.omersusin.ruta.ui.widget.RutaWidgetUpdater
import java.net.HttpURLConnection
import java.net.URL
import java.text.NumberFormat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.ArrayDeque
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONObject

/** Live workout snapshot shared with the UI (same process). */
data class LiveWorkoutState(
    val workoutId: Long? = null,
    val isRecording: Boolean = false,
    val isPaused: Boolean = false,
    val distanceMeters: Double = 0.0,
    /** Wall time minus manual pauses (compat alias of [totalSeconds]). */
    val elapsedSeconds: Long = 0L,
    val totalSeconds: Long = 0L,
    /** [totalSeconds] minus auto-detected breaks (when auto-pause is on). */
    val movingSeconds: Long = 0L,
    val steps: Long = 0L,
    /** Last accepted fix accuracy in metres, for the live GPS tag. */
    val accuracyMeters: Float? = null,
    val temperatureC: Float? = null,
    val humidityPercent: Int? = null,
    /** Intent mode of the current workout (walk/dog/indoor/wheelchair). */
    val mode: String = "walk",
)

/**
 * Always-on step counting from the hardware TYPE_STEP_COUNTER sensor.
 *
 * One service, two modes (project decision): daily mode runs the `health`
 * foreground-service type and never touches GPS; workout mode promotes the
 * same service to `health|location`, records GPS points above a 25 m
 * accuracy bar, and demotes back on finish. One silent notification either
 * way. Pause freezes the workout clock and location recording — daily
 * step counting keeps running underneath.
 */
class StepService : Service(), SensorEventListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Sensor readings must be applied in arrival order (baseline/delta math
    // assumes monotonic raw values); a single-thread scope guarantees it.
    private val sensorScope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    private val handler = Handler(Looper.getMainLooper())

    private lateinit var sensorManager: SensorManager
    private var locationManager: LocationManager? = null

    // Workout recording state (service-process only; UI reads liveState).
    private val stateLock = Any()
    private val workoutGeneration = java.util.concurrent.atomic.AtomicLong(0L)
    @Volatile private var recordingWorkoutId: Long? = null
    @Volatile private var workoutMode: String = "walk"
    @Volatile private var workoutStartedAtMillis: Long = 0L
    @Volatile private var accumulatedPausedMillis: Long = 0L
    @Volatile private var pausedAtMillis: Long = 0L
    @Volatile private var workoutDistanceMeters: Double = 0.0
    @Volatile private var workoutSteps: Long = 0L
    private var routeSeq: Int = 0
    private var lastAcceptedPointAtMillis: Long = 0L
    private var lastGpsFixTimeMillis: Long = 0L
    private var lastLatitude: Double? = null
    private var lastLongitude: Double? = null

    // Break detection (Pacer-style): sustained stop opens a marker,
    // moving again closes it. Manual pause opens/closes it too.
    private val stationaryTracker = StationaryTracker()
    @Volatile private var lastAccuracyMeters: Float? = null
    private var lastFixLatitude: Double? = null
    private var lastFixLongitude: Double? = null
    private var lastFixTimeMillis: Long = 0L
    @Volatile private var openBreakId: Long? = null
    @Volatile private var breakDropInFlight: Boolean = false

    // Auto-resume after manual pause: while paused we keep listening and
    // resume recording once the user is clearly moving away again.
    private val autoResumeDetector = AutoResumeDetector()
    private var pauseAnchorLatitude: Double? = null
    private var pauseAnchorLongitude: Double? = null

    // Moving-time accounting: auto-detected breaks (not manual pauses,
    // which the paused accumulator already excludes).
    @Volatile private var autoBreakClosedMillis: Long = 0L
    @Volatile private var openAutoBreakStartedAtMillis: Long? = null

    // Live settings cache (updated from the settings flow in onCreate).
    @Volatile private var autoPauseEnabled: Boolean = true
    @Volatile private var voiceCuesEnabled: Boolean = false
    @Volatile private var smartDetectEnabled: Boolean = false
    @Volatile private var autoRecordEnabled: Boolean = false
    @Volatile private var autoRecordDelayMinutes: Int = 1
    @Volatile private var useKm: Boolean = true
    /** When cadence first crossed the walk threshold in this bout. */
    private var sustainedWalkSinceMillis: Long = 0L

    // Voice cues (TextToSpeech, on-device) and smart-walk detection window.
    private var tts: TextToSpeech? = null
    @Volatile private var ttsReady: Boolean = false
    private var lastAnnouncedKm: Int = 0
    private val stepWindow = ArrayDeque<Pair<Long, Long>>()
    private var lastDetectPromptAtMillis: Long = 0L

    // Notification & widget live counters (throttled + screen-on gated).
    private lateinit var notificationManager: NotificationManager
    private lateinit var powerManager: PowerManager
    private var stepSensor: Sensor? = null
    private var currentStepBatchUs: Int = -1
    private var cachedLocale: Locale? = null
    private var cachedNumberFormat: NumberFormat? = null
    @Volatile private var todayStepsForNotification: Long = 0L
    @Volatile private var todayNotifEpochDay: Long = 0L
    @Volatile private var notifSeeded: Boolean = false
    @Volatile private var lastNotifUpdateAtMillis: Long = 0L
    @Volatile private var lastWidgetUpdateAtMillis: Long = 0L
    @Volatile private var notifDirty: Boolean = false
    @Volatile private var widgetDirty: Boolean = false

    // Step-write coalescing (single-threaded on sensorScope).
    @Volatile private var bootCount: Int? = null
    private var lastSeenRawStepValue: Long? = null
    private var lastSeenAtMillis: Long? = null
    private var pendingRawValue: Long? = null
    private var pendingEpochDay: Long = 0L
    private var pendingHourOfDay: Int = 0
    private var pendingAtMillis: Long = 0L
    private var pendingElapsedSinceBootMillis: Long? = null
    private var lastPersistedEpochDay: Long = 0L
    private var lastPersistedHourOfDay: Int = -1
    private var lastStepFlushAtMillis: Long = 0L

    // GPS network fallback state (keeps NETWORK_PROVIDER off while GPS is locked).
    @Volatile private var networkFallbackActive: Boolean = false

    // Weather snapshot for the calorie model (fetched once per workout).
    private var weatherRequested: Boolean = false
    @Volatile private var workoutTemperatureC: Float? = null
    @Volatile private var workoutHumidityPercent: Int? = null
    @Volatile private var workoutWindKph: Float? = null

    private val screenOnReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != Intent.ACTION_SCREEN_ON) return
            val now = System.currentTimeMillis()
            if (notifDirty) {
                notifDirty = false
                lastNotifUpdateAtMillis = now
                postNotificationUpdate(
                    workoutActive = recordingWorkoutId != null,
                    paused = liveState.value.isPaused,
                )
            }
            if (widgetDirty) {
                widgetDirty = false
                lastWidgetUpdateAtMillis = now
                scope.launch { RutaWidgetUpdater.updateAll(applicationContext) }
            }
        }
    }

    private val networkFallbackListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            handleLocationFix(location)
        }

        override fun onProviderEnabled(provider: String) = Unit

        override fun onProviderDisabled(provider: String) = Unit

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
    }

    private val networkFallbackRunnable = Runnable {
        if (recordingWorkoutId == null || workoutMode == "indoor" || liveState.value.isPaused) {
            return@Runnable
        }
        val now = System.currentTimeMillis()
        if (lastGpsFixTimeMillis > 0L && now - lastGpsFixTimeMillis < NETWORK_FALLBACK_DELAY_MS) {
            return@Runnable
        }
        startNetworkFallback()
    }

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            handleLocationFix(location)
        }

        override fun onProviderEnabled(provider: String) = Unit

        override fun onProviderDisabled(provider: String) = Unit

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
    }

    private fun handleLocationFix(location: Location) {
        val workoutId = recordingWorkoutId ?: return
        if (workoutMode == "indoor") return
        val generation = workoutGeneration.get()
        val atMillis = location.time
        // Reject mock locations so fake GPS cannot fabricate distance/kcal (DT-15).
        val isMockFix = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            location.isMock
        } else {
            @Suppress("DEPRECATION")
            location.isFromMockProvider
        }
        if (isMockFix) return
        // Drop out-of-order fixes across GPS/network providers.
        if (lastAcceptedPointAtMillis > 0L && atMillis <= lastAcceptedPointAtMillis) return
        // Prefer GPS when a recent GPS fix arrived and detach network fallback to save battery.
        if (location.provider == LocationManager.GPS_PROVIDER) {
            lastGpsFixTimeMillis = atMillis
            if (networkFallbackActive) {
                stopNetworkFallback()
            }
            if (!liveState.value.isPaused) {
                scheduleNetworkFallback()
            }
        } else if (lastGpsFixTimeMillis > 0L && atMillis - lastGpsFixTimeMillis < 10_000L) {
            return
        }
        // Research rule: discard fixes worse than 25 m accuracy, unless
        // nothing was accepted for a while (indoors), then tolerate
        // 65 m so distance/route do not freeze completely.
        val maxAccuracy = if (lastAcceptedPointAtMillis > 0L &&
            atMillis - lastAcceptedPointAtMillis > 15_000L
        ) {
            65f
        } else {
            MAX_ACCURACY_METERS
        }
        if (location.accuracy > maxAccuracy) return
        lastAccuracyMeters = location.accuracy
        if (liveState.value.isPaused) {
            handlePausedFix(location, atMillis)
            return
        }
        // Break detection runs on every usable fix, before the
        // sub-metre segment filter below (auto-pause toggle gates it;
        // manual-pause markers are dropped separately).
        val breakEvent = if (autoPauseEnabled) {
            stationaryTracker.onSpeed(computeSpeedMps(location, atMillis), atMillis)
        } else {
            StationaryTracker.Event.None
        }
        when (breakEvent) {
            StationaryTracker.Event.BreakStarted -> {
                dropBreakMarker(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    startedAtMillis = stationaryTracker.stationarySinceMillis ?: atMillis,
                    isAuto = true,
                )
                speak("Break started")
            }
            StationaryTracker.Event.BreakEnded -> {
                closeBreakMarker(atMillis, isAuto = true)
                speak("Walking resumed")
            }
            StationaryTracker.Event.None -> Unit
        }
        lastFixLatitude = location.latitude
        lastFixLongitude = location.longitude
        lastFixTimeMillis = atMillis
        val previousLat = lastLatitude
        val previousLon = lastLongitude
        var segmentMeters = 0.0
        if (previousLat != null && previousLon != null) {
            segmentMeters = GeoMath.distanceMeters(
                previousLat,
                previousLon,
                location.latitude,
                location.longitude,
            )
            // Skip sub-metre jitter so the route does not fuzz.
            if (segmentMeters < 1.0) return
            // Reject teleports for ALL positive dt values (previously dt < 1s bypassed
            // this guard). Also cap single-segment jumps to 150 m (DT-15).
            if (lastAcceptedPointAtMillis > 0L) {
                val dtSeconds = ((atMillis - lastAcceptedPointAtMillis) / 1000.0).coerceAtLeast(0.5)
                if (segmentMeters > MAX_SEGMENT_METERS || segmentMeters / dtSeconds > MAX_SPEED_MPS) {
                    return
                }
            }
        }
        lastLatitude = location.latitude
        lastLongitude = location.longitude
        val seqSnapshot = synchronized(stateLock) {
            if (workoutGeneration.get() != generation || recordingWorkoutId != workoutId) return
            workoutDistanceMeters += segmentMeters
            routeSeq += 1
            routeSeq
        }
        lastAcceptedPointAtMillis = atMillis
        val repository = (application as RutaApp).container.workoutRepository
        scope.launch {
            repository.addRoutePoint(
                workoutId = workoutId,
                seq = seqSnapshot,
                latitude = location.latitude,
                longitude = location.longitude,
                recordedAtMillis = location.time,
                accuracyMeters = location.accuracy,
            )
        }
        if (!weatherRequested) {
            weatherRequested = true
            fetchWeatherAsync(workoutId, generation, location.latitude, location.longitude)
        }
        val kmNow = (workoutDistanceMeters / 1000.0).toInt()
        if (kmNow > lastAnnouncedKm) {
            lastAnnouncedKm = kmNow
            val secs = if (autoPauseEnabled) {
                movingSecondsNow(atMillis)
            } else {
                elapsedSecondsNow(atMillis)
            }
            if (useKm) {
                speak("$kmNow kilometers. Time ${spokenDuration(secs)}.")
            } else {
                val miles = String.format(Locale.US, "%.1f", kmNow * 0.621371)
                speak("$miles miles. Time ${spokenDuration(secs)}.")
            }
        }
        publishLiveState()
        maybeUpdateNotification()
    }

    private var lastCheckpointAtMillis: Long = 0L
    private var hasStepSensor: Boolean = false

    private val elapsedTicker = object : Runnable {
        override fun run() {
            if (recordingWorkoutId != null && !liveState.value.isPaused) {
                publishLiveState()
                maybeCheckpointWorkout()
                handler.postDelayed(this, 1000L)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(NotificationManager::class.java)
        powerManager = getSystemService(PowerManager::class.java)
        bootCount = runCatching {
            Settings.Global.getInt(contentResolver, Settings.Global.BOOT_COUNT, -1)
                .takeIf { it >= 0 }
        }.getOrNull()
        notificationManager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Step counting", NotificationManager.IMPORTANCE_LOW),
        )
        startForegroundCompat(workoutActive = false)
        sensorManager = getSystemService(SensorManager::class.java)
        stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        hasStepSensor = stepSensor != null
        registerStepSensor(workoutActive = false)
        ContextCompat.registerReceiver(
            this,
            screenOnReceiver,
            IntentFilter(Intent.ACTION_SCREEN_ON),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        // Live settings cache + tracking gate: if counting is paused in
        // Settings, this service (e.g. started from BOOT_COMPLETED) stops
        // itself. A workout in progress is never interrupted by the gate.
        scope.launch {
            (application as RutaApp).container.settingsRepository.settings.collect { s ->
                val prevSmartDetect = smartDetectEnabled
                autoPauseEnabled = s.autoPauseEnabled
                voiceCuesEnabled = s.voiceCuesEnabled
                smartDetectEnabled = s.smartWalkDetectEnabled
                autoRecordEnabled = s.autoRecordEnabled
                autoRecordDelayMinutes = s.autoRecordDelayMinutes
                useKm = s.useKm
                if (voiceCuesEnabled && recordingWorkoutId != null) {
                    ensureTextToSpeech()
                } else if (!voiceCuesEnabled) {
                    shutdownTextToSpeech()
                }
                if (prevSmartDetect != smartDetectEnabled && recordingWorkoutId == null) {
                    registerStepSensor(workoutActive = false)
                }
                if (!s.trackingEnabled && recordingWorkoutId == null) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        }
        scheduleMidnightReset()
        scope.launch {
            val today = LocalDateTime.now().toLocalDate().toEpochDay()
            val stored = (application as RutaApp).container.stepRepository
                .observeTodaySteps(today).first()
            synchronized(stateLock) {
                if (!notifSeeded) {
                    todayNotifEpochDay = today
                    todayStepsForNotification = stored
                    notifSeeded = true
                }
            }
        }
    }

    private fun registerStepSensor(workoutActive: Boolean) {
        val sensor = stepSensor ?: return
        val desiredBatchUs = when {
            workoutActive -> 0
            smartDetectEnabled -> IDLE_SMART_DETECT_BATCH_US
            else -> IDLE_BATCH_US
        }
        if (desiredBatchUs == currentStepBatchUs) return
        sensorManager.unregisterListener(this, sensor)
        sensorManager.registerListener(
            this,
            sensor,
            SensorManager.SENSOR_DELAY_NORMAL,
            desiredBatchUs,
        )
        currentStepBatchUs = desiredBatchUs
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_WORKOUT -> startWorkoutRecording(intent)
            ACTION_PAUSE_WORKOUT -> pauseWorkoutRecording()
            ACTION_RESUME_WORKOUT -> resumeWorkoutRecording()
            ACTION_STOP_WORKOUT -> {
                // Notification "Finish" lands here too: persist the finish
                // (unless the UI already finished it) before resetting.
                val finishingId = recordingWorkoutId
                if (finishingId != null) {
                    val snapshot = liveState.value
                    val endedAt = System.currentTimeMillis()
                    scope.launch {
                        val repository =
                            (application as RutaApp).container.workoutRepository
                        val existing = repository.observeWorkout(finishingId).first()
                        if (existing?.endedAtMillis == null) {
                            repository.finishWorkout(
                                workoutId = finishingId,
                                endedAtMillis = endedAt,
                                distanceMeters = snapshot.distanceMeters,
                                durationSeconds = snapshot.movingSeconds,
                                totalDurationSeconds = snapshot.totalSeconds,
                                steps = snapshot.steps,
                            )
                        }
                    }
                }
                stopWorkoutRecording()
            }
            ACTION_MIDNIGHT_RESET -> {
                // Roll the day over without waking a sleeping device unnecessarily.
                runCatching { sensorManager.flush(this) }
                flushPendingStepsAsync()
                val today = LocalDate.now().toEpochDay()
                if (today != todayNotifEpochDay) {
                    scope.launch {
                        val stored = (application as RutaApp).container
                            .stepRepository.observeTodaySteps(today).first()
                        synchronized(stateLock) {
                            todayNotifEpochDay = today
                            todayStepsForNotification = stored
                            notifSeeded = true
                        }
                        if (powerManager.isInteractive || recordingWorkoutId != null) {
                            notifDirty = false
                            postNotificationUpdate(
                                workoutActive = recordingWorkoutId != null,
                                paused = liveState.value.isPaused,
                            )
                        } else {
                            notifDirty = true
                        }
                    }
                }
                if (powerManager.isInteractive) {
                    widgetDirty = false
                    scope.launch { RutaWidgetUpdater.updateAll(applicationContext) }
                } else {
                    widgetDirty = true
                }
                scheduleMidnightReset()
            }
            ACTION_STOP_SERVICE -> {
                // Never kill an in-progress workout via the tracking toggle.
                if (recordingWorkoutId == null) {
                    flushPendingStepsAsync()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
            else -> {
                if (!hasStepSensor && recordingWorkoutId == null) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        }
        // START_STICKY: OEM battery savers may kill us; come back if recreated.
        return START_STICKY
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(screenOnReceiver) }
        (getSystemService(ALARM_SERVICE) as AlarmManager).cancel(midnightPendingIntent())
        sensorManager.unregisterListener(this)
        currentStepBatchUs = -1
        stopLocationUpdates()
        handler.removeCallbacks(elapsedTicker)
        shutdownTextToSpeech()
        scope.cancel()
        sensorScope.cancel()
        super.onDestroy()
    }

    private fun midnightPendingIntent(): PendingIntent =
        PendingIntent.getService(
            this,
            MIDNIGHT_REQUEST_CODE,
            Intent(this, StepService::class.java).setAction(ACTION_MIDNIGHT_RESET),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /** Arms the next local midnight reset (non-wakeup RTC so sleeping phones stay asleep). */
    private fun scheduleMidnightReset() {
        val nextMidnight = LocalDateTime.now().toLocalDate().plusDays(1)
            .atStartOfDay(ZoneId.systemDefault())
        (getSystemService(ALARM_SERVICE) as AlarmManager).set(
            AlarmManager.RTC,
            nextMidnight.toInstant().toEpochMilli(),
            midnightPendingIntent(),
        )
    }

    private fun ensureTextToSpeech() {
        if (tts != null) return
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                try {
                    tts?.language = Locale.US
                } catch (e: Exception) {
                    // TTS engine without English still speaks defaults.
                }
            }
        }
    }

    private fun shutdownTextToSpeech() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ttsReady = false
    }

    private fun speak(text: String) {
        if (!voiceCuesEnabled) return
        val engine = tts ?: run {
            ensureTextToSpeech()
            return
        }
        if (!ttsReady) return
        try {
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ruta-cue")
        } catch (e: Exception) {
            // Voice cues are best-effort; never disturb recording.
        }
    }

    private fun spokenDuration(totalSeconds: Long): String {
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return if (minutes > 0) "$minutes min $seconds sec" else "$seconds sec"
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun flushPendingStepsAsync() {
        val repository = (application as RutaApp).container.stepRepository
        sensorScope.launch {
            flushPendingStepsInternal(repository)
        }
    }

    private suspend fun flushPendingStepsInternal(
        repository: com.omersusin.ruta.data.StepRepository,
    ) {
        val raw = pendingRawValue ?: return
        val day = pendingEpochDay
        val hour = pendingHourOfDay
        val atMillis = pendingAtMillis
        val elapsedSinceBoot = pendingElapsedSinceBootMillis
        pendingRawValue = null
        pendingElapsedSinceBootMillis = null
        repository.recordSensorReading(
            rawValue = raw,
            epochDay = day,
            hourOfDay = hour,
            nowMillis = atMillis,
            bootCount = bootCount,
            elapsedSinceBootMillis = elapsedSinceBoot,
        )
        lastPersistedEpochDay = day
        lastPersistedHourOfDay = hour
        lastStepFlushAtMillis = atMillis
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_STEP_COUNTER) return
        val rawValue = event.values.firstOrNull()?.toLong() ?: return
        val repository = (application as RutaApp).container.stepRepository
        val now = LocalDateTime.now()
        val epochDay = now.toLocalDate().toEpochDay()
        val hourOfDay = now.hour
        val nowMillis = System.currentTimeMillis()
        val elapsedSinceBoot = SystemClock.elapsedRealtime()
        val currentBoot = bootCount
        sensorScope.launch {
            val delta: Long
            val seen = lastSeenRawStepValue
            if (seen == null) {
                // First event in this process: reconcile directly against Room baseline.
                val result = repository.recordSensorReading(
                    rawValue = rawValue,
                    epochDay = epochDay,
                    hourOfDay = hourOfDay,
                    nowMillis = nowMillis,
                    bootCount = currentBoot,
                    elapsedSinceBootMillis = elapsedSinceBoot,
                )
                delta = result.delta
                lastSeenRawStepValue = result.nextRawValue
                lastSeenAtMillis = nowMillis
                pendingRawValue = null
                pendingElapsedSinceBootMillis = null
                lastPersistedEpochDay = epochDay
                lastPersistedHourOfDay = hourOfDay
                lastStepFlushAtMillis = nowMillis
            } else {
                // Flush any buffered reading from an earlier hour/day before advancing buckets.
                if (pendingRawValue != null &&
                    (pendingEpochDay != epochDay || pendingHourOfDay != hourOfDay)
                ) {
                    flushPendingStepsInternal(repository)
                }
                val result = StepDeltaCalculator.evaluate(
                    previousRaw = seen,
                    raw = rawValue,
                    previousBootCount = currentBoot,
                    currentBootCount = currentBoot,
                    previousAtMillis = lastSeenAtMillis,
                    nowMillis = nowMillis,
                    elapsedSinceBootMillis = elapsedSinceBoot,
                )
                // Ignore same-boot drops and transient zeros without poisoning baselines or counters.
                if (result.isAnomaly && result.nextRawValue == seen) {
                    return@launch
                }
                delta = result.delta
                lastSeenRawStepValue = result.nextRawValue
                lastSeenAtMillis = nowMillis
                val shouldFlushNow =
                    result.isAnomaly ||
                        recordingWorkoutId != null ||
                        lastStepFlushAtMillis == 0L ||
                        lastPersistedEpochDay != epochDay ||
                        lastPersistedHourOfDay != hourOfDay ||
                        nowMillis - lastStepFlushAtMillis >= STEP_FLUSH_INTERVAL_MS
                if (shouldFlushNow) {
                    pendingRawValue = null
                    pendingElapsedSinceBootMillis = null
                    repository.recordSensorReading(
                        rawValue = rawValue,
                        epochDay = epochDay,
                        hourOfDay = hourOfDay,
                        nowMillis = nowMillis,
                        bootCount = currentBoot,
                        elapsedSinceBootMillis = elapsedSinceBoot,
                    )
                    lastPersistedEpochDay = epochDay
                    lastPersistedHourOfDay = hourOfDay
                    lastStepFlushAtMillis = nowMillis
                } else {
                    pendingRawValue = rawValue
                    pendingEpochDay = epochDay
                    pendingHourOfDay = hourOfDay
                    pendingAtMillis = nowMillis
                    pendingElapsedSinceBootMillis = elapsedSinceBoot
                }
            }
            val shouldPublishWorkout = synchronized(stateLock) {
                if (epochDay != todayNotifEpochDay) {
                    todayNotifEpochDay = epochDay
                    todayStepsForNotification = 0L
                    notifSeeded = true
                }
                todayStepsForNotification += delta
                notifSeeded = true
                if (recordingWorkoutId != null && !liveState.value.isPaused && delta > 0L) {
                    workoutSteps += delta
                    true
                } else {
                    false
                }
            }
            if (delta > 0L) {
                if (powerManager.isInteractive || recordingWorkoutId != null) {
                    maybeUpdateNotification()
                } else {
                    notifDirty = true
                }
                // Home widget: skip when screen is off, refresh on screen-on or every 5 min.
                if (!powerManager.isInteractive) {
                    widgetDirty = true
                } else if (nowMillis - lastWidgetUpdateAtMillis >= WIDGET_UPDATE_INTERVAL_MS) {
                    widgetDirty = false
                    lastWidgetUpdateAtMillis = nowMillis
                    RutaWidgetUpdater.updateAll(applicationContext)
                } else {
                    widgetDirty = true
                }
            }
            detectWalkIfIdle(delta, nowMillis)
            if (shouldPublishWorkout) {
                publishLiveState()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    /**
     * While manually paused we still watch fixes: once the user is clearly
     * moving away from the pause anchor, recording resumes by itself
     * (they may forget to press resume).
     */
    private fun handlePausedFix(location: Location, atMillis: Long) {
        val anchorLat = pauseAnchorLatitude
            ?: location.latitude.also { pauseAnchorLatitude = it }
        val anchorLon = pauseAnchorLongitude
            ?: location.longitude.also { pauseAnchorLongitude = it }
        val speed = computeSpeedMps(location, atMillis)
        lastFixLatitude = location.latitude
        lastFixLongitude = location.longitude
        lastFixTimeMillis = atMillis
        val displacement = GeoMath.distanceMeters(
            anchorLat,
            anchorLon,
            location.latitude,
            location.longitude,
        )
        if (autoResumeDetector.onSample(speed, displacement, atMillis)) {
            resumeWorkoutRecording()
        }
    }

    private fun computeSpeedMps(location: Location, atMillis: Long): Double {
        if (location.hasSpeed()) return location.speed.toDouble()
        val prevLat = lastFixLatitude
        val prevLon = lastFixLongitude
        if (prevLat == null || prevLon == null || lastFixTimeMillis <= 0L) {
            return 1.0 // first fix: assume moving, never open a break
        }
        val dtSeconds = (atMillis - lastFixTimeMillis) / 1000.0
        if (dtSeconds <= 0.0) return 0.0
        return GeoMath.distanceMeters(
            prevLat,
            prevLon,
            location.latitude,
            location.longitude,
        ) / dtSeconds
    }

    private fun dropBreakMarker(
        latitude: Double,
        longitude: Double,
        startedAtMillis: Long,
        isAuto: Boolean = true,
    ) {
        if (openBreakId != null || breakDropInFlight) return
        val workoutId = recordingWorkoutId ?: return
        val generation = workoutGeneration.get()
        if (isAuto) openAutoBreakStartedAtMillis = startedAtMillis
        breakDropInFlight = true
        scope.launch {
            try {
                val markerId = (application as RutaApp).container.workoutRepository.addBreakMarker(
                    workoutId = workoutId,
                    latitude = latitude,
                    longitude = longitude,
                    startedAtMillis = startedAtMillis,
                )
                synchronized(stateLock) {
                    if (workoutGeneration.get() == generation && recordingWorkoutId == workoutId) {
                        openBreakId = markerId
                    }
                }
            } finally {
                if (workoutGeneration.get() == generation) {
                    breakDropInFlight = false
                }
            }
        }
    }

    private fun closeBreakMarker(endedAtMillis: Long, isAuto: Boolean = false) {
        if (isAuto) {
            val started = openAutoBreakStartedAtMillis
            if (started != null) {
                autoBreakClosedMillis += (endedAtMillis - started).coerceAtLeast(0L)
                openAutoBreakStartedAtMillis = null
            }
        }
        val markerId = openBreakId ?: return
        openBreakId = null
        scope.launch {
            (application as RutaApp).container.workoutRepository
                .closeBreakMarker(markerId, endedAtMillis)
        }
    }

    /**
     * Smart walk detection (daily mode only): a sustained step cadence
     * (~100+ steps in the last minute) either posts a tappable
     * notification that opens the app ready to record, or — when the
     * user opted into auto-record in Settings — starts recording
     * directly. Detection needs about a minute of continuous walking,
     * so short indoor movement never triggers it, and the recording
     * notification always shows while GPS runs (transparency).
     */
    private fun detectWalkIfIdle(delta: Long, nowMillis: Long) {
        if (recordingWorkoutId != null || !smartDetectEnabled || delta <= 0L) return
        stepWindow.addLast(nowMillis to delta)
        while (stepWindow.isNotEmpty() && nowMillis - stepWindow.first().first > 60_000L) {
            stepWindow.removeFirst()
        }
        val stepsInWindow = stepWindow.sumOf { it.second }
        if (stepsInWindow < 100L) {
            sustainedWalkSinceMillis = 0L
            return
        }
        // Auto-record delay (owner-selected 1/5/10 min): cadence must stay
        // at walk level continuously before anything fires. The 1-minute
        // default equals the old immediate behaviour. Notification mode
        // keeps its own 5-minute cooldown below.
        if (autoRecordEnabled) {
            if (sustainedWalkSinceMillis == 0L) sustainedWalkSinceMillis = nowMillis
            if (nowMillis - sustainedWalkSinceMillis < autoRecordDelayMinutes * 60_000L) return
        }
        if (nowMillis - lastDetectPromptAtMillis < 5 * 60_000L) return
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return
        lastDetectPromptAtMillis = nowMillis
        if (autoRecordEnabled) {
            autoStartDetectedWorkout()
        } else {
            postWalkDetectedNotification()
        }
    }

    /**
     * Opt-in auto-record (owner feature request 2026-12-14): sustained
     * walking detected by cadence starts a real workout row through the
     * exact same startWorkout path the UI uses, so finish, pause,
     * breaks, calibration, and notifications all behave identically.
     * The ongoing recording notification is the visible consent signal;
     * stopping from it works as usual. Duration and pace need no
     * separate timers: auto-pause and stationary finish already govern
     * long walks, and pace only feeds calorie estimates.
     */
    private fun autoStartDetectedWorkout() {
        sustainedWalkSinceMillis = 0L
        scope.launch {
            if (recordingWorkoutId != null) return@launch
            val startedAt = System.currentTimeMillis()
            val workoutId = (application as RutaApp).container.workoutRepository
                .startWorkout(startedAt, "walk")
            StepService.startWorkout(this@StepService, workoutId, startedAt, "walk")
        }
    }

    // Runtime guard below already checks POST_NOTIFICATIONS; lint's
    // detector cannot trace the combined SDK+permission condition.
    @SuppressLint("NotificationPermission")
    private fun postWalkDetectedNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                WALK_DETECT_CHANNEL_ID,
                "Walk detection",
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        // SEC-01: target the non-exported trampoline, never the exported
        // MainActivity. Our own PendingIntent can open AutoStartActivity;
        // other apps cannot launch it or set the auto-start flag.
        val intent = Intent(this, AutoStartActivity::class.java).apply {
            putExtra(EXTRA_AUTO_START_WORKOUT, true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            2001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(this, WALK_DETECT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_ruta)
            .setContentTitle("Walk detected")
            .setContentText("Tap to record")
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setSilent(true)
            .build()
        // Lint's permission detector only traces the positive branch, so
        // structure the check that way (runtime behavior is identical).
        val canPostNotifications =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
        if (canPostNotifications) {
            manager.notify(WALK_DETECT_NOTIFICATION_ID, notification)
        }
    }

    /**
     * One-shot Open-Meteo fetch (free, no API key) for the calorie model.
     * Any failure leaves the weather fields null and the estimate neutral.
     */
    private fun fetchWeatherAsync(
        workoutId: Long,
        generation: Long,
        latitude: Double,
        longitude: Double,
    ) {
        scope.launch {
            val result = runCatching {
                // SEC-02: weather only needs about 1 km precision. Round to
                // 2 decimals before it leaves the device, formatted with a
                // dot decimal separator regardless of locale.
                val roundedLat = String.format(Locale.US, "%.2f", latitude)
                val roundedLon = String.format(Locale.US, "%.2f", longitude)
                val url = URL(
                    "https://api.open-meteo.com/v1/forecast?latitude=$roundedLat&longitude=$roundedLon" +
                        "&current=temperature_2m,relative_humidity_2m,wind_speed_10m",
                )
                val connection = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 5000
                    requestMethod = "GET"
                }
                try {
                    val text = connection.inputStream.bufferedReader().use { it.readText() }
                    val current = JSONObject(text).getJSONObject("current")
                    Triple(
                        current.optDouble("temperature_2m", Double.NaN),
                        current.optInt("relative_humidity_2m", -1),
                        current.optDouble("wind_speed_10m", Double.NaN),
                    )
                } finally {
                    connection.disconnect()
                }
            }.getOrNull() ?: return@launch
            val (temp, humidity, wind) = result
            if (temp.isNaN()) return@launch
            val tempF = temp.toFloat()
            val humidityVal = if (humidity >= 0) humidity else null
            val windF = if (wind.isNaN()) null else wind.toFloat()
            (application as RutaApp).container.workoutRepository.setWorkoutWeather(
                workoutId = workoutId,
                temperatureC = tempF,
                humidityPercent = humidityVal,
                windKph = windF,
            )
            val updated = synchronized(stateLock) {
                if (workoutGeneration.get() == generation && recordingWorkoutId == workoutId) {
                    workoutTemperatureC = tempF
                    workoutHumidityPercent = humidityVal
                    workoutWindKph = windF
                    true
                } else {
                    false
                }
            }
            if (updated) publishLiveState()
        }
    }

    private fun maybeCheckpointWorkout(force: Boolean = false) {
        val workoutId = recordingWorkoutId ?: return
        val now = System.currentTimeMillis()
        if (!force && now - lastCheckpointAtMillis < CHECKPOINT_INTERVAL_MS) return
        lastCheckpointAtMillis = now
        val generation = workoutGeneration.get()
        val distance = workoutDistanceMeters
        val moving = movingSecondsNow(now)
        val total = elapsedSecondsNow(now)
        val steps = workoutSteps
        scope.launch {
            if (workoutGeneration.get() != generation || recordingWorkoutId != workoutId) return@launch
            runCatching {
                (application as RutaApp).container.workoutRepository.checkpointWorkout(
                    workoutId = workoutId,
                    distanceMeters = distance,
                    durationSeconds = moving,
                    totalDurationSeconds = total,
                    steps = steps,
                )
            }
        }
    }

    private fun startWorkoutRecording(intent: Intent) {
        val workoutId = intent.getLongExtra(EXTRA_WORKOUT_ID, -1L)
        if (workoutId < 0L) return
        val startedAt = intent.getLongExtra(EXTRA_STARTED_AT, System.currentTimeMillis())
        val isResume = intent.getBooleanExtra(EXTRA_RESUME_CHECKPOINT, false)
        val resumedDistance = if (isResume) intent.getDoubleExtra(EXTRA_RESUME_DISTANCE, 0.0).coerceAtLeast(0.0) else 0.0
        val resumedMoving = if (isResume) intent.getLongExtra(EXTRA_RESUME_MOVING_SECONDS, 0L).coerceAtLeast(0L) else 0L
        val resumedTotal = if (isResume) intent.getLongExtra(EXTRA_RESUME_TOTAL_SECONDS, 0L).coerceAtLeast(0L) else 0L
        val resumedSteps = if (isResume) intent.getLongExtra(EXTRA_RESUME_STEPS, 0L).coerceAtLeast(0L) else 0L
        val resumedSeq = if (isResume) intent.getIntExtra(EXTRA_RESUME_SEQ, 0).coerceAtLeast(0) else 0
        val hasLastCoord = isResume && intent.hasExtra(EXTRA_RESUME_LAT) && intent.hasExtra(EXTRA_RESUME_LON)
        val resumedLat = if (hasLastCoord) intent.getDoubleExtra(EXTRA_RESUME_LAT, 0.0) else null
        val resumedLon = if (hasLastCoord) intent.getDoubleExtra(EXTRA_RESUME_LON, 0.0) else null
        val resumedPointAt = if (isResume) intent.getLongExtra(EXTRA_RESUME_POINT_AT, 0L).coerceAtLeast(0L) else 0L
        val now = System.currentTimeMillis()
        synchronized(stateLock) {
            workoutGeneration.incrementAndGet()
            recordingWorkoutId = workoutId
            workoutMode = intent.getStringExtra(EXTRA_MODE) ?: "walk"
            workoutStartedAtMillis = startedAt
            // When resuming after a process kill, treat time spent offline as paused
            // so elapsed clock picks up seamlessly from the last checkpoint.
            accumulatedPausedMillis = if (isResume) {
                (now - startedAt - resumedTotal * 1000L).coerceAtLeast(0L)
            } else {
                0L
            }
            pausedAtMillis = 0L
            workoutDistanceMeters = resumedDistance
            workoutSteps = resumedSteps
            routeSeq = resumedSeq
            lastAcceptedPointAtMillis = resumedPointAt
            lastGpsFixTimeMillis = 0L
            lastLatitude = resumedLat
            lastLongitude = resumedLon
            openBreakId = null
            breakDropInFlight = false
            pauseAnchorLatitude = null
            pauseAnchorLongitude = null
            autoBreakClosedMillis = if (isResume) {
                ((resumedTotal - resumedMoving) * 1000L).coerceAtLeast(0L)
            } else {
                0L
            }
            openAutoBreakStartedAtMillis = null
            lastAnnouncedKm = (resumedDistance / 1000.0).toInt()
            weatherRequested = isResume
            workoutTemperatureC = null
            workoutHumidityPercent = null
            workoutWindKph = null
            lastAccuracyMeters = null
            lastFixLatitude = resumedLat
            lastFixLongitude = resumedLon
            lastFixTimeMillis = resumedPointAt
            lastCheckpointAtMillis = 0L
        }
        stationaryTracker.reset()
        autoResumeDetector.reset()
        stepWindow.clear()
        runCatching { sensorManager.flush(this) }
        flushPendingStepsAsync()
        registerStepSensor(workoutActive = true)
        if (voiceCuesEnabled) ensureTextToSpeech()
        startForegroundCompat(workoutActive = true)
        if (workoutMode != "indoor") {
            startLocationUpdates(paused = false)
        } else {
            stopLocationUpdates()
        }
        handler.removeCallbacks(elapsedTicker)
        handler.post(elapsedTicker)
        publishLiveState()
        NowPlayingListenerService.requestRefresh()
    }

    private fun pauseWorkoutRecording() {
        if (recordingWorkoutId == null || liveState.value.isPaused) return
        pausedAtMillis = System.currentTimeMillis()
        handler.removeCallbacks(elapsedTicker)
        // Slow location polling while paused so auto-resume stays available without
        // draining GPS every second during a break.
        pauseAnchorLatitude = lastLatitude
        pauseAnchorLongitude = lastLongitude
        autoResumeDetector.reset()
        if (workoutMode != "indoor") {
            startLocationUpdates(paused = true)
        }
        startForegroundCompat(workoutActive = true, paused = true)
        // Manual pause is a break too: drop the marker where we stand.
        val lat = lastLatitude
        val lon = lastLongitude
        if (lat != null && lon != null) {
            dropBreakMarker(lat, lon, pausedAtMillis, isAuto = false)
            stationaryTracker.markBreakOpenManually()
            speak("Break started")
        }
        publishLiveState(isPaused = true)
        maybeCheckpointWorkout(force = true)
    }

    private fun resumeWorkoutRecording() {
        if (recordingWorkoutId == null || !liveState.value.isPaused) return
        val now = System.currentTimeMillis()
        if (pausedAtMillis > 0L) accumulatedPausedMillis += now - pausedAtMillis
        pausedAtMillis = 0L
        stationaryTracker.reset()
        autoResumeDetector.reset()
        pauseAnchorLatitude = null
        pauseAnchorLongitude = null
        closeBreakMarker(now, isAuto = false)
        speak("Walking resumed")
        if (workoutMode != "indoor") {
            startLocationUpdates(paused = false)
        }
        startForegroundCompat(workoutActive = true, paused = false)
        handler.removeCallbacks(elapsedTicker)
        handler.post(elapsedTicker)
        publishLiveState(isPaused = false)
        maybeCheckpointWorkout(force = true)
    }

    private fun stopWorkoutRecording() {
        val wasAutoBreak = openAutoBreakStartedAtMillis != null
        if (recordingWorkoutId != null) {
            if (useKm) {
                val km = workoutDistanceMeters / 1000.0
                speak("Walk saved. ${String.format(Locale.US, "%.1f", km)} kilometers.")
            } else {
                val mi = workoutDistanceMeters / 1609.344
                speak("Walk saved. ${String.format(Locale.US, "%.1f", mi)} miles.")
            }
        }
        closeBreakMarker(System.currentTimeMillis(), isAuto = wasAutoBreak)
        runCatching { sensorManager.flush(this) }
        flushPendingStepsAsync()
        synchronized(stateLock) {
            workoutGeneration.incrementAndGet()
            pauseAnchorLatitude = null
            pauseAnchorLongitude = null
            autoBreakClosedMillis = 0L
            openAutoBreakStartedAtMillis = null
            lastAnnouncedKm = 0
            weatherRequested = false
            workoutTemperatureC = null
            workoutHumidityPercent = null
            workoutWindKph = null
            breakDropInFlight = false
            lastAccuracyMeters = null
            lastFixLatitude = null
            lastFixLongitude = null
            lastFixTimeMillis = 0L
            lastAcceptedPointAtMillis = 0L
            lastGpsFixTimeMillis = 0L
            recordingWorkoutId = null
            workoutDistanceMeters = 0.0
            workoutSteps = 0L
            accumulatedPausedMillis = 0L
            pausedAtMillis = 0L
            lastLatitude = null
            lastLongitude = null
        }
        stationaryTracker.reset()
        autoResumeDetector.reset()
        stepWindow.clear()
        stopLocationUpdates()
        handler.removeCallbacks(elapsedTicker)
        registerStepSensor(workoutActive = false)
        shutdownTextToSpeech()
        startForegroundCompat(workoutActive = false)
        liveState.value = LiveWorkoutState()
        NowPlayingListenerService.clear()
        if (powerManager.isInteractive) {
            widgetDirty = false
            lastWidgetUpdateAtMillis = System.currentTimeMillis()
            scope.launch { RutaWidgetUpdater.updateAll(applicationContext) }
        } else {
            widgetDirty = true
        }
    }

    private fun elapsedSecondsNow(nowMillis: Long): Long {
        if (recordingWorkoutId == null) return 0L
        val pausedNow = if (pausedAtMillis > 0L) nowMillis - pausedAtMillis else 0L
        val elapsed = nowMillis - workoutStartedAtMillis - accumulatedPausedMillis - pausedNow
        return (elapsed / 1000L).coerceAtLeast(0L)
    }

    private fun movingSecondsNow(nowMillis: Long): Long {
        val total = elapsedSecondsNow(nowMillis)
        if (!autoPauseEnabled) return total
        var moving = total - autoBreakClosedMillis / 1000L
        val openStart = openAutoBreakStartedAtMillis
        if (openStart != null) moving -= (nowMillis - openStart) / 1000L
        return moving.coerceAtLeast(0L)
    }

    private fun publishLiveState(isPaused: Boolean = liveState.value.isPaused) {
        val now = System.currentTimeMillis()
        val total = elapsedSecondsNow(now)
        liveState.value = LiveWorkoutState(
            workoutId = recordingWorkoutId,
            isRecording = recordingWorkoutId != null,
            isPaused = isPaused,
            distanceMeters = workoutDistanceMeters,
            elapsedSeconds = total,
            totalSeconds = total,
            movingSeconds = movingSecondsNow(now),
            steps = workoutSteps,
            accuracyMeters = lastAccuracyMeters,
            temperatureC = workoutTemperatureC,
            humidityPercent = workoutHumidityPercent,
            mode = workoutMode,
        )
    }

    private fun startLocationUpdates(paused: Boolean = false) {
        if (workoutMode == "indoor") return
        // Lint + runtime correctness: never request updates without the grant.
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val manager = locationManager
            ?: (getSystemService(Context.LOCATION_SERVICE) as LocationManager).also {
                locationManager = it
            }
        val gpsEnabled = runCatching {
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        }.getOrDefault(false)
        val networkEnabled = runCatching {
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }.getOrDefault(false)
        val minTimeMs = if (paused) PAUSED_LOCATION_MIN_TIME_MS else GPS_MIN_TIME_MS
        val minDistanceM = if (paused) PAUSED_LOCATION_MIN_DISTANCE_M else GPS_MIN_DISTANCE_M
        stopLocationUpdates()
        val primaryProvider = when {
            gpsEnabled -> LocationManager.GPS_PROVIDER
            networkEnabled -> LocationManager.NETWORK_PROVIDER
            else -> LocationManager.GPS_PROVIDER
        }
        try {
            @Suppress("DEPRECATION")
            manager.requestLocationUpdates(primaryProvider, minTimeMs, minDistanceM, locationListener)
        } catch (e: SecurityException) {
            // Permission revoked between check and request; ignore.
        } catch (e: IllegalArgumentException) {
            // Provider unavailable on this device.
        }
        if (gpsEnabled && networkEnabled && !paused) {
            scheduleNetworkFallback()
        }
    }

    private fun scheduleNetworkFallback() {
        handler.removeCallbacks(networkFallbackRunnable)
        handler.postDelayed(networkFallbackRunnable, NETWORK_FALLBACK_DELAY_MS)
    }

    private fun startNetworkFallback() {
        if (networkFallbackActive || workoutMode == "indoor") return
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val manager = locationManager ?: return
        val enabled = runCatching {
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }.getOrDefault(false)
        if (!enabled) return
        try {
            @Suppress("DEPRECATION")
            manager.requestLocationUpdates(
                LocationManager.NETWORK_PROVIDER,
                NETWORK_FALLBACK_MIN_TIME_MS,
                NETWORK_FALLBACK_MIN_DISTANCE_M,
                networkFallbackListener,
            )
            networkFallbackActive = true
        } catch (_: SecurityException) {
            // Permission revoked between check and request; ignore.
        } catch (_: IllegalArgumentException) {
            // Provider unavailable on this device.
        }
    }

    private fun stopNetworkFallback() {
        handler.removeCallbacks(networkFallbackRunnable)
        if (!networkFallbackActive) return
        networkFallbackActive = false
        runCatching { locationManager?.removeUpdates(networkFallbackListener) }
    }

    private fun stopLocationUpdates() {
        stopNetworkFallback()
        runCatching { locationManager?.removeUpdates(locationListener) }
    }

    /** Throttled live-counter notification update using notify() (avoids repeated startForeground IPC). */
    private fun maybeUpdateNotification() {
        val now = System.currentTimeMillis()
        val workoutActive = recordingWorkoutId != null
        val minInterval = if (workoutActive) NOTIF_WORKOUT_INTERVAL_MS else NOTIF_IDLE_INTERVAL_MS
        if (now - lastNotifUpdateAtMillis < minInterval) return
        lastNotifUpdateAtMillis = now
        notifDirty = false
        postNotificationUpdate(
            workoutActive = workoutActive,
            paused = liveState.value.isPaused,
        )
    }

    private fun postNotificationUpdate(workoutActive: Boolean, paused: Boolean = false) {
        val notification = buildNotification(workoutActive, paused)
        runCatching { notificationManager.notify(NOTIFICATION_ID, notification) }
    }

    private fun formatInteger(value: Long): String {
        val locale = resources.configuration.locales[0]
        return synchronized(stateLock) {
            val cached = cachedNumberFormat
            val format = if (cached != null && cachedLocale == locale) {
                cached
            } else {
                NumberFormat.getInstance(locale).also {
                    cachedLocale = locale
                    cachedNumberFormat = it
                }
            }
            format.format(value)
        }
    }

    private fun formatClock(totalSeconds: Long): String {
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%02d:%02d".format(minutes, seconds)
        }
    }

    private fun buildNotification(workoutActive: Boolean, paused: Boolean = false): Notification {
        val channelId = CHANNEL_ID
        val locale = resources.configuration.locales[0]
        val title = when {
            paused -> "Ruta walk paused"
            workoutActive -> "Ruta is recording a walk"
            else -> "Ruta is counting steps"
        }
        val text = when {
            paused -> "Resumes automatically when you move"
            workoutActive -> {
                val distValue = if (useKm) {
                    workoutDistanceMeters / 1000.0
                } else {
                    workoutDistanceMeters / 1609.344
                }
                val unit = if (useKm) "km" else "mi"
                val distText = String.format(locale, "%.2f", distValue)
                val secs = if (autoPauseEnabled) {
                    movingSecondsNow(System.currentTimeMillis())
                } else {
                    elapsedSecondsNow(System.currentTimeMillis())
                }
                "$distText $unit · ${formatClock(secs)} · ${formatInteger(workoutSteps)} steps"
            }
            else -> "${formatInteger(todayStepsForNotification)} steps counted today"
        }
        val builder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_stat_ruta)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setSilent(true)
        if (workoutActive) {
            val pauseIntent = PendingIntent.getService(
                this,
                3002,
                Intent(this, StepService::class.java).setAction(
                    if (paused) ACTION_RESUME_WORKOUT else ACTION_PAUSE_WORKOUT,
                ),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(
                if (paused) android.R.drawable.ic_media_play else android.R.drawable.ic_media_pause,
                if (paused) "Resume" else "Pause",
                pauseIntent,
            )
            val finishIntent = PendingIntent.getService(
                this,
                3003,
                Intent(this, StepService::class.java).setAction(ACTION_STOP_WORKOUT),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Finish",
                finishIntent,
            )
        }
        return builder.build()
    }

    private fun startForegroundCompat(workoutActive: Boolean, paused: Boolean = false) {
        val notification = buildNotification(workoutActive, paused)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val activityGranted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACTIVITY_RECOGNITION,
            ) == PackageManager.PERMISSION_GRANTED
            val fineGranted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED
            val needsLocation = workoutActive && workoutMode != "indoor" && fineGranted
            val type = when {
                needsLocation && activityGranted && hasStepSensor ->
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH or
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                needsLocation ->
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                else ->
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH
            }
            startForeground(NOTIFICATION_ID, notification, type)
        } else {
            @Suppress("DEPRECATION")
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        private const val CHANNEL_ID = "step-tracking"
        private const val NOTIFICATION_ID = 1001
        private const val WALK_DETECT_CHANNEL_ID = "walk-detect"
        private const val WALK_DETECT_NOTIFICATION_ID = 3001
        private const val MAX_ACCURACY_METERS = 25f
        private const val MAX_SEGMENT_METERS = 150.0
        private const val MAX_SPEED_MPS = 8.0
        private const val CHECKPOINT_INTERVAL_MS = 10_000L
        private const val IDLE_BATCH_US = 60_000_000
        private const val IDLE_SMART_DETECT_BATCH_US = 30_000_000
        private const val STEP_FLUSH_INTERVAL_MS = 20_000L
        private const val NOTIF_WORKOUT_INTERVAL_MS = 5_000L
        private const val NOTIF_IDLE_INTERVAL_MS = 15_000L
        private const val WIDGET_UPDATE_INTERVAL_MS = 5 * 60_000L
        private const val GPS_MIN_TIME_MS = 2_500L
        private const val GPS_MIN_DISTANCE_M = 3f
        private const val PAUSED_LOCATION_MIN_TIME_MS = 10_000L
        private const val PAUSED_LOCATION_MIN_DISTANCE_M = 10f
        private const val NETWORK_FALLBACK_DELAY_MS = 15_000L
        private const val NETWORK_FALLBACK_MIN_TIME_MS = 5_000L
        private const val NETWORK_FALLBACK_MIN_DISTANCE_M = 5f

        const val ACTION_START_WORKOUT = "com.omersusin.ruta.action.START_WORKOUT"
        const val ACTION_PAUSE_WORKOUT = "com.omersusin.ruta.action.PAUSE_WORKOUT"
        const val ACTION_RESUME_WORKOUT = "com.omersusin.ruta.action.RESUME_WORKOUT"
        const val ACTION_STOP_WORKOUT = "com.omersusin.ruta.action.STOP_WORKOUT"
        const val ACTION_STOP_SERVICE = "com.omersusin.ruta.action.STOP_SERVICE"
        const val ACTION_MIDNIGHT_RESET = "com.omersusin.ruta.action.MIDNIGHT_RESET"
        const val MIDNIGHT_REQUEST_CODE = 3103
        private const val EXTRA_WORKOUT_ID = "workoutId"
        private const val EXTRA_STARTED_AT = "startedAtMillis"
        private const val EXTRA_MODE = "workoutMode"
        private const val EXTRA_RESUME_CHECKPOINT = "resumeCheckpoint"
        private const val EXTRA_RESUME_DISTANCE = "resumeDistance"
        private const val EXTRA_RESUME_MOVING_SECONDS = "resumeMovingSeconds"
        private const val EXTRA_RESUME_TOTAL_SECONDS = "resumeTotalSeconds"
        private const val EXTRA_RESUME_STEPS = "resumeSteps"
        private const val EXTRA_RESUME_SEQ = "resumeSeq"
        private const val EXTRA_RESUME_LAT = "resumeLat"
        private const val EXTRA_RESUME_LON = "resumeLon"
        private const val EXTRA_RESUME_POINT_AT = "resumePointAt"

        /** Shared with the UI (same process by design). */
        val liveState = MutableStateFlow(LiveWorkoutState())

        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, StepService::class.java),
            )
        }

        fun startWorkout(
            context: Context,
            workoutId: Long,
            startedAtMillis: Long,
            mode: String = "walk",
        ) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, StepService::class.java).apply {
                    action = ACTION_START_WORKOUT
                    putExtra(EXTRA_WORKOUT_ID, workoutId)
                    putExtra(EXTRA_STARTED_AT, startedAtMillis)
                    putExtra(EXTRA_MODE, mode)
                },
            )
        }

        fun resumeWorkoutFromCheckpoint(
            context: Context,
            workoutId: Long,
            startedAtMillis: Long,
            mode: String,
            distanceMeters: Double,
            movingSeconds: Long,
            totalSeconds: Long,
            steps: Long,
            lastSeq: Int,
            lastLatitude: Double?,
            lastLongitude: Double?,
            lastPointAtMillis: Long,
        ) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, StepService::class.java).apply {
                    action = ACTION_START_WORKOUT
                    putExtra(EXTRA_WORKOUT_ID, workoutId)
                    putExtra(EXTRA_STARTED_AT, startedAtMillis)
                    putExtra(EXTRA_MODE, mode)
                    putExtra(EXTRA_RESUME_CHECKPOINT, true)
                    putExtra(EXTRA_RESUME_DISTANCE, distanceMeters)
                    putExtra(EXTRA_RESUME_MOVING_SECONDS, movingSeconds)
                    putExtra(EXTRA_RESUME_TOTAL_SECONDS, totalSeconds)
                    putExtra(EXTRA_RESUME_STEPS, steps)
                    putExtra(EXTRA_RESUME_SEQ, lastSeq)
                    if (lastLatitude != null && lastLongitude != null) {
                        putExtra(EXTRA_RESUME_LAT, lastLatitude)
                        putExtra(EXTRA_RESUME_LON, lastLongitude)
                    }
                    putExtra(EXTRA_RESUME_POINT_AT, lastPointAtMillis)
                },
            )
        }

        fun pauseWorkout(context: Context) {
            context.startService(
                Intent(context, StepService::class.java).setAction(ACTION_PAUSE_WORKOUT),
            )
        }

        fun resumeWorkout(context: Context) {
            context.startService(
                Intent(context, StepService::class.java).setAction(ACTION_RESUME_WORKOUT),
            )
        }

        fun stopWorkout(context: Context) {
            context.startService(
                Intent(context, StepService::class.java).setAction(ACTION_STOP_WORKOUT),
            )
        }

        /** Stops daily counting entirely (Settings tracking pause). */
        fun stopCounting(context: Context) {
            context.startService(
                Intent(context, StepService::class.java).setAction(ACTION_STOP_SERVICE),
            )
        }
    }
}

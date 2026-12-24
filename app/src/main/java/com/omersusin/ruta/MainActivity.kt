package com.omersusin.ruta

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.omersusin.ruta.data.Calibration
import com.omersusin.ruta.data.GeoMath
import com.omersusin.ruta.data.RutaSettings
import com.omersusin.ruta.data.SettingsRepository
import com.omersusin.ruta.data.StatsRepository
import com.omersusin.ruta.data.StepRepository
import com.omersusin.ruta.data.WorkoutRepository
import com.omersusin.ruta.data.export.BackupWorkout
import com.omersusin.ruta.data.export.GoogleTakeout
import com.omersusin.ruta.data.export.RutaExporter
import com.omersusin.ruta.data.db.RoutePointEntity
import com.omersusin.ruta.service.NowPlayingListenerService
import com.omersusin.ruta.service.StepService
import com.omersusin.ruta.data.db.WorkoutEntity
import com.omersusin.ruta.ui.history.CumulativeMapContent
import com.omersusin.ruta.ui.history.HistoryContent
import com.omersusin.ruta.ui.components.RutaDestination
import com.omersusin.ruta.ui.components.RutaNavBar
import com.omersusin.ruta.ui.history.WorkoutDetailContent
import com.omersusin.ruta.ui.home.HomeContent
import com.omersusin.ruta.ui.settings.SettingsContent
import com.omersusin.ruta.ui.share.ShareCardGenerator
import com.omersusin.ruta.ui.stats.StatsContent
import com.omersusin.ruta.ui.theme.RutaTheme
import com.omersusin.ruta.ui.theme.RutaThemeTokens
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import com.omersusin.ruta.data.HealthConnectWriter
import com.omersusin.ruta.service.HourlyReminderScheduler
import com.omersusin.ruta.ui.widget.RutaWidgetUpdater
import com.omersusin.ruta.ui.workout.FinishContent
import com.omersusin.ruta.ui.workout.FinishSummary
import com.omersusin.ruta.ui.workout.LiveWorkoutContent
import java.io.File
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.maplibre.android.geometry.LatLng

/**
 * Notification tap from smart walk detection asks the app to start recording.
 * Only the non-exported [AutoStartActivity] trampoline may set this.
 * MainActivity is exported (launcher), so it must never honour this extra
 * from an incoming intent: any other app could otherwise force-start
 * precise GPS recording (audit SEC-01, Pass 1).
 */
const val EXTRA_AUTO_START_WORKOUT = "ruta.auto_start_workout"

private object PendingAutoStart {
    val value = MutableStateFlow(false)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Deliberately ignores EXTRA_AUTO_START_WORKOUT. See AutoStartActivity.
        val container = (application as RutaApp).container
        setContent {
            val topSettings by container.settingsRepository.settings
                .collectAsStateWithLifecycle(initialValue = com.omersusin.ruta.data.RutaSettings())
            val themeChoice = com.omersusin.ruta.data.resolveThemeChoice(
                topSettings.themeMode,
                androidx.compose.foundation.isSystemInDarkTheme(),
            )
            RutaTheme(darkTheme = themeChoice.dark, amoled = themeChoice.amoled) {
                RutaRoot(
                    container.stepRepository,
                    container.workoutRepository,
                    container.settingsRepository,
                    container.statsRepository,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Deliberately ignores EXTRA_AUTO_START_WORKOUT. See AutoStartActivity.
    }
}

/**
 * Non-exported trampoline for our own smart-walk notification.
 * Other apps cannot launch it (exported=false in the manifest), while
 * the PendingIntent our service creates can, because the system acts
 * with the creator's identity. It only forwards to MainActivity.
 */
class AutoStartActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent?.getBooleanExtra(EXTRA_AUTO_START_WORKOUT, false) == true) {
            PendingAutoStart.value.value = true
        }
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
        )
        finish()
    }
}

private enum class RutaScreen { HOME, LIVE, FINISH, SETTINGS, STATS, HISTORY, WORKOUT_DETAIL, MAP }

/**
 * Wiring layer: runtime permissions, step service start, Room flows,
 * lightweight location updates for the map dot, and home <-> live screen
 * switching (state-based for now; Navigation Compose arrives with the
 * history/settings screens).
 *
 * Location here only centers the home map and moves its dot while visible
 * (1 s / 1 m). Workout route recording runs inside StepService with its
 * own stricter filtering.
 */
@Composable
private fun RutaRoot(
    stepRepository: StepRepository,
    workoutRepository: WorkoutRepository,
    settingsRepository: SettingsRepository,
    statsRepository: StatsRepository,
) {
    val context = LocalContext.current
    // Read the locale through Compose, not Context resources, so a language
    // change recomposes the share card instead of using a stale config.
    val locale = LocalConfiguration.current.locales[0]
    // Resource reads go through LocalResources so a configuration change
    // recomposes callers instead of serving a stale string.
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    var screen by androidx.compose.runtime.saveable.rememberSaveable {
        mutableStateOf(RutaScreen.HOME)
    }
    var mapFromHistory by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var finishSummary by remember { mutableStateOf<FinishSummary?>(null) }
    var calibrating by remember { mutableStateOf(false) }
    var startingWorkout by remember { mutableStateOf(false) }
    var finishingWorkout by remember { mutableStateOf(false) }
    var selectedWorkoutId by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<Long?>(null) }
    var dataStatusText by remember { mutableStateOf<String?>(null) }
    var hcAvailable by remember { mutableStateOf(false) }
    var hcGranted by remember { mutableStateOf(false) }
    var hcStatusText by remember { mutableStateOf<String?>(null) }
    var aiText by remember { mutableStateOf<String?>(null) }
    var aiGenerating by remember { mutableStateOf(false) }
    var aiStatusText by remember { mutableStateOf<String?>(null) }
    var aiModels by remember { mutableStateOf<List<String>>(emptyList()) }
    var localEngines by remember {
        mutableStateOf<List<com.omersusin.ruta.data.LocalEngineInfo>>(emptyList())
    }
    var localAiScanning by remember { mutableStateOf(false) }
    var localAiDownloading by remember { mutableStateOf(false) }

    // Refresh the home widget whenever the app comes to the foreground.
    LaunchedEffect(Unit) {
        RutaWidgetUpdater.updateAll(context)
    }

    var hasActivityPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACTIVITY_RECOGNITION,
            ) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val stepSensorAvailable = remember {
        (context.getSystemService(Context.SENSOR_SERVICE) as SensorManager)
            .getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null
    }
    val powerManager = remember {
        context.getSystemService(Context.POWER_SERVICE) as PowerManager
    }
    var batteryExempt by remember {
        mutableStateOf(powerManager.isIgnoringBatteryOptimizations(context.packageName))
    }
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED,
        )
    }

    val settings by remember(settingsRepository) {
        settingsRepository.settings
    }.collectAsStateWithLifecycle(initialValue = RutaSettings())

    // Opt-in hourly reminder alarm follows its toggle.
    LaunchedEffect(settings.hourlyReminderEnabled) {
        if (settings.hourlyReminderEnabled) {
            HourlyReminderScheduler.schedule(context)
        } else {
            HourlyReminderScheduler.cancel(context)
        }
    }

    // Health Connect (write-only): probe availability + grant state once.
    LaunchedEffect(Unit) {
        val available = withContext(Dispatchers.IO) {
            HealthConnectWriter.client(context) != null
        }
        hcAvailable = available
        if (available) {
            hcGranted = withContext(Dispatchers.IO) {
                HealthConnectWriter.hasWritePermission(context)
            }
        }
    }

    fun syncHealthConnect() {
        scope.launch {
            try {
                val written = withContext(Dispatchers.IO) {
                    HealthConnectWriter.writeRecentDays(
                        context,
                        stepRepository.getAllDaysOnce(),
                    )
                }
                hcStatusText = if (written > 0) {
                    resources.getString(R.string.hc_sync_sent, written)
                } else {
                    resources.getString(R.string.hc_sync_none)
                }
            } catch (error: Exception) {
                hcStatusText = resources.getString(
                    R.string.hc_sync_failed,
                    error.message ?: resources.getString(R.string.common_unknown_error),
                )
            }
        }
    }

    val hcPermissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract(),
    ) { granted ->
        hcGranted = granted.contains(HealthPermission.getWritePermission(StepsRecord::class))
        if (hcGranted) syncHealthConnect()
    }

    val activityPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasActivityPermission = granted
        if (granted && settings.trackingEnabled) StepService.start(context)
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* FGS keeps running without it; the notification just stays hidden. */ }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> hasLocationPermission = granted }

    // Tracking pause: service follows the setting (also enforced inside the
    // service itself for boot starts). Permission prompts happen once below.
    LaunchedEffect(settings.trackingEnabled) {
        val activityGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACTIVITY_RECOGNITION,
        ) == PackageManager.PERMISSION_GRANTED
        if (settings.trackingEnabled && stepSensorAvailable) {
            if (activityGranted) runCatching { StepService.start(context) }
        } else if (!settings.trackingEnabled) {
            StepService.stopCounting(context)
        }
    }

    // One combined dialog: back-to-back single requests can make Android
    // auto-deny all but the first (audit finding: steps silently stayed 0).
    val multiPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        results[Manifest.permission.ACTIVITY_RECOGNITION]?.let { granted ->
            hasActivityPermission = granted
            if (granted && settings.trackingEnabled && stepSensorAvailable) {
                runCatching { StepService.start(context) }
            }
        }
        results[Manifest.permission.ACCESS_FINE_LOCATION]?.let { granted ->
            hasLocationPermission = granted
        }
    }

    LaunchedEffect(Unit) {
        val needed = mutableListOf<String>()
        if (stepSensorAvailable && !hasActivityPermission) {
            needed += Manifest.permission.ACTIVITY_RECOGNITION
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            needed += Manifest.permission.POST_NOTIFICATIONS
        }
        // Location is requested lazily when starting an outdoor walk so daily
        // step counting never asks for GPS on cold launch.
        if (needed.isNotEmpty()) {
            multiPermissionLauncher.launch(needed.toTypedArray())
        }
    }

    var today by remember { mutableStateOf(LocalDate.now()) }
    var isStarted by remember { mutableStateOf(true) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> isStarted = true
                Lifecycle.Event.ON_STOP -> isStarted = false
                Lifecycle.Event.ON_RESUME -> {
                    // Rolls dates over at midnight and refreshes permission
                    // states after returning from system settings.
                    today = LocalDate.now()
                    hasActivityPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACTIVITY_RECOGNITION,
                    ) == PackageManager.PERMISSION_GRANTED
                    hasLocationPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_FINE_LOCATION,
                    ) == PackageManager.PERMISSION_GRANTED
                    batteryExempt =
                        powerManager.isIgnoringBatteryOptimizations(context.packageName)
                    if (stepSensorAvailable && hasActivityPermission && settings.trackingEnabled) {
                        runCatching { StepService.start(context) }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val monday = remember(today) { today.minusDays((today.dayOfWeek.value - 1).toLong()) }
    val todaySteps by remember(stepRepository, today) {
        stepRepository.observeTodaySteps(today.toEpochDay())
    }.collectAsStateWithLifecycle(initialValue = 0L)
    val todayHourlySteps by remember(stepRepository, today) {
        stepRepository.observeHourlyForDay(today.toEpochDay())
    }.collectAsStateWithLifecycle(initialValue = emptyMap())
    val weekSteps by remember(stepRepository, monday) {
        stepRepository.observeWeekSteps(monday.toEpochDay())
    }.collectAsStateWithLifecycle(initialValue = emptyMap())
    // Today screen strip is a rolling 7 days ending today, not the calendar week.
    val lastSevenDaysSteps by remember(stepRepository, today) {
        stepRepository.observeStepsBetween(today.toEpochDay() - 6, today.toEpochDay())
    }.collectAsStateWithLifecycle(initialValue = emptyMap())

    val lastRawSensorValue by remember(stepRepository) {
        stepRepository.observeLastRawSensorValue()
    }.collectAsStateWithLifecycle(initialValue = null)
    val nowPlaying by NowPlayingListenerService.state.collectAsStateWithLifecycle()
    val nowPlayingAccessGranted = remember(screen, settings.showNowPlaying) {
        NotificationManagerCompat.getEnabledListenerPackages(context)
            .contains(context.packageName)
    }

    val restDays = remember(settings.restStartEpochDay, settings.restEndEpochDay) {
        if (settings.restEndEpochDay >= settings.restStartEpochDay &&
            settings.restEndEpochDay > 0L
        ) {
            (settings.restStartEpochDay..settings.restEndEpochDay).toSet()
        } else {
            emptySet()
        }
    }
    val stats by remember(statsRepository, settings.goalSteps, restDays, settings.strideMeters) {
        statsRepository.observeStats(settings.goalSteps, restDays, settings.strideMeters)
    }.collectAsStateWithLifecycle(initialValue = null)
    val allDays by remember(stepRepository) {
        stepRepository.observeAllDays()
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val allStepsByDay = remember(allDays) { allDays.associate { it.epochDay to it.steps } }
    // History paging is its own state so the archive keeps the month the
    // owner was reading while Stats may sit on another one.
    var historyMonthOffset by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(0) }
    val historyMonth = remember(today, historyMonthOffset) {
        YearMonth.from(today).plusMonths(historyMonthOffset.toLong())
    }
    // Stats month paging: offset 0 = current month, negative goes back.
    var statsMonthOffset by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(0) }
    val yearMonth = remember(today, statsMonthOffset) {
        YearMonth.from(today).plusMonths(statsMonthOffset.toLong())
    }
    val monthSteps by remember(stepRepository, yearMonth) {
        stepRepository.observeStepsBetween(
            yearMonth.atDay(1).toEpochDay(),
            yearMonth.atEndOfMonth().toEpochDay(),
        )
    }.collectAsStateWithLifecycle(initialValue = emptyMap())
    val prevMonthSteps by remember(stepRepository, yearMonth) {
        val prev = yearMonth.minusMonths(1)
        stepRepository.observeStepsBetween(
            prev.atDay(1).toEpochDay(),
            prev.atEndOfMonth().toEpochDay(),
        )
    }.collectAsStateWithLifecycle(initialValue = emptyMap())
    val manualDays by remember(stepRepository) {
        stepRepository.observeManualDays()
    }.collectAsStateWithLifecycle(initialValue = emptySet())
    val yearSteps by remember(stepRepository, yearMonth) {
        stepRepository.observeStepsBetween(
            yearMonth.atDay(1).withDayOfYear(1).toEpochDay(),
            yearMonth.atDay(1).withDayOfYear(1).plusYears(1).minusDays(1).toEpochDay(),
        )
    }.collectAsStateWithLifecycle(initialValue = emptyMap())

    val latestRouteEntities by remember(workoutRepository) {
        workoutRepository.observeLatestFinishedRoutePoints()
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val latestRoutePoints = remember(latestRouteEntities) {
        GeoMath.simplified(latestRouteEntities, 15.0)
            .map { LatLng(it.latitude, it.longitude) }
    }
    val latestBreakEntities by remember(workoutRepository) {
        workoutRepository.observeLatestFinishedBreakMarkers()
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val latestBreakPoints = remember(latestBreakEntities) {
        latestBreakEntities.map { LatLng(it.latitude, it.longitude) }
    }
    val latestMarkerEntities by remember(workoutRepository) {
        workoutRepository.observeLatestFinishedManualMarkers()
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val latestMarkerPoints = remember(latestMarkerEntities) {
        latestMarkerEntities.map { LatLng(it.latitude, it.longitude) }
    }

    val liveState by StepService.liveState.collectAsStateWithLifecycle()
    val liveRouteEntities by remember(liveState.workoutId, workoutRepository) {
        val id = liveState.workoutId
        if (id == null) flowOf(emptyList<RoutePointEntity>())
        else workoutRepository.observeRoutePoints(id)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val liveRoutePoints = remember(liveRouteEntities) {
        GeoMath.simplified(liveRouteEntities, 10.0)
            .map { LatLng(it.latitude, it.longitude) }
    }
    val liveBreakEntities by remember(liveState.workoutId, workoutRepository) {
        val id = liveState.workoutId
        if (id == null) flowOf(emptyList())
        else workoutRepository.observeBreakMarkers(id)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val liveBreakPoints = remember(liveBreakEntities) {
        liveBreakEntities.map { LatLng(it.latitude, it.longitude) }
    }
    val liveMarkerEntities by remember(liveState.workoutId, workoutRepository) {
        val id = liveState.workoutId
        if (id == null) flowOf(emptyList())
        else workoutRepository.observeManualMarkers(id)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val liveMarkerPoints = remember(liveMarkerEntities) {
        liveMarkerEntities.map { LatLng(it.latitude, it.longitude) }
    }
    val splitsSeconds = remember(liveRouteEntities) {
        GeoMath.kmSplitsSeconds(liveRouteEntities)
    }

    val finishedWorkouts by remember(workoutRepository) {
        workoutRepository.observeFinishedWorkouts()
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val openWorkout by remember(workoutRepository) {
        workoutRepository.observeLatestOpenWorkout()
    }.collectAsStateWithLifecycle(initialValue = null)
    val interruptedWorkout = openWorkout?.takeIf {
        !liveState.isRecording && !startingWorkout && !finishingWorkout
    }

    // Cumulative map (P2): every stored point, grouped per workout.
    val allRoutePointEntities by remember(workoutRepository) {
        workoutRepository.observeAllRoutePoints()
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val routeMatches = remember(finishedWorkouts, allRoutePointEntities) {
        com.omersusin.ruta.data.RouteMatcher.matchWorkouts(
            workouts = finishedWorkouts,
            allPoints = allRoutePointEntities,
        )
    }
    val allRouteSegments = remember(allRoutePointEntities) {
        com.omersusin.ruta.data.CumulativeStats
            .filterOutlierPointsByWorkout(allRoutePointEntities)
            .filter { it.size >= 2 }
            .map { points -> points.map { LatLng(it.latitude, it.longitude) } }
    }
    val cumulativeStats = remember(allRoutePointEntities) {
        com.omersusin.ruta.data.CumulativeStats.compute(
            allRoutePointEntities,
            System.currentTimeMillis(),
        )
    }

    // On-device insights (P3) + Sunday letter from the first insight.
    val insights = remember(allDays, finishedWorkouts, settings.goalSteps, today) {
        com.omersusin.ruta.data.InsightsEngine.build(
            days = allDays,
            workouts = finishedWorkouts,
            goalSteps = settings.goalSteps,
            today = today,
        )
    }
    val sundayLetter = remember(insights, today) {
        if (today.dayOfWeek == java.time.DayOfWeek.SUNDAY ||
            today.dayOfWeek == java.time.DayOfWeek.MONDAY
        ) {
            insights.firstOrNull()?.body
        } else {
            null
        }
    }

    // Workout detail flows (null until a workout is picked).
    val detailWorkout by remember(selectedWorkoutId, workoutRepository) {
        val id = selectedWorkoutId
        if (id == null) flowOf<WorkoutEntity?>(null)
        else workoutRepository.observeWorkout(id)
    }.collectAsStateWithLifecycle(initialValue = null)
    val detailRouteEntities by remember(selectedWorkoutId, workoutRepository) {
        val id = selectedWorkoutId
        if (id == null) flowOf(emptyList<RoutePointEntity>())
        else workoutRepository.observeRoutePoints(id)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val detailBreaks by remember(selectedWorkoutId, workoutRepository) {
        val id = selectedWorkoutId
        if (id == null) flowOf(emptyList())
        else workoutRepository.observeBreakMarkers(id)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val detailMarkers by remember(selectedWorkoutId, workoutRepository) {
        val id = selectedWorkoutId
        if (id == null) flowOf(emptyList())
        else workoutRepository.observeManualMarkers(id)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val detailRoutePoints = remember(detailRouteEntities) {
        GeoMath.simplified(detailRouteEntities, 15.0)
            .map { LatLng(it.latitude, it.longitude) }
    }

    var nowPoint by remember { mutableStateOf<LatLng?>(null) }
    val needsMapLocation = hasLocationPermission && isStarted &&
        (screen == RutaScreen.HOME || screen == RutaScreen.LIVE)
    DisposableEffect(needsMapLocation) {
        if (!needsMapLocation) {
            onDispose { }
        } else {
            val locationManager =
                context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    // Ignore very coarse fixes for the map dot (workout
                    // recording filters much stricter inside the service).
                    if (location.accuracy <= 100f) {
                        nowPoint = LatLng(location.latitude, location.longitude)
                    }
                }

                override fun onProviderEnabled(provider: String) = Unit

                override fun onProviderDisabled(provider: String) = Unit

                @Deprecated("Deprecated in Java")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
            }
            // GPS + network together: indoor/no-GPS fixes still center the map.
            val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
                .filter { it in locationManager.allProviders }
            for (provider in providers) {
                try {
                    locationManager.getLastKnownLocation(provider)?.let { last ->
                        if (last.accuracy <= 1000f) {
                            nowPoint = LatLng(last.latitude, last.longitude)
                        }
                    }
                    @Suppress("DEPRECATION")
                    locationManager.requestLocationUpdates(provider, 1000L, 1f, listener)
                } catch (e: SecurityException) {
                    // Permission revoked between check and request; ignore.
                } catch (e: IllegalArgumentException) {
                    // Provider vanished; map dot simply stays unset.
                }
            }
            onDispose { locationManager.removeUpdates(listener) }
        }
    }

    var pendingCameraPhoto by remember { mutableStateOf<File?>(null) }
    var pendingFinishPhoto by remember { mutableStateOf<File?>(null) }

    fun dropManualMarker(photoPath: String?) {
        val workoutId = liveState.workoutId
        val point = nowPoint
        if (workoutId == null || point == null) {
            if (photoPath != null) {
                scope.launch {
                    withContext(Dispatchers.IO) { File(photoPath).delete() }
                    Toast.makeText(
                        context,
                        resources.getString(R.string.photo_not_saved),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            } else {
                Toast.makeText(
                    context,
                    resources.getString(R.string.live_waiting_location),
                    Toast.LENGTH_SHORT,
                ).show()
            }
            return
        }
        scope.launch {
            try {
                workoutRepository.addManualMarker(
                    workoutId = workoutId,
                    latitude = point.latitude,
                    longitude = point.longitude,
                    atMillis = System.currentTimeMillis(),
                    photoPath = photoPath,
                )
            } catch (error: Exception) {
                if (photoPath != null) {
                    withContext(Dispatchers.IO) { File(photoPath).delete() }
                    Toast.makeText(
                        context,
                        resources.getString(R.string.photo_not_saved),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        }
    }

    // Full-resolution capture writes straight into filesDir/photos through
    // FileProvider, so modern camera apps have a real output URI to write to.
    fun launchPhotoCapture(
        prefix: String,
        setPending: (File?) -> Unit,
        launchCamera: (Uri) -> Unit,
    ) {
        scope.launch {
            val file = try {
                withContext(Dispatchers.IO) {
                    val dir = File(context.filesDir, "photos")
                    if (!dir.exists() && !dir.mkdirs()) {
                        throw IllegalStateException("Photo directory unavailable")
                    }
                    File(dir, "${prefix}_${System.currentTimeMillis()}.jpg").apply {
                        if (!exists() && !createNewFile()) {
                            throw IllegalStateException("Photo file unavailable")
                        }
                    }
                }
            } catch (error: Exception) {
                Toast.makeText(
                    context,
                    resources.getString(R.string.photo_not_saved),
                    Toast.LENGTH_SHORT,
                ).show()
                return@launch
            }
            val uri = try {
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file,
                )
            } catch (error: Exception) {
                withContext(Dispatchers.IO) { file.delete() }
                Toast.makeText(
                    context,
                    resources.getString(R.string.photo_not_saved),
                    Toast.LENGTH_SHORT,
                ).show()
                return@launch
            }
            setPending(file)
            try {
                launchCamera(uri)
            } catch (error: Exception) {
                setPending(null)
                withContext(Dispatchers.IO) { file.delete() }
                Toast.makeText(
                    context,
                    resources.getString(R.string.photo_not_saved),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { success ->
        val file = pendingCameraPhoto
        pendingCameraPhoto = null
        if (file != null) {
            if (!success) {
                scope.launch { withContext(Dispatchers.IO) { file.delete() } }
            } else {
                scope.launch {
                    val hasPhoto = withContext(Dispatchers.IO) {
                        if (file.exists() && file.length() > 0L) {
                            true
                        } else {
                            file.delete()
                            false
                        }
                    }
                    if (hasPhoto) {
                        dropManualMarker(file.absolutePath)
                    } else {
                        Toast.makeText(
                            context,
                            resources.getString(R.string.photo_not_saved),
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            }
        }
    }

    // A finish sheet photo becomes a manual marker on the saved walk at its
    // last fix, so History detail already knows how to show and export it.
    val finishCameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { success ->
        val file = pendingFinishPhoto
        pendingFinishPhoto = null
        if (file != null) {
            if (!success) {
                scope.launch { withContext(Dispatchers.IO) { file.delete() } }
            } else {
                val summary = finishSummary
                if (summary == null) {
                    scope.launch {
                        withContext(Dispatchers.IO) { file.delete() }
                        Toast.makeText(
                            context,
                            resources.getString(R.string.photo_not_saved),
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                } else {
                    val point = summary.routePoints.lastOrNull()
                    if (point == null) {
                        scope.launch {
                            withContext(Dispatchers.IO) { file.delete() }
                            Toast.makeText(
                                context,
                                resources.getString(R.string.finish_photo_no_route),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    } else {
                        val targetWorkoutId = summary.workoutId
                        val targetPoint = point
                        scope.launch {
                            val hasPhoto = withContext(Dispatchers.IO) {
                                if (file.exists() && file.length() > 0L) {
                                    true
                                } else {
                                    file.delete()
                                    false
                                }
                            }
                            if (!hasPhoto) {
                                Toast.makeText(
                                    context,
                                    resources.getString(R.string.photo_not_saved),
                                    Toast.LENGTH_SHORT,
                                ).show()
                                return@launch
                            }
                            try {
                                workoutRepository.addManualMarker(
                                    workoutId = targetWorkoutId,
                                    latitude = targetPoint.latitude,
                                    longitude = targetPoint.longitude,
                                    atMillis = System.currentTimeMillis(),
                                    photoPath = file.absolutePath,
                                )
                            } catch (error: Exception) {
                                withContext(Dispatchers.IO) { file.delete() }
                                Toast.makeText(
                                    context,
                                    resources.getString(R.string.photo_not_saved),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                    }
                }
            }
        }
    }

    fun launchLivePhotoCapture() {
        launchPhotoCapture(
            prefix = "marker",
            setPending = { pendingCameraPhoto = it },
            launchCamera = { uri -> cameraLauncher.launch(uri) },
        )
    }

    fun launchFinishPhotoCapture() {
        launchPhotoCapture(
            prefix = "finish",
            setPending = { pendingFinishPhoto = it },
            launchCamera = { uri -> finishCameraLauncher.launch(uri) },
        )
    }

    // --- Data export/import (P1-B): files the user keeps ---

    fun pruneOldExports(dir: java.io.File, maxAgeMillis: Long = 24 * 60 * 60_000L) {
        val cutoff = System.currentTimeMillis() - maxAgeMillis
        dir.listFiles()?.forEach { candidate ->
            if (candidate.isFile && candidate.lastModified() < cutoff) {
                candidate.delete()
            }
        }
    }

    fun shareExportFile(file: java.io.File, mimeType: String, chooserTitle: String) {
        try {
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, chooserTitle))
        } catch (error: Exception) {
            Toast.makeText(
                context,
                error.message ?: resources.getString(R.string.common_unknown_error),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    fun exportBackup() {
        scope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    val days = stepRepository.getAllDaysOnce()
                    val hourly = stepRepository.getAllHoursOnce()
                    val backups = workoutRepository.getFinishedOnce().map { workout ->
                        BackupWorkout(
                            workout = workout,
                            points = workoutRepository.getRoutePointsOnce(workout.id),
                            markers = workoutRepository.getAllMarkersOnce(workout.id),
                        )
                    }
                    val json = RutaExporter.backupJson(
                        days = days,
                        workouts = backups,
                        exportedAtMillis = System.currentTimeMillis(),
                        hourlySteps = hourly,
                    )
                    val dir = java.io.File(context.cacheDir, "shared/exports").apply { mkdirs() }
                    pruneOldExports(dir)
                    val stamp = java.time.LocalDate.now().toString()
                    java.io.File(dir, "ruta-backup-$stamp.json").apply { writeText(json) }
                }
                dataStatusText = resources.getString(R.string.backup_ready, file.name)
                shareExportFile(file, "application/json", resources.getString(R.string.backup_share))
            } catch (error: Exception) {
                dataStatusText = error.message ?: resources.getString(R.string.common_unknown_error)
            }
        }
    }

    fun exportCsv() {
        scope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    val csv = RutaExporter.dailyStepsCsv(stepRepository.getAllDaysOnce())
                    val dir = java.io.File(context.cacheDir, "shared/exports").apply { mkdirs() }
                    pruneOldExports(dir)
                    val stamp = java.time.LocalDate.now().toString()
                    java.io.File(dir, "ruta-steps-$stamp.csv").apply { writeText(csv) }
                }
                dataStatusText = resources.getString(R.string.csv_ready, file.name)
                shareExportFile(file, "text/csv", resources.getString(R.string.csv_share))
            } catch (error: Exception) {
                dataStatusText = error.message ?: resources.getString(R.string.common_unknown_error)
            }
        }
    }

    fun exportKml() {
        val workout = detailWorkout ?: return
        val points = detailRouteEntities
        if (points.isEmpty()) {
            Toast.makeText(context, resources.getString(R.string.route_missing), Toast.LENGTH_SHORT).show()
            return
        }
        scope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    val kml = RutaExporter.workoutKml(workout, points)
                    val dir = java.io.File(context.cacheDir, "shared/exports").apply { mkdirs() }
                    pruneOldExports(dir)
                    val stamp = java.time.LocalDate.now().toString()
                    java.io.File(dir, "ruta-walk-$stamp.kml").apply { writeText(kml) }
                }
                shareExportFile(file, "application/vnd.google-earth.kml+xml", resources.getString(R.string.kml_share))
            } catch (error: Exception) {
                Toast.makeText(
                    context,
                    error.message ?: resources.getString(R.string.common_unknown_error),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    fun exportGpx() {
        val workout = detailWorkout ?: return
        val points = detailRouteEntities
        if (points.isEmpty()) {
            Toast.makeText(context, resources.getString(R.string.route_missing), Toast.LENGTH_SHORT).show()
            return
        }
        scope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    val gpx = RutaExporter.workoutGpx(workout, points)
                    val dir = java.io.File(context.cacheDir, "shared/exports").apply { mkdirs() }
                    pruneOldExports(dir)
                    val stamp = java.time.LocalDate.now().toString()
                    java.io.File(dir, "ruta-walk-$stamp.gpx").apply { writeText(gpx) }
                }
                shareExportFile(file, "application/gpx+xml", resources.getString(R.string.gpx_share))
            } catch (error: Exception) {
                Toast.makeText(
                    context,
                    error.message ?: resources.getString(R.string.common_unknown_error),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null && liveState.isRecording) {
            dataStatusText = resources.getString(R.string.restore_blocked_recording)
        } else if (uri != null) {
            scope.launch {
                var tempFile: File? = null
                try {
                    val maxZipBytes = 128L * 1024L * 1024L
                    val maxTextBytes = 32L * 1024L * 1024L
                    dataStatusText = withContext(Dispatchers.IO) {
                        val file = File(context.cacheDir, "ruta-import-${System.nanoTime()}.tmp")
                        tempFile = file
                        val input = context.contentResolver.openInputStream(uri)
                            ?: throw IllegalArgumentException(
                                resources.getString(R.string.restore_file_unreadable),
                            )
                        var copied = 0L
                        val buffer = ByteArray(8 * 1024)
                        input.use { source ->
                            file.outputStream().use { out ->
                                while (true) {
                                    val read = source.read(buffer)
                                    if (read < 0) break
                                    copied += read
                                    if (copied > maxZipBytes) {
                                        throw IllegalArgumentException(
                                            resources.getString(R.string.restore_invalid),
                                        )
                                    }
                                    out.write(buffer, 0, read)
                                }
                            }
                        }
                        val head = ByteArray(2)
                        val read = file.inputStream().use { it.read(head) }
                        val now = System.currentTimeMillis()
                        if (read == 2 && head[0] == 'P'.code.toByte() && head[1] == 'K'.code.toByte()) {
                            // Google Takeout ships a zip; only its CSV entries are read.
                            val days = GoogleTakeout.parseTakeoutZip(file, now)
                            stepRepository.mergeImportedDays(days)
                            resources.getString(R.string.takeout_done, days.size)
                        } else {
                            if (file.length() > maxTextBytes) {
                                throw IllegalArgumentException(
                                    resources.getString(R.string.restore_invalid),
                                )
                            }
                            val text = file.readText()
                            if (text.trimStart('\uFEFF', ' ', '\t', '\r', '\n').startsWith("{")) {
                                val backup = RutaExporter.parseBackupJson(text)
                                val (dayCount, inserted) = stepRepository.importBackup(backup)
                                resources.getString(R.string.restore_done, dayCount, inserted)
                            } else {
                                // A bare Daily Activity Metrics.csv from Google Takeout.
                                val days = GoogleTakeout.parseDailyActivityCsv(text, now)
                                stepRepository.mergeImportedDays(days)
                                resources.getString(R.string.takeout_done, days.size)
                            }
                        }
                    }
                } catch (error: Exception) {
                    dataStatusText = resources.getString(
                        R.string.restore_failed,
                        error.message ?: resources.getString(R.string.restore_invalid),
                    )
                } finally {
                    tempFile?.delete()
                }
            }
        }
    }

    /** Auto-loads the provider model list after key save (and on manual refresh). */
    fun fetchAiModels(providerId: String, keyPlain: String) {
        scope.launch {
            try {
                val key = keyPlain.ifBlank {
                    withContext(Dispatchers.IO) {
                        com.omersusin.ruta.data.AiKeyStore.decrypt(settings.aiKeyCipher)
                    } ?: ""
                }
                if (key.isBlank()) {
                    aiStatusText = resources.getString(R.string.ai_need_key_for_models)
                    return@launch
                }
                val provider = com.omersusin.ruta.data.AiInsightsClient.providerById(providerId)
                val models = com.omersusin.ruta.data.AiInsightsClient.fetchModels(provider, key)
                aiModels = models
                aiStatusText = if (models.isEmpty()) {
                    resources.getString(R.string.ai_models_empty, provider.displayName)
                } else {
                    resources.getString(R.string.ai_models_found, models.size, provider.displayName)
                }
            } catch (error: com.omersusin.ruta.data.AiInsightsClient.AiException) {
                aiStatusText = error.message
            } catch (error: Exception) {
                aiStatusText = resources.getString(
                    R.string.ai_models_failed,
                    error.message ?: resources.getString(R.string.common_network_error),
                )
            }
        }
    }

    fun scanLocalModels() {
        if (localAiScanning) return
        scope.launch {
            localAiScanning = true
            try {
                localEngines = com.omersusin.ruta.data.LocalModelEngine.discover(context)
            } finally {
                localAiScanning = false
            }
        }
    }

    fun downloadGeminiNano() {
        if (localAiDownloading) return
        scope.launch {
            localAiDownloading = true
            aiStatusText = resources.getString(R.string.settings_ai_local_downloading_mb, 0)
            try {
                val result = com.omersusin.ruta.data.LocalModelEngine.downloadGeminiNano { bytes ->
                    val mb = (bytes / (1024L * 1024L)).toInt()
                    aiStatusText = resources.getString(R.string.settings_ai_local_downloading_mb, mb)
                }
                result.fold(
                    onSuccess = {
                        aiStatusText = resources.getString(R.string.settings_ai_local_download_done)
                        scanLocalModels()
                    },
                    onFailure = { error ->
                        aiStatusText = resources.getString(
                            R.string.settings_ai_local_download_failed,
                            error.message ?: resources.getString(R.string.common_unknown_error),
                        )
                    },
                )
            } finally {
                localAiDownloading = false
            }
        }
    }

    LaunchedEffect(screen) {
        if (screen == RutaScreen.SETTINGS) {
            scanLocalModels()
        }
    }

    fun saveAiConfig(providerId: String, model: String, keyPlain: String) {
        scope.launch {
            if (com.omersusin.ruta.data.AiInsightsClient.isLocalProvider(providerId)) {
                settingsRepository.setAiConfig(providerId, "gemini-nano", settings.aiKeyCipher)
                aiModels = emptyList()
                aiStatusText = resources.getString(R.string.settings_ai_local_saved)
                scanLocalModels()
                return@launch
            }
            val cipher = if (keyPlain.isBlank()) {
                settings.aiKeyCipher
            } else {
                try {
                    withContext(Dispatchers.IO) { com.omersusin.ruta.data.AiKeyStore.encrypt(keyPlain) }
                } catch (error: Exception) {
                    aiStatusText = error.message ?: resources.getString(R.string.common_unknown_error)
                    return@launch
                }
            }
            val effectiveModel = model.ifBlank {
                com.omersusin.ruta.data.AiInsightsClient.providerById(providerId).defaultModel
            }
            settingsRepository.setAiConfig(providerId, effectiveModel, cipher)
            aiStatusText = if (cipher.isBlank()) {
                resources.getString(R.string.ai_key_empty)
            } else {
                resources.getString(
                    R.string.ai_config_saved,
                    com.omersusin.ruta.data.AiInsightsClient.providerById(providerId).displayName,
                )
            }
            if (cipher.isNotBlank()) {
                val plainToUse = keyPlain.ifBlank {
                    withContext(Dispatchers.IO) { com.omersusin.ruta.data.AiKeyStore.decrypt(cipher) } ?: ""
                }
                if (plainToUse.isNotBlank()) fetchAiModels(providerId, plainToUse)
            }
        }
    }

    fun clearAiKey() {
        scope.launch {
            settingsRepository.clearAiKey()
            aiText = null
            aiModels = emptyList()
            aiStatusText = resources.getString(R.string.ai_key_deleted)
        }
    }

    fun testAiConnection(providerId: String, model: String, keyPlain: String) {
        scope.launch {
            aiStatusText = resources.getString(R.string.ai_testing)
            try {
                if (com.omersusin.ruta.data.AiInsightsClient.isLocalProvider(providerId)) {
                    com.omersusin.ruta.data.LocalModelEngine.testConnection()
                    aiStatusText = resources.getString(R.string.settings_ai_local_test_ok)
                    return@launch
                }
                val key = keyPlain.ifBlank {
                    withContext(Dispatchers.IO) {
                        com.omersusin.ruta.data.AiKeyStore.decrypt(settings.aiKeyCipher)
                    } ?: ""
                }
                if (key.isBlank()) {
                    aiStatusText = resources.getString(R.string.ai_need_key)
                    return@launch
                }
                val provider = com.omersusin.ruta.data.AiInsightsClient.providerById(providerId)
                com.omersusin.ruta.data.AiInsightsClient.testConnection(
                    provider,
                    model.ifBlank { provider.defaultModel },
                    key,
                )
                aiStatusText = resources.getString(R.string.ai_connection_ok, provider.displayName)
            } catch (error: kotlinx.coroutines.CancellationException) {
                throw error
            } catch (error: com.omersusin.ruta.data.AiInsightsClient.AiException) {
                aiStatusText = error.message
            } catch (error: Exception) {
                aiStatusText = resources.getString(
                    R.string.ai_connection_failed,
                    error.message ?: resources.getString(R.string.common_network_error),
                )
            }
        }
    }

    fun generateAiInsight() {
        if (aiGenerating) return
        scope.launch {
            aiGenerating = true
            try {
                val isLocal =
                    com.omersusin.ruta.data.AiInsightsClient.isLocalProvider(settings.aiProvider)
                var key = ""
                if (!isLocal) {
                    val decrypted = withContext(Dispatchers.IO) {
                        com.omersusin.ruta.data.AiKeyStore.decrypt(settings.aiKeyCipher)
                    }
                    if (decrypted.isNullOrBlank()) {
                        aiText = insights.firstOrNull()?.body
                        aiStatusText = resources.getString(R.string.ai_need_key)
                        return@launch
                    }
                    key = decrypted
                    // SEC-06 defense in depth: never build or send the payload
                    // without consent for this exact provider and payload
                    // version, even if a caller bypasses the Stats UI gate.
                    val consentValid = settings.aiConsentProvider == settings.aiProvider &&
                        settings.aiConsentPayloadVersion ==
                        com.omersusin.ruta.data.AiInsightsClient.PAYLOAD_VERSION
                    if (!consentValid) {
                        aiText = insights.firstOrNull()?.body
                        return@launch
                    }
                }
                val payload = com.omersusin.ruta.data.AiInsightsClient.buildPayloadJson(
                    days = allDays,
                    workouts = finishedWorkouts,
                    goalSteps = settings.goalSteps,
                    today = today,
                    useKm = settings.useKm,
                )
                val hash = com.omersusin.ruta.data.AiInsightsClient.payloadHash(payload)
                if (hash == settings.aiCacheHash && settings.aiCacheText.isNotBlank()) {
                    aiText = settings.aiCacheText
                    return@launch
                }
                val reply = if (isLocal) {
                    com.omersusin.ruta.data.LocalModelEngine.generate(payload)
                } else {
                    val provider =
                        com.omersusin.ruta.data.AiInsightsClient.providerById(settings.aiProvider)
                    val model = settings.aiModel.ifBlank { provider.defaultModel }
                    com.omersusin.ruta.data.AiInsightsClient.generate(
                        provider, model, key, payload,
                    )
                }
                if (com.omersusin.ruta.data.AiInsightsClient.numbersGrounded(reply, payload)) {
                    aiText = reply
                    aiStatusText = null
                    settingsRepository.setAiCache(reply, hash)
                } else {
                    // Ungrounded numbers: fall back to the local template and note it.
                    aiText = insights.firstOrNull()?.body
                    aiStatusText = resources.getString(
                        R.string.ai_connection_failed,
                        "Response contained unverified numbers",
                    )
                }
            } catch (error: kotlinx.coroutines.CancellationException) {
                throw error
            } catch (error: com.omersusin.ruta.data.AiInsightsClient.AiException) {
                aiText = insights.firstOrNull()?.body
                aiStatusText = error.message
            } catch (error: Exception) {
                aiText = insights.firstOrNull()?.body
                aiStatusText = resources.getString(
                    R.string.ai_connection_failed,
                    error.message ?: resources.getString(R.string.common_network_error),
                )
            } finally {
                aiGenerating = false
            }
        }
    }


    fun shareCardWith(
        dateText: String,
        distanceText: String,
        durationText: String,
        stepsText: String,
        routePoints: List<LatLng> = latestRoutePoints,
        requireRoute: Boolean = true,
    ) {
        if (requireRoute && routePoints.size < 2) {
            Toast.makeText(
                context,
                resources.getString(R.string.share_no_workout),
                Toast.LENGTH_SHORT,
            ).show()
            return
        }
        scope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    pruneOldExports(java.io.File(context.cacheDir, "shared"))
                    ShareCardGenerator.generate(
                        context = context,
                        points = routePoints,
                        dateText = dateText,
                        distanceText = distanceText,
                        durationText = durationText,
                        stepsText = stepsText,
                    )
                }
                shareExportFile(file, "image/png", resources.getString(R.string.common_share))
            } catch (error: Exception) {
                Toast.makeText(
                    context,
                    error.message ?: resources.getString(R.string.common_unknown_error),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    fun shareCard() {
        val workout = stats?.latestWorkout ?: return
        val dateText = DateTimeFormatter.ofPattern("d MMMM yyyy", locale)
            .format(
                Instant.ofEpochMilli(workout.startedAtMillis)
                    .atZone(ZoneId.systemDefault()).toLocalDate(),
            )
        val distanceValue = if (settings.useKm) {
            workout.distanceMeters / 1000.0
        } else {
            workout.distanceMeters / 1609.344
        }
        shareCardWith(
            dateText = dateText,
            distanceText = String.format(
                locale,
                "%.1f %s",
                distanceValue,
                if (settings.useKm) "km" else "mi",
            ),
            durationText = resources.getString(
                R.string.finish_share_duration,
                workout.durationSeconds / 60,
            ),
            stepsText = resources.getString(
                R.string.finish_share_steps,
                NumberFormat.getIntegerInstance(locale).format(workout.steps),
            ),
        )
    }

    /** Monthly recap card (P4): totals for the month shown in Stats. */
    fun shareMonthCard() {
        val totalSteps = monthSteps.values.sum()
        if (totalSteps <= 0L) {
            Toast.makeText(
                context,
                resources.getString(R.string.share_month_empty),
                Toast.LENGTH_SHORT,
            ).show()
            return
        }
        val monthWorkoutIds = finishedWorkouts.filter { workout ->
            YearMonth.from(
                Instant.ofEpochMilli(workout.startedAtMillis).atZone(ZoneId.systemDefault()),
            ) == yearMonth
        }
        val distanceValue = if (settings.useKm) {
            totalSteps * settings.strideMeters / 1000.0
        } else {
            totalSteps * settings.strideMeters / 1609.344
        }
        val monthTitle = DateTimeFormatter.ofPattern("MMMM yyyy", locale)
            .format(yearMonth)
            .replaceFirstChar { it.uppercase(locale) }
        val latestInMonth = monthWorkoutIds.maxByOrNull { it.startedAtMillis }
        val monthRoute = if (latestInMonth != null) {
            allRoutePointEntities
                .filter { it.workoutId == latestInMonth.id }
                .sortedBy { it.seq }
                .let { GeoMath.simplified(it, 15.0) }
                .map { LatLng(it.latitude, it.longitude) }
        } else {
            emptyList()
        }
        shareCardWith(
            dateText = monthTitle,
            distanceText = String.format(
                locale,
                "%.1f ${if (settings.useKm) "km" else "mi"}",
                distanceValue,
            ),
            durationText = resources.getString(R.string.stats_walks_count, monthWorkoutIds.size),
            stepsText = resources.getString(
                R.string.finish_share_steps,
                NumberFormat.getIntegerInstance(locale).format(totalSteps),
            ),
            routePoints = monthRoute,
            requireRoute = false,
        )
    }

    var walkMode by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("walk") }

    fun startWorkout(mode: String = "walk") {
        if (startingWorkout || liveState.isRecording) return
        val needsGps = mode != "indoor" && mode != "wheelchair"
        if (stepSensorAvailable && !hasActivityPermission) {
            Toast.makeText(
                context,
                resources.getString(R.string.start_permission_needed),
                Toast.LENGTH_LONG,
            ).show()
            return
        }
        if (needsGps && !hasLocationPermission) {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            Toast.makeText(
                context,
                resources.getString(R.string.start_permission_needed),
                Toast.LENGTH_LONG,
            ).show()
            return
        }
        startingWorkout = true
        scope.launch {
            try {
                val startedAt = System.currentTimeMillis()
                val workoutId = workoutRepository.startWorkout(startedAt, mode)
                StepService.startWorkout(context, workoutId, startedAt, mode)
                screen = RutaScreen.LIVE
            } catch (error: Exception) {
                Toast.makeText(
                    context,
                    error.message ?: resources.getString(R.string.common_unknown_error),
                    Toast.LENGTH_SHORT,
                ).show()
            } finally {
                startingWorkout = false
            }
        }
    }

    fun resumeInterruptedWorkout(workout: WorkoutEntity) {
        if (startingWorkout || liveState.isRecording) return
        val needsGps = workout.mode != "indoor" && workout.mode != "wheelchair"
        if (needsGps && !hasLocationPermission) {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            Toast.makeText(
                context,
                resources.getString(R.string.start_permission_needed),
                Toast.LENGTH_LONG,
            ).show()
            return
        }
        startingWorkout = true
        scope.launch {
            try {
                val route = withContext(Dispatchers.IO) {
                    workoutRepository.getRoutePointsOnce(workout.id)
                }
                val lastPoint = route.lastOrNull()
                StepService.resumeWorkoutFromCheckpoint(
                    context = context,
                    workoutId = workout.id,
                    startedAtMillis = workout.startedAtMillis,
                    mode = workout.mode,
                    distanceMeters = workout.distanceMeters,
                    movingSeconds = workout.durationSeconds,
                    totalSeconds = maxOf(workout.totalDurationSeconds, workout.durationSeconds),
                    steps = workout.steps,
                    lastSeq = lastPoint?.seq ?: 0,
                    lastLatitude = lastPoint?.latitude,
                    lastLongitude = lastPoint?.longitude,
                    lastPointAtMillis = lastPoint?.recordedAtMillis ?: 0L,
                )
                screen = RutaScreen.LIVE
            } catch (error: Exception) {
                Toast.makeText(
                    context,
                    error.message ?: resources.getString(R.string.common_unknown_error),
                    Toast.LENGTH_SHORT,
                ).show()
            } finally {
                startingWorkout = false
            }
        }
    }

    fun finishInterruptedWorkout(workout: WorkoutEntity) {
        if (finishingWorkout) return
        finishingWorkout = true
        scope.launch {
            try {
                val route = withContext(Dispatchers.IO) {
                    workoutRepository.getRoutePointsOnce(workout.id)
                }
                val totalSecs = maxOf(workout.totalDurationSeconds, workout.durationSeconds)
                val lastPointTime = route.lastOrNull()?.recordedAtMillis ?: 0L
                val endedAt = maxOf(lastPointTime, workout.startedAtMillis + totalSecs * 1000L)
                workoutRepository.finishWorkout(
                    workoutId = workout.id,
                    endedAtMillis = endedAt,
                    distanceMeters = workout.distanceMeters,
                    durationSeconds = workout.durationSeconds,
                    totalDurationSeconds = totalSecs,
                    steps = workout.steps,
                )
                finishSummary = FinishSummary(
                    workoutId = workout.id,
                    startedAtMillis = workout.startedAtMillis,
                    endedAtMillis = endedAt,
                    steps = workout.steps,
                    distanceMeters = workout.distanceMeters,
                    movingSeconds = workout.durationSeconds,
                    totalSeconds = totalSecs,
                    splitsSeconds = GeoMath.kmSplitsSeconds(route),
                    routePoints = route.map { LatLng(it.latitude, it.longitude) },
                    title = workout.title,
                    note = workout.note,
                    mode = workout.mode,
                )
                screen = RutaScreen.FINISH
            } finally {
                finishingWorkout = false
            }
        }
    }

    fun discardInterruptedWorkout(workout: WorkoutEntity) {
        scope.launch {
            runCatching { workoutRepository.deleteWorkout(workout.id) }
        }
    }

    /** Ends a calibration walk: save measured stride, discard the workout. */
    fun finishCalibration() {
        if (finishingWorkout) return
        finishingWorkout = true
        scope.launch {
            try {
                val snapshot = StepService.liveState.value
                val workoutId = snapshot.workoutId
                Calibration.sampledStride(snapshot.distanceMeters, snapshot.steps)?.let { stride ->
                    settingsRepository.setStrideMeters(stride)
                }
                if (workoutId != null) {
                    workoutRepository.deleteWorkout(workoutId)
                    StepService.stopWorkout(context)
                }
                calibrating = false
                screen = RutaScreen.HOME
            } finally {
                finishingWorkout = false
            }
        }
    }

    fun finishWorkout() {
        if (calibrating) {
            finishCalibration()
            return
        }
        if (finishingWorkout) return
        finishingWorkout = true
        scope.launch {
            try {
                val snapshot = StepService.liveState.value
                val workoutId = snapshot.workoutId
                if (workoutId == null) {
                    StepService.stopWorkout(context)
                    screen = RutaScreen.HOME
                    return@launch
                }
                val endedAt = System.currentTimeMillis()
                // First real GPS walk calibrates stride when never set, but only
                // through the same step policy and stride bounds as the guided walk.
                if (!settings.strideCalibrated && snapshot.steps >= Calibration.TARGET_STEPS) {
                    Calibration.sampledStride(snapshot.distanceMeters, snapshot.steps)?.let { stride ->
                        settingsRepository.setStrideMeters(stride)
                    }
                }
                workoutRepository.finishWorkout(
                    workoutId = workoutId,
                    endedAtMillis = endedAt,
                    distanceMeters = snapshot.distanceMeters,
                    durationSeconds = snapshot.movingSeconds,
                    totalDurationSeconds = snapshot.totalSeconds,
                    steps = snapshot.steps,
                )
                val workout = workoutRepository.getWorkoutOnce(workoutId)
                val route = workoutRepository.getRoutePointsOnce(workoutId)
                val summary = FinishSummary(
                    workoutId = workoutId,
                    startedAtMillis = workout?.startedAtMillis
                        ?: (endedAt - snapshot.totalSeconds * 1000L),
                    endedAtMillis = workout?.endedAtMillis ?: endedAt,
                    steps = snapshot.steps,
                    distanceMeters = snapshot.distanceMeters,
                    movingSeconds = snapshot.movingSeconds,
                    totalSeconds = snapshot.totalSeconds,
                    splitsSeconds = GeoMath.kmSplitsSeconds(route),
                    routePoints = route.map { LatLng(it.latitude, it.longitude) },
                    title = workout?.title,
                    note = workout?.note,
                    mode = workout?.mode ?: snapshot.mode,
                )
                StepService.stopWorkout(context)
                finishSummary = summary
                screen = RutaScreen.FINISH
            } finally {
                finishingWorkout = false
            }
        }
    }

    fun shareFinish(summary: FinishSummary) {
        if (summary.routePoints.size < 2) {
            Toast.makeText(
                context,
                resources.getString(R.string.finish_share_empty),
                Toast.LENGTH_SHORT,
            ).show()
            return
        }
        scope.launch {
            try {
                val dateText = DateTimeFormatter.ofPattern("d MMMM yyyy", locale).format(
                    Instant.ofEpochMilli(summary.startedAtMillis)
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate(),
                )
                val distance = if (settings.useKm) {
                    summary.distanceMeters / 1000.0
                } else {
                    summary.distanceMeters / 1609.344
                }
                val distanceText = String.format(
                    locale,
                    "%.1f %s",
                    distance,
                    if (settings.useKm) "km" else "mi",
                )
                val durationText = resources.getString(
                    R.string.finish_share_duration,
                    summary.movingSeconds / 60,
                )
                val stepsText = resources.getString(
                    R.string.finish_share_steps,
                    NumberFormat.getInstance(locale).format(summary.steps),
                )
                val file = withContext(Dispatchers.IO) {
                    pruneOldExports(java.io.File(context.cacheDir, "shared"))
                    ShareCardGenerator.generate(
                        context = context,
                        points = summary.routePoints,
                        dateText = dateText,
                        distanceText = distanceText,
                        durationText = durationText,
                        stepsText = stepsText,
                    )
                }
                shareExportFile(file, "image/png", resources.getString(R.string.common_share))
            } catch (error: Exception) {
                Toast.makeText(
                    context,
                    error.message ?: resources.getString(R.string.common_unknown_error),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    // Smart-detection notification tap: start recording right away.
    val pendingAutoStart by PendingAutoStart.value.collectAsStateWithLifecycle()
    LaunchedEffect(pendingAutoStart, liveState.isRecording) {
        if (pendingAutoStart && !liveState.isRecording) {
            PendingAutoStart.value.value = false
            startWorkout()
        }
    }

    // Calibration closes on the step policy, never on a fixed distance.
    LaunchedEffect(liveState.steps, liveState.distanceMeters, calibrating) {
        if (calibrating && Calibration.isComplete(liveState.steps, liveState.distanceMeters)) {
            finishCalibration()
        }
    }

    BackHandler(enabled = screen != RutaScreen.HOME) {
        // Leaving the live screen does not stop recording; the service
        // keeps the workout alive and the home pill offers to return.
        if (screen == RutaScreen.FINISH) finishSummary = null
        screen = when (screen) {
            RutaScreen.WORKOUT_DETAIL -> RutaScreen.HISTORY
            RutaScreen.MAP -> if (mapFromHistory) RutaScreen.HISTORY else RutaScreen.HOME
            else -> RutaScreen.HOME
        }
    }

    val rootTokens = RutaThemeTokens.extended
    Box(modifier = Modifier.fillMaxSize().background(rootTokens.paper)) {
        AnimatedVisibility(
            visible = screen == RutaScreen.HOME,
            enter = fadeIn(tween(250)),
            exit = fadeOut(tween(1)),
        ) {
            HomeContent(
                stepsToday = todaySteps,
                goalSteps = settings.goalSteps,
                weekSteps = lastSevenDaysSteps,
                todayEpochDay = today.toEpochDay(),
                streakDays = stats?.streakDays ?: 0,
                nowPoint = nowPoint,
                routePoints = latestRoutePoints,
                breakPoints = latestBreakPoints,
                markerPoints = latestMarkerPoints,
                isRecording = liveState.isRecording,
                selectedWalkMode = walkMode,
                onWalkModeSelected = { walkMode = it },
                onSettingsClick = { screen = RutaScreen.SETTINGS },
                onStartWalkClick = {
                    if (liveState.isRecording) {
                        screen = RutaScreen.LIVE
                    } else {
                        startWorkout(walkMode)
                    }
                },
                onOpenHistory = { screen = RutaScreen.HISTORY },
                onOpenStats = { screen = RutaScreen.STATS },
                showActivityPermissionBanner = stepSensorAvailable && !hasActivityPermission,
                onGrantActivityClick = {
                    activityPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                },
                showCalibrationBanner =
                    stepSensorAvailable && !settings.strideCalibrated && !settings.calibrationBannerDismissed,
                onCalibrateClick = {
                    calibrating = true
                    startWorkout()
                },
                onCalibrateDismiss = {
                    scope.launch { settingsRepository.setCalibrationBannerDismissed() }
                },
                useKm = settings.useKm,
                strideMeters = settings.strideMeters,
                showNoSensorBanner = !stepSensorAvailable,
                interruptedWorkout = interruptedWorkout,
                onResumeInterruptedClick = {
                    interruptedWorkout?.let { resumeInterruptedWorkout(it) }
                },
                onFinishInterruptedClick = {
                    interruptedWorkout?.let { finishInterruptedWorkout(it) }
                },
                onDiscardInterruptedClick = {
                    interruptedWorkout?.let { discardInterruptedWorkout(it) }
                },
            )
        }

        AnimatedVisibility(
            visible = screen == RutaScreen.LIVE,
            enter = fadeIn(tween(250)),
            exit = fadeOut(tween(1)),
        ) {
            LiveWorkoutContent(
            routePoints = liveRoutePoints,
            nowPoint = nowPoint,
            state = liveState,
            splitsSeconds = splitsSeconds,
            onPauseResumeClick = {
                if (liveState.isPaused) {
                    StepService.resumeWorkout(context)
                } else {
                    StepService.pauseWorkout(context)
                }
            },
            onFinishClick = { finishWorkout() },
            onBackClick = { screen = RutaScreen.HOME },
            weightKg = settings.weightKg.takeIf { it > 0f } ?: 70f,
            strideMeters = settings.strideMeters,
            useKm = settings.useKm,
            breakPoints = liveBreakPoints,
            markerPoints = liveMarkerPoints,
            showMarkerControls = settings.showMarkerControls,
            calibrating = calibrating,
            onMarkerClick = { dropManualMarker(null) },
            onCameraClick = { launchLivePhotoCapture() },
            onMusicPreviousClick = { NowPlayingListenerService.skipToPrevious() },
            onMusicPlayPauseClick = {
                if (nowPlaying.isPlaying) {
                    NowPlayingListenerService.pause()
                } else {
                    NowPlayingListenerService.play()
                }
            },
            onMusicNextClick = { NowPlayingListenerService.skipToNext() },
            nowPlaying = nowPlaying,
            showNowPlaying = settings.showNowPlaying && nowPlayingAccessGranted,
            )
        }

        AnimatedVisibility(
            visible = screen == RutaScreen.FINISH,
            enter = fadeIn(tween(250)),
            exit = fadeOut(tween(1)),
        ) {
            val summary = finishSummary
            if (summary != null) {
                FinishContent(
                    summary = summary,
                    useKm = settings.useKm,
                    onClose = {
                        finishSummary = null
                        screen = RutaScreen.HOME
                    },
                    onDone = {
                        finishSummary = null
                        screen = RutaScreen.HOME
                    },
                    onTitleSave = { title ->
                        val current = finishSummary
                        finishSummary = current?.copy(title = title)
                        if (current != null) {
                            scope.launch {
                                workoutRepository.updateWorkoutJournal(
                                    current.workoutId,
                                    title,
                                    current.note,
                                )
                            }
                        }
                    },
                    onNoteSave = { note ->
                        val current = finishSummary
                        finishSummary = current?.copy(note = note)
                        if (current != null) {
                            scope.launch {
                                workoutRepository.updateWorkoutJournal(
                                    current.workoutId,
                                    current.title,
                                    note,
                                )
                            }
                        }
                    },
                    onAddPhoto = { launchFinishPhotoCapture() },
                    onShare = { shareFinish(summary) },
                )
            }
        }

        AnimatedVisibility(
            visible = screen == RutaScreen.MAP,
            enter = fadeIn(tween(250)),
            exit = fadeOut(tween(1)),
        ) {
            CumulativeMapContent(
                allRouteSegments = allRouteSegments,
                exploredCells = cumulativeStats.exploredCells,
                newCellsThisMonth = cumulativeStats.newCellsThisMonth,
                cumulativeKm = cumulativeStats.totalDistanceKm,
                useKm = settings.useKm,
                onBackClick = { screen = if (mapFromHistory) RutaScreen.HISTORY else RutaScreen.HOME },
            )
        }

        AnimatedVisibility(
            visible = screen == RutaScreen.HISTORY,
            enter = fadeIn(tween(250)),
            exit = fadeOut(tween(1)),
        ) {
            HistoryContent(
                month = historyMonth,
                stepsByDay = allStepsByDay,
                workouts = finishedWorkouts,
                routePoints = allRoutePointEntities,
                goalSteps = settings.goalSteps,
                todayEpochDay = today.toEpochDay(),
                useKm = settings.useKm,
                onPrevMonthClick = { historyMonthOffset -= 1 },
                onNextMonthClick = {
                    if (historyMonth < YearMonth.from(today)) historyMonthOffset += 1
                },
                onOpenMapClick = {
                    mapFromHistory = true
                    screen = RutaScreen.MAP
                },
                onWorkoutClick = { workoutId ->
                    selectedWorkoutId = workoutId
                    screen = RutaScreen.WORKOUT_DETAIL
                },
                onStartWalkClick = { startWorkout(walkMode) },
                routeMatches = routeMatches,
                navBar = {
                    RutaNavBar(
                        selected = RutaDestination.History,
                        onSelect = { destination ->
                            when (destination) {
                                RutaDestination.Home -> screen = RutaScreen.HOME
                                RutaDestination.History -> Unit
                                RutaDestination.Stats -> screen = RutaScreen.STATS
                            }
                        },
                    )
                },
            )
        }

        AnimatedVisibility(
            visible = screen == RutaScreen.WORKOUT_DETAIL,
            enter = fadeIn(tween(250)),
            exit = fadeOut(tween(1)),
        ) {
            val workout = detailWorkout
            if (workout != null) {
                WorkoutDetailContent(
                    workout = workout,
                    routePoints = detailRoutePoints,
                    breakMarkers = detailBreaks,
                    manualMarkers = detailMarkers,
                    weightKg = settings.weightKg.takeIf { it > 0f } ?: 70f,
                    useKm = settings.useKm,
                    onNoteSave = { markerId, note ->
                        scope.launch { workoutRepository.updateMarkerNote(markerId, note) }
                    },
                    onBackClick = { screen = RutaScreen.HISTORY },
                    onExportGpxClick = { exportGpx() },
                    onExportKmlClick = { exportKml() },
                    routeMatch = routeMatches[workout.id],
                )
            } else if (selectedWorkoutId == null) {
                LaunchedEffect(Unit) { screen = RutaScreen.HISTORY }
            }
        }

        AnimatedVisibility(
            visible = screen == RutaScreen.STATS,
            enter = fadeIn(tween(250)),
            exit = fadeOut(tween(1)),
        ) {
            StatsContent(
            snapshot = stats,
            monthSteps = monthSteps,
            weekSteps = weekSteps,
            mondayEpochDay = monday.toEpochDay(),
            goalSteps = settings.goalSteps,
            strideMeters = settings.strideMeters,
            useKm = settings.useKm,
            shareEnabled = latestRoutePoints.size >= 2,
            onShareClick = { shareCard() },
            onBackClick = { screen = RutaScreen.HOME },
            monthOffset = statsMonthOffset,
            onMonthOffsetChange = { statsMonthOffset = it },
            prevMonthSteps = prevMonthSteps,
            yearSteps = yearSteps,
            manualDays = manualDays,
            monthlyWalkInputs = finishedWorkouts.map {
                com.omersusin.ruta.data.MonthlyChallenge.WalkInput(
                    it.startedAtMillis,
                    it.distanceMeters,
                )
            },
            todayHourlySteps = todayHourlySteps,
            insights = insights,
            onShareMonthClick = { shareMonthCard() },
            aiText = aiText ?: settings.aiCacheText.takeIf { it.isNotBlank() },
            aiGenerating = aiGenerating,
            hasAiKey = settings.aiKeyCipher.isNotBlank(),
            // SEC-06: consent is valid only for the current provider and
            // the current payload version. An old timestamp alone no
            // longer counts (existing installs re-consent once).
            aiConsentGiven = settings.aiConsentProvider == settings.aiProvider &&
                settings.aiConsentPayloadVersion ==
                com.omersusin.ruta.data.AiInsightsClient.PAYLOAD_VERSION,
            aiProviderName = com.omersusin.ruta.data.AiInsightsClient
                .displayNameFor(settings.aiProvider),
            aiRetentionNote = if (
                com.omersusin.ruta.data.AiInsightsClient.isLocalProvider(settings.aiProvider)
            ) "" else com.omersusin.ruta.data.AiInsightsClient
                .providerById(settings.aiProvider).retentionNote,
            isLocalAi = com.omersusin.ruta.data.AiInsightsClient.isLocalProvider(settings.aiProvider),
            onGenerateAiClick = { generateAiInsight() },
            onAiConsent = {
                scope.launch {
                    settingsRepository.setAiConsent(
                        settings.aiProvider,
                        com.omersusin.ruta.data.AiInsightsClient.PAYLOAD_VERSION,
                        System.currentTimeMillis(),
                    )
                }
            },
            onOpenAiSettingsClick = { screen = RutaScreen.SETTINGS },
            onCorrectSteps = { epochDay, steps ->
                scope.launch {
                    stepRepository.correctDaySteps(
                        epochDay,
                        steps,
                        System.currentTimeMillis(),
                    )
                }
            },
            modeCounts = finishedWorkouts.groupingBy { it.mode }.eachCount(),
            navBar = {
                RutaNavBar(
                    selected = RutaDestination.Stats,
                    onSelect = { destination ->
                        when (destination) {
                            RutaDestination.Home -> screen = RutaScreen.HOME
                            RutaDestination.History -> screen = RutaScreen.HISTORY
                            RutaDestination.Stats -> Unit
                        }
                    },
                )
            },
            )
        }

        AnimatedVisibility(
            visible = screen == RutaScreen.SETTINGS,
            enter = fadeIn(tween(250)),
            exit = fadeOut(tween(1)),
        ) {
            SettingsContent(
            settings = settings,
            onBackClick = { screen = RutaScreen.HOME },
            onGoalChange = { goal -> scope.launch { settingsRepository.setGoalSteps(goal) } },
            onUseKmChange = { useKm -> scope.launch { settingsRepository.setUseKm(useKm) } },
            onStrideChange = { stride ->
                scope.launch { settingsRepository.setStrideMeters(stride) }
            },
            onTrackingChange = { enabled ->
                scope.launch { settingsRepository.setTrackingEnabled(enabled) }
            },
            onAutoPauseChange = { enabled ->
                scope.launch { settingsRepository.setAutoPauseEnabled(enabled) }
            },
            onVoiceCuesChange = { enabled ->
                scope.launch { settingsRepository.setVoiceCuesEnabled(enabled) }
            },
            onSmartDetectChange = { enabled ->
                scope.launch { settingsRepository.setSmartWalkDetectEnabled(enabled) }
            },
            onAutoRecordChange = { enabled ->
                scope.launch { settingsRepository.setAutoRecordEnabled(enabled) }
            },
            onAutoRecordDelayChange = { minutes ->
                scope.launch { settingsRepository.setAutoRecordDelayMinutes(minutes) }
            },
            onShowMarkerControlsChange = { shown ->
                scope.launch { settingsRepository.setShowMarkerControls(shown) }
            },
            onCalibrateClick = {
                calibrating = true
                startWorkout()
            },
            onHeightChange = { cm -> scope.launch { settingsRepository.setHeightCm(cm) } },
            onWeightChange = { kg -> scope.launch { settingsRepository.setWeightKg(kg) } },
            onShowNowPlayingChange = { shown ->
                scope.launch { settingsRepository.setShowNowPlaying(shown) }
            },
            onHourlyReminderChange = { enabled ->
                scope.launch { settingsRepository.setHourlyReminderEnabled(enabled) }
            },
            onRestModeChange = { enabled ->
                scope.launch { settingsRepository.setRestMode(enabled, today.toEpochDay()) }
            },
            nowPlayingAccessGranted = nowPlayingAccessGranted,
            onNowPlayingAccessClick = {
                try {
                    context.startActivity(
                        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS),
                    )
                } catch (ignored: Exception) {
                    Toast.makeText(
                        context,
                        resources.getString(R.string.common_unknown_error),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            },
            stepSensorAvailable = stepSensorAvailable,
            batteryExempt = batteryExempt,
            onRequestBatteryExemptionClick = {
                // Reliability pack: ask the system battery exemption (Stepsy
                // pattern). Fall back to App info if the OEM settings
                // activity is missing. State refreshes on ON_RESUME.
                try {
                    context.startActivity(
                        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                            .setData(Uri.parse("package:${context.packageName}")),
                    )
                } catch (error: Exception) {
                    try {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                .setData(Uri.parse("package:${context.packageName}")),
                        )
                    } catch (ignored: Exception) {
                        // No settings surface on this ROM; Diagnostics row
                        // keeps showing Off honestly.
                    }
                }
            },
            activityGranted = hasActivityPermission,
            lastRawSensorValue = lastRawSensorValue,
            locationGranted = hasLocationPermission,
            onRequestLocationClick = {
                locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            },
            onOpenSystemSettingsClick = {
                try {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.parse("package:${context.packageName}")
                        },
                    )
                } catch (ignored: Exception) {
                    Toast.makeText(
                        context,
                        resources.getString(R.string.common_unknown_error),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            },
            onExportBackupClick = { exportBackup() },
            onExportCsvClick = { exportCsv() },
            onImportClick = { importLauncher.launch(arrayOf("*/*")) },
            dataStatusText = dataStatusText,
            hcAvailable = hcAvailable,
            hcGranted = hcGranted,
            onHcConnectClick = {
                // Device finding DT-18: on this ROM the system permission
                // controller crash-loops when the Health Connect grant
                // screen opens. Ruta itself does not crash, but never
                // launch blind: check availability first and turn any
                // launch failure into a visible status line.
                if (!hcAvailable) {
                    hcStatusText = resources.getString(R.string.hc_unavailable_status)
                } else {
                    try {
                        hcPermissionLauncher.launch(
                            setOf(HealthPermission.getWritePermission(StepsRecord::class)),
                        )
                    } catch (error: Exception) {
                        hcStatusText = resources.getString(
                            R.string.hc_permission_failed,
                            error.message ?: resources.getString(R.string.common_unknown_error),
                        )
                    }
                }
            },
            onHcSyncClick = { syncHealthConnect() },
            hcStatusText = hcStatusText,
            aiProvider = settings.aiProvider,
            aiModel = settings.aiModel,
            hasAiKey = settings.aiKeyCipher.isNotBlank(),
            aiStatusText = aiStatusText,
            onAiSave = { provider, model, key -> saveAiConfig(provider, model, key) },
            onAiClear = { clearAiKey() },
            onAiTest = { provider, model, key -> testAiConnection(provider, model, key) },
            aiModels = aiModels,
            onAiFetchModels = { provider, key -> fetchAiModels(provider, key) },
            localEngines = localEngines,
            localAiScanning = localAiScanning,
            localAiDownloading = localAiDownloading,
            onScanLocalModels = { scanLocalModels() },
            onDownloadGeminiNano = { downloadGeminiNano() },
            onThemeModeChange = { mode ->
                scope.launch { settingsRepository.setThemeMode(mode) }
            },
            )
        }
    }
}

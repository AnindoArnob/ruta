package com.omersusin.ruta

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.omersusin.ruta.data.GeoMath
import com.omersusin.ruta.data.RutaSettings
import com.omersusin.ruta.data.SettingsRepository
import com.omersusin.ruta.data.StepRepository
import com.omersusin.ruta.data.WorkoutRepository
import com.omersusin.ruta.data.db.RoutePointEntity
import com.omersusin.ruta.service.StepService
import com.omersusin.ruta.ui.home.DHomeContent
import com.omersusin.ruta.ui.settings.SettingsContent
import com.omersusin.ruta.ui.theme.RutaTheme
import com.omersusin.ruta.ui.workout.LiveWorkoutContent
import java.time.LocalDate
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import org.maplibre.android.geometry.LatLng

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as RutaApp).container
        setContent {
            RutaTheme {
                RutaRoot(
                    container.stepRepository,
                    container.workoutRepository,
                    container.settingsRepository,
                )
            }
        }
    }
}

private enum class RutaScreen { HOME, LIVE, SETTINGS }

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
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var screen by remember { mutableStateOf(RutaScreen.HOME) }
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
    }.collectAsState(initial = RutaSettings())

    val activityPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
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
        if (settings.trackingEnabled) {
            if (activityGranted) StepService.start(context)
        } else {
            StepService.stopCounting(context)
        }
    }

    LaunchedEffect(Unit) {
        val activityGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACTIVITY_RECOGNITION,
        ) == PackageManager.PERMISSION_GRANTED
        if (!activityGranted) {
            activityPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val notificationsGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!notificationsGranted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (!hasLocationPermission) {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    val today = remember { LocalDate.now() }
    val monday = remember(today) { today.minusDays((today.dayOfWeek.value - 1).toLong()) }
    val todaySteps by remember(stepRepository, today) {
        stepRepository.observeTodaySteps(today.toEpochDay())
    }.collectAsState(initial = 0L)
    val weekSteps by remember(stepRepository, monday) {
        stepRepository.observeWeekSteps(monday.toEpochDay())
    }.collectAsState(initial = emptyMap())

    val latestRouteEntities by remember(workoutRepository) {
        workoutRepository.observeLatestFinishedRoutePoints()
    }.collectAsState(initial = emptyList())
    val latestRoutePoints = remember(latestRouteEntities) {
        latestRouteEntities.map { LatLng(it.latitude, it.longitude) }
    }
    val latestBreakEntities by remember(workoutRepository) {
        workoutRepository.observeLatestFinishedBreakMarkers()
    }.collectAsState(initial = emptyList())
    val latestBreakPoints = remember(latestBreakEntities) {
        latestBreakEntities.map { LatLng(it.latitude, it.longitude) }
    }

    val liveState by StepService.liveState.collectAsState()
    val liveRouteEntities by remember(liveState.workoutId, workoutRepository) {
        val id = liveState.workoutId
        if (id == null) flowOf(emptyList<RoutePointEntity>())
        else workoutRepository.observeRoutePoints(id)
    }.collectAsState(initial = emptyList())
    val liveRoutePoints = remember(liveRouteEntities) {
        liveRouteEntities.map { LatLng(it.latitude, it.longitude) }
    }
    val liveBreakEntities by remember(liveState.workoutId, workoutRepository) {
        val id = liveState.workoutId
        if (id == null) flowOf(emptyList())
        else workoutRepository.observeBreakMarkers(id)
    }.collectAsState(initial = emptyList())
    val liveBreakPoints = remember(liveBreakEntities) {
        liveBreakEntities.map { LatLng(it.latitude, it.longitude) }
    }
    val splitsSeconds = remember(liveRouteEntities) {
        GeoMath.kmSplitsSeconds(liveRouteEntities)
    }

    var nowPoint by remember { mutableStateOf<LatLng?>(null) }
    DisposableEffect(hasLocationPermission) {
        if (!hasLocationPermission) {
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
            val provider = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
                .firstOrNull { runCatching { locationManager.getProvider(it) }.getOrNull() != null }
            if (provider != null) {
                runCatching {
                    locationManager.getLastKnownLocation(provider)?.let { last ->
                        if (last.accuracy <= 100f) {
                            nowPoint = LatLng(last.latitude, last.longitude)
                        }
                    }
                    @Suppress("DEPRECATION")
                    locationManager.requestLocationUpdates(provider, 1000L, 1f, listener)
                }
            }
            onDispose { locationManager.removeUpdates(listener) }
        }
    }

    fun startWorkout() {
        scope.launch {
            val startedAt = System.currentTimeMillis()
            val workoutId = workoutRepository.startWorkout(startedAt)
            StepService.startWorkout(context, workoutId, startedAt)
            screen = RutaScreen.LIVE
        }
    }

    fun finishWorkout() {
        scope.launch {
            val snapshot = StepService.liveState.value
            val workoutId = snapshot.workoutId
            if (workoutId != null) {
                workoutRepository.finishWorkout(
                    workoutId = workoutId,
                    endedAtMillis = System.currentTimeMillis(),
                    distanceMeters = snapshot.distanceMeters,
                    durationSeconds = snapshot.elapsedSeconds,
                    steps = snapshot.steps,
                )
                StepService.stopWorkout(context)
            }
            screen = RutaScreen.HOME
        }
    }

    BackHandler(enabled = screen != RutaScreen.HOME) {
        // Leaving the live screen does not stop recording; the service
        // keeps the workout alive and the home pill offers to return.
        screen = RutaScreen.HOME
    }

    when (screen) {
        RutaScreen.HOME -> DHomeContent(
            stepsToday = todaySteps,
            weekSteps = weekSteps,
            mondayEpochDay = monday.toEpochDay(),
            todayEpochDay = today.toEpochDay(),
            nowPoint = nowPoint,
            routePoints = latestRoutePoints,
            breakPoints = latestBreakPoints,
            startPillText = if (liveState.isRecording) "Yürüyüş sürüyor" else "Yürüyüşe başla",
            goalSteps = settings.goalSteps,
            useKm = settings.useKm,
            strideMeters = settings.strideMeters,
            onSettingsClick = { screen = RutaScreen.SETTINGS },
            onStartWalkClick = {
                if (liveState.isRecording) {
                    screen = RutaScreen.LIVE
                } else {
                    startWorkout()
                }
            },
        )

        RutaScreen.LIVE -> LiveWorkoutContent(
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
            breakPoints = liveBreakPoints,
            onMusicClick = { openMusicApp(context) },
        )

        RutaScreen.SETTINGS -> SettingsContent(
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
            onHeightChange = { cm -> scope.launch { settingsRepository.setHeightCm(cm) } },
            onWeightChange = { kg -> scope.launch { settingsRepository.setWeightKg(kg) } },
            locationGranted = hasLocationPermission,
            onRequestLocationClick = {
                locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            },
            onOpenSystemSettingsClick = {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.parse("package:${context.packageName}")
                    },
                )
            },
        )
    }
}

/**
 * Opens the user's default music app (Spotify/Deezer/YouTube Music/...).
 * Ruta deliberately does not try to control playback inside other apps:
 * Android offers no supported API for one app to pick tracks or resume
 * playback in another, and workout recording keeps running in
 * StepService in the background meanwhile.
 */
private fun openMusicApp(context: Context) {
    val musicIntent = Intent(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_APP_MUSIC)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(musicIntent)
        return
    } catch (e: ActivityNotFoundException) {
        // No default music app registered: fall back to known launchers.
    }
    val knownPackages = listOf(
        "com.spotify.music",
        "deezer.android.app",
        "com.google.android.apps.youtube.music",
        "com.google.android.youtube",
        "com.apple.android.music",
    )
    val fallback = knownPackages.firstNotNullOfOrNull { pkg ->
        context.packageManager.getLaunchIntentForPackage(pkg)
    }
    if (fallback != null) {
        fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(fallback) }
    } else {
        Toast.makeText(context, "Müzik uygulaması bulunamadı", Toast.LENGTH_SHORT).show()
    }
}

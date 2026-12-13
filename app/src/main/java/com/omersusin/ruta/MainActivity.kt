package com.omersusin.ruta

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.omersusin.ruta.data.StepRepository
import com.omersusin.ruta.service.StepService
import com.omersusin.ruta.ui.home.DHomeContent
import com.omersusin.ruta.ui.theme.RutaTheme
import java.time.LocalDate
import org.maplibre.android.geometry.LatLng

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = (application as RutaApp).container.stepRepository
        setContent {
            RutaTheme {
                RutaRoot(repository)
            }
        }
    }
}

/**
 * Wiring layer: runtime permissions, step service start, Room flows and
 * lightweight location updates for the home map dot. All screens hang off
 * this; the D home itself lives in ui/home/DHomeScreen.kt.
 *
 * Location here only centers the map and moves the now-dot while the home
 * is visible (1 s / 1 m). Route recording during workouts is a later phase
 * with its own stricter filtering.
 */
@Composable
private fun RutaRoot(repository: StepRepository) {
    val context = LocalContext.current
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED,
        )
    }

    val activityPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) StepService.start(context)
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* FGS keeps running without it; the notification just stays hidden. */ }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> hasLocationPermission = granted }

    LaunchedEffect(Unit) {
        val activityGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACTIVITY_RECOGNITION,
        ) == PackageManager.PERMISSION_GRANTED
        if (activityGranted) {
            StepService.start(context)
        } else {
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
    val todaySteps by remember(repository, today) {
        repository.observeTodaySteps(today.toEpochDay())
    }.collectAsState(initial = 0L)
    val weekSteps by remember(repository, monday) {
        repository.observeWeekSteps(monday.toEpochDay())
    }.collectAsState(initial = emptyMap())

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
                    // recording will filter much stricter later).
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

    DHomeContent(
        stepsToday = todaySteps,
        weekSteps = weekSteps,
        mondayEpochDay = monday.toEpochDay(),
        todayEpochDay = today.toEpochDay(),
        nowPoint = nowPoint,
        // TODO(nav): real destinations replace these toasts as screens land.
        onSettingsClick = {
            Toast.makeText(context, "Ayarlar yakında", Toast.LENGTH_SHORT).show()
        },
        onStartWalkClick = {
            Toast.makeText(context, "Yürüyüş takibi yakında", Toast.LENGTH_SHORT).show()
        },
    )
}

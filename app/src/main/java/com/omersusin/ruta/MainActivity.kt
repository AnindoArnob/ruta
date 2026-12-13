package com.omersusin.ruta

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.omersusin.ruta.data.StepRepository
import com.omersusin.ruta.service.StepService
import com.omersusin.ruta.ui.theme.RutaCoral
import com.omersusin.ruta.ui.theme.RutaInk
import com.omersusin.ruta.ui.theme.RutaMuted
import com.omersusin.ruta.ui.theme.RutaTheme
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale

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
 * Requests ACTIVITY_RECOGNITION (required by the step sensor and the health
 * FGS type) and starts the counting service; shows today's real step total
 * from Room in the skeleton placeholder home.
 */
@Composable
private fun RutaRoot(repository: StepRepository) {
    val context = LocalContext.current
    val activityPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) StepService.start(context)
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* FGS keeps running without it; the notification just stays hidden. */ }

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
    }

    val todaySteps by remember(repository) {
        repository.observeTodaySteps(LocalDate.now().toEpochDay())
    }.collectAsState(initial = 0L)

    RutaHomePlaceholder(steps = todaySteps)
}

/**
 * Skeleton placeholder for the locked D home screen ("Map Today"):
 * date+weather pill on top, steps headline, one thin progress line.
 * TODO(home): replace with the real D home — full-bleed MapLibre map,
 * today's route + pulsing now-dot, floating start pill, bottom sheet.
 * TODO(weather): the pill temp is sample data for now; real weather needs
 * a data source decision (candidate: Open-Meteo, no API key) and must
 * degrade silently when offline or permission is denied.
 */
@Composable
private fun RutaHomePlaceholder(steps: Long = 8412L) {
    // TODO(settings): goal lives in DataStore settings later; 10.000 for now.
    val goalSteps = 10_000
    val numberFormat = NumberFormat.getInstance(Locale("tr", "TR"))
    val formattedSteps = numberFormat.format(steps)
    val remaining = (goalSteps - steps).coerceAtLeast(0L)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(50.dp),
            color = Color.White,
            shadowElevation = 2.dp,
        ) {
            Text(
                text = "12 Aralık Cumartesi · 9°",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = RutaInk,
            )
        }
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = "Ruta",
            style = MaterialTheme.typography.headlineLarge,
            color = RutaInk,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row {
            Text(
                text = formattedSteps,
                style = MaterialTheme.typography.displayMedium,
                color = RutaInk,
            )
            Text(
                text = " adım",
                style = MaterialTheme.typography.bodyLarge,
                color = RutaMuted,
                modifier = Modifier.padding(top = 28.dp),
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        val fraction = StepProgress.fraction(steps = steps.toInt(), goal = goalSteps)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50.dp))
                .background(Color(0xFFE7E7E0)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(6.dp)
                    .clip(RoundedCornerShape(50.dp))
                    .background(RutaCoral),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            // TODO(i18n): move to strings.xml with proper Turkish suffix/plural rules.
            text = "Hedefe ${numberFormat.format(remaining)} kaldı · hedefin %${(fraction * 100).toInt()}'ü",
            style = MaterialTheme.typography.bodyMedium,
            color = RutaMuted,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RutaHomePlaceholderPreview() {
    RutaTheme {
        RutaHomePlaceholder()
    }
}

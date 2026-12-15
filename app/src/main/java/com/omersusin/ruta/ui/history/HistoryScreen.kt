package com.omersusin.ruta.ui.history

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import android.provider.Settings
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omersusin.ruta.data.CalorieEstimator
import com.omersusin.ruta.data.db.BreakMarkerEntity
import com.omersusin.ruta.data.db.WorkoutEntity
import com.omersusin.ruta.ui.home.RutaMap
import com.omersusin.ruta.ui.components.RutaCircleButton
import com.omersusin.ruta.ui.theme.JetBrainsMono
import com.omersusin.ruta.ui.theme.RutaCoral
import com.omersusin.ruta.ui.theme.RutaHairline
import com.omersusin.ruta.ui.theme.RutaInk
import com.omersusin.ruta.ui.theme.RutaMuted
import com.omersusin.ruta.ui.theme.RutaPaper
import com.omersusin.ruta.ui.theme.RutaSheet
import com.omersusin.ruta.ui.theme.RutaTheme
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch
import org.maplibre.android.geometry.LatLng

/** One day row in the history list. */
data class HistoryDayRow(
    val epochDay: Long,
    val steps: Long,
    val goalMet: Boolean,
)

private fun fmtDate(epochDay: Long): String =
    DateTimeFormatter.ofPattern("d MMMM EEEE", Locale.forLanguageTag("tr-TR"))
        .format(LocalDate.ofEpochDay(epochDay))
        .replaceFirstChar { it.uppercase() }

private fun fmtDateTime(millis: Long): String =
    DateTimeFormatter.ofPattern("d MMMM EEEE · HH:mm", Locale.forLanguageTag("tr-TR"))
        .format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))
        .replaceFirstChar { it.uppercase() }

/** Auto title by start hour/mode — makes history feel authored, not logged. */
private fun autoWalkTitle(millis: Long, mode: String = "walk"): String =
    when (mode) {
        "dog" -> "Köpek turu"
        "indoor" -> "İç mekân turu"
        "wheelchair" -> "Tekerlekli sandalye turu"
        else -> {
            val hour = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).hour
            when (hour) {
                in 5..10 -> "Sabah turu"
                in 11..16 -> "Öğle turu"
                in 17..21 -> "Akşam turu"
                else -> "Gece turu"
            }
        }
    }

private fun fmtTime(millis: Long): String =
    DateTimeFormatter.ofPattern("HH:mm", Locale.forLanguageTag("tr-TR"))
        .format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))

private fun fmtDistance(meters: Double, useKm: Boolean): String =
    if (useKm) {
        String.format(Locale.forLanguageTag("tr-TR"), "%.1f km", meters / 1000.0)
    } else {
        String.format(Locale.forLanguageTag("tr-TR"), "%.1f mi", meters / 1609.344)
    }

private fun fmtDurationClock(totalSeconds: Long): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}

@Composable
fun HistoryContent(
    days: List<HistoryDayRow>,
    workouts: List<WorkoutEntity>,
    useKm: Boolean,
    onWorkoutClick: (Long) -> Unit,
    onBackClick: () -> Unit,
    allRouteSegments: List<List<LatLng>> = emptyList(),
    exploredCells: Int = 0,
    newCellsThisMonth: Int = 0,
    cumulativeKm: Double = 0.0,
) {
    val numberFormat = NumberFormat.getInstance(Locale.forLanguageTag("tr-TR"))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RutaPaper)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 36.dp),
    ) {
        HistoryHeader(title = "Geçmiş", onBackClick = onBackClick)

        // Cumulative personal map: every walk drawn on one map (P2 identity).
        if (allRouteSegments.isNotEmpty()) {
            Spacer(modifier = Modifier.height(24.dp))
            Text("Haritan", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = RutaInk)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${numberFormat.format(exploredCells.toLong())} alan keşfettin" +
                    if (newCellsThisMonth > 0) {
                        " · bu ay ${numberFormat.format(newCellsThisMonth.toLong())} yeni"
                    } else {
                        ""
                    } +
                    " · toplam ${fmtDistance(cumulativeKm * 1000.0, useKm)}",
                fontSize = 12.sp,
                color = RutaMuted,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .clip(RoundedCornerShape(20.dp)),
            ) {
                RutaMap(
                    nowPoint = null,
                    routeSegments = allRouteSegments,
                    fitBoundsPoints = allRouteSegments.flatten(),
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text("Antrenmanlar", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = RutaInk)
        Spacer(modifier = Modifier.height(12.dp))
        val visibleWorkouts = workouts.filter { it.distanceMeters >= 100.0 }
        if (visibleWorkouts.isEmpty()) {
            Text(
                text = "Henüz kaydedilmiş yürüyüş yok. İlk yürüyüşünü başlat!",
                fontSize = 13.sp,
                color = RutaMuted,
            )
        } else {
            visibleWorkouts.forEach { workout ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clickable { onWorkoutClick(workout.id) },
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    shadowElevation = 1.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = workout.title?.takeIf { it.isNotBlank() }
                                    ?: autoWalkTitle(workout.startedAtMillis, workout.mode),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = RutaInk,
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "${fmtDateTime(workout.startedAtMillis)} · " +
                                    "${fmtDistance(workout.distanceMeters, useKm)} · " +
                                    "${fmtDurationClock(workout.durationSeconds)} · " +
                                    "${numberFormat.format(workout.steps)} adım",
                                fontSize = 12.sp,
                                color = RutaMuted,
                            )
                        }
                        Text("›", fontSize = 22.sp, color = RutaMuted)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        Text("Günler (son 30 gün)", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = RutaInk)
        Spacer(modifier = Modifier.height(12.dp))
        Surface(shape = RoundedCornerShape(20.dp), color = RutaSheet, shadowElevation = 2.dp) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                days.forEachIndexed { index, day ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = fmtDate(day.epochDay),
                            fontSize = 13.sp,
                            color = RutaInk,
                            modifier = Modifier.weight(1f),
                        )
                        if (day.goalMet) {
                            Text(
                                text = "Hedef ✓",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = RutaCoral,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                        }
                        Text(
                            text = "${numberFormat.format(day.steps)} adım",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RutaInk,
                        )
                    }
                    if (index < days.lastIndex) HorizontalDivider(color = RutaHairline)
                }
            }
        }
    }
}

/**
 * Full-screen cumulative map ("Haritan"): every walk drawn on one map.
 * Reached from the bottom-nav Harita item (and mirrored as a card in
 * History). Back returns to home via MainActivity's BackHandler.
 */
@Composable
fun CumulativeMapContent(
    allRouteSegments: List<List<LatLng>>,
    exploredCells: Int,
    newCellsThisMonth: Int,
    cumulativeKm: Double,
    useKm: Boolean,
    onBackClick: () -> Unit,
) {
    val numberFormat = NumberFormat.getInstance(Locale.forLanguageTag("tr-TR"))
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RutaPaper)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 20.dp),
    ) {
        HistoryHeader(title = "Haritan", onBackClick = onBackClick)
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "${numberFormat.format(exploredCells.toLong())} alan keşfettin" +
                if (newCellsThisMonth > 0) {
                    " · bu ay ${numberFormat.format(newCellsThisMonth.toLong())} yeni"
                } else {
                    ""
                } +
                " · toplam ${fmtDistance(cumulativeKm * 1000.0, useKm)}",
            fontSize = 13.sp,
            color = RutaMuted,
        )
        Spacer(modifier = Modifier.height(12.dp))
        if (allRouteSegments.isEmpty()) {
            Text(
                text = "Henüz çizilmiş bir yürüyüş yok. İlk turunu atınca haritan burada dolmaya başlar.",
                fontSize = 13.sp,
                color = RutaMuted,
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp)),
            ) {
                RutaMap(
                    nowPoint = null,
                    routeSegments = allRouteSegments,
                    fitBoundsPoints = allRouteSegments.flatten(),
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
fun WorkoutDetailContent(
    workout: WorkoutEntity,
    routePoints: List<LatLng>,
    breakMarkers: List<BreakMarkerEntity>,
    manualMarkers: List<BreakMarkerEntity>,
    weightKg: Float,
    useKm: Boolean,
    onNoteSave: (Long, String?) -> Unit,
    onBackClick: () -> Unit,
    onExportGpxClick: () -> Unit = {},
    onExportKmlClick: () -> Unit = {},
) {
    val numberFormat = NumberFormat.getInstance(Locale.forLanguageTag("tr-TR"))
    var expandedMarkerId by remember { mutableStateOf<Long?>(null) }

    // Route replay (P4 hero moment): the line draws itself point by
    // point with the now-dot at its head; pausable and cancelable.
    val replayScope = rememberCoroutineScope()
    val replayContext = LocalContext.current
    val reducedMotion = remember(replayContext) {
        Settings.Global.getFloat(
            replayContext.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }
    val replayAnim = remember { Animatable(0f) }
    var replayActive by remember { mutableStateOf(false) }
    var replayPlaying by remember { mutableStateOf(false) }
    val replayDurationMillis = if (reducedMotion) {
        1
    } else {
        (routePoints.size * 40).coerceIn(3_000, 10_000)
    }
    LaunchedEffect(replayPlaying) {
        if (replayPlaying) {
            val remaining = ((1f - replayAnim.value) * replayDurationMillis)
                .toInt().coerceAtLeast(1)
            replayAnim.animateTo(1f, tween(remaining))
            replayPlaying = false
        }
    }
    val shownFraction = if (replayActive) replayAnim.value else 1f
    val shownCount = if (routePoints.isEmpty()) {
        0
    } else {
        (routePoints.size * shownFraction).toInt()
            .coerceIn(minOf(2, routePoints.size), routePoints.size)
    }
    val shownPoints = if (replayActive && routePoints.isNotEmpty()) {
        routePoints.take(shownCount)
    } else {
        routePoints
    }
    val shownSet = shownPoints.toSet()
    val paceSecondsPerKm = if (workout.distanceMeters >= 100.0 && workout.durationSeconds > 0) {
        workout.durationSeconds / (workout.distanceMeters / 1000.0)
    } else {
        null
    }
    val kcal = CalorieEstimator.estimateWalkKcal(
        distanceMeters = workout.distanceMeters,
        weightKg = weightKg,
        paceSecondsPerKm = paceSecondsPerKm,
        temperatureC = workout.temperatureC,
        humidityPercent = workout.humidityPercent,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RutaPaper)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 36.dp),
    ) {
        HistoryHeader(title = "Yürüyüş detayı", onBackClick = onBackClick)

        Spacer(modifier = Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = fmtDateTime(workout.startedAtMillis),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = RutaInk,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Surface(
                modifier = Modifier
                    .height(38.dp)
                    .clickable(onClick = onExportGpxClick),
                shape = RoundedCornerShape(50.dp),
                color = RutaInk,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "GPX paylaş",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 14.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                modifier = Modifier
                    .height(38.dp)
                    .clickable(onClick = onExportKmlClick),
                shape = RoundedCornerShape(50.dp),
                color = Color.Transparent,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(1.2.dp, RutaInk.copy(alpha = 0.4f), RoundedCornerShape(50.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "KML paylaş",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RutaInk,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 14.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clip(RoundedCornerShape(24.dp)),
        ) {
            RutaMap(
                nowPoint = if (replayActive) shownPoints.lastOrNull() else null,
                routePoints = shownPoints,
                breakPoints = breakMarkers
                    .map { LatLng(it.latitude, it.longitude) }
                    .filter { !replayActive || it in shownSet },
                markerPoints = manualMarkers
                    .map { LatLng(it.latitude, it.longitude) }
                    .filter { !replayActive || it in shownSet },
                fitBoundsPoints = routePoints,
                followLocation = false,
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (routePoints.size >= 2) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier
                        .height(44.dp)
                        .clickable {
                            if (!replayActive) {
                                replayActive = true
                                replayPlaying = true
                            } else if (replayAnim.value >= 1f) {
                                replayScope.launch { replayAnim.snapTo(0f) }
                                replayPlaying = true
                            } else {
                                replayPlaying = !replayPlaying
                            }
                        },
                    shape = RoundedCornerShape(50.dp),
                    color = RutaInk,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = when {
                                !replayActive -> "Yürüyüşü yeniden oynat"
                                replayPlaying -> "Duraklat"
                                replayAnim.value >= 1f -> "Baştan oynat"
                                else -> "Devam et"
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
                if (replayActive) {
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "%${(shownFraction * 100).toInt()}",
                        fontSize = 13.sp,
                        fontFamily = JetBrainsMono,
                        color = RutaMuted,
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "Bitir",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RutaCoral,
                        modifier = Modifier
                            .clickable {
                                replayPlaying = false
                                replayActive = false
                                replayScope.launch { replayAnim.snapTo(0f) }
                            }
                            .padding(8.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Surface(shape = RoundedCornerShape(20.dp), color = RutaSheet, shadowElevation = 2.dp) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                DetailRow("Mesafe", fmtDistance(workout.distanceMeters, useKm))
                DetailRow("Hareket süresi", fmtDurationClock(workout.durationSeconds))
                if (workout.totalDurationSeconds > workout.durationSeconds) {
                    DetailRow("Toplam süre", fmtDurationClock(workout.totalDurationSeconds))
                }
                DetailRow("Adım", numberFormat.format(workout.steps))
                DetailRow(
                    "Ortalama tempo",
                    paceSecondsPerKm?.let { pace ->
                        val shown = if (useKm) pace else pace * 1.609344
                        val minutes = shown.toInt() / 60
                        val seconds = (shown.toInt() % 60).toString().padStart(2, '0')
                        "$minutes'$seconds\"${if (useKm) "" else "/mi"}"
                    } ?: "—",
                )
                DetailRow("$kcal kcal (tahmin)", "", last = true)
            }
        }

        if (breakMarkers.isNotEmpty()) {
            Spacer(modifier = Modifier.height(20.dp))
            Text("Molalar", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = RutaInk)
            Spacer(modifier = Modifier.height(10.dp))
            Surface(shape = RoundedCornerShape(20.dp), color = RutaSheet, shadowElevation = 2.dp) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    breakMarkers.forEachIndexed { index, marker ->
                        val minutes = marker.endedAtMillis?.let {
                            ((it - marker.startedAtMillis) / 60_000L).toString() + " dk"
                        } ?: "sürüyor"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE9A13B)),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Mola · ${fmtTime(marker.startedAtMillis)}",
                                fontSize = 13.sp,
                                color = RutaInk,
                                modifier = Modifier.weight(1f),
                            )
                            Text(text = minutes, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = RutaInk)
                        }
                        if (index < breakMarkers.lastIndex) HorizontalDivider(color = RutaHairline)
                    }
                }
            }
        }

        if (manualMarkers.isNotEmpty()) {
            Spacer(modifier = Modifier.height(20.dp))
            Text("İşaretlerim", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = RutaInk)
            Spacer(modifier = Modifier.height(10.dp))
            manualMarkers.forEach { marker ->
                key(marker.id) {
                    MarkerRow(
                        marker = marker,
                        fromStartMinutes = ((marker.startedAtMillis - workout.startedAtMillis) / 60_000L)
                            .coerceAtLeast(0L),
                        expanded = expandedMarkerId == marker.id,
                        onToggle = {
                            expandedMarkerId = if (expandedMarkerId == marker.id) null else marker.id
                        },
                        onNoteSave = { note -> onNoteSave(marker.id, note) },
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }
}

@Composable
private fun MarkerRow(
    marker: BreakMarkerEntity,
    expanded: Boolean,
    onToggle: () -> Unit,
    onNoteSave: (String?) -> Unit,
    fromStartMinutes: Long = 0L,
) {
    var draft by remember(marker.id, marker.note) { mutableStateOf(marker.note ?: "") }
    val photo = remember(marker.photoPath) {
        marker.photoPath?.let { decodeSampledBitmap(it) }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (photo != null) {
                        Image(
                            bitmap = photo.asImageBitmap(),
                            contentDescription = "Fotoğraflı işaret",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF7C3AED)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("◎", fontSize = 16.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = fmtTime(marker.startedAtMillis) +
                            if (fromStartMinutes > 0) " · +$fromStartMinutes dk" else "",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RutaInk,
                    )
                    Text(
                        text = marker.note?.takeIf { it.isNotBlank() }
                            ?: if (marker.photoPath != null) "Fotoğraflı işaret" else "İşaret",
                        fontSize = 12.sp,
                        color = RutaMuted,
                        maxLines = 2,
                    )
                }
                Text(if (expanded) "⌄" else "›", fontSize = 20.sp, color = RutaMuted)
            }
            if (expanded) {
                if (photo != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Image(
                        bitmap = photo.asImageBitmap(),
                        contentDescription = "Marker fotoğrafı",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(16.dp)),
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text("Notun") },
                    placeholder = { Text("Burada ne gördün, nasıl hissettin?") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 4,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    modifier = Modifier.clickable {
                        onNoteSave(draft.ifBlank { null })
                    },
                    shape = RoundedCornerShape(50.dp),
                    color = RutaInk,
                ) {
                    Text(
                        text = "Notu kaydet",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, last: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
    ) {
        Text(label, fontSize = 14.sp, color = RutaMuted, modifier = Modifier.weight(1f))
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RutaInk)
    }
    if (!last) HorizontalDivider(color = RutaHairline)
}

@Composable
private fun HistoryHeader(title: String, onBackClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        RutaCircleButton(onClick = onBackClick) {
            BackChevronIcon(modifier = Modifier.size(22.dp), color = RutaInk)
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(title, fontSize = 27.sp, fontWeight = FontWeight.Bold, color = RutaInk)
    }
}

@Composable
private fun BackChevronIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val s = size.width / 24f
        fun o(x: Float, y: Float) = Offset(x * s, y * s)
        val chevron = Path().apply {
            moveTo(o(14f, 5f).x, o(14f, 5f).y)
            lineTo(o(7f, 12f).x, o(7f, 12f).y)
            lineTo(o(14f, 19f).x, o(14f, 19f).y)
        }
        drawPath(
            chevron,
            color = color,
            style = Stroke(width = 2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/** Downsampled decode so a full-res photo can't blow up the detail screen. */
private fun decodeSampledBitmap(path: String, reqSize: Int = 640): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= reqSize && bounds.outHeight / (sample * 2) >= reqSize) {
        sample *= 2
    }
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeFile(path, options)
}

@Preview(showBackground = true)
@Composable
private fun HistoryContentPreview() {
    RutaTheme {
        val today = LocalDate.now()
        HistoryContent(
            days = (29 downTo 0).map { offset ->
                val day = today.minusDays(offset.toLong())
                HistoryDayRow(day.toEpochDay(), if (offset == 0) 8412L else 6000L, offset % 3 == 0)
            },
            workouts = listOf(
                WorkoutEntity(
                    id = 1,
                    startedAtMillis = System.currentTimeMillis() - 3_600_000L,
                    endedAtMillis = System.currentTimeMillis(),
                    distanceMeters = 4200.0,
                    durationSeconds = 2880L,
                    totalDurationSeconds = 3100L,
                    steps = 5680L,
                ),
            ),
            useKm = true,
            onWorkoutClick = {},
            onBackClick = {},
        )
    }
}
